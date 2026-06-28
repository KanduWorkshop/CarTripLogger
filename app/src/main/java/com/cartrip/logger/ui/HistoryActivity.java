package com.cartrip.logger.ui;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.cartrip.logger.data.TripRepository;
import com.cartrip.logger.databinding.ActivityHistoryBinding;
import com.cartrip.logger.util.CsvExporter;

import java.io.File;
import java.util.concurrent.Executors;

public class HistoryActivity extends AppCompatActivity {

    private ActivityHistoryBinding binding;
    private TripRepository repository;
    private TripAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHistoryBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Trip History");
        }

        repository = new TripRepository(this);
        adapter = new TripAdapter();

        binding.recyclerTrips.setLayoutManager(new LinearLayoutManager(this));
        binding.recyclerTrips.setAdapter(adapter);

        repository.getAllTrips().observe(this, trips -> {
            adapter.submitList(trips);
            if (trips != null) {
                double total = 0;
                for (var t : trips) total += t.getDistance();
                binding.tvTotalKm.setText(
                        String.format(java.util.Locale.getDefault(),
                                "%d trips  ·  %.0f km total", trips.size(), total));
            }
        });

        binding.btnExportCsv.setOnClickListener(v -> exportCsv());
    }

    private void exportCsv() {
        repository.getAllTripsSync(trips -> {
            CsvExporter.export(this, trips, new CsvExporter.ExportCallback() {
                @Override
                public void onSuccess(String filePath) {
                    runOnUiThread(() -> {
                        Toast.makeText(HistoryActivity.this,
                                "Exported to " + filePath, Toast.LENGTH_LONG).show();
                        // Offer to share the file
                        File file = new File(filePath);
                        Uri uri = FileProvider.getUriForFile(
                                HistoryActivity.this,
                                "com.cartrip.logger.fileprovider",
                                file);
                        Intent shareIntent = new Intent(Intent.ACTION_SEND);
                        shareIntent.setType("text/csv");
                        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
                        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                        startActivity(Intent.createChooser(shareIntent, "Share Trip Log"));
                    });
                }

                @Override
                public void onError(String message) {
                    runOnUiThread(() ->
                            Toast.makeText(HistoryActivity.this,
                                    "Export failed: " + message, Toast.LENGTH_SHORT).show());
                }
            });
        });
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
