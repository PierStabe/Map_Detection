package com.example.mapdetection.ui.wifi;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.location.Location;
import android.net.wifi.ScanResult;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.MainActivityInterface;
import com.example.mapdetection.MeasurementListener;
import com.example.mapdetection.MyTileProvider;
import com.example.mapdetection.OnMapReadyListener;
import com.example.mapdetection.R;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentWifiBinding;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.WifiData;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;

import java.util.Date;
import java.util.List;

public class WifiFragment extends Fragment implements
        TakeSignalStrength, OnMapReadyListener, OnMapReadyCallback {

    private FragmentWifiBinding binding;
    private WifiViewModel wifiViewModel;
    private MainActivityInterface mainActivityInterface;
    private GoogleMap map;
    private MyTileProvider tileProvider; // My Tile Provider
    private TileOverlay tileOverlay; // Tile Overlay on the Map
    private boolean isGridDrawn = false;
    private Location userLocation;

    private List<WifiData> myWifiData;
    private List<WifiData> remoteWifiData;
    private List<WifiData> dataToShow;
    private MeasurementListener measurementListener;

    boolean isXChanged = false;
    boolean dataToShowSet = false;

    private Dialog dialog;

    public void setAlertDialog(Dialog dialog) {
        this.dialog = dialog;
    }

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

                // when a new Measurement is done, update the Tile Provider Overlay
                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
                    Log.d("LOCAL WIFI DATA", "observed, get " + myWifiData.size() + " data");
                    textView.setText(String.valueOf(myWifiData.size()) + " local data");
                    if(tileProvider != null) {
                        applyMyTileProvider();
                    }
                }

            }
        });

        getRemoteData();


        return root;
    }

    private void getRemoteData() {
        // observe remote wifiData
        wifiViewModel.getRemoteWifiData().observe(this, new Observer<List<WifiData>>() {
            @Override
            public void onChanged(List<WifiData> wifiData) {
                remoteWifiData = wifiData;

                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("REMOTE")) {
                    Log.d("REMOTE WIFI DATA", "observed, get " + remoteWifiData.size() + " data");
                    //textView.setText(String.valueOf(remoteWifiData.size()) + " remote data");
                    if(tileProvider != null) {
                        applyMyTileProvider();
                    }
                }

            }
        });
    }


    @Override
    public void onMapReady(GoogleMap googleMap) {
        this.map = googleMap;
        if (map != null && !isGridDrawn) {
            applyMyTileProvider();
            addZoomHandlerToMap();
            this.isGridDrawn = true;
        }
    }

    /** Set Handler to Manage the Camera Position and Zoom Level: OnCameraIdleListener
     * - check if the phone is connected and before it was not, so it has to load and display remote data
     */
    public void addZoomHandlerToMap() {
        map.setOnCameraIdleListener(new GoogleMap.OnCameraIdleListener() {
            @Override
            public void onCameraIdle() {
                Log.d("ZOOM", String.valueOf(map.getCameraPosition().zoom));
                if(mainActivityInterface.isInternetConnected() && !dataToShow.equals(remoteWifiData)) {
                    Log.d("CONNECTED", "set remote data");
                    applyMyTileProvider();
                }
            }
        });
    }


    public void setUserLocation(Location location) {
        this.userLocation = location;
    }


    /**
     * Apply MyTileProvider to the map: draw the grid
     */
    public void applyMyTileProvider() {
        dataToShowSet = false;
        setDataToShow();
        if(tileOverlay != null) {
            tileOverlay.remove();
        }
        while(!dataToShowSet) {}
        tileProvider = new MyTileProvider(this.getContext(), dataToShow, getSignalName(), mainActivityInterface);
        TileOverlayOptions tileOverlayOptions = new TileOverlayOptions().tileProvider(tileProvider);
        tileOverlay = map.addTileOverlay(tileOverlayOptions);
    }


    /**
     * Set the Listener to notify UiThread when new measurement data are taken
     */
    @Override
    public void setMeasurementListener(MeasurementListener listener) {
        measurementListener = listener;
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
        if (wifiManager != null) { // Checks if wifi signal is available
            if (wifiManager.isWifiEnabled()) { // If Wifi is not enabled on the device, a message invites the user to activate it

                // Creation of an HandlerThread to take a new measurement
                HandlerThread handlerThread = new HandlerThread("WifiMeasurementThread");
                handlerThread.start();

                // Creation of an handler associated to HandlerThread
                Handler handler = new Handler(handlerThread.getLooper());

                // Execution of the code in this other thread
                handler.post(new Runnable() {
                    @Override
                    public void run() {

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

                            if (scanResult.level > max || max == 1) {
                                max = scanResult.level;
                            }
                        }
                        Log.d("WIFI Max Signal", String.valueOf(max));

                        // SAVE THE NEW MEASUREMENT IN DB (from a method in the main activity. We can't save data in db from a different thread but only in the UiThread)
                        if (measurementListener != null) {
                            measurementListener.onWifiMeasurement(max, actualLocation.getLatitude(), actualLocation.getLongitude(), date);
                        }

                    }
                });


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
    public Date getLastDate(Location currentLocation) {
        if(myWifiData.size() > 0 && currentLocation != null){

            // find the last WifiData of the area of currentLocation
            Date lastData = MyTileProvider.getLastDateOfTile(currentLocation, (int) map.getCameraPosition().zoom);

            return lastData;
        }
        return null;
    }


    @Override
    public void onDestroyView() {
        if(tileOverlay != null) {
            tileOverlay.remove();
        }

        // Close popup if open
        if (dialog != null && dialog.isShowing()) {
            dialog.dismiss();
        }

        super.onDestroyView();
        binding = null;
    }


    @Override
    public void onResume() {
        // check if the X num of measurements to show in each area is changed
        if(isXChanged) {
            Log.d("ON RESUME", "recreate grid");
            isXChanged = false;
            applyMyTileProvider();
        }
        super.onResume();
    }

    public void isXChanged(boolean b) {
        this.isXChanged = b;
    }

    public void setDataToShow() {
        if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
            dataToShow = myWifiData;
        } else {
            if(mainActivityInterface.isInternetConnected()) {
                if(remoteWifiData == null) {
                    getRemoteData();
                }
                dataToShow = remoteWifiData;
            } else {
                dataToShow = myWifiData;
                if(MainActivity.getShowAlertConnection()) {
                    Toast.makeText(getContext(), getString(R.string.connectivity), Toast.LENGTH_SHORT).show();
                    MainActivity.setShowAlertConnection(false);
                }
            }
        }
        dataToShowSet = true;
    }
}