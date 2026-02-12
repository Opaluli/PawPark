package com.pawpark.app.activities;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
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

    private static final String TAG = "AddParkActivity";
    private ActivityAddParkBinding binding;
    private FusedLocationProviderClient fusedLocationClient;
    private DatabaseReference mDatabase;
    private FirebaseAuth mAuth;

    // משתנים לשמירת המיקום שנבחר (אם נבחר מהמפה)
    private Double selectedLat = null;
    private Double selectedLng = null;

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 100;

    // המשגר שמקבל את התוצאה ממסך המפה (PickLocationActivity)
    private final ActivityResultLauncher<Intent> pickLocationLauncher = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(),
            result -> {
                if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                    selectedLat = result.getData().getDoubleExtra("latitude", 0);
                    selectedLng = result.getData().getDoubleExtra("longitude", 0);

                    // עדכון התצוגה למשתמש
                    binding.tvSelectedLocation.setText("Selected location: " + selectedLat + ", " + selectedLng);
                    Toast.makeText(this, "Location selected from map!", Toast.LENGTH_SHORT).show();
                }
            }
    );

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityAddParkBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();
        // וודא שאתה משתמש בכתובת הנכונה אם ה-DB שלך לא בארה"ב
        mDatabase = FirebaseDatabase.getInstance("https://pawpark-57386-default-rtdb.europe-west1.firebasedatabase.app" ).getReference();

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // כפתור פתיחת המפה לבחירת מיקום
        binding.btnPickLocation.setOnClickListener(v -> {
            Intent intent = new Intent(this, PickLocationActivity.class);
            pickLocationLauncher.launch(intent);
        });

        // כפתור שמירה
        binding.btnSavePark.setOnClickListener(v -> handleSaveButtonClick());
    }

    private void handleSaveButtonClick() {
        String name = binding.etParkName.getText().toString().trim();

        if (name.isEmpty()) {
            binding.etParkName.setError("Park name is required");
            return;
        }

        // אפשרות 1: המשתמש בחר מיקום מהמפה
        if (selectedLat != null && selectedLng != null) {
            Toast.makeText(this, "Saving with selected location...", Toast.LENGTH_SHORT).show();
            binding.btnSavePark.setEnabled(false);
            saveParkToFirebase(name, selectedLat, selectedLng);
            return;
        }

        // אפשרות 2: שימוש ב-GPS (אם לא נבחר מיקום מהמפה)
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, LOCATION_PERMISSION_REQUEST_CODE);
            return;
        }

        Toast.makeText(this, "Acquiring GPS location...", Toast.LENGTH_SHORT).show();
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
                        saveParkToFirebase(name, location.getLatitude(), location.getLongitude());
                    } else {
                        binding.btnSavePark.setEnabled(true);
                        Toast.makeText(AddParkActivity.this, "GPS Error: Location not found. Try picking from map.", Toast.LENGTH_LONG).show();
                    }
                })
                .addOnFailureListener(e -> {
                    binding.btnSavePark.setEnabled(true);
                    Toast.makeText(AddParkActivity.this, "Location Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void saveParkToFirebase(String name, double lat, double lng) {
        if (mAuth.getCurrentUser() == null) return;

        String userId = mAuth.getCurrentUser().getUid();
        String parkId = mDatabase.child("AllParks").push().getKey();
        String address = binding.etParkAddress.getText().toString().trim();

        Park newPark = new Park(
                parkId,
                name,
                address,
                lat,
                lng
        );

        newPark.hasWater = binding.cbWater.isChecked();
        newPark.hasShade = binding.cbShade.isChecked();
        newPark.hasFence = binding.cbFence.isChecked();
        newPark.creatorId = userId;
        newPark.imageUrl = "";

        // שמירה בשני המקומות (AllParks + UserActivity)
        mDatabase.child("AllParks").child(parkId).setValue(newPark)
                .addOnSuccessListener(aVoid -> {
                    mDatabase.child("UserActivity").child(userId).child("myAddedParks").child(parkId).setValue(true)
                            .addOnSuccessListener(aVoid1 -> {
                                Toast.makeText(AddParkActivity.this, "Park Saved Successfully!", Toast.LENGTH_SHORT).show();
                                hideKeyboard();
                                finish();
                            });
                })
                .addOnFailureListener(e -> {
                    binding.btnSavePark.setEnabled(true);
                    Toast.makeText(AddParkActivity.this, "Database Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view == null) view = binding.getRoot();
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