package com.subu.weddingcraft.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.subu.weddingcraft.models.Vendor;

import java.util.List;

@Dao
public interface VendorDao {
    @Insert
    long insert(Vendor vendor);

    @Update
    void update(Vendor vendor);

    @Delete
    void delete(Vendor vendor);

    @Query("SELECT * FROM vendors ORDER BY category, name ASC")
    List<Vendor> getAllVendors();

    @Query("SELECT * FROM vendors WHERE id = :vendorId")
    Vendor getVendorById(int vendorId);

    @Query("SELECT * FROM vendors WHERE category = :category ORDER BY name ASC")
    List<Vendor> getVendorsByCategory(String category);

    @Query("SELECT * FROM vendors WHERE status = :status ORDER BY category, name ASC")
    List<Vendor> getVendorsByStatus(String status);

    @Query("SELECT * FROM vendors WHERE status IN ('Booked', 'Confirmed') ORDER BY category, name ASC")
    List<Vendor> getBookedVendors();

    @Query("SELECT COUNT(*) FROM vendors")
    int getTotalVendorCount();

    @Query("SELECT COUNT(*) FROM vendors WHERE status IN ('Booked', 'Confirmed')")
    int getBookedVendorCount();

    @Query("SELECT SUM(CASE WHEN finalPrice > 0 THEN finalPrice ELSE quotedPrice END) FROM vendors WHERE status IN ('Booked', 'Confirmed')")
    double getTotalVendorCost();

    @Query("DELETE FROM vendors")
    void deleteAllVendors();
}