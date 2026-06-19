package com.pawpark.app.activities;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.pawpark.app.R;
import com.pawpark.app.databinding.ActivityMainBinding;
import com.pawpark.app.fragments.MapFragment;
import com.pawpark.app.fragments.ParksListFragment;
import com.pawpark.app.fragments.ProfileFragment;
import com.pawpark.app.fragments.RemindersFragment;

/**
 * MainActivity serves as the main container for the application.
 * It manages bottom navigation and displays different fragments:
 * - MapFragment: Shows parks on an interactive map
 * - ParksListFragment: Displays parks in a list view
 * - RemindersFragment: Manages user reminders
 * - ProfileFragment: Shows and edits user profile
 */
public class MainActivity extends AppCompatActivity {

    // Fragment tags for identification and caching
    private static final String TAG_MAP_FRAGMENT = "MapFragment";
    private static final String TAG_PARKS_LIST_FRAGMENT = "ParksListFragment";
    private static final String TAG_REMINDERS_FRAGMENT = "RemindersFragment";
    private static final String TAG_PROFILE_FRAGMENT = "ProfileFragment";

    // Bundle keys
    private static final String KEY_CURRENT_FRAGMENT_TAG = "current_fragment_tag";

    // View binding
    private ActivityMainBinding binding;

    // Fragment management
    private String currentFragmentTag = null; // ✅ Changed from TAG_MAP_FRAGMENT to null

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        initializeViewBinding();
        restoreFragmentState(savedInstanceState);
        setupBottomNavigation();
    }

    /**
     * Initializes ViewBinding for the activity.
     */
    private void initializeViewBinding() {
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
    }

    /**
     * Restores the fragment state after configuration changes or process death.
     * If no saved state exists, loads the default fragment (MapFragment).
     *
     * @param savedInstanceState The saved instance state bundle
     */
    private void restoreFragmentState(@Nullable Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            // Restore the previously displayed fragment
            currentFragmentTag = savedInstanceState.getString(
                    KEY_CURRENT_FRAGMENT_TAG,
                    TAG_MAP_FRAGMENT
            );

            // Update bottom navigation to match the restored fragment
            updateBottomNavigationSelection(currentFragmentTag);
        } else {
            // First launch - load the default fragment (Map)
            loadFragmentByTag(TAG_MAP_FRAGMENT);
        }
    }

    /**
     * Sets up the bottom navigation bar and its item selection listener.
     */
    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            String fragmentTag = getFragmentTagForMenuItem(itemId);

            if (fragmentTag != null) {
                loadFragmentByTag(fragmentTag);
                return true;
            }

            return false;
        });
    }

    /**
     * Maps bottom navigation menu items to their corresponding fragment tags.
     *
     * @param menuItemId The ID of the selected menu item
     * @return The fragment tag associated with the menu item, or null if not found
     */
    @Nullable
    private String getFragmentTagForMenuItem(int menuItemId) {
        if (menuItemId == R.id.nav_map) {
            return TAG_MAP_FRAGMENT;
        } else if (menuItemId == R.id.nav_list) {
            return TAG_PARKS_LIST_FRAGMENT;
        } else if (menuItemId == R.id.nav_reminders) {
            return TAG_REMINDERS_FRAGMENT;
        } else if (menuItemId == R.id.nav_profile) {
            return TAG_PROFILE_FRAGMENT;
        }
        return null;
    }

    /**
     * Updates the bottom navigation selected item to match the current fragment.
     *
     * @param fragmentTag The tag of the currently displayed fragment
     */
    private void updateBottomNavigationSelection(@NonNull String fragmentTag) {
        int menuItemId = getMenuItemIdForFragmentTag(fragmentTag);
        if (menuItemId != 0) {
            binding.bottomNavigation.setSelectedItemId(menuItemId);
        }
    }

    /**
     * Maps fragment tags to their corresponding bottom navigation menu item IDs.
     *
     * @param fragmentTag The fragment tag
     * @return The menu item ID, or 0 if not found
     */
    private int getMenuItemIdForFragmentTag(@NonNull String fragmentTag) {
        switch (fragmentTag) {
            case TAG_MAP_FRAGMENT:
                return R.id.nav_map;
            case TAG_PARKS_LIST_FRAGMENT:
                return R.id.nav_list;
            case TAG_REMINDERS_FRAGMENT:
                return R.id.nav_reminders;
            case TAG_PROFILE_FRAGMENT:
                return R.id.nav_profile;
            default:
                return 0;
        }
    }

    /**
     * Loads and displays a fragment based on its tag.
     * Uses fragment caching to avoid recreating fragments unnecessarily.
     *
     * @param fragmentTag The tag of the fragment to load
     */
    private void loadFragmentByTag(@NonNull String fragmentTag) {
        // Avoid reloading the same fragment (but allow first load when currentFragmentTag is null)
        if (currentFragmentTag != null && fragmentTag.equals(currentFragmentTag)) {
            return;
        }

        FragmentManager fragmentManager = getSupportFragmentManager();
        Fragment fragment = fragmentManager.findFragmentByTag(fragmentTag);

        // Create fragment if it doesn't exist in the cache
        if (fragment == null) {
            fragment = createFragmentByTag(fragmentTag);
        }

        // Display the fragment if it was created or found
        if (fragment != null) {
            replaceFragment(fragment, fragmentTag);
            currentFragmentTag = fragmentTag;
        }
    }

    /**
     * Creates a new fragment instance based on the provided tag.
     *
     * @param fragmentTag The tag identifying which fragment to create
     * @return A new fragment instance, or null if tag is not recognized
     */
    @Nullable
    private Fragment createFragmentByTag(@NonNull String fragmentTag) {
        switch (fragmentTag) {
            case TAG_MAP_FRAGMENT:
                return new MapFragment();
            case TAG_PARKS_LIST_FRAGMENT:
                return new ParksListFragment();
            case TAG_REMINDERS_FRAGMENT:
                return new RemindersFragment();
            case TAG_PROFILE_FRAGMENT:
                return new ProfileFragment();
            default:
                return null;
        }
    }

    /**
     * Replaces the current fragment in the container with a new one.
     *
     * @param fragment    The fragment to display
     * @param fragmentTag The tag to associate with the fragment
     */
    private void replaceFragment(@NonNull Fragment fragment, @NonNull String fragmentTag) {
        FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();

        // Use replace to ensure only one fragment is visible at a time
        transaction.replace(R.id.fragment_container, fragment, fragmentTag);

        // Commit the transaction
        // Use commitAllowingStateLoss() to avoid IllegalStateException
        // when the app is in the background
        transaction.commitAllowingStateLoss();
    }

    /**
     * Navigates to the map fragment and focuses on a specific park location.
     *
     * @param park The park to focus on
     */
    public void showParkOnMap(@NonNull com.pawpark.app.models.Park park) {
        // Switch to MapFragment
        loadFragmentByTag(TAG_MAP_FRAGMENT);
        updateBottomNavigationSelection(TAG_MAP_FRAGMENT);

        // Ensure fragment is ready
        getSupportFragmentManager().executePendingTransactions();

        // Get the fragment and tell it to focus
        Fragment fragment = getSupportFragmentManager().findFragmentByTag(TAG_MAP_FRAGMENT);
        if (fragment instanceof MapFragment) {
            ((MapFragment) fragment).focusOnPark(park);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        // Save the current fragment tag to restore after configuration changes
        if (currentFragmentTag != null) {
            outState.putString(KEY_CURRENT_FRAGMENT_TAG, currentFragmentTag);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Clean up binding to prevent memory leaks
        binding = null;
    }
}
