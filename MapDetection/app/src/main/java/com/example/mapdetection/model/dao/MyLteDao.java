package com.example.mapdetection.model.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.mapdetection.model.entities.LteData;

import java.util.List;


/**
 * MODEL: DAO of the lte_data Entity (of the Room Db)
 * interface that define how to interact with the db
 * this interface is implemented by the Builder, when I create an instance
 * **/
@Dao
public interface MyLteDao {

    @Insert
    void insertLteData(LteData lteData);

    @Query("DELETE FROM lte_data")
    void deleteAllLteData();


    @Query("SELECT * FROM lte_data GROUP BY lat, lng")
    LiveData<List<LteData>> getLteData(); // observable query (call it only one time)

    @Query("SELECT * FROM lte_data")
    List<LteData> getLteDataStatic();

}
