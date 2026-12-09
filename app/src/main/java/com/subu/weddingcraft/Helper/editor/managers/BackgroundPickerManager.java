package com.subu.weddingcraft.Helper.editor.managers;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.util.Log;
import android.util.TypedValue;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import java.io.InputStream;

/**
 * Manages the background-picker dialog and wires results back to
 * FoldDesignManager via a callback.
 * <p>
 * Backgrounds are sourced from assets/backgrounds/.
 */
public class BackgroundPickerManager {

    private static final String TAG = "BackgroundPickerMgr";
    private static final String ASSET_FOLDER = "backgrounds";
    private final Context context;

    public BackgroundPickerManager(Context context) {
        this.context = context;
    }

    /**
     * Shows the background picker dialog.
     *
     * @param currentAlpha Current alpha of the background view (for clear-restore logic)
     * @param callback     Receives the selected Bitmap or a clear signal
     */
    public void showBackgroundPicker(float currentAlpha, BackgroundSelectedCallback callback) {

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle("Choose Background");

        ScrollView scrollView = new ScrollView(context);
        GridLayout gridLayout = new GridLayout(context);
        gridLayout.setColumnCount(2);
        gridLayout.setPadding(22, 22, 22, 22);
        scrollView.addView(gridLayout);

        builder.setView(scrollView);
        builder.setNegativeButton("Close", null);

        // "Clear" option
        builder.setNeutralButton("Clear Background", (d, which) -> {
            if (callback != null) callback.onBackgroundCleared();
        });

        AlertDialog dialog = builder.create();

        try {
            String[] files = context.getAssets().list(ASSET_FOLDER);
            if (files == null || files.length == 0) {
                Toast.makeText(context, "No backgrounds available", Toast.LENGTH_SHORT).show();
                return;
            }

            int heightDp = dpToPx(250);
            int widthDp = dpToPx(180);

            for (String file : files) {
                ImageView thumb = new ImageView(context);

                GridLayout.LayoutParams params = new GridLayout.LayoutParams();
                params.width = widthDp;
                params.height = heightDp;
                params.setMargins(12, 12, 12, 12);
                thumb.setLayoutParams(params);
                thumb.setScaleType(ImageView.ScaleType.CENTER_CROP);

                InputStream in = context.getAssets().open(ASSET_FOLDER + "/" + file);
                Bitmap bmp = BitmapFactory.decodeStream(in);
                in.close();

                thumb.setImageBitmap(bmp);

                final Bitmap selected = bmp;
                thumb.setOnClickListener(v -> {
                    if (callback != null) callback.onBackgroundSelected(selected);
                    dialog.dismiss();
                });

                gridLayout.addView(thumb);
            }

            dialog.show();

        } catch (Exception e) {
            Log.e(TAG, "Failed to load background images", e);
        }
    }

    private int dpToPx(int dp) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp,
                context.getResources().getDisplayMetrics());
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────

    public interface BackgroundSelectedCallback {
        /**
         * Called when the user picks a background for the current fold.
         */
        void onBackgroundSelected(Bitmap bitmap);

        /**
         * Called when the user taps "Clear Background".
         */
        void onBackgroundCleared();
    }
}