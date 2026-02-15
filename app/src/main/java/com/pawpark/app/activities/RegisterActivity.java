package com.pawpark.app.activities;

import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.pawpark.app.databinding.ActivityRegisterBinding;
import com.pawpark.app.models.User;

/**
 * RegisterActivity handles new user registration.
 * Creates a Firebase authentication account and stores user data in the Realtime Database.
 */
public class RegisterActivity extends AppCompatActivity {

    // Logging
    private static final String TAG = "RegisterActivity";

    // Database paths
    private static final String DATABASE_PATH_USERS = "Users";

    // Validation constants
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final int MIN_NAME_LENGTH = 2;

    // Error messages
    private static final String ERROR_EMPTY_FIELDS = "Please fill in all fields";
    private static final String ERROR_INVALID_EMAIL = "Please enter a valid email address";
    private static final String ERROR_INVALID_NAME = "Name must be at least " + MIN_NAME_LENGTH + " characters";
    private static final String ERROR_SHORT_PASSWORD = "Password must be at least " + MIN_PASSWORD_LENGTH + " characters";
    private static final String ERROR_EMAIL_IN_USE = "This email is already registered";
    private static final String ERROR_WEAK_PASSWORD = "Password is too weak. Use a stronger password";
    private static final String ERROR_UI_LOADING = "Error loading registration screen";
    private static final String ERROR_DATABASE_SAVE = "Failed to save user data";
    private static final String ERROR_AUTHENTICATION = "Registration failed. Please try again";

    // Success messages
    private static final String SUCCESS_REGISTRATION = "Registration successful! Please log in.";

    // View binding
    private ActivityRegisterBinding binding;

    // Firebase
    private FirebaseAuth firebaseAuth;
    private DatabaseReference usersDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (!initializeViewBinding()) {
            // UI initialization failed - cannot proceed
            finish();
            return;
        }

