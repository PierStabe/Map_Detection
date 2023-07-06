package com.example.mapdetectionwear.model;

import android.app.Application;

import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

public class MyDbProvider {
    private FirebaseDatabase remoteDb;
    private DatabaseReference remoteWifiData;

    public MyDbProvider(Application app) {
        remoteDb = FirebaseDatabase.getInstance("https://mapdetection-92020-default-rtdb.europe-west1.firebasedatabase.app/");
        remoteWifiData = remoteDb.getReference("WifiData");

    }

    public DatabaseReference getRemoteWifiData() {
        return remoteWifiData;
    }


}
