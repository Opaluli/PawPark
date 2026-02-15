package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.pawpark.app.R;

/**
 * SplashActivity serves as the entry point of the application.
 * It displays a splash screen while verifying user authentication status
 * and determines the appropriate next screen (MainActivity or LoginActivity).
 */
public class SplashActivity extends AppCompatActivity {

    // Constants
    private static final long SPLASH_DELAY_MS = 2000L;

    // Firebase
    private FirebaseAuth firebaseAuth;

    // Lifecycle management
    private Handler splashHandler;
    private Runnable userStatusCheckRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        initializeFirebase();
        scheduleSplashTimeout();
    }

    /**
     * Initializes Firebase authentication instance.
     */
    private void initializeFirebase() {
        firebaseAuth = FirebaseAuth.getInstance();
    }

    /**
     * Schedules the user status check after the splash delay.
     * Uses a Handler to ensure the check happens on the main thread.
     */
    private void scheduleSplashTimeout() {
        splashHandler = new Handler(Looper.getMainLooper());
        userStatusCheckRunnable = this::checkUserAuthenticationStatus;
        splashHandler.postDelayed(userStatusCheckRunnable, SPLASH_DELAY_MS);
    }

    /**
     * Verifies the current user's authentication status.
     * Handles three scenarios:
     * 1. User is authenticated and valid -> Navigate to MainActivity
     * 2. User is authenticated but account is invalid -> Force logout and navigate to LoginActivity
     * 3. No authenticated user -> Navigate to LoginActivity
     */
    private void checkUserAuthenticationStatus() {
        FirebaseUser currentUser = firebaseAuth.getCurrentUser();

        if (currentUser != null) {
            verifyUserWithServer(currentUser);
        } else {
            navigateToLogin();
        }
    }

    /**
     * Attempts to verify the user's authentication status with Firebase servers.
     * This ensures the local auth token is still valid and the account hasn't been disabled.
     *
     * @param user The currently authenticated FirebaseUser
     */
    private void verifyUserWithServer(@NonNull FirebaseUser user) {
        user.reload().addOnCompleteListener(task -> {
            // Check if activity is still active to prevent crashes
            if (isFinishing() || isDestroyed()) {
                return;
            }

            if (task.isSuccessful()) {
                // User is valid and server verification succeeded
                navigateToMain();
            } else {
                handleAuthenticationError(task.getException());
            }
        });
    }

    /**
     * Handles errors that occur during user authentication verification.
     * Distinguishes between different error types to provide appropriate responses.
     *
     * @param exception The exception thrown during authentication check
     */
    private void handleAuthenticationError(Exception exception) {
        if (exception instanceof FirebaseAuthInvalidUserException) {
            // Account has been deleted or disabled on the server
            showToast("Account is no longer valid. Please log in again.");
            signOutAndNavigateToLogin();
        } else if (exception instanceof FirebaseNetworkException) {
            // No internet connection - allow offline access
            showToast("No internet connection. Entering offline mode.");
            navigateToMain();
        } else {
            // Unknown error - proceed to main activity as a fallback
            // This ensures the app remains accessible even if verification fails unexpectedly
            navigateToMain();
        }
    }

    /**
     * Signs out the current user and redirects to the login screen.
     * Used when the user's account is no longer valid.
     */
    private void signOutAndNavigateToLogin() {
        firebaseAuth.signOut();
        navigateToLogin();
    }

    /**
     * Navigates to the MainActivity and finishes the splash screen.
     */
    private void navigateToMain() {
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    /**
     * Navigates to the LoginActivity and finishes the splash screen.
     */
    private void navigateToLogin() {
        Intent intent = new Intent(SplashActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }

    /**
     * Displays a toast message to the user.
     *
     * @param message The message to display
     */
    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up Handler to prevent memory leaks
        if (splashHandler != null && userStatusCheckRunnable != null) {
            splashHandler.removeCallbacks(userStatusCheckRunnable);
        }
    }
}
