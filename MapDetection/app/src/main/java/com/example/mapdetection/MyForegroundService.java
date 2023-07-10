package com.example.mapdetection;

import android.Manifest;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.preference.PreferenceManager;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.NoiseData;

import java.util.Date;

public class MyForegroundService extends Service {
    private static final int NOTIFICATION_ID = 10;
    private static final long DELAY_DURATION = 4000; // duration of the foreground service
    MediaRecorder mediaRecorder;
    long timeLeftInMillisecond = 4000; // Duration of the noise recording
    double averageAmplitude = 0;
    int RegCount = 0;

    private Handler handler;
    private Runnable runnable;
    private Location currentLocation = null;
    private Date currentDate = null;
    private MyDbProvider myDbProvider;

    private final static String SHARING_KEY = "sharingData"; // Key of Sharing Data Preference
    private boolean shareDataEnabled = false;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("SERVICE", "started");

        Context applicationContext = getApplicationContext();
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(applicationContext);
        shareDataEnabled = sharedPrefs.getBoolean(SHARING_KEY, false);

        // Set the notification as a Foreground Service
        startForeground(NOTIFICATION_ID, createNotification());


        Application application = (Application) getApplicationContext();
        myDbProvider = new MyDbProvider(application);


        // Get location
        if (checkBackgroundLocationPermission()) {
            LocationManager locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            LocationListener locationListener = new LocationListener() {
                @Override
                public void onLocationChanged(Location location) {
                    // Updating location
                    currentLocation = location;
                    Log.d("SERVICE", "current location obtained: " + currentLocation);
                }
                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override
                public void onProviderEnabled(String provider) {}
                @Override
                public void onProviderDisabled(String provider) {}
            };

            // Location update required
            locationManager.requestSingleUpdate(LocationManager.GPS_PROVIDER, locationListener, null);

            currentLocation = locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER);
            Log.d("SERVICE", "current location obtained: " + currentLocation);
        }

        currentDate = MainActivity.getActualDateTime();
        Log.d("SERVICE", "date time obtained from MainActivity: " + currentDate);

        // get Noise Measurements
        mediaRecorder = new MediaRecorder();
        mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
        mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
        mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);

        // getExternalCacheDir() returns the path of the external cache directory of this app. In this directory are stored temporary files
        String fileName = getApplicationContext().getExternalCacheDir().getAbsolutePath() + "/testAudio.3gp";
        mediaRecorder.setOutputFile(fileName);

        try {
            mediaRecorder.prepare();
            mediaRecorder.start();
            Log.d("SERVICE", "mediaRecorder started");
        }
        catch (Exception e) {
            e.printStackTrace();
            Log.d("SERVICE", "mediaRecorder NOT started");
        }


        // Handler of the service, used to stop it
        handler = new Handler();
        runnable = new Runnable() {
            @Override
            public void run() {
                int amplitude = mediaRecorder.getMaxAmplitude();
                double amplitudeDb = 20 * Math.log10((double) Math.abs(amplitude));

                if (amplitude != 0) {
                    averageAmplitude += amplitudeDb;
                    RegCount++;
                }
                Log.d("SERVICE", "NOISE: " + String.valueOf(amplitudeDb));

                // check if timer is ended
                if (timeLeftInMillisecond <= 0) {
                    // Calculate the noise average level
                    averageAmplitude /= RegCount;
                    Log.d("SERVICE", "NOISE Avarage: " + Math.round(averageAmplitude));

                    while (currentLocation == null || currentDate == null) {
                        //Log.d("SERVICE", "waiting fot location updates...");
                    }

                    // SAVE THE NEW MEASUREMENT IN DB
                    try {
                        myDbProvider.insertNoiseData(new NoiseData(averageAmplitude, currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                        if(shareDataEnabled) {
                            myDbProvider.insertRemoteNoiseData(new NoiseData(averageAmplitude, currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                        }
                        Log.d("SERVICE", "Noise Measurement saved");
                    } catch (Exception e) {
                        Log.e("SERVICE", "Noise Measurement NOT saved");
                    }


                    // Reset values
                    mediaRecorder.stop();
                    mediaRecorder.release();
                    mediaRecorder = null;
                    averageAmplitude = 0;
                    RegCount = 0;
                    timeLeftInMillisecond = 4000;

                    // stop the service and remove the notification
                    NotificationManager notificationManager = getSystemService(NotificationManager.class);
                    notificationManager.cancel(NOTIFICATION_ID);
                    stopForeground(true);
                    stopSelf(); // stop the service
                    Log.d("SERVICE", "STOPPED");
                }
                else {
                    handler.postDelayed(this, 500);
                    timeLeftInMillisecond -= 500;
                    Log.d("SERVICE", "time left: " + timeLeftInMillisecond);
                }
            }
        };

        // start the timer
        handler.postDelayed(runnable, timeLeftInMillisecond);
    }


    private boolean checkBackgroundLocationPermission() {
        return (ActivityCompat.checkSelfPermission(super.getApplicationContext(), Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }


    private Notification createNotification() {

        // Create the notification channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            String channelId = "myForegroundServiceChannel";
            String channelName = "My Foreground Service Channel";
            NotificationChannel channel = new NotificationChannel(channelId, channelName, NotificationManager.IMPORTANCE_DEFAULT);
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            notificationManager.createNotificationChannel(channel);
        }
        Log.d("SERVICE", "Notification Channel build");

        // Create the Intent to start the app when the notification is clicked
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        Log.d("SERVICE", "Pending Intent build");

        // Create the notification
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, "myForegroundServiceChannel")
                .setSmallIcon(R.drawable.ic_launcher_round)
                .setContentTitle(getString(R.string.backgroundMeasurement))
                .setContentText(getString(R.string.automaticNoiseRelevament))
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true);

        Log.d("SERVICE", "Notification build");

        return builder.build();
    }


    @Override
    public void onDestroy() {
        super.onDestroy();

        if (mediaRecorder != null) {
            mediaRecorder.stop();
            mediaRecorder.release();
            mediaRecorder = null;
            Log.d("SERVICE", "mediaRecorder released");
        }
    }

}
