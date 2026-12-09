package com.subu.weddingcraft.card;

import org.json.JSONArray;
import org.json.JSONObject;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/** WCD1 container reader/writer. Hash is SHA-256 of the embedded ZIP payload. */
public final class WedCardFormat {
    public static final String MIME_TYPE = "application/vnd.weddingcraft.wedcard";
    private static final byte[] MAGIC = {'W','C','D','1'};
    private static final int VERSION = 1;
    private static final int MAX_FILE_BYTES = 50 * 1024 * 1024;
    private static final int MAX_METADATA_BYTES = 64 * 1024;
    private static final int MAX_ZIP_ENTRIES = 32;
    private static final long MAX_UNCOMPRESSED_BYTES = 100L * 1024L * 1024L;
    private static final int MAX_CARD_JSON_BYTES = 512 * 1024;

    private WedCardFormat() {}

    public static final class CardMetadata {
        public final String name, eventDate, payloadSha256;
        public final long createdAt;
        CardMetadata(String name, String eventDate, long createdAt, String hash) {
            this.name = name; this.eventDate = eventDate;
            this.createdAt = createdAt; this.payloadSha256 = hash;
        }
    }

    public static final class ParsedCard {
        public final CardMetadata metadata;
        public final JSONObject cardJson;
        public final String payloadSha256;
        public final long fileSizeBytes;
        ParsedCard(CardMetadata m, JSONObject json, String hash, long size) {
            metadata = m; cardJson = json; payloadSha256 = hash; fileSizeBytes = size;
        }
    }

    /** Wrap an existing ZIP payload in the existing WCD1 v1 container. */
    public static ParsedCard write(File zipPayload, File destination,
                                   String name, String eventDate) throws Exception {
        if (zipPayload == null || !zipPayload.isFile()
                || zipPayload.length() <= 0 || zipPayload.length() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("ZIP payload is missing or too large");
        }

        String hash = sha256(zipPayload);
        long createdAt = System.currentTimeMillis();
        JSONObject meta = new JSONObject();
        meta.put("name", safeName(name));
        meta.put("eventDate", eventDate == null ? "" : eventDate);
        meta.put("createdAt", createdAt);
        meta.put("hash", hash); // legacy key retained
        meta.put("payload_sha256", hash);

        byte[] metaBytes = meta.toString().getBytes(StandardCharsets.UTF_8);
        if (metaBytes.length > MAX_METADATA_BYTES) {
            throw new IllegalArgumentException("Metadata is too large");
        }

        File parent = destination.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IOException("Cannot create destination directory");
        }
        File temp = new File(parent, destination.getName() + ".part");

        try (FileOutputStream fos = new FileOutputStream(temp);
             DataOutputStream out = new DataOutputStream(fos);
             FileInputStream in = new FileInputStream(zipPayload)) {
            out.write(MAGIC);
            out.writeByte(VERSION);
            out.writeInt(metaBytes.length);
            out.write(metaBytes);
            byte[] buffer = new byte[8192];
            int n;
            while ((n = in.read(buffer)) != -1) out.write(buffer, 0, n);
            out.flush();
            fos.getFD().sync();
        } catch (Exception e) {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            throw e;
        }

