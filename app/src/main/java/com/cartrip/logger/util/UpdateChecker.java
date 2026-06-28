package com.cartrip.logger.util;

import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Checks GitHub Releases for a newer APK on app launch.
 *
 * Flow:
 *   1. On launch, silently hits the GitHub Releases API
 *   2. Compares tag_name (e.g. "v2.1") against BuildConfig.VERSION_NAME
 *   3. If newer → calls UpdateListener.onUpdateAvailable(version, downloadUrl)
 *   4. UI shows a banner; user taps → APK downloads via DownloadManager
 *   5. When download completes → system installer launches automatically
 *
 * Setup:
 *   - Set GITHUB_USER and GITHUB_REPO to your values
 *   - Upload a signed APK as an asset on each GitHub Release
 *   - Tag releases as "v2.1", "v2.2" etc. (must match version name format)
 */
public class UpdateChecker {

    private static final String TAG = "UpdateChecker";

    // ── Configure these for your repo ────────────────────────────
    public static final String GITHUB_USER = "KanduWorkshop";
    public static final String GITHUB_REPO = "CarTripLogger";
    // ─────────────────────────────────────────────────────────────

    private static final String API_URL =
            "https://api.github.com/repos/" + GITHUB_USER + "/" + GITHUB_REPO + "/releases/latest";

    private static final String PREFS        = "cartrip_prefs";
    private static final String KEY_SKIP_VER = "update_skip_version";

    private final Context context;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface UpdateListener {
        void onUpdateAvailable(String newVersion, String downloadUrl, String releaseNotes);
        void onNoUpdate();   // current version is latest
        void onCheckFailed(); // network error — silent, no UI
    }

    public UpdateChecker(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Run a background check. Calls listener on the main thread.
     * Call this from Activity.onResume() or Application.onCreate().
     */
    public void check(UpdateListener listener) {
        executor.execute(() -> {
            try {
                String json = fetchJson(API_URL);
                if (json == null) {
                    mainHandler.post(listener::onCheckFailed);
                    return;
                }

                JSONObject release = new JSONObject(json);
                String latestTag   = release.optString("tag_name", "");   // e.g. "v2.1"
                String releaseNotes= release.optString("body", "");
                String apkUrl      = extractApkUrl(release);

                String latestVer   = latestTag.replaceAll("[^0-9.]", ""); // "2.1"
                String currentVer  = getCurrentVersion();                  // "2.0"

                Log.d(TAG, "Current: " + currentVer + "  Latest: " + latestVer);

                if (apkUrl == null || apkUrl.isEmpty()) {
                    Log.w(TAG, "No APK asset found in latest release");
                    mainHandler.post(listener::onCheckFailed);
                    return;
                }

                // Check if user already skipped this version
                String skipped = getPrefs().getString(KEY_SKIP_VER, "");
                if (skipped.equals(latestVer)) {
                    mainHandler.post(listener::onNoUpdate);
                    return;
                }

                if (isNewer(latestVer, currentVer)) {
                    final String fVer = latestVer;
                    final String fUrl = apkUrl;
                    final String fNotes = releaseNotes;
                    mainHandler.post(() -> listener.onUpdateAvailable(fVer, fUrl, fNotes));
                } else {
                    mainHandler.post(listener::onNoUpdate);
                }

            } catch (Exception e) {
                Log.e(TAG, "Update check failed: " + e.getMessage());
                mainHandler.post(listener::onCheckFailed);
            }
        });
    }

    /**
     * Download the APK via DownloadManager and launch installer when done.
     */
    public void downloadAndInstall(String apkUrl, String version) {
        try {
            String fileName = "CarTripLogger-v" + version + ".apk";

            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(apkUrl))
                    .setTitle("CarTripLogger " + version)
                    .setDescription("Downloading update…")
                    .setNotificationVisibility(
                            DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                    .setDestinationInExternalFilesDir(
                            context, Environment.DIRECTORY_DOWNLOADS, fileName)
                    .setMimeType("application/vnd.android.package-archive");

            DownloadManager dm = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
            long downloadId = dm.enqueue(request);

            // Listen for completion and launch installer
            BroadcastReceiver onComplete = new BroadcastReceiver() {
                @Override
                public void onReceive(Context ctx, Intent intent) {
                    long id = intent.getLongExtra(DownloadManager.EXTRA_DOWNLOAD_ID, -1);
                    if (id == downloadId) {
                        context.unregisterReceiver(this);
                        launchInstaller(fileName);
                    }
                }
            };
            context.registerReceiver(onComplete,
                    new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));

        } catch (Exception e) {
            Log.e(TAG, "Download failed: " + e.getMessage());
        }
    }

    /** Let the user skip this version — won't be reminded again until a newer one. */
    public void skipVersion(String version) {
        getPrefs().edit().putString(KEY_SKIP_VER, version).apply();
    }

    // ── Private helpers ──────────────────────────────────────────

    private void launchInstaller(String fileName) {
        try {
            File apk = new File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), fileName);
            Uri uri = FileProvider.getUriForFile(
                    context, "com.cartrip.logger.fileprovider", apk);
            Intent install = new Intent(Intent.ACTION_VIEW)
                    .setDataAndType(uri, "application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(install);
        } catch (Exception e) {
            Log.e(TAG, "Install launch failed: " + e.getMessage());
        }
    }

    private String fetchJson(String urlString) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlString);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "application/vnd.github+json");
            conn.setRequestProperty("User-Agent", "CarTripLogger-Android");
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);

            int code = conn.getResponseCode();
            if (code != 200) return null;

            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) sb.append(line);
            return sb.toString();

        } catch (Exception e) {
            Log.e(TAG, "Fetch error: " + e.getMessage());
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String extractApkUrl(JSONObject release) {
        try {
            var assets = release.getJSONArray("assets");
            for (int i = 0; i < assets.length(); i++) {
                JSONObject asset = assets.getJSONObject(i);
                String name = asset.optString("name", "");
                if (name.endsWith(".apk")) {
                    return asset.optString("browser_download_url", null);
                }
            }
        } catch (Exception e) {
            Log.e(TAG, "Asset parse error: " + e.getMessage());
        }
        return null;
    }

    private String getCurrentVersion() {
        try {
            return context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (Exception e) {
            return "0";
        }
    }

    /**
     * Simple semantic version compare: "2.1" > "2.0" → true.
     * Handles up to 3 segments (major.minor.patch).
     */
    private boolean isNewer(String latest, String current) {
        try {
            String[] l = latest.split("\\.");
            String[] c = current.split("\\.");
            int len = Math.max(l.length, c.length);
            for (int i = 0; i < len; i++) {
                int lv = i < l.length ? Integer.parseInt(l[i]) : 0;
                int cv = i < c.length ? Integer.parseInt(c[i]) : 0;
                if (lv > cv) return true;
                if (lv < cv) return false;
            }
        } catch (Exception e) {
            Log.e(TAG, "Version parse error: " + e.getMessage());
        }
        return false;
    }

    private SharedPreferences getPrefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
