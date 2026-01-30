package com.subu.OpenScheme;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.subu.weddingcraft.R;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.open_activity_main);

        setupCardClick(R.id.marriageCard, "Marriage");
        setupCardClick(R.id.anniversaryCard, "Anniversary");
        setupCardClick(R.id.birthdayCard, "Birthday");
        setupCardClick(R.id.eventCard, "Event");
    }

    private void setupCardClick(int viewId, String type) {
        findViewById(viewId).setOnClickListener(v -> {
            Intent intent = new Intent(MainActivity.this, ChooseTheme.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            intent.putExtra("type", type);
            startActivity(intent);
        });
    }
}