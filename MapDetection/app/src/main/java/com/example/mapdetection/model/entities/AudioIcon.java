package com.example.mapdetection.model.entities;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.TypeConverters;

import java.util.Comparator;
import java.util.Date;

/**
 * MODEL: ENTITY (of the Room Db)
 * class that represents the Room table: audio_icon_data
 * table that contains data read of Audio Icons
 * **/

@Entity(tableName = "audio_icon_data")
public class AudioIcon {

    @PrimaryKey(autoGenerate = true)
    private Integer id;

    @NonNull
    @ColumnInfo(name = "type")
    private String type;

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

    public AudioIcon(@NonNull String type, @NonNull Double lat, @NonNull Double lng, @NonNull Date dateTime) {
        this.type = type;
        this.lat = lat;
        this.lng = lng;
        this.dateTime = dateTime;
    }
    public AudioIcon() {}

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    @NonNull
    public String getType() {
        return type;
    }

    public void setType(@NonNull String type) {
        this.type = type;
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

    // Comparator used to sort AudioIcon by DateTime, in descending order
    public static Comparator<AudioIcon> comparator = new Comparator<AudioIcon>() {
        @Override
        public int compare(AudioIcon obj1, AudioIcon obj2) {
            Date date1 = obj1.getDateTime();
            Date date2 = obj2.getDateTime();

            return date2.compareTo(date1);
        }
    };
}
