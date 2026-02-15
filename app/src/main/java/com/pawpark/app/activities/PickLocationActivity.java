package com.pawpark.app.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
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
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.pawpark.app.R;
import com.pawpark.app.databinding.ActivityPickLocationBinding;

/**
 * PickLocationActivity allows users to select a location on the map.
 * Users can navigate the map and select any location by centering it on the screen.
 * The selected coordinates are returned to the calling activity.
 */
public class PickLocationActivity extends AppCompatActivity implements OnMapReadyCallback {

    // Logging
    private static final String TAG = "PickLocationActivity";

    // Intent extras
    private static final String EXTRA_LATITUDE = "latitude";
    private static final String EXTRA_LONGITUDE = "longitude";

    // Map configuration
    private static final float DEFAULT_ZOOM_LEVEL = 15f;
    private static final float INITIAL_ZOOM_LEVEL = 12f;

    // Default location (Tel Aviv, Israel) - used if GPS is unavailable
    private static final LatLng DEFAULT_LOCATION = new LatLng(32.0853, 34.7818);

    // Bundle keys for state preservation
    private static final String KEY_CAMERA_LATITUDE = "camera_latitude";
    private static final String KEY_CAMERA_LONGITUDE = "camera_longitude";
    private static final String KEY_CAMERA_ZOOM = "camera_zoom";

    // Messages
    private static final String ERROR_PERMISSION_DENIED = "Location permission is required";
    private static final String ERROR_LOCATION_FAILED = "Failed to get location";
    private static final String INFO_WAITING_GPS = "Waiting for GPS signal...";
    private static final String INFO_LOCATION_CONFIRMED = "Location confirmed";

    // View binding
    private ActivityPickLocationBinding binding;

    // Map
    private GoogleMap googleMap;
    private boolean isMapReady = false;

    // Location services
    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource cancellationTokenSource;

    // Permission launcher
    private ActivityResultLauncher<String> requestPermissionLauncher;

    // State
    private boolean shouldMoveToUserLocation = true;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        initializeViewBinding();
        initializeLocationServices();
        initializePermissionLauncher();
        initializeMap();
        setupClickListeners();

