package com.cartrip.logger.ui;

import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cartrip.logger.R;
import com.cartrip.logger.data.TripRepository;
import com.cartrip.logger.databinding.ActivityRecordsBinding;
import com.cartrip.logger.model.VehicleRecord;

public class RecordsActivity extends AppCompatActivity {

    private ActivityRecordsBinding binding;
    private TripRepository repository;
    private RecordAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRecordsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Fuel & Maintenance");
        }

        repository = new TripRepository(this);
        adapter = new RecordAdapter(this::onEditRecord, this::onDeleteRecord);

        binding.recyclerRecords.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerRecords.setAdapter(adapter);

        repository.getAllRecords().observe(this, records -> {
            adapter.submitList(records);
            binding.tvEmpty.setVisibility(records == null || records.isEmpty() ? View.VISIBLE : View.GONE);
        });

        binding.btnAddFuel.setOnClickListener(v ->
                RecordEditBottomSheet.newAddFuel().show(getSupportFragmentManager(), "add_fuel"));
        binding.btnAddMaint.setOnClickListener(v ->
                RecordEditBottomSheet.newAddMaintenance().show(getSupportFragmentManager(), "add_maint"));
    }

    private void onEditRecord(VehicleRecord record) {
        RecordEditBottomSheet.newEdit(record)
                .show(getSupportFragmentManager(), "edit_record");
    }

    private void onDeleteRecord(VehicleRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("Delete record?")
                .setMessage("This cannot be undone.")
                .setPositiveButton("Delete", (d, w) -> {
                    repository.deleteRecord(record.id);
                    Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) { finish(); return true; }
        return super.onOptionsItemSelected(item);
    }
}
