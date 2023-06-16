package com.example.mapdetection.ui.lte;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.LteData;
import com.example.mapdetection.model.entities.WifiData;

import java.util.List;

public class LteViewModel extends AndroidViewModel {

    private MyDbProvider myDbProvider;
    private final LiveData<List<LteData>> lteData;

    public LteViewModel(Application application) {
        super(application);
        myDbProvider = new MyDbProvider(application);
        lteData = myDbProvider.getLteData();
    }

    public LiveData<List<LteData>> getLteData() {
        return lteData;
    }

    public void insertLteData(LteData newLteData) {
        myDbProvider.insertLteData(newLteData);
    }

}