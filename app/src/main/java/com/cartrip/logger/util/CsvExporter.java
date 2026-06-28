package com.cartrip.logger.util;

import android.content.Context;
import android.os.Environment;
import android.util.Log;

import com.cartrip.logger.model.Trip;
import com.opencsv.CSVWriter;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CsvExporter {

    private static final String TAG = "CsvExporter";

    public interface ExportCallback {
        void onSuccess(String filePath);
        void onError(String message);
    }

    /**
     * Export all trips to a CSV file in the Downloads folder.
     * Returns the file path via callback.
     */
    public static void export(Context context, List<Trip> trips, ExportCallback callback) {
        File downloadsDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (downloadsDir == null) {
            // Fallback to internal storage
            downloadsDir = context.getFilesDir();
        }

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
        String fileName = "trips_" + timestamp + ".csv";
        File file = new File(downloadsDir, fileName);

        try (CSVWriter writer = new CSVWriter(new FileWriter(file))) {

            // Header
            writer.writeNext(new String[]{
                    "Date", "Time", "Start KM", "End KM", "Distance KM", "Purpose", "Notes"
            });

            // Rows
            for (Trip trip : trips) {
                writer.writeNext(new String[]{
                        trip.date,
                        trip.time,
                        String.format(Locale.getDefault(), "%.1f", trip.startKm),
                        trip.endKm > 0 ? String.format(Locale.getDefault(), "%.1f", trip.endKm) : "",
                        trip.getDistance() > 0 ? String.format(Locale.getDefault(), "%.1f", trip.getDistance()) : "",
                        trip.purpose,
                        trip.notes != null ? trip.notes : ""
                });
            }

            Log.d(TAG, "CSV exported to: " + file.getAbsolutePath());
            callback.onSuccess(file.getAbsolutePath());

        } catch (IOException e) {
            Log.e(TAG, "CSV export failed: " + e.getMessage());
            callback.onError(e.getMessage());
        }
    }
}
