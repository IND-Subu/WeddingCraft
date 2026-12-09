package com.subu.weddingcraft;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.widget.Toolbar;
import androidx.viewpager2.widget.ViewPager2;

import com.google.gson.Gson;
import com.subu.weddingcraft.Helper.FoldPageTransformer;
import com.subu.weddingcraft.Helper.editor.ImageOnlyPagerAdapter;
import com.subu.weddingcraft.card.HybridPdfCard;
import com.subu.weddingcraft.card.WedCardFormat;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.Locale;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class CardViewerActivity extends BaseActivity {
    private static final String TAG = "CardViewerActivity";
    ViewPager2 viewPager;
    HashMap<String, Bitmap> imageMap = new HashMap<>();
    WedCard wedCardData;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_card_viewer);

        Log.d(TAG, "Received wedCardPath: " + getIntent().getStringExtra("wedCardPath"));

        viewPager = findViewById(R.id.fold_view_pager);
        viewPager.setPageTransformer(new FoldPageTransformer());

        String wedCardPath = getIntent().getStringExtra("wedCardPath");
        if (wedCardPath != null) {
            loadAndDisplayWedCard(wedCardPath);
        }
    }

    private void loadAndDisplayWedCard(String cardPath) {
        new Thread(() -> {
            File extractedCard = null;
            try {
                File source = new File(cardPath);
                File wcd1File = source;

                if (source.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")){
                    extractedCard = new File(getCacheDir(), "viewer_"+ System.nanoTime() + ".wedcard");
                    if (!HybridPdfCard.extractWcd1(this, source, extractedCard)) {
                        throw new IllegalArgumentException("This PDF does not contain a WeddingCraft card");
                    }
                    wcd1File = extractedCard;

                }
                // Validate the complete WCD1 container before parsing its ZIP payload.
                WedCardFormat.read(wcd1File);
                try (RandomAccessFile raf = new RandomAccessFile(wcd1File, "r")) {
                    byte[] magicBytes = new byte[4];
                    raf.readFully(magicBytes);
                    if (!"WCD1".equals(new String(magicBytes, java.nio.charset.StandardCharsets.US_ASCII))) {
                        throw new IllegalArgumentException("Invalid WeddingCraft card");
                    }
                    int version = raf.readUnsignedByte();
                    if (version != 1) throw new IllegalArgumentException("Unsupported card version");
                    int metaLength = raf.readInt();
                    raf.seek(9L + metaLength);

                    try (ZipInputStream zis = new ZipInputStream(new FileInputStream(raf.getFD()))) {
                        ZipEntry entry;
                        while ((entry = zis.getNextEntry()) != null) {
                            if ("card.json".equals(entry.getName())) {
                                wedCardData = new Gson().fromJson(
                                        new InputStreamReader(zis, java.nio.charset.StandardCharsets.UTF_8),
                                        WedCard.class);
                            } else if (entry.getName().startsWith("images/")
                                    && (entry.getName().endsWith(".jpg") || entry.getName().endsWith(".png"))) {
                                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                                byte[] buffer = new byte[8192];
                                int count;
                                while ((count = zis.read(buffer)) != -1) baos.write(buffer, 0, count);
                                Bitmap bitmap = BitmapFactory.decodeByteArray(
                                        baos.toByteArray(), 0, baos.size());
                                if (bitmap != null) imageMap.put(entry.getName(), bitmap);
                            }
                            zis.closeEntry();
                        }
                    }
                }
                runOnUiThread(this::displayCard);
            } catch (Exception e) {
                Log.e(TAG, "Error loading WeddingCraft card", e);
                runOnUiThread(() -> {
                    showToast("Unable to open WeddingCraft invitation");
                    finish();
                });
            } finally {
                if (extractedCard != null && extractedCard.exists()) {
                    //noinspection ResultOfMethodCallIgnored
                    extractedCard.delete();
                }
            }
        }).start();
    }

    private void displayCard() {
        if (wedCardData != null && wedCardData.folds != null && !imageMap.isEmpty()) {
            Toolbar toolbar = findViewById(R.id.card_viewer_toolBar);
            toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
            viewPager.setAdapter(new ImageOnlyPagerAdapter(this, wedCardData.folds, imageMap));
        } else {
            showToast("Error: No pages found in wedding card");
            finish();
        }
    }
}