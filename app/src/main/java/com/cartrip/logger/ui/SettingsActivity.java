package com.cartrip.logger.ui;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cartrip.logger.BuildConfig;
import com.cartrip.logger.R;
import com.cartrip.logger.data.TripRepository;
import com.cartrip.logger.databinding.ActivitySettingsBinding;
import com.cartrip.logger.model.TripPurpose;
import com.cartrip.logger.util.SheetsHelper;
import com.cartrip.logger.util.SyncManager;
import com.cartrip.logger.util.UpdateChecker;

import java.util.List;

public class SettingsActivity extends AppCompatActivity {

    private ActivitySettingsBinding binding;
    private TripRepository repository;
    private SharedPreferences prefs;
    private PurposeAdapter purposeAdapter;
    private UpdateChecker updateChecker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Settings");
        }

        repository   = new TripRepository(this);
        prefs        = getSharedPreferences(SyncManager.PREFS, MODE_PRIVATE);
        updateChecker = new UpdateChecker(this);

        setupSyncSettings();
        setupPurposesList();
        setupSheetsSettings();
        setupAddPurpose();
        setupAppInfo();
    }

    // ── App info + manual update check ───────────────────────────
    private void setupAppInfo() {
        binding.tvAppVersion.setText("Car Trip Logger  v" + BuildConfig.VERSION_NAME);

        binding.btnCheckUpdates.setOnClickListener(v -> {
            binding.btnCheckUpdates.setText("Checking…");
            binding.btnCheckUpdates.setEnabled(false);

            updateChecker.check(new UpdateChecker.UpdateListener() {
                @Override
                public void onUpdateAvailable(String version, String url, String notes) {
                    binding.btnCheckUpdates.setText("Update to v" + version);
                    binding.btnCheckUpdates.setEnabled(true);
                    binding.btnCheckUpdates.setOnClickListener(vv -> {
                        binding.btnCheckUpdates.setText("Downloading…");
                        binding.btnCheckUpdates.setEnabled(false);
                        updateChecker.downloadAndInstall(url, version);
                    });
                }
                @Override
                public void onNoUpdate() {
                    binding.btnCheckUpdates.setText("Check for updates");
                    binding.btnCheckUpdates.setEnabled(true);
                    Toast.makeText(SettingsActivity.this,
                            "You're on the latest version ✓", Toast.LENGTH_SHORT).show();
                }
                @Override
                public void onCheckFailed() {
                    binding.btnCheckUpdates.setText("Check for updates");
                    binding.btnCheckUpdates.setEnabled(true);
                    Toast.makeText(SettingsActivity.this,
                            "Couldn't reach GitHub — check your connection", Toast.LENGTH_SHORT).show();
                }
            });
        });

        binding.tvGithubRepo.setText(
                UpdateChecker.GITHUB_USER + "/" + UpdateChecker.GITHUB_REPO);
    }

    // ── Sync settings ────────────────────────────────────────────
    private void setupSyncSettings() {
        binding.switchSyncOnSave.setChecked(prefs.getBoolean(SyncManager.KEY_SYNC_ON_SAVE, true));
        binding.switchSyncOnNetwork.setChecked(prefs.getBoolean(SyncManager.KEY_SYNC_ON_NETWORK, true));
        binding.switchSyncNotif.setChecked(prefs.getBoolean(SyncManager.KEY_SYNC_NOTIF, true));

        String[] intervals = {"Off","Every 5 min","Every 15 min","Every 30 min","Every hour"};
        int[] intervalVals = {0, 5, 15, 30, 60};
        ArrayAdapter<String> ia = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, intervals);
        binding.spinnerSyncInterval.setAdapter(ia);
        int cur = prefs.getInt(SyncManager.KEY_SYNC_INTERVAL, 5);
        for (int i = 0; i < intervalVals.length; i++) if (intervalVals[i] == cur) { binding.spinnerSyncInterval.setText(intervals[i], false); break; }

        String[] staleOpts = {"Off","3 days","7 days","14 days","30 days"};
        int[] staleVals    = {0, 3, 7, 14, 30};
        ArrayAdapter<String> sa = new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, staleOpts);
        binding.spinnerStaleDays.setAdapter(sa);
        int curS = prefs.getInt(SyncManager.KEY_STALE_DAYS, 7);
        for (int i = 0; i < staleVals.length; i++) if (staleVals[i] == curS) { binding.spinnerStaleDays.setText(staleOpts[i], false); break; }

        binding.btnSaveSyncSettings.setOnClickListener(v -> {
            String intStr = binding.spinnerSyncInterval.getText().toString();
            String stlStr = binding.spinnerStaleDays.getText().toString();
            int iv = 5, sv = 7;
            for (int i = 0; i < intervals.length; i++) if (intervals[i].equals(intStr)) { iv = intervalVals[i]; break; }
            for (int i = 0; i < staleOpts.length; i++) if (staleOpts[i].equals(stlStr)) { sv = staleVals[i]; break; }
            prefs.edit()
                    .putBoolean(SyncManager.KEY_SYNC_ON_SAVE,    binding.switchSyncOnSave.isChecked())
                    .putBoolean(SyncManager.KEY_SYNC_ON_NETWORK, binding.switchSyncOnNetwork.isChecked())
                    .putBoolean(SyncManager.KEY_SYNC_NOTIF,      binding.switchSyncNotif.isChecked())
                    .putInt(SyncManager.KEY_SYNC_INTERVAL, iv)
                    .putInt(SyncManager.KEY_STALE_DAYS, sv)
                    .apply();
            SyncManager.getInstance(this).startTimer();
            Toast.makeText(this, "Sync settings saved", Toast.LENGTH_SHORT).show();
        });
    }

    // ── Purpose list ─────────────────────────────────────────────
    private void setupPurposesList() {
        purposeAdapter = new PurposeAdapter(this::showEditPurposeDialog, this::confirmDeletePurpose);
        binding.recyclerPurposes.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerPurposes.setAdapter(purposeAdapter);

        ItemTouchHelper.Callback cb = new ItemTouchHelper.SimpleCallback(
                ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
            @Override
            public boolean onMove(@androidx.annotation.NonNull RecyclerView rv,
                                  @androidx.annotation.NonNull RecyclerView.ViewHolder from,
                                  @androidx.annotation.NonNull RecyclerView.ViewHolder to) {
                purposeAdapter.moveItem(from.getAdapterPosition(), to.getAdapterPosition());
                return true;
            }
            @Override public void onSwiped(@androidx.annotation.NonNull RecyclerView.ViewHolder vh, int d) {}
            @Override public void clearView(@androidx.annotation.NonNull RecyclerView rv, @androidx.annotation.NonNull RecyclerView.ViewHolder vh) {
                super.clearView(rv, vh);
                List<TripPurpose> items = purposeAdapter.getCurrentList();
                for (int i = 0; i < items.size(); i++) repository.updatePurposeOrder(items.get(i).id, i);
            }
        };
        new ItemTouchHelper(cb).attachToRecyclerView(binding.recyclerPurposes);
        repository.getAllPurposes().observe(this, purposes -> purposeAdapter.submitList(purposes));
    }

    private void setupAddPurpose() {
        final String[] selectedCat = {"business"};
        binding.btnCatBusiness.setSelected(true);
        binding.btnCatBusiness.setOnClickListener(v -> { selectedCat[0]="business"; binding.btnCatBusiness.setSelected(true); binding.btnCatPersonal.setSelected(false); binding.btnCatMedical.setSelected(false); });
        binding.btnCatPersonal.setOnClickListener(v -> { selectedCat[0]="personal"; binding.btnCatBusiness.setSelected(false); binding.btnCatPersonal.setSelected(true); binding.btnCatMedical.setSelected(false); });
        binding.btnCatMedical.setOnClickListener(v ->  { selectedCat[0]="medical";  binding.btnCatBusiness.setSelected(false); binding.btnCatPersonal.setSelected(false); binding.btnCatMedical.setSelected(true); });

        binding.btnAddPurpose.setOnClickListener(v -> {
            String label = binding.etNewPurpose.getText().toString().trim();
            if (TextUtils.isEmpty(label)) { binding.etNewPurpose.setError("Enter a label"); return; }
            repository.getPurposeCount(count -> {
                TripPurpose p = new TripPurpose(label, selectedCat[0], count);
                repository.insertPurpose(p, id -> runOnUiThread(() -> {
                    binding.etNewPurpose.setText("");
                    Toast.makeText(this, "Added: " + label, Toast.LENGTH_SHORT).show();
                }));
            });
        });
    }

    private void showEditPurposeDialog(TripPurpose purpose) {
        android.widget.EditText et = new android.widget.EditText(this);
        et.setText(purpose.label);
        new AlertDialog.Builder(this)
                .setTitle("Rename purpose")
                .setView(et)
                .setPositiveButton("Save", (d, w) -> {
                    String v = et.getText().toString().trim();
                    if (!TextUtils.isEmpty(v)) { purpose.label = v; repository.updatePurpose(purpose); }
                })
                .setNegativeButton("Cancel", null).show();
    }

    private void confirmDeletePurpose(TripPurpose purpose) {
        new AlertDialog.Builder(this)
                .setTitle("Delete purpose?")
                .setMessage("\"" + purpose.label + "\" will be removed.")
                .setPositiveButton("Delete", (d, w) -> repository.deletePurpose(purpose.id))
                .setNegativeButton("Cancel", null).show();
    }

    // ── Sheets settings ──────────────────────────────────────────
    private void setupSheetsSettings() {
        binding.etSpreadsheetId.setText(prefs.getString(SheetsHelper.KEY_SPREADSHEET_ID, ""));
        binding.etSheetName.setText(prefs.getString(SheetsHelper.KEY_SHEET_NAME, "Trips"));
        binding.btnSaveSheetsSettings.setOnClickListener(v -> {
            String id   = binding.etSpreadsheetId.getText().toString().trim();
            String name = binding.etSheetName.getText().toString().trim();
            if (TextUtils.isEmpty(name)) name = "Trips";
            prefs.edit().putString(SheetsHelper.KEY_SPREADSHEET_ID, id).putString(SheetsHelper.KEY_SHEET_NAME, name).apply();
            Toast.makeText(this, "Sheets settings saved", Toast.LENGTH_SHORT).show();
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}
