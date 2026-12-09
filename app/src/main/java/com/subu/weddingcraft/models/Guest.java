package com.subu.weddingcraft.models;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Guest entity for Room database
 */
@Entity(tableName = "guests")
public class Guest {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;
    public String phone;
    public String email;
    public String category; // Family, Friends, Colleagues, VIP
    public String side; // Bride, Groom, Both
    public String rsvpStatus; // Pending, Confirmed, Declined
    public int guestCount; // Number of people (including +1s)
    public String dietaryRestrictions;
    public String notes;
    public long createdAt;
    public long updatedAt;

    public Guest() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.rsvpStatus = "Pending";
        this.guestCount = 1;
    }

    public Guest(String name, String phone, String category, String side) {
        this();
        this.name = name;
        this.phone = phone;
        this.category = category;
        this.side = side;
    }

    // Getters and setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getSide() {
        return side;
    }

    public void setSide(String side) {
        this.side = side;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getRsvpStatus() {
        return rsvpStatus;
    }

    public void setRsvpStatus(String rsvpStatus) {
        this.rsvpStatus = rsvpStatus;
        this.updatedAt = System.currentTimeMillis();
    }

    public int getGuestCount() {
        return guestCount;
    }

    public void setGuestCount(int guestCount) {
        this.guestCount = guestCount;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getDietaryRestrictions() {
        return dietaryRestrictions;
    }

    public void setDietaryRestrictions(String dietaryRestrictions) {
        this.dietaryRestrictions = dietaryRestrictions;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
        this.updatedAt = System.currentTimeMillis();
    }
}