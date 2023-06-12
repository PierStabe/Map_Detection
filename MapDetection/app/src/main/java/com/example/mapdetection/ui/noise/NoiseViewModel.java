package com.example.mapdetection.ui.noise;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class NoiseViewModel extends ViewModel {

    private final MutableLiveData<String> mText;

    public NoiseViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("This is Noise fragment");
    }

    public LiveData<String> getText() {
        return mText;
    }
}