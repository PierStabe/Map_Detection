package com.example.mapdetection.ui.noise;

import android.annotation.SuppressLint;
import android.content.Context;
import android.location.Location;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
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
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentNoiseBinding;
import com.example.mapdetection.model.entities.DbData;
import com.example.mapdetection.model.entities.NoiseData;

import java.util.Date;
import java.util.List;

import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;

import mil.nga.mgrs.MGRS;
import mil.nga.mgrs.tile.MGRSTileProvider;

public class NoiseFragment extends Fragment implements TakeSignalStrength, OnMapReadyListener {

    private FragmentNoiseBinding binding;
    private NoiseViewModel noiseViewModel;

    private MediaRecorder mediaRecorder;
    private long timeLeftInMillisecond = 4000; // Duration of the noise recording
    private int RegCount = 0; // Count the number of noise registration
    private double averageAmplitude = 0;
    private MainActivityInterface mainActivityInterface;
    private GoogleMap map;

    private MGRSTileProvider tileProvider; // MGRS tile provider
    private Location userLocation;
    private String mgrsCoord;

    private List<NoiseData> myNoiseData;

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

        // observe LiveData: wifiData
        noiseViewModel.getNoiseData().observe(this, new Observer<List<NoiseData>>() {
            @Override
            public void onChanged(List<NoiseData> noiseData) {
                myNoiseData = noiseData;
                Log.d("NOISE LiveData", "Noise LiveData Changed");
                Log.d("NOISE Elements Num", String.valueOf(noiseData.size()));
                textView.setText(String.valueOf(noiseData.size()) + " noise data in db");
                for(NoiseData data : noiseData) {
                    Log.d("NOISE Element", "lat: " + data.getLat() + " long: " + data.getLng());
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
        TileOverlay tileOverlay = map.addTileOverlay(new TileOverlayOptions().tileProvider(tileProvider));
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
            Toast.makeText(NoiseFragment.super.getContext(), mgrsCoord, Toast.LENGTH_LONG).show();
            Log.d("MGRS:", mgrsCoord);
        }
        else {
            Toast.makeText(NoiseFragment.super.getContext(), "Position NULL", Toast.LENGTH_LONG).show();
            Log.d("MGRS:", "Position NULL");
        }
    }




    /*
    public void getSignalStrength() {
        Location actualLocation = MainActivity.getActualLocation();
        Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));
        Date date = MainActivity.getActualDateTime();
        Log.d("ACTUAL DATETIME", String.valueOf(date));

        if (mediaRecorder == null) {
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
            new Thread(new Runnable() {
                @Override
                public void run() {
                    Looper.prepare();

                    // Creazione del Handler nel thread separato
                    Handler handler = new Handler();

                    CountDownTimer timer = new CountDownTimer(timeLeftInMillisecond, 500) {
                        @Override
                        public void onTick(long millisUntilFinished) {
                            timeLeftInMillisecond = millisUntilFinished;

                            int amplitude = mediaRecorder.getMaxAmplitude();
                            double amplitudeDb = 20 * Math.log10((double) Math.abs(amplitude));

                            if (amplitude != 0) { // getMaxAmplitude() returns 0 the first time
                                averageAmplitude += amplitudeDb;
                                RegCount++;
                            }
                            Log.d("NOISE", String.valueOf(amplitudeDb));
                        }

                        @Override
                        public void onFinish() {
                            averageAmplitude /= RegCount;
                            Log.d("NOISE", "Average: " + Math.round(averageAmplitude));

                            // SAVE THE NEW MEASUREMENT IN DB
                            handler.post(new Runnable() {
                                @Override
                                public void run() {
                                    noiseViewModel.insertNoiseData(new NoiseData(averageAmplitude, actualLocation.getLatitude(), actualLocation.getLongitude(), date));
                                    Toast.makeText(getActivity(), getString(R.string.noiseMeasurement), Toast.LENGTH_SHORT).show();
                                }
                            });

                            // Reset values for a new future registration
                            mediaRecorder.stop();
                            mediaRecorder.release();
                            mediaRecorder = null;
                            averageAmplitude = 0;
                            RegCount = 0;
                            timeLeftInMillisecond = 4000;

                            // Richiesta di uscita dal loop del ciclo di messaggi
                            handler.post(new Runnable() {
                                @Override
                                public void run() {
                                    Looper.myLooper().quit();
                                }
                            });
                        }
                    };
                    timer.start();

                    Looper.loop();
                }
            }).start();

            //Toast.makeText(getActivity(), getString(R.string.noiseMeasurement), Toast.LENGTH_SHORT).show();
        }
    }
    */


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

                    // SAVE THE NEW MEASUREMENT IN DB
                    //noiseViewModel.insertNoiseData(new NoiseData(averageAmplitude, actualLocation.getLatitude(), actualLocation.getLongitude(), date));


                    // Reset values for a new future registration
                    mediaRecorder.stop();
                    mediaRecorder.release();
                    mediaRecorder = null;
                    averageAmplitude = 0;
                    RegCount = 0;
                    timeLeftInMillisecond = 4000;
                }
            }.start();

            //Toast.makeText(getActivity(), getString(R.string.noiseMeasurement), Toast.LENGTH_SHORT).show();
        }
    }


    @Override
    public String getSignalName() {
        return "Noise";
    }

    @Override
    public DbData getLastData() {
        if(myNoiseData.size() > 0) {
            return myNoiseData.get(0);
        }
        return null;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }


}