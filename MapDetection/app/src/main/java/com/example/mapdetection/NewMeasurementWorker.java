package com.example.mapdetection;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.media.MediaRecorder;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.telephony.CellInfo;
import android.telephony.CellInfoLte;
import android.telephony.CellSignalStrength;
import android.telephony.TelephonyManager;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.PreferenceManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Worker used to take automatic measurements in background
 * **/
public class NewMeasurementWorker extends Worker {

    private static final int WIFI_SCAN_JOB_ID = 1001;
    private static final int WIFI_SCAN_INTERVAL_MINUTES = 15;
    MediaRecorder mediaRecorder;
    long timeLeftInMillisecond = 4000; // Duration of the noise recording
    double averageAmplitude = 0;
    int RegCount = 0;
    Handler handler;
    Runnable runnable;

    MyLifecycleHandler myLifecycleHandler;
    final static String NOTIFICATIONS_KEY = "notifications"; // Key of the App Notifications Preference
    final static String LOCATION_KEY = "location"; // Key of the App Location Preference
    private final static String WIFI_BACK_KEY = "wifiAutomaticMeasurements"; // Key of Wifi Background Measurements
    private final static String LTE_BACK_KEY = "lteAutomaticMeasurements"; // Key of Lte Background Measurements
    private final static String NOISE_BACK_KEY = "noiseAutomaticMeasurements"; // Key of Noise Background Measurements
    private final static String SHARING_KEY = "sharingData"; // Key of Sharing Data Preference
    private boolean isWifiEnabled;
    private boolean isLteEnabled;
    private boolean isNoiseEnabled;

    private boolean newWifiMeasurementTaken = false;
    private boolean newLteMeasurementTaken = false;
    private boolean newNoiseMeasurementTaken = false;
    private boolean shareDataEnabled = false;
    private boolean error = false;
    private MyDbProvider myDbProvider;

    private FusedLocationProviderClient fusedLocationClient;
    private Location currentLocation = null;
    private Date currentDate = null;


