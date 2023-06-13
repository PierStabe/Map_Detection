package com.example.mapdetection;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.ComponentName;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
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
import androidx.navigation.NavController;
import androidx.navigation.NavDestination;
import androidx.navigation.Navigation;
import androidx.navigation.ui.AppBarConfiguration;
import androidx.navigation.ui.NavigationUI;
import androidx.preference.PreferenceManager;

import com.example.mapdetection.databinding.ActivityMainBinding;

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
                // Take the measurement
                switch (sensorVal) {
                    case "Wifi": {
                        takeWifiMeasurement();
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


    public void takeWifiMeasurement() {

        

    }

}