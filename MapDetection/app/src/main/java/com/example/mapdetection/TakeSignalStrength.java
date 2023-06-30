package com.example.mapdetection;

import com.example.mapdetection.model.entities.DbData;

/**
 * Interface implemented by the Fragments: WifiFragment, LteFragment, NoiseFragment
 * **/
public interface TakeSignalStrength {
    void getSignalStrength();
    String getSignalName();
    DbData getLastData();

    void setMeasurementListener(MeasurementListener listener);
}
