package com.cartrip.logger.util;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.cartrip.logger.model.Trip;
import com.google.api.client.extensions.android.http.AndroidHttp;
import com.google.api.client.googleapis.auth.oauth2.GoogleCredential;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.AppendValuesResponse;
import com.google.api.services.sheets.v4.model.ValueRange;

import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Handles appending trip rows to a Google Sheet.
 *
 * Setup:
 *  1. Create a Google Sheet and note its spreadsheet ID (from the URL)
 *  2. Share it with your Google account
 *  3. Enter the spreadsheet ID in the app Settings screen
 *
 * The sheet must have a header row:
 *  Date | Time | Start KM | End KM | Distance KM | Purpose | Notes
 */
public class SheetsHelper {

    private static final String TAG = "SheetsHelper";
    public static final String PREFS = "cartrip_prefs";
    public static final String KEY_SPREADSHEET_ID = "spreadsheet_id";
    public static final String KEY_SHEET_NAME = "sheet_name";

    private final Context context;

    public SheetsHelper(Context context) {
        this.context = context.getApplicationContext();
    }

    public String getSpreadsheetId() {
        return getPrefs().getString(KEY_SPREADSHEET_ID, "");
    }

    public String getSheetName() {
        return getPrefs().getString(KEY_SHEET_NAME, "Trips");
    }

    private SharedPreferences getPrefs() {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /**
     * Append a single trip row to the configured Google Sheet.
     * Must be called from a background thread.
     *
     * @param credential  GoogleCredential obtained from user sign-in token
     * @param trip        The trip to append
     * @return true if successful
     */
    public boolean appendTrip(GoogleCredential credential, Trip trip) {
        String spreadsheetId = getSpreadsheetId();
        if (spreadsheetId.isEmpty()) {
            Log.w(TAG, "No spreadsheet ID configured");
            return false;
        }

        try {
            Sheets service = new Sheets.Builder(
                    AndroidHttp.newCompatibleTransport(),
                    GsonFactory.getDefaultInstance(),
                    credential)
                    .setApplicationName("CarTripLogger")
                    .build();

            String range = getSheetName() + "!A:G";

            List<Object> row = Arrays.asList(
                    trip.date,
                    trip.time,
                    trip.startKm,
                    trip.endKm > 0 ? trip.endKm : "",
                    trip.getDistance() > 0 ? trip.getDistance() : "",
                    trip.purpose,
                    trip.notes != null ? trip.notes : ""
            );

            ValueRange body = new ValueRange()
                    .setValues(Collections.singletonList(row));

            AppendValuesResponse result = service.spreadsheets().values()
                    .append(spreadsheetId, range, body)
                    .setValueInputOption("USER_ENTERED")
                    .setInsertDataOption("INSERT_ROWS")
                    .execute();

            Log.d(TAG, "Appended row: " + result.getUpdates());
            return true;

        } catch (IOException e) {
            Log.e(TAG, "Failed to append to Sheets: " + e.getMessage());
            return false;
        }
    }

    /**
     * Build the header row for first-time sheet setup.
     */
    public boolean createHeaderRow(GoogleCredential credential) {
        String spreadsheetId = getSpreadsheetId();
        if (spreadsheetId.isEmpty()) return false;

        try {
            Sheets service = new Sheets.Builder(
                    AndroidHttp.newCompatibleTransport(),
                    GsonFactory.getDefaultInstance(),
                    credential)
                    .setApplicationName("CarTripLogger")
                    .build();

            String range = getSheetName() + "!A1:G1";

            List<Object> header = Arrays.asList(
                    "Date", "Time", "Start KM", "End KM", "Distance KM", "Purpose", "Notes"
            );

            ValueRange body = new ValueRange()
                    .setValues(Collections.singletonList(header));

            service.spreadsheets().values()
                    .update(spreadsheetId, range, body)
                    .setValueInputOption("RAW")
                    .execute();

            return true;

        } catch (IOException e) {
            Log.e(TAG, "Failed to create header: " + e.getMessage());
            return false;
        }
    }
}
