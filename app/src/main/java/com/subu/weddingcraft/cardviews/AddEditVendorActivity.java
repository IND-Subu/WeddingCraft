package com.subu.weddingcraft.cardviews;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.RatingBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.db.WeddingDatabase;
import com.subu.weddingcraft.models.Vendor;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Add/Edit Vendor Activity
 */
public class AddEditVendorActivity extends BaseActivity {
    private TextInputEditText nameInput, phoneInput, emailInput, addressInput;
    private TextInputEditText websiteInput, quotedPriceInput, finalPriceInput;
    private TextInputEditText contractDateInput, serviceDateInput, paymentTermsInput, notesInput;
    private Spinner categorySpinner, statusSpinner;
    private RatingBar ratingBar;

    private Vendor editingVendor;
    private boolean isEditMode = false;
    private final Calendar calendar = Calendar.getInstance();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_add_edit_vendor);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.addEditVendorsToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize views
        nameInput = findViewById(R.id.nameInput);
        phoneInput = findViewById(R.id.phoneInput);
        emailInput = findViewById(R.id.emailInput);
        addressInput = findViewById(R.id.addressInput);
        websiteInput = findViewById(R.id.websiteInput);
        quotedPriceInput = findViewById(R.id.quotedPriceInput);
        finalPriceInput = findViewById(R.id.finalPriceInput);
        contractDateInput = findViewById(R.id.contractDateInput);
        serviceDateInput = findViewById(R.id.serviceDateInput);
        paymentTermsInput = findViewById(R.id.paymentTermsInput);
        notesInput = findViewById(R.id.notesInput);
        categorySpinner = findViewById(R.id.categorySpinner);
        statusSpinner = findViewById(R.id.statusSpinner);
        ratingBar = findViewById(R.id.ratingBar);
        Button saveButton = findViewById(R.id.saveButton);

        // Setup spinners
        setupSpinners();

        // Date pickers
        setupDatePickers();

        // Check if editing
        int vendorId = getIntent().getIntExtra("vendorId", -1);
        if (vendorId != -1) {
            isEditMode = true;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Edit Vendor");
            }
            loadVendor(vendorId);
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Add Vendor");
            }
        }

        // Save button
        saveButton.setOnClickListener(v -> saveVendor());
    }

    private void setupSpinners() {
        // Category spinner
        String[] categories = {"Photographer", "Videographer", "Caterer", "Decorator",
                "Venue", "Music/DJ", "Florist", "Makeup Artist",
                "Mehendi Artist", "Baker", "Invitation Designer",
                "Transportation", "Priest", "Other"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        // Status spinner
        String[] statuses = {"Contacted", "Quoted", "Booked", "Confirmed", "Cancelled"};
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, statuses);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusSpinner.setAdapter(statusAdapter);
    }

    private void setupDatePickers() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        contractDateInput.setOnClickListener(v -> {
            DatePickerDialog picker = new DatePickerDialog(this,
                    (view, year, month, day) -> {
                        calendar.set(year, month, day);
                        contractDateInput.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            picker.show();
        });

        serviceDateInput.setOnClickListener(v -> {
            DatePickerDialog picker = new DatePickerDialog(this,
                    (view, year, month, day) -> {
                        calendar.set(year, month, day);
                        serviceDateInput.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            picker.show();
        });
    }

    private void loadVendor(int vendorId) {
        Executors.newSingleThreadExecutor().execute(() -> {
            editingVendor = WeddingDatabase.getInstance(this).vendorDao().getVendorById(vendorId);
            runOnUiThread(() -> {
                if (editingVendor != null) {
                    nameInput.setText(editingVendor.getName());
                    phoneInput.setText(editingVendor.getPhone());
                    emailInput.setText(editingVendor.getEmail());
                    addressInput.setText(editingVendor.getAddress());
                    websiteInput.setText(editingVendor.getWebsite());
                    quotedPriceInput.setText(String.valueOf(editingVendor.getQuotedPrice()));
                    finalPriceInput.setText(String.valueOf(editingVendor.getFinalPrice()));
                    contractDateInput.setText(editingVendor.getContractDate());
                    serviceDateInput.setText(editingVendor.getServiceDate());
                    paymentTermsInput.setText(editingVendor.getPaymentTerms());
                    notesInput.setText(editingVendor.getNotes());
                    ratingBar.setRating(editingVendor.getRating());

                    setSpinnerValue(categorySpinner, editingVendor.getCategory());
                    setSpinnerValue(statusSpinner, editingVendor.getStatus());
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

    private void saveVendor() {
        // Validate
        String name = nameInput.getText().toString().trim();
        if (name.isEmpty()) {
            nameInput.setError("Vendor name is required");
            return;
        }

        String phone = phoneInput.getText().toString().trim();
        if (phone.isEmpty()) {
            phoneInput.setError("Phone number is required");
            return;
        }

        double quotedPrice = 0, finalPrice = 0;
        try {
            String quotedStr = quotedPriceInput.getText().toString().trim();
            if (!quotedStr.isEmpty()) {
                quotedPrice = Double.parseDouble(quotedStr);
            }

            String finalStr = finalPriceInput.getText().toString().trim();
            if (!finalStr.isEmpty()) {
                finalPrice = Double.parseDouble(finalStr);
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid price entered", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create or update vendor
        Vendor vendor = isEditMode ? editingVendor : new Vendor();
        vendor.setName(name);
        vendor.setPhone(phone);
        vendor.setEmail(emailInput.getText().toString().trim());
        vendor.setAddress(addressInput.getText().toString().trim());
        vendor.setWebsite(websiteInput.getText().toString().trim());
        vendor.setQuotedPrice(quotedPrice);
        vendor.setFinalPrice(finalPrice);
        vendor.setContractDate(contractDateInput.getText().toString().trim());
        vendor.setServiceDate(serviceDateInput.getText().toString().trim());
        vendor.setPaymentTerms(paymentTermsInput.getText().toString().trim());
        vendor.setNotes(notesInput.getText().toString().trim());
        vendor.setCategory(categorySpinner.getSelectedItem().toString());
        vendor.setStatus(statusSpinner.getSelectedItem().toString());
        vendor.setRating((int) ratingBar.getRating());

        // Save to database
        Executors.newSingleThreadExecutor().execute(() -> {
            if (isEditMode) {
                WeddingDatabase.getInstance(this).vendorDao().update(vendor);
            } else {
                WeddingDatabase.getInstance(this).vendorDao().insert(vendor);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Vendor saved", Toast.LENGTH_SHORT).show();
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