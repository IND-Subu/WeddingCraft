package com.subu.weddingcraft.Helper.editor.managers;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;
import android.util.Log;
import android.widget.FrameLayout;

import com.subu.weddingcraft.card.HybridPdfCard;
import com.subu.weddingcraft.card.WedCardFormat;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Handles all export logic: PDF creation and .WedCard zip file creation.
 * <p>
 * The Activity remains responsible for:
 * – Iterating folds and calling captureFold()
 * – Passing the resulting bitmap map to this manager
 * – Triggering post-export navigation
 */
public class ExportManager {
    private static final String TAG = "ExportManager";
    private static final String[] FOLD_NAMES = {"front", "left", "right", "back"};
    private static final String[] FOLD_TYPES = {"cover", "content", "content", "back"};


    private final Context context;
    private final String eventType;

    public ExportManager(Context context, String eventType) {
        this.context = context;
        this.eventType = eventType != null ? eventType : "Custom";
    }

    /**
     * Captures the current state of the given canvas to a Bitmap.
     * Returns null on failure (logs the error).
     */
    public Bitmap captureFold(FrameLayout canvas) {
        try {
            canvas.setDrawingCacheEnabled(true);
            canvas.buildDrawingCache();
            Bitmap cache = canvas.getDrawingCache();
            if (cache == null) return null;
            Bitmap result = Bitmap.createBitmap(cache);
            canvas.setDrawingCacheEnabled(false);
            return result;
        } catch (Exception e) {
            Log.e(TAG, "Failed to capture fold", e);
            canvas.setDrawingCacheEnabled(false);
            return null;
        }
    }

    public void exportHybridPdf(HashMap<String, Bitmap> foldBitmaps,
                                String requestedName,
                                String eventDate,
                                ExportCallback callback) {
        File zipFile = null;
        File wcd1File = null;
        File pdfFile = null;
        File finalFile = null;
        try {
            validateFoldBitmaps(foldBitmaps);
            String safeName = safeName(requestedName);
            File workDir = new File(context.getCacheDir(), "hybrid_pdf_work");
            if (!workDir.exists() && !workDir.mkdirs()) {
                throw new java.io.IOException("Cannot create export work directory");
            }
            long stamp = System.currentTimeMillis();
            zipFile = new File(workDir, "card_" + stamp + ".zip");
            wcd1File = new File(workDir, "card_" + stamp + ".wedcard");
            pdfFile = new File(workDir, "card_" + stamp + ".pdf");

            buildWcd1Payload(foldBitmaps, zipFile);
            WedCardFormat.write(zipFile, wcd1File, safeName, eventDate);
            buildPreviewPdf(foldBitmaps, pdfFile);
            HybridPdfCard.attachWcd1(context, pdfFile, wcd1File);

            // Validate the attachment round-trip before publishing the PDF.
            File roundTrip = new File(workDir, "roundtrip_" + stamp + ".wedcard");
            try {
                if (!HybridPdfCard.extractWcd1(context, pdfFile, roundTrip)) {
                    throw new java.io.IOException("Hybrid PDF attachment is missing");
                }
                WedCardFormat.read(roundTrip);
            } finally {
                //noinspection ResultOfMethodCallIgnored
                roundTrip.delete();
            }

            File outputDir = new File(context.getFilesDir(), "wedcard/created");
            if (!outputDir.exists() && !outputDir.mkdirs()) {
                throw new java.io.IOException("Cannot create private card directory");
            }
            finalFile = uniquePdfFile(outputDir, safeName);
            File part = new File(outputDir, finalFile.getName() + ".part");
            copyFile(pdfFile, part);
            if (!part.renameTo(finalFile)) {
                //noinspection ResultOfMethodCallIgnored
                part.delete();
                throw new java.io.IOException("Cannot finalize hybrid PDF");
            }

            if (callback != null) {
                Log.d(TAG, "file generated at "+outputDir);
                callback.onSuccess();
            }
        } catch (Exception e) {
            Log.e(TAG, "Hybrid PDF export failed", e);
            if (callback != null) callback.onFailure();
        } finally {
            deleteQuietly(zipFile);
            deleteQuietly(wcd1File);
            deleteQuietly(pdfFile);
        }
    }

