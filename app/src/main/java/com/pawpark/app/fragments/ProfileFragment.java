package com.pawpark.app.fragments;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.content.Intent;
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

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.Query;
import com.google.firebase.database.ValueEventListener;
import com.pawpark.app.activities.MainActivity;
import com.pawpark.app.adapters.ParkAdapter;
import com.pawpark.app.databinding.FragmentProfileBinding;
import com.pawpark.app.models.Park;
import com.pawpark.app.activities.SettingsActivity;

import java.util.ArrayList;
import java.util.List;

/**
 * ProfileFragment displays user profile information and their added parks.
 * Users can view, manage, and delete parks they've added to the system.
 */
public class ProfileFragment extends Fragment {

    // Logging
    private static final String TAG = "ProfileFragment";

    // Database configuration
    private static final String FIREBASE_DATABASE_URL =
            "https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app";
    private static final String DATABASE_PATH_ALL_PARKS = "AllParks";
    private static final String DATABASE_PATH_USER_ACTIVITY = "UserActivity";
    private static final String DATABASE_PATH_MY_ADDED_PARKS = "myAddedParks";
    private static final String DATABASE_FIELD_CREATOR_ID = "creatorId";

    // Messages
    private static final String ERROR_LOAD_PARKS = "Failed to load parks";
    private static final String ERROR_DELETE_PARK = "Failed to delete park";
    private static final String ERROR_DELETE_USER_ACTIVITY = "Park deleted, but user activity cleanup failed";
    private static final String SUCCESS_PARK_DELETED = "Park deleted successfully";
    private static final String DIALOG_TITLE_DELETE = "Delete Park";
    private static final String DIALOG_MESSAGE_DELETE = "Are you sure you want to delete '%s'?";
    private static final String DIALOG_BUTTON_YES = "Yes";
    private static final String DIALOG_BUTTON_NO = "No";
    private static final String INFO_NO_PARKS = "You haven't added any parks yet";

    // View binding
    private FragmentProfileBinding binding;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private FirebaseDatabase firebaseDatabase;

    // Data
    private ParkAdapter parkAdapter;
    private List<Park> userParksList;

