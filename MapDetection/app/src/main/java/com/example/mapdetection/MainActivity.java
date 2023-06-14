package com.example.mapdetection;

import android.Manifest;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.media.MediaRecorder;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.telephony.CellInfo;
import android.telephony.CellInfoLte;
import android.telephony.CellSignalStrength;
import android.telephony.PhoneStateListener;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.widget.Toast;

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
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.preference.PreferenceManager;

import com.example.mapdetection.databinding.ActivityMainBinding;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.ListIterator;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    final static String LANGUAGE_KEY = "language"; // Key of the App Language Preference
    final static String NOTIFICATIONS_KEY = "notifications"; // Key of the App Notifications Preference
    final static String N_MEASUREMENTS_KEY = "measurementsNum"; // Key of the App Measurements Num Preference
    final static String X_INTERVAL_KEY = "measurementsInterval"; // Key of the App Measurements Interval Preference
    //final static String SENSOR_KEY = "sensor"; // Key of the Sensor Preference: Sensor Chosen to see in the Map
    static String sensorVal; // Actual Sensor Chosen
    static SharedPreferences sharedPreferences;

    private static final int RECORD_AUDIO_PERMISSION_CODE = 1; // Identify the request of Record AUDIO
    private static final int FINE_LOCATION_PERMISSION_CODE = 2; // Identify the request of LOCATION
    private static final int FINE_NOTIFICATION_PERMISSION_CODE = 3; // Identify the request of NOTIFICATION
    private MediaRecorder mediaRecorder;
    private long timeLeftInMillisecond = 4000; // Duration of the noise recording
    private int RegCount = 0; // Count the number of noise registration
    private double averageAmplitude = 0;
    private boolean btnMeasurementClicked = false;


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

        // Check if location-permission is already granted, otherwise permission must be requested to user
        Log.d("ONCREATE", "Check Localization Permission");
        //Log.d("PERMISSION in Manifest", String.valueOf(ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)));
        //Log.d("PERMISSION GRANTED", String.valueOf(PackageManager.PERMISSION_GRANTED));
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.d("ONCREATE", "Request Localization Permission !!");
            requestAccessFineLocationPermission();
        }


        // New Measurement Btn
        binding.newMeasurementBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                manageRequest();
            }
        });
    }

    private void manageRequest() {
        btnMeasurementClicked = true;
        switch (sensorVal) {
            case "Wifi": {
                getWifiSignalStrength();
                break;
            }
            case "LTE": {
                getLteSignalStrength();
                break;
            }
            case "Noise":
            case "Rumore": {
                getNoiseStrength();
                break;
            }
        }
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


    public void showAlertMessage(String title, String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle(title);
        builder.setMessage(message).setCancelable(false);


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
                    int max = 0;

                    //SSID wifi identifier, the name
                    for (ScanResult scanResult : wifiResultsList) {
                        Log.d("WIFI", String.valueOf(scanResult));
                        /*
                        For each router wifi detected
                        Return the power of the signal measured in RSSI and divide this value in 5 levels.
                        RSSI = Receive Signal Strenght Indicator = wifi signal strength in dB
                         */
                        int level = WifiManager.calculateSignalLevel(scanResult.level, 5); // levels: 0-4
                        level = level + 1; // levels: 1-5
                        Log.d("WIFI SSID", String.valueOf(scanResult.SSID) + ": " + level + "/5");

                        if(level > max) {
                            max = level;
                        }
                    }
                    Log.d("WIFI Max Signal", String.valueOf(max));

                    // TODO: SAVE THE MEASUREMENT IN DB
                    // todo: IT HAS TO BE DONE CALLING A REQUEST FROM THE VIEWMODEL

                    Toast.makeText(getApplicationContext(), getString(R.string.wifiMeasurement), Toast.LENGTH_SHORT).show();

                } else {
                    showAlertMessage(getString(R.string.attention), getString(R.string.wifiDisabled));
                }
            } else {
                showAlertMessage(getString(R.string.attention), getString(R.string.wifiNotAvailable));
            }
        }
    }


    /**
     * This method allows to obtain the average wifi signal strength value around the device
     */
    private void getLteSignalStrength() {

        // Check if location-permission is already granted, otherwise permission must be requested to user
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestAccessFineLocationPermission();
        } else {
            TelephonyManager telephonyManager = (TelephonyManager) getSystemService(Context.TELEPHONY_SERVICE);
            if (telephonyManager != null) {
                /*  TODO
                    RICORDA CHE QUESTO COSTRUTTO IF-ELSE SEGUENTE CATTURA IL SEGNALE LTE COSTANTEMENTE
                    QUESTO VA BENE SE L'OPERAZIONE E' SVOLTA IN BACKGROUND MA E' DA CAMBIARE SE E' L'UTENTE
                    A VOLER EFFETTUARE UNA MISURAZIONE IN UN CERTO ISTANTE.
                    QUINDI BISOGNA INSERIRE QUESTO PEZZO DI CODICE IN UN TIMER (es 10'') IN MODO CHE QUANDO L'UTENTE
                    VUOLE MISURARE IL SEGNALE LTE E PREME IL PULSANTE, LA REGISTRAZIONE TERMINA AD ESAURIMENTO DEL TEMPO
                */
                // Check if API version >= 31 (Android 12) because PhoneStateListener is deprecated
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    CellInfo cellInfo = telephonyManager.getAllCellInfo().get(0);
                    if (cellInfo instanceof CellInfoLte) {
                        CellSignalStrength signalStrength = ((CellInfoLte) cellInfo).getCellSignalStrength();
                        //Log.d("LTE", String.valueOf(signalStrength.getLevel()));
                        Log.d("LTE dBm", String.valueOf(signalStrength.getDbm())); // decibel-milliwatt (dBm)
                        int category = SensorRange.classifySignalVal(SensorRange.getLteRange(), signalStrength.getDbm());
                        if(category == -1) {
                            Log.e("CATEGORY", "Error while classifing Lte val");
                        } else {
                            Log.d("CATEGORY", String.valueOf(category));
                        }
                    }
                }
                // Else if API version < 31
                else {
                    telephonyManager.listen(new PhoneStateListener() { // listen() register a new obj PhoneStateListener
                        @Override
                        public void onSignalStrengthsChanged(SignalStrength signalStrength) {
                            super.onSignalStrengthsChanged(signalStrength);
                            //Log.d("LTE", String.valueOf(signalStrength.getLevel()));
                            Log.d("LTE dBm", String.valueOf(signalStrength.getEvdoDbm())); // decibel-milliwatt (dBm)
                            int category = SensorRange.classifySignalVal(SensorRange.getLteRange(), signalStrength.getEvdoDbm());
                            if(category == -1) {
                                Log.e("CATEGORY", "Error while classifing Lte val");
                            } else {
                                Log.d("CATEGORY", String.valueOf(category));
                            }
                        }
                        // signalStrength.getLevel() allows you to listen for changes in the LTE signal strength of your device thanks to the following constant
                    }, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS);
                }

                Toast.makeText(this, getString(R.string.lteMeasurement), Toast.LENGTH_SHORT).show();
            }
        }
    }




    /**
     * This method allows to obtain the average noise strength value around the device
     */
    private void getNoiseStrength() {
        // Check if location-permission is already granted, otherwise permission must be requested to user
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestAccessFineLocationPermission();
        }
        // Check if audio-permission is already granted
        else if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestRecordAudioPermission();
        }
        else
        {
            if (mediaRecorder == null) {
                mediaRecorder = new MediaRecorder();
                mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);

                // getExternalCacheDir() returns the path of the external cache directory of this app. In this directory are stored temporary files
                String fileName = getExternalCacheDir().getAbsolutePath() + "/testAudio.3gp";
                mediaRecorder.setOutputFile(fileName);

                try {
                    mediaRecorder.prepare();
                    mediaRecorder.start();
                } catch (Exception e) {
                    e.printStackTrace();
                }

                // Every half a second execute a noise registration to get noise average in the duration of the registration
                CountDownTimer timer = new CountDownTimer(timeLeftInMillisecond, 500) {
                    @Override
                    public void onTick(long millisUntilFinished) {
                        timeLeftInMillisecond = millisUntilFinished;

                        int amplitude = mediaRecorder.getMaxAmplitude();
                        double amplitudeDb = 20 * Math.log10((double) Math.abs(amplitude));
                                /*
                                getMaxAmplitude() returns a value between +-32768
                                20 * Math.log10((double) Math.abs(amplitude)) is the formula for the SPL = Sound Pressure Level
                                Note that mobile phone mics are not so good and these can measure the maximum of 90dB
                                So this algorithm will not produce actual dB(SPL) but only an approximation
                                 */

                        if (amplitude != 0) { // getMaxAmplitude() returns 0 the first time
                            averageAmplitude += amplitudeDb;
                            RegCount++;
                        }
                        Log.d("NOISE", String.valueOf(amplitudeDb));
                    }

                    @Override
                    public void onFinish() {
                        // Calculate the noise average level
                        averageAmplitude /= RegCount;
                        Log.d("NOISE", "Avarage: " + Math.round(averageAmplitude));

                        int category = SensorRange.classifySignalVal(SensorRange.getNoiseRange(), (int) averageAmplitude);
                        if(category == -1) {
                            Log.e("CATEGORY", "Error while classifing Noise val");
                        } else {
                            Log.d("CATEGORY", String.valueOf(category));
                        }

                        // Reset values for a new future registration
                        mediaRecorder.stop();
                        mediaRecorder.release();
                        mediaRecorder = null;
                        averageAmplitude = 0;
                        RegCount = 0;
                        timeLeftInMillisecond = 4000;
                    }
                }.start();

                Toast.makeText(this, getString(R.string.noiseMeasurement), Toast.LENGTH_SHORT).show();
            }
        }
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
                if(btnMeasurementClicked) {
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




}