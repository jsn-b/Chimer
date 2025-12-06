package com.jaideep.chimer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class BootReceiver extends BroadcastReceiver {

    private static final String PREFS_NAME = "ChimeAppPrefs";
    private static final String IS_SERVICE_ENABLED = "isServiceEnabled";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent.getAction() != null && intent.getAction().equals(Intent.ACTION_BOOT_COMPLETED)) {
            // Check if the service was enabled before reboot
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            boolean isServiceEnabled = prefs.getBoolean(IS_SERVICE_ENABLED, false);

            // Restart the service if it was enabled
            if (isServiceEnabled) {
                Intent serviceIntent = new Intent(context, ChimeService.class);
                context.startForegroundService(serviceIntent);
            }
        }
    }
}
