package com.pawpark.app.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.pawpark.app.adapters.ParkAdapter;
import com.pawpark.app.databinding.FragmentParksListBinding;
import com.pawpark.app.models.Park;

import java.util.ArrayList;
import java.util.List;

public class ParksListFragment extends Fragment {

    private FragmentParksListBinding binding;
    private ParkAdapter adapter;
    private DatabaseReference mDatabase;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentParksListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize Firebase
        mDatabase = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app/").getReference("AllParks");

        // Setup RecyclerView
        binding.rvParks.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ParkAdapter();
        binding.rvParks.setAdapter(adapter);

        // Fetch data
        fetchParksFromFirebase();
    }

    private void fetchParksFromFirebase() {
        binding.progressBar.setVisibility(View.VISIBLE);

        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Park> parks = new ArrayList<>();
                for (DataSnapshot parkSnapshot : snapshot.getChildren()) {
                    Park park = parkSnapshot.getValue(Park.class);
                    if (park != null) {
                        parks.add(park);
                    }
                }
                adapter.setParks(parks);
                binding.progressBar.setVisibility(View.GONE);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                binding.progressBar.setVisibility(View.GONE);
                Toast.makeText(getContext(), "Failed to load parks", Toast.LENGTH_SHORT).show();
            }
        });
    }
}