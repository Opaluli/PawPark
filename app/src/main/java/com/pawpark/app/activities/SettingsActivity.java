package com.pawpark.app.activities;

import android.content.DialogInterface;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.MenuItem;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.database.FirebaseDatabase;
import com.pawpark.app.R;

/**
 * SettingsActivity handles user preferences and account management.
 * It allows authenticated users to change their display name and log out,
 * and allows guest users to navigate to the login/registration screen.
 * It also provides general information about the application.
 */
public class SettingsActivity extends AppCompatActivity {

    private TextView tvEditProfile, tvAuthAction, tvAbout;
    private FirebaseAuth mAuth;
    private FirebaseUser currentUser;

    /**
     * Called when the activity is starting. Initializes the UI components,
     * Firebase instances, and sets up the toolbar.
     *
     * @param savedInstanceState If the activity is being re-initialized after
     * previously being shut down then this Bundle contains the data it most
     * recently supplied.
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        mAuth = FirebaseAuth.getInstance();
        currentUser = mAuth.getCurrentUser();

        // Initialize and configure the top toolbar with a back button
        Toolbar toolbar = findViewById(R.id.toolbarSettings);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setDisplayShowHomeEnabled(true);
        }

        tvEditProfile = findViewById(R.id.tvEditProfile);
        tvAuthAction = findViewById(R.id.tvAuthAction);
        tvAbout = findViewById(R.id.tvAbout);

        setupUI();
        setupListeners();
    }

    /**
     * Configures the user interface based on the current authentication state.
     * Hides the profile editing option for anonymous (guest) users and updates
     * the authentication action text accordingly.
     */
    private void setupUI() {
        if (currentUser == null || currentUser.isAnonymous()) {
            // Guest users cannot edit a profile
            tvEditProfile.setVisibility(View.GONE);
            tvAuthAction.setText("👤 Login / Sign Up");
            tvAuthAction.setTextColor(getResources().getColor(android.R.color.holo_blue_dark));
        } else {
            // Authenticated users
            tvEditProfile.setVisibility(View.VISIBLE);
            tvAuthAction.setText(" Logout");
        }
    }

    /**
     * Sets up click listeners for the settings options (Edit Profile, Auth Action, About).
     */
    private void setupListeners() {
        // Edit Profile Button
        tvEditProfile.setOnClickListener(v -> showEditNameDialog());

        // Authentication Action Button (Login or Logout)
        tvAuthAction.setOnClickListener(v -> {
            if (currentUser != null && !currentUser.isAnonymous()) {
                // Logout process for registered users
                new AlertDialog.Builder(this)
                        .setTitle("Logout")
                        .setMessage("Are you sure you want to log out?")
                        .setPositiveButton("Yes", (dialog, which) -> {
                            mAuth.signOut();
                            navigateToLogin();
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            } else {
                // Login process for guest users (clears anonymous session)
                mAuth.signOut();
                navigateToLogin();
            }
        });

        // About Button
        tvAbout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("About PawPark")
                    .setMessage("PawPark is designed to help dog owners find the best parks, manage walking schedules, and share information with the community.\n\nVersion 1.0.0")
                    .setPositiveButton("Close", null)
                    .show();
        });
    }

    /**
     * Displays an AlertDialog with an EditText, allowing the user to type
     * and save a new display name.
     */
    private void showEditNameDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        builder.setTitle("Change Username");

        // Set up the input field
        final EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        if (currentUser.getDisplayName() != null) {
            input.setText(currentUser.getDisplayName());
        }
        builder.setView(input);

        // Set up the buttons
        builder.setPositiveButton("Save", (dialog, which) -> {
            String newName = input.getText().toString().trim();
            if (!newName.isEmpty()) {
                updateUserName(newName);
            } else {
                Toast.makeText(SettingsActivity.this, "Username cannot be empty", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("Cancel", (dialog, which) -> dialog.cancel());

        builder.show();
    }

    /**
     * Updates the user's display name in both Firebase Authentication
     * and the Firebase Realtime Database.
     *
     * @param newName The new display name entered by the user.
     */
    private void updateUserName(String newName) {
        // 1. Update Firebase Auth Profile
        UserProfileChangeRequest profileUpdates = new UserProfileChangeRequest.Builder()
                .setDisplayName(newName)
                .build();

        currentUser.updateProfile(profileUpdates).addOnCompleteListener(task -> {
            if (task.isSuccessful()) {
                // 2. Update Realtime Database (using 'userName' key to match schema)
                FirebaseDatabase.getInstance().getReference("Users")
                        .child(currentUser.getUid())
                        .child("userName")
                        .setValue(newName)
                        .addOnCompleteListener(dbTask -> {
                            if (dbTask.isSuccessful()) {
                                Toast.makeText(SettingsActivity.this, "Username updated successfully!", Toast.LENGTH_SHORT).show();
                            }
                        });
            } else {
                Toast.makeText(SettingsActivity.this, "Error updating profile", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * Clears the current activity back stack and navigates the user back
     * to the LoginActivity.
     */
    private void navigateToLogin() {
        Intent intent = new Intent(SettingsActivity.this, LoginActivity.class);
        // Clear activity history so the user cannot use the back button to return to a logged-in state
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Handles item selections in the action bar/toolbar.
     * Specifically handles the back arrow to finish the activity.
     *
     * @param item The menu item that was selected.
     * @return boolean Return false to allow normal menu processing to proceed, true to consume it here.
     */
    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}