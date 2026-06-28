package com.cartrip.logger.data;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.cartrip.logger.model.Trip;
import com.cartrip.logger.model.TripPurpose;
import com.cartrip.logger.model.VehicleRecord;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TripRepository {

    private final TripDao tripDao;
    private final VehicleRecordDao recordDao;
    private final TripPurposeDao purposeDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    public TripRepository(Context context) {
        TripDatabase db = TripDatabase.getInstance(context);
        tripDao = db.tripDao();
        recordDao = db.vehicleRecordDao();
        purposeDao = db.tripPurposeDao();
    }

    // ── Trips ────────────────────────────────────────────────────
    public void insertTrip(Trip trip, LongCallback cb) {
        executor.execute(() -> { long id = tripDao.insertTrip(trip); if (cb != null) cb.onResult(id); });
    }
    public void updateTrip(Trip trip) { executor.execute(() -> tripDao.updateTrip(trip)); }
    public void deleteTrip(long id)   { executor.execute(() -> tripDao.deleteTrip(id)); }
    public LiveData<List<Trip>> getAllTrips() { return tripDao.getAllTrips(); }
    public void getAllTripsSync(ListCallback<Trip> cb) { executor.execute(() -> cb.onResult(tripDao.getAllTripsSync())); }
    public void getLatestTrip(SingleCallback<Trip> cb) { executor.execute(() -> cb.onResult(tripDao.getLatestTrip())); }
    public void getUnsyncedTrips(ListCallback<Trip> cb) { executor.execute(() -> cb.onResult(tripDao.getUnsyncedTrips())); }
    public void getUnsyncedCount(IntCallback cb) { executor.execute(() -> cb.onResult(tripDao.getUnsyncedCount())); }
    public void getLastSyncedTimestamp(LongCallback cb) { executor.execute(() -> cb.onResult(tripDao.getLastSyncedTimestamp())); }
    public void markSynced(long id) { executor.execute(() -> tripDao.markSynced(id)); }

    // ── Vehicle Records ──────────────────────────────────────────
    public void insertRecord(VehicleRecord r, LongCallback cb) {
        executor.execute(() -> { long id = recordDao.insert(r); if (cb != null) cb.onResult(id); });
    }
    public void updateRecord(VehicleRecord r) { executor.execute(() -> recordDao.update(r)); }
    public void deleteRecord(long id)         { executor.execute(() -> recordDao.delete(id)); }
    public LiveData<List<VehicleRecord>> getAllRecords() { return recordDao.getAll(); }
    public void getAllRecordsSync(ListCallback<VehicleRecord> cb) { executor.execute(() -> cb.onResult(recordDao.getAllSync())); }
    public void getRecordById(long id, SingleCallback<VehicleRecord> cb) { executor.execute(() -> cb.onResult(recordDao.getById(id))); }

    // ── Purposes ─────────────────────────────────────────────────
    public void insertPurpose(TripPurpose p, LongCallback cb) {
        executor.execute(() -> { long id = purposeDao.insert(p); if (cb != null) cb.onResult(id); });
    }
    public void updatePurpose(TripPurpose p) { executor.execute(() -> purposeDao.update(p)); }
    public void deletePurpose(long id)       { executor.execute(() -> purposeDao.delete(id)); }
    public LiveData<List<TripPurpose>> getAllPurposes() { return purposeDao.getAll(); }
    public void getAllPurposesSync(ListCallback<TripPurpose> cb) { executor.execute(() -> cb.onResult(purposeDao.getAllSync())); }
    public void getPurposeCount(IntCallback cb) { executor.execute(() -> cb.onResult(purposeDao.count())); }
    public void updatePurposeOrder(long id, int order) { executor.execute(() -> purposeDao.updateOrder(id, order)); }

    // ── Callbacks ────────────────────────────────────────────────
    public interface LongCallback   { void onResult(long value); }
    public interface IntCallback    { void onResult(int value); }
    public interface SingleCallback<T> { void onResult(T item); }
    public interface ListCallback<T>   { void onResult(List<T> items); }
}
