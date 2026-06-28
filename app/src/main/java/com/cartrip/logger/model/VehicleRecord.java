package com.cartrip.logger.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Covers both fuel fill-ups and maintenance entries.
 * Differentiated by the 'type' field: "fuel" or "maintenance".
 */
@Entity(tableName = "vehicle_records")
public class VehicleRecord {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String type;        // "fuel" or "maintenance"
    public long timestamp;
    public String date;
    public double odometerKm;

    // Fuel fields
    public double litres;
    public double pricePerLitre;
    public double totalCost;
    public String station;

    // Maintenance fields
    public String serviceType;
    public double serviceCost;
    public double nextServiceKm;
    public String notes;

    public VehicleRecord() {}
}
