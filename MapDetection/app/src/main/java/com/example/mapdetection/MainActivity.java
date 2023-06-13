package com.example.mapdetection;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.Toast;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.menu.ActionMenuItemView;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.preference.PreferenceManager;

import com.example.mapdetection.databinding.ActivityMainBinding;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    final static String LANGUAGE_KEY = "language"; // Key of the App Language Preference
    final static String NOTIFICATIONS_KEY = "notifications"; // Key of the App Notifications Preference
    final static String N_MEASUREMENTS_KEY = "measurementsNum"; // Key of the App Measurements Num Preference
    final static String X_INTERVAL_KEY = "measurementsInterval"; // Key of the App Measurements Interval Preference
    final static String SENSOR_KEY = "sensor"; // Key of the Sensor Preference: Sensor Chosen to see in the Map
    static String sensorVal; // Actual Sensor Chosen
    static SharedPreferences sharedPreferences;

    private static final int RECORD_AUDIO_PERMISSION_CODE = 1; // Identify the request of Record AUDIO
    private static final int FINE_LOCATION_PERMISSION_CODE = 2; // Identify the request of LOCATION
    private static final int FINE_NOTIFICATION_PERMISSION_CODE = 3; // Identify the request of NOTIFICATION

    public static String getLANGUAGE_KEY() {
        return LANGUAGE_KEY;
    }
    public static String getNOTIFICATIONS_KEY() {
        return NOTIFICATIONS_KEY;
    }

    public static String getN_MEASUREMENTS_KEY() {
        return N_MEASUREMENTS_KEY;
    }
    public static String getX_INTERVAL_KEY() {
        return X_INTERVAL_KEY;
    }



    ActivityResultLauncher<Intent> intentLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            new ActivityResultCallback<ActivityResult>() {
                /*
                  callback to get the Intent Result
                  check if settings are changed, coming back from Settings Activity
                */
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

        /* Set Locale Language */
        changeLocale();

        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        BottomNavigationView navView = findViewById(R.id.nav_view);
        NavController navController = Navigation.findNavController(this, R.id.nav_host_fragment_activity_main);
        NavigationUI.setupWithNavController(binding.navView, navController);

        // when the user change Fragment from the bottom menu, set the new Sensor chosen
        navController.addOnDestinationChangedListener(new NavController.OnDestinationChangedListener() {
            @Override
            public void onDestinationChanged(@NonNull NavController navController, @NonNull NavDestination navDestination, @Nullable Bundle bundle) {
                Log.d("FRAGMENT", String.valueOf(navDestination.getLabel()));
                sensorVal = navDestination.getLabel().toString();
            }
        });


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
                //Toast.makeText(getApplicationContext(), "Fare nuova misurazione " + sensorVal, Toast.LENGTH_LONG).show();
                showAlertMeasurement();
            }
        });
    }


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

    public void showAlertMeasurement() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(getString(R.string.newMeasurement) + " " + sensorVal);
        builder.setMessage(R.string.newMeasurementMess).setCancelable(false);

        // Confirm Btn
        builder.setPositiveButton(R.string.confirm, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // Manage the Request: Take the measurement of the Sensor Selected
                manageRequest();
            }
        });

        // Cancel Btn
        builder.setNegativeButton(R.string.cancel, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // nothing to do
                dialog.cancel();
            }
        });

        // Crea e mostra il popup
        AlertDialog alertDialog = builder.create();
        alertDialog.show();
    }


    private void manageRequest() {
        switch (sensorVal) {
            case "Wifi": {
                getWifiSignalStrength();
                break;
            }
            case "LTE": {
                break;
            }
            case "Noise": {
                break;
            }
            case "Rumore": {
                break;
            }
        }
    }

    /**
     * This method allows to obtain the average wifi signal strength value around the device
     */
    private void getWifiSignalStrength() {

        // Check if location-permission is already granted, otherwise permission must be requested to user
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestAccessFineLocationPermission();
        } else {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                if (wifiManager.isWifiEnabled()) { // If Wifi is not enabled on the device, a Toast message invites the user to activate it

                    List<ScanResult> wifiResultsList = wifiManager.getScanResults();
                    ArrayList<String> wifiSSID = new ArrayList<>();
                    double sumWifiLevel = 0.0;
                    int count = 0;

                    //SSID wifi identifier, the name
                    for (ScanResult scanResult : wifiResultsList) {
                        Log.d("WIFI", String.valueOf(scanResult));
                        /*
                        For each router wifi detected
                        Return the power of the signal measured in RSSI and divide this value in 5 levels.
                        RSSI = Receive Signal Strenght Indicator = wifi signal strength in dB
                         */
                        int level = WifiManager.calculateSignalLevel(scanResult.level, 5);

                        if (!wifiSSID.contains(scanResult.SSID)) { // To prevent a wifi from being scanned twice
                            wifiSSID.add(scanResult.SSID);
                            sumWifiLevel += level;
                            count++;
                            Log.d("WIFI SSID", String.valueOf(scanResult.SSID) + ": " + level + "/5");
                        }
                    }
                    Log.d("WIFI Average Signal", String.valueOf(sumWifiLevel / count));

                } else {
                    Toast.makeText(this, getString(R.string.wifiDisabled), Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, getString(R.string.wifiNotAvailable), Toast.LENGTH_SHORT).show();
            }
        }
    }


    /**
     * This method allows to request the permission to use fine location of the device
     */
    private void requestAccessFineLocationPermission() {
        // Check if it should show the user a dialog to explain him why this permission is requested.
        // This happen when the user denied the permission before and he click on the button to get wifi signal strength again
        if (ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_FINE_LOCATION)) {
            new android.app.AlertDialog.Builder(this)
                    .setTitle(R.string.permissionTitle)
                    .setMessage(R.string.permissionMess)
                    .setPositiveButton("Ok", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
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
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, FINE_LOCATION_PERMISSION_CODE);
        }

    }

    /**
     * Callback associated to a Permission Request
     */
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);

        if (requestCode == FINE_LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                // user has granted the permission to access Fine Location
                Log.d("LOCATION", "Permission Granted");
                manageRequest();
            } else {
                // user has denied the permission to access Fine Location
                Log.d("LOCATION", "Permission Denied");
            }
        }
    }

}