package com.example.mapdetection;


import static android.app.Activity.RESULT_OK;

import android.content.Intent;

import java.util.Locale;

import android.os.Bundle;
import android.content.res.Configuration;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

public class SettingsFragment extends PreferenceFragmentCompat {
    String LANGUAGE_KEY;
    String NOTIFICATIONS_KEY;
    String LOCATION_KEY;
    String N_MEASUREMENTS_KEY;
    String X_INTERVAL_KEY;

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        setPreferencesFromResource(R.xml.mysettings, rootKey);
        LANGUAGE_KEY = MainActivity.getLANGUAGE_KEY();
        NOTIFICATIONS_KEY = MainActivity.getNOTIFICATIONS_KEY();
        LOCATION_KEY = MainActivity.getLOCATION_KEY();
        N_MEASUREMENTS_KEY = MainActivity.getN_MEASUREMENTS_KEY();
        X_INTERVAL_KEY = MainActivity.getX_INTERVAL_KEY();

        // set the Intent Result (if Preferences Does Not Change)
        SettingsFragment.super.getActivity().setResult(RESULT_OK, SettingsFragment.super.getActivity().getIntent());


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

                // TODO AGGIUNGI controllo permessi
                // Toast Alert with the new settings
                String toastText;
                if(newValue.equals(true)){
                    toastText = SettingsFragment.super.getContext().getString(R.string.notificationsOn);
                } else {
                    toastText = SettingsFragment.super.getContext().getString(R.string.notificationsOff);
                }
                Toast.makeText(SettingsFragment.super.getContext(), toastText, Toast.LENGTH_LONG).show();

                return true;
            }
        });

        // associate Listener to Location Preference
        getPreferenceManager().findPreference(LOCATION_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {

            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {
                // Toast Alert with the new settings
                String toastText;
                if(newValue.equals(true)){
                    toastText = SettingsFragment.super.getContext().getString(R.string.locationOn);
                } else {
                    toastText = SettingsFragment.super.getContext().getString(R.string.locationOff);
                }
                Toast.makeText(SettingsFragment.super.getContext(), toastText, Toast.LENGTH_LONG).show();

                return true;
            }
        });

        // associate Listener to Measurements Num Preference
        getPreferenceManager().findPreference(N_MEASUREMENTS_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            // if the Measurements Num is changed
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                // Toast Alert with the new settings
                Toast.makeText(SettingsFragment.super.getContext(), SettingsFragment.super.getContext().getString(R.string.messageMeasurementsNum) + newValue.toString(), Toast.LENGTH_LONG).show();

                return true;
            }
        });

        // associate Listener to Measurements Interval Preference
        getPreferenceManager().findPreference(X_INTERVAL_KEY).setOnPreferenceChangeListener(new Preference.OnPreferenceChangeListener() {
            // if the Measurements Num is changed
            @Override
            public boolean onPreferenceChange(@NonNull Preference preference, Object newValue) {

                // Toast Alert with the new settings
                Toast.makeText(SettingsFragment.super.getContext(), SettingsFragment.super.getContext().getString(R.string.messageMeasurementsInterval) + newValue.toString(), Toast.LENGTH_LONG).show();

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

}
