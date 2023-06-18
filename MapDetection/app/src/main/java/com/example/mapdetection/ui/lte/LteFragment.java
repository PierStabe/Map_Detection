package com.example.mapdetection.ui.lte;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.os.Build;
import android.os.Bundle;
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

    private MGRSTileProvider tileProvider; // MGRS tile provider
    private Location userLocation;
    private String mgrsCoord;

    private List<LteData> myLteData;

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
        if (map != null)
            applyMGRSTileOverlay();
    }


    public void setUserLocation(Location location) {
        this.userLocation = location;
    }


    /**
     * Apply the MGRS grid to the map
     */
    private void applyMGRSTileOverlay() {
        tileProvider = MGRSTileProvider.create(requireContext());
        map.addTileOverlay(new TileOverlayOptions().tileProvider(tileProvider));
    }


    /**
     * Allows to get tile id to managed it
     */
    public void manageUserCurrentTile() {
        if (userLocation != null) {
            double userLatitude = userLocation.getLatitude();
            double userLongitude = userLocation.getLongitude();

            LatLng latLng = new LatLng(userLatitude, userLongitude);
            MGRS mgrs = tileProvider.getMGRS(latLng);
            mgrsCoord = mgrs.coordinate() + "   Lat: " + userLatitude + "   Long: " + userLongitude;
            Toast.makeText(LteFragment.super.getContext(), mgrsCoord, Toast.LENGTH_LONG).show();
            Log.d("MGRS:", mgrsCoord);
        }
        else {
            Toast.makeText(LteFragment.super.getContext(), "Position NULL", Toast.LENGTH_LONG).show();
            Log.d("MGRS:", "Position NULL");
        }
    }


    /**
     * This method allows to obtain the average wifi signal strength value around the device
     */
    @Override
    @SuppressLint("MissingPermission")
    public  void getSignalStrength() {
        Location actualLocation = MainActivity.getActualLocation();
        Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));
        Date date = MainActivity.getActualDateTime();
        Log.d("ACTUAL DATETIME", String.valueOf(date));


        TelephonyManager telephonyManager = (TelephonyManager) super.getContext().getSystemService(Context.TELEPHONY_SERVICE);
        if (telephonyManager != null) {

            manageUserCurrentTile(); // Get mgrs coordinates

                    /*  TODO
                    RICORDA CHE QUESTO COSTRUTTO IF-ELSE SEGUENTE CATTURA IL SEGNALE LTE COSTANTEMENTE
                    QUESTO VA BENE SE L'OPERAZIONE E' SVOLTA IN BACKGROUND MA E' DA CAMBIARE SE E' L'UTENTE
                    A VOLER EFFETTUARE UNA MISURAZIONE IN UN CERTO ISTANTE.
                    QUINDI BISOGNA INSERIRE QUESTO PEZZO DI CODICE IN UN TIMER (es 10'') IN MODO CHE QUANDO L'UTENTE
                    VUOLE MISURARE IL SEGNALE LTE E PREME IL PULSANTE, LA REGISTRAZIONE TERMINA AD ESAURIMENTO DEL TEMPO
                    */
            // Check if API version >= 31 (Android 12) because PhoneStateListener is deprecated
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                CellInfo cellInfo = telephonyManager.getAllCellInfo().get(0);
                if (cellInfo instanceof CellInfoLte) {
                    CellSignalStrength signalStrength = ((CellInfoLte) cellInfo).getCellSignalStrength();
                    //Log.d("LTE", String.valueOf(signalStrength.getLevel()));
                    Log.d("LTE dBm", String.valueOf(signalStrength.getDbm())); // decibel-milli watt (dBm)

                    // SAVE THE NEW MEASUREMENT IN DB
                    lteViewModel.insertLteData(new LteData((double) signalStrength.getDbm(), actualLocation.getLatitude(), actualLocation.getLongitude(), date));

                }
            }
            // Else if API version < 31
            else {
                telephonyManager.listen(new PhoneStateListener() { // listen() register a new obj PhoneStateListener
                    @Override
                    public void onSignalStrengthsChanged(SignalStrength signalStrength) {
                        super.onSignalStrengthsChanged(signalStrength);
                        //Log.d("LTE", String.valueOf(signalStrength.getLevel()));
                        Log.d("LTE dBm", String.valueOf(signalStrength.getEvdoDbm())); // decibel-milli watt (dBm)

                        // SAVE THE NEW MEASUREMENT IN DB
                        lteViewModel.insertLteData(new LteData((double) signalStrength.getEvdoDbm(), actualLocation.getLatitude(), actualLocation.getLongitude(), date));

                    }
                    // signalStrength.getLevel() allows you to listen for changes in the LTE signal strength of your device thanks to the following constant
                }, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS);
            }

            Toast.makeText(super.getContext(), getString(R.string.lteMeasurement), Toast.LENGTH_SHORT).show();
        }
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