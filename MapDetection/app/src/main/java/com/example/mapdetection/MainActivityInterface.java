package com.example.mapdetection;

import com.example.mapdetection.model.entities.DbData;

import java.util.List;

public interface MainActivityInterface {

    //void splitDataInRange(List<? extends DbData> dataList, String signalName);
    public int splitDataInRange(int data, String signalName);

}
