package com.pawpark.app.fragments;

import android.os.Bundle;
import android.util.Log;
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
import com.pawpark.app.activities.MainActivity;
import com.pawpark.app.adapters.ParkAdapter;
import com.pawpark.app.databinding.FragmentParksListBinding;
import com.pawpark.app.models.Park;

import java.util.ArrayList;
import java.util.List;

/**
 * ParksListFragment displays all dog parks in a scrollable list view.
 * Users can browse all available parks with their details.
 */
public class ParksListFragment extends Fragment {

    // Logging
    private static final String TAG = "ParksListFragment";

    // Database configuration
    private static final String FIREBASE_DATABASE_URL =
            "https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app/";
    private static final String DATABASE_PATH_ALL_PARKS = "AllParks";

    // Messages
    private static final String ERROR_LOAD_PARKS = "Failed to load parks";
    private static final String INFO_NO_PARKS = "No parks available yet";

    // View binding
    private FragmentParksListBinding binding;

    // Firebase
    private DatabaseReference parksDatabase;
    private ValueEventListener parksListener;

    // Data
    private ParkAdapter parkAdapter;
    private List<Park> parksList;

    // State
    private boolean isLoading = false;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentParksListBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initializeFirebase();
        initializeParksList();
        setupRecyclerView();
        loadParksFromFirebase();
    }

    /**
     * Initializes Firebase database reference.
     */
    private void initializeFirebase() {
        try {
            parksDatabase = FirebaseDatabase.getInstance(FIREBASE_DATABASE_URL)
                    .getReference(DATABASE_PATH_ALL_PARKS);
            Log.d(TAG, "Firebase database initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Firebase database", e);
        }
    }

    /**
     * Initializes the parks list.
     */
    private void initializeParksList() {
        parksList = new ArrayList<>();
    }

    /**
     * Sets up the RecyclerView with adapter and layout manager.
     */
    private void setupRecyclerView() {
        parkAdapter = new ParkAdapter();
        parkAdapter.setEditable(false); // Read-only mode for list view

        // Handle park item clicks to navigate to map
        parkAdapter.setOnItemClickListener(park -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showParkOnMap(park);
            }
        });

        binding.rvParks.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvParks.setAdapter(parkAdapter);
    }

    /**
     * Loads all parks from Firebase Realtime Database.
     */
    private void loadParksFromFirebase() {
        if (parksDatabase == null) {
            Log.e(TAG, "Cannot load parks: database reference is null");
            showError(ERROR_LOAD_PARKS);
            return;
        }

        if (isLoading) {
            Log.d(TAG, "Already loading parks");
            return;
        }

        showLoading();
        setupParksListener();
    }

    /**
     * Sets up the Firebase value event listener for parks data.
     */
    private void setupParksListener() {
        parksListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                handleParksDataChange(snapshot);
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                handleParksDataError(error);
            }
        };

        parksDatabase.addValueEventListener(parksListener);
    }

    /**
     * Handles parks data changes from Firebase.
     *
     * @param snapshot The data snapshot containing parks
     */
    private void handleParksDataChange(@NonNull DataSnapshot snapshot) {
        if (getActivity() == null || getActivity().isFinishing()) {
            return;
        }

        Log.d(TAG, "Received data. Park count: " + snapshot.getChildrenCount());

        parksList.clear();

        for (DataSnapshot parkSnapshot : snapshot.getChildren()) {
            try {
                Park park = parkSnapshot.getValue(Park.class);
                if (park != null) {
                    parksList.add(park);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error parsing park: " + parkSnapshot.getKey(), e);
            }
        }

        hideLoading();
        updateUI();

        Log.d(TAG, "Successfully loaded " + parksList.size() + " parks");
    }

    /**
     * Updates the UI based on the loaded parks data.
     */
    private void updateUI() {
        parkAdapter.setParks(parksList);

        if (parksList.isEmpty()) {
            showEmptyState();
        } else {
            hideEmptyState();
        }
    }

    /**
     * Handles parks data loading errors.
     *
     * @param error The database error
     */
    private void handleParksDataError(@NonNull DatabaseError error) {
        if (getActivity() == null || getActivity().isFinishing()) {
            return;
        }

        Log.e(TAG, "Database error: " + error.getMessage() + " (Code: " + error.getCode() + ")");

        hideLoading();
        showError(ERROR_LOAD_PARKS);
    }

    /**
     * Shows the loading indicator.
     */
    private void showLoading() {
        isLoading = true;
        if (binding.progressBar != null) {
            binding.progressBar.setVisibility(View.VISIBLE);
        }
        Log.d(TAG, "Loading started");
    }

    /**
     * Hides the loading indicator.
     */
    private void hideLoading() {
        isLoading = false;
        if (binding.progressBar != null) {
            binding.progressBar.setVisibility(View.GONE);
        }
        Log.d(TAG, "Loading finished");
    }

    /**
     * Shows empty state when no parks are available.
     */
    private void showEmptyState() {
        // TODO: Show empty state view if you have one in your layout
        // Example: binding.tvEmptyState.setVisibility(View.VISIBLE);
        // Example: binding.rvParks.setVisibility(View.GONE);
        Log.d(TAG, INFO_NO_PARKS);
    }

    /**
     * Hides empty state view.
     */
    private void hideEmptyState() {
        // TODO: Hide empty state view if you have one in your layout
        // Example: binding.tvEmptyState.setVisibility(View.GONE);
        // Example: binding.rvParks.setVisibility(View.VISIBLE);
    }

    /**
     * Shows an error message to the user.
     *
     * @param message The error message to display
     */
    private void showError(@NonNull String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        // Remove Firebase listener to prevent memory leaks
        if (parksDatabase != null && parksListener != null) {
            parksDatabase.removeEventListener(parksListener);
            Log.d(TAG, "Removed parks listener");
        }

        // Clean up references
        parksList = null;
        parkAdapter = null;
        binding = null;
    }
}
