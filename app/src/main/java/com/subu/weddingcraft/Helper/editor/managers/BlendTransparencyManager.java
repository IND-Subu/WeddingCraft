package com.subu.weddingcraft.Helper.editor.managers;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.subu.weddingcraft.Helper.editor.BlendModeHelper;

/**
 * Handles all blend-mode and transparency dialogs for canvas elements.

 * Extracted from WedCardEditorActivity to keep UI + logic separate.
 */
public class BlendTransparencyManager {

    private static final String TAG = "BlendTransparencyMgr";

    private final Context context;

    public BlendTransparencyManager(Context context) {
        this.context = context;
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Combined blend + transparency dialog (images and views)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Shows a dialog that lets the user choose a blend mode (ImageView only)
     * and adjust transparency (any View).
     */
    @SuppressLint("SetTextI18n")
    public void showBlendAndTransparencyDialog(View view) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Blend & Transparency");

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 30, 40, 10);

        // ── Blend mode spinner ──────────────────────────────────────────────
        TextView blendLabel = new TextView(context);
        blendLabel.setText("Blend Mode");
        blendLabel.setTextSize(16);

        String[] blendModes = {
                "Normal", "Multiply", "Screen", "Overlay", "Soft Light", "Darken"
        };

        Spinner spinner = new Spinner(context);
        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(context,
                        android.R.layout.simple_spinner_dropdown_item,
                        blendModes);
        spinner.setAdapter(adapter);

        // ── Transparency seek bar ───────────────────────────────────────────
        TextView alphaLabel = new TextView(context);
        alphaLabel.setText("Transparency: " + (int) (view.getAlpha() * 100) + "%");
        alphaLabel.setPadding(0, 30, 0, 0);

        SeekBar alphaSeek = new SeekBar(context);
        alphaSeek.setMax(100);
        alphaSeek.setProgress((int) (view.getAlpha() * 100));

        alphaSeek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                view.setAlpha(progress / 100f);
                alphaLabel.setText("Transparency: " + progress + "%");
            }

            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });

        root.addView(blendLabel);
        root.addView(spinner);
        root.addView(alphaLabel);
        root.addView(alphaSeek);

        builder.setView(root);

        builder.setPositiveButton("Apply", (d, w) -> {
            if (!(view instanceof ImageView)) return;
            applyBlendToImageView((ImageView) view,
                    BlendModeHelper.BlendMode.values()[spinner.getSelectedItemPosition()]);
        });

        builder.show();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Quick preset transparency (universal)
    // ─────────────────────────────────────────────────────────────────────────

    public void showUniversalBlendDialog(View view) {
        String[] modes   = {"Normal (100%)", "Fade (80%)", "Light (60%)", "Medium (40%)", "Heavy (20%)"};
        float[]  alphas  = {1.0f, 0.8f, 0.6f, 0.4f, 0.2f};

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Element Transparency");

        builder.setItems(modes, (d, which) -> {
            view.setAlpha(alphas[which]);
            Toast.makeText(context, modes[which] + " applied", Toast.LENGTH_SHORT).show();
        });

        builder.setNeutralButton("Custom", (d, w) -> showCustomAlphaDialog(view));
        builder.show();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Custom alpha seek-bar dialog
    // ─────────────────────────────────────────────────────────────────────────

    @SuppressLint("SetTextI18n")
    public void showCustomAlphaDialog(View view) {
        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Custom Transparency");

        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 40, 50, 40);

        TextView label = new TextView(context);
        label.setText("Transparency: " + (int) (view.getAlpha() * 100) + "%");
        label.setTextSize(16);
        label.setGravity(Gravity.CENTER);

        SeekBar seekBar = new SeekBar(context);
        seekBar.setMax(100);
        seekBar.setProgress((int) (view.getAlpha() * 100));
        seekBar.setPadding(0, 20, 0, 20);

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                view.setAlpha(progress / 100f);
                label.setText("Transparency: " + progress + "%");
            }

            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });

        layout.addView(label);
        layout.addView(seekBar);

        builder.setView(layout);
        builder.setPositiveButton("Done", null);
        builder.show();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Image blend-mode selector (standalone – used by photo toolbar)
    // ─────────────────────────────────────────────────────────────────────────

    /**
     * Shows a quick blend-mode picker for an ImageView whose URI is available.
     * The bitmap is read from the ImageView's current drawable.
     */
    public void showBlendModeSelector(ImageView imageView,
                                      android.net.Uri imageUri,
                                      android.content.ContentResolver resolver) {
        String[] blendModes = {
                "Normal (No Blend)", "Multiply (Darken)", "Screen (Lighten)",
                "Overlay (Contrast)", "Soft Light", "Color Burn"
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Choose Blend Mode");

        builder.setItems(blendModes, (dialog, which) -> {
            BlendModeHelper.BlendMode mode = BlendModeHelper.BlendMode.values()[which];
            try {
                java.io.InputStream in = resolver.openInputStream(imageUri);
                Bitmap original = android.graphics.BitmapFactory.decodeStream(in);
                if (in != null) in.close();

                if (original != null) {
                    Bitmap blended = BlendModeHelper.applyBlendMode(
                            original, mode, Color.parseColor("#FFF7F0"));
                    imageView.setImageBitmap(blended);
                    imageView.setTag(mode);
                    Toast.makeText(context, "Blend mode applied", Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                Log.e(TAG, "Blend failed", e);
                Toast.makeText(context, "Blend mode failed", Toast.LENGTH_SHORT).show();
            }
        });

        builder.show();
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Internal helper
    // ─────────────────────────────────────────────────────────────────────────

    private void applyBlendToImageView(ImageView iv,
                                       BlendModeHelper.BlendMode mode) {
        Drawable drawable = iv.getDrawable();
        if (!(drawable instanceof BitmapDrawable)) return;

        Bitmap original = ((BitmapDrawable) drawable).getBitmap();
        Bitmap blended = BlendModeHelper.applyBlendMode(original, mode, Color.WHITE);
        iv.setImageBitmap(blended);
    }
}