package com.cartrip.logger.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * User-editable trip purpose — stored in Room so edits persist.
 * category: "business" | "personal" | "medical"
 */
@Entity(tableName = "trip_purposes")
public class TripPurpose {

    @PrimaryKey(autoGenerate = true)
    public long id;

    public String label;
    public String category;   // "business", "personal", "medical"
    public int sortOrder;

    public TripPurpose() {}

    public TripPurpose(String label, String category, int sortOrder) {
        this.label = label;
        this.category = category;
        this.sortOrder = sortOrder;
    }
}
