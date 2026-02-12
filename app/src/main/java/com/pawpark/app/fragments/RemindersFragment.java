package com.pawpark.app.fragments;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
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
import com.google.gson.reflect.TypeToken;
import com.pawpark.app.R;
import com.pawpark.app.databinding.FragmentRemindersBinding;
import com.pawpark.app.helpers.NotificationHelper;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class RemindersFragment extends Fragment {

    private FragmentRemindersBinding binding;
    private List<ReminderItem> reminderList;
    private ReminderAdapter adapter;
    private SharedPreferences sharedPreferences;

    // Helper model for our list
    public static class ReminderItem {
        public int hour;
        public int minute;
        public String note;
        public int id; // ID used for PendingIntent cancellation

        public ReminderItem(int hour, int minute, String note, int id) {
            this.hour = hour;
            this.minute = minute;
            this.note = note;
            this.id = id;
        }
    }

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    saveReminder();
                } else {
                    Toast.makeText(getContext(), "חובה לאשר התראות כדי לקבל תזכורות", Toast.LENGTH_SHORT).show();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentRemindersBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        sharedPreferences = requireContext().getSharedPreferences("PawParkPrefs", Context.MODE_PRIVATE);
        loadReminders();

        // Setup RecyclerView
        binding.rvReminders.setLayoutManager(new LinearLayoutManager(getContext()));
        adapter = new ReminderAdapter();
        binding.rvReminders.setAdapter(adapter);

        binding.btnSaveReminder.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                    saveReminder();
                } else {
                    requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
                }
            } else {
                saveReminder();
            }
        });
    }

    private void saveReminder() {
        int hour = binding.timePicker.getHour();
        int minute = binding.timePicker.getMinute();
        String note = binding.etNote.getText().toString().trim();
        if (note.isEmpty()) note = "זמן לטיול עם הכלב!";

        // Create a unique ID based on time
        int reminderId = hour * 60 + minute;

        // Add to our list
        ReminderItem newItem = new ReminderItem(hour, minute, note, reminderId);

        // Check if exists and remove old one
        for (int i = 0; i < reminderList.size(); i++) {
            if (reminderList.get(i).id == reminderId) {
                reminderList.remove(i);
                break;
            }
        }

        reminderList.add(newItem);
        saveToDisk();
        adapter.notifyDataSetChanged();

        // Set the actual alarm
        NotificationHelper.setReminder(requireContext(), hour, minute, note);

        Toast.makeText(getContext(), "התזכורת נשמרה!", Toast.LENGTH_SHORT).show();
    }

    private void deleteReminder(ReminderItem item, int position) {
        // 1. Cancel the system alarm
        NotificationHelper.cancelReminder(requireContext(), item.id);

        // 2. Remove from list and save
        reminderList.remove(position);
        saveToDisk();
        adapter.notifyItemRemoved(position);

        Toast.makeText(getContext(), "התזכורת בוטלה", Toast.LENGTH_SHORT).show();
    }

    private void saveToDisk() {
        SharedPreferences.Editor editor = sharedPreferences.edit();
        Gson gson = new Gson();
        String json = gson.toJson(reminderList);
        editor.putString("reminders_list", json);
        editor.apply();
    }

    private void loadReminders() {
        Gson gson = new Gson();
        String json = sharedPreferences.getString("reminders_list", null);
        Type type = new TypeToken<ArrayList<ReminderItem>>() {}.getType();
        reminderList = (json == null) ? new ArrayList<>() : gson.fromJson(json, type);
    }

    // Inner Adapter Class for Reminders List
    class ReminderAdapter extends RecyclerView.Adapter<ReminderAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(android.R.layout.simple_list_item_2, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            ReminderItem item = reminderList.get(position);
            String time = String.format("%02d:%02d", item.hour, item.minute);
            holder.text1.setText(time + " - " + item.note);
            holder.text2.setText("לחץ לחיצה ארוכה למחיקה");

            // Delete on Long Click
            holder.itemView.setOnLongClickListener(v -> {
                deleteReminder(item, position);
                return true;
            });
        }

        @Override
        public int getItemCount() {
            return reminderList.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView text1, text2;
            VH(View itemView) {
                super(itemView);
                text1 = itemView.findViewById(android.R.id.text1);
                text2 = itemView.findViewById(android.R.id.text2);
            }
        }
    }
}