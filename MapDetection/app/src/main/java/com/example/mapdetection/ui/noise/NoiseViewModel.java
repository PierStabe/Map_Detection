package com.example.mapdetection.ui.noise;

import android.app.Application;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.mapdetection.model.MyDbProvider;
import com.example.mapdetection.model.entities.AudioIcon;
import com.example.mapdetection.model.entities.MeasurementDescription;
import com.example.mapdetection.model.entities.NoiseData;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;

import java.util.ArrayList;
import java.util.List;

public class NoiseViewModel extends AndroidViewModel {

    private MyDbProvider myDbProvider;
    private final LiveData<List<NoiseData>> noiseData;
    private MutableLiveData<List<NoiseData>> remoteNoiseData = new MutableLiveData<>();
    private final LiveData<List<AudioIcon>> audioIconData;
    private MutableLiveData<List<AudioIcon>> remoteAudioIcon = new MutableLiveData<>();
    private final LiveData<List<MeasurementDescription>> measurementDescriptionData;
    private MutableLiveData<List<MeasurementDescription>> remoteMeasurementDescription = new MutableLiveData<>();


    public NoiseViewModel(Application application) {
        super(application);
        myDbProvider = new MyDbProvider(application);
        noiseData = myDbProvider.getNoiseData();
        audioIconData = myDbProvider.getAudioIconData();
        measurementDescriptionData = myDbProvider.getMeasurementDescriptionData();

        /** observe Firebase Data **/
        myDbProvider.getRemoteNoiseData().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                /** when data change, convert data from DataSnapshot to NoiseData **/
                Log.d("NOISE VIEW MODEL", "Observe Firebase Data");
                List<NoiseData> data = new ArrayList<>();

                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    NoiseData item = snapshot.getValue(NoiseData.class);
                    data.add(item);
                }
                remoteNoiseData.setValue(data);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("NOISE VIEW MODEL", "ERROR " + databaseError);
            }
        });

        myDbProvider.getRemoteAudioIconData().addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot dataSnapshot) {
                List<AudioIcon> data = new ArrayList<>();
                for (DataSnapshot snapshot : dataSnapshot.getChildren()) {
                    AudioIcon item = snapshot.getValue(AudioIcon.class);
                    data.add(item);
                }
                remoteAudioIcon.setValue(data);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError databaseError) {
                Log.e("NOISE VIEW MODEL", "ERROR " + databaseError);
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

    public LiveData<List<NoiseData>> getNoiseData() {
        return noiseData;
    }

    public LiveData<List<AudioIcon>> getAudioIconData() {
        return audioIconData;
    }

    public LiveData<List<MeasurementDescription>> getMeasurementDescriptionData() { return measurementDescriptionData; }

    public LiveData<List<NoiseData>> getRemoteNoiseData() {
        return remoteNoiseData;
    }

    public LiveData<List<AudioIcon>> getRemoteAudioIconData() {
        return remoteAudioIcon;
    }

    public LiveData<List<MeasurementDescription>> getRemoteMeasurementDescriptionData() { return remoteMeasurementDescription; }


    public void insertNoiseData(NoiseData newNoiseData) {
        myDbProvider.insertNoiseData(newNoiseData);
    }

    public void insertAudioIconData(AudioIcon newAudioIconData) {
        myDbProvider.insertAudioIconData(newAudioIconData);
    }

    public void insertMeasurementDescriptionData(MeasurementDescription newMeasurementDescriptionData) {
        myDbProvider.insertMeasurementDescriptionData(newMeasurementDescriptionData);
    }

    public void insertRemoteNoiseData(NoiseData newNoiseData) {
        myDbProvider.insertRemoteNoiseData(newNoiseData);
    }

    public void insertRemoteAudioIconData(AudioIcon newAudioIcon) {
        myDbProvider.insertRemoteAudioIconData(newAudioIcon);
    }

    public void insertRemoteMeasurementDescriptionData(MeasurementDescription newMeasurementDescriptionData) {
        myDbProvider.insertRemoteDescriptionMeasurementData(newMeasurementDescriptionData);
    }

}