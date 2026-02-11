package com.pawpark.app.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.pawpark.app.activities.LoginActivity;
import com.pawpark.app.adapters.ParkAdapter;
import com.pawpark.app.databinding.FragmentProfileBinding;
import com.pawpark.app.models.Park;

import java.util.ArrayList;
import java.util.List;

public class ProfileFragment extends Fragment {

    private FragmentProfileBinding binding;
    private FirebaseAuth mAuth;
    private ParkAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        mAuth = FirebaseAuth.getInstance();
        FirebaseUser user = mAuth.getCurrentUser();

        // 1. Setup User Info
        if (user != null) {
            binding.tvUserEmail.setText(user.getEmail());
            // In the future: Load profile image and name from DB
        }

        // 2. Setup RecyclerView
        binding.rvMyParks.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ParkAdapter();
        binding.rvMyParks.setAdapter(adapter);

        // 3. Load "My Parks"
        if (user != null) {
            loadMyParks(user.getUid());
        }

        // 4. Settings/Logout Button Logic
        binding.btnSettings.setOnClickListener(v -> {
            // For now, simple logout logic. Later opens SettingsFragment
            mAuth.signOut();
            Intent intent = new Intent(getActivity(), LoginActivity.class);
            startActivity(intent);
            requireActivity().finish();
        });
    }

    private void loadMyParks(String userId) {
        DatabaseReference parksRef = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app/").getReference("AllParks");

        // Query: Select * from AllParks where creatorId == userId
        Query myParksQuery = parksRef.orderByChild("creatorId").equalTo(userId);

        myParksQuery.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                List<Park> myParks = new ArrayList<>();
                for (DataSnapshot parkSnapshot : snapshot.getChildren()) {
                    Park park = parkSnapshot.getValue(Park.class);
                    if (park != null) {
                        myParks.add(park);
                    }
                }
                adapter.setParks(myParks);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Toast.makeText(getContext(), "Error loading parks", Toast.LENGTH_SHORT).show();
            }
        });
    }
}