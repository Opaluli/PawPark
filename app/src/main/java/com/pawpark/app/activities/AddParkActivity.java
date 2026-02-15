package com.pawpark.app.activities;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.pawpark.app.databinding.ActivityAddParkBinding;
import com.pawpark.app.models.Park;

/**
 * AddParkActivity allows users to add new dog parks to the database.
 * Users can either select a location from the map or use their current GPS location.
 * Parks are saved to Firebase Realtime Database with amenities information.
 */
public class AddParkActivity extends AppCompatActivity {

    // Logging
    private static final String TAG = "AddParkActivity";

    // Database configuration
    private static final String FIREBASE_DATABASE_URL =
            "https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app";
    private static final String DATABASE_PATH_ALL_PARKS = "AllParks";
    private static final String DATABASE_PATH_USER_ACTIVITY = "UserActivity";
    private static final String DATABASE_PATH_MY_ADDED_PARKS = "myAddedParks";

    // Intent extras
    private static final String EXTRA_LATITUDE = "latitude";
    private static final String EXTRA_LONGITUDE = "longitude";

    // Validation constants
    private static final int MIN_PARK_NAME_LENGTH = 2;

    // Error messages
    private static final String ERROR_EMPTY_NAME = "Park name is required";
    private static final String ERROR_SHORT_NAME = "Park name must be at least " + MIN_PARK_NAME_LENGTH + " characters";
    private static final String ERROR_LOCATION_UNAVAILABLE = "GPS location not available. Please try selecting from map.";
    private static final String ERROR_LOCATION_FAILED = "Failed to get location. Please try again.";
    private static final String ERROR_PERMISSION_DENIED = "Location permission is required to use GPS";
    private static final String ERROR_DATABASE_SAVE = "Failed to save park. Please try again.";
    private static final String ERROR_NO_USER = "Please log in to add a park";

    // Success messages
    private static final String SUCCESS_PARK_SAVED = "Park saved successfully!";
    private static final String INFO_LOCATION_SELECTED = "Location selected from map";
    private static final String INFO_ACQUIRING_GPS = "Getting your current location...";
    private static final String INFO_SAVING_PARK = "Saving park...";

    // View binding
    private ActivityAddParkBinding binding;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference databaseReference;

    // Location services
    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource cancellationTokenSource;

    // Selected location from map
    private Double selectedLatitude = null;
    private Double selectedLongitude = null;

