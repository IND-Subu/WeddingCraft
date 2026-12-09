package com.subu.weddingcraft.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.subu.weddingcraft.models.TimelineEvent;

import java.util.List;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * TimelineDao - CORRECTED VERSION
 * ═══════════════════════════════════════════════════════════════════════════
 *
 * All queries now use event_timestamp (snake_case) consistently
 */
@Dao
public interface TimelineDao {

    @Insert
    long insert(TimelineEvent event);

    @Update
    void update(TimelineEvent event);

    @Delete
    void delete(TimelineEvent event);

    // ✅ FIXED: All queries use event_timestamp (not eventTimestamp)

    @Query("SELECT * FROM timeline_events ORDER BY event_timestamp ASC")
    List<TimelineEvent> getAllEvents();

    @Query("SELECT * FROM timeline_events WHERE id = :id")
    TimelineEvent getEventById(int id);

    @Query("SELECT * FROM timeline_events WHERE category = :category ORDER BY event_timestamp ASC")
    List<TimelineEvent> getEventsByCategory(String category);

    @Query("SELECT * FROM timeline_events WHERE status = :status ORDER BY event_timestamp ASC")
    List<TimelineEvent> getEventsByStatus(String status);

    @Query("SELECT * FROM timeline_events WHERE is_completed = 0 ORDER BY event_timestamp ASC")
    List<TimelineEvent> getUpcomingEvents();

    @Query("SELECT * FROM timeline_events WHERE is_completed = 1 ORDER BY event_timestamp DESC")
    List<TimelineEvent> getCompletedEvents();

    @Query("SELECT * FROM timeline_events WHERE event_timestamp BETWEEN :startTime AND :endTime ORDER BY event_timestamp ASC")
    List<TimelineEvent> getEventsBetweenDates(long startTime, long endTime);

    @Query("SELECT * FROM timeline_events WHERE has_reminder = 1 ORDER BY event_timestamp ASC")
    List<TimelineEvent> getEventsWithReminders();

    @Query("SELECT * FROM timeline_events WHERE calendar_event_id > 0 ORDER BY event_timestamp ASC")
    List<TimelineEvent> getCalendarSyncedEvents();

    @Query("SELECT COUNT(*) FROM timeline_events")
    int getTotalEventCount();

    @Query("SELECT COUNT(*) FROM timeline_events WHERE is_completed = 0")
    int getPendingEventCount();

    @Query("SELECT COUNT(*) FROM timeline_events WHERE is_completed = 1")
    int getCompletedEventCount();

    @Query("SELECT COUNT(*) FROM timeline_events WHERE category = :category")
    int getEventCountByCategory(String category);

    @Query("SELECT COUNT(*) FROM timeline_events WHERE status = :status")
    int getEventCountByStatus(String status);

    @Query("DELETE FROM timeline_events")
    void deleteAllEvents();

    @Query("DELETE FROM timeline_events WHERE is_completed = 1")
    void deleteCompletedEvents();

    @Query("DELETE FROM timeline_events WHERE category = :category")
    void deleteEventsByCategory(String category);
}