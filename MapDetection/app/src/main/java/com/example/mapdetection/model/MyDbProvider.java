package com.example.mapdetection.model;

import android.app.Application;

import androidx.lifecycle.LiveData;

import com.example.mapdetection.model.dao.MyLteDao;
import com.example.mapdetection.model.dao.MyNoiseDao;
import com.example.mapdetection.model.dao.MyWifiDao;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;

import java.util.List;

public class MyDbProvider {

    private MyWifiDao myWifiDao;
    private MyLteDao myLteDao;
    private MyNoiseDao myNoiseDao;
    private LiveData<List<WifiData>> wifiData;
    private LiveData<List<LteData>> lteData;
    private LiveData<List<NoiseData>> noiseData;


    public MyDbProvider (Application app) {
        MyRoomDb myRoomDb = MyRoomDb.getDatabase(app);
        myWifiDao = myRoomDb.myWifiDao();
        myLteDao = myRoomDb.myLteDao();
        myNoiseDao = myRoomDb.myNoiseDao();

        wifiData = myWifiDao.getWifiData();
        lteData = myLteDao.getLteData();
        noiseData = myNoiseDao.getNoiseData();
    }


    public LiveData<List<WifiData>> getWifiData() {
        return wifiData;
    }
    public void insertWifiData(WifiData newWifiData) {
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            myWifiDao.insertWifiData(newWifiData);
        });
    }

    public LiveData<List<LteData>> getLteData() {
        return lteData;
    }
    public void insertLteData(LteData newLteData) {
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            myLteDao.insertLteData(newLteData);
        });
    }

    public LiveData<List<NoiseData>> getNoiseData() {
        return noiseData;
    }
    public void insertNoiseData(NoiseData newNoiseData) {
        // do it in a separate thread
        MyRoomDb.databaseWriteExecutor.execute(() -> {
            myNoiseDao.insertNoiseData(newNoiseData);
        });
    }


}
