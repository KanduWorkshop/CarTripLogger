package com.cartrip.logger.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.cartrip.logger.model.Trip;

import java.util.List;

@Dao
public interface TripDao {

    @Insert
    long insertTrip(Trip trip);

    @Update
    void updateTrip(Trip trip);

    @Query("SELECT * FROM trips ORDER BY timestamp DESC")
    LiveData<List<Trip>> getAllTrips();

    @Query("SELECT * FROM trips ORDER BY timestamp DESC")
    List<Trip> getAllTripsSync();

    @Query("SELECT * FROM trips WHERE syncedToSheets = 0 ORDER BY timestamp ASC")
    List<Trip> getUnsyncedTrips();

    @Query("SELECT * FROM trips ORDER BY timestamp DESC LIMIT 1")
    Trip getLatestTrip();

    @Query("SELECT * FROM trips WHERE id = :id")
    Trip getTripById(long id);

    @Query("SELECT COUNT(*) FROM trips WHERE syncedToSheets = 0")
    int getUnsyncedCount();

    @Query("SELECT MAX(timestamp) FROM trips WHERE syncedToSheets = 1")
    long getLastSyncedTimestamp();

    @Query("UPDATE trips SET syncedToSheets = 1 WHERE id = :id")
    void markSynced(long id);

    @Query("DELETE FROM trips WHERE id = :id")
    void deleteTrip(long id);
}
