package com.pawpark.app.fragments;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;
import com.pawpark.app.databinding.FragmentRemindersBinding;
import com.pawpark.app.helpers.NotificationHelper;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * RemindersFragment allows users to create and manage walk reminders.
 * Reminders are stored locally using SharedPreferences and scheduled using AlarmManager.
 */
public class RemindersFragment extends Fragment {

    // Logging
    private static final String TAG = "RemindersFragment";

    // SharedPreferences configuration
    private static final String PREFS_NAME = "PawParkPrefs";
    private static final String PREFS_KEY_REMINDERS = "reminders_list";

    // Default values
    private static final String DEFAULT_REMINDER_MESSAGE = "Time for a walk with your dog!";

    // Messages
    private static final String ERROR_PERMISSION_DENIED = "Notification permission is required for reminders";
    private static final String ERROR_SAVE_FAILED = "Failed to save reminder";
    private static final String SUCCESS_REMINDER_SAVED = "Reminder saved successfully!";
    private static final String SUCCESS_REMINDER_DELETED = "Reminder deleted";
    private static final String INFO_LONG_PRESS_TO_DELETE = "Long press to delete";

    // View binding
    private FragmentRemindersBinding binding;

    // Data
    private List<ReminderItem> reminderList;
    private ReminderAdapter adapter;

    // Storage
    private SharedPreferences sharedPreferences;
    private Gson gson;

    // Permission launcher
    private ActivityResultLauncher<String> requestPermissionLauncher;

    /**
     * Data model representing a single reminder.
     */
    public static class ReminderItem {
        public int hour;
        public int minute;
        public String note;
        public int id; // Unique ID for AlarmManager

        public ReminderItem(int hour, int minute, @NonNull String note, int id) {
            this.hour = hour;
            this.minute = minute;
            this.note = note;
            this.id = id;
        }

        /**
         * Generates a formatted time string (HH:MM).
         *
         * @return Formatted time string
         */
        @NonNull
        public String getFormattedTime() {
            return String.format("%02d:%02d", hour, minute);
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        initializePermissionLauncher();
        initializeGson();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentRemindersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        initializeSharedPreferences();
        loadRemindersFromDisk();
        setupRecyclerView();
        setupClickListeners();
        createNotificationChannel();
    }

    /**
     * Initializes the permission request launcher for notification permissions.
     */
    private void initializePermissionLauncher() {
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                this::handlePermissionResult
        );
    }

    /**
     * Initializes Gson for JSON serialization.
     */
    private void initializeGson() {
        gson = new Gson();
    }

    /**
     * Initializes SharedPreferences for local storage.
     */
    private void initializeSharedPreferences() {
        sharedPreferences = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Sets up the RecyclerView with adapter and layout manager.
     */
    private void setupRecyclerView() {
        adapter = new ReminderAdapter();
        binding.rvReminders.setLayoutManager(new LinearLayoutManager(getContext()));
        binding.rvReminders.setAdapter(adapter);
    }

    /**
     * Sets up click listeners for UI elements.
     */
    private void setupClickListeners() {
        binding.btnSaveReminder.setOnClickListener(v -> attemptSaveReminder());
    }

    /**
     * Creates the notification channel for reminders.
     */
    private void createNotificationChannel() {
        NotificationHelper.createNotificationChannel(requireContext());
    }

    /**
     * Attempts to save a reminder, requesting permission if necessary.
     */
    private void attemptSaveReminder() {
        if (requiresNotificationPermission()) {
            if (hasNotificationPermission()) {
                saveReminder();
            } else {
                requestNotificationPermission();
            }
        } else {
            saveReminder();
        }
    }

    /**
     * Checks if notification permission is required for this Android version.
     *
     * @return true if permission is required (Android 13+), false otherwise
     */
    private boolean requiresNotificationPermission() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
    }

