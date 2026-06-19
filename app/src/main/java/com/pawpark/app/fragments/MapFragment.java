package com.pawpark.app.fragments;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MapColorScheme;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.pawpark.app.R;
import com.pawpark.app.activities.AddParkActivity;
import com.pawpark.app.databinding.FragmentMapBinding;
import com.pawpark.app.models.Park;

import java.util.HashMap;
import java.util.Map;


/**
 * MapFragment displays dog parks on an interactive Google Map.
 * Users can view park locations, details, and navigate to their current location.
 */
public class MapFragment extends Fragment implements OnMapReadyCallback {

    // Logging
    private static final String TAG = "MapFragment";

    // Database configuration
    private static final String FIREBASE_DATABASE_URL =
            "https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app/";
    private static final String DATABASE_PATH_ALL_PARKS = "AllParks";

    // Map configuration
    private static final float DEFAULT_ZOOM_LEVEL = 15f;
    private static final float INITIAL_ZOOM_LEVEL = 12f;
    private static final int MAP_BOTTOM_PADDING = 200;

    // Default location (Tel Aviv, Israel)
    private static final LatLng DEFAULT_LOCATION = new LatLng(32.0853, 34.7818);

    // Messages
    private static final String ERROR_PERMISSION_DENIED = "Location permission is required";
    private static final String ERROR_LOAD_PARKS_FAILED = "Failed to load parks";
    private static final String ERROR_LOCATION_UNAVAILABLE = "Location unavailable";

    // View binding
    private FragmentMapBinding binding;

    // Map
    private GoogleMap googleMap;
    private boolean isMapReady = false;
    private String pendingFocusParkId;
    private LatLng pendingFocusLocation;
    private boolean shouldMoveToUserLocation = false; // Default to false, will be true if no pending focus
    private final Map<String, Marker> parkMarkers = new HashMap<>();

    // Location services
    private FusedLocationProviderClient fusedLocationClient;
    private CancellationTokenSource cancellationTokenSource;

    // Firebase
    private DatabaseReference parksDatabase;
    private ValueEventListener parksListener;

