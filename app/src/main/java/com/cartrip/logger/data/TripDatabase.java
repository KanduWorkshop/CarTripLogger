package com.cartrip.logger.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.cartrip.logger.model.Trip;
import com.cartrip.logger.model.TripPurpose;
import com.cartrip.logger.model.VehicleRecord;

@Database(
    entities = {Trip.class, VehicleRecord.class, TripPurpose.class},
    version = 2,
    exportSchema = false
)
public abstract class TripDatabase extends RoomDatabase {

    private static volatile TripDatabase INSTANCE;

    public abstract TripDao tripDao();
    public abstract VehicleRecordDao vehicleRecordDao();
    public abstract TripPurposeDao tripPurposeDao();

    public static TripDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TripDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                            context.getApplicationContext(),
                            TripDatabase.class,
                            "trip_database"
                    )
                    .fallbackToDestructiveMigration()
                    .build();
                }
            }
        }
        return INSTANCE;
    }
}
