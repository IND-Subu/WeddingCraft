package com.subu.weddingcraft.Helper;

import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.EditText;
import android.widget.NumberPicker;

import androidx.core.content.ContextCompat;

import com.subu.weddingcraft.R;

import java.util.Locale;

public class DashboardHelper {

    public DashboardHelper() {
    }

    public void applyCardClickAnimation(View card, Runnable action) {

        card.setClickable(true);
        card.setFocusable(true);

        card.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {

                case MotionEvent.ACTION_DOWN:
                    v.animate()
                            .scaleX(0.96f)
                            .scaleY(0.96f)
                            .setDuration(80)
                            .start();
                    return true;

                case MotionEvent.ACTION_UP:
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(120)
                            .withEndAction(() -> {
                                v.performClick();   // ✅ REQUIRED
                                action.run();       // your navigation logic
                            })
                            .start();
                    return true;

                case MotionEvent.ACTION_CANCEL:
                    v.animate()
                            .scaleX(1f)
                            .scaleY(1f)
                            .setDuration(120)
                            .start();
                    return true;
            }
            return false;
        });

        // Accessibility-friendly click
        card.setOnClickListener(v -> {
        });
    }

    public String capitalizeWords(String input) {
        if (input == null || input.trim().isEmpty()) return input;

        StringBuilder sb = new StringBuilder();
        for (String word : input.trim().split("\\s+")) {
            sb.append(word.substring(0, 1).toUpperCase(Locale.getDefault()))
                    .append(word.substring(1).toLowerCase(Locale.getDefault()))
                    .append(" ");
        }
        return sb.toString().trim();
    }

    public void shareApp(Context context) {
       /*
       TODO: Implement PlayStore Sharing
        */
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("text/plain");
        String appPackageName = context.getPackageName();
        String shareMessage = "Check out this amazing app!\n\n" +
                "https://play.google.com/store/apps/details?id=" + appPackageName;
        shareIntent.putExtra(Intent.EXTRA_TEXT, shareMessage);
        context.startActivity(Intent.createChooser(shareIntent, "Share via"));
    }

}
