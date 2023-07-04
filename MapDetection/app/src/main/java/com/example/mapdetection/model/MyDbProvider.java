package com.example.mapdetection.model;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.mapdetection.model.dao.MyLteDao;
import com.example.mapdetection.model.dao.MyNoiseDao;
import com.example.mapdetection.model.dao.MyWifiDao;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository:
 * class that define where are data and how to get data
 *
 * Local Data: Room db
 * Remote Data:
 *
 * **/
public class MyDbProvider {

    private MyWifiDao myWifiDao;
    private MyLteDao myLteDao;
    private MyNoiseDao myNoiseDao;
    private LiveData<List<WifiData>> wifiData;
    private LiveData<List<LteData>> lteData;
    private LiveData<List<NoiseData>> noiseData;
    private FirebaseDatabase remoteDb;
    private DatabaseReference remoteWifiData;
    private DatabaseReference remoteLteData;
    private DatabaseReference remoteNoiseData;

    public MyDbProvider (Application app) {
        MyRoomDb myRoomDb = MyRoomDb.getDatabase(app);
        myWifiDao = myRoomDb.myWifiDao();
        myLteDao = myRoomDb.myLteDao();
        myNoiseDao = myRoomDb.myNoiseDao();

        wifiData = myWifiDao.getWifiData();
        lteData = myLteDao.getLteData();
        noiseData = myNoiseDao.getNoiseData();

        // reference to the Firebase db
        remoteDb = FirebaseDatabase.getInstance("https://mapdetection-92020-default-rtdb.europe-west1.firebasedatabase.app/");
        remoteWifiData = remoteDb.getReference("WifiData");
        remoteLteData = remoteDb.getReference("LteData");
        remoteNoiseData = remoteDb.getReference("NoiseData");


    }


    public LiveData<List<WifiData>> getWifiData() {
        return wifiData;
    }
    public List<WifiData> getWifiDataStatic() {
        return myWifiDao.getWifiDataStatic();
    }
    public void insertWifiData(WifiData newWifiData) {
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            myWifiDao.insertWifiData(newWifiData);
        });
    }
    public void insertRemoteWifiData(WifiData newWifiData) {
        // save data in Firebase db
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            String dataKey = remoteWifiData.push().getKey();
            remoteWifiData.child(dataKey).setValue(newWifiData);
        });
    }

    public DatabaseReference getRemoteWifiData() {
        return remoteWifiData;
    }

    public LiveData<List<LteData>> getLteData() {
        return lteData;
    }
    public List<LteData> getLteDataStatic() {
        return myLteDao.getLteDataStatic();
    }
    public void insertLteData(LteData newLteData) {
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            myLteDao.insertLteData(newLteData);
        });
    }

    public void insertRemoteLteData(LteData newLteData) {
        // save data in Firebase db
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            String dataKey = remoteLteData.push().getKey();
            remoteLteData.child(dataKey).setValue(newLteData);
        });
    }

    public DatabaseReference getRemoteLteData() {
        return remoteLteData;
    }

    public LiveData<List<NoiseData>> getNoiseData() {
        return noiseData;
    }
    public List<NoiseData> getNoiseDataStatic() {
        return myNoiseDao.getNoiseDataStatic();
    }
    public void insertNoiseData(NoiseData newNoiseData) {
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            myNoiseDao.insertNoiseData(newNoiseData);
        });
    }
    public void insertRemoteNoiseData(NoiseData newNoiseData) {
        // save data in Firebase db
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            String dataKey = remoteNoiseData.push().getKey();
            remoteNoiseData.child(dataKey).setValue(newNoiseData);
        });
    }

    public DatabaseReference getRemoteNoiseData() {
        return remoteNoiseData;
    }

}
