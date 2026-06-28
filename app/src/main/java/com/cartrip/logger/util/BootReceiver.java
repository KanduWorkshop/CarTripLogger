package com.cartrip.logger.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * On boot: restart the background sync timer so it survives reboots.
 * Tasker also uses this package to send NEW_TRIP intents.
 *
 * Tasker Task setup:
 *   Action: Send Intent → com.cartrip.logger.NEW_TRIP
 *   Target: Activity
 *   Package: com.cartrip.logger
 *   Class:   com.cartrip.logger.ui.MainActivity
 *
 * Trigger: BT Connected to car stereo / Power Connected
 */
public class BootReceiver extends BroadcastReceiver {

    private static final String TAG = "BootReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            Log.d(TAG, "Boot complete — restarting sync timer");
            SyncManager.getInstance(context).startTimer();
        }
    }
}
