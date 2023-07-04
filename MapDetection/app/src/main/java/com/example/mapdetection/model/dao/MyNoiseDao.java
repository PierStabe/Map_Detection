package com.example.mapdetection.model.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.mapdetection.model.entities.NoiseData;
import com.example.mapdetection.model.entities.WifiData;

import java.util.List;


/**
 * MODEL: DAO of the noise_data Entity (of the Room Db)
 * interface that define how to interact with the db
 * this interface is implemented by the Builder, when I create an instance
 * **/
@Dao
public interface MyNoiseDao {

    @Insert
    void insertNoiseData(NoiseData noiseData);

    @Query("DELETE FROM noise_data")
    void deleteAllNoiseData();


    @Query("SELECT * FROM noise_data GROUP BY lat, lng")
    LiveData<List<NoiseData>> getNoiseData(); // observable query (call it only one time)

    @Query("SELECT * FROM noise_data")
    List<NoiseData> getNoiseDataStatic();

}
