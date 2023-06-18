package com.example.mapdetection;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.preference.PreferenceManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.mapdetection.model.entities.WifiData;
import com.example.mapdetection.ui.wifi.WifiFragment;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;

import java.util.List;

/**
 * Worker used to take automatic measurements in background
 * **/
public class NewMeasurementWorker extends Worker {

    MyLifecycleHandler myLifecycleHandler;
    final static String NOTIFICATIONS_KEY = "notifications"; // Key of the App Notifications Preference
    final static String LOCATION_KEY = "location"; // Key of the App Location Preference
    private final static String WIFI_BACK_KEY = "wifiAutomaticMeasurements"; // Key of Wifi Background Measurements
    private final static String LTE_BACK_KEY = "lteAutomaticMeasurements"; // Key of Lte Background Measurements
    private final static String NOISE_BACK_KEY = "noiseAutomaticMeasurements"; // Key of Noise Background Measurements

    private FusedLocationProviderClient fusedLocationClient;

    public NewMeasurementWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        myLifecycleHandler = (MyLifecycleHandler) context.getApplicationContext();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
    }

    @SuppressLint("MissingPermission")
    @NonNull
    @Override
    public Result doWork() {
        // operations that the worker has to do
        Log.d("WORKER", "Worker is doing its work!");

        // check if the app is in foreground or in background
        boolean isAppInForeground = myLifecycleHandler.isAppInForeground();

        // check location and notification permission
        Context applicationContext = getApplicationContext();
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(applicationContext);
        boolean location = sharedPrefs.getBoolean(LOCATION_KEY, false);
        boolean notifications = sharedPrefs.getBoolean(NOTIFICATIONS_KEY, false);

        if(location) {
            Log.d("WORKER", "LOCATION ENABLED, Take a new Measurement");
            // get current location
            getCurrentLocation();
            // check signal enabled (signal that the user has enabled in Background Measurement Settings)
            boolean isWifiEnabled = sharedPrefs.getBoolean(WIFI_BACK_KEY, false);
            boolean isLteEnabled = sharedPrefs.getBoolean(LTE_BACK_KEY, false);
            boolean isNoiseEnabled = sharedPrefs.getBoolean(NOISE_BACK_KEY, false);

            // take measurement and send notification
            if(isWifiEnabled) {
                Log.d("WORKER", "WIFI SETTINGS ENABLED");
                wifiMeasurement(isAppInForeground, notifications);
            }
            if(isLteEnabled) {
                Log.d("WORKER", "LTE SETTINGS ENABLED");
            }
            if(isNoiseEnabled) {
                Log.d("WORKER", "NOISE SETTINGS ENABLED");
            }

        } else {
            Log.d("WORKER", "LOCATION DISABLED, I can't take a new Measurement");

            if(notifications) {
                if(isAppInForeground) {
                    Log.d("WORKER", "App in foreground!");
                    String notificationTitle = this.getApplicationContext().getString(R.string.notificationTitle);
                    String notificationText = this.getApplicationContext().getString(R.string.locationPermissionMess);
                    sendNotificationInForeground(notificationTitle, notificationText);
                } else {
                    Log.d("WORKER", "App in background!");
                    buildAndSendNotification(this.getApplicationContext().getString(R.string.notificationTitle), this.getApplicationContext().getString(R.string.locationPermissionMess));
                }
            }
        }




        return Result.success();
    }



    @SuppressLint("MissingPermission")
    public void getCurrentLocation() {
        Log.d("WORKER", "GET LOCATION...");

        try {
            Task<Location> locationTask = fusedLocationClient.getLastLocation();
            locationTask.addOnSuccessListener(new OnSuccessListener<Location>() {
                @Override
                public void onSuccess(Location location) {
                    if (location != null) {
                        Log.d("WORKER", "LOCATION OBTAINED");

                        double latitude = location.getLatitude();
                        double longitude = location.getLongitude();
                        Log.d("WORKER", "CURRENT LOCATION: " + latitude + " - " + longitude);
                    }
                }
            }).addOnFailureListener(new OnFailureListener() {
                @Override
                public void onFailure(@NonNull Exception e) {
                    Log.d("WORKER", "LOCATION NOT OBTAINED");
                }
            });

        } catch (Exception e) {
            // Errore durante l'esecuzione del lavoro
            Log.e("WORKER", "EXCEPTION WHILE GETTING LOCATION");
        }



        /*
        LocationManager locationManager = (LocationManager) getApplicationContext().getSystemService(Context.LOCATION_SERVICE);
        try {
            // check if providers are enabled
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) || locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                Log.d("WORKER", "Providers Enabled..");

                // get location
                Location location = fusedLocationClient.getLastLocation().getResult();

                if (location != null) {
                    // get position coordinates
                    double latitude = location.getLatitude();
                    double longitude = location.getLongitude();

                    Log.d("WORKER", "CURRENT LOCATION: " + latitude + " - " + longitude);
                }
            } else {
                Log.d("WORKER", "Providers Disabled..");
            }
        } catch (SecurityException e) {
            Log.e("WORKER", e.toString());
            e.printStackTrace();
        }*/

    }


    /**
     * Take a new Wifi Measurement and send a Notification
     * **/
    @SuppressLint("MissingPermission")
    public void wifiMeasurement(boolean isAppInForeground, boolean notifications) {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager != null) {
            if (wifiManager.isWifiEnabled()) { // If Wifi is not enabled on the device, a Toast message invites the user to activate it

                //manageUserCurrentTile(); // Get mgrs coordinates

                List<ScanResult> wifiResultsList = wifiManager.getScanResults();
                double max = -1;

                //SSID wifi identifier, the name
                for (ScanResult scanResult : wifiResultsList) {
                    Log.d("WIFI", String.valueOf(scanResult));
                        /*
                        For each router wifi detected
                        Return the power of the signal measured in RSSI
                        RSSI = Receive Signal Strength Indicator = wifi signal strength in dB
                        scanResult.level: negative val (near 0, higher strength)
                         */

                    if(scanResult.level > max || max == -1) {
                        max = scanResult.level;
                    }
                }
                if(max == -1) {
                    Log.e("WIFI Error", "No result from WifiManager");
                } else {
                    Log.d("WIFI Max Signal", String.valueOf(max));
                }


                // todo: SAVE THE NEW MEASUREMENT IN DB
                //wifiViewModel.insertWifiData(new WifiData(max, actualLocation.getLatitude(), actualLocation.getLongitude(), date));


                // send notification
                if(notifications) {
                    Log.d("WORKER", "Notifications Enabled!");
                    if(isAppInForeground) {
                        Log.d("WORKER", "App in foreground!");
                        String notificationTitle = this.getApplicationContext().getString(R.string.notificationTitle);
                        String notificationText = this.getApplicationContext().getString(R.string.notificationText);
                        sendNotificationInForeground(notificationTitle, notificationText);
                    } else {
                        Log.d("WORKER", "App in  background!");
                        buildAndSendNotification(this.getApplicationContext().getString(R.string.notificationTitle), this.getApplicationContext().getString(R.string.notificationText));
                    }
                }
            } else {
                if(notifications) {
                    Log.d("WORKER", "Notifications Enabled!");
                    if(isAppInForeground) {
                        Log.d("WORKER", "App in foreground!");
                        String notificationTitle = this.getApplicationContext().getString(R.string.notificationTitle);
                        String notificationText = this.getApplicationContext().getString(R.string.wifiDisabled);
                        sendNotificationInForeground(notificationTitle, notificationText);
                    } else {
                        Log.d("WORKER", "App in  background!");
                        buildAndSendNotification(this.getApplicationContext().getString(R.string.notificationTitle), this.getApplicationContext().getString(R.string.wifiDisabled));
                    }
                }
            }
        } else {
            if(notifications) {
                Log.d("WORKER", "Notifications Enabled!");
                if(isAppInForeground) {
                    Log.d("WORKER", "App in foreground!");
                    String notificationTitle = this.getApplicationContext().getString(R.string.notificationTitle);
                    String notificationText = this.getApplicationContext().getString(R.string.wifiNotAvailable);
                    sendNotificationInForeground(notificationTitle, notificationText);
                } else {
                    Log.d("WORKER", "App in  background!");
                    buildAndSendNotification(this.getApplicationContext().getString(R.string.notificationTitle), this.getApplicationContext().getString(R.string.wifiNotAvailable));
                }
            }
        }
    }

    public void sendNotificationInForeground(String notificationTitle, String notificationText) {
        // send the notification with a Intent

        // put extra in the intent, to set title and text of the notification
        Bundle extras = new Bundle();
        extras.putString("title", notificationTitle);
        extras.putString("text", notificationText);

        Intent sendNotification = new Intent(getApplicationContext(), SendNotificationService.class);
        sendNotification.putExtras(extras);
        getApplicationContext().startService(sendNotification);
    }

    @SuppressLint("MissingPermission")
    public void buildAndSendNotification( String title, String text ) {
        NotificationCompat.Builder mBuilder = new NotificationCompat.Builder
                (getApplicationContext(), "notificationServiceChannel")
                .setSmallIcon(R.drawable.ic_launcher_round)
                .setContentTitle(title)
                .setContentText(text)
                .setVibrate(new long[]{1000, 1000})
                .setAutoCancel(true) // notification go away when tapped
                .setPriority(NotificationCompat.PRIORITY_DEFAULT);

        // Send Notification to the NotificationManager
        NotificationManagerCompat notificationManager = NotificationManagerCompat.from(getApplicationContext());
        notificationManager.notify(0, mBuilder.build());
    }





}
