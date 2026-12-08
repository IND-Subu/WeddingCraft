package com.subu.weddingcraft.models;


import androidx.room.Entity;
import androidx.room.PrimaryKey;

/**
 * Budget entity for Room database
 */
@Entity(tableName = "budget_items")
public class BudgetItem {
    @PrimaryKey(autoGenerate = true)
    public int id;

    public String category; // Venue, Catering, Photography, Decoration, etc.
    public String itemName;
    public double estimatedCost;
    public double actualCost;
    public double paidAmount;
    public String vendor;
    public String status; // Pending, Paid, Partial
    public String paymentMethod; // Cash, Card, UPI, Bank Transfer
    public String paymentDate;
    public String dueDate;
    public String notes;
    public long createdAt;
    public long updatedAt;

    public BudgetItem() {
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = System.currentTimeMillis();
        this.status = "Pending";
        this.paidAmount = 0;
        this.actualCost = 0;
    }

    public BudgetItem(String category, String itemName, double estimatedCost) {
        this();
        this.category = category;
        this.itemName = itemName;
        this.estimatedCost = estimatedCost;
    }

    public double getRemainingAmount() {
        return actualCost > 0 ? actualCost - paidAmount : estimatedCost - paidAmount;
    }

    public int getPaymentPercentage() {
        double total = actualCost > 0 ? actualCost : estimatedCost;
        if (total == 0) return 0;
        return (int) ((paidAmount / total) * 100);
    }

    // Getters and setters
    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
        this.updatedAt = System.currentTimeMillis();
    }

    public double getEstimatedCost() {
        return estimatedCost;
    }

    public void setEstimatedCost(double estimatedCost) {
        this.estimatedCost = estimatedCost;
        this.updatedAt = System.currentTimeMillis();
    }

    public double getActualCost() {
        return actualCost;
    }

    public void setActualCost(double actualCost) {
        this.actualCost = actualCost;
        this.updatedAt = System.currentTimeMillis();
    }

    public double getPaidAmount() {
        return paidAmount;
    }

    public void setPaidAmount(double paidAmount) {
        this.paidAmount = paidAmount;
        this.updatedAt = System.currentTimeMillis();
        updateStatus();
    }

    public String getVendor() {
        return vendor;
    }

    public void setVendor(String vendor) {
        this.vendor = vendor;
        this.updatedAt = System.currentTimeMillis();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
        this.updatedAt = System.currentTimeMillis();
    }

    private void updateStatus() {
        double total = actualCost > 0 ? actualCost : estimatedCost;
        if (paidAmount == 0) {
            status = "Pending";
        } else if (paidAmount >= total) {
            status = "Paid";
        } else {
            status = "Partial";
        }
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(String paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}