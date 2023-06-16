package com.example.mapdetection.ui.noise;

import android.annotation.SuppressLint;
import android.location.Location;
import android.media.MediaRecorder;
import android.os.Bundle;
import android.os.CountDownTimer;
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
import com.example.mapdetection.databinding.FragmentNoiseBinding;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;

import mil.nga.mgrs.MGRS;
import mil.nga.mgrs.tile.MGRSTileProvider;

public class NoiseFragment extends Fragment implements TakeSignalStrength, OnMapReadyListener {

    private FragmentNoiseBinding binding;

    private MediaRecorder mediaRecorder;
    private long timeLeftInMillisecond = 4000; // Duration of the noise recording
    private int RegCount = 0; // Count the number of noise registration
    private double averageAmplitude = 0;

    private GoogleMap map;

    // MGRS tile provider
    private MGRSTileProvider tileProvider = null;

    private Location userLocation;


    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        NoiseViewModel notificationsViewModel =
                new ViewModelProvider(this).get(NoiseViewModel.class);

        binding = FragmentNoiseBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textNotifications;
        notificationsViewModel.getText().observe(getViewLifecycleOwner(), textView::setText);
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
        TileOverlay tileOverlay = map.addTileOverlay(new TileOverlayOptions().tileProvider(tileProvider));

        manageUserCurrentTile();
    }


    private void manageUserCurrentTile() {

        // Get user location
        userLocation = MainActivity.getUserLocation();

        double userLatitude = userLocation.getLatitude();
        double userLongitude = userLocation.getLongitude();

        /*
        TODO:
         Devo ottenere a partire dalle coordinate dell'utente l'id della tile in cui si trova.
         In questo modo poi posso usare l'id della tile per le varie misurazioni e colorazioni
         */
        //MGRS mgrs = new MGRS(userLatitude, userLongitude);
        //String MGRSTileId = getTileId(userLatitude, userLongitude);

    }


    /**
     * This method allows to obtain the average noise strength value around the device
     */
    @Override
    @SuppressLint("MissingPermission")
    public void getSignalStrength() {
        Location actualLocation = MainActivity.getActualLocation();
        Log.d("ACTUAL LOCATION", String.valueOf(actualLocation));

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

                    int category = SensorRange.classifySignalVal(SensorRange.getNoiseRange(), (int) averageAmplitude);
                    if(category == -1) {
                        Log.e("CATEGORY", "Error while classifying Noise val");
                    } else {
                        Log.d("CATEGORY", String.valueOf(category));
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

            Toast.makeText(super.getContext(), getString(R.string.noiseMeasurement), Toast.LENGTH_SHORT).show();
        }
    }


    @Override
    public String getSignalName() {
        return getString(R.string.title_noise);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }


}