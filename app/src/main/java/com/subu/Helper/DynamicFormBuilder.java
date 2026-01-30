package com.subu.Helper;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.subu.weddingcraft.R;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Dynamically builds form fields based on event type
 */
public class DynamicFormBuilder {
    private final Context context;
    private final LinearLayout container;
    private final Map<String, View> fieldMap;

    public DynamicFormBuilder(Context context, LinearLayout container) {
        this.context = context;
        this.container = container;
        this.fieldMap = new HashMap<>();
    }

    /**
     * Build form fields for specific event type
     */
    public void buildFormForEventType(String eventType) {
        container.removeAllViews();
        fieldMap.clear();

        switch (eventType.toLowerCase()) {
            case "marriage":
            case "wedding":
                buildWeddingForm();
                break;
            case "birthday":
                buildBirthdayForm();
                break;
            case "anniversary":
                buildAnniversaryForm();
                break;
            case "event":
            case "social":
                buildSocialEventForm();
                break;
            default:
                buildWeddingForm();
        }
    }

    /**
     * WEDDING FORM
     */
    private void buildWeddingForm() {
        addSectionHeader("Bride & Groom Details 💑");

        addEditText("bride_name", "Bride's Full Name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addEditText("bride_parents", "Bride's Parents Names", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addSpinner("bride_position", R.array.bride_position_options);

        addEditText("groom_name", "Groom's Full Name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addEditText("groom_parents", "Groom's Parents Names", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addSpinner("groom_position", R.array.groom_position_options);

        addSectionHeader("Blessings 🙏");
        addSpinner("mantra", R.array.mantra_options);
    }

    /**
     * BIRTHDAY FORM
     */
    private void buildBirthdayForm() {
        addSectionHeader("Birthday Celebration Details 🎂");

        addEditText("celebrant_name", "Birthday Person's Name", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addEditText("age", "Age (e.g., 21, 30, 50) - Optional", InputType.TYPE_CLASS_NUMBER);
        addEditText("parents", "Parents/Family Members", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);

        addSectionHeader("Birthday Theme 🎈");
        addEditText("theme_description", "Party Theme (Optional)", InputType.TYPE_CLASS_TEXT);
    }

    /**
     * ANNIVERSARY FORM
     */
    private void buildAnniversaryForm() {
        addSectionHeader("Anniversary Celebration Details 💝");

        addEditText("couple_name", "Couple's Names (e.g., Mr. & Mrs. Sharma)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addEditText("years", "Years of Marriage (25, 50, 60, etc.)", InputType.TYPE_CLASS_NUMBER);
        addEditText("children", "Children's Names (Hosts)", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addEditText("wedding_date", "Original Wedding Date (Optional)", InputType.TYPE_CLASS_TEXT);
    }

    /**
     * SOCIAL EVENT FORM
     */
    private void buildSocialEventForm() {
        addSectionHeader("Event Details 🎉");

        addEditText("event_name", "Event Name (e.g., Tech Conference 2026)", InputType.TYPE_CLASS_TEXT);
        addEditText("organizer", "Organized By", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        addEditText("description", "Event Description", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        addEditText("dress_code", "Dress Code (Optional)", InputType.TYPE_CLASS_TEXT);
    }

    /**
     * Helper: Add section header
     */
    private void addSectionHeader(String title) {
        TextView header = new TextView(context);
        header.setText(title);
        header.setTextSize(18);
        header.setTextColor(context.getResources().getColor(R.color.Primary_gold));
        header.setTypeface(null, android.graphics.Typeface.BOLD);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, dpToPx(16), 0, dpToPx(12));
        header.setLayoutParams(params);

        container.addView(header);
    }

    /**
     * Helper: Add EditText field
     */
    private void addEditText(String fieldId, String hint, int inputType) {
        EditText editText = new EditText(context);
        editText.setHint(hint);
        editText.setInputType(inputType);
        editText.setBackground(context.getResources().getDrawable(R.drawable.edit_text_bg));
        editText.setPadding(dpToPx(12), dpToPx(12), dpToPx(12), dpToPx(12));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        params.setMargins(0, 0, 0, dpToPx(12));
        editText.setLayoutParams(params);

        container.addView(editText);
        fieldMap.put(fieldId, editText);
    }

    /**
     * Helper: Add Spinner field
     */
    private void addSpinner(String fieldId, int arrayResourceId) {
        Spinner spinner = new Spinner(context);
        spinner.setAdapter(new android.widget.ArrayAdapter<>(
                context,
                android.R.layout.simple_spinner_dropdown_item,
                context.getResources().getStringArray(arrayResourceId)
        ));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dpToPx(50)
        );
        params.setMargins(0, 0, 0, dpToPx(12));
        spinner.setLayoutParams(params);
        spinner.setBackground(context.getResources().getDrawable(R.drawable.edit_text_bg));

        container.addView(spinner);
        fieldMap.put(fieldId, spinner);
    }

    /**
     * Get field value by ID
     */
    public String getFieldValue(String fieldId) {
        View view = fieldMap.get(fieldId);
        if (view instanceof EditText) {
            return ((EditText) view).getText().toString().trim();
        } else if (view instanceof Spinner) {
            return ((Spinner) view).getSelectedItem().toString().trim();
        }
        return "";
    }

    /**
     * Collect all form data into JSON
     */
    public JSONObject collectFormData(String eventType) throws JSONException {
        JSONObject data = new JSONObject();

        switch (eventType.toLowerCase()) {
            case "marriage":
            case "wedding":
                data.put("bride", getFieldValue("bride_name"));
                data.put("groom", getFieldValue("groom_name"));
                data.put("bride_parents", getFieldValue("bride_parents"));
                data.put("groom_parents", getFieldValue("groom_parents"));
                data.put("bride_position", getFieldValue("bride_position"));
                data.put("groom_position", getFieldValue("groom_position"));
                data.put("mantra", getFieldValue("mantra"));
                break;

            case "birthday":
                data.put("celebrant_name", getFieldValue("celebrant_name"));
                data.put("age", getFieldValue("age"));
                data.put("parents", getFieldValue("parents"));
                data.put("theme_description", getFieldValue("theme_description"));
                break;

            case "anniversary":
                data.put("couple_name", getFieldValue("couple_name"));
                data.put("years", getFieldValue("years"));
                data.put("children", getFieldValue("children"));
                data.put("wedding_date", getFieldValue("wedding_date"));
                break;

            case "event":
            case "social":
                data.put("event_name", getFieldValue("event_name"));
                data.put("organizer", getFieldValue("organizer"));
                data.put("description", getFieldValue("description"));
                data.put("dress_code", getFieldValue("dress_code"));
                break;
        }

        return data;
    }

    /**
     * Check if required fields are filled
     */
    public boolean validateForm(String eventType) {
        switch (eventType.toLowerCase()) {
            case "marriage":
            case "wedding":
                return !getFieldValue("bride_name").isEmpty() &&
                        !getFieldValue("groom_name").isEmpty();

            case "birthday":
                return !getFieldValue("celebrant_name").isEmpty();

            case "anniversary":
                return !getFieldValue("couple_name").isEmpty();

            case "event":
            case "social":
                return !getFieldValue("event_name").isEmpty();

            default:
                return true;
        }
    }

    private int dpToPx(int dp) {
        return Math.round(dp * context.getResources().getDisplayMetrics().density);
    }
}