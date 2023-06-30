package com.example.mapdetection.model.entities;


import java.util.Comparator;
import java.util.Date;

/**
 * interface that identify a generic Entity of the Db
 * **/

public interface DbData {

    Double getVal();
    Double getLat();
    Double getLng();
    Date getDateTime();

    // Comparator used to sort DbData by DateTime, in descending order
    Comparator<DbData> comparator = new Comparator<DbData>() {
        @Override
        public int compare(DbData obj1, DbData obj2) {
            Date date1 = obj1.getDateTime();
            Date date2 = obj2.getDateTime();

            return date2.compareTo(date1);
        }
    };
}
