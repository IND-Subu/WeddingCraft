package com.subu.weddingcraft.cardviews;

import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.db.WeddingDatabase;
import com.subu.weddingcraft.models.Guest;

import java.util.concurrent.Executors;

/**
 * Add/Edit Guest Activity
 */
public class AddEditGuestActivity extends BaseActivity {
    private TextInputEditText nameInput, phoneInput, emailInput, notesInput, guestCountInput;
    private Spinner categorySpinner, sideSpinner, rsvpSpinner;
    private Guest editingGuest;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_add_edit_guest);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.addEditGuestListToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize views
        nameInput = findViewById(R.id.nameInput);
        phoneInput = findViewById(R.id.phoneInput);
        emailInput = findViewById(R.id.emailInput);
        notesInput = findViewById(R.id.notesInput);
        guestCountInput = findViewById(R.id.guestCountInput);
        categorySpinner = findViewById(R.id.categorySpinner);
        sideSpinner = findViewById(R.id.sideSpinner);
        rsvpSpinner = findViewById(R.id.rsvpSpinner);
        Button saveButton = findViewById(R.id.saveButton);

        // Setup spinners
        setupSpinners();

        // Check if editing
        int guestId = getIntent().getIntExtra("guestId", -1);
        if (guestId != -1) {
            isEditMode = true;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Edit Guest");
            }
            loadGuest(guestId);
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Add Guest");
            }
        }

        // Save button
        saveButton.setOnClickListener(v -> saveGuest());
    }

    private void setupSpinners() {
        // Category spinner
        String[] categories = {"Family", "Friends", "Colleagues", "VIP", "Other"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        // Side spinner
        String[] sides = {"Bride", "Groom", "Both"};
        ArrayAdapter<String> sideAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, sides);
        sideAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        sideSpinner.setAdapter(sideAdapter);

        // RSVP spinner
        String[] rsvpStatuses = {"Pending", "Confirmed", "Declined"};
        ArrayAdapter<String> rsvpAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, rsvpStatuses);
        rsvpAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        rsvpSpinner.setAdapter(rsvpAdapter);
    }

    private void loadGuest(int guestId) {
        Executors.newSingleThreadExecutor().execute(() -> {
            editingGuest = WeddingDatabase.getInstance(this).guestDao().getGuestById(guestId);
            runOnUiThread(() -> {
                if (editingGuest != null) {
                    nameInput.setText(editingGuest.getName());
                    phoneInput.setText(editingGuest.getPhone());
                    emailInput.setText(editingGuest.getEmail());
                    notesInput.setText(editingGuest.getNotes());
                    guestCountInput.setText(String.valueOf(editingGuest.getGuestCount()));

                    // Set spinner selections
                    setSpinnerValue(categorySpinner, editingGuest.getCategory());
                    setSpinnerValue(sideSpinner, editingGuest.getSide());
                    setSpinnerValue(rsvpSpinner, editingGuest.getRsvpStatus());
                }
            });
        });
    }

    private void setSpinnerValue(Spinner spinner, String value) {
        if (value == null) return;
        ArrayAdapter adapter = (ArrayAdapter) spinner.getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) {
            if (adapter.getItem(i).toString().equals(value)) {
                spinner.setSelection(i);
                break;
            }
        }
    }

    private void saveGuest() {
        // Validate
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            nameInput.setError("Name is required");
            return;
        }

        String guestCountStr = guestCountInput.getText().toString().trim();
        int guestCount = 1;
        if (!guestCountStr.isEmpty()) {
            try {
                guestCount = Integer.parseInt(guestCountStr);
                if (guestCount < 1) guestCount = 1;
            } catch (NumberFormatException e) {
                guestCountInput.setError("Invalid number");
                return;
            }
        }

        // Create or update guest
        Guest guest = isEditMode ? editingGuest : new Guest();
        guest.setName(name);
        guest.setPhone(phoneInput.getText().toString().trim());
        guest.setEmail(emailInput.getText().toString().trim());
        guest.setNotes(notesInput.getText().toString().trim());
        guest.setGuestCount(guestCount);
        guest.setCategory(categorySpinner.getSelectedItem().toString());
        guest.setSide(sideSpinner.getSelectedItem().toString());
        guest.setRsvpStatus(rsvpSpinner.getSelectedItem().toString());

        // Save to database
        Executors.newSingleThreadExecutor().execute(() -> {
            if (isEditMode) {
                WeddingDatabase.getInstance(this).guestDao().update(guest);
            } else {
                WeddingDatabase.getInstance(this).guestDao().insert(guest);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Guest saved", Toast.LENGTH_SHORT).show();
                finish();
            });
        });
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}