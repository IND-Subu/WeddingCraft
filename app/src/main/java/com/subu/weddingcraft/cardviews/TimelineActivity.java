package com.subu.weddingcraft.cardviews;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.Helper.PermissionHelper;
import com.subu.weddingcraft.Managers.ReminderManager;
import com.subu.weddingcraft.Managers.StatusManager;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.adapters.TimelineAdapter;
import com.subu.weddingcraft.db.WeddingDatabase;
import com.subu.weddingcraft.models.TimelineEvent;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * TimelineActivity - SIMPLIFIED VERSION (App Notifications ONLY)
 * ═══════════════════════════════════════════════════════════════════════════
 * <p>
 * FEATURES:
 * ✅ In-app notifications (ReminderManager)
 * ✅ Auto status updates (StatusManager)
 * ✅ Event management
 * ✅ Countdown timer
 * <p>
 * REMOVED:
 * ❌ Calendar sync (Google Calendar, local calendar)
 * ❌ Calendar permissions
 * ❌ Calendar setup wizard
 */
public class TimelineActivity extends BaseActivity {
    private static final String TAG = "TimelineActivity";
    private static final long STATUS_UPDATE_INTERVAL = 60000; // 1 minute

    // UI Components
    private final List<TimelineEvent> eventList = new ArrayList<>();
    private RecyclerView recyclerView;
    private TimelineAdapter adapter;
    private TextView emptyView, daysText, hoursText, minutesText, secondsText, weddingDateText;
    private TabLayout tabLayout;
    private String currentFilter = "All";

