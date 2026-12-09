package com.subu.weddingcraft.models;


import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Vendor entity for Room database
 */
@Entity(tableName = "vendors")
public class Vendor {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String name;
    public String category; // Photographer, Caterer, Decorator, Venue, DJ, etc.
    public String phone;
    public String email;
    public String address;
    public String website;
    public double quotedPrice;
    public double finalPrice;
    public String status; // Contacted, Booked, Confirmed, Cancelled
    public int rating; // 1-5 stars
    public String contractDate;
    public String serviceDate;
    public String paymentTerms;
    public String notes;
    public long createdAt;
    public long updatedAt;

    public Vendor() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.status = "Contacted";
        this.rating = 0;
    }

    public Vendor(String name, String category, String phone) {
        this();
        this.name = name;
        this.category = category;
        this.phone = phone;
    }

    public boolean isBooked() {
        return "Booked".equals(status) || "Confirmed".equals(status);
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

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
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

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getWebsite() {
        return website;
    }

    public void setWebsite(String website) {
        this.website = website;
    }

    public double getQuotedPrice() {
        return quotedPrice;
    }

    public void setQuotedPrice(double quotedPrice) {
        this.quotedPrice = quotedPrice;
        this.updatedAt = System.currentTimeMillis();
    }

    public double getFinalPrice() {
        return finalPrice;
    }

    public void setFinalPrice(double finalPrice) {
        this.finalPrice = finalPrice;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
        this.updatedAt = System.currentTimeMillis();
    }

    public int getRating() {
        return rating;
    }

    public void setRating(int rating) {
        this.rating = Math.max(0, Math.min(5, rating)); // Clamp 0-5
        this.updatedAt = System.currentTimeMillis();
    }

    public String getContractDate() {
        return contractDate;
    }

    public void setContractDate(String contractDate) {
        this.contractDate = contractDate;
    }

    public String getServiceDate() {
        return serviceDate;
    }

    public void setServiceDate(String serviceDate) {
        this.serviceDate = serviceDate;
    }

    public String getPaymentTerms() {
        return paymentTerms;
    }

    public void setPaymentTerms(String paymentTerms) {
        this.paymentTerms = paymentTerms;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}