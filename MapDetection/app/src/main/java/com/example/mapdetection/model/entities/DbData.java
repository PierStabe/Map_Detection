package com.example.mapdetection.model.entities;


import java.util.Date;

/**
 * interface that identify a generic Entity of the Db
 * **/

public interface DbData {

    Double getVal();
    Double getLat();
    Double getLng();
    Date getDateTime();
}
