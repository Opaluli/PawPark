package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.pawpark.app.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {

    // ViewBinding object to access UI elements
    private ActivityLoginBinding binding;
    // Firebase Auth instance for login operations
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize ViewBinding
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Initialize Firebase Auth
        mAuth = FirebaseAuth.getInstance();

        // Check if user is already logged in
        if (mAuth.getCurrentUser() != null) {
            proceedToMain();
        }

        // Set login button listener
        binding.btnLogin.setOnClickListener(v -> loginUser());

        // Navigation to RegisterActivity
        binding.btnGoToRegister.setOnClickListener(v -> {
            // Intent is used to switch between activities
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void loginUser() {
        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        // Check for empty fields
        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Please fill all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // Attempt Firebase Login
        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        proceedToMain();
                    } else {
                        // Display error if login fails
                        Toast.makeText(LoginActivity.this, "Login Failed: " + task.getException().getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void proceedToMain() {
        Toast.makeText(this, "Logged in successfully!", Toast.LENGTH_SHORT).show();
        // Future step: Start MainActivity here
        // Intent intent = new Intent(this, MainActivity.class);
        // startActivity(intent);
        // finish();
    }
}