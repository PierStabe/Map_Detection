package com.example.mapdetectionwear.model;

import androidx.annotation.NonNull;

import java.util.Date;


public class WifiData {

    private Integer id;

    @NonNull
    private Double val;

    @NonNull
    private Double lat;

    @NonNull
    private Double lng;

    @NonNull
    private Date dateTime;

    public WifiData(@NonNull Double val, @NonNull Double lat, @NonNull Double lng, @NonNull Date dateTime) {
        this.val = val;
        this.lat = lat;
        this.lng = lng;
        this.dateTime = dateTime;
    }

    public WifiData() {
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
