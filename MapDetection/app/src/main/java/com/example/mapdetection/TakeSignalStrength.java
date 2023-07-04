package com.example.mapdetection;

import android.app.Dialog;
import android.location.Location;
import android.widget.PopupWindow;

import com.example.mapdetection.model.entities.DbData;

import java.util.Date;

/**
 * Interface implemented by the Fragments: WifiFragment, LteFragment, NoiseFragment
 * **/
public interface TakeSignalStrength {
    void getSignalStrength();
    String getSignalName();
    Date getLastDate(Location currentLocation);

    void setMeasurementListener(MeasurementListener listener);

    default void setAlertDialog(Dialog alertDialog) {}
}
