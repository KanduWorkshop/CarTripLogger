package com.cartrip.logger.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.cartrip.logger.model.VehicleRecord;

import java.util.List;

@Dao
public interface VehicleRecordDao {

    @Insert
    long insert(VehicleRecord record);

    @Update
    void update(VehicleRecord record);

    @Query("SELECT * FROM vehicle_records ORDER BY timestamp DESC")
    LiveData<List<VehicleRecord>> getAll();

    @Query("SELECT * FROM vehicle_records ORDER BY timestamp DESC")
    List<VehicleRecord> getAllSync();

    @Query("SELECT * FROM vehicle_records WHERE id = :id")
    VehicleRecord getById(long id);

    @Query("DELETE FROM vehicle_records WHERE id = :id")
    void delete(long id);
}