    // Handlers
    private Handler countdownHandler;
    private Runnable countdownRunnable;
    private Handler statusUpdateHandler;
    private Runnable statusUpdateRunnable;
    private PermissionHelper permissionHelper;
    private ReminderManager reminderManager;


    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_timeline);

        // Setup toolbar
        setupToolbar(R.id.timelineToolBar, true);

        // Initialize views
        recyclerView = findViewById(R.id.timelineRecyclerView);
        emptyView = findViewById(R.id.emptyView);
        tabLayout = findViewById(R.id.tabLayout);
        FloatingActionButton fab = findViewById(R.id.fab);
        daysText = findViewById(R.id.daysText);
        hoursText = findViewById(R.id.hoursText);
        minutesText = findViewById(R.id.minutesText);
        secondsText = findViewById(R.id.secondsText);
        weddingDateText = findViewById(R.id.weddingDateText);
        CardView countdownCard = findViewById(R.id.countdownCard);

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new TimelineAdapter(this, eventList, this::onEventClick, this::onEventLongClick);
        recyclerView.setAdapter(adapter);

        // Initialize manager (ONLY ReminderManager)
        reminderManager = new ReminderManager(this);

        // Setup
        permissionHelper = new PermissionHelper(this, this);
        if (!permissionHelper.checkPermission(Manifest.permission.POST_NOTIFICATIONS)) {
            if (permissionHelper.isPermissionPermanentlyDenied(Manifest.permission.POST_NOTIFICATIONS)){
                  showPermissionDialog();
            } else permissionHelper.grantPermission(Manifest.permission.POST_NOTIFICATIONS);
        }
        setupAutoStatusUpdates();
        setupTabs();

        fab.setOnClickListener(v -> startActivity(new Intent(this, AddEditTimelineActivity.class)));
        countdownCard.setOnClickListener(v -> showSetWeddingDateDialog());

        setupCountdown();
        loadEvents();
    }

    // ═══════════════════════════════════════════════════════════════════════
    // STATUS UPDATES
    // ═══════════════════════════════════════════════════════════════════════
    private void setupAutoStatusUpdates() {
        statusUpdateHandler = new Handler();
        statusUpdateRunnable = new Runnable() {
            @Override
            public void run() {
                updateEventStatuses();
                statusUpdateHandler.postDelayed(this, STATUS_UPDATE_INTERVAL);
            }
        };
        statusUpdateHandler.post(statusUpdateRunnable);
    }

    private void updateEventStatuses() {
        Executors.newSingleThreadExecutor().execute(() -> {
            int updatedCount = StatusManager.updateAllEventStatuses(eventList);

            if (updatedCount > 0) {
                for (TimelineEvent event : eventList) {
                    WeddingDatabase.getInstance(this).timelineDao().update(event);
                }
                runOnUiThread(() -> adapter.notifyDataSetChanged());
            }
        });
    }

    // ═══════════════════════════════════════════════════════════════════════
    // EVENT ACTIONS
    // ═══════════════════════════════════════════════════════════════════════
    private void onEventClick(TimelineEvent event) {
        Intent intent = new Intent(this, AddEditTimelineActivity.class);
        intent.putExtra("eventId", event.getId());
        startActivity(intent);
    }
    private void onEventLongClick(TimelineEvent event) {
        new AlertDialog.Builder(this)
                .setTitle("Event Options")
                .setItems(new String[]{"Edit", "Delete", "Mark as Complete", "Set Reminder", "View Details"
                }, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            onEventClick(event);
                            break;
                        case 1:
                            deleteEvent(event);
                            break;
                        case 2:
                            toggleComplete(event);
                            break;
                        case 3:
                            showReminderDialog(event);
                            break;
                        case 4:
                            showEventDetails(event);
                            break;
                    }
                })
                .show();
    }

    // ═══════════════════════════════════════════════════════════════════════
    // REMINDER DIALOG (App Notifications ONLY)
    // ═══════════════════════════════════════════════════════════════════════
    private void showReminderDialog(TimelineEvent event) {
        Log.d(TAG, "=== SHOWING REMINDER DIALOG ===");

        String[] options = {
                "📱 1 day before",
                "📱 3 days before",
                "📱 1 week before",
                "📱 2 weeks before",
                "🗑️ Remove reminder"
        };

        new AlertDialog.Builder(this)
                .setTitle("Set Reminder: " + event.getTitle())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            setReminder(event, 1);
                            break;
                        case 1:
                            setReminder(event, 3);
                            break;
                        case 2:
                            setReminder(event, 7);
                            break;
                        case 3:
                            setReminder(event, 14);
                            break;
                        case 4:
                            removeReminder(event);
                            break;
                    }
                })
                .show();
    }

    private void deleteEvent(TimelineEvent event) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Event")
                .setMessage("Are you sure you want to delete this event?")
                .setPositiveButton("Delete", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        WeddingDatabase.getInstance(this).timelineDao().delete(event);
                        reminderManager.cancelAllReminders(event.getId());

                        runOnUiThread(() -> {
                            Toast.makeText(this, "Event deleted", Toast.LENGTH_SHORT).show();
                            loadEvents();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void toggleComplete(TimelineEvent event) {
        event.setCompleted(!event.isCompleted());

        Executors.newSingleThreadExecutor().execute(() -> {
            WeddingDatabase.getInstance(this).timelineDao().update(event);

            if (event.isCompleted()) {
                reminderManager.cancelAllReminders(event.getId());
            }

            runOnUiThread(() -> {
                Toast.makeText(this,
                        event.isCompleted() ? "Marked as complete" : "Marked as incomplete",
                        Toast.LENGTH_SHORT).show();
                loadEvents();
            });
        });
    }

    private void setReminder(TimelineEvent event, int daysBefore) {
        boolean success = reminderManager.scheduleReminder(event, daysBefore);

        if (success) {
            event.setHasReminder(true);
            event.setReminderTime(daysBefore + " days");

            Executors.newSingleThreadExecutor().execute(() -> {
                WeddingDatabase.getInstance(this).timelineDao().update(event);

                runOnUiThread(() -> {
                    String daysText = daysBefore == 1 ? "1 day" : daysBefore + " days";

                    new AlertDialog.Builder(this)
                            .setTitle("✅ Reminder Set")
                            .setMessage("You'll be notified " + daysText + " before:\n\n" +
                                    "📅 " + event.getTitle() + "\n" +
                                    "🗓️ " + event.getDate() +
                                    (event.getTime() != null && !event.getTime().isEmpty()
                                            ? " at " + event.getTime() : ""))
                            .setPositiveButton("OK", null)
                            .show();

                    loadEvents();
                });
            });
        } else {
            Toast.makeText(this, "❌ Failed to set reminder", Toast.LENGTH_SHORT).show();
        }
    }

    private void removeReminder(TimelineEvent event) {
        Log.d(TAG, "Removing reminder for: " + event.getTitle());

        reminderManager.cancelAllReminders(event.getId());

        event.setHasReminder(false);
        event.setReminderTime(null);

        Executors.newSingleThreadExecutor().execute(() -> {
            WeddingDatabase.getInstance(this).timelineDao().update(event);

            runOnUiThread(() -> {
                Toast.makeText(this, "✅ Reminder removed", Toast.LENGTH_SHORT).show();
                loadEvents();
            });
        });
    }

    // ═══════════════════════════════════════════════════════════════════════
    // TABS & FILTERING
    // ═══════════════════════════════════════════════════════════════════════
    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("All"));
        tabLayout.addTab(tabLayout.newTab().setText("Upcoming"));
        tabLayout.addTab(tabLayout.newTab().setText("Completed"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentFilter = tab.getText().toString();
                filterEvents();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void filterEvents() {
        List<TimelineEvent> filtered = new ArrayList<>();
        for (TimelineEvent event : eventList) {
            if ("All".equals(currentFilter) ||
                    ("Upcoming".equals(currentFilter) && !event.isCompleted()) ||
                    ("Completed".equals(currentFilter) && event.isCompleted())) {
                filtered.add(event);
            }
        }
        adapter.updateList(filtered);
        emptyView.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
    }


    private void showEventDetails(TimelineEvent event) {
        StringBuilder details = new StringBuilder();
        details.append("Title: ").append(event.getTitle()).append("\n\n");
        details.append("Date: ").append(event.getDate()).append("\n");

        if (event.getTime() != null && !event.getTime().isEmpty()) {
            details.append("Time: ").append(event.getTime()).append("\n");
        }

        details.append("Category: ").append(event.getCategory()).append("\n");
        details.append("Status: ").append(event.getStatus()).append("\n");

        if (event.getLocation() != null && !event.getLocation().isEmpty()) {
            details.append("Location: ").append(event.getLocation()).append("\n");
        }

        details.append("\nTime Remaining:\n");
        details.append(StatusManager.getTimeRemainingText(event)).append("\n");

        if (event.hasReminder()) {
            details.append("\nReminder: ").append(event.getReminderTime()).append(" before");
        } else {
            details.append("\nReminder: Not set");
        }

        if (event.getDescription() != null && !event.getDescription().isEmpty()) {
            details.append("\n\nDescription:\n").append(event.getDescription());
        }

        new AlertDialog.Builder(this)
                .setTitle("Event Details")
                .setMessage(details.toString())
                .setPositiveButton("OK", null)
                .setNeutralButton("Edit", (d, w) -> onEventClick(event))
                .show();
    }


    // ═══════════════════════════════════════════════════════════════════════
    // COUNTDOWN
    // ═══════════════════════════════════════════════════════════════════════
    @SuppressLint("SetTextI18n")
    private void setupCountdown() {
        SharedPreferences prefs = getSharedPreferences("wedding_prefs", MODE_PRIVATE);
        TextView timelineTitleText = findViewById(R.id.timelineTitleText);
        timelineTitleText.setText(prefs.getString("eventTitleType", "Marriage") + " day countdown");

        String weddingDate = prefs.getString("wedding_date", null);

        if (weddingDate != null) {
            weddingDateText.setText("Wedding Day: " + weddingDate);
            startCountdown(weddingDate);
        }
    }

    private void startCountdown(String weddingDate) {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        countdownHandler = new Handler();
        countdownRunnable = new Runnable() {
            @Override
            public void run() {
                try {
                    Date eventDate = sdf.parse(weddingDate);
                    if (eventDate != null) {
                        long diff = eventDate.getTime() - System.currentTimeMillis();
                        if (diff > 0) {
                            long days = TimeUnit.MILLISECONDS.toDays(diff);
                            long hours = TimeUnit.MILLISECONDS.toHours(diff) % 24;
                            long minutes = TimeUnit.MILLISECONDS.toMinutes(diff) % 60;
                            long seconds = TimeUnit.MILLISECONDS.toSeconds(diff) % 60;

                            daysText.setText(String.valueOf(days));
                            hoursText.setText(String.format(Locale.getDefault(), "%02d", hours));
                            minutesText.setText(String.format(Locale.getDefault(), "%02d", minutes));
                            secondsText.setText(String.format(Locale.getDefault(), "%02d", seconds));
                        }
                    }
                } catch (ParseException e) {
                    Log.e(TAG, "Error parsing wedding date", e);
                }
                countdownHandler.postDelayed(this, 1000);
            }
        };
        countdownHandler.post(countdownRunnable);
    }

    @SuppressLint("SetTextI18n")
    private void showSetWeddingDateDialog() {
        Calendar calendar = Calendar.getInstance();

        android.app.DatePickerDialog picker = new android.app.DatePickerDialog(this,
                (view, year, month, dayOfMonth) -> {
                    Calendar selected = Calendar.getInstance();
                    selected.set(year, month, dayOfMonth);

                    SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
                    String date = sdf.format(selected.getTime());

                    getSharedPreferences("wedding_prefs", MODE_PRIVATE)
                            .edit()
                            .putString("wedding_date", date)
                            .apply();

                    weddingDateText.setText("Wedding Day: " + date);

                    if (countdownHandler != null) {
                        countdownHandler.removeCallbacks(countdownRunnable);
                    }

                    startCountdown(date);
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );

        picker.show();
    }

    // ═══════════════════════════════════════════════════════════════════════
    // DATA LOADING
    // ═══════════════════════════════════════════════════════════════════════
    @SuppressLint("NotifyDataSetChanged")
    private void loadEvents() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<TimelineEvent> events = WeddingDatabase.getInstance(this).timelineDao().getAllEvents();
            runOnUiThread(() -> {
                eventList.clear();
                eventList.addAll(events);
                filterEvents();
            });
        });
    }

    // ═══════════════════════════════════════════════════════════════════════
    // LIFECYCLE
    // ═══════════════════════════════════════════════════════════════════════
    @Override
    protected void onResume() {
        super.onResume();
        loadEvents();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        if (countdownHandler != null) {
            countdownHandler.removeCallbacks(countdownRunnable);
        }

        if (statusUpdateHandler != null) {
            statusUpdateHandler.removeCallbacks(statusUpdateRunnable);
        }
    }

    // ═══════════════════════════════════════════════════════════════════════
    // PERMISSION HANDLING (Notification ONLY)
    // ═══════════════════════════════════════════════════════════════════════
    @RequiresApi(api = Build.VERSION_CODES.TIRAMISU)
    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PermissionHelper.REQUEST_SINGLE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "✅ Notification permission granted");
            } else {
                Log.e(TAG, "❌ Notification permission denied");
                if (permissionHelper.isPermissionPermanentlyDenied(Manifest.permission.POST_NOTIFICATIONS)) {
                    // Show permission dialog
                    showPermissionDialog();
                } else {
                    permissionHelper.grantPermission(Manifest.permission.POST_NOTIFICATIONS);
                }
            }
        }
    }

    private void showPermissionDialog() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Permission Required")
                .setMessage("This app needs permission to show notification.\n\n" + "Please grant 'NOTIFICATION' permission in the next screen.")
                .setPositiveButton("Grant Permission", (d, w) -> {
                    permissionHelper.openAppSettings();
                })
                .setNegativeButton("Later", null)
                .show();
    }


    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        return super.onOptionsItemSelected(item);
    }
}