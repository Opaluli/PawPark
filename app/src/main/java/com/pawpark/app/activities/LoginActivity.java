package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.pawpark.app.databinding.ActivityLoginBinding;

/**
 * LoginActivity handles user authentication.
 * Users can log in with their email and password, or navigate to RegisterActivity
 * to create a new account.
 */
public class LoginActivity extends AppCompatActivity {

    // Error messages
    private static final String ERROR_EMPTY_CREDENTIALS = "Please enter both email and password";
    private static final String ERROR_INVALID_EMAIL = "Please enter a valid email address";
    private static final String ERROR_UI_LOADING = "Error loading login screen";
    private static final String ERROR_AUTHENTICATION_FAILED = "Authentication failed";
    private static final String ERROR_INVALID_CREDENTIALS = "Invalid email or password";
    private static final String ERROR_USER_NOT_FOUND = "No account found with this email";
    private static final String ERROR_NETWORK = "Network error. Please check your connection";

    // View binding
    private ActivityLoginBinding binding;

    // Firebase
    private FirebaseAuth firebaseAuth;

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
            binding = ActivityLoginBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            showToast(ERROR_UI_LOADING);
            return false;
        }
    }

    /**
     * Initializes Firebase authentication instance.
     */
    private void initializeFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();
    }

    /**
     * Sets up click listeners for UI elements.
     */
    private void setupClickListeners() {
        binding.btnLogin.setOnClickListener(v -> attemptLogin());
        binding.btnGoToRegister.setOnClickListener(v -> navigateToRegister());
    }

    /**
     * Attempts to log in the user with the provided credentials.
     * Validates input before making the authentication request.
     */
    private void attemptLogin() {
        // Retrieve and validate input
        String email = getEmailInput();
        String password = getPasswordInput();

        if (!validateInput(email, password)) {
            return;
        }

        // Disable UI during authentication
        setLoginInProgress(true);

        // Perform authentication
        authenticateUser(email, password);
    }

    /**
     * Retrieves the email input from the text field.
     *
     * @return The trimmed email string, or empty string if null
     */
    @NonNull
    private String getEmailInput() {
        if (binding.etEmail.getText() == null) {
            return "";
        }
        return binding.etEmail.getText().toString().trim();
    }

    /**
     * Retrieves the password input from the text field.
     *
     * @return The trimmed password string, or empty string if null
     */
    @NonNull
    private String getPasswordInput() {
        if (binding.etPassword.getText() == null) {
            return "";
        }
        return binding.etPassword.getText().toString().trim();
    }

    /**
     * Validates user input for login.
     *
     * @param email    The email address entered by the user
     * @param password The password entered by the user
     * @return true if input is valid, false otherwise
     */
    private boolean validateInput(@NonNull String email, @NonNull String password) {
        // Check for empty fields
        if (TextUtils.isEmpty(email) || TextUtils.isEmpty(password)) {
            showToast(ERROR_EMPTY_CREDENTIALS);
            return false;
        }

        // Validate email format
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            showToast(ERROR_INVALID_EMAIL);
            binding.etEmail.requestFocus();
            return false;
        }

        return true;
    }

    /**
     * Authenticates the user with Firebase using email and password.
     *
     * @param email    The user's email address
     * @param password The user's password
     */
    private void authenticateUser(@NonNull String email, @NonNull String password) {
        firebaseAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    // Check if activity is still active
                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    setLoginInProgress(false);

                    if (task.isSuccessful()) {
                        handleLoginSuccess();
                    } else {
                        handleLoginFailure(task);
                    }
                });
    }

    /**
     * Handles successful login by navigating to MainActivity.
     */
    private void handleLoginSuccess() {
        navigateToMain();
    }

    /**
     * Handles login failure by displaying an appropriate error message.
     *
     * @param task The completed authentication task
     */
    private void handleLoginFailure(@NonNull Task<AuthResult> task) {
        Exception exception = task.getException();
        String errorMessage = getAuthenticationErrorMessage(exception);
        showToast(errorMessage);
    }

    /**
     * Determines the appropriate error message based on the exception type.
     *
     * @param exception The exception thrown during authentication
     * @return A user-friendly error message
     */
    @NonNull
    private String getAuthenticationErrorMessage(Exception exception) {
        if (exception == null) {
            return ERROR_AUTHENTICATION_FAILED;
        }

        if (exception instanceof FirebaseAuthInvalidUserException) {
            return ERROR_USER_NOT_FOUND;
        } else if (exception instanceof FirebaseAuthInvalidCredentialsException) {
            return ERROR_INVALID_CREDENTIALS;
        } else if (exception.getMessage() != null &&
                exception.getMessage().toLowerCase().contains("network")) {
            return ERROR_NETWORK;
        } else {
            // Fallback to the exception message or generic error
            String exceptionMessage = exception.getMessage();
            return exceptionMessage != null ? exceptionMessage : ERROR_AUTHENTICATION_FAILED;
        }
    }

    /**
     * Enables or disables UI elements during the login process.
     *
     * @param inProgress true if login is in progress, false otherwise
     */
    private void setLoginInProgress(boolean inProgress) {
        binding.btnLogin.setEnabled(!inProgress);
        binding.btnGoToRegister.setEnabled(!inProgress);
        binding.etEmail.setEnabled(!inProgress);
        binding.etPassword.setEnabled(!inProgress);

        // Optional: Show/hide progress indicator if you have one in your layout
        // binding.progressBar.setVisibility(inProgress ? View.VISIBLE : View.GONE);
    }

    /**
     * Navigates to the MainActivity and finishes the login screen.
     */
    private void navigateToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        // Clear the back stack so user can't return to login screen
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    /**
     * Navigates to the RegisterActivity.
     */
    private void navigateToRegister() {
        Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
        startActivity(intent);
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
