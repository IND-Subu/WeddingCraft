package com.subu.weddingcraft.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import com.subu.weddingcraft.models.BudgetItem;

import java.util.List;

@Dao
public interface BudgetDao {
    @Insert
    long insert(BudgetItem item);

    @Update
    void update(BudgetItem item);

    @Delete
    void delete(BudgetItem item);

    @Query("SELECT * FROM budget_items ORDER BY category, itemName ASC")
    List<BudgetItem> getAllBudgetItems();

    @Query("SELECT * FROM budget_items WHERE id = :itemId")
    BudgetItem getBudgetItemById(int itemId);

    @Query("SELECT * FROM budget_items WHERE category = :category ORDER BY itemName ASC")
    List<BudgetItem> getBudgetItemsByCategory(String category);

    @Query("SELECT * FROM budget_items WHERE status = :status ORDER BY category, itemName ASC")
    List<BudgetItem> getBudgetItemsByStatus(String status);

    @Query("SELECT SUM(estimatedCost) FROM budget_items")
    double getTotalEstimatedBudget();

    @Query("SELECT SUM(CASE WHEN actualCost > 0 THEN actualCost ELSE estimatedCost END) FROM budget_items")
    double getTotalActualBudget();

    @Query("SELECT SUM(paidAmount) FROM budget_items")
    double getTotalPaidAmount();

    @Query("SELECT COUNT(*) FROM budget_items")
    int getTotalItemCount();

    @Query("SELECT COUNT(*) FROM budget_items WHERE status = 'Paid'")
    int getPaidItemCount();

    @Query("DELETE FROM budget_items")
    void deleteAllBudgetItems();
}