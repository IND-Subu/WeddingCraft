package com.subu.weddingcraft.Helper.editor.managers;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.core.content.res.ResourcesCompat;

import com.subu.weddingcraft.Helper.editor.DraggableTextView;
import com.subu.weddingcraft.R;

/**
 * Encapsulates every text-styling operation so the Activity delegates here
 * instead of containing inline styling code.

 * All public methods are no-ops if the provided view is not a TextView,
 * making it safe to call without instanceof guards at the call site.
 */
public class TextStyleManager {

    private static final int[] FONT_RESOURCES = {
            R.font.great_vibes_regular,
            R.font.cormorant_garamond_variable,
            R.font.poppins_regular,
            R.font.cinzel_decorative_regular,
            R.font.noto_serif_variable
    };

    private static final String[] FONT_NAMES = {
            "Great Vibes (Script)",
            "Cormorant Garamond (Serif)",
            "Poppins (Sans-serif)",
            "Cinzel Decorative (Ornate)",
            "Noto Serif Devanagari (Hindi)"
    };

    private final Context context;

    public TextStyleManager(Context context) {
        this.context = context;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Font picker
    // ─────────────────────────────────────────────────────────────────────────

    /** Shows font chooser dialog. Does nothing if view is not a TextView. */
    public void showFontPicker(View view) {
        if (!(view instanceof TextView)) return;
        TextView tv = (TextView) view;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Choose Font");

        builder.setItems(FONT_NAMES, (dialog, which) -> {
            int currentStyle = tv.getTypeface() != null
                    ? tv.getTypeface().getStyle()
                    : Typeface.NORMAL;

            Typeface base = ResourcesCompat.getFont(context, FONT_RESOURCES[which]);
            if (base == null) return;

            Typeface applied = currentStyle != Typeface.NORMAL
                    ? Typeface.create(base, currentStyle)
                    : base;

            tv.setTypeface(applied);
            requestRemeasure(tv);
        });

        builder.show();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Color picker
    // ─────────────────────────────────────────────────────────────────────────

    /** Shows HSV color picker dialog. Does nothing if view is not a TextView. */
    public void showColorPicker(View view) {
        if (!(view instanceof TextView)) return;
        TextView tv = (TextView) view;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Pick Color");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 30, 40, 10);

        float[] hsv = new float[3];
        Color.colorToHSV(tv.getCurrentTextColor(), hsv);

        SeekBar hue = createSeekBar(360, (int) hsv[0]);
        SeekBar sat = createSeekBar(100, (int) (hsv[1] * 100));
        SeekBar val = createSeekBar(100, (int) (hsv[2] * 100));

        View preview = new View(context);
        preview.setMinimumHeight(120);
        preview.setBackgroundColor(tv.getCurrentTextColor());

        SeekBar.OnSeekBarChangeListener listener = new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean f) {
                int color = Color.HSVToColor(new float[]{
                        hue.getProgress(),
                        sat.getProgress() / 100f,
                        val.getProgress() / 100f
                });
                preview.setBackgroundColor(color);
                tv.setTextColor(color);
            }

            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        };

        hue.setOnSeekBarChangeListener(listener);
        sat.setOnSeekBarChangeListener(listener);
        val.setOnSeekBarChangeListener(listener);

        addLabeledRow(layout, "Hue", hue);
        addLabeledRow(layout, "Saturation", sat);
        addLabeledRow(layout, "Brightness", val);
        layout.addView(preview);

        builder.setView(layout);
        builder.setPositiveButton("Done", null);
        builder.show();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Size picker
    // ─────────────────────────────────────────────────────────────────────────

    /** Shows size picker dialog. Does nothing if view is not a TextView. */
    @SuppressLint("SetTextI18n")
    public void showSizePicker(View view) {
        if (!(view instanceof TextView)) return;
        TextView tv = (TextView) view;

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        View dialogView = android.view.LayoutInflater.from(context)
                .inflate(R.layout.dialog_size_picker, null);

        SeekBar seekBar = dialogView.findViewById(R.id.sizeSeekBar);
        TextView preview = dialogView.findViewById(R.id.sizePreview);

        int currentSizeSp = (int) (tv.getTextSize()
                / context.getResources().getDisplayMetrics().scaledDensity);
        seekBar.setProgress(currentSizeSp - 10);
        preview.setText(currentSizeSp + "sp");

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                int size = progress + 10;
                preview.setText(size + "sp");
                tv.setTextSize(size);

                tv.post(() -> {
                    ViewGroup.LayoutParams params = tv.getLayoutParams();
                    if (params != null) {
                        params.width = ViewGroup.LayoutParams.WRAP_CONTENT;
                        params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
                        tv.setLayoutParams(params);
                    }
                    tv.requestLayout();
                });
            }

            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });

        builder.setView(dialogView);
        builder.setPositiveButton("Done", null);
        builder.show();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Style (bold / italic / normal)
    // ─────────────────────────────────────────────────────────────────────────

    /** Applies Typeface style, preserving the existing custom font if any. */
    public void applyStyle(View view, int newStyle) {
        if (!(view instanceof TextView)) return;
        TextView tv = (TextView) view;

        Typeface current = tv.getTypeface();
        tv.setTypeface(current == null
                ? Typeface.defaultFromStyle(newStyle)
                : Typeface.create(current, newStyle));

        requestRemeasure(tv);
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Underline toggle
    // ─────────────────────────────────────────────────────────────────────────

    public void toggleUnderline(View view) {
        if (!(view instanceof TextView)) return;
        TextView tv = (TextView) view;

        int flags = tv.getPaintFlags();
        if ((flags & Paint.UNDERLINE_TEXT_FLAG) != 0) {
            tv.setPaintFlags(flags & ~Paint.UNDERLINE_TEXT_FLAG);
        } else {
            tv.setPaintFlags(flags | Paint.UNDERLINE_TEXT_FLAG);
        }
        tv.invalidate();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Text alignment
    // ─────────────────────────────────────────────────────────────────────────

    public void applyAlignment(View view, int gravity) {
        if (!(view instanceof DraggableTextView)) return;
        ((DraggableTextView) view).setGravity(gravity);
    }

    public void alignLeft(View view)   { applyAlignment(view, Gravity.START); }
    public void alignRight(View view)  { applyAlignment(view, Gravity.END); }
    public void alignCenter(View view) { applyAlignment(view, Gravity.CENTER_HORIZONTAL); }

    // ─────────────────────────────────────────────────────────────────────────
    // Internal helpers
    // ─────────────────────────────────────────────────────────────────────────

    private SeekBar createSeekBar(int max, int progress) {
        SeekBar sb = new SeekBar(context);
        sb.setMax(max);
        sb.setProgress(progress);
        return sb;
    }

    private void addLabeledRow(LinearLayout parent, String label, SeekBar bar) {
        TextView tv = new TextView(context);
        tv.setText(label);
        parent.addView(tv);
        parent.addView(bar);
    }

    private void requestRemeasure(TextView tv) {
        tv.post(() -> {
            tv.measure(
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED),
                    View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
            );
            tv.requestLayout();
        });
    }
}