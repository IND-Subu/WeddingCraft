package com.subu.weddingcraft.db;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.subu.weddingcraft.dao.BudgetDao;
import com.subu.weddingcraft.dao.GuestDao;
import com.subu.weddingcraft.dao.TimelineDao;
import com.subu.weddingcraft.dao.VendorDao;
import com.subu.weddingcraft.models.BudgetItem;
import com.subu.weddingcraft.models.Guest;
import com.subu.weddingcraft.models.TimelineEvent;
import com.subu.weddingcraft.models.Vendor;

/**
 * ═══════════════════════════════════════════════════════════════════════════
 * WeddingDatabase - Updated to Version 3
 * ═══════════════════════════════════════════════════════════════════════════
 * <p>
 * VERSION HISTORY:
 * ───────────────
 * v1: Initial database
 * v2: Added all tables
 * v3: Added calendar_event_id to timeline_events ← CURRENT
 * <p>
 * CHANGES IN v3:
 * ─────────────
 * + Added calendar integration support
 * + Migration 2→3 adds calendar_event_id column
 */
@Database(
        entities = {
                Guest.class,
                BudgetItem.class,
                Vendor.class,
                TimelineEvent.class
        },
        version = 7,  // ← UPDATED VERSION
        exportSchema = false
)
public abstract class WeddingDatabase extends RoomDatabase {

    private static WeddingDatabase instance;

    public static synchronized WeddingDatabase getInstance(Context context) {
        if (instance == null) {
            instance = Room.databaseBuilder(
                            context.getApplicationContext(),
                            WeddingDatabase.class,
                            "wedding_database"
                    )
                    .addMigrations(DatabaseMigrations.MIGRATION_6_7)  // ← ADD MIGRATION
                    .build();
        }
        return instance;
    }

    public abstract GuestDao guestDao();

    public abstract BudgetDao budgetDao();

    public abstract VendorDao vendorDao();

    public abstract TimelineDao timelineDao();
}