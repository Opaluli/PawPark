package com.pawpark.app.helpers;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;

import com.pawpark.app.R;
import com.pawpark.app.activities.MainActivity;

import java.util.Calendar;

/**
 * NotificationHelper manages reminder notifications for the PawPark app.
 * It handles scheduling, canceling, and displaying notifications using AlarmManager.
 * This class acts as a BroadcastReceiver to receive alarm triggers and display notifications.
 */
public class NotificationHelper extends BroadcastReceiver {

    // Logging
    private static final String TAG = "NotificationHelper";

    // Notification configuration
    public static final String CHANNEL_ID = "pawpark_reminders";
    private static final String CHANNEL_NAME = "Walk Reminders";
    private static final String CHANNEL_DESCRIPTION = "Notifications for dog walk reminders";

    // Intent extras
    private static final String EXTRA_MESSAGE = "message";
    private static final String EXTRA_REMINDER_ID = "reminder_id";

    // Notification configuration
    private static final String NOTIFICATION_TITLE = "PawPark Walk Reminder";
    private static final int DEFAULT_NOTIFICATION_ID = 1000;

    // Time constants
    private static final int MINUTES_PER_HOUR = 60;

    /**
     * Called when the alarm is triggered.
     * Displays the reminder notification to the user.
     *
     * @param context The context in which the receiver is running
     * @param intent  The intent containing the notification message
     */
    @Override
    public void onReceive(Context context, Intent intent) {
        if (context == null || intent == null) {
            Log.e(TAG, "Received null context or intent");
            return;
        }

        String message = intent.getStringExtra(EXTRA_MESSAGE);
        int reminderId = intent.getIntExtra(EXTRA_REMINDER_ID, DEFAULT_NOTIFICATION_ID);

        if (message == null || message.isEmpty()) {
            Log.w(TAG, "Received empty message for reminder");
            message = "Time for a walk!";
        }

        Log.d(TAG, "Alarm triggered for reminder ID: " + reminderId);
        displayNotification(context, message, reminderId);

        // Reschedule for the next day to make it a daily reminder
        rescheduleForNextDay(context, intent, reminderId);
    }

    /**
     * Reschedules the reminder for the same time on the next day.
     *
     * @param context    The application context
     * @param intent     The original intent
     * @param reminderId The reminder ID
     */
    private void rescheduleForNextDay(Context context, Intent intent, int reminderId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        // Calculate same time tomorrow
        Calendar calendar = Calendar.getInstance();
        calendar.add(Calendar.DAY_OF_MONTH, 1);

        // Keep the original hour and minute (derived from reminderId)
        int hour = reminderId / MINUTES_PER_HOUR;
        int minute = reminderId % MINUTES_PER_HOUR;
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        long triggerTime = calendar.getTimeInMillis();

        // Create new PendingIntent (reusing the same ID)
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context, reminderId, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        scheduleAlarm(alarmManager, triggerTime, pendingIntent, reminderId);
    }

    /**
     * Schedules a reminder notification at the specified time.
     * If the time has already passed today, the reminder is scheduled for tomorrow.
     *
     * @param context The application context
     * @param hour    The hour (0-23) when the reminder should trigger
     * @param minute  The minute (0-59) when the reminder should trigger
     * @param message The message to display in the notification
     * @return true if the reminder was scheduled successfully, false otherwise
     */
    public static boolean scheduleReminder(@NonNull Context context, int hour, int minute,
                                           @NonNull String message) {
        // Validate input
        if (!isValidTime(hour, minute)) {
            Log.e(TAG, "Invalid time provided: " + hour + ":" + minute);
            return false;
        }

        if (message.isEmpty()) {
            Log.e(TAG, "Empty message provided");
            return false;
        }

        // Get AlarmManager
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager is null");
            return false;
        }

        // Generate unique reminder ID
        int reminderId = generateReminderId(hour, minute);

        // Create the PendingIntent
        PendingIntent pendingIntent = createReminderPendingIntent(context, reminderId, message);
        if (pendingIntent == null) {
            Log.e(TAG, "Failed to create PendingIntent");
            return false;
        }

        // Calculate the target time
        long triggerTimeMillis = calculateTriggerTime(hour, minute);

