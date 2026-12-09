package com.subu.weddingcraft.card;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;
import android.text.TextUtils;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/**
 * Discovers indexed hybrid WeddingCraft PDF invitations and imports their
 * embedded WCD1 cards into private storage.
 * <p>
 * Run scan() on a worker thread. MediaStore visibility is controlled by
 * Android's scoped-storage rules; this is a best-effort discovery mechanism,
 * not a replacement for incoming intents or SAF.
 */
public final class WedCardMediaStoreScanner {
    private static final String PDF_MIME = "application/pdf";
    private static final long MAX_PDF_BYTES = 100L * 1024L * 1024L;
    private static final long MAX_WCD1_BYTES = 50L * 1024L * 1024L;
    private static final String MY_CARDS_FOLDER = "my cards";

    private WedCardMediaStoreScanner() {
    }

    /**
     * Scans MediaStore.Files for indexed PDFs. Call from an Executor/thread,
     * never from the UI thread.
     */
    @NonNull
    public static ScanResult scan(@NonNull Context context) {
        Context app = context.getApplicationContext();
        ScanResult result = new ScanResult();
        WedCardStorage storage;
        try {
            storage = new WedCardStorage(app);
        } catch (Exception e) {
            result.failed++;
            return result;
        }

        ContentResolver resolver = app.getContentResolver();
        Uri collection = MediaStore.Files.getContentUri("external");
        String[] projection;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            projection = new String[]{
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.MIME_TYPE,
                    MediaStore.MediaColumns.SIZE,
                    MediaStore.MediaColumns.RELATIVE_PATH
            };
        } else {
            projection = new String[]{
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.MIME_TYPE,
                    MediaStore.MediaColumns.SIZE
            };
        }

        String selection = "(" + MediaStore.MediaColumns.MIME_TYPE + "=? OR "
                + MediaStore.MediaColumns.MIME_TYPE + "=? OR "
                + MediaStore.MediaColumns.MIME_TYPE + " IS NULL) AND "
                + MediaStore.MediaColumns.DISPLAY_NAME + " LIKE ?";
        String[] selectionArgs = new String[]{PDF_MIME, "application/octet-stream", "%.pdf"};
        String sortOrder = MediaStore.MediaColumns.DATE_ADDED + " DESC";

