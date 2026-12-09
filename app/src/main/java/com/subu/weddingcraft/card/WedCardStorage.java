package com.subu.weddingcraft.card;

import android.content.ContentResolver;
import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

/**
 * Private storage and import operations for .wedcard files.
 * <p>
 * This class intentionally has no dependency on WeddingDatabase or the other
 * wedding-planning models. A single catalogue/repository can be added later.
 */
public final class WedCardStorage {

    private static final long MAX_IMPORT_BYTES = 50L * 1024L * 1024L;

    private final Context appContext;
    private final File rootDir;
    private final File createdDir;
    private final File receivedDir;
    private final File stagingDir;

    public WedCardStorage(@NonNull Context context) throws IOException {
        appContext = context.getApplicationContext();
        rootDir = new File(appContext.getFilesDir(), "wedcard");
        createdDir = new File(rootDir, "created");
        receivedDir = new File(rootDir, "received");
        stagingDir = new File(rootDir, "staging");

        ensureDirectory(createdDir);
        ensureDirectory(receivedDir);
        ensureDirectory(stagingDir);
    }

    private static boolean isInside(File file, File directory) throws IOException {
        String filePath = file.getCanonicalPath();
        String dirPath = directory.getCanonicalPath() + File.separator;
        return filePath.startsWith(dirPath);
    }

    private static void moveAtomically(File source, File destination) throws IOException {
        try {
            Files.move(source.toPath(), destination.toPath(),
                    StandardCopyOption.ATOMIC_MOVE);
        } catch (java.nio.file.AtomicMoveNotSupportedException e) {
            Files.move(source.toPath(), destination.toPath());
        }
    }

    private static void ensureDirectory(File directory) throws IOException {
        if (!directory.exists() && !directory.mkdirs()) {
            throw new IOException("Cannot create private card directory");
        }
        if (!directory.isDirectory()) {
            throw new IOException("Card storage path is not a directory");
        }
    }

    public File getCreatedDirectory() {
        return createdDir;
    }

    public File getReceivedDirectory() {
        return receivedDir;
    }


    public ImportResult importFromFile(@NonNull File source)
            throws Exception {

        File stagedFile = new File(
                stagingDir,
                UUID.randomUUID() + ".part"
        );

        try {
            try (InputStream input = new java.io.FileInputStream(source);
                 FileOutputStream output = new FileOutputStream(stagedFile)) {

                byte[] buffer = new byte[16 * 1024];
                int count;
                long total = 0;

                while ((count = input.read(buffer)) != -1) {
                    total += count;

                    if (total > MAX_IMPORT_BYTES) {
                        throw new IOException("Invitation exceeds 50 MB");
                    }

                    output.write(buffer, 0, count);
                }

                output.flush();
                output.getFD().sync();
            }

            WedCardFormat.ParsedCard incoming =
                    WedCardFormat.read(stagedFile);

            File duplicate = findByPayloadHash(
                    incoming.payloadSha256
            );

            if (duplicate != null) {
                WedCardFormat.ParsedCard existing =
                        WedCardFormat.read(duplicate);

                return new ImportResult(
                        duplicate,
                        existing,
                        true,
                        isInside(duplicate, createdDir)
                );
            }

            File destination = new File(
                    receivedDir,
                    UUID.randomUUID() + ".wedcard"
            );

            moveAtomically(stagedFile, destination);

            WedCardFormat.ParsedCard finalized =
                    WedCardFormat.read(destination);

            return new ImportResult(
                    destination,
                    finalized,
                    false,
                    false
            );

        } finally {
            if (stagedFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                stagedFile.delete();
            }
        }
    }
    /**
     * Copies an incoming content URI to private staging, validates it, performs
     * global duplicate detection, then atomically moves a new card to received/.
     */
    public ImportResult importFromUri(@NonNull Uri uri) throws Exception {
        File stagedFile = new File(stagingDir, UUID.randomUUID() + ".part");
        boolean staged = false;

        try {
            copyIncomingUri(uri, stagedFile);
            staged = true;

            WedCardFormat.ParsedCard incoming = WedCardFormat.read(stagedFile);

            File duplicate = findByPayloadHash(incoming.payloadSha256);
            if (duplicate != null) {
                WedCardFormat.ParsedCard existing = WedCardFormat.read(duplicate);
                boolean isCreated = isInside(duplicate, createdDir);
                return new ImportResult(duplicate, existing, true, isCreated);
            }

            String id = UUID.randomUUID().toString();
            File destination = new File(receivedDir, id + ".wedcard");

            moveAtomically(stagedFile, destination);
            staged = false;

            // Validate the finalized destination as a final integrity check.
            WedCardFormat.ParsedCard finalized = WedCardFormat.read(destination);
            return new ImportResult(destination, finalized, false, false);

        } finally {
            if (stagedFile.exists()) {
                //noinspection ResultOfMethodCallIgnored
                stagedFile.delete();
            }
        }
    }

    private void copyIncomingUri(@NonNull Uri uri, @NonNull File destination)
            throws Exception {
        ContentResolver resolver = appContext.getContentResolver();
        InputStream input = resolver.openInputStream(uri);
        if (input == null) throw new IOException("Cannot open the shared file");

        long total = 0L;
        try (InputStream in = input;
             FileOutputStream out = new FileOutputStream(destination)) {
            byte[] buffer = new byte[16 * 1024];
            int count;
            while ((count = in.read(buffer)) != -1) {
                total += count;
                if (total > MAX_IMPORT_BYTES) {
                    throw new IOException("The invitation file is larger than 50 MB");
                }
                out.write(buffer, 0, count);
            }
            out.flush();
            out.getFD().sync();
        }

        if (total < 9) throw new IOException("The shared file is empty or incomplete");
    }

    private File findByPayloadHash(String hash) throws Exception {
        File match = findInDirectory(createdDir, hash);
        if (match != null) return match;
        return findInDirectory(receivedDir, hash);
    }

    private File findInDirectory(File directory, String hash) throws Exception {
        File[] files = directory.listFiles((dir, name) ->
                name.toLowerCase(java.util.Locale.US).endsWith(".wedcard"));
        if (files == null) return null;

        for (File file : files) {
            try {
                WedCardFormat.ParsedCard parsed = WedCardFormat.read(file);
                if (hash.equals(parsed.payloadSha256)) return file;
            } catch (Exception ignored) {
                // Invalid or old unrelated files are not treated as duplicates.
            }
        }
        return null;
    }

    public static final class ImportResult {
        public final File file;
        public final WedCardFormat.ParsedCard parsedCard;
        public final boolean duplicate;
        public final boolean existingCreatedCard;

        ImportResult(File file, WedCardFormat.ParsedCard parsedCard,
                     boolean duplicate, boolean existingCreatedCard) {
            this.file = file;
            this.parsedCard = parsedCard;
            this.duplicate = duplicate;
            this.existingCreatedCard = existingCreatedCard;
        }
    }
}
