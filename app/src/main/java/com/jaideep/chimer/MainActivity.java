package com.jaideep.chimer;


import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private Switch serviceSwitch;
    private TextView statusText;
    private TextView nextChimeText;
    private Button permissionButton;
    private static final String PREFS_NAME = "ChimeAppPrefs";
    private static final String IS_SERVICE_ENABLED = "isServiceEnabled";

    // Activity Result Launcher for requesting permissions
    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    checkBatteryOptimizations();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI components
        serviceSwitch = findViewById(R.id.service_switch);
        statusText = findViewById(R.id.status_text);
        nextChimeText = findViewById(R.id.next_chime_text);
        permissionButton = findViewById(R.id.permission_button);

        // Load the service state from SharedPreferences
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        boolean isServiceEnabled = prefs.getBoolean(IS_SERVICE_ENABLED, false);
        serviceSwitch.setChecked(isServiceEnabled);

        updateUI(isServiceEnabled);

        // Handle the switch state change
        serviceSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            toggleService(isChecked);
            saveServiceState(isChecked);
        });

        // Handle the permission button click
        permissionButton.setOnClickListener(v -> {
            requestPermissions();
            Toast.makeText(getApplicationContext(),"All required permissions are granted",Toast.LENGTH_SHORT).show();
        });

        requestPermissions(); // Request permissions on startup
    }

    // Toggles the ChimeService on or off
    private void toggleService(boolean enable) {
        Intent serviceIntent = new Intent(this, ChimeService.class);
        if (enable) {
            ContextCompat.startForegroundService(this, serviceIntent);
        } else {
            stopService(serviceIntent);
        }
        updateUI(enable);
    }

    // Updates the UI based on the service state
    private void updateUI(boolean isServiceEnabled) {
        if (isServiceEnabled) {
            statusText.setText("Service is running");
            statusText.setTextColor(ContextCompat.getColor(this, android.R.color.holo_green_dark));
            String nextChimeTime = getNextChimeTime();
            nextChimeText.setText(String.format("Next chime at: %s", nextChimeTime));
        } else {
            statusText.setText("Service is stopped");
            statusText.setTextColor(ContextCompat.getColor(this, android.R.color.holo_red_dark));
            nextChimeText.setText("Next chime at: --:--");
        }
    }

    // Calculates the time for the next chime
    private String getNextChimeTime() {
//        long currentTime = System.currentTimeMillis();
//        long nextHour = (currentTime / 3600000 + 1) * 3600000;

        Date currentDate = new Date();
        SimpleDateFormat sdf24 = new SimpleDateFormat("hh");
        int currentHour = Integer.parseInt(sdf24.format(currentDate));

        return currentHour+1+":00";
    }

    // Saves the service state in SharedPreferences
    private void saveServiceState(boolean isEnabled) {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        editor.putBoolean(IS_SERVICE_ENABLED, isEnabled);
        editor.apply();
    }

    // Requests necessary permissions
    private void requestPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS);
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (!getSystemService(android.app.AlarmManager.class).canScheduleExactAlarms()) {
                Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                startActivity(intent);
            } else {
                checkBatteryOptimizations();
            }
        } else {
            checkBatteryOptimizations();
        }
    }

    // Checks and requests to disable battery optimizations
    private void checkBatteryOptimizations() {
        String packageName = getPackageName();
        android.os.PowerManager pm = (android.os.PowerManager) getSystemService(POWER_SERVICE);
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            Intent intent = new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
            intent.setData(Uri.parse("package:" + packageName));
            startActivity(intent);
        }
    }
}

