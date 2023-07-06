package com.example.mapdetection;

import java.util.Date;

public interface MeasurementListener {
    void onNoiseMeasurement(double averageAmplitude, double latitude, double longitude, Date dateTime, String measurementDescription, String noiseCategory);
    void onWifiMeasurement(double signalStrength, double latitude, double longitude, Date dateTime, String measurementDescription);
    void onLteMeasurement(double signalStrength, double latitude, double longitude, Date dateTime, String measurementDescription);

}

