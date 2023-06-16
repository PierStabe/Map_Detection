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
import androidx.lifecycle.ViewModelProvider;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.OnMapReadyListener;
import com.example.mapdetection.R;
import com.example.mapdetection.SensorRange;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentLteBinding;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.TileOverlayOptions;

import mil.nga.mgrs.tile.MGRSTileProvider;

public class LteFragment extends Fragment implements TakeSignalStrength, OnMapReadyListener {

    private FragmentLteBinding binding;

    private GoogleMap map;

    // MGRS tile provider
    private MGRSTileProvider tileProvider = null;


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        LteViewModel dashboardViewModel =
                new ViewModelProvider(this).get(LteViewModel.class);

        binding = FragmentLteBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textDashboard;
        dashboardViewModel.getText().observe(getViewLifecycleOwner(), textView::setText);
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
    public  void getSignalStrength() {
        Location actualLocation = MainActivity.getActualLocation();
        Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));

        TelephonyManager telephonyManager = (TelephonyManager) super.getContext().getSystemService(Context.TELEPHONY_SERVICE);
        if (telephonyManager != null) {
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
                    int category = SensorRange.classifySignalVal(SensorRange.getLteRange(), signalStrength.getDbm());
                    if(category == -1) {
                        Log.e("CATEGORY", "Error while classifying Lte val");
                    } else {
                        Log.d("CATEGORY", String.valueOf(category));
                    }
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
                        int category = SensorRange.classifySignalVal(SensorRange.getLteRange(), signalStrength.getEvdoDbm());
                        if(category == -1) {
                            Log.e("CATEGORY", "Error while classifying Lte val");
                        } else {
                            Log.d("CATEGORY", String.valueOf(category));
                        }
                    }
                    // signalStrength.getLevel() allows you to listen for changes in the LTE signal strength of your device thanks to the following constant
                }, PhoneStateListener.LISTEN_SIGNAL_STRENGTHS);
            }

            Toast.makeText(super.getContext(), getString(R.string.lteMeasurement), Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public String getSignalName() {
        return getString(R.string.title_lte);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}