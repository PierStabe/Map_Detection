package com.example.mapdetection.ui.settings;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.preference.Preference;
import androidx.preference.PreferenceFragmentCompat;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.R;

public class BackgroundMeasurementsFragment extends PreferenceFragmentCompat {

    String WIFI_BACK_KEY;
    String LTE_BACK_KEY;
    String NOISE_BACK_KEY;
    String BACK_FREQUENCY_KEY;

    @Override
    public void onCreatePreferences(@Nullable Bundle savedInstanceState, @Nullable String rootKey) {
        setPreferencesFromResource(R.xml.background_measurements_settings, rootKey);

        WIFI_BACK_KEY = MainActivity.getWIFI_BACK_KEY();
        LTE_BACK_KEY = MainActivity.getLTE_BACK_KEY();
        NOISE_BACK_KEY = MainActivity.getNOISE_BACK_KEY();
        BACK_FREQUENCY_KEY = MainActivity.getBACK_FREQUENCY_KEY();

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

                // set Extra Data in the Intent Result
                BackgroundMeasurementsFragment.super.getActivity().getIntent().putExtra("signal_back", newValue.toString());

                return true;
            }
        });

    }


}
