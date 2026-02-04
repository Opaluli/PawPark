package com.pawpark.app.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.pawpark.app.databinding.ActivityLoginBinding;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            // אתחול ה-Binding - המקור הנפוץ לקריסות אם ה-XML לא תקין
            binding = ActivityLoginBinding.inflate(getLayoutInflater());
            setContentView(binding.getRoot());
        } catch (Exception e) {
            e.printStackTrace();
            // במקרה של קריסה ב-UI, נציג הודעה ולא נקריס את האפליקציה
            Toast.makeText(this, "Error loading Login screen UI", Toast.LENGTH_LONG).show();
            return;
        }

        mAuth = FirebaseAuth.getInstance();

        // כפתור התחברות
        binding.btnLogin.setOnClickListener(v -> loginUser());

        // כפתור מעבר להרשמה
        binding.btnGoToRegister.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, RegisterActivity.class);
            startActivity(intent);
        });
    }

    private void loginUser() {
        // בדיקה שהשדות לא ריקים
        if (binding.etEmail.getText() == null || binding.etPassword.getText() == null) {
            Toast.makeText(this, "Error accessing input fields", Toast.LENGTH_SHORT).show();
            return;
        }

        String email = binding.etEmail.getText().toString().trim();
        String password = binding.etPassword.getText().toString().trim();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "נא להזין אימייל וסיסמה", Toast.LENGTH_SHORT).show();
            return;
        }

        mAuth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        proceedToMain();
                    } else {
                        String error = task.getException() != null ? task.getException().getMessage() : "Login Failed";
                        Toast.makeText(LoginActivity.this, "שגיאה: " + error, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void proceedToMain() {
        Intent intent = new Intent(LoginActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}