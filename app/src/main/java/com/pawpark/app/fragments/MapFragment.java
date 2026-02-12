package com.pawpark.app.fragments;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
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
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.pawpark.app.R;
import com.pawpark.app.activities.AddParkActivity;
import com.pawpark.app.databinding.FragmentMapBinding;
import com.pawpark.app.models.Park;

public class MapFragment extends Fragment implements OnMapReadyCallback {

    private static final String TAG = "MapFragment";
    private FragmentMapBinding binding;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;
    private DatabaseReference mDatabase;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    enableUserLocation();
                } else {
                    Toast.makeText(requireContext(), "Permission needed for location", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentMapBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());

        // Ensure this matches your DB location if needed (e.g. getInstance("URL"))
        mDatabase = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app/").getReference("AllParks");

        SupportMapFragment mapFragment = (SupportMapFragment) getChildFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        binding.fabAddPark.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), AddParkActivity.class);
            startActivity(intent);
        });

        // --- NEW: Handle My Location FAB Click ---
        binding.fabMyLocation.setOnClickListener(v -> {
            if (mMap != null) {
                moveToCurrentLocation();
            }
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Adjust padding (optional, mainly for Google logo)
        mMap.setPadding(0, 0, 0, 200);

        // Disable the default Google button since we have our own FAB
        mMap.getUiSettings().setMyLocationButtonEnabled(false);

        // --- SET CUSTOM INFO WINDOW ADAPTER ---
        mMap.setInfoWindowAdapter(new ParkInfoWindowAdapter());

        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            enableUserLocation();
        } else {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }

        loadParksFromFirebase();
    }

    private void loadParksFromFirebase() {
        mDatabase.addValueEventListener(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                if (mMap == null) return;
                mMap.clear();

                for (DataSnapshot parkSnapshot : snapshot.getChildren()) {
                    try {
                        Park park = parkSnapshot.getValue(Park.class);
                        if (park != null) {
                            LatLng position = new LatLng(park.latitude, park.longitude);

                            Marker marker = mMap.addMarker(new MarkerOptions()
                                    .position(position)
                                    .title(park.parkName));

                            if (marker != null) {
                                marker.setTag(park);
                            }
                        }
                    } catch (Exception e) {
                        Log.e(TAG, "Error parsing park: " + e.getMessage());
                    }
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Database error: " + error.getMessage());
                Toast.makeText(getContext(), "Failed to load parks", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void enableUserLocation() {
        try {
            if (mMap != null) {
                mMap.setMyLocationEnabled(true);
                // Move camera initially
                moveToCurrentLocation();
            }
        } catch (SecurityException e) {
            Log.e(TAG, "Location permission missing: " + e.getMessage());
        }
    }

    private void moveToCurrentLocation() {
        try {
            fusedLocationClient.getLastLocation().addOnSuccessListener(requireActivity(), location -> {
                if (location != null) {
                    LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
                    mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15f));
                }
            });
        } catch (SecurityException e) {
            // Permission not granted
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    /**
     * Custom Adapter to show Park details (Name, Address, Amenities) WITHOUT Image.
     */
    class ParkInfoWindowAdapter implements GoogleMap.InfoWindowAdapter {

        private final View mWindow;

        ParkInfoWindowAdapter() {
            mWindow = getLayoutInflater().inflate(R.layout.info_window_park, null);
        }

        private void renderWindowText(Marker marker, View view) {
            Park park = (Park) marker.getTag();
            if (park == null) return;

            TextView tvName = view.findViewById(R.id.tvInfoName);
            TextView tvAddress = view.findViewById(R.id.tvInfoAddress);
            TextView tvWater = view.findViewById(R.id.tvInfoWater);
            TextView tvShade = view.findViewById(R.id.tvInfoShade);
            TextView tvFence = view.findViewById(R.id.tvInfoFence);

            tvName.setText(park.parkName);
            tvAddress.setText(park.address);

            if (tvWater != null) tvWater.setVisibility(park.hasWater ? View.VISIBLE : View.GONE);
            if (tvShade != null) tvShade.setVisibility(park.hasShade ? View.VISIBLE : View.GONE);
            if (tvFence != null) tvFence.setVisibility(park.hasFence ? View.VISIBLE : View.GONE);
        }

        @Nullable
        @Override
        public View getInfoContents(@NonNull Marker marker) {
            renderWindowText(marker, mWindow);
            return mWindow;
        }

        @Nullable
        @Override
        public View getInfoWindow(@NonNull Marker marker) {
            return null;
        }
    }
}