    // Permission launcher
    private ActivityResultLauncher<String> requestPermissionLauncher;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initializePermissionLauncher();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initializeFirebase();
        initializeLocationServices();
        initializeMap();
        setupClickListeners();
    }

    /**
     * Initializes the permission request launcher.
     */
    private void initializePermissionLauncher() {
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                this::handlePermissionResult
        );
    }

    /**
     * Initializes Firebase database reference.
     */
    private void initializeFirebase() {
        try {
            parksDatabase = FirebaseDatabase.getInstance(FIREBASE_DATABASE_URL)
                    .getReference(DATABASE_PATH_ALL_PARKS);
            Log.d(TAG, "Firebase initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Firebase", e);
        }
    }

    /**
     * Initializes location services.
     */
    private void initializeLocationServices() {
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        cancellationTokenSource = new CancellationTokenSource();
    }

    /**
     * Initializes the Google Map fragment.
     * Critical: Creates the fragment if it doesn't exist.
     */
    private void initializeMap() {
        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager()
                .findFragmentById(R.id.map);

        if (mapFragment == null) {
            // Create new MapFragment if it doesn't exist
            mapFragment = SupportMapFragment.newInstance();
            getChildFragmentManager().beginTransaction()
                    .replace(R.id.map, mapFragment)
                    .commit();

            Log.d(TAG, "Created new MapFragment");
        }

        // Request map asynchronously
        mapFragment.getMapAsync(this);
    }

    /**
     * Sets up click listeners for UI elements.
     */
    private void setupClickListeners() {
        binding.fabAddPark.setOnClickListener(v -> openAddParkActivity());
        binding.fabMyLocation.setOnClickListener(v -> {
            shouldMoveToUserLocation = true;
            moveToCurrentLocation();
        });
    }

    /**
     * Opens the AddParkActivity.
     */
    private void openAddParkActivity() {
        Intent intent = new Intent(requireContext(), AddParkActivity.class);
        startActivity(intent);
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

        Log.d(TAG, "Map is ready");

        configureMap();
        setupInfoWindowAdapter();

        // If we don't have a pending focus, we should move to user location on load
        if (pendingFocusLocation == null) {
            shouldMoveToUserLocation = true;
        }

        handleLocationPermission();
        loadParksFromFirebase();

        // Focus on pending location if set (e.g., from ParksListFragment)
        if (pendingFocusLocation != null) {
            googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(pendingFocusLocation, DEFAULT_ZOOM_LEVEL));
            pendingFocusLocation = null;
        }
    }

    /**
     * Configures map settings and appearance.
     */
    private void configureMap() {
        if (!isMapReady) return;

        // Enable automatic dark mode adaptation
        googleMap.setMapColorScheme(MapColorScheme.FOLLOW_SYSTEM);

        // Set padding to avoid overlap with bottom navigation
        googleMap.setPadding(0, 0, 0, MAP_BOTTOM_PADDING);

        // Disable default My Location button (we have custom FAB)
        googleMap.getUiSettings().setMyLocationButtonEnabled(false);

        // Enable zoom controls
        googleMap.getUiSettings().setZoomControlsEnabled(true);

        // Enable compass
        googleMap.getUiSettings().setCompassEnabled(true);

        // Move to default location initially
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(DEFAULT_LOCATION, INITIAL_ZOOM_LEVEL));
    }

    /**
     * Sets up custom info window adapter for park markers.
     */
    private void setupInfoWindowAdapter() {
        if (!isMapReady) return;
        googleMap.setInfoWindowAdapter(new ParkInfoWindowAdapter());
    }

    /**
     * Handles location permission request and enables location if granted.
     */
    private void handleLocationPermission() {
        if (hasLocationPermission()) {
            enableUserLocation();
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
        return ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Requests location permission from the user.
     */
    private void requestLocationPermission() {
        requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    /**
     * Handles the result of the permission request.
     *
     * @param isGranted true if permission was granted, false otherwise
     */
    private void handlePermissionResult(boolean isGranted) {
        if (isGranted) {
            enableUserLocation();
        } else {
            showToast(ERROR_PERMISSION_DENIED);
        }
    }

    /**
     * Enables the "My Location" layer on the map.
     */
    private void enableUserLocation() {
        if (!isMapReady) return;

        // Explicit permission check
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        try {
            googleMap.setMyLocationEnabled(true);
            // Move to user's location only if we should
            if (shouldMoveToUserLocation) {
                moveToCurrentLocation();
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Error enabling my location", e);
        }
    }

    /**
     * Moves the camera to the user's current location.
     */
    private void moveToCurrentLocation() {
        if (!isMapReady) {
            Log.w(TAG, "Map not ready yet");
            return;
        }

        if (!hasLocationPermission()) {
            requestLocationPermission();
            return;
        }

        fetchCurrentLocationAndMove();
    }

    /**
     * Fetches current location and moves camera.
     */
    private void fetchCurrentLocationAndMove() {
        // Explicit permission check
        if (ActivityCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return;
        }

        // Use getCurrentLocation for real-time location
        fusedLocationClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        cancellationTokenSource.getToken()
                )
                .addOnSuccessListener(requireActivity(), this::handleLocationSuccess)
                .addOnFailureListener(this::handleLocationFailure);
    }

    /**
     * Handles successful location retrieval.
     *
     * @param location The retrieved location
     */
    private void handleLocationSuccess(@Nullable Location location) {
        if (getActivity() == null || getActivity().isFinishing()) {
            return;
        }

        if (location != null && isMapReady) {
            if (shouldMoveToUserLocation) {
                LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
                googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLocation, DEFAULT_ZOOM_LEVEL));
            }
        } else {
            showToast(ERROR_LOCATION_UNAVAILABLE);
        }
    }

    /**
     * Handles location retrieval failure.
     *
     * @param exception The exception that occurred
     */
    private void handleLocationFailure(@NonNull Exception exception) {
        if (getActivity() == null || getActivity().isFinishing()) {
            return;
        }

        Log.e(TAG, "Failed to get location", exception);
        showToast(ERROR_LOCATION_UNAVAILABLE);
    }

    /**
     * Loads parks from Firebase and displays them as markers on the map.
     */
    private void loadParksFromFirebase() {
        if (parksDatabase == null) {
            Log.e(TAG, "Parks database is null");
            return;
        }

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
        if (!isMapReady || getActivity() == null) {
            return;
        }

        // Clear existing markers
        googleMap.clear();
        parkMarkers.clear();

        int parkCount = 0;

        // Add markers for each park
        for (DataSnapshot parkSnapshot : snapshot.getChildren()) {
            try {
                Park park = parkSnapshot.getValue(Park.class);
                if (park != null) {
                    addParkMarker(park);
                    parkCount++;
                }
            } catch (Exception e) {
                Log.e(TAG, "Error parsing park: " + parkSnapshot.getKey(), e);
            }
        }

        Log.d(TAG, "Loaded " + parkCount + " parks");

        // Show pending park if requested
        if (pendingFocusParkId != null) {
            showParkInfoWindow(pendingFocusParkId);
            pendingFocusParkId = null;
        }
    }

    /**
     * Handles parks data loading errors.
     *
     * @param error The database error
     */
    private void handleParksDataError(@NonNull DatabaseError error) {
        Log.e(TAG, "Database error: " + error.getMessage());
        showToast(ERROR_LOAD_PARKS_FAILED);
    }

    /**
     * Adds a marker for a park on the map.
     *
     * @param park The park to add
     */
    private void addParkMarker(@NonNull Park park) {
        LatLng position = new LatLng(park.latitude, park.longitude);

        Marker marker = googleMap.addMarker(new MarkerOptions()
                .position(position)
                .title(park.parkName));

        if (marker != null) {
            marker.setTag(park);
            if (park.id != null) {
                parkMarkers.put(park.id, marker);
            }
        }
    }

    /**
     * Shows the info window for a specific park.
     *
     * @param parkId The ID of the park
     */
    private void showParkInfoWindow(@NonNull String parkId) {
        Marker marker = parkMarkers.get(parkId);
        if (marker != null) {
            marker.showInfoWindow();
        }
    }

    /**
     * Focuses the map on a specific location.
     *
     * @param lat Latitude
     * @param lng Longitude
     */
    public void focusOnLocation(double lat, double lng) {
        focusOnLocation(null, lat, lng);
    }

    /**
     * Focuses the map on a specific park and shows its info window.
     *
     * @param park The park to focus on
     */
    public void focusOnPark(@NonNull Park park) {
        focusOnLocation(park.id, park.latitude, park.longitude);
    }

    /**
     * Focuses the map on a specific location and optionally a park.
     */
    private void focusOnLocation(@Nullable String parkId, double lat, double lng) {
        shouldMoveToUserLocation = false;
        LatLng location = new LatLng(lat, lng);

        if (isMapReady && googleMap != null) {
            googleMap.animateCamera(CameraUpdateFactory.newLatLngZoom(location, DEFAULT_ZOOM_LEVEL));
            if (parkId != null) {
                if (!parkMarkers.isEmpty()) {
                    showParkInfoWindow(parkId);
                } else {
                    pendingFocusParkId = parkId;
                }
            }
        } else {
            pendingFocusLocation = location;
            pendingFocusParkId = parkId;
        }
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

        // Remove Firebase listener
        if (parksDatabase != null && parksListener != null) {
            parksDatabase.removeEventListener(parksListener);
        }

        // Cancel location requests
        if (cancellationTokenSource != null) {
            cancellationTokenSource.cancel();
        }

        // Clean up references
        googleMap = null;
        isMapReady = false;
        binding = null;
    }

    /**
     * Custom InfoWindowAdapter to display park details in map markers.
     */
    private class ParkInfoWindowAdapter implements GoogleMap.InfoWindowAdapter {

        private final View windowView;

        ParkInfoWindowAdapter() {
            windowView = getLayoutInflater().inflate(R.layout.info_window_park, null);
        }

        @Nullable
        @Override
        public View getInfoWindow(@NonNull Marker marker) {
            return null; // Use default frame
        }

        @Nullable
        @Override
        public View getInfoContents(@NonNull Marker marker) {
            renderParkInfo(marker, windowView);
            return windowView;
        }

        /**
         * Renders park information in the info window.
         *
         * @param marker The marker containing park data
         * @param view   The view to render into
         */
        private void renderParkInfo(@NonNull Marker marker, @NonNull View view) {
            Park park = (Park) marker.getTag();
            if (park == null) {
                return;
            }

            TextView tvName = view.findViewById(R.id.tvInfoName);
            TextView tvAddress = view.findViewById(R.id.tvInfoAddress);
            TextView tvWater = view.findViewById(R.id.tvInfoWater);
            TextView tvShade = view.findViewById(R.id.tvInfoShade);
            TextView tvFence = view.findViewById(R.id.tvInfoFence);

            // Set park name
            if (tvName != null) {
                tvName.setText(park.parkName);
            }

            // Set park address
            if (tvAddress != null) {
                tvAddress.setText(park.address != null && !park.address.isEmpty()
                        ? park.address : "No address");
            }

            // Show/hide amenities
            if (tvWater != null) {
                tvWater.setVisibility(park.hasWater ? View.VISIBLE : View.GONE);
            }
            if (tvShade != null) {
                tvShade.setVisibility(park.hasShade ? View.VISIBLE : View.GONE);
            }
            if (tvFence != null) {
                tvFence.setVisibility(park.hasFence ? View.VISIBLE : View.GONE);
            }
        }
    }
}