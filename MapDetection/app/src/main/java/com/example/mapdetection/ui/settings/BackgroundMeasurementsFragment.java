package com.example.mapdetection.ui.settings;

import android.Manifest;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.preference.ListPreference;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;
import androidx.preference.SwitchPreferenceCompat;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.MyForegroundService;
import com.example.mapdetection.R;

public class BackgroundMeasurementsFragment extends PreferenceFragmentCompat {

    String WIFI_BACK_KEY;
    String LTE_BACK_KEY;
    String NOISE_BACK_KEY;
    String BACK_FREQUENCY_KEY;
    private SwitchPreferenceCompat switchPreference;
    private boolean isBackgroundLocationEnabled; // flag for location enablement
    private boolean isAudioEnabled; // flag for audio enablement

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.background_measurements_settings, rootKey);

        setIcons();

        WIFI_BACK_KEY = MainActivity.getWIFI_BACK_KEY();
        LTE_BACK_KEY = MainActivity.getLTE_BACK_KEY();
        NOISE_BACK_KEY = MainActivity.getNOISE_BACK_KEY();
        BACK_FREQUENCY_KEY = MainActivity.getBACK_FREQUENCY_KEY();

        // if the background location permission is not granted, set every switch as disabled
        isBackgroundLocationEnabled = checkBackgroundLocationPermission();
        if(!isBackgroundLocationEnabled) {
            switchPreference = findPreference(WIFI_BACK_KEY);
            switchPreference.setChecked(false);
            switchPreference = findPreference(LTE_BACK_KEY);
            switchPreference.setChecked(false);
            switchPreference = findPreference(NOISE_BACK_KEY);
            switchPreference.setChecked(false);
        } else {
            isAudioEnabled = checkAudioPermission();
            switchPreference = findPreference(NOISE_BACK_KEY);
            if(MainActivity.getSharedPreferences().getBoolean(NOISE_BACK_KEY, false) && isAudioEnabled) {
                switchPreference.setChecked(true);
            } else {
                switchPreference.setChecked(false);
            }

        }

        // associate listener to BACK_FREQUENCY_KEY Preference
        // set Extra Data in the Intent Result
        getPreferenceManager().findPreference(BACK_FREQUENCY_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                // set Extra Data in the Intent Result
                BackgroundMeasurementsFragment.super.getActivity().getIntent().putExtra("back_freq", newValue.toString());

                return true;
            }
        });

        // associate listener to WIFI_BACK_KEY Preference
        // set Extra Data in the Intent Result
        getPreferenceManager().findPreference(WIFI_BACK_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                /** check if Background Location Permission is granted, it is necessary for background measurements **/
                if ( (newValue.equals(true)) && !(checkBackgroundLocationPermission())) {
                    Log.d("PREFERENCES", "Request Access Background Location Permission");
                    switchPreference = findPreference(WIFI_BACK_KEY);
                    openSystemSettings();
                }

                // set Extra Data in the Intent Result
                BackgroundMeasurementsFragment.super.getActivity().getIntent().putExtra("signal_back", newValue.toString());

                return true;
            }
        });

        // associate listener to LTE_BACK_KEY Preference
        // set Extra Data in the Intent Result
        getPreferenceManager().findPreference(LTE_BACK_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                /** check if Background Location Permission is granted, it is necessary for background measurements **/
                if ( (newValue.equals(true)) && !(checkBackgroundLocationPermission())) {
                    Log.d("PREFERENCES", "Request Access Background Location Permission");
                    switchPreference = findPreference(LTE_BACK_KEY);
                    openSystemSettings();
                }

                // set Extra Data in the Intent Result
                BackgroundMeasurementsFragment.super.getActivity().getIntent().putExtra("signal_back", newValue.toString());

                return true;
            }
        });

        // associate listener to NOISE_BACK_KEY Preference
        // set Extra Data in the Intent Result
        getPreferenceManager().findPreference(NOISE_BACK_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                /** check if Background Location & Audio Permission Permission is granted, it is necessary for background measurements **/
                if ( (newValue.equals(true)) && ( !(checkBackgroundLocationPermission()) || !(checkAudioPermission()) )) {
                    Log.d("PREFERENCES", "Request Audio and Access Background Location Permission");
                    switchPreference = findPreference(NOISE_BACK_KEY);
                    openSystemSettingsForNoise();
                } else {
                    /** check if the Android Version is >= 11,
                     * if yes alert the user that measurements can be taken only if app is open **/
                    Log.d("NOISE NEW VALUE",  String.valueOf(newValue));
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && newValue.toString().equals("true")) {
                        /* version >= 11 */
                        Toast.makeText(BackgroundMeasurementsFragment.super.getContext(), getString(R.string.noiseAlert), Toast.LENGTH_SHORT).show();
                    }
                }

                // set Extra Data in the Intent Result
                BackgroundMeasurementsFragment.super.getActivity().getIntent().putExtra("signal_back", newValue.toString());

                return true;
            }
        });

    }


    public void requestChangeWifiStatePermission() {
        if (ActivityCompat.shouldShowRequestPermissionRationale(super.getActivity(), android.Manifest.permission.CHANGE_WIFI_STATE)) {
            new android.app.AlertDialog.Builder(super.getContext())
                    .setTitle(R.string.changeWifiStatePermissionTitle)
                    .setMessage(R.string.changeWifiStatePermissionMess)
                    .setPositiveButton("Ok", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            ActivityCompat.requestPermissions(BackgroundMeasurementsFragment.super.getActivity(), new String[]{android.Manifest.permission.CHANGE_WIFI_STATE}, MainActivity.getCHANGE_WIFI_STATE_PERMISSION_CODE());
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
            ActivityCompat.requestPermissions(super.getActivity(), new String[]{Manifest.permission.CHANGE_WIFI_STATE}, MainActivity.getCHANGE_WIFI_STATE_PERMISSION_CODE());
        }
    }


    private boolean checkBackgroundLocationPermission() {
        return (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }


    private boolean checkAudioPermission() {
        return (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED);
    }


    /**
     * Intent to open  system settings
     */
    private void openSystemSettings() {
        Intent settingsIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", "com.example.mapdetection", null);
        settingsIntent.setData(uri);
        startActivityForResult(settingsIntent, MainActivity.getACCESS_BACKGROUND_LOCATION_PERMISSION_CODE());
        Toast.makeText(super.getContext(), getString(R.string.locationPermissionToast), Toast.LENGTH_SHORT).show();
    }


    private void openSystemSettingsForNoise() {
        Intent settingsIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", "com.example.mapdetection", null);
        settingsIntent.setData(uri);
        startActivityForResult(settingsIntent, MainActivity.getRECORD_AUDIO_PERMISSION_CODE());
        Toast.makeText(super.getContext(), getString(R.string.locationAndAudioPermissionToast), Toast.LENGTH_SHORT).show();
    }


    /**
     * It manages the Wifi/Lte/Noise settings switch on the basis of granting or not permission to access the background location
     */
    @Override
    public void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == MainActivity.getACCESS_BACKGROUND_LOCATION_PERMISSION_CODE()) {
            Log.d("PREFERENCES", "Background Location Permission Result");
            isBackgroundLocationEnabled = checkBackgroundLocationPermission();
            switchPreference.setChecked(isBackgroundLocationEnabled);
        }
        if (requestCode == MainActivity.getRECORD_AUDIO_PERMISSION_CODE()) {
            Log.d("PREFERENCES", "Audio and Location Permission Result");
            isAudioEnabled = checkAudioPermission();
            isBackgroundLocationEnabled = checkBackgroundLocationPermission();
            if(isAudioEnabled && isBackgroundLocationEnabled) {
                switchPreference.setChecked(true);
            } else {
                switchPreference.setChecked(false);
            }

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
        int iconResIdWifi = isDarkTheme ? R.drawable.ic_wifi_white : R.drawable.ic_wifi;
        SwitchPreferenceCompat wifiPreference = findPreference("wifiAutomaticMeasurements");
        wifiPreference.setIcon(iconResIdWifi);

        int iconResIdLte = isDarkTheme ? R.drawable.ic_lte_white : R.drawable.ic_lte;
        SwitchPreferenceCompat ltePreference = findPreference("lteAutomaticMeasurements");
        ltePreference.setIcon(iconResIdLte);

        int iconResIdNoise = isDarkTheme ? R.drawable.ic_noise_white : R.drawable.ic_noise;
        SwitchPreferenceCompat noisePreference = findPreference("noiseAutomaticMeasurements");
        noisePreference.setIcon(iconResIdNoise);

        int iconResIdFreq = isDarkTheme ? R.drawable.ic_time_white : R.drawable.ic_time;
        ListPreference freqPreference = findPreference("backgroundFrequency");
        freqPreference.setIcon(iconResIdFreq);


    }

}
