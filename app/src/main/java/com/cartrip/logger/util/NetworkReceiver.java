package com.cartrip.logger.util;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.util.Log;

/**
 * Fires when network connectivity changes.
 * On connect → tells SyncManager to retry unsynced trips.
 *
 * Register in AndroidManifest (for system-wide wake) AND
 * dynamically in MainActivity (for foreground responsiveness).
 */
public class NetworkReceiver extends BroadcastReceiver {

    private static final String TAG = "NetworkReceiver";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!ConnectivityManager.CONNECTIVITY_ACTION.equals(intent.getAction())) return;

        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return;

        NetworkInfo info = cm.getActiveNetworkInfo();
        boolean connected = (info != null && info.isConnected());

        if (connected) {
            Log.d(TAG, "Network available — triggering sync");
            SyncManager.getInstance(context).syncOnNetworkAvailable();
        }
    }
}
