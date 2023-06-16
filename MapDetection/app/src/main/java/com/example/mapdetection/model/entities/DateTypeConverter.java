package com.example.mapdetection.model.entities;

import androidx.room.TypeConverter;

import java.util.Date;

/**
 * required Converter to save Date Obj into db
 * **/
public class DateTypeConverter {
    @TypeConverter
    public static Date toDate(Long timestamp) {
        return timestamp == null ? null : new Date(timestamp);
    }

    @TypeConverter
    public static Long toTimestamp(Date date) {
        return date == null ? null : date.getTime();
    }
}
