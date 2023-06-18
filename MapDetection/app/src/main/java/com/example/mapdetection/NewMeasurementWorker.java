package com.example.mapdetection;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.mapdetection.ui.wifi.WifiFragment;

/**
 * Worker used to take automatic measurements in background
 * **/
public class NewMeasurementWorker extends Worker {

    MyLifecycleHandler myLifecycleHandler;

    public NewMeasurementWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        myLifecycleHandler = (MyLifecycleHandler) context.getApplicationContext();
    }

    @SuppressLint("MissingPermission")
    @NonNull
    @Override
    public Result doWork() {
        // operations that the worker has to do
        Log.d("WORKER", "Worker is doing its work!");
        // todo: take a new measurement

        
        // send a notification
        // check if the app is in foreground or in background
        boolean isAppInForeground = myLifecycleHandler.isAppInForeground();

        if (isAppInForeground) {
            Log.d("WORKER", "App in foreground!");

            // check notification settings
            boolean notifications = MainActivity.getSharedPreferences().getBoolean(MainActivity.getNOTIFICATIONS_KEY(), true);
            if (notifications) {
                // send the notification with a intent
                Intent sendNotification = new Intent(getApplicationContext(), SendNotificationService.class);
                getApplicationContext().startService(sendNotification);
            }

        }
        else {
            Log.d("WORKER", "App in background!");
            // build and send directly the notification

            // check notification settings
            boolean notifications = MainActivity.getSharedPreferences().getBoolean(MainActivity.getNOTIFICATIONS_KEY(), false);
            if (notifications) {
                Log.d("WORKER", "Send a new Notification!");
                NotificationCompat.Builder mBuilder = new NotificationCompat.Builder
                        (getApplicationContext(), "notificationServiceChannel")
                        .setSmallIcon(R.drawable.ic_launcher_round)
                        .setContentTitle(this.getApplicationContext().getString(R.string.notificationTitle))
                        .setContentText(this.getApplicationContext().getString(R.string.notificationText))
                        .setVibrate(new long[]{1000, 1000})
                        .setAutoCancel(true) // notification go away when tapped
                        .setPriority(NotificationCompat.PRIORITY_DEFAULT);

                // Send Notification to the NotificationManager
                NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
                notificationManager.notify(0, mBuilder.build());
            }
            else {
                Log.d("WORKER", "Notifications are disabled!");
            }


        }


        return Result.success();
    }
}
