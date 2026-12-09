package com.subu.weddingcraft.cardviews;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.MenuItem;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;

import com.google.android.material.textfield.TextInputEditText;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.db.WeddingDatabase;
import com.subu.weddingcraft.models.TimelineEvent;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public class AddEditTimelineActivity extends BaseActivity {
    private final Calendar calendar = Calendar.getInstance();
    private TextInputEditText titleInput, descriptionInput, dateInput, timeInput;
    private TextInputEditText locationInput, notesInput;
    private Spinner categorySpinner;
    private TimelineEvent editingEvent;
    private boolean isEditMode = false;
    private TextView eventDuration;
    private Button btnIncrease, btnDecrease;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_add_edit_timeline);

        Toolbar toolbar = findViewById(R.id.addEditTimelineToolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        titleInput = findViewById(R.id.titleInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        dateInput = findViewById(R.id.dateInput);
        timeInput = findViewById(R.id.timeInput);
        locationInput = findViewById(R.id.locationInput);
        notesInput = findViewById(R.id.notesInput);
        categorySpinner = findViewById(R.id.categorySpinner);
        Button saveButton = findViewById(R.id.saveButton);
        eventDuration = findViewById(R.id.eventDuration);
        btnIncrease = findViewById(R.id.btnIncrease);
        btnDecrease = findViewById(R.id.btnDecrease);


        setupSpinners();
        setupDateTimePickers();
        setEventDuration();
        int eventId = getIntent().getIntExtra("eventId", -1);
        if (eventId != -1) {
            isEditMode = true;
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Edit Event");
            }
            loadEvent(eventId);
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Add Event");
            }
        }

        saveButton.setOnClickListener(v -> saveEvent());
    }

    private void setupSpinners() {
        String prefs = getSharedPreferences("wedding_prefs", MODE_PRIVATE).getString("eventTitleType", null);
        String[] categories;
        if (prefs != null)
            categories = new String[]{"Pre-" + prefs, prefs + " Day", "Post-" + prefs, "Task", "Other"};
        else categories = new String[]{"Pre-Event", "Event Day", "Post-Event", "Tasks", "Other"};
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, categories);
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categorySpinner.setAdapter(categoryAdapter);
    }

    private void setupDateTimePickers() {
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        SimpleDateFormat stf = new SimpleDateFormat("HH:mm", Locale.getDefault());

        dateInput.setOnClickListener(v -> {
            DatePickerDialog picker = new DatePickerDialog(this,
                    (view, year, month, day) -> {
                        calendar.set(year, month, day);
                        dateInput.setText(sdf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.YEAR),
                    calendar.get(Calendar.MONTH),
                    calendar.get(Calendar.DAY_OF_MONTH));
            picker.show();
        });

        timeInput.setOnClickListener(v -> {
            TimePickerDialog picker = new TimePickerDialog(this,
                    (view, hour, minute) -> {
                        calendar.set(Calendar.HOUR_OF_DAY, hour);
                        calendar.set(Calendar.MINUTE, minute);
                        timeInput.setText(stf.format(calendar.getTime()));
                    },
                    calendar.get(Calendar.HOUR_OF_DAY),
                    calendar.get(Calendar.MINUTE),
                    false);
            picker.show();
        });
    }

    private void setEventDuration(){
        eventDuration.setText("2");
        AtomicInteger eventDuration = new AtomicInteger(2);
        btnIncrease.setOnClickListener(v -> {
            if (eventDuration.get() < 24) {
                eventDuration.getAndIncrement();
                this.eventDuration.setText(String.valueOf(eventDuration.get()));
            } else showToast("Event duration cannot be more than 24 hours");
        });
        btnDecrease.setOnClickListener(v -> {
            if (eventDuration.get() > 1) {
                eventDuration.getAndDecrement();
                this.eventDuration.setText(String.valueOf(eventDuration.get()));
            } else showToast("Event duration cannot be less than 1 hours");
        });
    }

    private void loadEvent(int eventId) {
        Executors.newSingleThreadExecutor().execute(() -> {
            editingEvent = WeddingDatabase.getInstance(this).timelineDao().getEventById(eventId);
            runOnUiThread(() -> {
                if (editingEvent != null) {
                    titleInput.setText(editingEvent.getTitle());
                    descriptionInput.setText(editingEvent.getDescription());
                    dateInput.setText(editingEvent.getDate());
                    timeInput.setText(editingEvent.getTime());
                    eventDuration.setText(String.valueOf(editingEvent.getEventDuration()));
                    locationInput.setText(editingEvent.getLocation());
                    notesInput.setText(editingEvent.getNotes());
                    setSpinnerValue(categorySpinner, editingEvent.getCategory());
                }
            });
        });
    }

    private void setSpinnerValue(Spinner spinner, String value) {
        if (value == null) return;
        ArrayAdapter adapter = (ArrayAdapter) spinner.getAdapter();
        for (int i = 0; i < adapter.getCount(); i++) {
            if (Objects.requireNonNull(adapter.getItem(i)).toString().equals(value)) {
                spinner.setSelection(i);
                break;
            }
        }
    }

    private void saveEvent() {
        String title = Objects.requireNonNull(titleInput.getText()).toString().trim();
        if (title.isEmpty()) {
            titleInput.setError("Title is required");
            return;
        }

        String date = Objects.requireNonNull(dateInput.getText()).toString().trim();
        if (date.isEmpty()) {
            dateInput.setError("Date is required");
            return;
        }

        TimelineEvent event = isEditMode ? editingEvent : new TimelineEvent();
        event.setTitle(title);
        event.setDescription(Objects.requireNonNull(descriptionInput.getText()).toString().trim());
        event.setDate(date);
        event.setTime(Objects.requireNonNull(timeInput.getText()).toString().trim());
        event.setEventDuration(Long.parseLong(eventDuration.getText().toString()));
        event.setLocation(Objects.requireNonNull(locationInput.getText()).toString().trim());
        event.setNotes(Objects.requireNonNull(notesInput.getText()).toString().trim());
        event.setCategory(categorySpinner.getSelectedItem().toString());
        event.setCompleted("Completed".equals(event.getStatus()));

        // Set timestamp for sorting
        try {
            SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
            event.setEventTimestamp(Objects.requireNonNull(sdf.parse(date)).getTime());
        } catch (Exception e) {
            event.setEventTimestamp(System.currentTimeMillis());
        }

        Executors.newSingleThreadExecutor().execute(() -> {
            if (isEditMode) {
                WeddingDatabase.getInstance(this).timelineDao().update(event);
            } else {
                WeddingDatabase.getInstance(this).timelineDao().insert(event);
            }
            runOnUiThread(() -> {
                Toast.makeText(this, "Event saved", Toast.LENGTH_SHORT).show();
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