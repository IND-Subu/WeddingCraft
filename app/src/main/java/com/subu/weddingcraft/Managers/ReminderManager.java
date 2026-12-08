package com.subu.weddingcraft.Managers;

import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;
import android.widget.Toast;

import androidx.core.app.NotificationCompat;

import com.subu.weddingcraft.Helper.Utils;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.cardviews.TimelineActivity;
import com.subu.weddingcraft.models.TimelineEvent;

import java.util.Date;
import java.util.concurrent.TimeUnit;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * ReminderManager - PLAY STORE COMPATIBLE VERSION
 * ═══════════════════════════════════════════════════════════════════════════
 * <p>
 * CHANGES:
 * ✅ Uses USE_EXACT_ALARM instead of SCHEDULE_EXACT_ALARM
 * ✅ No permission check needed (granted automatically)
 * ✅ Play Store approved
 */
public class ReminderManager {
    public static final int REMINDER_1_DAY = 1;
    public static final int REMINDER_3_DAYS = 3;
    public static final int REMINDER_1_WEEK = 7;
    public static final int REMINDER_2_WEEKS = 14;
    private static final String TAG = "ReminderManager";
    private static final String CHANNEL_ID = "wedding_timeline_reminders";
    private static final String CHANNEL_NAME = "Timeline Reminders";
    private static final String CHANNEL_DESC = "Notifications for upcoming wedding events";
    private static final String EXTRA_EVENT_ID = "event_id";
    private static final String EXTRA_EVENT_TITLE = "event_title";
    private static final String EXTRA_EVENT_DATE = "event_date";
    private static final String EXTRA_EVENT_TIME = "event_time";

    private final Context context;
    private final AlarmManager alarmManager;
    private final NotificationManager notificationManager;

    public ReminderManager(Context context) {
        this.context = context.getApplicationContext();
        this.alarmManager = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        this.notificationManager = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

        Log.d(TAG, "ReminderManager initialized");
        createNotificationChannel();
    }

    private void createNotificationChannel() {
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
        );
        channel.setDescription(CHANNEL_DESC);
        channel.enableVibration(true);
        channel.enableLights(true);

        notificationManager.createNotificationChannel(channel);
        Log.d(TAG, "✅ Notification channel created");
    }

    public boolean scheduleReminder(TimelineEvent event, int daysBefore) {
        Log.d(TAG, "=== SCHEDULING REMINDER ===");
        Log.d(TAG, "Event: " + event.getTitle());
        Log.d(TAG, "Days before: " + daysBefore);

        if (event.getDate() == null || event.getDate().isEmpty()) {
            Log.e(TAG, "❌ Cannot schedule reminder: event has no date");
            Toast.makeText(context, "Event has no date!", Toast.LENGTH_SHORT).show();
            return false;
        }

        try {
            long eventTimestamp = Utils.parseEventDateTime(event);
            long reminderTime = eventTimestamp - TimeUnit.DAYS.toMillis(daysBefore);
            long currentTime = System.currentTimeMillis();

            long daysUntil = (reminderTime - currentTime) / (1000 * 60 * 60 * 24);
            Toast.makeText(context,
                    "Reminder set for " + daysUntil + " days from now",
                    Toast.LENGTH_SHORT).show();


            Intent intent = new Intent(context, ReminderReceiver.class);
            intent.putExtra(EXTRA_EVENT_ID, event.getId());
            intent.putExtra(EXTRA_EVENT_TITLE, event.getTitle());
            intent.putExtra(EXTRA_EVENT_DATE, event.getDate());
            intent.putExtra(EXTRA_EVENT_TIME, event.getTime());

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    context,
                    getRequestCode(event.getId(), daysBefore),
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            // ✅ PLAY STORE FIX: Use setExactAndAllowWhileIdle without permission check
            // USE_EXACT_ALARM permission is granted automatically
            try {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        reminderTime,
                        pendingIntent
                );
                Log.d(TAG, "✅ Exact alarm scheduled using USE_EXACT_ALARM");
            } catch (SecurityException e) {
                Log.e(TAG, "❌ SecurityException scheduling alarm", e);
                Toast.makeText(context,
                        "Permission denied for alarms",
                        Toast.LENGTH_SHORT).show();
                return false;
            }

            Log.i(TAG, "✅ Reminder scheduled successfully!");
            Log.d(TAG, "Alarm will trigger at: " + new Date(reminderTime));

            return true;

        } catch (Exception e) {
            Log.e(TAG, "❌ Failed to schedule reminder", e);
            Toast.makeText(context,
                    "Failed to schedule reminder: " + e.getMessage(),
                    Toast.LENGTH_SHORT).show();
            return false;
        }
    }

    public void cancelReminder(int eventId, int daysBefore) {
        Log.d(TAG, "Canceling reminder for event ID: " + eventId);

        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                context,
                getRequestCode(eventId, daysBefore),
                intent,
                PendingIntent.FLAG_NO_CREATE | PendingIntent.FLAG_IMMUTABLE
        );

        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent);
            pendingIntent.cancel();
            Log.i(TAG, "✅ Reminder cancelled");
        } else {
            Log.w(TAG, "⚠️ No pending reminder found to cancel");
        }
    }

    public void cancelAllReminders(int eventId) {
        Log.d(TAG, "Canceling ALL reminders for event ID: " + eventId);

        int[] reminderOptions = {REMINDER_1_DAY, REMINDER_3_DAYS, REMINDER_1_WEEK, REMINDER_2_WEEKS};
        for (int daysBefore : reminderOptions) {
            cancelReminder(eventId, daysBefore);
        }
    }


    private int getRequestCode(int eventId, int daysBefore) {
        return eventId * 100 + daysBefore;
    }

    public static class ReminderReceiver extends BroadcastReceiver {
        @Override
        public void onReceive(Context context, Intent intent) {
            Log.d(TAG, "=== REMINDER TRIGGERED ===");

            int eventId = intent.getIntExtra(EXTRA_EVENT_ID, -1);
            String title = intent.getStringExtra(EXTRA_EVENT_TITLE);
            String date = intent.getStringExtra(EXTRA_EVENT_DATE);
            String time = intent.getStringExtra(EXTRA_EVENT_TIME);

            Log.d(TAG, "Event ID: " + eventId);
            Log.d(TAG, "Title: " + title);
            Log.d(TAG, "Date: " + date);
            Log.d(TAG, "Time: " + time);

            if (eventId == -1 || title == null) {
                Log.e(TAG, "❌ Invalid reminder data");
                return;
            }

            showNotification(context, eventId, title, date, time);
        }

        private void showNotification(Context context, int eventId,
                                      String title, String date, String time) {

            Log.d(TAG, "Showing notification for: " + title);

            Intent notificationIntent = new Intent(context, TimelineActivity.class);
            notificationIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            notificationIntent.putExtra("eventId", eventId);

            PendingIntent pendingIntent = PendingIntent.getActivity(
                    context,
                    eventId,
                    notificationIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            String contentText = "Event on " + date;
            if (time != null && !time.isEmpty()) {
                contentText += " at " + time;
            }

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notifications)
                    .setContentTitle("📅 " + title)
                    .setContentText(contentText)
                    .setStyle(new NotificationCompat.BigTextStyle()
                            .bigText(contentText + "\n\n🔔 Don't forget to prepare for this event!"))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_REMINDER)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .setVibrate(new long[]{0, 500, 250, 500});

            NotificationManager notificationManager =
                    (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);

            notificationManager.notify(eventId, builder.build());

            Log.i(TAG, "✅ Notification displayed successfully!");
        }
    }
}