    private void validateFoldBitmaps(HashMap<String, Bitmap> bitmaps) {
        if (bitmaps == null) throw new IllegalArgumentException("Fold images are missing");
        for (String fold : FOLD_NAMES) {
            Bitmap bitmap = bitmaps.get(fold);
            if (bitmap == null || bitmap.isRecycled() || bitmap.getWidth() <= 0 || bitmap.getHeight() <= 0) {
                throw new IllegalArgumentException("Missing or invalid fold image: " + fold);
            }
        }
    }

    private void buildWcd1Payload(HashMap<String, Bitmap> bitmaps, File destination) throws Exception {
        JSONObject cardJson = new JSONObject();
        cardJson.put("event_type", eventType);
        JSONArray folds = new JSONArray();
        for (int i = 0; i < FOLD_NAMES.length; i++) {
            JSONObject fold = new JSONObject();
            fold.put("fold", FOLD_NAMES[i]);
            fold.put("type", FOLD_TYPES[i]);
            fold.put("image", "images/" + FOLD_NAMES[i] + ".jpg");
            JSONArray blocks = new JSONArray();
            JSONObject block = new JSONObject();
            block.put("type", "text");
            block.put("content", "");
            blocks.put(block);
            fold.put("blocks", blocks);
            folds.put(fold);
        }
        cardJson.put("folds", folds);
        cardJson.put("created", System.currentTimeMillis());

        try (ZipOutputStream zip = new ZipOutputStream(new BufferedOutputStream(new FileOutputStream(destination)))) {
            zip.putNextEntry(new ZipEntry("card.json"));
            zip.write(cardJson.toString(4).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            for (String fold : FOLD_NAMES) {
                ByteArrayOutputStream image = new ByteArrayOutputStream();
                if (!bitmaps.get(fold).compress(Bitmap.CompressFormat.JPEG, 90, image)) {
                    throw new java.io.IOException("Cannot encode fold image: " + fold);
                }
                zip.putNextEntry(new ZipEntry("images/" + fold + ".jpg"));
                image.writeTo(zip);
                zip.closeEntry();
            }
        }
    }

    private void buildPreviewPdf(HashMap<String, Bitmap> bitmaps, File destination) throws Exception {
        PdfDocument pdf = new PdfDocument();
        try {
            for (int i = 0; i < FOLD_NAMES.length; i++) {
                Bitmap bitmap = bitmaps.get(FOLD_NAMES[i]);
                PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(
                        bitmap.getWidth(), bitmap.getHeight(), i + 1).create();
                PdfDocument.Page page = pdf.startPage(info);
                Canvas canvas = page.getCanvas();
                canvas.drawBitmap(bitmap, 0f, 0f, null);
                pdf.finishPage(page);
            }
            try (FileOutputStream output = new FileOutputStream(destination)) {
                pdf.writeTo(output);
                output.getFD().sync();
            }
        } finally {
            pdf.close();
        }
    }

    private static File uniquePdfFile(File directory, String name) {
        File candidate = new File(directory, name + ".pdf");
        int suffix = 1;
        while (candidate.exists()) candidate = new File(directory, name + "_" + suffix++ + ".pdf");
        return candidate;
    }

    private static String safeName(String input) {
        String value = input == null ? "" : input.trim();
        value = value.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (value.isEmpty()) value = "Invitation";
        return value.length() > 100 ? value.substring(0, 100) : value;
    }

    private static void copyFile(File source, File destination) throws Exception {
        try (java.io.FileInputStream input = new java.io.FileInputStream(source);
             FileOutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[8192];
            int count;
            while ((count = input.read(buffer)) != -1) output.write(buffer, 0, count);
            output.getFD().sync();
        }
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists() && !file.delete()) {
            Log.w(TAG, "Could not delete temporary file: " + file.getAbsolutePath());
        }
    }

    /**
     * Called after a successful .wedcard save.
     */
    public interface ExportCallback {
        void onSuccess();

        void onFailure();
    }
}