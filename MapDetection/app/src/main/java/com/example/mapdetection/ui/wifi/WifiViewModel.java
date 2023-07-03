package com.example.mapdetection.ui.wifi;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.WifiData;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class WifiViewModel extends AndroidViewModel {

    private MyDbProvider myDbProvider;
    private final LiveData<List<WifiData>> wifiData;
    private MutableLiveData<List<WifiData>> remoteWifiData = new MutableLiveData<>();


    public WifiViewModel(Application application) {
        super(application);
        myDbProvider = new MyDbProvider(application);
        wifiData = myDbProvider.getWifiData();

        /** observe Firebase Data **/
        myDbProvider.getRemoteWifiData().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                /** when data change, convert data from DataSnapshot to WifiData **/
                Log.d("WIFI VIEW MODEL", "Observe Firebase Data");
                List<WifiData> data = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    WifiData item = snapshot.getValue(WifiData.class);
                    data.add(item);
                }
                remoteWifiData.setValue(data);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("WIFI VIEW MODEL", "ERROR " + databaseError);
            }
        });
    }

    public LiveData<List<WifiData>> getWifiData() {
        return wifiData;
    }

    public LiveData<List<WifiData>> getRemoteWifiData() {
        return remoteWifiData;
    }

    public void insertWifiData(WifiData newWifiData) {
        myDbProvider.insertWifiData(newWifiData);
    }

    public void insertRemoteWifiData(WifiData newWifiData) {
        myDbProvider.insertRemoteWifiData(newWifiData);
    }

}