        // Restore state if available
        if (savedInstanceState != null) {
            shouldMoveToUserLocation = false; // Don't auto-move if restoring state
        }
    }

    /**
     * Initializes ViewBinding for the activity.
     */
    private void initializeViewBinding() {
        binding = ActivityPickLocationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
    }

    /**
     * Initializes location services for GPS functionality.
     */
    private void initializeLocationServices() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);
        cancellationTokenSource = new CancellationTokenSource();
    }

    /**
     * Initializes the permission request launcher.
     */
    private void initializePermissionLauncher() {
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                this::handleLocationPermissionResult
        );
    }

    /**
     * Initializes the Google Map fragment.
     */
    private void initializeMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Log.e(TAG, "Map fragment not found");
            showToast("Failed to load map");
            finish();
        }
    }

    /**
     * Sets up click listeners for UI elements.
     */
    private void setupClickListeners() {
        binding.btnConfirmLocation.setOnClickListener(v -> confirmSelectedLocation());
        binding.btnMyLocation.setOnClickListener(v -> moveToCurrentLocation());
    }

    /**
     * Called when the map is ready to be used.
     *
     * @param map The GoogleMap instance
     */
    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        isMapReady = true;

        configureMapSettings();

        // Move to user's current location on first launch
        if (shouldMoveToUserLocation) {
            moveToCurrentLocation();
        }
    }

    /**
     * Configures map UI settings and behavior.
     */
    private void configureMapSettings() {
        // Enable zoom controls
        googleMap.getUiSettings().setZoomControlsEnabled(true);

        // Enable compass
        googleMap.getUiSettings().setCompassEnabled(true);

        // Enable rotate gestures
        googleMap.getUiSettings().setRotateGesturesEnabled(true);

        // Enable tilt gestures
        googleMap.getUiSettings().setTiltGesturesEnabled(true);

        // Disable the default "My Location" button (we have our own)
        googleMap.getUiSettings().setMyLocationButtonEnabled(false);
    }

    /**
     * Moves the camera to the user's current location.
     */
    private void moveToCurrentLocation() {
        if (!isMapReady) {
            return;
        }

        if (hasLocationPermission()) {
            enableMyLocationLayer();
            fetchCurrentLocationAndMoveCamera();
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
            moveToCurrentLocation();
        } else {
            showToast(ERROR_PERMISSION_DENIED);
            // Move to default location if permission denied
            moveToDefaultLocation();
        }
    }

    /**
     * Enables the "My Location" layer on the map (blue dot).
     */
    private void enableMyLocationLayer() {
        if (!isMapReady) {
            return;
        }

        // Explicit permission check required by Android Lint
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {
            googleMap.setMyLocationEnabled(true);
        } catch (SecurityException e) {
            Log.e(TAG, "Failed to enable My Location layer", e);
        }
    }

    /**
     * Fetches the current GPS location and moves the camera.
     */
    private void fetchCurrentLocationAndMoveCamera() {
        // Explicit permission check required by Android Lint
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        showToast(INFO_WAITING_GPS);

        // Use getCurrentLocation for real-time location
        fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        cancellationTokenSource.getToken()
                )
                .addOnSuccessListener(this, this::handleLocationSuccess)
                .addOnFailureListener(this::handleLocationFailure);
    }

    /**
     * Handles successful location retrieval.
     *
     * @param location The retrieved location, or null if unavailable
     */
    private void handleLocationSuccess(@Nullable Location location) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        if (location != null && isMapReady) {
            LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
            animateCameraToLocation(userLocation, DEFAULT_ZOOM_LEVEL);
        } else {
            // Location unavailable, move to default location
            moveToDefaultLocation();
        }
    }

    /**
     * Handles location retrieval failure.
     *
     * @param exception The exception that occurred
     */
    private void handleLocationFailure(@NonNull Exception exception) {
        if (isFinishing() || isDestroyed()) {
            return;
        }

        Log.e(TAG, "Failed to get location", exception);
        showToast(ERROR_LOCATION_FAILED);
        moveToDefaultLocation();
    }

    /**
     * Moves the camera to a default location (Tel Aviv).
     */
    private void moveToDefaultLocation() {
        if (isMapReady) {
            animateCameraToLocation(DEFAULT_LOCATION, INITIAL_ZOOM_LEVEL);
        }
    }

    /**
     * Animates the camera to the specified location with zoom.
     *
     * @param location The target location
     * @param zoom     The zoom level
     */
    private void animateCameraToLocation(@NonNull LatLng location, float zoom) {
        if (!isMapReady) {
            return;
        }

        googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(location, zoom));
    }

    /**
     * Confirms the selected location and returns it to the calling activity.
     */
    private void confirmSelectedLocation() {
        if (!isMapReady) {
            showToast("Map not ready");
            return;
        }

        // Get the center of the map (where the crosshair is)
        LatLng selectedLocation = googleMap.getCameraPosition().target;

        // Prepare result intent
        Intent resultIntent = new Intent();
        resultIntent.putExtra(EXTRA_LATITUDE, selectedLocation.latitude);
        resultIntent.putExtra(EXTRA_LONGITUDE, selectedLocation.longitude);

        // Return result
        setResult(RESULT_OK, resultIntent);

        showToast(INFO_LOCATION_CONFIRMED);
        finish();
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

        // Save camera position to restore after configuration changes
        if (isMapReady) {
            LatLng target = googleMap.getCameraPosition().target;
            float zoom = googleMap.getCameraPosition().zoom;

            outState.putDouble(KEY_CAMERA_LATITUDE, target.latitude);
            outState.putDouble(KEY_CAMERA_LONGITUDE, target.longitude);
            outState.putFloat(KEY_CAMERA_ZOOM, zoom);
        }
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);

        // Restore camera position
        if (savedInstanceState.containsKey(KEY_CAMERA_LATITUDE)) {
            double latitude = savedInstanceState.getDouble(KEY_CAMERA_LATITUDE);
            double longitude = savedInstanceState.getDouble(KEY_CAMERA_LONGITUDE);
            float zoom = savedInstanceState.getFloat(KEY_CAMERA_ZOOM, DEFAULT_ZOOM_LEVEL);

            if (isMapReady) {
                LatLng savedLocation = new LatLng(latitude, longitude);
                googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(savedLocation, zoom));
            }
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

        // Clear map reference
        googleMap = null;
    }
}