        if (destination.exists() && !destination.delete()) {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            throw new IOException("Cannot replace destination");
        }
        if (!temp.renameTo(destination)) {
            //noinspection ResultOfMethodCallIgnored
            temp.delete();
            throw new IOException("Cannot finalize card file");
        }
        return read(destination);
    }

    /** Fully validate the wrapper, hash, ZIP structure, JSON and referenced images. */
    public static ParsedCard read(File file) throws Exception {
        if (file == null || !file.isFile()
                || file.length() < 9 || file.length() > MAX_FILE_BYTES) {
            throw new IllegalArgumentException("Card file size or path is invalid");
        }

        byte[] bytes = new byte[(int) file.length()];
        try (FileInputStream in = new FileInputStream(file)) {
            int offset = 0, n;
            while (offset < bytes.length) {
                n = in.read(bytes, offset, bytes.length - offset);
                if (n < 0) throw new EOFException("Truncated card file");
                offset += n;
            }
        }

        for (int i = 0; i < MAGIC.length; i++) {
            if (bytes[i] != MAGIC[i]) throw new IllegalArgumentException("Not a WCD1 card");
        }
        int version = bytes[4] & 0xff;
        if (version != VERSION) throw new IllegalArgumentException("Unsupported WCD1 version");

        int metaLength = ((bytes[5] & 255) << 24) | ((bytes[6] & 255) << 16)
                | ((bytes[7] & 255) << 8) | (bytes[8] & 255);
        if (metaLength <= 0 || metaLength > MAX_METADATA_BYTES
                || 9L + metaLength >= bytes.length) {
            throw new IllegalArgumentException("Invalid metadata length");
        }

        JSONObject meta = new JSONObject(new String(bytes, 9, metaLength, StandardCharsets.UTF_8));
        int payloadOffset = 9 + metaLength;
        byte[] payload = Arrays.copyOfRange(bytes, payloadOffset, bytes.length);
        String actualHash = sha256(payload);
        String expectedHash = meta.optString("payload_sha256", meta.optString("hash", ""));
        if (expectedHash.isEmpty() || !actualHash.equalsIgnoreCase(expectedHash)) {
            throw new IllegalArgumentException("Card payload hash mismatch");
        }

        JSONObject cardJson = validateZip(payload);
        CardMetadata metadata = new CardMetadata(
                safeName(meta.optString("name", "Invitation")),
                meta.optString("eventDate", ""),
                meta.optLong("createdAt", 0L), actualHash);
        return new ParsedCard(metadata, cardJson, actualHash, file.length());
    }

    private static JSONObject validateZip(byte[] payload) throws Exception {
        Set<String> names = new HashSet<>();
        JSONObject cardJson = null;
        long expanded = 0;
        int countEntries = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(payload))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                if (++countEntries > MAX_ZIP_ENTRIES) throw new IllegalArgumentException("Too many ZIP entries");
                String path = entry.getName();
                validatePath(path);
                if (!names.add(path)) throw new IllegalArgumentException("Duplicate ZIP entry");

                if (!entry.isDirectory()) {
                    ByteArrayOutputStream jsonOut = "card.json".equals(path)
                            ? new ByteArrayOutputStream() : null;
                    long entrySize = 0;
                    int n;
                    while ((n = zip.read(buffer)) != -1) {
                        entrySize += n;
                        expanded += n;
                        if (expanded > MAX_UNCOMPRESSED_BYTES) {
                            throw new IllegalArgumentException("Expanded card exceeds size limit");
                        }
                        if (jsonOut != null) {
                            if (entrySize > MAX_CARD_JSON_BYTES) throw new IllegalArgumentException("card.json too large");
                            jsonOut.write(buffer, 0, n);
                        }
                    }
                    if (jsonOut != null) {
                        cardJson = new JSONObject(new String(jsonOut.toByteArray(), StandardCharsets.UTF_8));
                    }
                }
                zip.closeEntry();
            }
        }

        if (cardJson == null) throw new IllegalArgumentException("card.json is missing");
        JSONArray folds = cardJson.optJSONArray("folds");
        if (folds == null || folds.length() == 0 || folds.length() > 4) {
            throw new IllegalArgumentException("Invalid fold list");
        }
        for (int i = 0; i < folds.length(); i++) {
            JSONObject fold = folds.optJSONObject(i);
            if (fold == null) throw new IllegalArgumentException("Invalid fold object");
            String image = fold.optString("image", "");
            validatePath(image);
            if (!image.startsWith("images/") || !names.contains(image)) {
                throw new IllegalArgumentException("Referenced fold image is missing");
            }
        }
        return cardJson;
    }

    private static void validatePath(String path) {
        if (path == null || path.isEmpty() || path.startsWith("/") || path.contains("\\")
                || path.equals("..") || path.contains("../") || path.contains("/..")
                || path.contains(":")) {
            throw new IllegalArgumentException("Unsafe ZIP entry path");
        }
        if (!"card.json".equals(path) && !path.startsWith("images/")) {
            throw new IllegalArgumentException("Unexpected ZIP entry");
        }
    }

    private static String sha256(File file) throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[8192]; int n;
            while ((n = in.read(buffer)) != -1) digest.update(buffer, 0, n);
        }
        return hex(digest.digest());
    }

    private static String sha256(byte[] data) throws Exception {
        return hex(MessageDigest.getInstance("SHA-256").digest(data));
    }

    private static String hex(byte[] data) {
        StringBuilder out = new StringBuilder(data.length * 2);
        for (byte b : data) out.append(String.format(Locale.US, "%02x", b & 255));
        return out.toString();
    }

    private static String safeName(String value) {
        String name = value == null ? "" : value.trim();
        name = name.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (name.isEmpty()) name = "Invitation";
        return name.length() > 100 ? name.substring(0, 100) : name;
    }
}
