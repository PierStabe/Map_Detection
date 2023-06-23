package com.example.mapdetection;

import android.annotation.SuppressLint;
import android.app.Application;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Intent;
import android.location.Location;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.NoiseData;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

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

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        Log.d("SERVICE", "started");

        // Set the notification as a Foreground Service
        startForeground(NOTIFICATION_ID, createNotification());


        Application application = (Application) getApplicationContext();
        myDbProvider = new MyDbProvider(application);

        currentLocation = MainActivity.getActualLocation();
        Log.d("SERVICE", "current location obtained from MainActivity: " + currentLocation);
        currentDate = MainActivity.getActualDateTime();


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
            //error = true;
            //newNoiseMeasurementTaken = true;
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

                    // SAVE THE NEW MEASUREMENT IN DB
                    while (currentLocation == null || currentDate == null) {
                        //Log.d("SERVICE", "waiting fot location updates...");
                    }

                    try {
                        myDbProvider.insertNoiseData(new NoiseData(averageAmplitude, currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                        Log.d("SERVICE", "Noise Measurement saved");
                    } catch (Exception e) {
                        Log.e("SERVICE", "Noise Measurement NOT saved");
                    }

                    //newNoiseMeasurementTaken = true;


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
                .setAutoCancel(false);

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
