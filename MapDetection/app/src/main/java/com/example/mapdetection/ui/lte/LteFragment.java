package com.example.mapdetection.ui.lte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.telephony.CellInfo;
import android.telephony.CellInfoLte;
import android.telephony.CellSignalStrength;
import android.telephony.PhoneStateListener;
import android.telephony.SignalStrength;
import android.telephony.TelephonyManager;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.MainActivityInterface;
import com.example.mapdetection.MeasurementListener;
import com.example.mapdetection.OnMapReadyListener;
import com.example.mapdetection.R;
import com.example.mapdetection.SensorRange;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentLteBinding;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.example.mapdetection.ui.noise.NoiseFragment;
import com.example.mapdetection.ui.wifi.WifiFragment;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.TileOverlayOptions;

import mil.nga.mgrs.MGRS;
import mil.nga.mgrs.tile.MGRSTileProvider;

public class LteFragment extends Fragment implements TakeSignalStrength, OnMapReadyListener {

    private FragmentLteBinding binding;
    private LteViewModel lteViewModel;
    private MainActivityInterface mainActivityInterface;
    private GoogleMap map;

    private Location userLocation;

    private List<LteData> myLteData;
    private MeasurementListener measurementListener;

    /*
    The PhoneStateListener object, used to capture the lte signal level, notifies every change of
    the signal level constantly. This variable is a flag to capture the signal only the first time
     */
    private boolean isSignalCaptured = false;

    // Getter and Setter for the flag (see onclick, new measurement method in Main Activity)
    public boolean getSignalCapturedFlag() { return isSignalCaptured; }
    public void setSignalCapturedFlag(boolean newVal) { isSignalCaptured = newVal; }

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

        // observe LiveData: wifiData
        lteViewModel.getLteData().observe(this, new Observer<List<LteData>>() {
            @Override
            public void onChanged(List<LteData> lteData) {
                myLteData = lteData;
                Log.d("LTE LiveData", "Lte LiveData Changed");
                Log.d("LTE Elements Num", String.valueOf(lteData.size()));
                textView.setText(String.valueOf(lteData.size()) + " lte data in db");
                for(LteData data : lteData) {
                    Log.d("LTE Element", "lat: " + data.getLat() + " long: " + data.getLng());
                }
            }
        });

        return root;
    }


    @Override
    public void onMapReady(GoogleMap googleMap) {
        this.map = googleMap;
        if (map != null) {
            //applyMGRSTileOverlay();
        }
    }


    public void setUserLocation(Location location) {
        this.userLocation = location;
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
        if (isSignalCaptured) {
            return; // Signal already captured
        }

        TelephonyManager telephonyManager = (TelephonyManager) super.getContext().getSystemService(Context.TELEPHONY_SERVICE);

        // Creation of an HandlerThread to take a new measurement
        HandlerThread handlerThread = new HandlerThread("NoiseMeasurementThread");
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
                    telephonyManager.listen(new PhoneStateListener() {
                        @Override
                        public void onSignalStrengthsChanged(SignalStrength signalStrength) {
                            super.onSignalStrengthsChanged(signalStrength);
                            if (!isSignalCaptured) {
                                Log.d("LTE dBm", String.valueOf(signalStrength.getEvdoDbm()));

                                // SAVE THE NEW MEASUREMENT IN DB (from a method in the main activity. We can't save data in db from a different thread but only in the UiThread)
                                if (measurementListener != null) {
                                    measurementListener.onLteMeasurement((double) signalStrength.getEvdoDbm(), actualLocation.getLatitude(), actualLocation.getLongitude(), date);
                                }

                                isSignalCaptured = true; // change flag value, signal captured
                                telephonyManager.listen(null, PhoneStateListener.LISTEN_NONE); // Deregister the listener to stop listening for signal changes
                            }
                        }
                    }, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS);
                }
            }
        });
    }


    @Override
    public String getSignalName() {
        return "LTE";
    }


    @Override
    public DbData getLastData() {
        if(myLteData.size() > 0 ) {
            return myLteData.get(0);
        }
        return null;
    }


    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}