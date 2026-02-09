package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.pawpark.app.R;

public class SplashActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        mAuth = FirebaseAuth.getInstance();

        // Delay of 2 seconds (2000ms) before checking user status
        new Handler(Looper.getMainLooper()).postDelayed(this::checkUserStatus, 2000);
    }

    private void checkUserStatus() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            // User is logged in locally. Attempt to verify with the server.
            currentUser.reload().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    // 1. Internet available and user is valid -> Proceed to Main Activity
                    navigateToMain();
                } else {
                    // 2. An error occurred. Let's analyze the exception.
                    Exception e = task.getException();

                    if (e instanceof FirebaseAuthInvalidUserException) {
                        // User deleted or disabled on server -> Force logout
                        Toast.makeText(SplashActivity.this, "Account invalid, please login again", Toast.LENGTH_LONG).show();
                        mAuth.signOut();
                        navigateToLogin();
                    } else if (e instanceof FirebaseNetworkException) {
                        // No internet connection -> Allow offline access
                        Toast.makeText(SplashActivity.this, "No internet connection - Entering offline mode", Toast.LENGTH_SHORT).show();
                        navigateToMain();
                    } else {
                        // Unknown error -> Safe to proceed to Main Activity (or redirect to login based on policy)
                        navigateToMain();
                    }
                }
            });
        } else {
            // No user stored on device -> Proceed to Login Activity
            navigateToLogin();
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }

    private void navigateToLogin() {
        Intent intent = new Intent(SplashActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
}