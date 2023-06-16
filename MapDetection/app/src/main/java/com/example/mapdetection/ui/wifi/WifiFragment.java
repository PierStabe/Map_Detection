package com.example.mapdetection.ui.wifi;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Toolbar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.room.InvalidationTracker;
import androidx.lifecycle.Observer;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.OnMapReadyListener;
import com.example.mapdetection.R;
import com.example.mapdetection.SettingsFragment;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentWifiBinding;
import com.example.mapdetection.model.WifiData;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.TileOverlayOptions;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import java.util.ArrayList;
import java.util.List;

import mil.nga.mgrs.tile.MGRSTileProvider;

public class WifiFragment extends Fragment implements TakeSignalStrength, OnMapReadyListener {

    private FragmentWifiBinding binding;
    private WifiViewModel wifiViewModel;

    private GoogleMap map;

    // MGRS tile provider
    private MGRSTileProvider tileProvider = null;


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        // get the reference to the ViewModel
        wifiViewModel = new ViewModelProvider(this).get(WifiViewModel.class);

        binding = FragmentWifiBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textHome;
        //wifiViewModel.getWifiData().observe(getViewLifecycleOwner(), textView::setText);

        // observe LiveData: wifiData
        wifiViewModel.getWifiData().observe(this, new Observer<List<WifiData>>() {
            @Override
            public void onChanged(List<WifiData> wifiData) {
                Log.d("WIFI LiveData", "Wifi LiveData Changed");
                Log.d("WIFI Elements Num", String.valueOf(wifiData.size()));
                for(WifiData data : wifiData) {
                    Log.d("WIFI Element", "lat: " + data.getLat() + " long: " + data.getLng());
                }
            }
        });

        return root;
    }


    @Override
    public void onMapReady(GoogleMap googleMap) {
        this.map = googleMap;
        if (map != null) {
            applyMGRSTileOverlay();
        }
    }


    /**
     * Apply the MGRS grid to the map
     */
    private void applyMGRSTileOverlay() {
        tileProvider = MGRSTileProvider.create(requireContext());
        map.addTileOverlay(new TileOverlayOptions().tileProvider(tileProvider));
    }


    /**
     * This method allows to obtain the average wifi signal strength value around the device
     */
    @Override
    @SuppressLint("MissingPermission")
    public void getSignalStrength() {
        Location actualLocation = MainActivity.getActualLocation();
        Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));

        WifiManager wifiManager = (WifiManager) super.getContext().getSystemService(Context.WIFI_SERVICE);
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
                        RSSI = Receive Signal Strength Indicator = wifi signal strength in dB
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

                Toast.makeText(super.getContext(), getString(R.string.wifiMeasurement), Toast.LENGTH_SHORT).show();

            } else {
                showAlertMessage(getString(R.string.attention), getString(R.string.wifiDisabled));
            }
        } else {
            showAlertMessage(getString(R.string.attention), getString(R.string.wifiNotAvailable));
        }
    }


    public void showAlertMessage(String title, String message) {
        AlertDialog.Builder builder = new AlertDialog.Builder(super.getContext());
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

        // Create and show the popup
        AlertDialog alertDialog = builder.create();
        alertDialog.show();
    }


    @Override
    public String getSignalName() {
        return getString(R.string.title_wifi);
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}