    public NewMeasurementWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        myLifecycleHandler = (MyLifecycleHandler) context.getApplicationContext();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
        Application application = (Application) context.getApplicationContext();
        myDbProvider = new MyDbProvider(application);
    }


    @SuppressLint("MissingPermission")
    @NonNull
    @Override
    public Result doWork() {
        // operations that the worker has to do
        Log.d("WORKER", "Worker is doing its work!");


        // check if the app is in foreground or in background
        boolean isAppInForeground = myLifecycleHandler.isAppInForeground();

        // check location, audio and notification permission
        Context applicationContext = getApplicationContext();
        SharedPreferences sharedPrefs = PreferenceManager.getDefaultSharedPreferences(applicationContext);
        boolean notifications = sharedPrefs.getBoolean(NOTIFICATIONS_KEY, false);
        boolean location = checkBackgroundLocationPermission();
        boolean audio = checkAudioPermission();
        // check if the user wants to share data
        shareDataEnabled = sharedPrefs.getBoolean(SHARING_KEY, false);


        if(location) {

            Log.d("WORKER", "LOCATION ENABLED, Take a new Measurement");
            // get current location
            getCurrentLocation();
            // get current date
            getActualDateTime();

            // check signal enabled (signal that the user has enabled in Background Measurement Settings)
            isWifiEnabled = sharedPrefs.getBoolean(WIFI_BACK_KEY, false);
            isLteEnabled = sharedPrefs.getBoolean(LTE_BACK_KEY, false);
            isNoiseEnabled = sharedPrefs.getBoolean(NOISE_BACK_KEY, false);

            // take WIFI MEASUREMENT
            if(isWifiEnabled) {
                Log.d("WORKER", "WIFI SETTINGS ENABLED");
                wifiMeasurement(isAppInForeground, notifications);
            } else {
                newWifiMeasurementTaken = true;
            }

            // take LTE MEASUREMENT
            if(isLteEnabled) {
                Log.d("WORKER", "LTE SETTINGS ENABLED");
                lteMeasurement(isAppInForeground, notifications);
            } else {
                newLteMeasurementTaken = true;
            }

            // take NOISE MEASUREMENT
            if(isNoiseEnabled) {
                Log.d("WORKER", "NOISE SETTINGS ENABLED");
                if(audio) {
                    noiseMeasurement(isAppInForeground, notifications);
                } else {
                    newNoiseMeasurementTaken = true;
                }
            } else {
                newNoiseMeasurementTaken = true;
            }

            // wait that every measurements has been completed
            while(!newWifiMeasurementTaken || !newLteMeasurementTaken || !newNoiseMeasurementTaken){
                //Log.d("WORKER", "Waiting...");
            }

            // check if no error occurred
            if(!error) {
                // send notification
                if(notifications) {
                    Log.d("WORKER", "Notifications Enabled!");
                    if(isAppInForeground) {
                        Log.d("WORKER", "App in foreground!");
                        String notificationTitle = this.getApplicationContext().getString(R.string.notificationTitle);
                        String notificationText = this.getApplicationContext().getString(R.string.notificationText);
                        sendNotificationInForeground(notificationTitle, notificationText);
                    } else {
                        Log.d("WORKER", "App in background!");
                        buildAndSendNotification(this.getApplicationContext().getString(R.string.notificationTitle), this.getApplicationContext().getString(R.string.notificationText));
                        //buildAndSendNotification(this.getApplicationContext().getString(R.string.notificationTitle), "Location: " + currentLocation.getLatitude() + " " + currentLocation.getLongitude());

                    }
                }
            }

            currentLocation = null;
            currentDate = null;

        }
        else {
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


    private boolean checkBackgroundLocationPermission() {
        return (ActivityCompat.checkSelfPermission(super.getApplicationContext(), Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }


    private boolean checkAudioPermission() {
        return (ActivityCompat.checkSelfPermission(super.getApplicationContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED);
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
                        currentLocation = location;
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

    }


    public void getActualDateTime() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        Date date = new Date();
        String formattedDate = dateFormat.format(date);
        String formattedTime = timeFormat.format(date);
        currentDate = date;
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


    /**
     * Take a new Wifi Measurement
     * **/
    @SuppressLint("MissingPermission")
    public void wifiMeasurement(boolean isAppInForeground, boolean notifications) {
        WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager != null) { // Checks if wifi signal is available

            if (wifiManager.isWifiEnabled()) { // If Wifi is not enabled on the device, a notification invites the user to activate it

                List<ScanResult> wifiResultsList = wifiManager.getScanResults();
                Log.d("WORKER", "Wifi result num: " + wifiResultsList.size());
                double max = 1;

                //SSID wifi identifier, the name
                for (ScanResult scanResult : wifiResultsList) {
                    Log.d("WIFI", String.valueOf(scanResult));
                        /*
                        For each router wifi detected
                        Return the power of the signal measured in RSSI
                        RSSI = Receive Signal Strength Indicator = wifi signal strength in dB
                        scanResult.level: negative val (near 0, higher strength)
                         */

                    if (scanResult.level > max || max == 1) {
                        max = scanResult.level;
                    }
                }
                if (max == 1) {
                    Log.e("WIFI Error", "No result from WifiManager");
                } else {
                    Log.d("WIFI Max Signal", String.valueOf(max));
                }


                while (currentLocation == null || currentDate == null) {
                    //Log.d("WORKER", "waiting fot location updates...");
                }

                try {
                    myDbProvider.insertWifiData(new WifiData(max, currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                    if(shareDataEnabled) {
                        // save data also in remote db
                        Log.d("AUTOMATIC WIFI DATA", "TO SAVE ALSO IN REMOTE DB");
                        myDbProvider.insertRemoteWifiData(new WifiData(max, currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                    }
                    Log.d("WORKER", "Wifi Measurement saved");
                } catch (Exception e) {
                    Log.e("WORKER", "Wifi Measurement NOT saved: " + e);
                }

                newWifiMeasurementTaken = true;
            }
            else { // Wifi is not enabled on the device, notification
                error = true;
                newWifiMeasurementTaken = true;
                if (notifications) {
                    Log.d("WORKER", "Notifications Enabled!");
                    if (isAppInForeground) {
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

        } else { // Wifi signal not available, notification
            error = true;
            newWifiMeasurementTaken = true;
            if (notifications) {
                Log.d("WORKER", "Notifications Enabled!");
                if (isAppInForeground) {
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


    /**
     * Take a new Lte Measurement
     * **/
    @SuppressLint("MissingPermission")
    public void lteMeasurement(boolean isAppInForeground, boolean notifications) {

        TelephonyManager telephonyManager = (TelephonyManager) super.getApplicationContext().getSystemService(Context.TELEPHONY_SERVICE);
        if (telephonyManager != null) {
            List<CellInfo> cellInfoList = telephonyManager.getAllCellInfo();
            if (cellInfoList != null && !cellInfoList.isEmpty()) {
                CellInfo cellInfo = cellInfoList.get(0);
                if (cellInfo instanceof CellInfoLte) {
                    CellSignalStrength signalStrength = ((CellInfoLte) cellInfo).getCellSignalStrength();
                    Log.d("LTE dBm", String.valueOf(signalStrength.getDbm())); // decibel-milli watt (dBm)

                    // SAVE THE NEW MEASUREMENT IN DB (from a method in the main activity. We can't save data in db from a different thread but only in the UiThread)
                    while (currentLocation == null || currentDate == null) {
                        //Log.d("WORKER", "waiting fot location updates...");
                    }

                    try {
                        myDbProvider.insertLteData(new LteData((double) signalStrength.getDbm(), currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                        if(shareDataEnabled) {
                            // save data also in remote db
                            Log.d("AUTOMATIC LTE DATA", "TO SAVE ALSO IN REMOTE DB");
                            myDbProvider.insertRemoteLteData(new LteData((double) signalStrength.getDbm(), currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                        }
                        Log.d("WORKER", "Lte Measurement saved");
                    }
                    catch (Exception e){
                        Log.e("WORKER", "Lte Measurement NOT saved: " + e);
                    }

                    newLteMeasurementTaken = true;
                }
            }
        }

        else {
            error = true;
            newLteMeasurementTaken = true;
            if(notifications) {
                Log.d("WORKER", "Notifications Enabled!");
                if(isAppInForeground) {
                    Log.d("WORKER", "App in foreground!");
                    String notificationTitle = this.getApplicationContext().getString(R.string.notificationTitle);
                    String notificationText = this.getApplicationContext().getString(R.string.lteNotAvailable);
                    sendNotificationInForeground(notificationTitle, notificationText);
                } else {
                    Log.d("WORKER", "App in  background!");
                    buildAndSendNotification(this.getApplicationContext().getString(R.string.notificationTitle), this.getApplicationContext().getString(R.string.lteNotAvailable));
                }
            }
        }
    }


    /**
     * Take a new Noise Measurement
     * **/
    @SuppressLint("MissingPermission")
    public void noiseMeasurement(boolean isAppInForeground, boolean notifications) {

        if (isAppInForeground) { // Else we need a ForegroundService
            Log.d("WORKER", "APP IN FOREGROUND, new noise measurement");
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
                Log.d("WORKER", "mediaRecorder started");
            } catch (Exception e) {
                error = true;
                newNoiseMeasurementTaken = true;
                e.printStackTrace();
                Log.d("WORKER", "mediaRecorder NOT started");
            }

            /**
             * Android workers aren't executed in the main thread and they have not a loop cycle associated
             * To solve this problem, we use another Timer class which doesn't need a Looper,
             * We use Handler and its postDelayed() method
             */
            // Every half a second execute a noise registration to get noise average in the duration of the registration
            handler = new Handler(Looper.getMainLooper());
            runnable = new Runnable() {
                @Override
                public void run() {
                    int amplitude = mediaRecorder.getMaxAmplitude();
                    double amplitudeDb = 20 * Math.log10((double) Math.abs(amplitude));

                    if (amplitude != 0) {
                        averageAmplitude += amplitudeDb;
                        RegCount++;
                    }
                    Log.d("WORKER", "NOISE: " + String.valueOf(amplitudeDb));

                    // Checks if time is ended
                    if (timeLeftInMillisecond <= 0) {
                        // Calculate the noise average level
                        averageAmplitude /= RegCount;
                        Log.d("WORKER", "NOISE Avarage: " + Math.round(averageAmplitude));

                        // SAVE THE NEW MEASUREMENT IN DB
                        while (currentLocation == null || currentDate == null) {
                            //Log.d("WORKER", "waiting fot location updates...");
                        }

                        try {
                            myDbProvider.insertNoiseData(new NoiseData(averageAmplitude, currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                            if(shareDataEnabled) {
                                // save data also in remote db
                                Log.d("AUTOMATIC NOISE DATA", "TO SAVE ALSO IN REMOTE DB");
                                myDbProvider.insertRemoteNoiseData(new NoiseData(averageAmplitude, currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                            }
                            Log.d("WORKER", "Noise Measurement saved");
                        } catch (Exception e) {
                            Log.e("WORKER", "Noise Measurement NOT saved");
                        }

                        newNoiseMeasurementTaken = true;

                        // Reset values
                        mediaRecorder.stop();
                        mediaRecorder.release();
                        mediaRecorder = null;
                        averageAmplitude = 0;
                        RegCount = 0;
                        timeLeftInMillisecond = 4000;
                        Log.d("WORKER", "Noise Measurement terminated");
                    } else {
                        handler.postDelayed(this, 500);
                        timeLeftInMillisecond -= 500;
                    }
                }
            };

            // start the timer
            handler.postDelayed(runnable, timeLeftInMillisecond);

        }
        else {
            Log.d("WORKER", "APP IN BACKGROUND, new noise measurement");

            newNoiseMeasurementTaken = true;


            /** check if the Android Version is < 11 **/
            Log.d("ANDROID VERSION", String.valueOf(Build.VERSION.SDK_INT));
            Log.d("ANDROID 11", String.valueOf(Build.VERSION_CODES.R));
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
                /* version < 11 */
                if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.FOREGROUND_SERVICE) == PackageManager.PERMISSION_GRANTED) {
                    Log.d("WORKER", "FOREGROUND_SERVICE Permission granted");

                    // activate the Foreground Service
                    Context appContext = getApplicationContext();
                    Intent serviceIntent = new Intent(appContext, MyForegroundService.class);
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        appContext.startForegroundService(serviceIntent);
                    } else {
                        appContext.startService(serviceIntent);
                    }

                }
                else {
                    Log.d("WORKER", "FOREGROUND_SERVICE Permission Not granted");
                }
            } else {
                /* version >= 11 */
                Log.d("WORKER", "You can NOT take a Noise Measurement in Background!");
                // if the only measurements enabled is the Noise measurement, do not send the notification
                if(!isWifiEnabled && !isLteEnabled) {
                    error = true;
                }
            }

        }
    }
}
