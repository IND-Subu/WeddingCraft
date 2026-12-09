package com.subu.weddingcraft.Helper;

import android.content.Context;
import android.net.Uri;
import android.util.Log;

import com.subu.weddingcraft.CardCatalog;
import com.subu.weddingcraft.card.HybridPdfCard;
import com.subu.weddingcraft.card.WedCardFormat;

import org.json.JSONObject;

import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class WedCardDirScanner {
    private static final String TAG = "WedCardDirScanner";

    /** Scans WeddingCraft hybrid PDFs in the private created-card directory. */
    public List<CardCatalog> scanHybridPdfFolder(File folder, Context context) {
        List<CardCatalog> cards = new ArrayList<>();
        if (folder == null || !folder.exists()) return cards;
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".pdf"));
        if (files == null) return cards;

        for (File pdf : files) {
            File extracted = new File(context.getCacheDir(), "scan_" + System.nanoTime() + ".wedcard");

            try {
                if (!HybridPdfCard.extractWcd1(context, pdf, extracted)) continue;
                WedCardFormat.ParsedCard parsed = WedCardFormat.read(extracted);
                cards.add(new CardCatalog(parsed.metadata.name, parsed.metadata.eventDate, pdf, Uri.fromFile(pdf)));
            } catch (Exception e) {
                Log.w(TAG, "Skipping invalid WeddingCraft PDF: " + pdf.getName(), e);
            } finally {
                //noinspection ResultOfMethodCallIgnored
                extracted.delete();
            }
        }
        return cards;
    }

    public List<CardCatalog> scanSpecificFolder(File folder) {

        List<CardCatalog> cards = new ArrayList<>();

        if (folder == null || !folder.exists()) return cards;

        File[] files = folder.listFiles((dir, name) -> name.endsWith(".wedcard"));
        if (files == null) return cards;

        for (File file : files) {

            try (DataInputStream in = new DataInputStream(new FileInputStream(file))) {

                // ---- MAGIC ----
                byte[] magicBytes = new byte[4];
                in.readFully(magicBytes);

                String magic = new String(magicBytes);
                Log.d(TAG, "Magic: " + magic);

                if (!"WCD1".equals(magic)) {
                    Log.w(TAG, "Not a valid wedcard: " + file.getName());
                    continue;
                }

                // ---- VERSION ----
                int version = in.readUnsignedByte();
                Log.d(TAG, "Version: " + version);

                // ---- METADATA LENGTH ----
                int metaLength = in.readInt();

                // ---- METADATA JSON ----
                byte[] metaBytes = new byte[metaLength];
                in.readFully(metaBytes);

                String metadataJson = new String(metaBytes, StandardCharsets.UTF_8);
                Log.d(TAG, "Metadata: " + metadataJson);

                JSONObject meta = new JSONObject(metadataJson);

                String name = meta.optString("name", file.getName());
                String eventDate = meta.optString("eventDate", "");

                CardCatalog card = new CardCatalog(
                        name,
                        eventDate,
                        file,
                        Uri.fromFile(file)
                );

                cards.add(card);

            } catch (Exception e) {
                Log.e(TAG, "Invalid WedCard: " + file.getName(), e);
            }
        }
        return cards;
    }
}
