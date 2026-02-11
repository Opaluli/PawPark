package com.pawpark.app.fragments;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log; // Import for Logs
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

    private static final String TAG = "ProfileFragment";
    private FragmentProfileBinding binding;
    private FirebaseAuth mAuth;
    private ParkAdapter adapter;

    // Hold a reference to the database instance to ensure consistent URL usage
    private FirebaseDatabase mDatabaseInstance;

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

        // --- CRITICAL: Initialize Database Instance HERE ---
        // If you used a specific URL in AddParkActivity, use it here too!
        // Example: mDatabaseInstance = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app");
        mDatabaseInstance = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app");

        FirebaseUser user = mAuth.getCurrentUser();

        // 1. Setup User Info
        if (user != null) {
            binding.tvUserEmail.setText(user.getEmail());
            // TODO: Fetch real user name from 'Users' node later
        }

        // 2. Setup RecyclerView
        binding.rvMyParks.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ParkAdapter();
        adapter.setEditable(true); // Enable delete button

        adapter.setOnDeleteListener(park -> {
            showDeleteDialog(park);
        });

        binding.rvMyParks.setAdapter(adapter);

        // 3. Load My Parks
        if (user != null) {
            Log.d(TAG, "Loading parks for user: " + user.getUid());
            loadMyParks(user.getUid());
        } else {
            Log.e(TAG, "User is null!");
        }

        // 4. Settings Button
        binding.btnSettings.setOnClickListener(v -> {
            mAuth.signOut();
            startActivity(new Intent(getActivity(), LoginActivity.class));
            requireActivity().finish();
        });
    }

    private void loadMyParks(String userId) {
        // Use the initialized instance
        DatabaseReference parksRef = mDatabaseInstance.getReference("AllParks");

        // Query: Select * from AllParks where creatorId == userId
        Query myParksQuery = parksRef.orderByChild("creatorId").equalTo(userId);

        myParksQuery.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Log.d(TAG, "Data received. Count: " + snapshot.getChildrenCount());

                List<Park> myParks = new ArrayList<>();
                for (DataSnapshot parkSnapshot : snapshot.getChildren()) {
                    try {
                        Park park = parkSnapshot.getValue(Park.class);
                        if (park != null) {
                            myParks.add(park);
                            Log.d(TAG, "Found park: " + park.parkName);
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing park: " + e.getMessage());
                    }
                }

                adapter.setParks(myParks);

                if (myParks.isEmpty()) {
                    // Optional: You can make a TextView visible here saying "No parks added yet"
                    Log.d(TAG, "No parks found for this user.");
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Database error: " + error.getMessage());
                Toast.makeText(getContext(), "Error loading parks", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void showDeleteDialog(Park park) {
        new AlertDialog.Builder(getContext())
                .setTitle("Delete Park")
                .setMessage("Are you sure you want to delete '" + park.parkName + "'?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    deletePark(park);
                })
                .setNegativeButton("No", null)
                .show();
    }

    private void deletePark(Park park) {
        if (park.id == null) return;

        Log.d(TAG, "Attempting to delete park: " + park.id);

        // Use the same database instance that was initialized with the correct URL
        DatabaseReference db = mDatabaseInstance.getReference();
        String userId = mAuth.getCurrentUser().getUid();

        // 1. Delete from AllParks FIRST
        db.child("AllParks").child(park.id).removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully deleted from AllParks");

                    // 2. If successful, delete from UserActivity
                    db.child("UserActivity").child(userId).child("myAddedParks").child(park.id).removeValue()
                            .addOnSuccessListener(aVoid1 -> {
                                Log.d(TAG, "Successfully deleted from UserActivity");
                                Toast.makeText(getContext(), "Park deleted successfully", Toast.LENGTH_SHORT).show();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to remove from user list: " + e.getMessage());
                                // Park is gone from main list, so it's technically deleted, but user list is dirty.
                                Toast.makeText(getContext(), "Park deleted with warning: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete from AllParks: " + e.getMessage());
                    Toast.makeText(getContext(), "Error deleting park: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}