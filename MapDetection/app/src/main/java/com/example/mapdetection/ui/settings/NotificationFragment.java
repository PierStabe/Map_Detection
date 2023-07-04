package com.example.mapdetection.ui.settings;

import android.Manifest;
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
import com.example.mapdetection.R;

public class NotificationFragment extends PreferenceFragmentCompat {

    private SwitchPreferenceCompat switchPreference;
    String NOTIFICATIONS_KEY; // Automatic Measurements Notifications
    String NOTIFICATIONS_AREA_CHECK_KEY = "notificationsAreaCheck"; // Key of the Check Area Notifications Preference
    String NOTIFICATIONS_AREA_FREQ_KEY = "notificationsAreaFreq"; // Key of the Freq of Check Area Preference
    private boolean isBackgroundLocationEnabled; // flag for location enablement
    private boolean isNotificationsEnabled; // flag for ntifications enablement

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.notification_settings, rootKey);

        NOTIFICATIONS_KEY = MainActivity.getNOTIFICATIONS_KEY();
        NOTIFICATIONS_AREA_CHECK_KEY = MainActivity.getNOTIFICATIONS_AREA_CHECK_KEY();
        NOTIFICATIONS_AREA_FREQ_KEY = MainActivity.getNOTIFICATIONS_AREA_FREQ_KEY();

        isBackgroundLocationEnabled = checkBackgroundLocationPermission();
        if(!isBackgroundLocationEnabled) {
            switchPreference = findPreference(NOTIFICATIONS_AREA_CHECK_KEY);
            switchPreference.setChecked(false);
        } else {
            isNotificationsEnabled = checkNotificationsPermission();
            switchPreference = findPreference(NOTIFICATIONS_AREA_CHECK_KEY);
            if(MainActivity.getSharedPreferences().getBoolean(NOTIFICATIONS_AREA_CHECK_KEY, false) && isNotificationsEnabled) {
                switchPreference.setChecked(true);
            } else {
                switchPreference.setChecked(false);
            }
            switchPreference = findPreference(NOTIFICATIONS_KEY);
            if(MainActivity.getSharedPreferences().getBoolean(NOTIFICATIONS_KEY, false) && isNotificationsEnabled) {
                switchPreference.setChecked(true);
            } else {
                switchPreference.setChecked(false);
            }
        }


        // associate Listener to Automatic Measurements Notifications Preference
        getPreferenceManager().findPreference(NOTIFICATIONS_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                if ( (newValue.equals(true)) && !(checkNotificationsPermission())) {
                    requestSendNotificationPermission();
                }

                return true;
            }
        });

        // associate Listener to Check Area Notifications Preference
        getPreferenceManager().findPreference(NOTIFICATIONS_AREA_CHECK_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                /** check if Background Location Permission is granted,
                 * it is necessary to get Location when app has to check measurements of the area of the user in background **/
                if ( (newValue.equals(true)) && (!(checkBackgroundLocationPermission()) || !(checkNotificationsPermission())) ) {
                    switchPreference = findPreference(NOTIFICATIONS_AREA_CHECK_KEY);
                    openSystemSettingsForLocationAndNotification();
                }

                // set Extra Data in the Intent Result
                NotificationFragment.super.getActivity().getIntent().putExtra("notifications_check", newValue.toString());

                return true;
            }
        });

        // associate Listener to Freq of Check Area Preference
        getPreferenceManager().findPreference(NOTIFICATIONS_AREA_FREQ_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                // set Extra Data in the Intent Result
                NotificationFragment.super.getActivity().getIntent().putExtra("notifications_freq", newValue.toString());

                return true;
            }
        });


    }


    private boolean checkBackgroundLocationPermission() {
        return (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_BACKGROUND_LOCATION) == PackageManager.PERMISSION_GRANTED);
    }

    private boolean checkNotificationsPermission() {
        return (ActivityCompat.checkSelfPermission(getContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED);
    }

    private void openSystemSettingsForLocationAndNotification() {
        Intent settingsIntent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", "com.example.mapdetection", null);
        settingsIntent.setData(uri);
        startActivityForResult(settingsIntent, MainActivity.getRECORD_AUDIO_PERMISSION_CODE());
        Toast.makeText(super.getContext(), getString(R.string.locationAndNotificationPermissionToast), Toast.LENGTH_SHORT).show();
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
                            ActivityCompat.requestPermissions(NotificationFragment.super.getActivity(), new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, MainActivity.getPOST_NOTIFICATIONS_PERMISSION_CODE());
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


}
