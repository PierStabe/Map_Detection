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
import android.widget.EditText;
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
import com.example.mapdetection.OnMessageEnteredListener;
import com.example.mapdetection.R;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentWifiBinding;
import com.example.mapdetection.model.entities.MeasurementDescription;
import com.example.mapdetection.model.entities.WifiData;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class WifiFragment extends Fragment implements
        TakeSignalStrength, OnMapReadyListener, OnMapReadyCallback {

    private FragmentWifiBinding binding;
    private WifiViewModel wifiViewModel;

    private MainActivityInterface mainActivityInterface;
    private double max = 0;
    private GoogleMap map;
    private MyTileProvider tileProvider; // My Tile Provider
    private TileOverlay tileOverlay; // Tile Overlay on the Map
    private boolean isGridDrawn = false;
    private Location userLocation;

    private List<WifiData> myWifiData;
    private List<WifiData> remoteWifiData;
    private List<MeasurementDescription> myMeasurementDescriptionData;
    private List<MeasurementDescription> remoteMeasurementDescriptionData;
    private List<WifiData> dataToShow;
    private List<MeasurementDescription> descriptionMarkerToShow;
    private List<Marker> markerDescriptionList;
    private MeasurementListener measurementListener;

    boolean isXChanged = false;
    int showIconZoom = 10;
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

        markerDescriptionList = new ArrayList<>();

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

        // observe LiveData: measurementDescriptionData
        wifiViewModel.getMeasurementDescriptionData().observe(this, new Observer<List<MeasurementDescription>>() {
            @Override
            public void onChanged(List<MeasurementDescription> measurementDescriptions) {
                myMeasurementDescriptionData = measurementDescriptions;

                // when a new Measurement is done, update icons on Map
                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
                    Log.d("MEASUREMENT DESCRIPTION DATA", myMeasurementDescriptionData.size() + " data in db");
                    if(tileProvider != null) {
                        insertDescriptionMarkers();
                    }
                }
            }
        });

        getRemoteData();

        return root;
    }


    /**
     * Get data from remote Firebase Db
     */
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

        // observe remote measurementDescriptionData
        wifiViewModel.getRemoteMeasurementDescriptionData().observe(this, new Observer<List<MeasurementDescription>>() {
            @Override
            public void onChanged(List<MeasurementDescription> measurementDescriptions) {
                remoteMeasurementDescriptionData = measurementDescriptions;

                // when a new Measurement is done, update icons on Map
                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("REMOTE")) {
                    Log.d("REMOTE MEASUREMENT DESCRIPTION DATA", "observed, get " + remoteMeasurementDescriptionData.size() + " data");
                    if(tileProvider != null) {
                        insertDescriptionMarkers();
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
            insertDescriptionMarkers();
            addZoomHandlerToMap();
            addMarkerHandlerToMap();
            this.isGridDrawn = true;
        }
    }


    /**
     * Set Handler to Manage the Camera Position and Zoom Level: OnCameraIdleListener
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
                    insertDescriptionMarkers();
                }
                if(map.getCameraPosition().zoom > showIconZoom) {
                    insertDescriptionMarkers();
                }
                if(map.getCameraPosition().zoom <= showIconZoom) {
                    removeDescriptionMarkers();
                }
            }
        });
    }


    public void setUserLocation(Location location) {
        this.userLocation = location;
    }


    /**
     * Set Handler to Manage the Info Window of a Marker (Icon) on the Map
     */
    public void addMarkerHandlerToMap() {
        map.setOnMarkerClickListener(new GoogleMap.OnMarkerClickListener() {
            @Override
            public boolean onMarkerClick(Marker marker) {
                if(!marker.isInfoWindowShown()) {
                    showMarkerMeasurementDescription(marker);
                    marker.showInfoWindow();
                }
                // return true, so do not show popup when i click on a marker
                return true;
            }
        });
    }


    /**
     * Show the popup to show the measurement description
     */
    private void showMarkerMeasurementDescription(Marker marker) {

        LatLng markerPosition = marker.getPosition();
        double latitude = markerPosition.latitude;
        double longitude = markerPosition.longitude;
        String message = "";

        // Get the measurement description associated to this marker
        for (MeasurementDescription measurementDescription : descriptionMarkerToShow) {
            if (measurementDescription.getType().equals("WIFI")) {
                if (measurementDescription.getLng() == longitude && measurementDescription.getLat() == latitude) {
                    message = measurementDescription.getDescription();
                }
            }
        }

        // If there's not a description associated to this marker, get the default description
        if (message.equals(""))
            message = getString(R.string.noDescriptionMarker);

        marker.setSnippet(message);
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
     * Insert Marker Icons on Map, to show the description users measurement
     */
    public void insertDescriptionMarkers() {
        if(MainActivity.getSharedPreferences().getString(MainActivity.getSHOW_ICONS_KEY(), "true").equals("false")) {
            removeDescriptionMarkers();
            return;
        }

        if(map.getCameraPosition().zoom > showIconZoom) {
            dataToShowSet = false;
            removeDescriptionMarkers();
            setDataToShow();

            while (!dataToShowSet) {}

            List<MeasurementDescription> lteMarkers = new ArrayList<>();
            for (MeasurementDescription md : descriptionMarkerToShow) {
                if (md.getType().equals("WIFI")) {
                    lteMarkers.add(md);
                }
            }

            /** check if in a specific area there are more MeasurementDescriptions, draw only the last one */
            // Sort data in the dataList, so that the data are in descending order by dateTime val
            Collections.sort(lteMarkers, MeasurementDescription.comparator);

            List<MeasurementDescription> newDescriptionMarkerToShow = MyTileProvider.matchDescriptionIconsWithTiles(lteMarkers, (int) map.getCameraPosition().zoom);

            for (MeasurementDescription measurementDescription : newDescriptionMarkerToShow) {
                // Check if the measurement description instance is a wifi measurement
                LatLng location = new LatLng(measurementDescription.getLat(), measurementDescription.getLng());
                MarkerOptions markerOptions = new MarkerOptions().position(location);

                BitmapDescriptor icon = BitmapDescriptorFactory.fromResource(R.drawable.ic_description);
                markerOptions.icon(icon);
                String markerTitle = "WiFi " + getResources().getString(R.string.markerDescriptionTitle);
                markerOptions.title(markerTitle);
                Marker marker = map.addMarker(markerOptions);
                markerDescriptionList.add(marker);
            }
        }
    }


    public void removeDescriptionMarkers() {
        for(Marker marker : markerDescriptionList) {
            marker.remove();
        }
        markerDescriptionList = new ArrayList<>();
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
                        max = 1;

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

                        // Show popup to add a description to the measurement
                        showAlertDialog(new OnMessageEnteredListener() {
                            @Override
                            public void onMessageEntered(String message) {
                                // SAVE THE NEW MEASUREMENT IN DB (from a method in the main activity. We can't save data in db from a different thread but only in the UiThread)
                                if (measurementListener != null) {
                                    measurementListener.onWifiMeasurement(max, actualLocation.getLatitude(), actualLocation.getLongitude(), date, message);
                                }
                            }
                        });
                    }
                });
            } else {
                showAlertMessage(getString(R.string.attention), getString(R.string.wifiDisabled));
            }
        } else {
            showAlertMessage(getString(R.string.attention), getString(R.string.wifiNotAvailable));
        }
    }


    /**
     * Show the popup to insert text after a new registration
     */
    private void showAlertDialog(OnMessageEnteredListener listener) {

        LayoutInflater inflater = LayoutInflater.from(getContext());
        View popupView = inflater.inflate(R.layout.add_text_popup, null);
        popupView.setPadding(80, 50, 80, 0);

        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(getContext());
        builder.setView(popupView);

        EditText message = popupView.findViewById(R.id.editTextTextMultiLine);
        String text2add = "";

        builder.setNegativeButton(getString(R.string.cancel_button_text), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                listener.onMessageEntered(""); // Pass null when no message is entered
                // Close dialog
                dialog.dismiss();
            }
        });

        builder.setPositiveButton(getString(R.string.ok_button_text), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String text2add = message.getText().toString();
                listener.onMessageEntered(text2add);
                // Close dialog
                dialog.dismiss();
            }
        });

        android.app.AlertDialog alertDialog = builder.create();
        alertDialog.show();
    }


    /**
     * Alert messages to inform the user of an error while registering the wifi signal
     */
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
            removeDescriptionMarkers();
        }

        if (map != null) {
            // Remove listener OnCameraIdleListener and OnMarkerClickListener
            map.setOnCameraIdleListener(null);
            map.setOnMarkerClickListener(null);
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
            insertDescriptionMarkers();
        }
        super.onResume();
    }


    public void isXChanged(boolean b) {
        this.isXChanged = b;
    }


    public void setDataToShow() {
        if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
            dataToShow = myWifiData;
            descriptionMarkerToShow = myMeasurementDescriptionData;
        } else {
            if(mainActivityInterface.isInternetConnected()) {
                if(remoteWifiData == null) {
                    getRemoteData();
                }
                dataToShow = remoteWifiData;
                descriptionMarkerToShow = remoteMeasurementDescriptionData;
            } else {
                dataToShow = myWifiData;
                descriptionMarkerToShow = myMeasurementDescriptionData;
                if(MainActivity.getShowAlertConnection()) {
                    Toast.makeText(getContext(), getString(R.string.connectivity), Toast.LENGTH_SHORT).show();
                    MainActivity.setShowAlertConnection(false);
                }
            }
        }
        dataToShowSet = true;
    }
}