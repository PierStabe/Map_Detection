package com.example.mapdetection.ui.lte;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.MeasurementDescription;
import com.example.mapdetection.model.entities.LteData;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class LteViewModel extends AndroidViewModel {

    private MyDbProvider myDbProvider;
    private final LiveData<List<LteData>> lteData;
    private MutableLiveData<List<LteData>> remoteLteData = new MutableLiveData<>();
    private final LiveData<List<MeasurementDescription>> measurementDescriptionData;
    private MutableLiveData<List<MeasurementDescription>> remoteMeasurementDescription = new MutableLiveData<>();


    public LteViewModel(Application application) {
        super(application);
        myDbProvider = new MyDbProvider(application);
        lteData = myDbProvider.getLteData();
        measurementDescriptionData = myDbProvider.getMeasurementDescriptionData();

        /** observe Firebase Data **/
        myDbProvider.getRemoteLteData().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                /** when data change, convert data from DataSnapshot to LteData **/
                Log.d("LTE VIEW MODEL", "Observe Firebase Data");
                List<LteData> data = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    LteData item = snapshot.getValue(LteData.class);
                    data.add(item);
                }
                remoteLteData.setValue(data);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("LTE VIEW MODEL", "ERROR " + databaseError);
            }
        });

        myDbProvider.getRemoteDescriptionMeasurementData().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<MeasurementDescription> data = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    MeasurementDescription item = snapshot.getValue(MeasurementDescription.class);
                    data.add(item);
                }
                remoteMeasurementDescription.setValue(data);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("NOISE VIEW MODEL", "ERROR " + databaseError);
            }
        });
    }

    public LiveData<List<LteData>> getLteData() {
        return lteData;
    }

    public LiveData<List<MeasurementDescription>> getMeasurementDescriptionData() { return measurementDescriptionData; }

    public LiveData<List<LteData>> getRemoteLteData() {
        return remoteLteData;
    }

    public LiveData<List<MeasurementDescription>> getRemoteMeasurementDescriptionData() { return remoteMeasurementDescription; }


    public void insertLteData(LteData newLteData) {
        myDbProvider.insertLteData(newLteData);
    }

    public void insertMeasurementDescriptionData(MeasurementDescription newMeasurementDescriptionData) {
        myDbProvider.insertMeasurementDescriptionData(newMeasurementDescriptionData);
    }

    public void insertRemoteLteData(LteData newLteData) {
        myDbProvider.insertRemoteLteData(newLteData);
    }

    public void insertRemoteMeasurementDescriptionData(MeasurementDescription newMeasurementDescriptionData) {
        myDbProvider.insertRemoteDescriptionMeasurementData(newMeasurementDescriptionData);
    }

}