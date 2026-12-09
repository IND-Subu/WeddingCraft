package com.subu.weddingcraft;

import android.app.AlertDialog;
import android.os.Bundle;

import androidx.appcompat.widget.Toolbar;

import com.subu.weddingcraft.Login.SessionManager;

public class SettingsActivity extends BaseActivity {
    private static final String TAG = "SettingsActivity";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_settings);


        Toolbar toolbar = findViewById(R.id.settings_toolbar);
        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        findViewById(R.id.btn_delete_account).setOnClickListener(v -> showDeleteDialog());
    }

    private void showDeleteDialog() {

        new AlertDialog.Builder(this)
                .setTitle("Delete Account")
                .setMessage(
                        "This action will permanently delete your account and all associated data.\n\n" +
                                "This cannot be undone.\n\nAre you sure?"
                )
                .setPositiveButton("Delete", (dialog, which) -> deleteAccount())
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void deleteAccount() {
        SessionManager session = new SessionManager(this);
        session.logout();
    }
}