package com.example.mapdetection.ui.wifi;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Bitmap;
import android.graphics.Color;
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

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.MainActivityInterface;
import com.example.mapdetection.MyTileProvider;
import com.example.mapdetection.OnMapReadyListener;
import com.example.mapdetection.R;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentWifiBinding;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.WifiData;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Tile;
import com.google.android.gms.maps.model.TileOverlayOptions;

import java.io.ByteArrayOutputStream;
import java.util.Date;
import java.util.List;

import mil.nga.mgrs.MGRS;
import mil.nga.mgrs.tile.MGRSTileProvider;

public class WifiFragment extends Fragment implements
        TakeSignalStrength, OnMapReadyListener, OnMapReadyCallback {

    private FragmentWifiBinding binding;
    private WifiViewModel wifiViewModel;
    private MainActivityInterface mainActivityInterface;
    private GoogleMap map;

    private MyTileProvider tileProvider; // My Tile Provider
    private Location userLocation;
    private String mgrsCoord;

    private List<WifiData> myWifiData;

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mainActivityInterface = (MainActivityInterface) context;
    }


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        // get the reference to the ViewModel
        wifiViewModel = new ViewModelProvider(this).get(WifiViewModel.class);

        binding = FragmentWifiBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        // todo: to delete the textView
        final TextView textView = binding.textHome;
        //wifiViewModel.getWifiData().observe(getViewLifecycleOwner(), textView::setText);

        // observe LiveData: wifiData
        wifiViewModel.getWifiData().observe(this, new Observer<List<WifiData>>() {
            @Override
            public void onChanged(List<WifiData> wifiData) {
                myWifiData = wifiData;
                Log.d("WIFI LiveData", "Wifi LiveData Changed");
                Log.d("WIFI Elements Num", String.valueOf(wifiData.size()));

                // todo: to delete
                textView.setText(String.valueOf(wifiData.size()) + " wifi data in db");

                // todo: get only the last n values of a specific area

                // todo: split data in range and match colors

            }
        });

        return root;
    }


    @Override
    public void onMapReady(GoogleMap googleMap) {
        this.map = googleMap;
        if (map != null) {
            applyMyTileProvider();
            testColorTile();
        }

    }

    public void setUserLocation(Location location) {
        this.userLocation = location;
    }

    /**
     * Apply the MGRS grid to the map
     */
    private void applyMGRSTileOverlay() {
        MGRSTileProvider tileProvider = MGRSTileProvider.create(requireContext());
        map.addTileOverlay(new TileOverlayOptions().tileProvider(tileProvider));
    }

    /**
     * Apply MyTileProvider to the map: draw the grid
     */
    private void applyMyTileProvider() {
        tileProvider = new MyTileProvider(this.getContext(), myWifiData, getSignalName(), mainActivityInterface);
        map.addTileOverlay(new TileOverlayOptions().tileProvider(tileProvider));
    }

    private static final int TILE_SIZE_DP = 256;

    public void testColorTile() {
        Log.d("TEST", "color tile");
        Tile tile = tileProvider.getTile(4, 2, 3);
        Bitmap coordTile;
        int color = Color.RED;
        coordTile = tileProvider.drawTileCoordsColor(4, 2, 3, color);

        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        coordTile.compress(Bitmap.CompressFormat.PNG, 0, stream);
        byte[] bitmapData = stream.toByteArray();
        Tile newTile = new Tile((int) (TILE_SIZE_DP * tileProvider.getScaleFactor()),
                (int) (TILE_SIZE_DP * tileProvider.getScaleFactor()), bitmapData);

    }


    /**
     * Allows to get tile id to managed it
     */
    public void manageUserCurrentTile() {
        if (userLocation != null) {
            double userLatitude = userLocation.getLatitude();
            double userLongitude = userLocation.getLongitude();

            /*

            LatLng latLng = new LatLng(userLatitude, userLongitude);
            MGRS mgrs = tileProvider.getMGRS(latLng);
            mgrsCoord = mgrs.coordinate() + "   Lat: " + userLatitude + "   Long: " + userLongitude;
            Toast.makeText(WifiFragment.super.getContext(), mgrsCoord, Toast.LENGTH_LONG).show();
            Log.d("MGRS:", mgrsCoord);

             */
        }
        else {
            Toast.makeText(WifiFragment.super.getContext(), "Position NULL", Toast.LENGTH_LONG).show();
            Log.d("MGRS:", "Position NULL");
        }
    }


    /**
     * This method allows to obtain the average wifi signal strength value around the device
     */
    @Override
    @SuppressLint("MissingPermission")
    public void getSignalStrength() {
        Location actualLocation = MainActivity.getActualLocation();
        Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));
        Date date = MainActivity.getActualDateTime();
        Log.d("ACTUAL DATETIME", String.valueOf(date));

        WifiManager wifiManager = (WifiManager) super.getContext().getSystemService(Context.WIFI_SERVICE);
        if (wifiManager != null) {
            if (wifiManager.isWifiEnabled()) { // If Wifi is not enabled on the device, a Toast message invites the user to activate it

                //manageUserCurrentTile(); // Get mgrs coordinates

                List<ScanResult> wifiResultsList = wifiManager.getScanResults();
                double max = 1;

                //SSID wifi identifier, the name
                for (ScanResult scanResult : wifiResultsList) {
                    Log.d("WIFI", String.valueOf(scanResult));
                        /*
                        For each router wifi detected
                        Return the power of the signal measured in RSSI
                        RSSI = Receive Signal Strength Indicator = wifi signal strength in dB
                        scanResult.level: negative val (near 0, higher strength)
                         */

                    if(scanResult.level > max || max == 1) {
                        max = scanResult.level;
                    }
                }
                Log.d("WIFI Max Signal", String.valueOf(max));

                // SAVE THE NEW MEASUREMENT IN DB
                wifiViewModel.insertWifiData(new WifiData(max, actualLocation.getLatitude(), actualLocation.getLongitude(), date));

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
        return "Wifi";
    }


    @Override
    public DbData getLastData() {
        if(myWifiData.size() > 0){
            return myWifiData.get(0);
        }
        return null;
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}