package com.example.mapdetection.model.dao;

import android.provider.MediaStore;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.mapdetection.model.entities.AudioIcon;
import com.example.mapdetection.model.entities.WifiData;

import java.util.List;

/**
 * MODEL: DAO of the audio_icon_data Entity (of the Room Db)
 * interface that define how to interact with the db
 * this interface is implemented by the Builder, when I create an instance
 * **/
@Dao
public interface MyAudioIconDao {

    @Insert
    void insertAudioIconData(AudioIcon audioIconData);

    @Query("DELETE FROM audio_icon_data")
    void deleteAllAudioIconData();

    @Query("SELECT * FROM audio_icon_data")
    LiveData<List<AudioIcon>> getAudioIconData(); // observable query (call it only one time)

    @Query("SELECT * FROM audio_icon_data")
    List<AudioIcon> getAudioIconDataStatic();

}
