package com.subu.weddingcraft.Managers;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;

import com.google.android.gms.auth.api.signin.GoogleSignIn;
import com.google.android.gms.auth.api.signin.GoogleSignInAccount;
import com.google.api.client.extensions.android.http.AndroidHttp;
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential;
import com.google.api.client.http.FileContent;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.services.drive.Drive;
import com.google.api.services.drive.DriveScopes;
import com.google.api.services.drive.model.File;
import com.google.api.services.drive.model.FileList;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * ══════════════════════════════════════════════════════════════════════════
 * DriveManager - FINAL WORKING VERSION
 * ══════════════════════════════════════════════════════════════════════════
 *
 * USES: GoogleAccountCredential - the CORRECT Android approach!
 * NO TOKEN EXCHANGE NEEDED - handles OAuth automatically
 */
public class DriveManager {

    private static final String TAG = "DriveManager";
    private static final String APP_FOLDER_NAME = "WeddingCraft";

    public static final String MIME_JSON = "application/json";
    public static final String MIME_DB = "application/x-sqlite3";
    public static final String MIME_IMAGE = "image/*";
    public static final String MIME_PDF = "application/pdf";

    private final Context context;
    private final ExecutorService executorService;
    private Drive driveService;
    private String appFolderId;
    private String userEmail;

    public DriveManager(Context context) {
        this.context = context.getApplicationContext();
        this.executorService = Executors.newFixedThreadPool(3);
        initializeDriveService();
    }

    private void initializeDriveService() {
        try {
            GoogleSignInAccount account = GoogleSignIn.getLastSignedInAccount(context);

            if (account == null) {
                Log.e(TAG, "❌ No Google account signed in");
                return;
            }

            if (account.getAccount() == null) {
                Log.e(TAG, "❌ Account object is null");
                return;
            }

            userEmail = account.getEmail();

            Log.d(TAG, "=== INITIALIZING DRIVE ===");
            Log.d(TAG, "User: " + account.getDisplayName());
            Log.d(TAG, "Email: " + userEmail);

            GoogleAccountCredential credential = GoogleAccountCredential.usingOAuth2(
                    context,
                    Collections.singleton(DriveScopes.DRIVE_FILE)
            );

            credential.setSelectedAccount(account.getAccount());

            driveService = new Drive.Builder(
                    AndroidHttp.newCompatibleTransport(),
                    new GsonFactory(),
                    credential
            )
                    .setApplicationName("WeddingCraft")
                    .build();

            Log.i(TAG, "✅ Drive initialized");

        } catch (Exception e) {
            Log.e(TAG, "❌ Init failed", e);
        }
    }

    public boolean isReady() {
        boolean ready = driveService != null && userEmail != null;
        if (!ready && driveService == null) {
            initializeDriveService();
            ready = driveService != null && userEmail != null;
        }
        return ready;
    }

    public String getUserEmail() {
        return userEmail;
    }

    private String getOrCreateAppFolder() throws IOException {
        if (appFolderId != null) return appFolderId;

        String query = "mimeType='application/vnd.google-apps.folder' and name='" + APP_FOLDER_NAME + "' and trashed=false";
        FileList result = driveService.files().list().setQ(query).setSpaces("drive").setFields("files(id, name)").execute();

        if (!result.getFiles().isEmpty()) {
            appFolderId = result.getFiles().get(0).getId();
            Log.i(TAG, "Found folder: " + appFolderId);
            return appFolderId;
        }

        File folder = new File();
        folder.setName(APP_FOLDER_NAME);
        folder.setMimeType("application/vnd.google-apps.folder");
        folder = driveService.files().create(folder).setFields("id").execute();

        appFolderId = folder.getId();
        Log.i(TAG, "Created folder: " + appFolderId);
        return appFolderId;
    }

    public void uploadFile(@NonNull java.io.File localFile, @NonNull String mimeType, @NonNull UploadCallback callback) {
        executorService.execute(() -> {
            try {
                if (!isReady()) {
                    callback.onError(new Exception("Not signed in"));
                    return;
                }

                String folderId = getOrCreateAppFolder();
                String existingId = findFileByName(localFile.getName(), folderId);

                File metadata = new File();
                metadata.setName(localFile.getName());
                metadata.setParents(Collections.singletonList(folderId));
                FileContent content = new FileContent(mimeType, localFile);

                File uploaded = existingId != null
                        ? driveService.files().update(existingId, metadata, content).setFields("id, name").execute()
                        : driveService.files().create(metadata, content).setFields("id, name").execute();

                Log.i(TAG, "✅ " + (existingId != null ? "Updated" : "Uploaded") + ": " + uploaded.getName());
                callback.onSuccess(uploaded.getId(), uploaded.getName());

            } catch (Exception e) {
                Log.e(TAG, "❌ Upload failed", e);
                callback.onError(e);
            }
        });
    }

