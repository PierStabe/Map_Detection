package com.example.mapdetection.ui.noise;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.location.Location;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.HandlerThread;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.MainActivityInterface;
import com.example.mapdetection.MeasurementListener;
import com.example.mapdetection.MyTileProvider;
import com.example.mapdetection.OnMapReadyListener;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentNoiseBinding;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;

import java.util.Date;
import java.util.List;

public class NoiseFragment extends Fragment implements TakeSignalStrength, OnMapReadyListener {

    private FragmentNoiseBinding binding;
    private NoiseViewModel noiseViewModel;

    private MediaRecorder mediaRecorder;
    private long timeLeftInMillisecond = 4000; // Duration of the noise recording
    private int RegCount = 0; // Count the number of noise registration
    private double averageAmplitude = 0;
    private MainActivityInterface mainActivityInterface;
    private GoogleMap map;
    private MyTileProvider tileProvider; // My Tile Provider
    private TileOverlay tileOverlay; // Tile Overlay on the Map
    private boolean isGridDrawn = false;
    private Location userLocation;

    private List<NoiseData> myNoiseData;
    private List<NoiseData> remoteNoiseData;
    private List<NoiseData> dataToShow;
    private MeasurementListener measurementListener;
    boolean isXChanged = false;

    private PopupWindow popupWindow;

    public void setPopupWindow(PopupWindow popupWindow) {
        this.popupWindow = popupWindow;
    }

    @Override
    public void onAttach(@NonNull Context context) {
        super.onAttach(context);
        mainActivityInterface = (MainActivityInterface) context;
    }


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        // get the reference to the ViewModel
        noiseViewModel = new ViewModelProvider(this).get(NoiseViewModel.class);

        binding = FragmentNoiseBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textNotifications;
        //wifiViewModel.getWifiData().observe(getViewLifecycleOwner(), textView::setText);

        // observe LiveData: noiseData
        noiseViewModel.getNoiseData().observe(this, new Observer<List<NoiseData>>() {
            @Override
            public void onChanged(List<NoiseData> noiseData) {
                myNoiseData = noiseData;

                textView.setText(String.valueOf(noiseData.size()) + " noise data in db");

                // when a new Measurement is done, update the Tile Provider Overlay
                if(tileProvider != null) {
                    applyMyTileProvider();
                }
            }
        });

        // observe remote noiseData
        noiseViewModel.getRemoteNoiseData().observe(this, new Observer<List<NoiseData>>() {
            @Override
            public void onChanged(List<NoiseData> noiseData) {
                remoteNoiseData = noiseData;

                Log.d("REMOTE NOISE DATA", "observed, get " + remoteNoiseData.size() + " data");

            }
        });

        return root;
    }


    @Override
    public void onMapReady(GoogleMap googleMap) {
        this.map = googleMap;
        if (map != null && !isGridDrawn) {
            applyMyTileProvider();
            this.isGridDrawn = true;
        }
    }


    public void setUserLocation(Location location) {
        this.userLocation = location;
    }


    /**
     * Apply MyTileProvider to the map: draw the grid
     */
    public void applyMyTileProvider() {
        if(tileOverlay != null) {
            tileOverlay.remove();
        }
        setDataToShow();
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
     * This method allows to obtain the average noise strength value around the device
     */
    @Override
    @SuppressLint("MissingPermission")
    public void getSignalStrength() {
        Location actualLocation = MainActivity.getActualLocation();
        Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));
        Date date = MainActivity.getActualDateTime();
        Log.d("ACTUAL DATETIME", String.valueOf(date));


        if (mediaRecorder == null) {

            // Creation of an HandlerThread to take a new measurement
            HandlerThread handlerThread = new HandlerThread("NoiseMeasurementThread");
            handlerThread.start();

            // Creation of an handler associated to HandlerThread
            Handler handler = new Handler(handlerThread.getLooper());

            // Execution of the code in this other thread
            handler.post(new Runnable() {
                @Override
                public void run() {

                    mediaRecorder = new MediaRecorder();
                    mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                    mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                    mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);

                    // getExternalCacheDir() returns the path of the external cache directory of this app. In this directory are stored temporary files
                    String fileName = getActivity().getExternalCacheDir().getAbsolutePath() + "/testAudio.3gp";
                    mediaRecorder.setOutputFile(fileName);

                    try {
                        mediaRecorder.prepare();
                        mediaRecorder.start();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }


                    // Every half a second execute a noise registration to get noise average in the duration of the registration
                    CountDownTimer timer = new CountDownTimer(timeLeftInMillisecond, 500) {
                        @Override
                        public void onTick(long millisUntilFinished) {
                            timeLeftInMillisecond = millisUntilFinished;

                            int amplitude = mediaRecorder.getMaxAmplitude();
                            double amplitudeDb = 20 * Math.log10((double) Math.abs(amplitude));
                            /*
                             getMaxAmplitude() returns a value between +-32768
                             20 * Math.log10((double) Math.abs(amplitude)) is the formula for the SPL = Sound Pressure Level
                             Note that mobile phone mics are not so good and these can measure the maximum of 90dB
                             So this algorithm will not produce actual dB(SPL) but only an approximation
                            */

                            if (amplitude != 0) { // getMaxAmplitude() returns 0 the first time
                                averageAmplitude += amplitudeDb;
                                RegCount++;
                            }
                            Log.d("NOISE", String.valueOf(amplitudeDb));
                        }

                        @Override
                        public void onFinish() {
                            // Calculate the noise average level
                            averageAmplitude /= RegCount;
                            Log.d("NOISE", "Avarage: " + Math.round(averageAmplitude));

                            // SAVE THE NEW MEASUREMENT IN DB (from a method in the main activity. We can't save data in db from a different thread but only in the UiThread)
                            if (measurementListener != null) {
                                measurementListener.onNoiseMeasurement(averageAmplitude, actualLocation.getLatitude(), actualLocation.getLongitude(), date);
                            }

                            // Reset values for a new future registration
                            mediaRecorder.stop();
                            mediaRecorder.release();
                            mediaRecorder = null;
                            averageAmplitude = 0;
                            RegCount = 0;
                            timeLeftInMillisecond = 4000;
                        }
                    }.start();
                }
            });
        }
    }


    @Override
    public String getSignalName() {
        return "Noise";
    }


    @Override
    public Date getLastDate(Location currentLocation) {
        if(myNoiseData.size() > 0 && currentLocation != null){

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
        if (popupWindow != null && popupWindow.isShowing()) {
            popupWindow.dismiss();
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
            dataToShow = myNoiseData;
        } else {
            dataToShow = remoteNoiseData;
        }
    }
}