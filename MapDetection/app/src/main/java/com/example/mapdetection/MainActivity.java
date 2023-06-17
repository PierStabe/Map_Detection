package com.example.mapdetection;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.location.Location;
import android.media.MediaRecorder;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Looper;
import android.telephony.CellInfo;
import android.telephony.CellInfoLte;
import android.telephony.CellSignalStrength;
import android.telephony.PhoneStateListener;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.Toast;

import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.ui.lte.LteFragment;
import com.example.mapdetection.ui.noise.NoiseFragment;
import com.example.mapdetection.ui.wifi.WifiFragment;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContract;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.menu.ActionMenuItemView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Observer;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.preference.PreferenceManager;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;
import androidx.work.WorkRequest;

import com.example.mapdetection.databinding.ActivityMainBinding;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;


public class MainActivity extends AppCompatActivity implements
        OnMapReadyListener, OnMapReadyCallback, GoogleMap.OnMyLocationButtonClickListener, MainActivityInterface {

    private ActivityMainBinding binding;
    final static String LANGUAGE_KEY = "language"; // Key of the App Language Preference
    final static String NOTIFICATIONS_KEY = "notifications"; // Key of the App Notifications Preference
    final static String X_MEASUREMENTS_KEY = "measurementsNum"; // Key of the App Measurements Num Preference
    final static String N_INTERVAL_KEY = "measurementsInterval"; // Key of the App Measurements Interval Preference
    final static String LOCATION_KEY = "location"; // Key of the App Location Preference

    private TakeSignalStrength actualFragment;
    static SharedPreferences sharedPreferences;

    private static final int RECORD_AUDIO_PERMISSION_CODE = 1; // Identify the request of Record AUDIO
    private static final int FINE_LOCATION_PERMISSION_CODE = 2; // Identify the request of LOCATION
    private static final int POST_NOTIFICATIONS_PERMISSION_CODE = 3; // Identify the request of NOTIFICATION

    private boolean btnMeasurementClicked = false;
    private static FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;
    private static Location actualLocation;
    private boolean isMyLocationEnabled; // Flag for location enablement

    /**
     * Access point for data and functionality management of the map.
     * This object is retrieved from SupportMapFragment
     */
    private static GoogleMap map;

    public static int getPOST_NOTIFICATIONS_PERMISSION_CODE() { return POST_NOTIFICATIONS_PERMISSION_CODE; }

    public static String getLANGUAGE_KEY() {
        return LANGUAGE_KEY;
    }

    public static String getNOTIFICATIONS_KEY() {
        return NOTIFICATIONS_KEY;
    }

    public static String getLOCATION_KEY() {
        return LOCATION_KEY;
    }


    public static String getX_MEASUREMENTS_KEY() {
        return X_MEASUREMENTS_KEY;
    }

    public static String getN_INTERVAL_KEY() {
        return N_INTERVAL_KEY;
    }

    public static GoogleMap getMap() { return map; }

    public static Location getActualLocation() {
        return actualLocation;
    }

    public static SharedPreferences getSharedPreferences() { return sharedPreferences; }


    ActivityResultLauncher<Intent> intentLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                /**
                  callback to get the Intent Result
                  check if settings are changed, coming back from Settings Activity
                **/
                @Override
                public void onActivityResult(ActivityResult result) {

                    if (result.getResultCode() == RESULT_OK) {
                        Log.d("onActivityResult", "Result OK");
                        if (result.getData().getExtras() != null) {
                            if (result.getData().getExtras().getString("language") != null) {
                                // a new Language has been set
                                String newLanguage = result.getData().getExtras().getString("language");
                                Log.d("EXTRAS", newLanguage);
                                // refresh activity
                                recreate();
                            }
                        }
                    } else {
                        Log.d("onActivityResult", "!! RESULT NOT OK !!");
                    }
                }
            });


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // remove the default title bar
        supportRequestWindowFeature(Window.FEATURE_NO_TITLE);

        /* Init Shared Preferences */
        sharedPreferences = PreferenceManager.getDefaultSharedPreferences(getBaseContext());


        /* Create the Notification Channel (if not exists) */
        createNotificationsChannel();


        /* Set the WorkManager */
        // todo: to delete, WorkManager will schedule Workers only when user set Background Measurements in Settings
        setWorkManager();


        /* Set Locale Language */
        changeLocale();

        // Links the xml layout with java code
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot()); // Show the layout on UI


        BottomNavigationView navView = findViewById(R.id.nav_view);
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupWithNavController(binding.navView, navController);
        // Listener called when a fragment is visualized or hidden
        navController.addOnDestinationChangedListener(new NavController.OnDestinationChangedListener() {
            @Override
            public void onDestinationChanged(@NonNull NavController navController, @NonNull NavDestination navDestination, @Nullable Bundle bundle) {
                Log.d("FRAGMENT", String.valueOf(navDestination.getLabel()));
            }
        });


        // Getting an handle on the fragment. GetMapAsync() sets the callback on the fragment,
        // with the onMapReady() method of the OnMapReadyCallback interface
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);


        // Settings Button
        ActionMenuItemView btnSettings = findViewById(R.id.settingsBtn);
        btnSettings.setOnClickListener(v -> {
            //Intent i = new Intent(this, SettingsActivity.class);
            //startActivity(i);

            // start an Intent For Result to load Settings Activity
            Intent i = new Intent();
            ComponentName componentName =
                    new ComponentName(getApplicationContext(), SettingsActivity.class);
            i.setComponent(componentName);
            intentLauncher.launch(i);
        });


        // New Measurement Btn
        binding.newMeasurementBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                // get the navigationFragment
                Fragment navigationFragment = getSupportFragmentManager().getPrimaryNavigationFragment();
                // get the actual Fragment from the navigationFragment
                actualFragment = (TakeSignalStrength) navigationFragment.getChildFragmentManager().getPrimaryNavigationFragment();


                // check dateTime of the last measurement
                if( checkLastMeasurementDateTime(actualFragment) ) {
                    btnMeasurementClicked = true;
                    // Check if location-permission is already granted, otherwise permission must be requested to user
                    if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                        requestAccessFineLocationPermission();
                    } else {
                        // check if it is the Noise Fragment, if yes check also Audio Permission
                        if (actualFragment.getSignalName().equals(getString(R.string.title_noise))) {
                            // Check if audio-permission is already granted
                            if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                                requestRecordAudioPermission();
                            } else {
                                // take a new Measurement: call method defined in the fragment loaded
                                actualFragment.getSignalStrength();
                            }
                        } else {
                            // take a new Measurement: call method defined in the fragment loaded
                            actualFragment.getSignalStrength();
                        }

                    }
                }
            }
        });

    }


    /**
     * This method set the Locale Settings
     */
    public void changeLocale() {
        String new_language = sharedPreferences.getString(LANGUAGE_KEY, "en");
        Log.d("CHANGE LOCALE", new_language);

        Locale locale = new Locale(new_language);
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.locale = locale;
        config.setLayoutDirection(locale);
        getResources().updateConfiguration(config, getResources().getDisplayMetrics());
    }

    /**
     * create Notification Channel, if not exists
     */
    public void createNotificationsChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager = getSystemService(NotificationManager.class);
            CharSequence name = "notificationServiceChannel";

            if(notificationManager.getNotificationChannel("notificationServiceChannel") != null){
                Log.d("NOTIFICATIONS CHANNEL", "Already Exists");
            } else {
                String description = "Whatever";
                int importance = NotificationManager.IMPORTANCE_DEFAULT;
                NotificationChannel channel = new NotificationChannel(name.toString(), name, importance);
                channel.setDescription(description);
                notificationManager.createNotificationChannel(channel);

                Log.d("NOTIFICATIONS CHANNEL", "Created");
            }
        }
    }



    /**
     * WorkManager for Background Measurements:
     * schedule WorkRequest
     */
    public void setWorkManager() {
        Log.d("WORK MANAGER", "scheduling worker");

        // todo: check if location permission id granted
        // todo: check if notification permission is granted
        // todo: if the user can set the periodic interval time, when settings change delete the old worker and set the new

        //String TAG_WORK = "NewMeasurementWork";

        // create the WorkRequest
        // PeriodicWorkRequest: schedule work 1 time every minute with 10-seconds tolerance
        PeriodicWorkRequest measurementsWorkRequest = new PeriodicWorkRequest.Builder(NewMeasurementWorker.class,
                15, TimeUnit.MINUTES,
                5, TimeUnit.MINUTES)
                .build();


        // enqueue the WorkRequest to the WorkManager
        //WorkManager.getInstance(getApplicationContext()).enqueue(measurementsWorkRequest);
        WorkManager.getInstance(getApplicationContext()).enqueueUniquePeriodicWork("BackgroundMeasurements", ExistingPeriodicWorkPolicy.KEEP, measurementsWorkRequest);

        // check worker status
        WorkManager.getInstance(getApplicationContext()).getWorkInfoByIdLiveData(measurementsWorkRequest.getId())
                .observe(this, new Observer<WorkInfo>() {
                    @Override
                    public void onChanged(@Nullable WorkInfo workInfo) {
                        if (workInfo != null) {
                            Log.d("WORKER STATUS", "Status changed to : " + workInfo.getState());

                        }
                    }
                });

    }



    public static Date getActualDateTime() {
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        Date date = new Date();
        String formattedDate = dateFormat.format(date);
        String formattedTime = timeFormat.format(date);
        return date;
    }


    /**
     * This method allows to request the permission to use fine location of the device
     */
    private void requestAccessFineLocationPermission() {
        // Check if it should show the user a dialog to explain him why this permission is requested.
        // This happen when the user denied the permission before and he click on the button to get wifi signal strength again

        if (ActivityCompat.shouldShowRequestPermissionRationale(MainActivity.this, Manifest.permission.ACCESS_FINE_LOCATION)) {
            Log.d("LOCATION REQUEST", "Show Alert Message");

            new android.app.AlertDialog.Builder(this)
                    .setTitle(R.string.locationPermissionTitle)
                    .setMessage(R.string.locationPermissionMess)
                    .setPositiveButton("Ok", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            Log.d("LOCATION REQUEST", "User Clicked Ok: Send Request");
                            ActivityCompat.requestPermissions(MainActivity.this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, FINE_LOCATION_PERMISSION_CODE);
                        }
                    })
                    .setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                        }
                    }).create().show();
        }
        // If user never denied the permission before (first time), it show a dialog to accept/deny the permission
        else {
            Log.d("LOCATION REQUEST", "Send Request");
            ActivityCompat.requestPermissions(MainActivity.this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, FINE_LOCATION_PERMISSION_CODE);
        }
    }


    /**
     * Callback associated to a Permission Request
     **/
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == FINE_LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // user has granted the permission to access Fine Location
                Log.d("LOCATION", "Permission Granted");
                Toast.makeText(getApplicationContext(), getString(R.string.permissionGranted), Toast.LENGTH_SHORT).show();
            } else {
                // user has denied the permission to access Fine Location
                Log.d("LOCATION", "Permission Denied");
                if (btnMeasurementClicked) {
                    btnMeasurementClicked = false;
                    Toast.makeText(getApplicationContext(), getString(R.string.permissionDenied), Toast.LENGTH_SHORT).show();
                }
            }
        }

    }


    /**
     * This method allows to request the permission to use microphone
     */
    private void requestRecordAudioPermission() {
        // Check if it should show the user a dialog to explain him why this permission is requested.
        // This happen when the user denied the permission before and he click on the button to record audio again
        if (ActivityCompat.shouldShowRequestPermissionRationale(MainActivity.this, Manifest.permission.RECORD_AUDIO)) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle(R.string.audioPermissionTitle)
                    .setMessage(R.string.audioPermissionMess)
                    .setPositiveButton("Ok", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            ActivityCompat.requestPermissions(MainActivity.this, new String[]{Manifest.permission.RECORD_AUDIO}, RECORD_AUDIO_PERMISSION_CODE);
                        }
                    })
                    .setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            dialog.dismiss();
                        }
                    }).create().show();
        }
        // If user never denied the permission before (first time), it show a dialog to accept/deny the permission
        else {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.RECORD_AUDIO}, RECORD_AUDIO_PERMISSION_CODE);
        }
    }




    @Override
    protected void onStart() {
        Log.d("START", "");
        super.onStart();
    }


    @Override
    protected void onRestart() {
        super.onRestart();
        Log.d("RESTART", "Check Localization Permission");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.d("RESTART", "Send Request");
            requestAccessFineLocationPermission();
        }
    }


    @Override
    protected void onResume() {
        super.onResume();
        startLocationUpdates();
        updateUiBasedOnPermission();
    }


    /**
     * Allows to start Location updates
     */
    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationRequest = new LocationRequest();
        locationRequest.setInterval(1000);
        locationRequest.setFastestInterval(500);
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        /* when location updates are received, update the actualLocation */
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult != null) {
                    for (Location location : locationResult.getLocations()) {
                        actualLocation = location;
                        notifyFragments();
                        Log.d("Location", "UPDATING LOCATION INFO: " + location.getLatitude() + " - " + location.getLongitude());
                    }
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper()); // Location Updates in interval of 1 second
    }


    @Override
    protected void onPause() {
        super.onPause();
        stopLocationUpdates();
    }


    /**
     * Allows to stop Location updates
     */
    private void stopLocationUpdates() {
        fusedLocationClient.removeLocationUpdates(locationCallback);
    }


    /**
     * Method of OnMapReadyCallback interface that allows to manage events and interaction with the user
     */
    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        map = googleMap;
        map.getUiSettings().setMyLocationButtonEnabled(true);
        map.setMaxZoomPreference(17.0f);
        map.setMinZoomPreference(3.0f);
        map.setOnMyLocationButtonClickListener(this);


        // Check if location-permission is already granted, otherwise permission must be requested to user
        Log.d("ONCREATE", "Check Localization Permission");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.d("ONCREATE", "Request Localization Permission !!");
            requestAccessFineLocationPermission();
        }
        else {
            startLocationUpdates();
            map.setMyLocationEnabled(true);

        }
    }


    /**
     * Notify Fragments with OnMapReadyListener when map is ready
     * The map must be initialized first in onCreated() and then passed a reference to fragments
     */
    private void notifyFragments() {
        FragmentManager fragmentManager = getSupportFragmentManager();
        Fragment navHostFragment = fragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main);
        if (navHostFragment != null && navHostFragment.getChildFragmentManager() != null) {
            for (Fragment fragment : navHostFragment.getChildFragmentManager().getFragments()) {
                if (fragment instanceof OnMapReadyListener) {
                    ((OnMapReadyListener) fragment).onMapReady(map);
                    if (fragment instanceof WifiFragment) { ((WifiFragment) fragment).setUserLocation(actualLocation); }
                    else if (fragment instanceof NoiseFragment) { ((NoiseFragment) fragment).setUserLocation(actualLocation); }
                    else { ((LteFragment) fragment).setUserLocation(actualLocation); }
                }
            }
        }
    }


    private boolean checkLocationPermission() {
        return (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
                || (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) ;
    }


    /**
     * This method is invoked when touching the "Location button"
     */
    @Override
    public boolean onMyLocationButtonClick() {
        Toast.makeText(this, "Getting your location", Toast.LENGTH_SHORT).show();
        // Return false so that we don't consume the event and the default behavior still occurs
        // (the camera animates to the user's current position).
        return false;
    }

    /**
     * This method allows to update UI based on Location permission changes.
     * It checks if location permission are enabled or not and sets the enabling of the localization
     * (in case hiding the "My Location Btn")
     */
    private void updateUiBasedOnPermission() {
        isMyLocationEnabled = checkLocationPermission();
        if (map != null)
            map.setMyLocationEnabled(isMyLocationEnabled);
    }



    /**
     * Check if the user can take a new measurement, check the INTERVAL of time passed from the last measurement
     * of this signal in that area
     * **/
    // TODO: add check on the area
    public boolean checkLastMeasurementDateTime(TakeSignalStrength actualFragment) {
        // get N val: min interval from a measurement to another
        String n_val = sharedPreferences.getString(N_INTERVAL_KEY, "5");
        Log.d("N INTERVAL", n_val);

        DbData lastData = actualFragment.getLastData();
        Log.d("LAST DATA DATETIME", String.valueOf(lastData.getDateTime()));

        Date actualDateTime = getActualDateTime();

        // check dates differs of at least n_val Minutes
        Calendar calendar1 = Calendar.getInstance();
        calendar1.setTime(lastData.getDateTime());

        Calendar calendar2 = Calendar.getInstance();
        calendar2.setTime(actualDateTime);

        // add n_val min to dateTime of the last measurement
        calendar1.add(Calendar.MINUTE, Integer.parseInt(n_val));


        if (calendar1.before(calendar2)) {
            return true;
        } else {
            Toast.makeText(getApplicationContext(), getString(R.string.waitingInterval), Toast.LENGTH_SHORT).show();
            return false;
        }
    }


    // TODO: SPLIT IN LEVELS, NOT BEFORE SAVING IN THE DB, BUT WHEN I HAVE TO DRAW THE GRID
    // todo: questo metodo viene richiamato dai Fragment, per la suddivisione dei dati dei sensori in livelli e individuazione colore
    // todo: adattare il metodo in modo che restituisca i valori / suddividere i valori in base a Lat Lng... in base alla griglia mgrs
    /**
     * This method get a list of values of a specific signal and
     * split this values in range and match with a color
     * **/
    public void splitDataInRange(List<? extends DbData> dataList, String signalName) {

        for(DbData data : dataList) {
            int category = -1;

            // convert data from dB to rangeVal
            switch (signalName) {
                case "Wifi": {
                    category = WifiManager.calculateSignalLevel(data.getVal().intValue(), 5); // levels: 0-4
                    category += 1; // levels: 1-5
                    break;
                }
                case "LTE": {
                    category = SensorRange.classifySignalVal(SensorRange.getLteRange(), data.getVal().intValue());
                    break;
                }
                case "Noise": {
                    category = SensorRange.classifySignalVal(SensorRange.getNoiseRange(), data.getVal().intValue());
                    break;
                }
            }

            // match the rangeVal with color
            if (category == -1) {
                Log.e("CATEGORY", "Error while splitting signal data in range");
            } else {
                Log.d("DATE TIME", String.valueOf(data.getDateTime()));
                Log.d("CATEGORY", String.valueOf(category));
                // match levels with colors
                String colorName = signalName + "_" + category;
                // id of the color
                int resourceId = getResources().getIdentifier(colorName, "color", getApplicationContext().getPackageName());
                // get the color by the id
                int color = getResources().getColor(resourceId);
                // todo: color the grid
                //text.setTextColor(color);
            }

        }
    }


}