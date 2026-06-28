package com.cartrip.logger;

import android.app.Application;

import com.cartrip.logger.data.TripRepository;
import com.cartrip.logger.model.TripPurpose;
import com.cartrip.logger.util.SyncManager;

import java.util.concurrent.Executors;

/**
 * Application class — seeds default purposes on first install,
 * then starts the background sync timer.
 */
public class CarTripApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        seedDefaultPurposes();
        SyncManager.getInstance(this).startTimer();
    }

    private void seedDefaultPurposes() {
        Executors.newSingleThreadExecutor().execute(() -> {
            TripRepository repo = new TripRepository(this);
            // Only seed if table is empty (first install)
            repo.getPurposeCount(count -> {
                if (count > 0) return;
                String[] seeds = getResources().getStringArray(R.array.default_purposes);
                for (int i = 0; i < seeds.length; i++) {
                    String[] parts = seeds[i].split("\\|");
                    String label = parts[0];
                    String cat   = parts.length > 1 ? parts[1] : "personal";
                    repo.insertPurpose(new TripPurpose(label, cat, i), null);
                }
            });
        });
    }
}
