package com.example.mapdetection.ui.noise;

import android.annotation.SuppressLint;
import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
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
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;

import com.example.mapdetection.MainActivity;
import com.example.mapdetection.MainActivityInterface;
import com.example.mapdetection.MeasurementListener;
import com.example.mapdetection.MyAudioClassifier;
import com.example.mapdetection.MyTileProvider;
import com.example.mapdetection.OnMapReadyListener;
import com.example.mapdetection.OnMessageEnteredListener;
import com.example.mapdetection.R;
import com.example.mapdetection.TakeSignalStrength;
import com.example.mapdetection.databinding.FragmentNoiseBinding;
import com.example.mapdetection.model.entities.AudioIcon;
import com.example.mapdetection.model.entities.MeasurementDescription;
import com.example.mapdetection.model.entities.NoiseData;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;

import org.tensorflow.lite.support.label.Category;
import org.tensorflow.lite.task.audio.classifier.AudioClassifier;
import org.tensorflow.lite.task.audio.classifier.Classifications;
import org.tensorflow.lite.task.core.BaseOptions;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class NoiseFragment extends Fragment implements
        TakeSignalStrength, OnMapReadyListener {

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
    private List<AudioIcon> myAudioIconData;
    private List<AudioIcon> remoteAudioIconData;
    private List<MeasurementDescription> myMeasurementDescriptionData;
    private List<MeasurementDescription> remoteMeasurementDescriptionData;
    private List<NoiseData> dataToShow;
    private List<AudioIcon> iconsToShow;
    private List<Marker> markerList;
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
        noiseViewModel = new ViewModelProvider(this).get(NoiseViewModel.class);

        binding = FragmentNoiseBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        markerList = new ArrayList<>(); // Noise Markers
        markerDescriptionList = new ArrayList<>(); // Description Markers

        final TextView textView = binding.textNotifications;

        // observe LiveData: noiseData
        noiseViewModel.getNoiseData().observe(this, new Observer<List<NoiseData>>() {
            @Override
            public void onChanged(List<NoiseData> noiseData) {
                myNoiseData = noiseData;

                // when a new Measurement is done, update the Tile Provider Overlay
                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
                    Log.d("LOCAL NOISE DATA", "observed, get " + myNoiseData.size() + " data");
                    textView.setText(String.valueOf(noiseData.size()) + " local data");
                    if(tileProvider != null) {
                        applyMyTileProvider();
                    }
                }
            }
        });

        // observe LiveData: audioIconData
        noiseViewModel.getAudioIconData().observe(this, new Observer<List<AudioIcon>>() {
            @Override
            public void onChanged(List<AudioIcon> audioIcons) {
                myAudioIconData = audioIcons;

                // when a new Measurement is done, update icons on Map
                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
                    Log.d("AUDIO ICON DATA", audioIcons.size() + " data in db");
                    if(tileProvider != null) {
                        insertIcons();
                    }
                }
            }
        });

        // observe LiveData: measurementDescriptionData
        noiseViewModel.getMeasurementDescriptionData().observe(this, new Observer<List<MeasurementDescription>>() {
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
        // observe remote noiseData
        noiseViewModel.getRemoteNoiseData().observe(this, new Observer<List<NoiseData>>() {
            @Override
            public void onChanged(List<NoiseData> noiseData) {
                remoteNoiseData = noiseData;

                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("REMOTE")) {
                    Log.d("REMOTE NOISE DATA", "observed, get " + remoteNoiseData.size() + " data");
                    //textView.setText(String.valueOf(noiseData.size()) + " remote data");
                    if(tileProvider != null) {
                        applyMyTileProvider();
                    }
                }
            }
        });

        // observe remote audioIconData
        noiseViewModel.getRemoteAudioIconData().observe(this, new Observer<List<AudioIcon>>() {
            @Override
            public void onChanged(List<AudioIcon> audioIcons) {
                remoteAudioIconData = audioIcons;

                // when a new Measurement is done, update icons on Map
                if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("REMOTE")) {
                    Log.d("REMOTE AUDIO ICON DATA", "observed, get " + remoteAudioIconData.size() + " data");
                    if(tileProvider != null) {
                        insertIcons();
                    }
                }
            }
        });

        // observe remote measurementDescriptionData
        noiseViewModel.getRemoteMeasurementDescriptionData().observe(this, new Observer<List<MeasurementDescription>>() {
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
            insertIcons();
            insertDescriptionMarkers();
            addZoomHandlerToMap();
            addMarkerHandlerToMap();
            this.isGridDrawn = true;
        }

    }


    /**
     * Set Handler to Manage the Zoom Level and Camera Position of the map: OnCameraIdleListener
     * - check if the zoom is < than showIconZoom, and show/remove icons from map
     * - check if the phone is connected and before it was not, so it has to load and display remote data
     */
    public void addZoomHandlerToMap() {
        map.setOnCameraIdleListener(new GoogleMap.OnCameraIdleListener() {
            @Override
            public void onCameraIdle() {
                Log.d("ZOOM", String.valueOf(map.getCameraPosition().zoom));
                if(mainActivityInterface.isInternetConnected() && !dataToShow.equals(remoteNoiseData)) {
                    Log.d("CONNECTED", "set remote data");
                    applyMyTileProvider();
                    insertIcons();
                    insertDescriptionMarkers();
                }
                if(map.getCameraPosition().zoom > showIconZoom) {
                    insertIcons();
                    insertDescriptionMarkers();
                }
                if(map.getCameraPosition().zoom <= showIconZoom) {
                    removeIcons();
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
                    marker.showInfoWindow();
                }
                // return true, so do not show popup when i click on a marker
                return true;
            }
        });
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
     * Insert Marker Icons on Map, to show Noise Classification
     * Noise Categories: Speech, Music, Animal, Vehicle
     * */
    public void insertIcons() {
        if(map.getCameraPosition().zoom > showIconZoom) {
            dataToShowSet = false;
            removeIcons();
            setDataToShow();

            while(!dataToShowSet) {}

            /** check if in a specific area there are more AudioIcon, draw only the last one */
            // Sort data in the dataList, so that the data are in descending order by dateTime val
            Collections.sort(iconsToShow, AudioIcon.comparator);

            List<AudioIcon> newIconsToShow = MyTileProvider.matchIconsWithTiles(iconsToShow, (int) map.getCameraPosition().zoom);

            for (AudioIcon audioIcon : newIconsToShow) {
                LatLng location = new LatLng(audioIcon.getLat(), audioIcon.getLng());
                MarkerOptions markerOptions = new MarkerOptions().position(location);
                if (audioIcon.getType().equals("Music")) {
                    BitmapDescriptor icon = BitmapDescriptorFactory.fromResource(R.drawable.ic_music);
                    markerOptions.icon(icon);
                    String markerTitle = getResources().getString(R.string.musicMarker);
                    markerOptions.title(markerTitle);
                } else if (audioIcon.getType().equals("Speech")) {
                    BitmapDescriptor icon = BitmapDescriptorFactory.fromResource(R.drawable.ic_speech);
                    markerOptions.icon(icon);
                    String markerTitle = getResources().getString(R.string.speechMarker);
                    markerOptions.title(markerTitle);
                } else if (audioIcon.getType().equals("Animal")) {
                    BitmapDescriptor icon = BitmapDescriptorFactory.fromResource(R.drawable.ic_animal);
                    markerOptions.icon(icon);
                    String markerTitle = getResources().getString(R.string.animalMarker);
                    markerOptions.title(markerTitle);
                } else if (audioIcon.getType().equals("Vehicle")) {
                    BitmapDescriptor icon = BitmapDescriptorFactory.fromResource(R.drawable.ic_vehicle);
                    markerOptions.icon(icon);
                    String markerTitle = getResources().getString(R.string.vehicleMarker);
                    markerOptions.title(markerTitle);
                }
                Marker marker = map.addMarker(markerOptions);
                markerList.add(marker);
            }
        }
    }


    public void removeIcons() {
        for(Marker marker : markerList) {
            marker.remove();
        }
        markerList = new ArrayList<>();
    }


    /**
     * Insert Marker Icons on Map, to show the description users measurement
     */
    public void insertDescriptionMarkers() {
        if(map.getCameraPosition().zoom > showIconZoom) {
            dataToShowSet = false;
            removeDescriptionMarkers();
            setDataToShow();

            while (!dataToShowSet) {}

            for (MeasurementDescription measurementDescription : descriptionMarkerToShow) {
                // Check if the measurement description instance is a wifi measurement
                if (measurementDescription.getType().equals("NOISE")) {
                    LatLng location = new LatLng(measurementDescription.getLat(), measurementDescription.getLng());
                    MarkerOptions markerOptions = new MarkerOptions().position(location);

                    BitmapDescriptor icon = BitmapDescriptorFactory.fromResource(R.drawable.ic_description);
                    markerOptions.icon(icon);
                    String markerTitle = "Noise " + getResources().getString(R.string.markerDescriptionTitle);
                    markerOptions.title(markerTitle);
                    Marker marker = map.addMarker(markerOptions);
                    markerDescriptionList.add(marker);
                }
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
                    try {
                        startAudioClassification();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }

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

                            MyAudioClassifier.stopAudioClassification();
                            List<Classifications> classificationsList = MyAudioClassifier.getClassificationsList();
                            String category = checkCategoryClassifications(classificationsList);
                            Log.d("CATEGORY FOUND", category);

                            // Show popup to add a description to the measurement
                            showAlertDialog(new OnMessageEnteredListener() {
                                @Override
                                public void onMessageEntered(String message) {
                                    // SAVE THE NEW MEASUREMENT IN DB (from a method in the main activity. We can't save data in db from a different thread but only in the UiThread)
                                    if (measurementListener != null) {
                                        measurementListener.onNoiseMeasurement(averageAmplitude, actualLocation.getLatitude(), actualLocation.getLongitude(), date, message, category);
                                    }
                                }
                            });

                            // Reset values for a new future registration
                            mediaRecorder.stop();
                            mediaRecorder.release();
                            mediaRecorder = null;
                            averageAmplitude = 0;
                            RegCount = 0;
                            timeLeftInMillisecond = 4000;

                            Log.d("NOISE FRAGMENT", "FINE DEL THREAD");
                        }
                    }.start();
                }
            });

            Log.d("NOISE FRAGMENT", "SOTTO AL THREAD");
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
            removeIcons();
            removeDescriptionMarkers();
        }

        // Remove listener OnCameraIdleListener and OnMarkerClickListener
        map.setOnCameraIdleListener(null);
        map.setOnMarkerClickListener(null);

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
            insertIcons();
            insertDescriptionMarkers();
        }
        super.onResume();
    }


    public void isXChanged(boolean b) {
        this.isXChanged = b;
    }


    public void setDataToShow() {
        if(MainActivity.getSharedPreferences().getString(MainActivity.getDATA_TO_SHOW_KEY(), "LOCAL").equals("LOCAL")) {
            dataToShow = myNoiseData;
            iconsToShow = myAudioIconData;
            descriptionMarkerToShow = myMeasurementDescriptionData;
        } else {
            if(mainActivityInterface.isInternetConnected()) {
                if(remoteNoiseData == null) {
                    getRemoteData();
                }
                dataToShow = remoteNoiseData;
                iconsToShow = remoteAudioIconData;
                descriptionMarkerToShow = remoteMeasurementDescriptionData;
            } else {
                dataToShow = myNoiseData;
                iconsToShow = myAudioIconData;
                if(MainActivity.getShowAlertConnection()) {
                    Toast.makeText(getContext(), getString(R.string.connectivity), Toast.LENGTH_SHORT).show();
                    MainActivity.setShowAlertConnection(false);
                }
            }
        }
        dataToShowSet = true;
    }


    public void startAudioClassification() throws IOException {
        Log.d("START AUDIO CLASSIFICATION", "");

        BaseOptions.Builder baseOptionsBuilder = BaseOptions.builder().setNumThreads(2);

        AudioClassifier.AudioClassifierOptions options = AudioClassifier.AudioClassifierOptions.builder()
                .setScoreThreshold(0.3f)
                .setMaxResults(2)
                .setBaseOptions(baseOptionsBuilder.build())
                .build();
        try {
            // Create the classifier and required supporting objects
            MyAudioClassifier.classifier = AudioClassifier.createFromFileAndOptions(getContext(), MyAudioClassifier.currentModel, options);
            MyAudioClassifier.tensorAudio = MyAudioClassifier.classifier.createInputTensorAudio();
            MyAudioClassifier.recorder = MyAudioClassifier.classifier.createAudioRecord();
            MyAudioClassifier.startAudioClassification();
        } catch (IllegalStateException e) {
            Log.e("AudioClassification", "TFLite failed to load with error: " + e);
        }
    }


    public String checkCategoryClassifications(List<Classifications> classificationsList) {
        Map<String, Integer> categories = new HashMap<>();
        //categories.put("Silence", 0);
        categories.put("Speech", 0);
        categories.put("Music", 0);
        categories.put("Animal", 0);
        categories.put("Vehicle", 0);

        String categoryFound = "";
        int maxNumber = 0;

        for(Classifications classification : classificationsList) {
            if(classification.getCategories().size() > 0) {
                Category category = classification.getCategories().get(0);
                if(categories.containsKey(category.getLabel())) {
                    Integer counter = categories.get(category.getLabel());
                    counter = counter + 1;
                    categories.put(category.getLabel(), counter);
                }
            }
        }

        for (String key : categories.keySet()) {
            if (categories.get(key) > maxNumber) {
                maxNumber = categories.get(key);
                categoryFound = key;
            }
        }

        return categoryFound;
    }

}