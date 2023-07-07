package com.example.mapdetectionwear;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.DialogInterface;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.MutableLiveData;
import androidx.wear.ambient.AmbientModeSupport;
import androidx.wear.widget.SwipeDismissFrameLayout;

import com.example.mapdetectionwear.model.MyDbProvider;
import com.example.mapdetectionwear.model.WifiData;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.TileOverlay;
import com.google.android.gms.maps.model.TileOverlayOptions;
import com.google.firebase.FirebaseApp;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class MainActivityWear extends AppCompatActivity implements MainActivityInterface, OnMapReadyCallback,
        AmbientModeSupport.AmbientCallbackProvider {

    private GoogleMap map;
    private SupportMapFragment mapFragment;
    private static FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private LocationRequest locationRequest;
    private static Location actualLocation;
    private boolean firstLocationUpdate = false;
    private boolean isGridDrawn = false;
    private MyTileProvider tileProvider; // My Tile Provider
    private TileOverlay tileOverlay; // Tile Overlay on the Map
    private static final int FINE_LOCATION_PERMISSION_CODE = 2; // Identify the request of LOCATION


    private MyDbProvider myDbProvider;
    private MutableLiveData<List<WifiData>> remoteWifiData = new MutableLiveData<>();
    private List<WifiData> remoteWifiDataToShow;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main_wear);

        FirebaseApp.initializeApp(this);

        myDbProvider = new MyDbProvider(this.getApplication());
        // observe Firebase Data
        myDbProvider.getRemoteWifiData().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                Log.d("WIFI DATA", "Observe Firebase Data");
                List<WifiData> data = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    WifiData item = snapshot.getValue(WifiData.class);
                    data.add(item);
                }
                Log.d("WIFI DATA", data.size() + "");
                remoteWifiData.setValue(data);

                if(tileProvider != null) {
                    applyMyTileProvider();
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("WIFI VIEW MODEL", "ERROR " + databaseError);
            }
        });


        // Enable ambient support, so the map remains visible in simplified, low-color display
        // when the user is no longer actively using the app but the app is still visible on the
        // watch face.
        // [START maps_wear_os_ambient_mode_support]
        AmbientModeSupport.AmbientController controller = AmbientModeSupport.attach(this);
        // [END maps_wear_os_ambient_mode_support]
        Log.d(MainActivityWear.class.getSimpleName(), "Is ambient enabled: " + controller.isAmbient());

        // Retrieve the containers for the root of the layout and the map. Margins will need to be
        // set on them to account for the system window insets.
        final SwipeDismissFrameLayout mapFrameLayout = (SwipeDismissFrameLayout) findViewById(
                R.id.map_container);
        mapFrameLayout.addCallback(new SwipeDismissFrameLayout.Callback() {
            @Override
            public void onDismissed(SwipeDismissFrameLayout layout) {
                onBackPressed();
            }
        });

        // Obtain the MapFragment and set the async listener to be notified when the map is ready.
        mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        mapFragment.getMapAsync(this);

    }


    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        // Move the camera to show the marker
        map = googleMap;
        map.getUiSettings().setMyLocationButtonEnabled(true);
        map.setMaxZoomPreference(17.0f);
        map.setMinZoomPreference(1.0f);

        // Check if location-permission is already granted, otherwise permission must be requested to user
        Log.d("ONCREATE", "Check Localization Permission");
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Log.d("ONCREATE", "Request Localization Permission !!");
            requestAccessFineLocationPermission();
        }
        else {
            startLocationUpdates();
            map.setMyLocationEnabled(true);
        }

        if (map != null && !isGridDrawn) {
            applyMyTileProvider();
            this.isGridDrawn = true;
        }

    }


    /**
     * This method allows to request the permission to use fine location of the device
     */
    private void requestAccessFineLocationPermission() {
        ActivityCompat.requestPermissions(MainActivityWear.this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, FINE_LOCATION_PERMISSION_CODE);
    }



    /**
     * Allows to start Location updates
     */
    @SuppressLint("MissingPermission")
    private void startLocationUpdates() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        locationRequest = new LocationRequest();
        locationRequest.setInterval(1000);
        locationRequest.setFastestInterval(500);
        locationRequest.setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        /* when location updates are received, update the actualLocation */
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                if (locationResult != null) {
                    for (Location location : locationResult.getLocations()) {
                        if(actualLocation == null) {
                            firstLocationUpdate = true;
                        } else {
                            firstLocationUpdate = false;
                        }
                        actualLocation = location;
                        //notifyFragments();
                        //Log.d("Location", "UPDATING LOCATION INFO: " + location.getLatitude() + " - " + location.getLongitude());
                    }
                }
            }
        };

        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper()); // Location Updates in interval of 1 second
    }


    /**
     * Apply MyTileProvider to the map: draw the grid
     */
    public void applyMyTileProvider() {
        Log.d("MAP", "APPLY MY TILE PROVIDER");
        if(tileOverlay != null) {
            tileOverlay.remove();
        }
        List<WifiData> dataToShow = remoteWifiData.getValue();
        tileProvider = new MyTileProvider(this, dataToShow, this);
        TileOverlayOptions tileOverlayOptions = new TileOverlayOptions().tileProvider(tileProvider);
        tileOverlay = map.addTileOverlay(tileOverlayOptions);
    }


    @Override
    public void onPointerCaptureChanged(boolean hasCapture) {
        super.onPointerCaptureChanged(hasCapture);
    }

    @Override
    public AmbientModeSupport.AmbientCallback getAmbientCallback() {
        return new AmbientModeSupport.AmbientCallback() {
            /**
             * Starts ambient mode on the map.
             * The API swaps to a non-interactive and low-color rendering of the map when the user is no
             * longer actively using the app.
             */
            @Override
            public void onEnterAmbient(Bundle ambientDetails) {
                super.onEnterAmbient(ambientDetails);
                mapFragment.onEnterAmbient(ambientDetails);
            }

            /**
             * Exits ambient mode on the map.
             * The API swaps to the normal rendering of the map when the user starts actively using the app.
             */
            @Override
            public void onExitAmbient() {
                super.onExitAmbient();
                mapFragment.onExitAmbient();
            }
        };
    }


    /**
     * This method get a value of a measurement of a specific signal and
     * split this values in range and match with a color,
     * return the color
     * **/
    public int splitDataInRange(int data, String signalName) {

        int category = -1;
        int color = 0;

        Log.d("DATA", data + "");

        // convert data from dB to rangeVal
        switch (signalName) {
            case "Wifi": {
                category = WifiManager.calculateSignalLevel(data, 5); // levels: 0-4
                category += 1; // levels: 1-5
                break;
            }
        }

        // match the rangeVal with color
        if (category == -1) {
            Log.e("CATEGORY", "Error while splitting signal data in range");
        } else {
            //Log.d("DATE TIME", String.valueOf(data.getDateTime()));
            Log.d("CATEGORY", String.valueOf(category));
            // match levels with colors
            String colorName = signalName + "_" + category;
            // id of the color
            int resourceId = getResources().getIdentifier(colorName, "color", getApplicationContext().getPackageName());
            // get the color by the id
            color = getResources().getColor(resourceId);
        }
        return color;
    }

}