    // Activity result launchers
    private ActivityResultLauncher<Intent> pickLocationLauncher;
    private ActivityResultLauncher<String> requestPermissionLauncher;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        initializeViewBinding();
        initializeFirebase();
        initializeLocationServices();
        initializeActivityResultLaunchers();
        restoreInstanceState(savedInstanceState);
        setupClickListeners();
    }

    /**
     * Initializes ViewBinding for the activity.
     */
    private void initializeViewBinding() {
        binding = ActivityAddParkBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
    }

    /**
     * Initializes Firebase authentication and database references.
     * Uses Europe-West1 region for the database.
     */
    private void initializeFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();

        try {
            databaseReference = FirebaseDatabase.getInstance(FIREBASE_DATABASE_URL).getReference();
            Log.d(TAG, "Firebase Database initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Firebase Database", e);
            showToast("Database initialization failed");
        }
    }

    /**
     * Initializes location services for GPS functionality.
     */
    private void initializeLocationServices() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        cancellationTokenSource = new CancellationTokenSource();
    }

    /**
     * Initializes activity result launchers for location picking and permissions.
     */
    private void initializeActivityResultLaunchers() {
        // Launcher for picking location from map
        pickLocationLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> handleLocationPickResult(result.getResultCode(), result.getData())
        );

        // Launcher for requesting location permission
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                this::handleLocationPermissionResult
        );
    }

    /**
     * Restores saved instance state after configuration changes.
     *
     * @param savedInstanceState The saved instance state bundle
     */
    private void restoreInstanceState(@Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            if (savedInstanceState.containsKey(EXTRA_LATITUDE)) {
                selectedLatitude = savedInstanceState.getDouble(EXTRA_LATITUDE);
            }
            if (savedInstanceState.containsKey(EXTRA_LONGITUDE)) {
                selectedLongitude = savedInstanceState.getDouble(EXTRA_LONGITUDE);
            }
            updateLocationDisplay();
        }
    }

    /**
     * Sets up click listeners for UI elements.
     */
    private void setupClickListeners() {
        binding.btnPickLocation.setOnClickListener(v -> openLocationPicker());
        binding.btnSavePark.setOnClickListener(v -> attemptSavePark());
    }

    /**
     * Opens the map activity to allow the user to pick a location.
     */
    private void openLocationPicker() {
        Intent intent = new Intent(this, PickLocationActivity.class);
        pickLocationLauncher.launch(intent);
    }

    /**
     * Handles the result from the location picker activity.
     *
     * @param resultCode The result code from the activity
     * @param data       The intent data containing the selected location
     */
    private void handleLocationPickResult(int resultCode, @Nullable Intent data) {
        if (resultCode == Activity.RESULT_OK && data != null) {
            selectedLatitude = data.getDoubleExtra(EXTRA_LATITUDE, 0.0);
            selectedLongitude = data.getDoubleExtra(EXTRA_LONGITUDE, 0.0);

            // Validate that we received valid coordinates
            if (selectedLatitude != 0.0 && selectedLongitude != 0.0) {
                updateLocationDisplay();
                showToast(INFO_LOCATION_SELECTED);
            }
        }
    }

    /**
     * Updates the UI to display the selected location coordinates.
     */
    private void updateLocationDisplay() {
        if (selectedLatitude != null && selectedLongitude != null) {
            String locationText = String.format("Selected: %.6f, %.6f",
                    selectedLatitude, selectedLongitude);
            binding.tvSelectedLocation.setText(locationText);
            binding.tvSelectedLocation.setVisibility(View.VISIBLE);
        }
    }

    /**
     * Attempts to save the park with validation and location handling.
     */
    private void attemptSavePark() {
        // Validate park name
        String parkName = getParkName();
        if (!validateParkName(parkName)) {
            return;
        }

        // Disable save button to prevent duplicate submissions
        setSaveInProgress(true);

        // Check if location was manually selected from map
        if (isLocationManuallySelected()) {
            showToast(INFO_SAVING_PARK);
            saveParkToDatabase(parkName, selectedLatitude, selectedLongitude);
        } else {
            // Use GPS location
            requestLocationAndSave(parkName);
        }
    }

    /**
     * Retrieves the park name from the input field.
     *
     * @return The trimmed park name, or empty string if null
     */
    @NonNull
    private String getParkName() {
        if (binding.etParkName.getText() == null) {
            return "";
        }
        return binding.etParkName.getText().toString().trim();
    }

    /**
     * Validates the park name input.
     *
     * @param parkName The park name to validate
     * @return true if valid, false otherwise
     */
    private boolean validateParkName(@NonNull String parkName) {
        if (TextUtils.isEmpty(parkName)) {
            binding.etParkName.setError(ERROR_EMPTY_NAME);
            binding.etParkName.requestFocus();
            return false;
        }

        if (parkName.length() < MIN_PARK_NAME_LENGTH) {
            binding.etParkName.setError(ERROR_SHORT_NAME);
            binding.etParkName.requestFocus();
            return false;
        }

        return true;
    }

    /**
     * Checks if a location was manually selected from the map.
     *
     * @return true if location was manually selected, false otherwise
     */
    private boolean isLocationManuallySelected() {
        return selectedLatitude != null && selectedLongitude != null;
    }

    /**
     * Requests location permission and gets current location for saving the park.
     *
     * @param parkName The name of the park to save
     */
    private void requestLocationAndSave(@NonNull String parkName) {
        if (hasLocationPermission()) {
            getCurrentLocationAndSave(parkName);
        } else {
            requestLocationPermission();
        }
    }

    /**
     * Checks if location permission is granted.
     *
     * @return true if permission is granted, false otherwise
     */
    private boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Requests location permission from the user.
     */
    private void requestLocationPermission() {
        requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    /**
     * Handles the result of the location permission request.
     *
     * @param isGranted true if permission was granted, false otherwise
     */
    private void handleLocationPermissionResult(boolean isGranted) {
        if (isGranted) {
            // Permission granted, retry save
            attemptSavePark();
        } else {
            // Permission denied
            showToast(ERROR_PERMISSION_DENIED);
            setSaveInProgress(false);
        }
    }

    /**
     * Gets the current GPS location and saves the park.
     * Explicitly checks for permission before making the location request.
     *
     * @param parkName The name of the park to save
     */
    private void getCurrentLocationAndSave(@NonNull String parkName) {
        // Explicit permission check required by Android Lint - must be immediately before the API call
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            setSaveInProgress(false);
            return;
        }

        showToast(INFO_ACQUIRING_GPS);

        // Permission verified immediately above - safe to call
        fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        cancellationTokenSource.getToken()
                )
                .addOnSuccessListener(this, location -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    handleLocationResult(parkName, location);
                })
                .addOnFailureListener(e -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    handleLocationError(e);
                });
    }

    /**
     * Handles successful location retrieval.
     *
     * @param parkName The name of the park to save
     * @param location The retrieved location
     */
    private void handleLocationResult(@NonNull String parkName, @Nullable Location location) {
        if (location != null) {
            saveParkToDatabase(parkName, location.getLatitude(), location.getLongitude());
        } else {
            showToast(ERROR_LOCATION_UNAVAILABLE);
            setSaveInProgress(false);
        }
    }

    /**
     * Handles location retrieval errors.
     *
     * @param exception The exception that occurred
     */
    private void handleLocationError(@NonNull Exception exception) {
        Log.e(TAG, "Failed to get location", exception);
        showToast(ERROR_LOCATION_FAILED);
        setSaveInProgress(false);
    }

    /**
     * Saves the park to Firebase Realtime Database.
     * Parks are saved in two locations:
     * 1. AllParks - Global parks collection
     * 2. UserActivity/[userId]/myAddedParks - User's personal park list
     *
     * @param name      The park name
     * @param latitude  The park latitude
     * @param longitude The park longitude
     */
    private void saveParkToDatabase(@NonNull String name, double latitude, double longitude) {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            showToast(ERROR_NO_USER);
            setSaveInProgress(false);
            return;
        }

        String userId = currentUser.getUid();
        String parkId = generateParkId();
        if (parkId == null) {
            showToast(ERROR_DATABASE_SAVE);
            setSaveInProgress(false);
            return;
        }

        Park newPark = createParkObject(parkId, name, latitude, longitude, userId);
        saveToAllParksAndUserActivity(parkId, newPark, userId);
    }

    /**
     * Generates a unique ID for the new park.
     *
     * @return The generated park ID, or null if generation failed
     */
    @Nullable
    private String generateParkId() {
        return databaseReference.child(DATABASE_PATH_ALL_PARKS).push().getKey();
    }

    /**
     * Creates a Park object with the provided information.
     *
     * @param parkId    The unique park ID
     * @param name      The park name
     * @param latitude  The park latitude
     * @param longitude The park longitude
     * @param userId    The ID of the user creating the park
     * @return A new Park object
     */
    @NonNull
    private Park createParkObject(@NonNull String parkId, @NonNull String name,
                                  double latitude, double longitude, @NonNull String userId) {
        String address = getAddressInput();

        Park park = new Park(parkId, name, address, latitude, longitude);

        // Set amenities from checkboxes
        park.hasWater = binding.cbWater.isChecked();
        park.hasShade = binding.cbShade.isChecked();
        park.hasFence = binding.cbFence.isChecked();

        // Set creator information
        park.creatorId = userId;
        park.imageUrl = ""; // Empty initially, can be updated later

        return park;
    }

    /**
     * Retrieves the address input from the text field.
     *
     * @return The trimmed address string, or empty string if null
     */
    @NonNull
    private String getAddressInput() {
        if (binding.etParkAddress.getText() == null) {
            return "";
        }
        return binding.etParkAddress.getText().toString().trim();
    }

    /**
     * Saves the park to both AllParks collection and user's activity list.
     *
     * @param parkId  The park ID
     * @param park    The park object to save
     * @param userId  The user's ID
     */
    private void saveToAllParksAndUserActivity(@NonNull String parkId, @NonNull Park park,
                                               @NonNull String userId) {
        // First, save to AllParks
        databaseReference.child(DATABASE_PATH_ALL_PARKS).child(parkId).setValue(park)
                .addOnSuccessListener(aVoid -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    // Then, add reference to user's activity
                    saveToUserActivity(parkId, userId);
                })
                .addOnFailureListener(exception -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    handleDatabaseSaveError(exception);
                });
    }

    /**
     * Saves a reference to the park in the user's activity list.
     *
     * @param parkId The park ID
     * @param userId The user's ID
     */
    private void saveToUserActivity(@NonNull String parkId, @NonNull String userId) {
        databaseReference.child(DATABASE_PATH_USER_ACTIVITY)
                .child(userId)
                .child(DATABASE_PATH_MY_ADDED_PARKS)
                .child(parkId)
                .setValue(true)
                .addOnSuccessListener(aVoid -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    handleSaveSuccess();
                })
                .addOnFailureListener(exception -> {
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    handleDatabaseSaveError(exception);
                });
    }

    /**
     * Handles successful park save operation.
     */
    private void handleSaveSuccess() {
        Log.d(TAG, "Park saved successfully");
        showToast(SUCCESS_PARK_SAVED);
        hideKeyboard();
        finish();
    }

    /**
     * Handles database save errors.
     *
     * @param exception The exception that occurred
     */
    private void handleDatabaseSaveError(@NonNull Exception exception) {
        Log.e(TAG, "Failed to save park to database", exception);
        showToast(ERROR_DATABASE_SAVE);
        setSaveInProgress(false);
    }

    /**
     * Enables or disables UI elements during the save process.
     *
     * @param inProgress true if save is in progress, false otherwise
     */
    private void setSaveInProgress(boolean inProgress) {
        binding.btnSavePark.setEnabled(!inProgress);
        binding.btnPickLocation.setEnabled(!inProgress);
        binding.etParkName.setEnabled(!inProgress);
        binding.etParkAddress.setEnabled(!inProgress);
        binding.cbWater.setEnabled(!inProgress);
        binding.cbShade.setEnabled(!inProgress);
        binding.cbFence.setEnabled(!inProgress);
    }

    /**
     * Hides the soft keyboard.
     */
    private void hideKeyboard() {
        View view = getCurrentFocus();
        if (view == null) {
            view = binding.getRoot();
        }

        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) {
                imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
            }
        }
    }

    /**
     * Displays a toast message to the user.
     *
     * @param message The message to display
     */
    private void showToast(@NonNull String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        // Save selected location across configuration changes
        if (selectedLatitude != null) {
            outState.putDouble(EXTRA_LATITUDE, selectedLatitude);
        }
        if (selectedLongitude != null) {
            outState.putDouble(EXTRA_LONGITUDE, selectedLongitude);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Cancel any pending location requests
        if (cancellationTokenSource != null) {
            cancellationTokenSource.cancel();
        }

        // Clean up binding to prevent memory leaks
        binding = null;
    }
}
