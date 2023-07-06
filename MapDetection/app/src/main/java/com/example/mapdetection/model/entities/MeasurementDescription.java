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
 * class that represents the Room table: description_measurement_data
 * table that contains the description of user measurements
 * **/

@Entity(tableName = "measurement_description_data")
public class MeasurementDescription {

    @PrimaryKey(autoGenerate = true)
    private Integer id;

    @NonNull
    @ColumnInfo(name = "description")
    private String description;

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

    public MeasurementDescription(@NonNull String description, @NonNull String type, @NonNull Double lat, @NonNull Double lng, @NonNull Date dateTime) {
        this.description = description;
        this.type = type;
        this.lat = lat;
        this.lng = lng;
        this.dateTime = dateTime;
    }
    public MeasurementDescription() {}

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    @NonNull
    public String getDescription() {
        return description;
    }

    public void setDescription(@NonNull String description) {
        this.description = description;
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

    // Comparator used to sort MeasurementDescription by DateTime, in descending order
    public static Comparator<MeasurementDescription> comparator = new Comparator<MeasurementDescription>() {
        @Override
        public int compare(MeasurementDescription obj1, MeasurementDescription obj2) {
            Date date1 = obj1.getDateTime();
            Date date2 = obj2.getDateTime();

            return date2.compareTo(date1);
        }
    };
}
