package com.example.mapdetection.ui.wifi;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.Toolbar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.mapdetection.R;
import com.example.mapdetection.SettingsFragment;
import com.example.mapdetection.databinding.FragmentWifiBinding;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

public class WifiFragment extends Fragment {

    private FragmentWifiBinding binding;

    public View onCreateView(@NonNull LayoutInflater inflater,
                             ViewGroup container, Bundle savedInstanceState) {
        WifiViewModel homeViewModel =
                new ViewModelProvider(this).get(WifiViewModel.class);

        binding = FragmentWifiBinding.inflate(inflater, container, false);
        View root = binding.getRoot();

        final TextView textView = binding.textHome;
        homeViewModel.getText().observe(getViewLifecycleOwner(), textView::setText);

        return root;
    }



    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}