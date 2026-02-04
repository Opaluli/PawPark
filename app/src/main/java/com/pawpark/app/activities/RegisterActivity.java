package com.pawpark.app.activities;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.pawpark.app.databinding.ActivityRegisterBinding;
import com.pawpark.app.models.User;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";
    private ActivityRegisterBinding binding;
    private FirebaseAuth mAuth;
    private DatabaseReference mDatabase;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityRegisterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        mAuth = FirebaseAuth.getInstance();

        // תיקון קריטי: לפעמים ה-JSON לא מושך את ה-URL לבד.
        // אם האפליקציה נתקעת, זה בדרך כלל כאן.
        // אנו מוודאים חיבור תקין למסד הנתונים.
        mDatabase = FirebaseDatabase.getInstance().getReference("Users");

        binding.btnRegister.setOnClickListener(v -> registerUser());
    }

    private void registerUser() {
        String name = binding.etRegName.getText().toString().trim();
        String email = binding.etRegEmail.getText().toString().trim();
        String password = binding.etRegPassword.getText().toString().trim();

        if (name.isEmpty() || email.isEmpty() || password.length() < 6) {
            Toast.makeText(this, "Please check all fields", Toast.LENGTH_SHORT).show();
            return;
        }

        // שלב 1: יצירת משתמש באותנטיקציה
        Log.d(TAG, "Step 1: Creating Auth user...");
        mAuth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) {
                        Log.d(TAG, "Step 1 Success. Step 2: Saving to DB...");
                        String uid = mAuth.getCurrentUser().getUid();
                        User newUser = new User(uid, name, email);

                        // שלב 2: שמירה למסד הנתונים
                        mDatabase.child(uid).setValue(newUser)
                                .addOnSuccessListener(aVoid -> {
                                    // הצלחה מלאה
                                    Log.d(TAG, "Step 2 Success: Saved to DB");
                                    Toast.makeText(RegisterActivity.this, "Registration successful!", Toast.LENGTH_LONG).show();

                                    mAuth.signOut(); // ניתוק המשתמש
                                    finish(); // סגירת המסך וחזרה ללוגין
                                })
                                .addOnFailureListener(e -> {
                                    // כישלון בשמירה לדאטה בייס
                                    Log.e(TAG, "Step 2 Failed: " + e.getMessage());
                                    Toast.makeText(RegisterActivity.this, "DB Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                                });

                    } else {
                        // כישלון ביצירת משתמש
                        Log.e(TAG, "Step 1 Failed: " + task.getException().getMessage());
                        Toast.makeText(RegisterActivity.this, "Auth Error: " + task.getException().getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
    }
}