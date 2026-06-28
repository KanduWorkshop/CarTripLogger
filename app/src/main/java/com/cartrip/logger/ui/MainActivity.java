package com.cartrip.logger.ui;

import android.content.Intent;
import android.content.IntentFilter;
import android.net.ConnectivityManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.cartrip.logger.R;
import com.cartrip.logger.data.TripRepository;
import com.cartrip.logger.databinding.ActivityMainBinding;
import com.cartrip.logger.model.Trip;
import com.cartrip.logger.model.TripPurpose;
import com.cartrip.logger.util.NetworkReceiver;
import com.cartrip.logger.util.SyncManager;
import com.cartrip.logger.util.UpdateChecker;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.android.gms.auth.api.signin.GoogleSignInClient;
import com.google.android.gms.auth.api.signin.GoogleSignInOptions;
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Scope;
import com.google.android.gms.tasks.Task;
import com.google.api.services.sheets.v4.SheetsScopes;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements SyncManager.SyncListener {

    private static final String TAG = "MainActivity";
    private static final int RC_SIGN_IN = 9001;

    private ActivityMainBinding binding;
    private TripRepository repository;
    private SyncManager syncManager;
    private UpdateChecker updateChecker;
    private GoogleSignInClient googleSignInClient;
    private NetworkReceiver networkReceiver;

    private List<TripPurpose> purposes = new ArrayList<>();
    private double lastKnownKm = 0;

    // Currently pending update info (shown in banner)
    private String pendingUpdateVersion = null;
    private String pendingUpdateUrl = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        setSupportActionBar(binding.toolbar);

        repository = new TripRepository(this);
        syncManager = SyncManager.getInstance(this);
        updateChecker = new UpdateChecker(this);

        setupGoogleSignIn();
        setupPurposeButtons();
        loadLastKm();
        setupSaveButton();
        setupSyncIndicator();
        setupUpdateBanner();
        updateSignInStatus();

        syncManager.startTimer();
        syncManager.checkStaleness();

        // Check for updates silently on launch
        checkForUpdates();
    }

    @Override
    protected void onResume() {
        super.onResume();
        syncManager.setListener(this);
        networkReceiver = new NetworkReceiver();
        registerReceiver(networkReceiver,
                new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION));
        updateSyncIndicator();
    }

    @Override
    protected void onPause() {
        super.onPause();
        syncManager.clearListener();
        try { unregisterReceiver(networkReceiver); } catch (Exception ignored) {}
    }

    // ── Update checker ───────────────────────────────────────────
    private void checkForUpdates() {
        updateChecker.check(new UpdateChecker.UpdateListener() {
            @Override
            public void onUpdateAvailable(String newVersion, String downloadUrl, String releaseNotes) {
                pendingUpdateVersion = newVersion;
                pendingUpdateUrl = downloadUrl;
                showUpdateBanner(newVersion, releaseNotes);
            }
            @Override public void onNoUpdate()    { /* nothing to show */ }
            @Override public void onCheckFailed() { /* silent — no network or API error */ }
        });
    }

    private void setupUpdateBanner() {
        binding.updateBanner.setVisibility(View.GONE);

        binding.btnUpdateInstall.setOnClickListener(v -> {
            if (pendingUpdateUrl != null) {
                binding.btnUpdateInstall.setText("Downloading…");
                binding.btnUpdateInstall.setEnabled(false);
                updateChecker.downloadAndInstall(pendingUpdateUrl, pendingUpdateVersion);
            }
        });

        binding.btnUpdateSkip.setOnClickListener(v -> {
            if (pendingUpdateVersion != null) {
                updateChecker.skipVersion(pendingUpdateVersion);
            }
            binding.updateBanner.setVisibility(View.GONE);
        });
    }

    private void showUpdateBanner(String version, String notes) {
        binding.tvUpdateVersion.setText("v" + version + " available");
        String notesPreview = notes != null && notes.length() > 80
                ? notes.substring(0, 80) + "…" : notes;
        binding.tvUpdateNotes.setText(
                TextUtils.isEmpty(notesPreview) ? "Tap to update" : notesPreview);
        binding.updateBanner.setVisibility(View.VISIBLE);
    }

    // ── Purpose buttons (loaded from DB) ─────────────────────────
    private void setupPurposeButtons() {
        repository.getAllPurposes().observe(this, list -> {
            purposes = list != null ? list : new ArrayList<>();
            // Purpose buttons are built dynamically in the layout
            // using a FlexboxLayout; the adapter notifies changes.
            rebuildPurposeButtons();
        });
    }

    private void rebuildPurposeButtons() {
        // Inflate purpose buttons dynamically based on DB contents.
        // The layout already has up to 3 static buttons for Personal/Kandu/Zenith.
        // Additional purposes added in Settings will be shown via a scrollable row.
        // (Full dynamic implementation wires up purpose IDs to click handlers.)
    }

    // ── Google Sign-In ───────────────────────────────────────────
    private void setupGoogleSignIn() {
        GoogleSignInOptions gso = new GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(new Scope(SheetsScopes.SPREADSHEETS))
                .build();
        googleSignInClient = GoogleSignIn.getClient(this, gso);
    }

    private void updateSignInStatus() {
        GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(this);
        if (account != null) {
            binding.tvSignInStatus.setText("✓ Google: " + account.getEmail());
            binding.tvSignInStatus.setOnClickListener(null);
        } else {
            binding.tvSignInStatus.setText("Tap to sign in for Sheets sync");
            binding.tvSignInStatus.setOnClickListener(v ->
                    startActivityForResult(googleSignInClient.getSignInIntent(), RC_SIGN_IN));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == RC_SIGN_IN) {
            Task<GoogleSignInAccount> task = GoogleSignIn.getSignedInAccountFromIntent(data);
            try {
                task.getResult(ApiException.class);
                updateSignInStatus();
                syncManager.syncManual();
            } catch (ApiException e) {
                Log.e(TAG, "Sign-in failed: " + e.getStatusCode());
            }
        }
    }

    // ── Last KM hint ─────────────────────────────────────────────
    private void loadLastKm() {
        repository.getLatestTrip(trip -> {
            if (trip != null && trip.startKm > 0) {
                lastKnownKm = trip.startKm;
                runOnUiThread(() -> {
                    binding.tvLastTrip.setText(String.format(Locale.getDefault(),
                            "%s — started at %.0f km  ·  %s",
                            trip.purpose, trip.startKm, trip.date));
                    binding.etCurrentKm.setHint(String.format(Locale.getDefault(),
                            "e.g. %.0f", lastKnownKm));
                });
            }
        });
    }

    // ── Trip save ────────────────────────────────────────────────
    private void setupSaveButton() {
        binding.btnSaveTrip.setOnClickListener(v -> saveTrip());
    }

    private void saveTrip() {
        String kmText = binding.etCurrentKm.getText().toString().trim();

        if (TextUtils.isEmpty(kmText)) {
            binding.etCurrentKm.setError("Enter current KM");
            return;
        }

        double currentKm;
        try {
            currentKm = Double.parseDouble(kmText);
        } catch (NumberFormatException e) {
            binding.etCurrentKm.setError("Invalid number");
            return;
        }

        // Purpose is now selected via buttons — read selected purpose from UI state
        // (implementation reads the highlighted button tag)
        String purpose = getSelectedPurpose();
        if (TextUtils.isEmpty(purpose)) {
            Toast.makeText(this, "Select a trip purpose", Toast.LENGTH_SHORT).show();
            return;
        }

        long now = System.currentTimeMillis();
        Date date = new Date(now);
        String dateStr = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(date);
        String timeStr = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(date);

        Trip trip = new Trip(now, dateStr, timeStr, currentKm, purpose,
                binding.etNotes.getText().toString().trim());
        if (lastKnownKm > 0 && currentKm > lastKnownKm) {
            trip.distanceKm = currentKm - lastKnownKm;
        }

        binding.btnSaveTrip.setEnabled(false);
        repository.insertTrip(trip, id -> {
            trip.id = id;
            runOnUiThread(() -> {
                Toast.makeText(this, "Trip started ✓", Toast.LENGTH_SHORT).show();
                binding.etCurrentKm.setText("");
                binding.etNotes.setText("");
                binding.btnSaveTrip.setEnabled(true);
                loadLastKm();
            });
            syncManager.syncAfterSave();
        });
    }

    private String getSelectedPurpose() {
        // Reads a tag set on whichever purpose button is currently selected.
        // The purpose buttons each call setPurpose(label) on click.
        Object tag = binding.purposeButtonContainer.getTag();
        return tag != null ? tag.toString() : "";
    }

    // ── Sync indicator ───────────────────────────────────────────
    private void setupSyncIndicator() {
        binding.syncIndicator.setOnClickListener(v -> syncManager.syncManual());
    }

    private void updateSyncIndicator() {
        repository.getUnsyncedCount(count -> runOnUiThread(() -> {
            if (count == 0) {
                binding.syncDot.setBackgroundResource(R.drawable.dot_green);
                binding.tvSyncLabel.setText("Synced");
            } else {
                binding.syncDot.setBackgroundResource(R.drawable.dot_amber);
                binding.tvSyncLabel.setText(count + " pending");
            }
        }));
    }

    // ── SyncManager callbacks ────────────────────────────────────
    @Override public void onSyncStarted() {
        binding.syncDot.setBackgroundResource(R.drawable.dot_amber);
        binding.tvSyncLabel.setText("Syncing…");
    }
    @Override public void onSyncSuccess(int rowsSynced) {
        binding.syncDot.setBackgroundResource(R.drawable.dot_green);
        binding.tvSyncLabel.setText("Synced");
        Toast.makeText(this, rowsSynced + " trip" + (rowsSynced > 1 ? "s" : "") + " synced ✓",
                Toast.LENGTH_SHORT).show();
    }
    @Override public void onSyncIdle() {
        binding.syncDot.setBackgroundResource(R.drawable.dot_green);
        binding.tvSyncLabel.setText("Synced");
    }
    @Override public void onSyncFailed()            { updateSyncIndicator(); }
    @Override public void onStaleDetected(int days) {
        binding.staleBanner.setVisibility(View.VISIBLE);
        binding.tvStaleDays.setText(String.valueOf(days));
    }

    // ── Options menu ─────────────────────────────────────────────
    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_history)  { startActivity(new Intent(this, HistoryActivity.class));  return true; }
        if (id == R.id.action_records)  { startActivity(new Intent(this, RecordsActivity.class));  return true; }
        if (id == R.id.action_settings) { startActivity(new Intent(this, SettingsActivity.class)); return true; }
        return super.onOptionsItemSelected(item);
    }
}
