package com.subu.weddingcraft;

import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.util.Log;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.animation.LinearInterpolator;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.subu.weddingcraft.Helper.PermissionHelper;
import com.subu.weddingcraft.Login.Login;
import com.subu.weddingcraft.Login.SessionManager;

public class MainActivity extends BaseActivity {

    private static final String TAG = "MainActivity";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_main);

        Log.d(TAG, "MainActivity started");

        hideSystemBars();
        startCycleAnimation();
        proceedAfterPermission();

//        PermissionHelper permissionHelper = new PermissionHelper(this, this);

//        if (!permissionHelper.checkAllPermissions()) {
//            Log.d(TAG, "Permissions not granted");
//            permissionHelper.grantAllPermissions();
//        } else {
//            Log.d(TAG, "Permissions already granted");
//            proceedAfterPermission();    Enable later when needed
//        }
    }

    private void proceedAfterPermission() {

        Log.d(TAG, "Proceed after permission");

        SessionManager sessionManager = new SessionManager(this);

        Log.d(TAG, "Session email = " + sessionManager.getEmail());

        Intent intent;

        if (sessionManager.getEmail() != null) {
            Log.d(TAG, "Opening Dashboard");
            intent = new Intent(this, Dashboard.class);
        } else {
            Log.d(TAG, "Opening Login");
            intent = new Intent(this, Login.class);
        }

        runOnUiThread(() -> {
            startActivity(intent);
            finish();
        });
    }

    private void startCycleAnimation() {
        ImageView embroideredCircle = findViewById(R.id.embroid_circle);
        ObjectAnimator animator = ObjectAnimator.ofFloat(
                embroideredCircle, "rotation", 0f, 360f);
        animator.setDuration(10000);
        animator.setRepeatCount(ObjectAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.start();
    }

    private void hideSystemBars() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowInsetsController controller = getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.statusBars()
                        | WindowInsets.Type.navigationBars());
                controller.setSystemBarsBehavior(
                        WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        }
    }

//    @Override
//    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] results) {
//        super.onRequestPermissionsResult(requestCode, permissions, results);
//        if (requestCode == PermissionHelper.REQUEST_ALL_PERMISSIONS) {
//            boolean allGranted = true;
//            for (int res : results) {
//                if (res != PackageManager.PERMISSION_GRANTED) {
//                    allGranted = false;
//                    break;
//                }
//            }
//
//            if (allGranted) {
//                proceedAfterPermission();
//            } else {
//                showPermissionDeniedDialog();
//            }
//        }
//    }

//    private void showPermissionDeniedDialog() {
//        new AlertDialog.Builder(this)
//                .setTitle("Permissions Required")
//                .setMessage("Enable permissions in settings.")
//                .setPositiveButton("Open Settings", (dialog, which) -> {
//                    Intent intent =
//                            new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
//                    intent.setData(Uri.parse("package:" + getPackageName()));
//                    startActivity(intent);
//                })
//                .setNegativeButton("Exit", (dialog, which) -> finish())
//                .setCancelable(false)
//                .show();
//    }
}