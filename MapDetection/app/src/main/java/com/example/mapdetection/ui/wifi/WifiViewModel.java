package com.example.mapdetection.ui.wifi;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.WifiData;

import java.util.List;

public class WifiViewModel extends AndroidViewModel {

    private MyDbProvider myDbProvider;
    private final LiveData<List<WifiData>> wifiData;

    public WifiViewModel(Application application) {
        super(application);
        myDbProvider = new MyDbProvider(application);
        wifiData = myDbProvider.getWifiData();
    }

    public LiveData<List<WifiData>> getWifiData() {
        return wifiData;
    }

    public void insertWifiData(WifiData newWifiData) {
        myDbProvider.insertWifiData(newWifiData);
    }

}