        initializeFirebase();
        setupClickListeners();
    }

    /**
     * Initializes ViewBinding for the activity.
     *
     * @return true if binding was successful, false otherwise
     */
    private boolean initializeViewBinding() {
        try {
            binding = ActivityRegisterBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize ViewBinding", e);
            showToast(ERROR_UI_LOADING);
            return false;
        }
    }

    /**
     * Initializes Firebase authentication and database references.
     * Critical: Ensures proper connection to Firebase Realtime Database.
     */
    private void initializeFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();

        try {
            // Explicitly get database instance and reference
            // This ensures the database URL is properly loaded from google-services.json
            usersDatabase = FirebaseDatabase.getInstance().getReference(DATABASE_PATH_USERS);
            Log.d(TAG, "Firebase Database initialized successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to initialize Firebase Database", e);
            showToast("Database initialization failed");
        }
    }

    /**
     * Sets up click listeners for UI elements.
     */
    private void setupClickListeners() {
        binding.btnRegister.setOnClickListener(v -> attemptRegistration());
    }

    /**
     * Attempts to register a new user with the provided information.
     * Validates input before proceeding with authentication and database operations.
     */
    private void attemptRegistration() {
        // Retrieve input
        String name = getNameInput();
        String email = getEmailInput();
        String password = getPasswordInput();

        // Validate input
        if (!validateInput(name, email, password)) {
            return;
        }

        // Disable UI during registration
        setRegistrationInProgress(true);

        // Proceed with registration
        createAuthenticationAccount(name, email, password);
    }

    /**
     * Retrieves the name input from the text field.
     *
     * @return The trimmed name string, or empty string if null
     */
    @NonNull
    private String getNameInput() {
        if (binding.etRegName.getText() == null) {
            return "";
        }
        return binding.etRegName.getText().toString().trim();
    }

    /**
     * Retrieves the email input from the text field.
     *
     * @return The trimmed email string, or empty string if null
     */
    @NonNull
    private String getEmailInput() {
        if (binding.etRegEmail.getText() == null) {
            return "";
        }
        return binding.etRegEmail.getText().toString().trim();
    }

    /**
     * Retrieves the password input from the text field.
     *
     * @return The trimmed password string, or empty string if null
     */
    @NonNull
    private String getPasswordInput() {
        if (binding.etRegPassword.getText() == null) {
            return "";
        }
        return binding.etRegPassword.getText().toString().trim();
    }

    /**
     * Validates user registration input.
     *
     * @param name     The user's name
     * @param email    The user's email address
     * @param password The user's password
     * @return true if all input is valid, false otherwise
     */
    private boolean validateInput(@NonNull String name, @NonNull String email, @NonNull String password) {
        // Check for empty fields
        if (TextUtils.isEmpty(name) || TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            showToast(ERROR_EMPTY_FIELDS);
            return false;
        }

        // Validate name length
        if (name.length() < MIN_NAME_LENGTH) {
            showToast(ERROR_INVALID_NAME);
            binding.etRegName.requestFocus();
            return false;
        }

        // Validate email format
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showToast(ERROR_INVALID_EMAIL);
            binding.etRegEmail.requestFocus();
            return false;
        }

        // Validate password length
        if (password.length() < MIN_PASSWORD_LENGTH) {
            showToast(ERROR_SHORT_PASSWORD);
            binding.etRegPassword.requestFocus();
            return false;
        }

        return true;
    }

    /**
     * Step 1 of registration: Creates a Firebase authentication account.
     *
     * @param name     The user's name
     * @param email    The user's email address
     * @param password The user's password
     */
    private void createAuthenticationAccount(@NonNull String name, @NonNull String email, @NonNull String password) {
        Log.d(TAG, "Step 1: Creating authentication account for email: " + email);

        firebaseAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    // Check if activity is still active
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (task.isSuccessful()) {
                        handleAuthenticationSuccess(name, email);
                    } else {
                        handleAuthenticationFailure(task);
                    }
                });
    }

    /**
     * Handles successful authentication account creation.
     * Proceeds to Step 2: Saving user data to database.
     *
     * @param name  The user's name
     * @param email The user's email address
     */
    private void handleAuthenticationSuccess(@NonNull String name, @NonNull String email) {
        Log.d(TAG, "Step 1 Success: Authentication account created");

        FirebaseUser currentUser = firebaseAuth.getCurrentUser();
        if (currentUser == null) {
            Log.e(TAG, "Current user is null after successful authentication");
            showToast(ERROR_AUTHENTICATION);
            setRegistrationInProgress(false);
            return;
        }

        String userId = currentUser.getUid();
        saveUserToDatabase(userId, name, email);
    }

    /**
     * Handles authentication account creation failure.
     *
     * @param task The completed authentication task
     */
    private void handleAuthenticationFailure(@NonNull Task<AuthResult> task) {
        Exception exception = task.getException();
        String errorMessage = getAuthenticationErrorMessage(exception);

        Log.e(TAG, "Step 1 Failed: " + errorMessage, exception);
        showToast(errorMessage);
        setRegistrationInProgress(false);
    }

    /**
     * Determines the appropriate error message based on the authentication exception type.
     *
     * @param exception The exception thrown during authentication
     * @return A user-friendly error message
     */
    @NonNull
    private String getAuthenticationErrorMessage(Exception exception) {
        if (exception == null) {
            return ERROR_AUTHENTICATION;
        }

        if (exception instanceof FirebaseAuthUserCollisionException) {
            return ERROR_EMAIL_IN_USE;
        } else if (exception instanceof FirebaseAuthWeakPasswordException) {
            return ERROR_WEAK_PASSWORD;
        } else {
            String exceptionMessage = exception.getMessage();
            return exceptionMessage != null ? exceptionMessage : ERROR_AUTHENTICATION;
        }
    }

    /**
     * Step 2 of registration: Saves user data to Firebase Realtime Database.
     *
     * @param userId The unique user ID from Firebase Authentication
     * @param name   The user's name
     * @param email  The user's email address
     */
    private void saveUserToDatabase(@NonNull String userId, @NonNull String name, @NonNull String email) {
        Log.d(TAG, "Step 2: Saving user data to database for UID: " + userId);

        User newUser = new User(userId, name, email);

        usersDatabase.child(userId).setValue(newUser)
                .addOnSuccessListener(aVoid -> {
                    // Check if activity is still active
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    handleDatabaseSaveSuccess();
                })
                .addOnFailureListener(exception -> {
                    // Check if activity is still active
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    handleDatabaseSaveFailure(exception);
                });
    }

    /**
     * Handles successful database save operation.
     * Signs out the user and returns to the login screen.
     */
    private void handleDatabaseSaveSuccess() {
        Log.d(TAG, "Step 2 Success: User data saved to database");

        showToast(SUCCESS_REGISTRATION);

        // Sign out the user so they can log in with their new credentials
        firebaseAuth.signOut();

        // Return to login screen
        finish();
    }

    /**
     * Handles database save operation failure.
     *
     * @param exception The exception thrown during database save
     */
    private void handleDatabaseSaveFailure(@NonNull Exception exception) {
        Log.e(TAG, "Step 2 Failed: Database save error", exception);

        String errorMessage = exception.getMessage();
        String displayMessage = ERROR_DATABASE_SAVE +
                (errorMessage != null ? ": " + errorMessage : "");

        showToast(displayMessage);
        setRegistrationInProgress(false);
    }

    /**
     * Enables or disables UI elements during the registration process.
     *
     * @param inProgress true if registration is in progress, false otherwise
     */
    private void setRegistrationInProgress(boolean inProgress) {
        binding.btnRegister.setEnabled(!inProgress);
        binding.etRegName.setEnabled(!inProgress);
        binding.etRegEmail.setEnabled(!inProgress);
        binding.etRegPassword.setEnabled(!inProgress);

        // Optional: Show/hide progress indicator if you have one in your layout
        // binding.progressBar.setVisibility(inProgress ? View.VISIBLE : View.GONE);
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
    protected void onDestroy() {
        super.onDestroy();
        // Clean up binding to prevent memory leaks
        binding = null;
    }
}
