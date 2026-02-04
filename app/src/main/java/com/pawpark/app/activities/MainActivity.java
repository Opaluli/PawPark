package com.pawpark.app.activities;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.pawpark.app.R;
import com.pawpark.app.databinding.ActivityMainBinding;
import com.pawpark.app.fragments.MapFragment;
import com.pawpark.app.fragments.ParksListFragment;
import com.pawpark.app.fragments.RemindersFragment;
import com.pawpark.app.fragments.SettingsFragment;

public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // אתחול ה-Binding
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // טעינת מסך המפה כברירת מחדל בהפעלה ראשונה
        if (savedInstanceState == null) {
            loadFragment(new MapFragment());
        }

        // האזנה ללחיצות בתפריט הניווט התחתון
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int id = item.getItemId();

            if (id == R.id.nav_map) {
                selectedFragment = new MapFragment();
            } else if (id == R.id.nav_list) {
                selectedFragment = new ParksListFragment();
            } else if (id == R.id.nav_reminders) {
                selectedFragment = new RemindersFragment();
            }
            else if (id == R.id.nav_settings) {
                selectedFragment = new SettingsFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
                return true;
            }
            return false;
        });
    }

    /**
     * פונקציית עזר להחלפת ה-Fragment המוצג
     */
    private void loadFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }
}