    public void downloadFile(@NonNull String fileId, @NonNull java.io.File dest, @NonNull DownloadCallback callback) {
        executorService.execute(() -> {
            try {
                if (!isReady()) {
                    callback.onError(new Exception("Not signed in"));
                    return;
                }

                File meta = driveService.files().get(fileId).setFields("name").execute();
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                driveService.files().get(fileId).executeMediaAndDownloadTo(out);

                try (OutputStream fos = new FileOutputStream(dest)) {
                    out.writeTo(fos);
                }

                Log.i(TAG, "✅ Downloaded: " + meta.getName());
                callback.onSuccess(meta.getName(), dest);

            } catch (Exception e) {
                Log.e(TAG, "❌ Download failed", e);
                callback.onError(e);
            }
        });
    }

    public void syncUp(@NonNull List<java.io.File> files, @NonNull SyncCallback callback) {
        executorService.execute(() -> {
            try {
                if (!isReady()) {
                    callback.onError(new Exception("Not signed in"));
                    return;
                }

                String folderId = getOrCreateAppFolder();
                int total = files.size(), uploaded = 0, updated = 0, failed = 0;
                List<String> failedFiles = new ArrayList<>();

                for (java.io.File f : files) {
                    try {
                        String existingId = findFileByName(f.getName(), folderId);
                        File meta = new File();
                        meta.setName(f.getName());
                        meta.setParents(Collections.singletonList(folderId));
                        FileContent content = new FileContent(getMimeType(f), f);

                        if (existingId != null) {
                            driveService.files().update(existingId, meta, content).execute();
                            updated++;
                        } else {
                            driveService.files().create(meta, content).execute();
                            uploaded++;
                        }

                        callback.onProgress(uploaded + updated, total, f.getName());

                    } catch (Exception e) {
                        failed++;
                        failedFiles.add(f.getName());
                    }
                }

                callback.onComplete(new SyncResult(uploaded + updated, failed, uploaded, updated, failedFiles));

            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }

    public void syncDown(@NonNull java.io.File dir, @NonNull SyncCallback callback) {
        executorService.execute(() -> {
            try {
                if (!isReady()) {
                    callback.onError(new Exception("Not signed in"));
                    return;
                }

                if (!dir.exists()) dir.mkdirs();
                String folderId = getOrCreateAppFolder();

                FileList result = driveService.files().list()
                        .setQ("'" + folderId + "' in parents and trashed=false")
                        .setFields("files(id, name, mimeType)")
                        .execute();

                int total = result.getFiles().size(), downloaded = 0, failed = 0;
                List<String> failedFiles = new ArrayList<>();

                for (File f : result.getFiles()) {
                    if ("application/vnd.google-apps.folder".equals(f.getMimeType())) continue;

                    try {
                        java.io.File local = new java.io.File(dir, f.getName());
                        ByteArrayOutputStream out = new ByteArrayOutputStream();
                        driveService.files().get(f.getId()).executeMediaAndDownloadTo(out);

                        try (OutputStream fos = new FileOutputStream(local)) {
                            out.writeTo(fos);
                        }

                        downloaded++;
                        callback.onProgress(downloaded, total, f.getName());

                    } catch (Exception e) {
                        failed++;
                        failedFiles.add(f.getName());
                    }
                }

                callback.onComplete(new SyncResult(downloaded, failed, downloaded, 0, failedFiles));

            } catch (Exception e) {
                callback.onError(e);
            }
        });
    }

    private String findFileByName(String name, String folderId) throws IOException {
        FileList result = driveService.files().list()
                .setQ("name='" + name + "' and '" + folderId + "' in parents and trashed=false")
                .setFields("files(id)")
                .execute();
        return !result.getFiles().isEmpty() ? result.getFiles().get(0).getId() : null;
    }

    private String getMimeType(java.io.File f) {
        String n = f.getName().toLowerCase();
        if (n.endsWith(".json")) return MIME_JSON;
        if (n.endsWith(".db")) return MIME_DB;
        if (n.endsWith(".png") || n.endsWith(".jpg")) return MIME_IMAGE;
        if (n.endsWith(".pdf")) return MIME_PDF;
        return "application/octet-stream";
    }

    public void shutdown() {
        executorService.shutdown();
    }

    public interface UploadCallback {
        void onSuccess(String fileId, String fileName);
        void onError(Exception e);
    }

    public interface DownloadCallback {
        void onSuccess(String fileName, java.io.File localFile);
        void onError(Exception e);
    }

    public interface SyncCallback {
        void onProgress(int completed, int total, String currentFile);
        void onComplete(SyncResult result);
        void onError(Exception e);
    }

    public static class SyncResult {
        public final int successful, failed, uploaded, updated;
        public final List<String> failedFiles;

        public SyncResult(int successful, int failed, int uploaded, int updated, List<String> failedFiles) {
            this.successful = successful;
            this.failed = failed;
            this.uploaded = uploaded;
            this.updated = updated;
            this.failedFiles = failedFiles;
        }

        public String getSummary() {
            return String.format("✅ %d successful, ❌ %d failed", successful, failed);
        }
    }
}