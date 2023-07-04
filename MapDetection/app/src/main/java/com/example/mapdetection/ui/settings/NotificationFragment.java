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

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.notification_settings, rootKey);


        NOTIFICATIONS_KEY = MainActivity.getNOTIFICATIONS_KEY();


        // associate Listener to Automatic Measurements Notifications Preference
        getPreferenceManager().findPreference(NOTIFICATIONS_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                if ( (newValue.equals(true)) && (ContextCompat.checkSelfPermission(NotificationFragment.super.getContext(), Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)) {
                    requestSendNotificationPermission();
                }

                return true;
            }
        });



        // associate listener to BACK_FREQUENCY_KEY Preference
        // set Extra Data in the Intent Result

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
