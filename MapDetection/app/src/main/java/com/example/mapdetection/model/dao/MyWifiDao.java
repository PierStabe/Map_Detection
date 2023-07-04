package com.example.mapdetection.model.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.mapdetection.model.entities.WifiData;

import java.util.List;


/**
 * MODEL: DAO of the wifi_data Entity (of the Room Db)
 * interface that define how to interact with the db
 * this interface is implemented by the Builder, when I create an instance
 * **/
@Dao
public interface MyWifiDao {

    @Insert
    void insertWifiData(WifiData wifiData);

    @Query("DELETE FROM wifi_data")
    void deleteAllWifiData();


    @Query("SELECT * FROM wifi_data GROUP BY lat, lng")
    LiveData<List<WifiData>> getWifiData(); // observable query (call it only one time)

    @Query("SELECT * FROM wifi_data")
    List<WifiData> getWifiDataStatic();

}
