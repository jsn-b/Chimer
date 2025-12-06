package com.jaideep.chimer;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

import androidx.core.content.ContextCompat;

public class ChimeTileService extends TileService {

    // Use the exact same keys as MainActivity
    private static final String PREFS_NAME = "ChimeAppPrefs";
    private static final String IS_SERVICE_ENABLED = "isServiceEnabled";

    @Override
    public void onStartListening() {
        super.onStartListening();
        // When the user pulls down the shade, check the SAVED state, not just isRunning
        updateTile();
    }

    @Override
    public void onClick() {
        super.onClick();

        // 1. Get current state from Prefs (Source of Truth)
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean currentSavedState = prefs.getBoolean(IS_SERVICE_ENABLED, false);

        // 2. Determine new state
        boolean newState = !currentSavedState;

        // 3. Save the new state immediately
        prefs.edit().putBoolean(IS_SERVICE_ENABLED, newState).apply();

        // 4. Perform the Action
        Intent serviceIntent = new Intent(this, ChimeService.class);

        if (newState) {
            // Turn ON
            ContextCompat.startForegroundService(this, serviceIntent);
            Toast.makeText(this, "Chimer started", Toast.LENGTH_SHORT).show();
        } else {
            // Turn OFF
            stopService(serviceIntent);
            Toast.makeText(this, "Chimer stopped", Toast.LENGTH_SHORT).show();
        }
        updateTileState(newState);
    }

    private void updateTile() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean isEnabled = prefs.getBoolean(IS_SERVICE_ENABLED, false);
        updateTileState(isEnabled);
    }

    private void updateTileState(boolean isActive) {
        Tile tile = getQsTile();
        if (tile == null) return;

        tile.setLabel("Time Chimer");

        if (isActive) {
            tile.setState(Tile.STATE_ACTIVE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle("On");
            }
        } else {
            tile.setState(Tile.STATE_INACTIVE);
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle("Off");
            }
        }
        tile.updateTile();
    }
}