    /**
     * Checks if notification permission is granted.
     *
     * @return true if permission is granted, false otherwise
     */
    private boolean hasNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
        }
        return true; // Permission not required for older versions
    }

    /**
     * Requests notification permission from the user.
     */
    private void requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    /**
     * Handles the result of the permission request.
     *
     * @param isGranted true if permission was granted, false otherwise
     */
    private void handlePermissionResult(boolean isGranted) {
        if (isGranted) {
            saveReminder();
        } else {
            showToast(ERROR_PERMISSION_DENIED);
        }
    }

    /**
     * Saves a new reminder to the list and schedules it.
     */
    private void saveReminder() {
        // Get values from UI
        int hour = binding.timePicker.getHour();
        int minute = binding.timePicker.getMinute();
        String note = getReminderNote();

        // Create reminder item
        int reminderId = generateReminderId(hour, minute);
        ReminderItem newReminder = new ReminderItem(hour, minute, note, reminderId);

        // Remove existing reminder with same time (if exists)
        removeExistingReminderWithSameTime(reminderId);

        // Add new reminder
        reminderList.add(newReminder);

        // Save to disk
        if (!saveRemindersToDisk()) {
            showToast(ERROR_SAVE_FAILED);
            reminderList.remove(newReminder); // Rollback
            return;
        }

        // Schedule alarm
        boolean scheduled = NotificationHelper.scheduleReminder(
                requireContext(), hour, minute, note);

        if (scheduled) {
            adapter.notifyDataSetChanged();
            clearInputFields();
            showToast(SUCCESS_REMINDER_SAVED);
        } else {
            showToast(ERROR_SAVE_FAILED);
            reminderList.remove(newReminder); // Rollback
            saveRemindersToDisk();
        }
    }

    /**
     * Retrieves the reminder note from the input field.
     * Returns a default message if the field is empty.
     *
     * @return The reminder note
     */
    @NonNull
    private String getReminderNote() {
        if (binding.etNote.getText() == null) {
            return DEFAULT_REMINDER_MESSAGE;
        }

        String note = binding.etNote.getText().toString().trim();
        return TextUtils.isEmpty(note) ? DEFAULT_REMINDER_MESSAGE : note;
    }

    /**
     * Generates a unique reminder ID based on hour and minute.
     *
     * @param hour   The hour
     * @param minute The minute
     * @return A unique reminder ID
     */
    private int generateReminderId(int hour, int minute) {
        return hour * 60 + minute;
    }

    /**
     * Removes an existing reminder with the same ID (same time).
     *
     * @param reminderId The reminder ID to remove
     */
    private void removeExistingReminderWithSameTime(int reminderId) {
        for (int i = 0; i < reminderList.size(); i++) {
            if (reminderList.get(i).id == reminderId) {
                reminderList.remove(i);
                Log.d(TAG, "Removed existing reminder with ID: " + reminderId);
                break;
            }
        }
    }

    /**
     * Clears input fields after saving a reminder.
     */
    private void clearInputFields() {
        if (binding.etNote != null) {
            binding.etNote.setText("");
        }
    }

    /**
     * Deletes a reminder from the list and cancels its alarm.
     *
     * @param item     The reminder to delete
     * @param position The position in the list
     */
    private void deleteReminder(@NonNull ReminderItem item, int position) {
        // Cancel the system alarm
        boolean canceled = NotificationHelper.cancelReminderById(requireContext(), item.id);

        if (!canceled) {
            Log.w(TAG, "Failed to cancel alarm for reminder: " + item.id);
        }

        // Remove from list
        reminderList.remove(position);

        // Save to disk
        saveRemindersToDisk();

        // Update UI
        adapter.notifyItemRemoved(position);

        showToast(SUCCESS_REMINDER_DELETED);
    }

    /**
     * Saves the reminders list to SharedPreferences.
     *
     * @return true if save was successful, false otherwise
     */
    private boolean saveRemindersToDisk() {
        try {
            String json = gson.toJson(reminderList);
            SharedPreferences.Editor editor = sharedPreferences.edit();
            editor.putString(PREFS_KEY_REMINDERS, json);
            return editor.commit(); // Use commit() for immediate result
        } catch (Exception e) {
            Log.e(TAG, "Failed to save reminders to disk", e);
            return false;
        }
    }

    /**
     * Loads reminders from SharedPreferences.
     */
    private void loadRemindersFromDisk() {
        try {
            String json = sharedPreferences.getString(PREFS_KEY_REMINDERS, null);

            if (json == null) {
                reminderList = new ArrayList<>();
                Log.d(TAG, "No saved reminders found");
            } else {
                Type type = new TypeToken<ArrayList<ReminderItem>>() {}.getType();
                reminderList = gson.fromJson(json, type);

                if (reminderList == null) {
                    reminderList = new ArrayList<>();
                }

                Log.d(TAG, "Loaded " + reminderList.size() + " reminders from disk");
            }
        } catch (JsonSyntaxException e) {
            Log.e(TAG, "Failed to parse reminders JSON", e);
            reminderList = new ArrayList<>();
        } catch (Exception e) {
            Log.e(TAG, "Failed to load reminders", e);
            reminderList = new ArrayList<>();
        }
    }

    /**
     * Displays a toast message to the user.
     *
     * @param message The message to display
     */
    private void showToast(@NonNull String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        // Clean up binding to prevent memory leaks
        binding = null;
    }

    /**
     * RecyclerView adapter for displaying reminders list.
     */
    private class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(android.R.layout.simple_list_item_2, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ReminderItem item = reminderList.get(position);
            holder.bind(item, position);
        }

        @Override
        public int getItemCount() {
            return reminderList.size();
        }

        /**
         * ViewHolder for reminder items.
         */
        class ViewHolder extends RecyclerView.ViewHolder {
            private final TextView text1;
            private final TextView text2;

            ViewHolder(@NonNull View itemView) {
                super(itemView);
                text1 = itemView.findViewById(android.R.id.text1);
                text2 = itemView.findViewById(android.R.id.text2);
            }

            /**
             * Binds reminder data to the view.
             *
             * @param item     The reminder item
             * @param position The position in the list
             */
            void bind(@NonNull ReminderItem item, int position) {
                // Display time and note
                String displayText = item.getFormattedTime() + " - " + item.note;
                text1.setText(displayText);
                text2.setText(INFO_LONG_PRESS_TO_DELETE);

                // Set up long click listener for deletion
                itemView.setOnLongClickListener(v -> {
                    deleteReminder(item, position);
                    return true;
                });
            }
        }
    }
}
