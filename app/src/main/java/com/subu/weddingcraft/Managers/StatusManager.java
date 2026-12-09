package com.subu.weddingcraft.Managers;

import static com.subu.weddingcraft.Helper.Utils.parseEventDateTime;

import android.util.Log;

import com.subu.weddingcraft.models.TimelineEvent;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * StatusManager - Automatic Status Updates for Timeline Events
 * ═══════════════════════════════════════════════════════════════════════════
 * <p>
 * FEATURES:
 * ─────────
 * ✓ Auto-update status based on current time
 * ✓ Smart status detection (Upcoming/In Progress/Completed)
 * ✓ Batch status updates
 * ✓ Time-based logic
 * <p>
 * STATUS RULES:
 * ────────────
 * Upcoming:     Event is more than 1 hour in future
 * In Progress:  Event is within 1 hour before to 2 hours after start time
 * Completed:    Event ended more than 2 hours ago OR manually marked complete
 *
 * @author WeddingCraft Team
 * @version 1.0
 */
public class StatusManager {
    private static final String TAG = "StatusManager";

    // Status Constants
    public static final String STATUS_UPCOMING = "Upcoming";
    public static final String STATUS_IN_PROGRESS = "In Progress";
    public static final String STATUS_COMPLETED = "Completed";
    public static final String STATUS_CANCELLED = "Cancelled";
    // Time thresholds (in milliseconds)
    private static final long UPCOMING_THRESHOLD = TimeUnit.HOURS.toMillis(1);    // 1 hour before

    /**
     * Update status for all events in a list
     *
     * @param events List of events to update
     * @return Number of events with updated status
     */
    public static int updateAllEventStatuses(List<TimelineEvent> events) {
        int updatedCount = 0;

        for (TimelineEvent event : events) {
            if (updateEventStatus(event)) {
                updatedCount++;
            }
        }
        if (updatedCount > 0) {
            Log.i(TAG, "Updated status for " + updatedCount + " events");
        }
        return updatedCount;
    }


    /**
     * Update status for a single event based on current time
     *
     * @param event The event to update
     * @return true if status was changed
     */
    public static boolean updateEventStatus(TimelineEvent event) {
        // Don't auto-update if manually marked as completed or cancelled
        if (event.isCompleted() || STATUS_CANCELLED.equals(event.getStatus())) {
            return false;
        }
        try {
            long eventTimestamp = parseEventDateTime(event);
            long currentTime = System.currentTimeMillis();

            String newStatus = calculateStatus(eventTimestamp, currentTime, event);
            String oldStatus = event.getStatus();

            if (!newStatus.equals(oldStatus)) {
                if (newStatus.equals(STATUS_COMPLETED)){
                    event.setCompleted(true);
                }
                event.setStatus(newStatus);
                Log.i(TAG, "Status updated for '" + event.getTitle() +
                        "': " + oldStatus + " → " + newStatus);
                return true;
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to update status for event: " + event.getTitle(), e);
        }
        return false;
    }

    /**
     * Calculate status based on timestamps
     */
    private static String calculateStatus(long eventTimestamp, long currentTime, TimelineEvent event) {
        long timeDiff = eventTimestamp - currentTime;
        // Event is in the future
        if (timeDiff > UPCOMING_THRESHOLD) {
            return STATUS_UPCOMING;
        }
        // Event is starting soon or in progress
        else if (timeDiff > -event.getEventDuration()) {
            return STATUS_IN_PROGRESS;
        }
        // Event has ended
        else {
            return STATUS_COMPLETED;
        }
    }


    /**
     * Get time until event starts
     *
     * @return Time in milliseconds, negative if event has passed
     */
    public static long getTimeUntilEvent(TimelineEvent event) {
        try {
            long eventTimestamp = parseEventDateTime(event);
            return eventTimestamp - System.currentTimeMillis();
        } catch (Exception e) {
            return Long.MAX_VALUE;
        }
    }

    /**
     * Get human-readable time remaining string
     */
    public static String getTimeRemainingText(TimelineEvent event) {
        long timeRemaining = getTimeUntilEvent(event);

        if (timeRemaining < 0) {
            // Event has passed
            long timePassed = Math.abs(timeRemaining);

            if (timePassed < TimeUnit.HOURS.toMillis(2)) {
                long hours = TimeUnit.MILLISECONDS.toHours(timePassed);
                return "Started " + hours + "h ago";
            } else if (timePassed < TimeUnit.DAYS.toMillis(1)) {
                return "Earlier today";
            } else {
                long days = TimeUnit.MILLISECONDS.toDays(timePassed);
                return days + " day" + (days == 1 ? "" : "s") + " ago";
            }
        } else {
            // Event is upcoming
            if (timeRemaining < TimeUnit.HOURS.toMillis(1)) {
                long minutes = TimeUnit.MILLISECONDS.toMinutes(timeRemaining);
                return "In " + minutes + " min";
            } else if (timeRemaining < TimeUnit.DAYS.toMillis(1)) {
                long hours = TimeUnit.MILLISECONDS.toHours(timeRemaining);
                return "In " + hours + " hour" + (hours == 1 ? "" : "s");
            } else if (timeRemaining < TimeUnit.DAYS.toMillis(7)) {
                long days = TimeUnit.MILLISECONDS.toDays(timeRemaining);
                return "In " + days + " day" + (days == 1 ? "" : "s");
            } else if (timeRemaining < TimeUnit.DAYS.toMillis(30)) {
                long weeks = TimeUnit.MILLISECONDS.toDays(timeRemaining) / 7;
                return "In " + weeks + " week" + (weeks == 1 ? "" : "s");
            } else {
                long months = TimeUnit.MILLISECONDS.toDays(timeRemaining) / 30;
                return "In " + months + " month" + (months == 1 ? "" : "s");
            }
        }
    }

    /**
     * Check if event is happening today
     */
    public static boolean isToday(TimelineEvent event) {
        try {
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            Date eventDate = dateFormat.parse(event.getDate());

            if (eventDate == null) return false;

            Calendar eventCal = Calendar.getInstance();
            eventCal.setTime(eventDate);

            Calendar today = Calendar.getInstance();

            return eventCal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    eventCal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR);

        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Check if event is happening this week
     */
    public static boolean isThisWeek(TimelineEvent event) {
        try {
            long timeUntil = getTimeUntilEvent(event);
            return timeUntil > 0 && timeUntil < TimeUnit.DAYS.toMillis(7);
        } catch (Exception e) {
            return false;
        }
    }
}