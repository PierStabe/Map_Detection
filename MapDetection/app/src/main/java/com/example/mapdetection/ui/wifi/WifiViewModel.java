package com.example.mapdetection.ui.wifi;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class WifiViewModel extends ViewModel {

    private final MutableLiveData<String> mText;

    public WifiViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("This is Wifi fragment");
    }

    public LiveData<String> getText() {
        return mText;
    }
}