        // Schedule the alarm
        return scheduleAlarm(alarmManager, triggerTimeMillis, pendingIntent, reminderId);
    }

    /**
     * Cancels a previously scheduled reminder.
     *
     * @param context  The application context
     * @param hour     The hour of the reminder to cancel
     * @param minute   The minute of the reminder to cancel
     * @return true if the reminder was canceled successfully, false otherwise
     */
    public static boolean cancelReminder(@NonNull Context context, int hour, int minute) {
        int reminderId = generateReminderId(hour, minute);
        return cancelReminderById(context, reminderId);
    }

    /**
     * Cancels a reminder by its ID.
     *
     * @param context    The application context
     * @param reminderId The unique ID of the reminder to cancel
     * @return true if the reminder was canceled successfully, false otherwise
     */
    public static boolean cancelReminderById(@NonNull Context context, int reminderId) {
        AlarmManager alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) {
            Log.e(TAG, "AlarmManager is null");
            return false;
        }

        PendingIntent pendingIntent = createReminderPendingIntent(context, reminderId, "");
        if (pendingIntent == null) {
            Log.e(TAG, "Failed to create PendingIntent for cancellation");
            return false;
        }

        try {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
            Log.d(TAG, "Reminder " + reminderId + " canceled successfully");
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to cancel reminder " + reminderId, e);
            return false;
        }
    }

    /**
     * Creates the notification channel required for Android O and above.
     * This method should be called once when the app starts.
     *
     * @param context The application context
     */
    public static void createNotificationChannel(@NonNull Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager notificationManager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            if (notificationManager == null) {
                Log.e(TAG, "NotificationManager is null");
                return;
            }

            // Check if channel already exists
            NotificationChannel existingChannel = notificationManager.getNotificationChannel(CHANNEL_ID);
            if (existingChannel != null) {
                return;
            }

            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH
            );

            channel.setDescription(CHANNEL_DESCRIPTION);
            channel.enableVibration(true);
            channel.enableLights(true);

            notificationManager.createNotificationChannel(channel);
            Log.d(TAG, "Notification channel created");
        }
    }

    /**
     * Validates the provided hour and minute values.
     *
     * @param hour   The hour (0-23)
     * @param minute The minute (0-59)
     * @return true if the time is valid, false otherwise
     */
    private static boolean isValidTime(int hour, int minute) {
        return hour >= 0 && hour < 24 && minute >= 0 && minute < 60;
    }

    /**
     * Generates a unique reminder ID based on hour and minute.
     *
     * @param hour   The hour
     * @param minute The minute
     * @return A unique reminder ID
     */
    private static int generateReminderId(int hour, int minute) {
        return hour * MINUTES_PER_HOUR + minute;
    }

    /**
     * Creates a PendingIntent for the reminder.
     *
     * @param context    The application context
     * @param reminderId The unique reminder ID
     * @param message    The notification message
     * @return The PendingIntent, or null if creation failed
     */
    @Nullable
    private static PendingIntent createReminderPendingIntent(@NonNull Context context,
                                                             int reminderId,
                                                             @NonNull String message) {
        try {
            Intent intent = new Intent(context, NotificationHelper.class);
            intent.putExtra(EXTRA_MESSAGE, message);
            intent.putExtra(EXTRA_REMINDER_ID, reminderId);

            int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

            return PendingIntent.getBroadcast(context, reminderId, intent, flags);
        } catch (Exception e) {
            Log.e(TAG, "Failed to create PendingIntent", e);
            return null;
        }
    }

    /**
     * Calculates the trigger time in milliseconds for the reminder.
     *
     * @param hour   The target hour
     * @param minute The target minute
     * @return The trigger time in milliseconds since epoch
     */
    private static long calculateTriggerTime(int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        long triggerTime = calendar.getTimeInMillis();
        long currentTime = System.currentTimeMillis();

        if (triggerTime <= currentTime) {
            calendar.add(Calendar.DAY_OF_MONTH, 1);
            triggerTime = calendar.getTimeInMillis();
        }

        return triggerTime;
    }

    /**
     * Schedules an alarm using AlarmManager.
     *
     * @param alarmManager  The AlarmManager instance
     * @param triggerTime   The time when the alarm should trigger
     * @param pendingIntent The PendingIntent to trigger
     * @param reminderId    The reminder ID for logging
     * @return true if scheduled successfully, false otherwise
     */
    private static boolean scheduleAlarm(@NonNull AlarmManager alarmManager,
                                         long triggerTime,
                                         @NonNull PendingIntent pendingIntent,
                                         int reminderId) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
                } else {
                    // Fallback for Android 14+ if user hasn't granted exact alarm permission
                    alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            }
            Log.d(TAG, "Alarm scheduled/rescheduled for reminder " + reminderId);
            return true;
        } catch (SecurityException se) {
            Log.e(TAG, "SecurityException: Exact alarm permission not granted", se);
            // Fallback to inexact
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent);
            return true;
        } catch (Exception e) {
            Log.e(TAG, "Failed to schedule alarm", e);
            return false;
        }
    }

    /**
     * Displays a notification to the user.
     *
     * @param context        The application context
     * @param message        The message to display
     * @param notificationId The unique notification ID
     */
    private void displayNotification(@NonNull Context context, @NonNull String message,
                                     int notificationId) {
        // Check for notification permission on Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (androidx.core.content.ContextCompat.checkSelfPermission(context,
                    android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                Log.w(TAG, "Cannot display notification: permission not granted");
                return;
            }
        }

        NotificationManager notificationManager =
                (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        if (notificationManager == null) {
            Log.e(TAG, "NotificationManager is null");
            return;
        }

        createNotificationChannel(context);

        Intent intent = new Intent(context, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, notificationId, intent, PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher_round)
                .setContentTitle(NOTIFICATION_TITLE)
                .setContentText(message)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(message))
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC);

        try {
            notificationManager.notify(notificationId, builder.build());
            Log.d(TAG, "Notification displayed successfully");
        } catch (Exception e) {
            Log.e(TAG, "Failed to display notification", e);
        }
    }
}
