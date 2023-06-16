package com.example.mapdetection.model.entities;

import android.os.Build;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import java.time.LocalDateTime;
import java.util.Date;


/**
 * MODEL: ENTITY (of the Room Db)
 * class that represents the Room table: wifi_data
 * table that contains data read from the WifiManager
 * **/

@Entity(tableName = "wifi_data")
public class WifiData implements DbData {

    @PrimaryKey(autoGenerate = true)
    private Integer id;

    @NonNull
    @ColumnInfo(name = "val")
    private Double val;

    @NonNull
    @ColumnInfo(name = "lat")
    private Double lat;

    @NonNull
    @ColumnInfo(name = "lng")
    private Double lng;

    @NonNull
    @ColumnInfo(name = "dateTime")
    @TypeConverters(DateTypeConverter.class)
    private Date dateTime;

    public WifiData(@NonNull Double val, @NonNull Double lat, @NonNull Double lng, @NonNull Date dateTime) {
        this.val = val;
        this.lat = lat;
        this.lng = lng;
        this.dateTime = dateTime;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    @NonNull
    public Double getVal() {
        return val;
    }

    public void setVal(@NonNull Double val) {
        this.val = val;
    }

    @NonNull
    public Double getLat() {
        return lat;
    }

    public void setLat(@NonNull Double lat) {
        this.lat = lat;
    }

    @NonNull
    public Double getLng() {
        return lng;
    }

    public void setLng(@NonNull Double lng) {
        this.lng = lng;
    }

    @NonNull
    public Date getDateTime() {
        return dateTime;
    }

    public void setDateTime(@NonNull Date dateTime) {
        this.dateTime = dateTime;
    }
}