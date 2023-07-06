package com.example.mapdetection.model.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.mapdetection.model.entities.MeasurementDescription;

import java.util.List;

/**
 * MODEL: DAO of the measurement_description_data Entity (of the Room Db)
 * interface that define how to interact with the db
 * this interface is implemented by the Builder, when I create an instance
 * **/
@Dao
public interface MyMeasurementDescriptionDao {

    @Insert
    void insertMeasurementDescriptionData(MeasurementDescription measurementDescriptionData);

    @Query("DELETE FROM measurement_description_data")
    void deleteAllMeasurementDescriptionData();

    @Query("SELECT * FROM measurement_description_data")
    LiveData<List<MeasurementDescription>> getMeasurementDescriptionData(); // observable query (call it only one time)

    @Query("SELECT * FROM measurement_description_data")
    List<MeasurementDescription> getMeasurementDescriptionDataStatic();

}
