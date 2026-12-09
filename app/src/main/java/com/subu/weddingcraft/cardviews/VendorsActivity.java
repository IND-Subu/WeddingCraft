package com.subu.weddingcraft.cardviews;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.net.Uri;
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
import com.google.android.material.tabs.TabLayout;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.db.WeddingDatabase;
import com.subu.weddingcraft.adapters.VendorAdapter;
import com.subu.weddingcraft.models.Vendor;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class VendorsActivity extends BaseActivity {
    private final List<Vendor> vendorList = new ArrayList<>();
    private RecyclerView recyclerView;
    private VendorAdapter adapter;
    private TextView emptyView, statsView;
    private TabLayout tabLayout;
    private String currentFilter = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_vendors);

        Toolbar toolbar = findViewById(R.id.vendorsToolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Vendors");
        }

        recyclerView = findViewById(R.id.vendorRecyclerView);
        emptyView = findViewById(R.id.emptyView);
        statsView = findViewById(R.id.vendorStatsView);
        tabLayout = findViewById(R.id.tabLayout);
        FloatingActionButton fab = findViewById(R.id.fab);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new VendorAdapter(this, vendorList, this::onVendorClick, this::onVendorLongClick);
        recyclerView.setAdapter(adapter);

        setupTabs();
        fab.setOnClickListener(v -> startActivity(new Intent(this, AddEditVendorActivity.class)));
        loadVendors();
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("All"));
        tabLayout.addTab(tabLayout.newTab().setText("Booked"));
        tabLayout.addTab(tabLayout.newTab().setText("Contacted"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentFilter = tab.getText().toString();
                filterVendors();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
    }

    @SuppressLint({"NotifyDataSetChanged", "SetTextI18n"})
    private void loadVendors() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Vendor> vendors = WeddingDatabase.getInstance(this).vendorDao().getAllVendors();
            int bookedCount = WeddingDatabase.getInstance(this).vendorDao().getBookedVendorCount();

            runOnUiThread(() -> {
                vendorList.clear();
                vendorList.addAll(vendors);
                filterVendors();
                statsView.setText(vendors.size() + " Vendors • " + bookedCount + " Booked");
            });
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void filterVendors() {
        List<Vendor> filtered = new ArrayList<>();
        for (Vendor vendor : vendorList) {
            if ("All".equals(currentFilter) ||
                    ("Booked".equals(currentFilter) && vendor.isBooked()) ||
                    currentFilter.equals(vendor.getStatus())) {
                filtered.add(vendor);
            }
        }
        adapter.updateList(filtered);
        emptyView.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
        recyclerView.setVisibility(filtered.isEmpty() ? View.GONE : View.VISIBLE);
    }

    private void onVendorClick(Vendor vendor) {
//        Intent intent = new Intent(this, AddEditVendorActivity.class);
//        intent.putExtra("vendorId", vendor.getId());
//        startActivity(intent);
        // TODO: Implement Detailed vendor Activity
        Toast.makeText(this, "Implement Vendor Details Activity", Toast.LENGTH_SHORT).show();
    }

    private void onVendorLongClick(Vendor vendor) {
        new AlertDialog.Builder(this)
                .setTitle(vendor.getName())
                .setItems(new String[]{"Edit", "Call", "Email", "Delete", "Mark as Booked"}, (d, w) -> {
                    switch (w) {
                        case 0:
                            onVendorClick(vendor);
                            break;
                        case 1:
                            callVendor(vendor);
                            break;
                        case 2:
                            emailVendor(vendor);
                            break;
                        case 3:
                            confirmDelete(vendor);
                            break;
                        case 4:
                            markAsBooked(vendor);
                            break;
                    }
                }).show();
    }

    private void callVendor(Vendor vendor) {
        if (vendor.getPhone() != null) {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + vendor.getPhone()));
            startActivity(intent);
        }
    }

    private void emailVendor(Vendor vendor) {
        if (vendor.getEmail() != null) {
            Intent intent = new Intent(Intent.ACTION_SENDTO);
            intent.setData(Uri.parse("mailto:" + vendor.getEmail()));
            startActivity(intent);
        }
    }

    private void confirmDelete(Vendor vendor) {
        new AlertDialog.Builder(this)
                .setMessage("Delete " + vendor.getName() + "?")
                .setPositiveButton("Delete", (d, w) -> {
                    Executors.newSingleThreadExecutor().execute(() -> {
                        WeddingDatabase.getInstance(this).vendorDao().delete(vendor);
                        runOnUiThread(() -> {
                            Toast.makeText(this, "Deleted", Toast.LENGTH_SHORT).show();
                            loadVendors();
                        });
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void markAsBooked(Vendor vendor) {
        vendor.setStatus("Booked");
        Executors.newSingleThreadExecutor().execute(() -> {
            WeddingDatabase.getInstance(this).vendorDao().update(vendor);
            runOnUiThread(() -> {
                Toast.makeText(this, "Marked as booked", Toast.LENGTH_SHORT).show();
                loadVendors();
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadVendors();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.vendors_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) finish();
        if (item.getItemId() == R.id.action_search)
            Toast.makeText(this, "Search clicked", Toast.LENGTH_SHORT).show();
        return super.onOptionsItemSelected(item);
    }
}