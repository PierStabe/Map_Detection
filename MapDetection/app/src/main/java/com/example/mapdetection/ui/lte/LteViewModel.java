package com.example.mapdetection.ui.lte;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class LteViewModel extends ViewModel {

    private final MutableLiveData<String> mText;

    public LteViewModel() {
        mText = new MutableLiveData<>();
        mText.setValue("This is Lte fragment");
    }

    public LiveData<String> getText() {
        return mText;
    }
}