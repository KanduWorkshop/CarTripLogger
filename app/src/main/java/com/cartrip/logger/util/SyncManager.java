package com.cartrip.logger.util;

import android.accounts.Account;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.cartrip.logger.data.TripRepository;
import com.cartrip.logger.model.Trip;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.services.sheets.v4.SheetsScopes;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

/**
 * Central sync controller.
 *
 * Responsibilities:
 *  - Immediate sync after each save (if enabled)
 *  - Periodic background sync on a timer (configurable)
 *  - Sync on network reconnect (triggered by NetworkReceiver)
 *  - Stale-sync detection (last sync > N days)
 *  - Silent failures — never surfaces errors to the user
 *  - Snackbar notification on success (via SyncListener callback)
 */
public class SyncManager {

    private static final String TAG = "SyncManager";
    private static volatile SyncManager INSTANCE;

    public static final String PREFS               = "cartrip_prefs";
    public static final String KEY_SYNC_ON_SAVE    = "sync_on_save";
    public static final String KEY_SYNC_ON_NETWORK = "sync_on_network";
    public static final String KEY_SYNC_INTERVAL   = "sync_interval_mins";
    public static final String KEY_STALE_DAYS      = "stale_days";
    public static final String KEY_SYNC_NOTIF      = "sync_notifications";
    public static final String KEY_LAST_SYNC_MS    = "last_sync_ms";

    private final Context context;
    private final TripRepository repository;
    private final SheetsHelper sheetsHelper;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();

    private ScheduledFuture<?> timerFuture;
    private SyncListener listener;
    private boolean isSyncing = false;

    public interface SyncListener {
        void onSyncStarted();
        void onSyncSuccess(int rowsSynced);
        void onSyncIdle();   // nothing to sync
        void onSyncFailed(); // silent — just stop the spinner
        void onStaleDetected(int daysSince);
    }

    private SyncManager(Context context) {
        this.context = context.getApplicationContext();
        this.repository = new TripRepository(context);
        this.sheetsHelper = new SheetsHelper(context);
    }

    public static SyncManager getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (SyncManager.class) {
                if (INSTANCE == null) INSTANCE = new SyncManager(context);
            }
        }
        return INSTANCE;
    }

    public void setListener(SyncListener l) { this.listener = l; }
    public void clearListener()              { this.listener = null; }

    // ── Public triggers ──────────────────────────────────────────

    /** Called after every trip save (if setting enabled). */
    public void syncAfterSave() {
        if (getBool(KEY_SYNC_ON_SAVE, true)) triggerSync("save");
    }

    /** Called by NetworkReceiver when connectivity appears. */
    public void syncOnNetworkAvailable() {
        if (getBool(KEY_SYNC_ON_NETWORK, true)) triggerSync("network");
    }

    /** Called by the UI's manual sync button. */
    public void syncManual() { triggerSync("manual"); }

    /** Start/restart the periodic background timer based on current settings. */
    public void startTimer() {
        if (timerFuture != null && !timerFuture.isCancelled()) timerFuture.cancel(false);
        int mins = getInt(KEY_SYNC_INTERVAL, 5);
        if (mins <= 0) return;
        timerFuture = scheduler.scheduleAtFixedRate(
                () -> triggerSync("timer"), mins, mins, TimeUnit.MINUTES);
        Log.d(TAG, "Sync timer started: every " + mins + " min");
    }

    public void stopTimer() {
        if (timerFuture != null) timerFuture.cancel(false);
    }

    /** Check whether last sync was too long ago; fire onStaleDetected if so. */
    public void checkStaleness() {
        int staleDays = getInt(KEY_STALE_DAYS, 7);
        if (staleDays <= 0) return;
        long lastMs = getPrefs().getLong(KEY_LAST_SYNC_MS, 0);
        if (lastMs == 0) return;
        long daysSince = (System.currentTimeMillis() - lastMs) / (1000L * 60 * 60 * 24);
        if (daysSince >= staleDays && listener != null) {
            mainHandler.post(() -> listener.onStaleDetected((int) daysSince));
        }
    }

    // ── Core sync ────────────────────────────────────────────────

    private synchronized void triggerSync(String source) {
        if (isSyncing) { Log.d(TAG, "Sync already in progress, skipping " + source); return; }
        isSyncing = true;
        if (listener != null) mainHandler.post(() -> listener.onSyncStarted());
        Log.d(TAG, "Sync triggered by: " + source);

        executor.execute(() -> {
            try {
                List<Trip> unsynced = fetchUnsynced();
                if (unsynced.isEmpty()) {
                    Log.d(TAG, "Nothing to sync");
                    isSyncing = false;
                    if (listener != null) mainHandler.post(() -> listener.onSyncIdle());
                    return;
                }

                GoogleAccountCredential credential = buildCredential();
                if (credential == null) {
                    Log.w(TAG, "No Google account — cannot sync");
                    isSyncing = false;
                    if (listener != null) mainHandler.post(() -> listener.onSyncFailed());
                    return;
                }

                String spreadsheetId = sheetsHelper.getSpreadsheetId();
                if (spreadsheetId.isEmpty()) {
                    Log.w(TAG, "No spreadsheet ID configured");
                    isSyncing = false;
                    if (listener != null) mainHandler.post(() -> listener.onSyncFailed());
                    return;
                }

                int synced = 0;
                for (Trip trip : unsynced) {
                    boolean ok = sheetsHelper.appendTrip(credential, trip);
                    if (ok) {
                        repository.markSynced(trip.id);
                        synced++;
                    }
                }

                if (synced > 0) {
                    long now = System.currentTimeMillis();
                    getPrefs().edit().putLong(KEY_LAST_SYNC_MS, now).apply();
                    final int count = synced;
                    if (listener != null && getBool(KEY_SYNC_NOTIF, true)) {
                        mainHandler.post(() -> listener.onSyncSuccess(count));
                    }
                    Log.d(TAG, "Synced " + synced + " trips");
                } else {
                    // All failed silently
                    if (listener != null) mainHandler.post(() -> listener.onSyncFailed());
                }

            } catch (Exception e) {
                // Never crash — just log and move on
                Log.e(TAG, "Sync error (silent): " + e.getMessage());
                if (listener != null) mainHandler.post(() -> listener.onSyncFailed());
            } finally {
                isSyncing = false;
            }
        });
    }

    private List<Trip> fetchUnsynced() {
        // Synchronous call — already on background thread
        final List<Trip>[] result = new List[1];
        Object lock = new Object();
        synchronized (lock) {
            repository.getUnsyncedTrips(trips -> {
                synchronized (lock) {
                    result[0] = trips;
                    lock.notifyAll();
                }
            });
            try { lock.wait(5000); } catch (InterruptedException ignored) {}
        }
        return result[0] != null ? result[0] : Collections.emptyList();
    }

    private GoogleAccountCredential buildCredential() {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);
        if (account == null || account.getEmail() == null) return null;
        GoogleAccountCredential credential = GoogleAccountCredential
                .usingOAuth2(context, Collections.singleton(SheetsScopes.SPREADSHEETS));
        credential.setSelectedAccount(new Account(account.getEmail(), "com.google"));
        return credential;
    }

    // ── Prefs helpers ────────────────────────────────────────────
    private SharedPreferences getPrefs() { return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE); }
    private boolean getBool(String key, boolean def) { return getPrefs().getBoolean(key, def); }
    private int getInt(String key, int def) { return getPrefs().getInt(key, def); }
}
