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
import com.google.android.material.tabs.TabLayout;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.db.WeddingDatabase;
import com.subu.weddingcraft.adapters.GuestAdapter;
import com.subu.weddingcraft.models.Guest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Guest List Activity - Manage wedding guests
 */
public class GuestListActivity extends BaseActivity {
    private static final String TAG = "GuestListActivity";

    private RecyclerView recyclerView;
    private GuestAdapter adapter;
    private final List<Guest> guestList = new ArrayList<>();
    private TextView emptyView;
    private TextView statsView;
    private TabLayout tabLayout;
    private String currentFilter = "All";

    /*
    implement guest details card on click
    implement long press edit
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_guest_list);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.guestListToolBar);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Guest List");
        }

        // Initialize views
        recyclerView = findViewById(R.id.guestRecyclerView);
        emptyView = findViewById(R.id.emptyView);
        statsView = findViewById(R.id.statsView);
        tabLayout = findViewById(R.id.tabLayout);
        FloatingActionButton fab = findViewById(R.id.fab);

        // Setup RecyclerView
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new GuestAdapter(this, guestList, this::onGuestClick, this::onGuestLongClick);
        recyclerView.setAdapter(adapter);

        // Setup tabs
        setupTabs();

        // FAB click listener
        fab.setOnClickListener(v -> showAddGuestDialog());

        // Load guests
        loadGuests();
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("All"));
        tabLayout.addTab(tabLayout.newTab().setText("Confirmed"));
        tabLayout.addTab(tabLayout.newTab().setText("Pending"));
        tabLayout.addTab(tabLayout.newTab().setText("Declined"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentFilter = tab.getText().toString();
                filterGuests();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {}

            @Override
            public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void loadGuests() {
        Executors.newSingleThreadExecutor().execute(() -> {
            List<Guest> guests = WeddingDatabase.getInstance(this).guestDao().getAllGuests();
            runOnUiThread(() -> {
                guestList.clear();
                guestList.addAll(guests);
                filterGuests();
                updateStats();
            });
        });
    }

    @SuppressLint("NotifyDataSetChanged")
    private void filterGuests() {
        List<Guest> filtered = new ArrayList<>();

        for (Guest guest : guestList) {
            if ("All".equals(currentFilter) || currentFilter.equals(guest.getRsvpStatus())) {
                filtered.add(guest);
            }
        }

        adapter.updateList(filtered);

        if (filtered.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            emptyView.setText("No " + currentFilter.toLowerCase() + " guests");
        } else {
            emptyView.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
        }
    }

    @SuppressLint("SetTextI18n")
    private void updateStats() {
        Executors.newSingleThreadExecutor().execute(() -> {
            int totalGuests = WeddingDatabase.getInstance(this).guestDao().getTotalGuestCount();
            int totalAttendees = WeddingDatabase.getInstance(this).guestDao().getTotalAttendeeCount();
            int confirmedAttendees = WeddingDatabase.getInstance(this).guestDao().getConfirmedAttendeeCount();

            runOnUiThread(() -> {
                String stats = totalGuests + " Guests • " + confirmedAttendees + "/" + totalAttendees + " Confirmed";
                statsView.setText(stats);
            });
        });
    }

    private void showAddGuestDialog() {
        Intent intent = new Intent(this, AddEditGuestActivity.class);
        startActivity(intent);
    }

    private void onGuestClick(Guest guest) {
//        Intent intent = new Intent(this, AddEditGuestActivity.class);
//        intent.putExtra("guestId", guest.getId());
//        startActivity(intent);
        // TODO: Implement guest details card on click
    }

    private void onGuestLongClick(Guest guest) {
        new AlertDialog.Builder(this)
                .setTitle("Guest Options")
                .setItems(new String[]{"Edit", "Delete", "Mark as Confirmed", "Mark as Declined"}, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            onGuestClick(guest);
                            break;
                        case 1:
                            confirmDelete(guest);
                            break;
                        case 2:
                            updateRsvpStatus(guest, "Confirmed");
                            break;
                        case 3:
                            updateRsvpStatus(guest, "Declined");
                            break;
                    }
                })
                .show();
    }

    private void confirmDelete(Guest guest) {
        new AlertDialog.Builder(this)
                .setTitle("Delete Guest")
                .setMessage("Are you sure you want to delete " + guest.getName() + "?")
                .setPositiveButton("Delete", (dialog, which) -> deleteGuest(guest))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteGuest(Guest guest) {
        Executors.newSingleThreadExecutor().execute(() -> {
            WeddingDatabase.getInstance(this).guestDao().delete(guest);
            runOnUiThread(() -> {
                Toast.makeText(this, "Guest deleted", Toast.LENGTH_SHORT).show();
                loadGuests();
            });
        });
    }

    private void updateRsvpStatus(Guest guest, String status) {
        guest.setRsvpStatus(status);
        Executors.newSingleThreadExecutor().execute(() -> {
            WeddingDatabase.getInstance(this).guestDao().update(guest);
            runOnUiThread(() -> {
                Toast.makeText(this, "RSVP updated", Toast.LENGTH_SHORT).show();
                loadGuests();
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadGuests();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.guest_list_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == android.R.id.home) {
            finish();
            return true;
        } else if (id == R.id.action_export) {
            exportGuestList();
            return true;
        } else if (id == R.id.action_import_contacts) {
            importFromContacts();
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    private void exportGuestList() {
        Toast.makeText(this, "Export feature coming soon", Toast.LENGTH_SHORT).show();
    }

    private void importFromContacts() {
        Toast.makeText(this, "Import feature coming soon", Toast.LENGTH_SHORT).show();
    }
}