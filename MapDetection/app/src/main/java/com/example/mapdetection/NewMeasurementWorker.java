package com.example.mapdetection;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Application;
import android.app.job.JobInfo;
import android.app.job.JobScheduler;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.media.MediaRecorder;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.telephony.CellInfo;
import android.telephony.CellInfoLte;
import android.telephony.CellSignalStrength;
import android.telephony.PhoneStateListener;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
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

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;
import com.example.mapdetection.ui.wifi.WifiFragment;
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
    private boolean newWifiMeasurementTaken = false;
    private boolean newLteMeasurementTaken = false;
    private boolean newNoiseMeasurementTaken = false;
    private boolean error = false;
    private MyDbProvider myDbProvider;

    private FusedLocationProviderClient fusedLocationClient;
    private Location currentLocation = null;
    private Date currentDate = null;

    /*
    The PhoneStateListener object, used to capture the lte signal level, notifies every change of
    the signal level constantly. This variable is a flag to capture the signal only the first time. See constructor
     */
    private boolean isSignalCaptured;


    public NewMeasurementWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
        myLifecycleHandler = (MyLifecycleHandler) context.getApplicationContext();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(context);
        Application application = (Application) context.getApplicationContext();
        myDbProvider = new MyDbProvider(application);
        isSignalCaptured = false;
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


        if(location)
        {
            Log.d("WORKER", "LOCATION ENABLED, Take a new Measurement");
            // get current location
            getCurrentLocation();
            // get current date
            getActualDateTime();

            // check signal enabled (signal that the user has enabled in Background Measurement Settings)
            boolean isWifiEnabled = sharedPrefs.getBoolean(WIFI_BACK_KEY, false);
            boolean isLteEnabled = sharedPrefs.getBoolean(LTE_BACK_KEY, false);
            boolean isNoiseEnabled = sharedPrefs.getBoolean(NOISE_BACK_KEY, false);

            // take measurement
            if(isWifiEnabled) {
                Log.d("WORKER", "WIFI SETTINGS ENABLED");
                wifiMeasurement(isAppInForeground, notifications);
            } else {
                newWifiMeasurementTaken = true;
            }
            /*
            if(isLteEnabled) {
                Log.d("WORKER", "LTE SETTINGS ENABLED");
                lteMeasurement(isAppInForeground, notifications);
            } else {
                newLteMeasurementTaken = true;
            }
             */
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
                        Log.d("WORKER", "App in  background!");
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

                wifiManager.startScan();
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
                    Log.d("WORKER", "Wifi Measurement saved");
                } catch (Exception e) {
                    Log.e("WORKER", "Wifi Measurement NOT saved");
                }

                newWifiMeasurementTaken = true;
            } else { // Wifi is not enabled on the device, notification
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

        if (isSignalCaptured) {
            return; // Signal already captured
        }

        TelephonyManager telephonyManager = (TelephonyManager) super.getApplicationContext().getSystemService(Context.TELEPHONY_SERVICE);
        if (telephonyManager != null) {
            telephonyManager.listen(new PhoneStateListener() {
                @Override
                public void onSignalStrengthsChanged(SignalStrength signalStrength) {
                    super.onSignalStrengthsChanged(signalStrength);
                    if (!isSignalCaptured) {
                        Log.d("LTE dBm", String.valueOf(signalStrength.getEvdoDbm()));

                        // SAVE THE NEW MEASUREMENT IN DB
                        while (currentLocation == null || currentDate == null) {
                            //Log.d("WORKER", "waiting fot location updates...");
                        }

                        try {
                            myDbProvider.insertLteData(new LteData((double) signalStrength.getEvdoDbm(), currentLocation.getLatitude(), currentLocation.getLongitude(), currentDate));
                            Log.d("WORKER", "Lte Measurement saved");
                        }
                        catch (Exception e){
                            Log.e("WORKER", "Lte Measurement NOT saved");
                        }

                        newLteMeasurementTaken = true;
                        isSignalCaptured = true; // change flag value, signal captured
                        telephonyManager.listen(null, PhoneStateListener.LISTEN_NONE); // Deregister the listener to stop listening for signal changes
                    }
                }
            }, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS);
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

            } else {
                Log.d("WORKER", "FOREGROUND_SERVICE Permission Not granted");
            }
        }
    }
}
