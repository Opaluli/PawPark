package com.pawpark.app.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.pawpark.app.R;
import com.pawpark.app.databinding.ActivityPickLocationBinding;

public class PickLocationActivity extends AppCompatActivity implements OnMapReadyCallback {

    private ActivityPickLocationBinding binding;
    private GoogleMap mMap;
    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityPickLocationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Initialize Location Client
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }

        // Logic for "Confirm Location" button
        binding.btnConfirmLocation.setOnClickListener(v -> {
            if (mMap != null) {
                // Get the coordinates from the center of the screen
                LatLng center = mMap.getCameraPosition().target;

                // Return result to AddParkActivity
                Intent resultIntent = new Intent();
                resultIntent.putExtra("latitude", center.latitude);
                resultIntent.putExtra("longitude", center.longitude);
                setResult(RESULT_OK, resultIntent);
                finish();
            }
        });

        // Logic for "My Location" FAB (The target icon)
        binding.btnMyLocation.setOnClickListener(v -> {
            getCurrentLocationAndMoveCamera();
        });
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(true);

        // Try to move to current location immediately when map loads
        getCurrentLocationAndMoveCamera();
    }

    private void getCurrentLocationAndMoveCamera() {
        // Check permission (We assume it was granted in AddParkActivity, but checking is safe)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Permission missing", Toast.LENGTH_SHORT).show();
            return;
        }

        // Enable the blue dot
        mMap.setMyLocationEnabled(true);
        // Disable the default Google button because we made our own custom FAB
        mMap.getUiSettings().setMyLocationButtonEnabled(false);

        fusedLocationClient.getLastLocation().addOnSuccessListener(this, location -> {
            if (location != null) {
                LatLng userLocation = new LatLng(location.getLatitude(), location.getLongitude());
                // Animate camera to user position with zoom level 15
                mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLocation, 15f));
            } else {
                Toast.makeText(this, "Waiting for GPS...", Toast.LENGTH_SHORT).show();
            }
        });
    }
}