package com.pawpark.app.activities;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log; // Import for debugging
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.pawpark.app.databinding.ActivityAddParkBinding;
import com.pawpark.app.models.Park;

public class AddParkActivity extends AppCompatActivity {

    private static final String TAG = "AddParkActivity"; // Tag for logs
    private ActivityAddParkBinding binding;
    private FusedLocationProviderClient fusedLocationClient;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddParkBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();

        // --- CRITICAL FIX: Explicit Database URL ---
        // If your database is not in us-central1, you MUST provide the URL here.
        // Copy the URL from the 'Realtime Database' section in Firebase Console.
        // It looks like: "https://pawpark-XXXXX-default-rtdb.europe-west1.firebasedatabase.app/"
        // If it still doesn't work, replace getInstance() with getInstance("YOUR_URL_HERE")
        mDatabase = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app/").getReference();

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        binding.btnSavePark.setOnClickListener(v -> handleSaveButtonClick());
    }

    private void handleSaveButtonClick() {
        String name = binding.etParkName.getText().toString().trim();

        if (name.isEmpty()) {
            binding.etParkName.setError("Park name is required");
            return;
        }

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        Toast.makeText(this, "Saving park...", Toast.LENGTH_SHORT).show();
        binding.btnSavePark.setEnabled(false);

        getCurrentLocationAndSave(name);
    }

    private void getCurrentLocationAndSave(String name) {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            binding.btnSavePark.setEnabled(true);
            return;
        }

        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(this, location -> {
                    if (location != null) {
                        Log.d(TAG, "Location found: " + location.getLatitude() + ", " + location.getLongitude());
                        saveParkToFirebase(name, location);
                    } else {
                        Log.e(TAG, "Location is null. Ensure GPS is on.");
                        binding.btnSavePark.setEnabled(true);
                        Toast.makeText(AddParkActivity.this, "Could not find location. Ensure GPS is on.", Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to get location: " + e.getMessage());
                    binding.btnSavePark.setEnabled(true);
                    Toast.makeText(AddParkActivity.this, "Location Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void saveParkToFirebase(String name, Location location) {
        if (mAuth.getCurrentUser() == null) {
            Log.e(TAG, "User is not logged in!");
            Toast.makeText(this, "Error: You are not logged in.", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = mAuth.getCurrentUser().getUid();
        String parkId = mDatabase.child("AllParks").push().getKey();
        String address = binding.etParkAddress.getText().toString().trim();

        Park newPark = new Park(
                parkId,
                name,
                address,
                location.getLatitude(),
                location.getLongitude()
        );

        newPark.hasWater = binding.cbWater.isChecked();
        newPark.hasShade = binding.cbShade.isChecked();
        newPark.hasFence = binding.cbFence.isChecked();
        newPark.creatorId = userId;
        newPark.imageUrl = "";

        Log.d(TAG, "Attempting to save park to DB: " + parkId);

        // Save to "AllParks"
        mDatabase.child("AllParks").child(parkId).setValue(newPark)
                .addOnSuccessListener(aVoid -> {
                    Log.d(TAG, "Park saved to AllParks successfully.");
                    // Now link to user
                    mDatabase.child("UserActivity").child(userId).child("myAddedParks").child(parkId).setValue(true)
                            .addOnSuccessListener(aVoid1 -> {
                                Log.d(TAG, "Park linked to user successfully.");
                                Toast.makeText(AddParkActivity.this, "Park Saved Successfully!", Toast.LENGTH_SHORT).show();
                                hideKeyboard();
                                finish();
                            })
                            .addOnFailureListener(e -> {
                                Log.e(TAG, "Failed to link park to user: " + e.getMessage());
                                // Even if linking fails, the park is saved, so we can still finish or show a warning.
                                Toast.makeText(AddParkActivity.this, "Park saved but user link failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                finish();
                            });
                })
                .addOnFailureListener(e -> {
                    Log.e(TAG, "Failed to save park to AllParks: " + e.getMessage());
                    binding.btnSavePark.setEnabled(true);
                    Toast.makeText(AddParkActivity.this, "Database Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view == null) {
            view = binding.getRoot();
        }
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                handleSaveButtonClick();
            } else {
                Toast.makeText(this, "Permission denied.", Toast.LENGTH_SHORT).show();
            }
        }
    }
}