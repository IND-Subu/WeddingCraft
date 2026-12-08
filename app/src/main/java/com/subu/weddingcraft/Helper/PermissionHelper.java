package com.subu.weddingcraft.Helper;

import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public final class PermissionHelper {

    public static final int REQUEST_SINGLE_PERMISSION = 100;
    public static final int REQUEST_ALL_PERMISSIONS = 101;
    private static final String TAG = "PermissionHelper";
    private final Context context;
    private final Activity activity;

    private final List<String> requiredPermissions = new ArrayList<>();


    public PermissionHelper(Context context, Activity activity) {
        this.context = context;
        this.activity = activity;
        initPermissions();
    }

    /**
     * Initialize required permissions based on Android version
     */
    private void initPermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requiredPermissions.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        requiredPermissions.add(Manifest.permission.READ_CALENDAR);
        requiredPermissions.add(Manifest.permission.WRITE_CALENDAR);
    }

    /**
     * Check single permission
     */
    public boolean checkPermission(String permission) {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED;
    }

    /**
     * Check all required permissions
     */
    public boolean checkAllPermissions() {
        for (String permission : requiredPermissions) {
            if (!checkPermission(permission)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Request single permission
     */
    public void grantPermission(String permission) {
        if (!checkPermission(permission)) {
            ActivityCompat.requestPermissions(
                    activity,
                    new String[]{permission},
                    REQUEST_SINGLE_PERMISSION
            );
        }
    }

    /**
     * Request all missing permissions
     */
    public void grantAllPermissions() {
        List<String> missingPermissions = new ArrayList<>();
        for (String permission : requiredPermissions) {
            if (!checkPermission(permission)) {
                missingPermissions.add(permission);
            }
        }

        if (!missingPermissions.isEmpty()) {
            ActivityCompat.requestPermissions(
                    activity,
                    missingPermissions.toArray(new String[0]),
                    REQUEST_ALL_PERMISSIONS
            );
        }
    }

    /**
     * Get list of required permissions
     */
    public List<String> getRequiredPermissions() {
        return requiredPermissions;
    }


    /**
     * Check if specific permission is permanently denied
     */
    public boolean isPermissionPermanentlyDenied(String permission) {
        return !ActivityCompat.shouldShowRequestPermissionRationale(activity, permission)
                && !checkPermission(permission);
    }


    /**
     * Open app settings page
     */
    public void openAppSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        intent.setData(Uri.fromParts("package", context.getPackageName(), null));
        context.startActivity(intent);
    }
}

// Check exact alarm permission (Android 12+)
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
//AlarmManager alarmManager = (AlarmManager) mContext.getSystemService(Context.ALARM_SERVICE);
//            if (!alarmManager.canScheduleExactAlarms()) {
//        Log.w(TAG, "⚠️ Exact alarm permission NOT granted");
//
//                new AlertDialog.Builder(mContext)
//                        .setTitle("Permission Required")
//                        .setMessage("This app needs permission to schedule exact alarms for reminders.\n\n" +
//                                            "Please enable 'Alarms & reminders' in the next screen.")
//                        .setPositiveButton("Grant Permission", (d, w) -> {
//Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
//                            mContext.startActivity(intent);
//                        })
//                                .setNegativeButton("Later", null)
//                        .show();
//            } else {
//                    Log.d(TAG, "✅ Exact alarm permission granted");
//            }
//                    } else {
//                    Log.d(TAG, "✅ Exact alarm permission not needed (Android < 12)");
//        }