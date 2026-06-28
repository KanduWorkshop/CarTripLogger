package com.cartrip.logger.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.cartrip.logger.model.TripPurpose;

import java.util.List;

@Dao
public interface TripPurposeDao {

    @Insert
    long insert(TripPurpose purpose);

    @Update
    void update(TripPurpose purpose);

    @Query("SELECT * FROM trip_purposes ORDER BY sortOrder ASC, id ASC")
    LiveData<List<TripPurpose>> getAll();

    @Query("SELECT * FROM trip_purposes ORDER BY sortOrder ASC, id ASC")
    List<TripPurpose> getAllSync();

    @Query("SELECT COUNT(*) FROM trip_purposes")
    int count();

    @Query("DELETE FROM trip_purposes WHERE id = :id")
    void delete(long id);

    @Query("UPDATE trip_purposes SET sortOrder = :order WHERE id = :id")
    void updateOrder(long id, int order);
}
