package com.pawpark.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.pawpark.app.databinding.FragmentParksListBinding;

public class ParksListFragment extends Fragment {

    private FragmentParksListBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        // Initialize ViewBinding for this fragment
        binding = FragmentParksListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }
}