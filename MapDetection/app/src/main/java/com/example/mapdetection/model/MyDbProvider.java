package com.example.mapdetection.model;

import android.app.Application;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.room.Room;

import java.util.List;

public class MyDbProvider {

    private MyWifiDao myWifiDao;
    private LiveData<List<WifiData>> wifiData;
    private static final String DBNAME = "my_db";

    public MyDbProvider (Application app) {
        MyRoomDb myRoomDb = MyRoomDb.getDatabase(app);
        myWifiDao = myRoomDb.myWifiDao();
        wifiData = myWifiDao.getWifiData();
    }


    public LiveData<List<WifiData>> getWifiData() {
        return wifiData;
    }


}
