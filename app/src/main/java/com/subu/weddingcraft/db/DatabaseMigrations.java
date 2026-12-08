package com.subu.weddingcraft.db;

import androidx.annotation.NonNull;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * Database Migrations - COMPLETE FIX
 * ═══════════════════════════════════════════════════════════════════════════
 * <p>
 * MIGRATION_2_3: Renames columns from camelCase to snake_case + adds calendar_event_id
 */
public class DatabaseMigrations {

    /**
     * Migration from version 2 to version 3
     * <p>
     * CHANGES:
     * 1. Rename columns from camelCase to snake_case
     * 2. Add calendar_event_id column
     * <p>
     * OLD COLUMNS → NEW COLUMNS:
     * - assignedTo → assigned_to
     * - createdAt → created_at
     * - updatedAt → updated_at
     * - eventTimestamp → event_timestamp
     * - hasReminder → has_reminder
     * - isCompleted → is_completed
     * - reminderTime → reminder_time
     */
    public static final Migration MIGRATION_6_7 = new Migration(5, 7) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase database) {

            // Create new table WITHOUT is_cancelled
            database.execSQL(
                    "CREATE TABLE timeline_events_new (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "title TEXT, " +
                            "description TEXT, " +
                            "date TEXT, " +
                            "time TEXT, " +
                            "event_duration INTEGER NOT NULL DEFAULT 2, "+
                            "category TEXT, " +
                            "location TEXT, " +
                            "status TEXT, " +
                            "is_completed INTEGER NOT NULL, " +
                            "has_reminder INTEGER NOT NULL, " +
                            "reminder_time TEXT, " +
                            "assigned_to TEXT, " +
                            "notes TEXT, " +
                            "priority INTEGER NOT NULL, " +
                            "event_timestamp INTEGER NOT NULL, " +
                            "created_at INTEGER NOT NULL, " +
                            "updated_at INTEGER NOT NULL, " +
                            "calendar_event_id INTEGER NOT NULL DEFAULT 0" +
                            ")"
            );

            database.execSQL(
                    "INSERT INTO timeline_events_new (" +
                            "id, title, description, date, time, category, location, status, " +
                            "is_completed, has_reminder, reminder_time, assigned_to, notes, priority, " +
                            "event_timestamp, created_at, updated_at, calendar_event_id" +
                            ") " +
                            "SELECT " +
                            "id, title, description, date, time, category, location, status, " +
                            "is_completed, has_reminder, reminder_time, assigned_to, notes, priority, " +
                            "event_timestamp, created_at, updated_at, calendar_event_id " +
                            "FROM timeline_events"
            );

            database.execSQL("DROP TABLE timeline_events");

            database.execSQL("ALTER TABLE timeline_events_new RENAME TO timeline_events");
        }
    };
}