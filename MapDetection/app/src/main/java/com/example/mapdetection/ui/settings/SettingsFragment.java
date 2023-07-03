package com.example.mapdetection.ui.settings;

import static android.app.Activity.RESULT_OK;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.PreferenceScreen;
import androidx.preference.SwitchPreferenceCompat;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.R;

import java.util.Locale;

public class SettingsFragment extends PreferenceFragmentCompat {
    String LANGUAGE_KEY;
    String NOTIFICATIONS_KEY;
    String LOCATION_KEY;
    String X_MEASUREMENTS_KEY;
    String N_INTERVAL_KEY;
    String BACKGROUND_MEASUREMENTS_KEY;
    private boolean isMyLocationEnabled; // flag for location enablement
    private SwitchPreferenceCompat switchPreference;
    private static final int REQUEST_CODE_SYSTEM_SETTINGS = 4;


    @SuppressLint("ResourceType")
    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.mysettings, rootKey);

        setIcons();

        LANGUAGE_KEY = MainActivity.getLANGUAGE_KEY();
        NOTIFICATIONS_KEY = MainActivity.getNOTIFICATIONS_KEY();
        LOCATION_KEY = MainActivity.getLOCATION_KEY();
        X_MEASUREMENTS_KEY = MainActivity.getX_MEASUREMENTS_KEY();
        N_INTERVAL_KEY = MainActivity.getN_INTERVAL_KEY();
        BACKGROUND_MEASUREMENTS_KEY = MainActivity.getBACKGROUND_MEASUREMENTS_KEY();


        // set the Intent Result (if Preferences Does Not Change)
        SettingsFragment.super.getActivity().setResult(RESULT_OK, SettingsFragment.super.getActivity().getIntent());

        // Set the value of the "location switch" according to the permission
        isMyLocationEnabled = checkLocationPermission();
        switchPreference = findPreference(LOCATION_KEY);
        switchPreference.setChecked(isMyLocationEnabled);


        // associate Listener to Language Preference
        getPreferenceManager().findPreference(LANGUAGE_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            // if the Language Preference is changed,
            // update the Language and Reload Page
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                // set the new Language Locale
                changeLocale(newValue.toString());

                // Recreate the Fragment so the Language is updated
                setNewFragment();
                // update the title in the toolbar
                Toolbar toolbar = SettingsFragment.super.getActivity().findViewById(R.id.settingsBar);
                toolbar.setTitle(R.string.settings);


                // set Extra Data in the Intent Result
                SettingsFragment.super.getActivity().getIntent().putExtra("language", newValue.toString());

                // Toast Alert with the new settings
                Toast.makeText(SettingsFragment.super.getContext(), R.string.messageLanguage, Toast.LENGTH_LONG).show();

                return true;
            }
        });

        // associate Listener to Notifications Preference
        getPreferenceManager().findPreference(NOTIFICATIONS_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                if ( (newValue.equals(true)) && (ContextCompat.checkSelfPermission(SettingsFragment.super.getContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)) {
                    requestSendNotificationPermission();
                }

                return true;
            }
        });

        // associate Listener to Location Preference
        getPreferenceManager().findPreference(LOCATION_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                // Intent to direct the user to device settings
                openSystemSettings();
                // set Extra Data in the Intent Result
                SettingsFragment.super.getActivity().getIntent().putExtra("location", newValue.toString());
                Log.d("PREFERENCES", "set location EXTRAS");
                return true;
            }
        });


        // Associate Listener to Measurements Num Preference
        getPreferenceManager().findPreference(X_MEASUREMENTS_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            // if the Measurements Num is changed
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                // set Extra Data in the Intent Result
                SettingsFragment.super.getActivity().getIntent().putExtra("Xval", newValue.toString());

                return true;
            }
        });

        /**
        // associate Listener to Measurements Interval Preference
        getPreferenceManager().findPreference(N_INTERVAL_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            // if the Measurements Num is changed
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                // Toast Alert with the new settings
                Toast.makeText(SettingsFragment.super.getContext(), SettingsFragment.super.getContext().getString(R.string.messageMeasurementsInterval) + newValue.toString(), Toast.LENGTH_LONG).show();

                return true;
            }
        });
        **/


        // manage Background Measurements Settings: open the relative Fragment
        PreferenceScreen backgroundMeasurements = findPreference(BACKGROUND_MEASUREMENTS_KEY);
        backgroundMeasurements.setOnPreferenceClickListener(new Preference.OnPreferenceClickListener() {
            @Override
            public boolean onPreferenceClick(Preference preference) {
                Log.d("PREFERENCES", "Background Measurements Clicked");

                // check the FOREGROUND_SERVICE permission
                if (ContextCompat.checkSelfPermission(getContext(), Manifest.permission.FOREGROUND_SERVICE) == PackageManager.PERMISSION_GRANTED) {
                    Log.d("FOREGROUND_SERVICE", "Permission already granted");
                    // if it is granted, open the Background Measurements Fragment
                    // open Background Measurements Fragment

                    // get an instance of the Fragment Manager
                    FragmentManager fragmentManager = SettingsFragment.super.getActivity().getSupportFragmentManager();
                    // Transaction: create and insert the new BackgroundMeasurementsFragment
                    FragmentTransaction transaction = fragmentManager.beginTransaction();
                    transaction.setReorderingAllowed(true);
                    transaction.addToBackStack(null);
                    // create New Fragment and Transaction
                    BackgroundMeasurementsFragment newFragment = new BackgroundMeasurementsFragment();
                    transaction.replace(R.id.settings_fragment, newFragment);
                    // commit changes
                    transaction.commit();
                } else {
                    Log.d("FOREGROUND_SERVICE", "Permission Not granted");
                    // ask this permission
                    ActivityCompat.requestPermissions(SettingsFragment.super.getActivity(), new String[]{Manifest.permission.FOREGROUND_SERVICE}, MainActivity.getFOREGROUND_SERVICE_PERMISSION_CODE());
                }

                return true;
            }
        });

    }


    @Override
    public boolean onPreferenceTreeClick(@NonNull Preference preference) {
        Log.d("PREFERENCES", "CLICKED: " + preference.getKey());
        return super.onPreferenceTreeClick(preference);
    }


    // change the Locale Settings
    public void changeLocale(String newValue){
        Log.d("PREFERENCES", "Language chosen: " + newValue);

        Locale locale = new Locale(newValue);
        Locale.setDefault(locale);
        Configuration config = new Configuration();
        config.locale = locale;
        config.setLayoutDirection(locale);
        getActivity().getBaseContext().getResources().updateConfiguration(config, getActivity().getBaseContext().getResources().getDisplayMetrics());
    }


    // replace the actual SettingsFragment with a new SettingsFragment
    public void setNewFragment(){
        Log.d("PREFERENCES", "Loading New Language");

        // get an instance of the Fragment Manager
        FragmentManager fragmentManager = SettingsFragment.super.getActivity().getSupportFragmentManager();
        // Transaction: create and insert the new SettingsFragment
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.setReorderingAllowed(true);
        // create New Fragment and Transaction
        SettingsFragment newFragment = new SettingsFragment();
        transaction.replace(R.id.settings_fragment, newFragment);
        // commit changes
        transaction.commit();
    }


    /**
     * Check if location permission are granted
     */
    private boolean checkLocationPermission() {
        return (ActivityCompat.checkSelfPermission(getContext(), android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED)
                || (ActivityCompat.checkSelfPermission(getContext(), android.Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED)
                || (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }


    /**
     * Intent to open system settings
     */
    private void openSystemSettings() {
        Intent settingsIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", "com.example.mapdetection", null);
        settingsIntent.setData(uri);
        startActivityForResult(settingsIntent, REQUEST_CODE_SYSTEM_SETTINGS);
    }


    /**
     * It manages the location related settings switch on the basis of granting or not permission to access the location
     */
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQUEST_CODE_SYSTEM_SETTINGS) {
            isMyLocationEnabled = checkLocationPermission();
            switchPreference.setChecked(isMyLocationEnabled);
        }
    }


    /**
     * This method allows to request the permission to Send Notifications
     */
    private void requestSendNotificationPermission() {
        // Check if it should show the user a dialog to explain him why this permission is requested.
        // This happen when the user denied the permission before and he set in settings to get notifications

        if (ActivityCompat.shouldShowRequestPermissionRationale(super.getActivity(), android.Manifest.permission.POST_NOTIFICATIONS)) {
            new android.app.AlertDialog.Builder(super.getContext())
                    .setTitle(R.string.notificationsPermissionTitle)
                    .setMessage(R.string.notificationsPermissionMess)
                    .setPositiveButton("Ok", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            ActivityCompat.requestPermissions(SettingsFragment.super.getActivity(), new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, MainActivity.getPOST_NOTIFICATIONS_PERMISSION_CODE());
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
            ActivityCompat.requestPermissions(super.getActivity(), new String[]{Manifest.permission.POST_NOTIFICATIONS}, MainActivity.getPOST_NOTIFICATIONS_PERMISSION_CODE());
        }
    }


    /**
     * check the theme of the telephone and set icons
     * **/
    private void setIcons() {
        // check the theme
        int currentNightMode = getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        boolean isDarkTheme = currentNightMode == Configuration.UI_MODE_NIGHT_YES;

        // set the icons
        int iconResIdChart = isDarkTheme ? R.drawable.ic_area_chart_white : R.drawable.ic_area_chart;
        ListPreference measurementsNumPreference = findPreference("measurementsNum");
        measurementsNumPreference.setIcon(iconResIdChart);

        int iconResIdTime = isDarkTheme ? R.drawable.ic_time_white : R.drawable.ic_time;
        ListPreference measurementsIntervalPreference = findPreference("measurementsInterval");
        measurementsIntervalPreference.setIcon(iconResIdTime);

        int iconResIdPeople = isDarkTheme ? R.drawable.ic_people_white : R.drawable.ic_people;
        SwitchPreferenceCompat sharingDataPreference = findPreference("sharingData");
        sharingDataPreference.setIcon(iconResIdPeople);

        int iconResIdLanguage = isDarkTheme ? R.drawable.ic_language_white : R.drawable.ic_language;
        ListPreference languagePreference = findPreference("language");
        languagePreference.setIcon(iconResIdLanguage);

        int iconResIdNotifications = isDarkTheme ? R.drawable.ic_notifications_white : R.drawable.ic_notifications;
        SwitchPreferenceCompat notificationsPreference = findPreference("notifications");
        notificationsPreference.setIcon(iconResIdNotifications);

        int iconResIdLocation = isDarkTheme ? R.drawable.ic_location_white : R.drawable.ic_location;
        SwitchPreferenceCompat locationPreference = findPreference("location");
        locationPreference.setIcon(iconResIdLocation);

    }
}
