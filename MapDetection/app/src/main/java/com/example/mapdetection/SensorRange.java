package com.example.mapdetection;

import android.net.wifi.WifiManager;
import android.util.Log;

import com.example.mapdetection.model.entities.DbData;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Class that defines range of Sensor Values
 * every sensor has 5 category to classify values
 *
 * it provides the method to classify a Signal Value into Category
 * **/
public class SensorRange {
    private static final Map<Integer, int[]> lteRange = new HashMap<>();
    private static final Map<Integer, int[]> noiseRange = new HashMap<>();
    private static SensorRange sensorRange = new SensorRange();

    private SensorRange() {

        lteRange.put(1, new int[]{-120,-111});
        lteRange.put(2, new int[]{-110,-90});
        lteRange.put(3, new int[]{-89,-70});
        lteRange.put(4, new int[]{-69,-50});
        lteRange.put(5, new int[]{-49, 0});

        noiseRange.put(1, new int[]{0, 25});
        noiseRange.put(2, new int[]{26, 40});
        noiseRange.put(3, new int[]{41, 60});
        noiseRange.put(4, new int[]{61, 75});
        noiseRange.put(5, new int[]{76, 130});

    }

    public static Map<Integer, int[]> getLteRange() {
        return sensorRange.lteRange;
    }

    public static Map<Integer, int[]> getNoiseRange() {
        return sensorRange.noiseRange;
    }

    public static int classifySignalVal(Map<Integer, int[]> signalRange, int val) {
        for(Map.Entry<Integer, int[]> range : signalRange.entrySet()){
            int[] rangeInterval = range.getValue();

            int min = rangeInterval[0];
            int max = rangeInterval[1];

            if (val >= min && val <= max) {
                Log.d("CATEGORY", "category found: " + range.getKey());
                return range.getKey();
            }
        }

        return -1;
    }

}
