package com.subu.weddingcraft.cardviews;

import android.app.DatePickerDialog;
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
import com.subu.weddingcraft.models.BudgetItem;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Add/Edit Budget Item Activity
 */
public class AddEditBudgetActivity extends BaseActivity {
    private final Calendar calendar = Calendar.getInstance();
    private TextInputEditText itemNameInput, estimatedCostInput, actualCostInput;
    private TextInputEditText paidAmountInput, vendorInput, notesInput;
    private TextInputEditText dueDateInput, paymentDateInput;
    private Spinner categorySpinner, statusSpinner, paymentMethodSpinner;
    private BudgetItem editingItem;
    private boolean isEditMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_add_edit_budget);

        // Setup toolbar
        Toolbar toolbar = findViewById(R.id.addEditBudgetToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initialize views
        itemNameInput = findViewById(R.id.itemNameInput);
        estimatedCostInput = findViewById(R.id.estimatedCostInput);
        actualCostInput = findViewById(R.id.actualCostInput);
        paidAmountInput = findViewById(R.id.paidAmountInput);
        vendorInput = findViewById(R.id.vendorInput);
        notesInput = findViewById(R.id.notesInput);
        dueDateInput = findViewById(R.id.dueDateInput);
        paymentDateInput = findViewById(R.id.paymentDateInput);
        categorySpinner = findViewById(R.id.categorySpinner);
        statusSpinner = findViewById(R.id.statusSpinner);
        paymentMethodSpinner = findViewById(R.id.paymentMethodSpinner);
        Button saveButton = findViewById(R.id.saveButton);

        // Setup spinners
        setupSpinners();

        // Date pickers
        setupDatePickers();

        // Check if editing
        int itemId = getIntent().getIntExtra("budgetItemId", -1);
        if (itemId != -1) {
            isEditMode = true;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Edit Budget Item");
            }
            loadBudgetItem(itemId);
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Add Budget Item");
            }
        }

        // Save button
        saveButton.setOnClickListener(v -> saveBudgetItem());
    }

    private void setupSpinners() {
        // Category spinner
        String[] categories = {"Venue", "Catering", "Photography", "Videography",
                "Decoration", "Music/DJ", "Invitations", "Attire",
                "Flowers", "Transportation", "Makeup", "Other"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);

        // Status spinner
        String[] statuses = {"Pending", "Partial", "Paid"};
        ArrayAdapter<String> statusAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, statuses);
        statusAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusSpinner.setAdapter(statusAdapter);

        // Payment method spinner
        String[] methods = {"Cash", "Card", "UPI", "Bank Transfer", "Cheque", "Other"};
        ArrayAdapter<String> methodAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, methods);
        methodAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        paymentMethodSpinner.setAdapter(methodAdapter);
    }

    private void setupDatePickers() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());

        dueDateInput.setOnClickListener(v -> {
            DatePickerDialog picker = new DatePickerDialog(this,
                    (view, year, month, day) -> {
                        calendar.set(year, month, day);
                        dueDateInput.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            picker.show();
        });

        paymentDateInput.setOnClickListener(v -> {
            DatePickerDialog picker = new DatePickerDialog(this,
                    (view, year, month, day) -> {
                        calendar.set(year, month, day);
                        paymentDateInput.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            picker.show();
        });
    }

    private void loadBudgetItem(int itemId) {
        Executors.newSingleThreadExecutor().execute(() -> {
            editingItem = WeddingDatabase.getInstance(this).budgetDao().getBudgetItemById(itemId);
            runOnUiThread(() -> {
                if (editingItem != null) {
                    itemNameInput.setText(editingItem.getItemName());
                    estimatedCostInput.setText(String.valueOf(editingItem.getEstimatedCost()));
                    actualCostInput.setText(String.valueOf(editingItem.getActualCost()));
                    paidAmountInput.setText(String.valueOf(editingItem.getPaidAmount()));
                    vendorInput.setText(editingItem.getVendor());
                    notesInput.setText(editingItem.getNotes());
                    dueDateInput.setText(editingItem.getDueDate());
                    paymentDateInput.setText(editingItem.getPaymentDate());

                    setSpinnerValue(categorySpinner, editingItem.getCategory());
                    setSpinnerValue(statusSpinner, editingItem.getStatus());
                    setSpinnerValue(paymentMethodSpinner, editingItem.getPaymentMethod());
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

    private void saveBudgetItem() {
        // Validate
        String itemName = itemNameInput.getText().toString().trim();
        if (itemName.isEmpty()) {
            itemNameInput.setError("Item name is required");
            return;
        }

        String estimatedStr = estimatedCostInput.getText().toString().trim();
        if (estimatedStr.isEmpty()) {
            estimatedCostInput.setError("Estimated cost is required");
            return;
        }

        double estimatedCost, actualCost = 0, paidAmount = 0;
        try {
            estimatedCost = Double.parseDouble(estimatedStr);

            String actualStr = actualCostInput.getText().toString().trim();
            if (!actualStr.isEmpty()) {
                actualCost = Double.parseDouble(actualStr);
            }

            String paidStr = paidAmountInput.getText().toString().trim();
            if (!paidStr.isEmpty()) {
                paidAmount = Double.parseDouble(paidStr);
            }
        } catch (NumberFormatException e) {
            Toast.makeText(this, "Invalid amount entered", Toast.LENGTH_SHORT).show();
            return;
        }

        // Create or update budget item
        BudgetItem item = isEditMode ? editingItem : new BudgetItem();
        item.setItemName(itemName);
        item.setEstimatedCost(estimatedCost);
        item.setActualCost(actualCost);
        item.setPaidAmount(paidAmount);
        item.setVendor(vendorInput.getText().toString().trim());
        item.setNotes(notesInput.getText().toString().trim());
        item.setDueDate(dueDateInput.getText().toString().trim());
        item.setPaymentDate(paymentDateInput.getText().toString().trim());
        item.setCategory(categorySpinner.getSelectedItem().toString());
        item.setStatus(statusSpinner.getSelectedItem().toString());
        item.setPaymentMethod(paymentMethodSpinner.getSelectedItem().toString());

        // Save to database
        Executors.newSingleThreadExecutor().execute(() -> {
            if (isEditMode) {
                WeddingDatabase.getInstance(this).budgetDao().update(item);
            } else {
                WeddingDatabase.getInstance(this).budgetDao().insert(item);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Budget item saved", Toast.LENGTH_SHORT).show();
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