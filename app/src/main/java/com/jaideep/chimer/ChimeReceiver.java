package com.jaideep.chimer;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ChimeReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        // Start the ChimeService to speak the time and schedule the next chime
        Intent serviceIntent = new Intent(context, ChimeService.class);
        serviceIntent.setAction(ChimeService.ACTION_CHIME);
        context.startForegroundService(serviceIntent);
    }
}