    // Listeners
    private ValueEventListener parksListener;
    private Query parksQuery;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initializeFirebase();
        initializeUserParksList();
        setupRecyclerView();
        displayUserInfo();
        loadUserParks();
        setupClickListeners();
    }

    /**
     * Initializes Firebase authentication and database instances.
     */
    private void initializeFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();

        try {
            firebaseDatabase = FirebaseDatabase.getInstance(FIREBASE_DATABASE_URL);
            Log.d(TAG, "Firebase database initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Firebase database", e);
        }
    }

    /**
     * Initializes the user parks list.
     */
    private void initializeUserParksList() {
        userParksList = new ArrayList<>();
    }

    /**
     * Sets up the RecyclerView with adapter and layout manager.
     */
    private void setupRecyclerView() {
        parkAdapter = new ParkAdapter();
        parkAdapter.setEditable(true); // Enable delete functionality
        parkAdapter.setOnDeleteListener(this::showDeleteConfirmationDialog);

        // Handle park item clicks to navigate to map
        parkAdapter.setOnItemClickListener(park -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showParkOnMap(park);
            }
        });

        binding.rvMyParks.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvMyParks.setAdapter(parkAdapter);
    }

    /**
     * Displays the current user's information from the Database.
     */
    @SuppressLint("SetTextI18n")
    private void displayUserInfo() {
        // וודא שהשתמשת בשם המשתנה הנכון (mAuth או firebaseAuth)
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser != null) {
            // 1. הצגת המייל בשדה המיועד לו בלבד
            String email = currentUser.getEmail();
            binding.tvUserName.setText(email != null ? email : "No email");

            // 2. הצגת הודעת טעינה זמנית בשדה השם (כדי שלא יראו מייל בטעות)
            binding.tvUserName.setText("טוען...");

            // 3. משיכת שם המשתמש מה-Realtime Database
            DatabaseReference userRef = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app").getReference("Users").child(currentUser.getUid());

            userRef.child("userName").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    String name = snapshot.getValue(String.class);

                    if (name != null && !name.isEmpty()) {
                        // הצגת השם מה-DB
                        binding.tvUserName.setText(name);
                    }
                    else if (currentUser.getDisplayName() != null && !currentUser.getDisplayName().isEmpty()) {
                        // גיבוי מהפרופיל של Firebase Auth
                        binding.tvUserName.setText(currentUser.getDisplayName());
                    } else {
                        binding.tvUserName.setText("משתמש");
                    }
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e("ProfileFragment", "Error fetching name: " + error.getMessage());
                    binding.tvUserName.setText("שגיאה בטעינה");
                }
            });

        } else {
            // במידה ואין משתמש מחובר
            binding.tvUserName.setText("אורח");
            binding.tvUserName.setText("Not logged in");
        }
    }

    /**
     * Loads parks created by the current user.
     */
    private void loadUserParks() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser == null) {
            Log.e(TAG, "Cannot load parks: user is null");
            showEmptyState();
            return;
        }

        String userId = currentUser.getUid();
        Log.d(TAG, "Loading parks for user: " + userId);

        setupParksQuery(userId);
    }

    /**
     * Sets up the database query to fetch user's parks.
     *
     * @param userId The user's unique ID
     */
    private void setupParksQuery(@NonNull String userId) {
        if (firebaseDatabase == null) {
            Log.e(TAG, "Firebase database is null");
            return;
        }

        DatabaseReference parksRef = firebaseDatabase.getReference(DATABASE_PATH_ALL_PARKS);

        // Query parks where creatorId equals userId
        parksQuery = parksRef.orderByChild(DATABASE_FIELD_CREATOR_ID).equalTo(userId);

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

        parksQuery.addValueEventListener(parksListener);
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

        userParksList.clear();

        for (DataSnapshot parkSnapshot : snapshot.getChildren()) {
            try {
                Park park = parkSnapshot.getValue(Park.class);
                if (park != null) {
                    userParksList.add(park);
                    Log.d(TAG, "Loaded park: " + park.parkName);
                }
            } catch (Exception e) {
                Log.e(TAG, "Error parsing park: " + parkSnapshot.getKey(), e);
            }
        }

        updateUI();
    }

    /**
     * Updates the UI based on the loaded parks data.
     */
    private void updateUI() {
        parkAdapter.setParks(userParksList);

        if (userParksList.isEmpty()) {
            showEmptyState();
        } else {
            hideEmptyState();
        }
    }

    /**
     * Shows empty state when user has no parks.
     */
    private void showEmptyState() {
        // TODO: Show empty state view if you have one in your layout
        Log.d(TAG, INFO_NO_PARKS);
    }

    /**
     * Hides empty state view.
     */
    private void hideEmptyState() {
        // TODO: Hide empty state view if you have one in your layout
    }

    /**
     * Handles parks data loading errors.
     *
     * @param error The database error
     */
    private void handleParksDataError(@NonNull DatabaseError error) {
        Log.e(TAG, "Database error: " + error.getMessage());
        showToast(ERROR_LOAD_PARKS);
    }

    /**
     * Sets up click listeners for UI elements.
     */
    private void setupClickListeners() {
        binding.btnSettings.setOnClickListener(v -> {
            // מעבר למסך ההגדרות החדש במקום להתנתק
            startActivity(new Intent(getActivity(), SettingsActivity.class));
        });
    }

    /**
     * Shows a confirmation dialog before deleting a park.
     *
     * @param park The park to delete
     */
    private void showDeleteConfirmationDialog(@NonNull Park park) {
        if (getContext() == null) {
            return;
        }

        String message = String.format(DIALOG_MESSAGE_DELETE, park.parkName);

        new AlertDialog.Builder(getContext())
                .setTitle(DIALOG_TITLE_DELETE)
                .setMessage(message)
                .setPositiveButton(DIALOG_BUTTON_YES, (dialog, which) -> deletePark(park))
                .setNegativeButton(DIALOG_BUTTON_NO, null)
                .show();
    }

    /**
     * Deletes a park from Firebase database.
     * Removes the park from both AllParks and UserActivity nodes.
     *
     * @param park The park to delete
     */
    private void deletePark(@NonNull Park park) {
        if (park.id == null || park.id.isEmpty()) {
            Log.e(TAG, "Cannot delete park: invalid ID");
            showToast(ERROR_DELETE_PARK);
            return;
        }

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "Cannot delete park: user not authenticated");
            showToast(ERROR_DELETE_PARK);
            return;
        }

        String userId = currentUser.getUid();
        Log.d(TAG, "Deleting park: " + park.id);

        deleteFromAllParks(park, userId);
    }

    /**
     * Deletes the park from the AllParks node.
     *
     * @param park   The park to delete
     * @param userId The user's ID
     */
    private void deleteFromAllParks(@NonNull Park park, @NonNull String userId) {
        if (firebaseDatabase == null) {
            Log.e(TAG, "Firebase database is null");
            showToast(ERROR_DELETE_PARK);
            return;
        }

        DatabaseReference parkRef = firebaseDatabase.getReference(DATABASE_PATH_ALL_PARKS)
                .child(park.id);

        parkRef.removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully deleted park from AllParks");
                    deleteFromUserActivity(park.id, userId);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete park from AllParks", e);
                    showToast(ERROR_DELETE_PARK);
                });
    }

    /**
     * Deletes the park reference from the UserActivity node.
     *
     * @param parkId The park ID
     * @param userId The user's ID
     */
    private void deleteFromUserActivity(@NonNull String parkId, @NonNull String userId) {
        if (firebaseDatabase == null) {
            showToast(SUCCESS_PARK_DELETED); // Park is deleted from main list
            return;
        }

        DatabaseReference userActivityRef = firebaseDatabase.getReference(DATABASE_PATH_USER_ACTIVITY)
                .child(userId)
                .child(DATABASE_PATH_MY_ADDED_PARKS)
                .child(parkId);

        userActivityRef.removeValue()
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Successfully deleted park from UserActivity");
                    showToast(SUCCESS_PARK_DELETED);
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to delete park from UserActivity", e);
                    showToast(ERROR_DELETE_USER_ACTIVITY);
                });
    }

    /**
     * Displays a toast message to the user.
     *
     * @param message The message to display
     */
    private void showToast(@NonNull String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        // Remove Firebase listener to prevent memory leaks
        if (parksQuery != null && parksListener != null) {
            parksQuery.removeEventListener(parksListener);
            Log.d(TAG, "Removed parks listener");
        }

        // Clean up references
        userParksList = null;
        parkAdapter = null;
        binding = null;
    }
}
