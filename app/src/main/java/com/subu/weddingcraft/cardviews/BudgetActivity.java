package com.subu.weddingcraft.cardviews;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.db.WeddingDatabase;
import com.subu.weddingcraft.adapters.BudgetAdapter;
import com.subu.weddingcraft.models.BudgetItem;

import java.text.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class BudgetActivity extends BaseActivity {
    private RecyclerView recyclerView;
    private BudgetAdapter adapter;
    private final List<BudgetItem> budgetList = new ArrayList<>();
    private TextView emptyView, totalBudgetText, totalPaidText, remainingText, progressPercentText;
    private LinearProgressIndicator progressBar;
    private NumberFormat currencyFormat;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_budget);

        currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "IN"));

        Toolbar toolbar = findViewById(R.id.budgetToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Budget");
        }

        recyclerView = findViewById(R.id.budgetRecyclerView);
        emptyView = findViewById(R.id.emptyView);
        totalBudgetText = findViewById(R.id.totalBudgetText);
        totalPaidText = findViewById(R.id.totalPaidText);
        remainingText = findViewById(R.id.remainingText);
        progressBar = findViewById(R.id.budgetProgressBar);
        progressPercentText = findViewById(R.id.progressPercentText);
        FloatingActionButton fab = findViewById(R.id.fab);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BudgetAdapter(this, budgetList, this::onItemClick, this::onItemLongClick);
        recyclerView.setAdapter(adapter);

        fab.setOnClickListener(v -> startActivity(new Intent(this, AddEditBudgetActivity.class)));
        loadBudgetItems();
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    private void loadBudgetItems() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<BudgetItem> items = WeddingDatabase.getInstance(this).budgetDao().getAllBudgetItems();
            double totalBudget = WeddingDatabase.getInstance(this).budgetDao().getTotalActualBudget();
            double totalPaid = WeddingDatabase.getInstance(this).budgetDao().getTotalPaidAmount();

            runOnUiThread(() -> {
                budgetList.clear();
                budgetList.addAll(items);
                adapter.notifyDataSetChanged();

                emptyView.setVisibility(budgetList.isEmpty() ? View.VISIBLE : View.GONE);
                recyclerView.setVisibility(budgetList.isEmpty() ? View.GONE : View.VISIBLE);

                totalBudgetText.setText(currencyFormat.format(totalBudget));
                totalPaidText.setText(currencyFormat.format(totalPaid));
                remainingText.setText(currencyFormat.format(totalBudget - totalPaid));

                int progress = totalBudget > 0 ? (int) ((totalPaid / totalBudget) * 100) : 0;
                progressBar.setProgress(progress);
                progressPercentText.setText(progress + "% Paid");
            });
        });
    }

    private void onItemClick(BudgetItem item) {
//        Intent intent = new Intent(this, AddEditBudgetActivity.class);
//        intent.putExtra("budgetItemId", item.getId());
//        startActivity(intent);
        // TODO: Implement detailed item budget on click
    }

    private void onItemLongClick(BudgetItem item) {
        new AlertDialog.Builder(this)
                .setItems(new String[]{"Edit", "Delete", "Mark as Paid"}, (d, w) -> {
                    if (w == 0) onItemClick(item);
                    else if (w == 1) confirmDelete(item);
                    else markAsPaid(item);
                }).show();
    }

    private void confirmDelete(BudgetItem item) {
        new AlertDialog.Builder(this)
                .setMessage("Delete " + item.getItemName() + "?")
                .setPositiveButton("Delete", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        WeddingDatabase.getInstance(this).budgetDao().delete(item);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                            loadBudgetItems();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void markAsPaid(BudgetItem item) {
        item.setPaidAmount(item.getActualCost() > 0 ? item.getActualCost() : item.getEstimatedCost());
        Executors.newSingleThreadExecutor().execute(() -> {
            WeddingDatabase.getInstance(this).budgetDao().update(item);
            runOnUiThread(() -> { Toast.makeText(this, "Marked as paid", Toast.LENGTH_SHORT).show(); loadBudgetItems(); });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBudgetItems();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu){
        getMenuInflater().inflate(R.menu.budget_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) finish();
        return super.onOptionsItemSelected(item);
    }
}