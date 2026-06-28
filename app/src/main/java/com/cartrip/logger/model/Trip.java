package com.cartrip.logger.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "trips")
public class Trip {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public long timestamp;
    public String date;
    public String time;
    public double startKm;
    public double endKm;
    public double distanceKm;
    public String purpose;
    public String notes;
    public boolean syncedToSheets;

    public Trip() {}

    public Trip(long timestamp, String date, String time, double startKm, String purpose, String notes) {
        this.timestamp = timestamp;
        this.date = date;
        this.time = time;
        this.startKm = startKm;
        this.purpose = purpose;
        this.notes = notes;
        this.syncedToSheets = false;
    }

    public double getDistance() {
        if (endKm > startKm) return endKm - startKm;
        return distanceKm;
    }
}