        try (Cursor cursor = resolver.query(collection, projection, selection,
                selectionArgs, sortOrder)) {
            if (cursor == null) return result;

            int idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID);
            int nameCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME);
            int sizeCol = cursor.getColumnIndex(MediaStore.MediaColumns.SIZE);
            int pathCol = cursor.getColumnIndex(MediaStore.MediaColumns.RELATIVE_PATH);

            while (cursor.moveToNext()) {
                result.pdfsSeen++;
                String displayName = cursor.getString(nameCol);
                String relativePath = pathCol >= 0 && !cursor.isNull(pathCol)
                        ? cursor.getString(pathCol) : null;

                if (isMyCardsPath(relativePath, displayName)) {
                    result.skippedMyCards++;
                    continue;
                }

                long size = sizeCol >= 0 && !cursor.isNull(sizeCol)
                        ? cursor.getLong(sizeCol) : -1L;
                if (size > MAX_PDF_BYTES) {
                    result.skippedInvalidOrUnrelated++;
                    continue;
                }

                long mediaId = cursor.getLong(idCol);
                Uri pdfUri = ContentUris.withAppendedId(collection, mediaId);
                try {
                    processPdf(app, resolver, storage, pdfUri, displayName, result);
                } catch (Exception e) {
                    result.failed++;
                }
            }
        } catch (SecurityException e) {
            // Android may restrict visibility of documents owned by other apps.
            result.failed++;
        } catch (Exception e) {
            result.failed++;
        }
        return result;
    }

    private static boolean isMyCardsPath(String relativePath, String displayName) {
        if (relativePath != null) {
            String normalized = relativePath.replace('\\', '/').toLowerCase(Locale.US);
            if (normalized.contains("/" + MY_CARDS_FOLDER + "/")
                    || normalized.endsWith("/" + MY_CARDS_FOLDER + "/")) {
                return true;
            }
        }
        // A private files/wedcard/created directory is normally not in MediaStore.
        // This filename check is only an extra guard; payload-hash duplicate
        // detection below is the authoritative My Cards exclusion.
        return displayName != null
                && displayName.toLowerCase(Locale.US).startsWith("my cards/");
    }

    private static void processPdf(Context context, ContentResolver resolver,
                                   WedCardStorage storage, Uri pdfUri,
                                   String displayName, ScanResult result) throws Exception {
        File staging = new File(storage.getReceivedDirectory().getParentFile(), "staging");
        if (!staging.exists() && !staging.mkdirs()) {
            throw new IOException("Cannot create PDF staging directory");
        }

        String token = java.util.UUID.randomUUID().toString();
        File stagedPdf = new File(staging, token + ".pdf.part");
        File extractedWcd1 = new File(staging, token + ".wedcard.part");
        File stagedPdfFinal = null;

        try {
            copyUriBounded(resolver, pdfUri, stagedPdf, MAX_PDF_BYTES);

            // Only PDFs carrying the WeddingCraft attachment are candidates.
            if (!HybridPdfCard.extractWcd1(context, stagedPdf, extractedWcd1)) {
                result.skippedInvalidOrUnrelated++;
                return;
            }
            if (!extractedWcd1.isFile() || extractedWcd1.length() <= 0L
                    || extractedWcd1.length() > MAX_WCD1_BYTES) {
                result.skippedInvalidOrUnrelated++;
                return;
            }

            // importFromFile validates WCD1 and checks payload hashes in both
            // created/ and received/. A created match must never be re-received.
            WedCardStorage.ImportResult imported = storage.importFromFile(extractedWcd1);
            if (imported.existingCreatedCard) {
                result.skippedCreatedDuplicates++;
                return;
            }

            String hash = imported.parsedCard.payloadSha256;
            if (TextUtils.isEmpty(hash)) {
                result.failed++;
                return;
            }

            File receivedDir = storage.getReceivedDirectory();
            File pdfDestination = new File(receivedDir, hash + ".pdf");
            if (pdfDestination.isFile() && pdfDestination.length() > 0L) {
                result.alreadyReceived++;
                return;
            }

            stagedPdfFinal = new File(staging, token + ".pdf");
            if (!stagedPdf.renameTo(stagedPdfFinal)) {
                copyFile(stagedPdf, stagedPdfFinal, MAX_PDF_BYTES);
            }
            if (!stagedPdfFinal.renameTo(pdfDestination)) {
                // Do not overwrite an existing received PDF; another scan may
                // have completed the same payload concurrently.
                if (!pdfDestination.isFile()) {
                    throw new IOException("Cannot move hybrid PDF into received storage");
                }
            }

            if (imported.duplicate) result.alreadyReceived++;
            else result.imported++;
        } finally {
            deleteQuietly(stagedPdf);
            deleteQuietly(extractedWcd1);
            deleteQuietly(stagedPdfFinal);
        }
    }

    private static void copyUriBounded(ContentResolver resolver, Uri uri,
                                       File destination, long maxBytes) throws IOException {
        InputStream input = resolver.openInputStream(uri);
        if (input == null) throw new IOException("Cannot open MediaStore PDF");
        try (InputStream in = input; FileOutputStream out = new FileOutputStream(destination)) {
            byte[] buffer = new byte[16 * 1024];
            long total = 0L;
            int count;
            while ((count = in.read(buffer)) != -1) {
                total += count;
                if (total > maxBytes) throw new IOException("PDF exceeds size limit");
                out.write(buffer, 0, count);
            }
            out.flush();
            out.getFD().sync();
        }
        if (destination.length() < 5L) throw new IOException("Incomplete PDF");
    }

    private static void copyFile(File source, File destination, long maxBytes) throws IOException {
        try (InputStream in = new java.io.FileInputStream(source);
             FileOutputStream out = new FileOutputStream(destination)) {
            byte[] buffer = new byte[16 * 1024];
            long total = 0L;
            int count;
            while ((count = in.read(buffer)) != -1) {
                total += count;
                if (total > maxBytes) throw new IOException("PDF exceeds size limit");
                out.write(buffer, 0, count);
            }
            out.flush();
            out.getFD().sync();
        }
    }

    private static void deleteQuietly(File file) {
        if (file != null && file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    /**
     * Summary of one scan.
     */
    public static final class ScanResult {
        public int pdfsSeen;
        public int imported;
        public int alreadyReceived;
        public int skippedMyCards;
        public int skippedInvalidOrUnrelated;
        public int skippedCreatedDuplicates;
        public int failed;
    }
}
