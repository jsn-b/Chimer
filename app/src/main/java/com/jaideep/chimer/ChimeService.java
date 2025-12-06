package com.jaideep.chimer;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import androidx.core.app.NotificationCompat;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class ChimeService extends Service {

    private static final String TAG = "ChimeService";
    private static final int NOTIFICATION_ID = 1;
    private static final String CHANNEL_ID = "ChimeServiceChannel";
    public static final String ACTION_CHIME = "com.example.hourlychime.ACTION_CHIME";
    private MediaPlayer mediaPlayer;
    private static boolean running = false;


    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {

        Intent notificationIntent = new Intent(this, MainActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                this,
                0,
                notificationIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Chimer Running")
                .setContentText("Time will be read out each hour.")
                .setContentIntent(pendingIntent)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setSilent(true)
                .build();

        startForeground(NOTIFICATION_ID, notification);


        if (intent != null && ACTION_CHIME.equals(intent.getAction())) {
            // This method now plays an audio file instead of speaking
            playTimeAnnouncement();
        }

        scheduleNextChime();
        return START_STICKY;
    }

    private void scheduleNextChime() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, ChimeReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        calendar.add(Calendar.HOUR_OF_DAY, 1);

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
                }
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Could not schedule exact alarm.", e);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        // Release the media player if it's active
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
        // Cancel the next scheduled chime
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, ChimeReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(this, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmManager.cancel(pendingIntent);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    public static boolean isRunning() {
        return running;
    }


    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel serviceChannel = new NotificationChannel(
                    CHANNEL_ID,
                    "Hourly Chime Service Channel",
                    NotificationManager.IMPORTANCE_DEFAULT
            );
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(serviceChannel);
            }
        }
    }

    /**
     * Determines the current hour (1-12) and plays the corresponding audio file
     * from the res/raw directory, bypassing silent/DND modes.
     */
    public void playTimeAnnouncement() {
        // First, stop and release any existing MediaPlayer instance.
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }

        try {
            // 1. Get the current hour in 12-hour format (1-12) as a string.
            String currentHour = new SimpleDateFormat("h", Locale.getDefault()).format(new Date());

            // 2. Construct the resource name dynamically (e.g., "hour_6").
            String resourceName = "h_" + currentHour;
            int resourceId = getResources().getIdentifier(resourceName, "raw", getPackageName());

            if (resourceId == 0) {
                Log.e(TAG, "Audio file not found for resource name: " + resourceName);
                return;
            }

            mediaPlayer = new MediaPlayer();

            // 4. Set AudioAttributes to play on the ALARM stream to bypass silent/DND.
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build();
            mediaPlayer.setAudioAttributes(audioAttributes);

            // 5. Set the data source.
            Uri resourceUri = Uri.parse("android.resource://" + getPackageName() + "/" + resourceId);
            mediaPlayer.setDataSource(this, resourceUri);

            // 6. Release the MediaPlayer once playback is complete.
            mediaPlayer.setOnCompletionListener(mp -> {
                mp.release();
                mediaPlayer = null;
                Log.d(TAG, "Playback complete. MediaPlayer released.");
            });

            // 7. Prepare and start playback.
            mediaPlayer.prepare();
            mediaPlayer.start();
            Log.d(TAG, "Playing: " + resourceName);

        } catch (IOException e) {
            Log.e(TAG, "Error playing time announcement", e);
            if (mediaPlayer != null) {
                mediaPlayer.release();
                mediaPlayer = null;
            }
        }
    }
}
