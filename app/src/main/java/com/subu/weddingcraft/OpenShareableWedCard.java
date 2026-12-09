package com.subu.weddingcraft;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.subu.weddingcraft.cardviews.Venues;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class OpenShareableWedCard extends AppCompatActivity {
    private static final String TAG = "OpenShareableWedCard";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        Intent intent = getIntent();
        String action = intent.getAction();
        Uri data = intent.getData();

        Log.d(TAG, "Action: " + action + ", Data: " + data);
        assert data != null;
        Log.d(TAG, "Authority: " + data.getAuthority());
        Log.d(TAG, "Encoded Authority: " + data.getEncodedAuthority());
        Log.d(TAG, "Path: " + data.getPath());
        Log.d(TAG, "Encoded Path: " + data.getEncodedPath());
        Log.d(TAG, "Last Path Segment: " + data.getLastPathSegment());
        Log.d(TAG, "Scheme: " + data.getScheme());
        Log.d(TAG, "Host: " + data.getHost());
        Log.d(TAG, "Port: " + data.getPort());
        Log.d(TAG, "Query: " + data.getQuery());
        Log.d(TAG, "Encoded Query: " + data.getEncodedQuery());
        Log.d(TAG, "Fragment: " + data.getFragment());
        Log.d(TAG, "Encoded Fragment: " + data.getEncodedFragment());
        Log.d(TAG, "Encoded User Info: " + data.getEncodedUserInfo());
        Log.d(TAG, "User Info: " + data.getUserInfo());




        // Handle VIEW action (opening .wedcard files)
        if (Intent.ACTION_VIEW.equals(action) && data != null) {
            handleWedcardFile(data);
            return;
        }

        // Handle SEND action (receiving shared files)
        if (Intent.ACTION_SEND.equals(action)) {
            Uri sharedUri = intent.getParcelableExtra(Intent.EXTRA_STREAM);
            if (sharedUri != null) {
                handleWedcardFile(sharedUri);
                return;
            }
        }

        // If no valid wedcard, go to main app
        Toast.makeText(this, "No valid wedding card found", Toast.LENGTH_SHORT).show();
        startActivity(new Intent(this, Venues.class));
        finish();
    }

    private void handleWedcardFile(Uri uri) {
        try {
            // Validate it's a .wedcard file
            String fileName = getFileName(uri);
            if (fileName == null || !fileName.toLowerCase().endsWith(".wedcard")) {
                Toast.makeText(this, "Invalid file format. Expected .wedcard", Toast.LENGTH_LONG).show();
                finish();
                return;
            }

            Log.i(TAG, "Processing wedding card: " + fileName);

            // Copy to cache directory for processing
            File tempFile = new File(getCacheDir(), "temp_" + System.currentTimeMillis() + ".wedcard");

            try (InputStream in = getContentResolver().openInputStream(uri);
                 FileOutputStream out = new FileOutputStream(tempFile)) {

                if (in == null) {
                    throw new Exception("Cannot open input stream");
                }

                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = in.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
                out.flush();
            }

            // Open in CardViewerActivity
            Intent viewIntent = new Intent(this, CardViewerActivity.class);
            viewIntent.putExtra("wedCardPath", tempFile.getAbsolutePath());
            viewIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(viewIntent);
            finish();

        } catch (Exception e) {
            Log.e(TAG, "Error processing wedding card", e);
            Toast.makeText(this, "Failed to open wedding card: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private String getFileName(Uri uri) {
        String result = null;

        if ("content".equals(uri.getScheme())) {
            try (android.database.Cursor cursor = getContentResolver().query(
                    uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int columnIndex = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME);
                    if (columnIndex != -1) {
                        result = cursor.getString(columnIndex);
                    }
                }
            }
        }

        if (result == null) {
            result = uri.getPath();
            if (result != null) {
                int cut = result.lastIndexOf('/');
                if (cut != -1) {
                    result = result.substring(cut + 1);
                }
            }
        }
        return result;
    }
}
