package com.subu.weddingcraft;

import android.annotation.SuppressLint;
import android.content.ClipData;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.subu.weddingcraft.card.HybridPdfCard;
import com.subu.weddingcraft.card.WedCardStorage;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImportActivity extends BaseActivity {

    private final ExecutorService importExecutor = Executors.newSingleThreadExecutor();
    private TextView statusText;
    private ProgressBar progressBar;
    private boolean importInProgress;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_import);

        statusText = findViewById(R.id.statusText);
        progressBar = findViewById(R.id.venueImportProgressBar);

        handleIncomingIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        handleIncomingIntent(intent);
    }

    @SuppressLint("SetTextI18n")
    private void handleIncomingIntent(@Nullable Intent incomingIntent) {
        if (importInProgress) {
            showError("An invitation is already being imported");
            return;
        }

        Uri uri = extractSingleUri(incomingIntent);
        if (uri == null) {
            showError("No supported invitation file was shared");
            finishAfterDelay();
            return;
        }

        importInProgress = true;
        progressBar.setVisibility(View.VISIBLE);
        statusText.setText("Checking invitation…");

        importExecutor.execute(() -> {
            File incomingFile = null;
            File extractedCard = null;

            try {
                incomingFile = new File(
                        getCacheDir(),
                        "incoming_" + System.nanoTime()
                );

                extractedCard = new File(
                        getCacheDir(),
                        "extracted_" + System.nanoTime() + ".wedcard"
                );

                copyUriToFile(uri, incomingFile);

                String fileType = detectFileType(incomingFile);

                if ("PDF".equals(fileType)) {

                    boolean extracted = HybridPdfCard.extractWcd1(
                            getApplicationContext(),
                            incomingFile,
                            extractedCard
                    );

                    if (!extracted) {
                        throw new IllegalArgumentException(
                                "This PDF does not contain a WeddingCraft invitation"
                        );
                    }

                    // Import the extracted WCD1 attachment.
                    WedCardStorage storage =
                            new WedCardStorage(getApplicationContext());

                    WedCardStorage.ImportResult result =
                            storage.importFromFile(extractedCard);

                    runOnUiThread(() -> openCard(
                            result.file,
                            result.duplicate,
                            result.existingCreatedCard
                    ));

                } else if ("WCD1".equals(fileType)) {

                    WedCardStorage storage =
                            new WedCardStorage(getApplicationContext());

                    WedCardStorage.ImportResult result =
                            storage.importFromUri(uri);

                    runOnUiThread(() -> openCard(
                            result.file,
                            result.duplicate,
                            result.existingCreatedCard
                    ));

                } else {
                    throw new IllegalArgumentException(
                            "Unsupported file format"
                    );
                }

            } catch (Exception e) {

                android.util.Log.e(
                        "ImportActivity",
                        "Invitation import failed",
                        e
                );

                runOnUiThread(() -> {
                    importInProgress = false;
                    showError(userMessage(e));
                    finishAfterDelay();
                });

            } finally {
                if (incomingFile != null) incomingFile.delete();
                if (extractedCard != null) extractedCard.delete();
            }
        });
    }

    /**
     * Supports VIEW, SEND/EXTRA_STREAM and SEND/ClipData. A shared URI is
     * copied immediately, so persistable URI permission is not required.
     */
    @Nullable
    private Uri extractSingleUri(@Nullable Intent intent) {
        if (intent == null) return null;

        String action = intent.getAction();
        Set<Uri> candidates = new LinkedHashSet<>();

        if (Intent.ACTION_VIEW.equals(action)) {
            if (intent.getData() != null) candidates.add(intent.getData());
        } else if (Intent.ACTION_SEND.equals(action)) {
            Uri stream = getStreamUri(intent);
            if (stream != null) candidates.add(stream);

            ClipData clipData = intent.getClipData();
            if (clipData != null) {
                for (int i = 0; i < clipData.getItemCount(); i++) {
                    Uri itemUri = clipData.getItemAt(i).getUri();
                    if (itemUri != null) candidates.add(itemUri);
                }
            }
        }

        // The current product workflow imports one card per open/share action.
        return candidates.size() == 1 ? candidates.iterator().next() : null;
    }

    @SuppressWarnings("deprecation")
    @Nullable
    private Uri getStreamUri(Intent intent) {
        Object value = intent.getParcelableExtra(Intent.EXTRA_STREAM);
        return value instanceof Uri ? (Uri) value : null;
    }

    private void openCard(java.io.File file, boolean duplicate,
                          boolean existingCreatedCard) {
        progressBar.setVisibility(View.GONE);
        statusText.setText(duplicate ? "Invitation already exists" : "Invitation imported");

        Intent viewerIntent = new Intent(this, CardViewerActivity.class);
        // Kept for this integration step; the viewer will move to card IDs next.
        viewerIntent.putExtra("wedCardPath", file.getAbsolutePath());
        viewerIntent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        startActivity(viewerIntent);
        finish();
    }

    private void showError(String message) {
        statusText.setText(message);
        progressBar.setVisibility(View.GONE);
    }

    private void finishAfterDelay() {
        statusText.postDelayed(this::finish, 1400);
    }

    private void copyUriToFile(Uri uri, File destination)
            throws Exception {

        try (InputStream input =
                     getContentResolver().openInputStream(uri);
             FileOutputStream output =
                     new FileOutputStream(destination)) {

            if (input == null) {
                throw new IOException("Unable to open incoming file");
            }

            byte[] buffer = new byte[8192];
            int count;
            long total = 0;

            while ((count = input.read(buffer)) != -1) {
                total += count;

                if (total > 55L * 1024L * 1024L) {
                    throw new IOException("File exceeds maximum size");
                }

                output.write(buffer, 0, count);
            }

            output.flush();
            output.getFD().sync();
        }
    }

    private String detectFileType(File file) throws Exception {

        byte[] header = new byte[8];

        try (InputStream input = new java.io.FileInputStream(file)) {
            if (input.read(header) < 4) {
                throw new IOException("Incomplete file");
            }
        }

        if (header[0] == 'W'
                && header[1] == 'C'
                && header[2] == 'D'
                && header[3] == '1') {
            return "WCD1";
        }

        if (header[0] == '%'
                && header[1] == 'P'
                && header[2] == 'D'
                && header[3] == 'F'
                && header[4] == '-') {
            return "PDF";
        }

        return "UNKNOWN";
    }
    private String userMessage(Exception error) {
        String message = error.getMessage();
        if (message == null || message.trim().isEmpty()) {
            return "This invitation could not be opened";
        }
        if (message.contains("hash mismatch") || message.contains("Not a WCD1")) {
            return "This is not a valid WeddingCraft invitation";
        }
        return message;
    }

    @Override
    protected void onDestroy() {
        importExecutor.shutdown();
        super.onDestroy();
    }
}
