package com.subu.weddingcraft;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.annotation.IdRes;
import androidx.annotation.LayoutRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.subu.weddingcraft.db.WeddingDatabase;

public abstract class BaseActivity extends AppCompatActivity {
    public static final String WEB_CLIENT_ID = "667146075094-kgs8dpgod50kd7f9ll7sh8l3fptker71.apps.googleusercontent.com";

    protected Toolbar toolbar;
    protected DrawerLayout drawerLayout;

    // Databases
    protected WeddingDatabase weddingDatabase;


    private Dialog loadingDialog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    /**
     * Call instead of setContentView()
     */
    protected void setBaseContentView(@LayoutRes int layoutResId) {
        setContentView(layoutResId);
        applyEdgeToEdge();
    }

    /**
     * Fix status bar overlap for all devices
     */
    private void applyEdgeToEdge() {

        View root = findViewById(android.R.id.content);

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {

            Insets systemBars =
                    insets.getInsets(WindowInsetsCompat.Type.systemBars());

            v.setPadding(
                    systemBars.left,
                    systemBars.top,
                    systemBars.right,
                    systemBars.bottom
            );

            return insets;
        });
    }

    /**
     * Toolbar setup
     */
    protected void setupToolbar(@IdRes int toolbarId, boolean backEnabled) {

        toolbar = findViewById(toolbarId);
        setSupportActionBar(toolbar);

        if (backEnabled && getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        }
    }

    /**
     * Drawer setup
     */
    protected void setupDrawer(@IdRes int drawerId, @IdRes int toolbarId) {

        drawerLayout = findViewById(drawerId);
        toolbar = findViewById(toolbarId);

        setSupportActionBar(toolbar);

        toolbar.setNavigationOnClickListener(v ->
                drawerLayout.open()
        );
    }


    /**
     * Navigation helper
     */
    protected void openActivity(Class<?> cls) {
        startActivity(new Intent(this, cls));
    }

    /**
     * Toast helper
     */
    protected void showToast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    /**
     * Loading dialog
     */
    protected void showLoading() {

        if (loadingDialog == null) {

            loadingDialog = new Dialog(this);
            View view = LayoutInflater.from(this)
                    .inflate(R.layout.dialog_loading, null);

            loadingDialog.setContentView(view);
            loadingDialog.setCancelable(false);
        }

        loadingDialog.show();
    }

    protected void hideLoading() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            loadingDialog.dismiss();
        }
    }

    /**
     * Hide keyboard
     */
    protected void hideKeyboard() {

        View view = getCurrentFocus();

        if (view != null) {

            InputMethodManager imm =
                    (InputMethodManager) getSystemService(
                            Context.INPUT_METHOD_SERVICE
                    );

            imm.hideSoftInputFromWindow(
                    view.getWindowToken(), 0
            );
        }
    }
}
