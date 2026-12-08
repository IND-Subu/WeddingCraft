package com.subu.weddingcraft.dao;


import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.subu.weddingcraft.models.Guest;

import java.util.List;

@Dao
public interface GuestDao {
    @Insert
    long insert(Guest guest);

    @Update
    void update(Guest guest);

    @Delete
    void delete(Guest guest);

    @Query("SELECT * FROM guests ORDER BY name ASC")
    List<Guest> getAllGuests();

    @Query("SELECT * FROM guests WHERE id = :guestId")
    Guest getGuestById(int guestId);

    @Query("SELECT * FROM guests WHERE category = :category ORDER BY name ASC")
    List<Guest> getGuestsByCategory(String category);

    @Query("SELECT * FROM guests WHERE side = :side ORDER BY name ASC")
    List<Guest> getGuestsBySide(String side);

    @Query("SELECT * FROM guests WHERE rsvpStatus = :status ORDER BY name ASC")
    List<Guest> getGuestsByRsvpStatus(String status);

    @Query("SELECT COUNT(*) FROM guests")
    int getTotalGuestCount();

    @Query("SELECT SUM(guestCount) FROM guests")
    int getTotalAttendeeCount();

    @Query("SELECT SUM(guestCount) FROM guests WHERE rsvpStatus = 'Confirmed'")
    int getConfirmedAttendeeCount();

    @Query("DELETE FROM guests")
    void deleteAllGuests();
}