package com.example.mapdetection.ui.lte;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.telephony.CellInfo;
import android.telephony.CellInfoLte;
import android.telephony.CellSignalStrength;
import android.telephony.TelephonyManager;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.AbsoluteSizeSpan;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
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
import com.example.mapdetection.databinding.FragmentLteBinding;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.WifiData;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;

import java.util.Date;
import java.util.HashMap;
import java.util.List;

public class LteFragment extends Fragment implements TakeSignalStrength, OnMapReadyListener {

    private FragmentLteBinding binding;
    private LteViewModel lteViewModel;
    private MainActivityInterface mainActivityInterface;
    private GoogleMap map;
    private MyTileProvider tileProvider; // My Tile Provider
    private TileOverlay tileOverlay; // Tile Overlay on the Map
    private boolean isGridDrawn = false;
    private Location userLocation;

    private List<LteData> myLteData;
    private List<LteData> remoteLteData;
    private List<LteData> dataToShow;
    private MeasurementListener measurementListener;
    boolean isXChanged = false;
    boolean dataToShowSet = false;

    private HashMap<Marker, String> markerTextMap = new HashMap<>(); // TODO DELETE

    private Dialog dialog;

    public void setAlertDialog(Dialog dialog) {
        this.dialog = dialog;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mainActivityInterface = (MainActivityInterface) context;
    }


    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState)
    {
        // get the reference to the ViewModel
        lteViewModel = new ViewModelProvider(this).get(LteViewModel.class);

        binding = FragmentLteBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textDashboard;
        //wifiViewModel.getWifiData().observe(getViewLifecycleOwner(), textView::setText);

        // observe LiveData: lteData
        lteViewModel.getLteData().observe(this, new Observer<List<LteData>>() {
            @Override
            public void onChanged(List<LteData> lteData) {
                myLteData = lteData;

                // when a new Measurement is done, update the Tile Provider Overlay
                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
                    Log.d("LOCAL LTE DATA", "observed, get " + myLteData.size() + " data");
                    textView.setText(String.valueOf(myLteData.size()) + " local data");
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
        // observe remote lteData
        lteViewModel.getRemoteLteData().observe(this, new Observer<List<LteData>>() {
            @Override
            public void onChanged(List<LteData> lteData) {
                remoteLteData = lteData;

                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("REMOTE")) {
                    Log.d("REMOTE LTE DATA", "observed, get " + remoteLteData.size() + " data");
                    //textView.setText(String.valueOf(remoteLteData.size()) + " remote data");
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
                if(mainActivityInterface.isInternetConnected() && !dataToShow.equals(remoteLteData)) {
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

        TelephonyManager telephonyManager = (TelephonyManager) super.getContext().getSystemService(Context.TELEPHONY_SERVICE);

        // Creation of an HandlerThread to take a new measurement
        HandlerThread handlerThread = new HandlerThread("LteMeasurementThread");
        handlerThread.start();

        // Creation of an handler associated to HandlerThread
        Handler handler = new Handler(handlerThread.getLooper());

        // Execution of the code in this other thread
        handler.post(new Runnable() {
            @Override
            public void run() {

                Location actualLocation = MainActivity.getActualLocation();
                Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));
                Date date = MainActivity.getActualDateTime();
                Log.d("ACTUAL DATETIME", String.valueOf(date));

                if (telephonyManager != null) {
                    List<CellInfo> cellInfoList = telephonyManager.getAllCellInfo();
                    if (cellInfoList != null && !cellInfoList.isEmpty()) {
                        CellInfo cellInfo = cellInfoList.get(0);
                        if (cellInfo instanceof CellInfoLte) {
                            CellSignalStrength signalStrength = ((CellInfoLte) cellInfo).getCellSignalStrength();
                            Log.d("LTE dBm", String.valueOf(signalStrength.getDbm())); // decibel-milli watt (dBm)

                            // SAVE THE NEW MEASUREMENT IN DB (from a method in the main activity. We can't save data in db from a different thread but only in the UiThread)
                            if (measurementListener != null) {
                                measurementListener.onLteMeasurement((double) signalStrength.getDbm(), actualLocation.getLatitude(), actualLocation.getLongitude(), date);
                            }

                            showAlertDialog(actualLocation);
                        }
                    }
                }
            }
        });
    }


    /**
     * Show the popup to insert text after a new registration
     */
    private void showAlertDialog(Location uLocation) {

        LayoutInflater inflater = LayoutInflater.from(getContext());
        View popupView = inflater.inflate(R.layout.add_text_popup, null);
        popupView.setPadding(80, 50, 80, 0);

        AlertDialog.Builder builder = new AlertDialog.Builder(getContext());
        builder.setView(popupView);

        EditText message = popupView.findViewById(R.id.editTextTextMultiLine);

        builder.setNegativeButton(getString(R.string.cancel_button_text), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                // Close dialog
                dialog.dismiss();
            }
        });

        builder.setPositiveButton(getString(R.string.ok_button_text), new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                String text2add = message.getText().toString();

                Handler mainHandler = new Handler(Looper.getMainLooper());
                mainHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        // Add marker and show popup
                        LatLng userPosition = new LatLng(uLocation.getLatitude(), uLocation.getLongitude());
                        MarkerOptions markerOptions = new MarkerOptions()
                                .position(userPosition);
                        Marker marker = map.addMarker(markerOptions);

                        markerTextMap.put(marker, text2add); // TODO DELETE

                        // Salva il testo inserito nel marker o esegui altre azioni necessarie
                        //marker.setSnippet(text2add);
                        //marker.showInfoWindow();

                        // Close dialog
                        dialog.dismiss();
                    }
                });
            }
        });

        AlertDialog alertDialog = builder.create();
        alertDialog.show();
    }


    @Override
    public String getSignalName() {
        return "LTE";
    }


    @Override
    public Date getLastDate(Location currentLocation) {
        if(myLteData.size() > 0 && currentLocation != null){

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
            dataToShow = myLteData;
        } else {
            if(mainActivityInterface.isInternetConnected()) {
                if(remoteLteData == null) {
                    getRemoteData();
                }
                dataToShow = remoteLteData;
            } else {
                dataToShow = myLteData;
                if(MainActivity.getShowAlertConnection()) {
                    Toast.makeText(getContext(), getString(R.string.connectivity), Toast.LENGTH_SHORT).show();
                    MainActivity.setShowAlertConnection(false);
                }
            }
        }
        dataToShowSet = true;
    }
}