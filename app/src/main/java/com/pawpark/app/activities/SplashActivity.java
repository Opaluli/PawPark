package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.pawpark.app.R;

public class SplashActivity extends AppCompatActivity {

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        mAuth = FirebaseAuth.getInstance();

        // Start a delay of 2 seconds (2000ms) to show the logo
        new Handler(Looper.getMainLooper()).postDelayed(this::checkUserStatus, 2000);
    }

    private void checkUserStatus() {
        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser != null) {
            // User is logged in locally, let's verify with server quickly
            currentUser.reload().addOnCompleteListener(task -> {
                if (task.isSuccessful()) {
                    // Valid user -> Go to Main Map
                    navigateToMain();
                } else {
                    // Invalid user (deleted/banned) -> Go to Login
                    Toast.makeText(SplashActivity.this, "Session expired, please login.", Toast.LENGTH_SHORT).show();
                    mAuth.signOut();
                    navigateToLogin();
                }
            });
        } else {
            // No user found -> Go to Login
            navigateToLogin();
        }
    }

    private void navigateToMain() {
        Intent intent = new Intent(SplashActivity.this, MainActivity.class);
        startActivity(intent);
        finish(); // Close Splash so back button doesn't return here
    }

    private void navigateToLogin() {
        Intent intent = new Intent(SplashActivity.this, LoginActivity.class);
        startActivity(intent);
        finish();
    }
}