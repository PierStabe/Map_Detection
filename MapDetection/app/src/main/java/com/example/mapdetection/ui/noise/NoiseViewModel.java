package com.example.mapdetection.ui.noise;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.NoiseData;

import java.util.List;

public class NoiseViewModel extends AndroidViewModel {

    private MyDbProvider myDbProvider;
    private final LiveData<List<NoiseData>> noiseData;

    public NoiseViewModel(Application application) {
        super(application);
        myDbProvider = new MyDbProvider(application);
        noiseData = myDbProvider.getNoiseData();
    }

    public LiveData<List<NoiseData>> getNoiseData() {
        return noiseData;
    }

    public void insertNoiseData(NoiseData newNoiseData) {
        myDbProvider.insertNoiseData(newNoiseData);
    }

}