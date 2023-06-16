package com.example.mapdetection;

import android.text.style.TtsSpan;

import com.example.mapdetection.model.entities.DbData;

public interface TakeSignalStrength {
    void getSignalStrength();
    String getSignalName();
    DbData getLastData();
}
