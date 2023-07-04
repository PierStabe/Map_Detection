package com.example.mapdetection;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.media.AudioRecord;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;
import androidx.activity.result.ActivityResultCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.view.menu.ActionMenuItemView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;
import androidx.navigation.ui.NavigationUI;
import androidx.preference.ListPreference;
import androidx.preference.PreferenceManager;
import androidx.preference.PreferenceScreen;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import com.example.mapdetection.databinding.ActivityMainBinding;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;
import com.example.mapdetection.ui.CircleView;
import com.example.mapdetection.ui.lte.LteFragment;
import com.example.mapdetection.ui.lte.LteViewModel;
import com.example.mapdetection.ui.noise.NoiseFragment;
import com.example.mapdetection.ui.noise.NoiseViewModel;
import com.example.mapdetection.ui.settings.SettingsActivity;
import com.example.mapdetection.ui.wifi.WifiFragment;
import com.example.mapdetection.ui.wifi.WifiViewModel;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdate;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.CameraPosition;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import org.tensorflow.lite.support.audio.TensorAudio;
import org.tensorflow.lite.task.audio.classifier.AudioClassifier;
import org.tensorflow.lite.task.audio.classifier.Classifications;
import org.tensorflow.lite.task.core.BaseOptions;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;


public class MainActivity extends AppCompatActivity implements
        OnMapReadyListener, OnMapReadyCallback, MeasurementListener,
        GoogleMap.OnMyLocationButtonClickListener, MainActivityInterface {

    private ActivityMainBinding binding;
    private final static String LANGUAGE_KEY = "language"; // Key of the App Language Preference
    private final static String NOTIFICATIONS_KEY = "notifications"; // Key of the Automatic Measurements Notifications Preference
    private final static String NOTIFICATIONS_SETTINGS_KEY = "notificationsSettings"; // Key of the App Notifications Preference
    private final static String NOTIFICATIONS_AREA_CHECK_KEY = "notificationsAreaCheck"; // Key of the Check Area Notifications Preference
    private final static String NOTIFICATIONS_AREA_FREQ_KEY = "notificationsAreaFreq"; // Key of the Freq of Check Area Preference
    private final static String X_MEASUREMENTS_KEY = "measurementsNum"; // Key of the App Measurements Num Preference
    private final static String N_INTERVAL_KEY = "measurementsInterval"; // Key of the App Measurements Interval Preference
    private final static String LOCATION_KEY = "location"; // Key of the App Location Preference
    private final static String BACKGROUND_MEASUREMENTS_KEY = "backgroundMeasurements"; // Key of the App Background Measurements Preference
    private final static String WIFI_BACK_KEY = "wifiAutomaticMeasurements"; // Key of Wifi Background Measurements Preference
    private final static String LTE_BACK_KEY = "lteAutomaticMeasurements"; // Key of Lte Background Measurements Preference
    private final static String NOISE_BACK_KEY = "noiseAutomaticMeasurements"; // Key of Noise Background Measurements Preference
    private final static String BACK_FREQUENCY_KEY = "backgroundFrequency"; // Key of Frequency Background Measurements Preference
    private final static String SHARING_KEY = "sharingData"; // Key of Sharing Data Preference
    private final static String DATA_TO_SHOW_KEY = "dataToShow"; // Key of Data to Show Preference

    private TakeSignalStrength actualFragment;
    static SharedPreferences sharedPreferences;

    private static final int RECORD_AUDIO_PERMISSION_CODE = 1; // Identify the request of Record AUDIO
    private static final int FINE_LOCATION_PERMISSION_CODE = 2; // Identify the request of LOCATION
    private static final int POST_NOTIFICATIONS_PERMISSION_CODE = 3; // Identify the request of NOTIFICATION
    private static final int CHANGE_WIFI_STATE_PERMISSION_CODE = 4; // Identify the request of CHANGE_WIFI_STATE
    private static final int ACCESS_BACKGROUND_LOCATION_PERMISSION_CODE = 5; // Identify the request of ACCESS_BACKGROUND_LOCATION

    private static final int FOREGROUND_SERVICE_PERMISSION_CODE = 6; // Identify the request of FOREGROUND_SERVICE
    private boolean btnMeasurementClicked = false;
    private static FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;
    private static Location actualLocation;
    private boolean isMyLocationEnabled; // Flag for location enablement
    private boolean firstLocationUpdate = false;
    private final String BACKGROUND_MEASUREMENTS_WORKER = "BackgroundMeasurements";
    private final String CHECK_AREA_WORKER = "CheckAreaMeasurements";

    private NoiseViewModel noiseViewModel;
    private WifiViewModel wifiViewModel;
    private LteViewModel lteViewModel;
    private MeasurementListener measurementListener;

    /**
     * Access point for data and functionality management of the map.
     * This object is retrieved from SupportMapFragment
     */
    private static GoogleMap map;

    public static int getPOST_NOTIFICATIONS_PERMISSION_CODE() { return POST_NOTIFICATIONS_PERMISSION_CODE; }
    public static int getCHANGE_WIFI_STATE_PERMISSION_CODE() {return CHANGE_WIFI_STATE_PERMISSION_CODE;}
    public static int getACCESS_BACKGROUND_LOCATION_PERMISSION_CODE() {return ACCESS_BACKGROUND_LOCATION_PERMISSION_CODE;}
    public static int getRECORD_AUDIO_PERMISSION_CODE() {return RECORD_AUDIO_PERMISSION_CODE;}
    public static int getFOREGROUND_SERVICE_PERMISSION_CODE() {return FOREGROUND_SERVICE_PERMISSION_CODE;}

    public static String getDATA_TO_SHOW_KEY() {return DATA_TO_SHOW_KEY;}

    public static String getLANGUAGE_KEY() {
        return LANGUAGE_KEY;
    }

    public static String getNOTIFICATIONS_KEY() {
        return NOTIFICATIONS_KEY;
    }
    public static String getNOTIFICATIONS_AREA_CHECK_KEY() {
        return NOTIFICATIONS_AREA_CHECK_KEY;
    }
    public static String getNOTIFICATIONS_AREA_FREQ_KEY() {
        return NOTIFICATIONS_AREA_FREQ_KEY;
    }
    public static String getNOTIFICATIONS_SETTINGS_KEY() {
        return NOTIFICATIONS_SETTINGS_KEY;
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
    public static String getBACKGROUND_MEASUREMENTS_KEY() {
        return BACKGROUND_MEASUREMENTS_KEY;
    }
    public static String getWIFI_BACK_KEY() {
        return WIFI_BACK_KEY;
    }
    public static String getLTE_BACK_KEY() {
        return LTE_BACK_KEY;
    }
    public static String getNOISE_BACK_KEY() {
        return NOISE_BACK_KEY;
    }
    public static String getBACK_FREQUENCY_KEY() {
        return BACK_FREQUENCY_KEY;
    }
    public static String getSHARING_KEY() {
        return SHARING_KEY;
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
                        if (result.getData().getExtras() != null) {
                            if (result.getData().getExtras().getString("language") != null) {
                                // a new Language has been set
                                String newLanguage = result.getData().getExtras().getString("language");
                                Log.d("EXTRAS", newLanguage);
                                // refresh activity
                                recreate();
                            }

                            if (result.getData().getExtras().getString("Xval") != null) {
                                // a new X val has been set
                                Log.d("EXTRAS", "X val changed");
                                // recreate grid on fragments
                                notifyFragmentsNewXVal();
                            }

                            if (result.getData().getExtras().getString("location") != null) {
                                // location permission is changed
                                Log.d("EXTRAS", "location permission is changed");
                                // if background location permission has been removed, stop the WorkRequest if exists
                                if( !checkBackgroundLocationPermission() ) {
                                    Log.d("EXTRAS", "Background Location Permission Removed");
                                    stopWorkRequest(true, BACKGROUND_MEASUREMENTS_WORKER);
                                }
                            }

                            if (result.getData().getExtras().getString("back_freq") != null) {
                                // frequency of background measurements is changed
                                // check if background measurements are enabled on some signal
                                if( (sharedPreferences.getBoolean(WIFI_BACK_KEY, false)) || (sharedPreferences.getBoolean(LTE_BACK_KEY, false)) || (sharedPreferences.getBoolean(NOISE_BACK_KEY, false)) ) {
                                    Log.d("PREFERENCES", "Set new WorkRequest Frequency");
                                    String backFrequency = result.getData().getExtras().getString("back_freq");
                                    Log.d("EXTRAS", "FREQ, "+backFrequency);
                                    // set the new Work Request
                                    int newFreq = Integer.parseInt(backFrequency);
                                    stopWorkRequest(false, BACKGROUND_MEASUREMENTS_WORKER);
                                    createNewWorkRequest(newFreq, BACKGROUND_MEASUREMENTS_WORKER);
                                } else {
                                    // else: no background measurements enabled, so do not set a new WorkRequest
                                    Log.d("EXTRAS", "FREQ, no measurements background enabled");
                                }
                            }

                            if (result.getData().getExtras().getString("signal_back") != null) {
                                // frequency of background measurements is changed
                                Log.d("EXTRAS", "some signal has been changed for background measurements");
                                // check if all signal are disabled
                                if( !(sharedPreferences.getBoolean(WIFI_BACK_KEY, false)) && !(sharedPreferences.getBoolean(LTE_BACK_KEY, false)) && !(sharedPreferences.getBoolean(NOISE_BACK_KEY, false)) ) {
                                    // no background measurements enabled, stop the WorkRequest
                                    Log.d("EXTRAS", "no background measurements enabled, stop the WorkRequest");
                                    stopWorkRequest(true, BACKGROUND_MEASUREMENTS_WORKER);
                                } else {
                                    // some signal enabled (create new work request if not exists)
                                    Log.d("EXTRAS", "some signal enabled (create new work request if not exists)");
                                    createNewWorkRequest(Integer.parseInt((sharedPreferences.getString(BACK_FREQUENCY_KEY, "1"))), BACKGROUND_MEASUREMENTS_WORKER);
                                }
                            }

                            if (result.getData().getExtras().getString("notifications_freq") != null) {
                                // frequency of check area measurements
                                // check if notifications are enabled
                                if( (sharedPreferences.getBoolean(NOTIFICATIONS_AREA_CHECK_KEY, false)) ) {
                                    Log.d("PREFERENCES", "Set new Notification WorkRequest Frequency");
                                    String checkFrequency = result.getData().getExtras().getString("notifications_freq");
                                    Log.d("EXTRAS", "FREQ, "+ checkFrequency);
                                    // set the new Work Request
                                    int newFreq = Integer.parseInt(checkFrequency);
                                    stopWorkRequest(false, CHECK_AREA_WORKER);
                                    createNewWorkRequest(newFreq, CHECK_AREA_WORKER);
                                } else {
                                    // else: notifications disabled, so do not set a new WorkRequest
                                    Log.d("EXTRAS", "FREQ, notifications disabled");
                                }
                            }

                            if (result.getData().getExtras().getString("notifications_check") != null) {
                                // notification preference is changed
                                Log.d("EXTRAS", "notification preference changed");
                                // check if notifications are disabled
                                if( !(sharedPreferences.getBoolean(NOTIFICATIONS_AREA_CHECK_KEY, false)) ) {
                                    Log.d("EXTRAS", "notifications disabled, stop work request");
                                    stopWorkRequest(true, CHECK_AREA_WORKER);
                                } else {
                                    Log.d("EXTRAS", "notifications enabled (create new work request if not exists)");
                                    createNewWorkRequest(Integer.parseInt((sharedPreferences.getString(NOTIFICATIONS_AREA_FREQ_KEY, "12"))), CHECK_AREA_WORKER);
                                }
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


        /* Initialize the listener and the instances of viewModels to handle data measured in the fragment and save these in db */
        measurementListener = this;
        noiseViewModel = new ViewModelProvider(this).get(NoiseViewModel.class);
        wifiViewModel = new ViewModelProvider(this).get(WifiViewModel.class);
        lteViewModel = new ViewModelProvider(this).get(LteViewModel.class);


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


        /* set data to show on map Preference */
        setDataToShowOnMapPreference();

        // Legend Color Button
        ActionMenuItemView btnColorLegend = findViewById(R.id.legendColorBtn);
        btnColorLegend.setOnClickListener(v -> {
            createColorLegendPopup(v);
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

                // get the navigationFragment
                Fragment navigationFragment = getSupportFragmentManager().getPrimaryNavigationFragment();
                // get the actual Fragment from the navigationFragment
                actualFragment = (TakeSignalStrength) navigationFragment.getChildFragmentManager().getPrimaryNavigationFragment();
                actualFragment.setMeasurementListener((MeasurementListener) measurementListener);

                // Check if location-permission is already granted, otherwise permission must be requested to user
                if (ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
                    requestAccessFineLocationPermission();
                } else {
                    // check dateTime of the last measurement
                    if( checkLastMeasurementDateTime(actualFragment) ) {
                        btnMeasurementClicked = true;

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



        // Choose Data to Show on Map Btn
        binding.chooseDataBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    testAudio2();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                //openChooseDataToShowPopup(v);
            }
        });

    }

    public void testAudio() throws IOException {
        Log.d("TEST AUDIO CLASSIFICATION", "");
        String modelFile = "yamnet.tflite";
        AudioClassifier.AudioClassifierOptions options =
                AudioClassifier.AudioClassifierOptions.builder()
                        .setBaseOptions(BaseOptions.builder().useGpu().build())
                        .setMaxResults(1)
                        .build();

        AudioClassifier classifier =
                AudioClassifier.createFromFileAndOptions(getApplicationContext(), modelFile, options);


        // Start recording
        AudioRecord record = classifier.createAudioRecord();
        record.startRecording();

        // Load latest audio samples
        TensorAudio audioTensor = classifier.createInputTensorAudio();
        audioTensor.load(record);


        // Run inference
        List<Classifications> results = classifier.classify(audioTensor);
        for(Classifications c : results) {
            Log.d("RESULT", String.valueOf(c));
        }
    }

    int currentDelegate = 0;
    int DELEGATE_CPU = 0;
    int DELEGATE_NNAPI = 1;
    AudioClassifier classifier;
    String currentModel =  "yamnet.tflite";
    TensorAudio tensorAudio;
    AudioRecord recorder;
    ScheduledThreadPoolExecutor executor;
    float overlap = 0.5f;

    public void testAudio2() throws IOException {
        Log.d("TEST AUDIO CLASSIFICATION", "");

        BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder().setNumThreads(2);


        AudioClassifier.AudioClassifierOptions options = AudioClassifier.AudioClassifierOptions.builder()
                .setScoreThreshold(0.3f)
                .setMaxResults(2)
                .setBaseOptions(baseOptionsBuilder.build())
                .build();
        try {
            // Create the classifier and required supporting objects
            classifier = AudioClassifier.createFromFileAndOptions(getApplicationContext(), currentModel, options);
            tensorAudio = classifier.createInputTensorAudio();
            recorder = classifier.createAudioRecord();
            startAudioClassification();
        } catch (IllegalStateException e) {
            Log.e("AudioClassification", "TFLite failed to load with error: " + e);
        }

    }

    private Runnable classifyRunnable = new Runnable() {
        @Override
        public void run() {
            classifyAudio();
        }
    };

    public void startAudioClassification() {
        Log.d("START AUDIO CLASSIFIER", "");
        if (recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) {
            return;
        }

        recorder.startRecording();
        executor = new ScheduledThreadPoolExecutor(1);

        // Each model will expect a specific audio recording length. This formula calculates that
        // length using the input buffer size and tensor format sample rate.
        // For example, YAMNET expects 0.975 second length recordings.
        // This needs to be in milliseconds to avoid the required Long value dropping decimals.
        float lengthInMilliSeconds = ((classifier.getRequiredInputBufferSize() * 1.0f) /
                classifier.getRequiredTensorAudioFormat().getSampleRate()) * 1000;

        long interval = (long) (lengthInMilliSeconds * (1 - overlap));

        executor.scheduleAtFixedRate(
                classifyRunnable,
                0,
                interval,
                TimeUnit.MILLISECONDS);
    }

    private void classifyAudio() {
        tensorAudio.load(recorder);
        long inferenceTime = SystemClock.uptimeMillis();
        List<Classifications> output = classifier.classify(tensorAudio);
        inferenceTime = SystemClock.uptimeMillis() - inferenceTime;
        //listener.onResult(output[0].categories, inferenceTime);
        Log.d("RESULT", String.valueOf(output));
    }

    private void stopAudioClassification() {
        recorder.stop();
        executor.shutdownNow();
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
     * WorkManager to schedule a new WorkRequest (if not exists)
     * - used for Background Measurements:
     * - used for Check Area Measurements (and get Notifications)
     */
    public void createNewWorkRequest(int freq, String uniqueWorkName) {
        Log.d("WORK MANAGER", "scheduling a new worker, Freq: " + freq);

        // create the WorkRequest
        TimeUnit timeUnit;
        if(freq == 15) {
            timeUnit = TimeUnit.MINUTES;
        } else {
            timeUnit = TimeUnit.HOURS;
        }

        PeriodicWorkRequest newWorkRequest;
        // PeriodicWorkRequest: schedule work, every n-freq timeUnit, with 10-minutes tolerance
        if(uniqueWorkName.equals(BACKGROUND_MEASUREMENTS_WORKER)) {
            Log.d("WORK MANAGER", "scheduling " + BACKGROUND_MEASUREMENTS_WORKER);
            newWorkRequest = new PeriodicWorkRequest.Builder(NewMeasurementWorker.class,
                    freq, timeUnit,
                    10, TimeUnit.MINUTES)
                    .build();
        } else if(uniqueWorkName.equals(CHECK_AREA_WORKER)) {
            Log.d("WORK MANAGER", "scheduling " + CHECK_AREA_WORKER);
            newWorkRequest = new PeriodicWorkRequest.Builder(CheckAreaMeasurementsWorker.class,
                    freq, timeUnit,
                    10, TimeUnit.MINUTES)
                    .build();
        } else {
            Log.e("WORK MANAGER", "ERROR");
            return;
        }

        // enqueue the WorkRequest to the WorkManager
        WorkManager.getInstance(getApplicationContext()).enqueueUniquePeriodicWork(uniqueWorkName, ExistingPeriodicWorkPolicy.KEEP, newWorkRequest);

        // check worker status
        WorkManager.getInstance(getApplicationContext()).getWorkInfoByIdLiveData(newWorkRequest.getId())
                .observe(this, new Observer<WorkInfo>() {
                    @Override
                    public void onChanged(@Nullable WorkInfo workInfo) {
                        if (workInfo != null) {
                            Log.d("WORKER STATUS", "Status changed to : " + workInfo.getState());

                            if(workInfo.getState().equals(WorkInfo.State.ENQUEUED)) {
                                if(uniqueWorkName.equals(BACKGROUND_MEASUREMENTS_WORKER)) {
                                    Toast.makeText(getApplicationContext(), getString(R.string.workerEnqueued), Toast.LENGTH_SHORT).show();
                                } else if(uniqueWorkName.equals(CHECK_AREA_WORKER)) {
                                    Toast.makeText(getApplicationContext(), getString(R.string.worker2Enqueued), Toast.LENGTH_SHORT).show();
                                }

                            }
                        }
                    }
                });
    }


    /**
     * WorkManager stop the existing WorkRequest,
     * - used for Background Measurements:
     * - used for Check Area Measurements
     */
    public void stopWorkRequest(Boolean showToastInfo, String uniqueWorkName) {
        Log.d("WORK MANAGER", "stop the existing work request");

        if(showToastInfo) {
            if(uniqueWorkName.equals(BACKGROUND_MEASUREMENTS_WORKER)) {
                Toast.makeText(getApplicationContext(), getString(R.string.workerStopped), Toast.LENGTH_SHORT).show();
            } else if(uniqueWorkName.equals(CHECK_AREA_WORKER)) {
                Toast.makeText(getApplicationContext(), getString(R.string.worker2Stopped), Toast.LENGTH_SHORT).show();
            } else {
                Log.e("WORK MANAGER", "ERROR");
                return;
            }
        }

        // delete the old WorkRequest if exists
        WorkManager.getInstance(getApplicationContext()).cancelUniqueWork(uniqueWorkName);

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
                        if(actualLocation == null) {
                            firstLocationUpdate = true;
                        } else {
                            firstLocationUpdate = false;
                        }
                        actualLocation = location;
                        notifyFragments();
                        //Log.d("Location", "UPDATING LOCATION INFO: " + location.getLatitude() + " - " + location.getLongitude());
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
        map.setMinZoomPreference(1.0f);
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
        // if the app is just opened and i got the first update of user position, move the camera to the current user position with zoom=12
        if(firstLocationUpdate) {
            CameraPosition cameraPosition = new CameraPosition.Builder()
                    .target(new LatLng(this.actualLocation.getLatitude(), this.actualLocation.getLongitude()))  // geo coordinates
                    .zoom(12)  // zoom level
                    .build();

            CameraUpdate cameraUpdate = CameraUpdateFactory.newCameraPosition(cameraPosition);
            // move the camera with animation
            map.animateCamera(cameraUpdate, 2000, null);
        }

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

    /**
     * Notify Fragments if the User changed the X val in Settings,
     * so the fragments recreate the grid and use the last X val for every area
     */
    private void notifyFragmentsNewXVal() {
        // if the user change the val of the parameter X, draw a new grid in the fragments

        FragmentManager fragmentManager = getSupportFragmentManager();
        Fragment navHostFragment = fragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main);
        if (navHostFragment != null && navHostFragment.getChildFragmentManager() != null) {
            for (Fragment fragment : navHostFragment.getChildFragmentManager().getFragments()) {
                if (fragment instanceof OnMapReadyListener) {
                    if (fragment instanceof WifiFragment) { ((WifiFragment) fragment).isXChanged(true); }
                    else if (fragment instanceof NoiseFragment) { ((NoiseFragment) fragment).isXChanged(true); }
                    else { ((LteFragment) fragment).isXChanged(true); }
                }
            }
        }
    }



    private boolean checkLocationPermission() {
        return (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
                || (ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
                || (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED) ;
    }


    private boolean checkBackgroundLocationPermission() {
        return (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }


    /**
     * This method is invoked when touching the "Location button"
     */
    @Override
    public boolean onMyLocationButtonClick() {
        //Toast.makeText(this, "Getting your location", Toast.LENGTH_SHORT).show();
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
    public boolean checkLastMeasurementDateTime(TakeSignalStrength actualFragment) {
        //Log.d("CHECK LAST MEASUREMENT", "ACTUAL LOCATION: " + actualLocation);

        // check if there are not other measurements
        if(actualFragment.getLastDate(actualLocation) == null) {
            return true;
        }

        // get N val: min interval from a measurement to another
        String n_val = sharedPreferences.getString(N_INTERVAL_KEY, "5");
        Log.d("N INTERVAL", n_val);

        Date lastDate = actualFragment.getLastDate(actualLocation);
        Log.d("LAST DATA DATETIME", String.valueOf(lastDate));

        Date actualDateTime = getActualDateTime();

        // check dates differs of at least n_val Minutes
        Calendar calendar1 = Calendar.getInstance();
        calendar1.setTime(lastDate);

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


    /**
     * This method get a value of a measurement of a specific signal and
     * split this values in range and match with a color,
     * return the color
     * **/
    public int splitDataInRange(int data, String signalName) {

        int category = -1;
        int color = 0;

        Log.d("DATA", data + "");

        // convert data from dB to rangeVal
        switch (signalName) {
            case "Wifi": {
                category = WifiManager.calculateSignalLevel(data, 5); // levels: 0-4
                category += 1; // levels: 1-5
                break;
            }
            case "LTE": {
                category = SensorRange.classifySignalVal(SensorRange.getLteRange(), data);
                break;
            }
            case "Noise": {
                category = SensorRange.classifySignalVal(SensorRange.getNoiseRange(), data);
                break;
            }
        }

        // match the rangeVal with color
        if (category == -1) {
            Log.e("CATEGORY", "Error while splitting signal data in range");
        } else {
            //Log.d("DATE TIME", String.valueOf(data.getDateTime()));
            Log.d("CATEGORY", String.valueOf(category));
            // match levels with colors
            String colorName = signalName + "_" + category;
            // id of the color
            int resourceId = getResources().getIdentifier(colorName, "color", getApplicationContext().getPackageName());
            // get the color by the id
            color = getResources().getColor(resourceId);
        }
        return color;
    }


    /**
     * The following three methods are for saving the data of a new measurement to the db
     */
    @Override
    public void onWifiMeasurement(double signalStrength, double latitude, double longitude, Date dateTime) {
        wifiViewModel.insertWifiData(new WifiData(signalStrength, latitude, longitude, dateTime));
        if(sharedPreferences.getBoolean(SHARING_KEY, false)) {
            // save data also in remote db
            Log.d("WIFI DATA", "TO SAVE ALSO IN REMOTE DB");
            wifiViewModel.insertRemoteWifiData(new WifiData(signalStrength, latitude, longitude, dateTime));
        }
        Toast.makeText(getApplicationContext(), getString(R.string.wifiMeasurement), Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onLteMeasurement(double signalStrength, double latitude, double longitude, Date dateTime) {
        lteViewModel.insertLteData(new LteData(signalStrength, latitude, longitude, dateTime));
        if(sharedPreferences.getBoolean(SHARING_KEY, false)) {
            // save data also in remote db
            Log.d("LTE DATA", "TO SAVE ALSO IN REMOTE DB");
            lteViewModel.insertRemoteLteData(new LteData(signalStrength, latitude, longitude, dateTime));
        }
        Toast.makeText(getApplicationContext(), getString(R.string.lteMeasurement), Toast.LENGTH_SHORT).show();
    }
    @Override
    public void onNoiseMeasurement(double averageAmplitude, double latitude, double longitude, Date dateTime) {
        noiseViewModel.insertNoiseData(new NoiseData(averageAmplitude, latitude, longitude, dateTime));
        if(sharedPreferences.getBoolean(SHARING_KEY, false)) {
            // save data also in remote db
            Log.d("NOISE DATA", "TO SAVE ALSO IN REMOTE DB");
            noiseViewModel.insertRemoteNoiseData(new NoiseData(averageAmplitude, latitude, longitude, dateTime));
        }
        Toast.makeText(getApplicationContext(), getString(R.string.noiseMeasurement), Toast.LENGTH_SHORT).show();
    }



    public void setDataToShowOnMapPreference() {
        if (!sharedPreferences.contains(DATA_TO_SHOW_KEY)) {
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString(DATA_TO_SHOW_KEY, "LOCAL");
            editor.apply();
        }
    }

    /**
     * Allows to create Color Legend Popup
     */
    private void createColorLegendPopup(View v) {

        LayoutInflater inflater = LayoutInflater.from(MainActivity.this);
        View popupView = inflater.inflate(R.layout.custom_popup_layout, null);
        popupView.setPadding(80, 50, 80, 0);

        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        builder.setView(popupView);

        builder.setNegativeButton(R.string.cancel_button_text, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // Close dialog
                dialog.dismiss();
            }
        });

        AlertDialog alertDialog = builder.create();

        /*
         * Add data to the legend depending on which fragment the user is in
         */
        // get the navigationFragment
        Fragment navigationFragment = getSupportFragmentManager().getPrimaryNavigationFragment();
        // get the actual Fragment from the navigationFragment
        actualFragment = (TakeSignalStrength) navigationFragment.getChildFragmentManager().getPrimaryNavigationFragment();
        actualFragment.setAlertDialog(alertDialog);

        TextView popupFragmentTitle = popupView.findViewById(R.id.fragmentName);
        String fragmentType = actualFragment.getSignalName();
        popupFragmentTitle.setText(fragmentType);

        // Get and then Set Images and TextView
        CircleView color1 = popupView.findViewById(R.id.color1);
        CircleView color2 = popupView.findViewById(R.id.color2);
        CircleView color3 = popupView.findViewById(R.id.color3);
        CircleView color4 = popupView.findViewById(R.id.color4);
        CircleView color5 = popupView.findViewById(R.id.color5);

        TextView label1 = popupView.findViewById(R.id.colorLabel1);
        TextView label2 = popupView.findViewById(R.id.colorLabel2);
        TextView label3 = popupView.findViewById(R.id.colorLabel3);
        TextView label4 = popupView.findViewById(R.id.colorLabel4);
        TextView label5 = popupView.findViewById(R.id.colorLabel5);

        if (fragmentType.equals("Wifi")) {
            color1.setBackgroundColor(getResources().getColor(R.color.Wifi_5));
            color2.setBackgroundColor(getResources().getColor(R.color.Wifi_4));
            color3.setBackgroundColor(getResources().getColor(R.color.Wifi_3));
            color4.setBackgroundColor(getResources().getColor(R.color.Wifi_2));
            color5.setBackgroundColor(getResources().getColor(R.color.Wifi_1));

            label1.setText(getString(R.string.higherMeasurementSignalValue));
            label2.setText(getString(R.string.medHigMeasurementSignalValue));
            label3.setText(getString(R.string.mediumMeasurementSignalValue));
            label4.setText(getString(R.string.lowMedMeasurementSignalValue));
            label5.setText(getString(R.string.lowerMeasurementSignalValue));
        }
        else if (fragmentType.equals("LTE")) {
            color1.setBackgroundColor(getResources().getColor(R.color.LTE_5));
            color2.setBackgroundColor(getResources().getColor(R.color.LTE_4));
            color3.setBackgroundColor(getResources().getColor(R.color.LTE_3));
            color4.setBackgroundColor(getResources().getColor(R.color.LTE_2));
            color5.setBackgroundColor(getResources().getColor(R.color.LTE_1));

            label1.setText(getString(R.string.higherMeasurementSignalValue));
            label2.setText(getString(R.string.medHigMeasurementSignalValue));
            label3.setText(getString(R.string.mediumMeasurementSignalValue));
            label4.setText(getString(R.string.lowMedMeasurementSignalValue));
            label5.setText(getString(R.string.lowerMeasurementSignalValue));
        }
        else {
            color1.setBackgroundColor(getResources().getColor(R.color.Noise_5));
            color2.setBackgroundColor(getResources().getColor(R.color.Noise_4));
            color3.setBackgroundColor(getResources().getColor(R.color.Noise_3));
            color4.setBackgroundColor(getResources().getColor(R.color.Noise_2));
            color5.setBackgroundColor(getResources().getColor(R.color.Noise_1));

            label1.setText(getString(R.string.higherMeasurementNoiseValue));
            label2.setText(getString(R.string.medHigMeasurementNoiseValue));
            label3.setText(getString(R.string.mediumMeasurementNoiseValue));
            label4.setText(getString(R.string.lowMedMeasurementNoiseValue));
            label5.setText(getString(R.string.lowerMeasurementNoiseValue));
        }

        alertDialog.show();

    }

    /**
     * Create Popup to choose what Data to show on Map, choose between:
     * - local data
     * - shared data
     */
    private void openChooseDataToShowPopup(View v) {

        LayoutInflater inflater = LayoutInflater.from(MainActivity.this);
        View popupView = inflater.inflate(R.layout.choose_data_popup, null);
        popupView.setPadding(80, 50, 80, 0);

        AlertDialog.Builder builder = new AlertDialog.Builder(MainActivity.this);
        builder.setView(popupView);

        // get the sharedPreference val about Data to Show
        String selectedOpt = sharedPreferences.getString(DATA_TO_SHOW_KEY, "LOCAL");
        Log.d("DATA_TO_SHOW_KEY", selectedOpt);

        RadioGroup radioGroup = popupView.findViewById(R.id.chooseDataGroup);
        System.out.println("1. " + radioGroup);
        RadioButton localBtn = popupView.findViewById(R.id.localDataBtn);
        RadioButton remoteBtn = popupView.findViewById(R.id.remoteDataBtn);

        if(selectedOpt.equals("LOCAL")) {
            localBtn.setChecked(true);
            remoteBtn.setChecked(false);
        }
        if(selectedOpt.equals("REMOTE")) {
            localBtn.setChecked(false);
            remoteBtn.setChecked(true);
        }

        builder.setNegativeButton(R.string.cancel_button_text, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // update SharedPreferences
                SharedPreferences.Editor editor = sharedPreferences.edit();
                if(localBtn.isChecked()) {
                    editor.putString(DATA_TO_SHOW_KEY, "LOCAL");
                    Log.d("CHOOSE DATA TO SHOW", "user selected LOCAL");
                }
                if(remoteBtn.isChecked()) {
                    editor.putString(DATA_TO_SHOW_KEY, "REMOTE");
                    Log.d("CHOOSE DATA TO SHOW", "user selected REMOTE");
                }
                editor.apply();

                notifyFragmentsDataToShow();
                // Close dialog
                dialog.dismiss();
            }
        });

        AlertDialog alertDialog = builder.create();

        /*
         * Add data to the legend depending on which fragment the user is in
         */
        // get the navigationFragment
        Fragment navigationFragment = getSupportFragmentManager().getPrimaryNavigationFragment();
        // get the actual Fragment from the navigationFragment
        actualFragment = (TakeSignalStrength) navigationFragment.getChildFragmentManager().getPrimaryNavigationFragment();
        actualFragment.setAlertDialog(alertDialog);

        // Show popup
        alertDialog.show();
    }


    /**
     * If the user change the Preference about Data to Show on Map (Local data / Remote data),
     * recreate the Tile Overlay on the Map
     */
    private void notifyFragmentsDataToShow() {
        // if the user change the preference about Data to Show,
        // recreate the Tile Overlay

        FragmentManager fragmentManager = getSupportFragmentManager();
        Fragment navHostFragment = fragmentManager.findFragmentById(R.id.nav_host_fragment_activity_main);
        if (navHostFragment != null && navHostFragment.getChildFragmentManager() != null) {
            for (Fragment fragment : navHostFragment.getChildFragmentManager().getFragments()) {
                if (fragment instanceof OnMapReadyListener) {
                    if (fragment instanceof WifiFragment) { ((WifiFragment) fragment).applyMyTileProvider(); }
                    else if (fragment instanceof NoiseFragment) { ((NoiseFragment) fragment).applyMyTileProvider(); }
                    else { ((LteFragment) fragment).applyMyTileProvider(); }
                }
            }
        }
    }

}