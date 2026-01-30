package com.subu.Helper;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.viewpager2.widget.ViewPager2;

import com.google.gson.Gson;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.WedCard;

import java.io.ByteArrayOutputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

public class CardViewerActivity extends AppCompatActivity {
    ViewPager2 viewPager;
    HashMap<String, Bitmap> imageMap = new HashMap<>();
    WedCard wedCardData;
    private static final String TAG = "CardViewerActivity";
    private boolean isImageOnlyCard = false; // For cards created in visual editor

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_card_viewer);

        Log.d(TAG, "CardViewerActivity created");
        Log.d(TAG, "Received wedCardPath: " + getIntent().getStringExtra("wedCardPath"));

        viewPager = findViewById(R.id.fold_view_pager);
        viewPager.setPageTransformer(new FoldPageTransformer());

        String wedCardPath = getIntent().getStringExtra("wedCardPath");
        if (wedCardPath != null) {
            loadAndDisplayWedCard(wedCardPath);
        }
    }

    private void loadAndDisplayWedCard(String wedCardPath) {
        new Thread(() -> {
            try (ZipInputStream zis = new ZipInputStream(Files.newInputStream(Paths.get(wedCardPath)))) {
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    if (entry.getName().equalsIgnoreCase("card.json")){
                        wedCardData = new Gson().fromJson(new InputStreamReader(zis), WedCard.class);

                        // Check if this is an image-only card (visual editor card)
                        if (wedCardData != null && wedCardData.folds != null) {
                            boolean hasEmptyBlocks = true;
                            for (WedCard.Fold fold : wedCardData.folds) {
                                if (fold.blocks != null && !fold.blocks.isEmpty()) {
                                    for (WedCard.Block block : fold.blocks) {
                                        if (block.content != null && !block.content.trim().isEmpty()) {
                                            hasEmptyBlocks = false;
                                            break;
                                        }
                                    }
                                }
                            }
                            isImageOnlyCard = hasEmptyBlocks;
                        }

                    } else if (entry.getName().startsWith("images/") &&
                            (entry.getName().endsWith(".jpg") || entry.getName().endsWith(".png"))) {
                        ByteArrayOutputStream baos = new ByteArrayOutputStream();
                        byte[] buffer = new byte[1024];
                        int count;
                        while ((count = zis.read(buffer)) != -1) {
                            baos.write(buffer, 0, count);
                        }
                        Bitmap bitmap = BitmapFactory.decodeByteArray(baos.toByteArray(), 0, baos.size());
                        imageMap.put(entry.getName(), bitmap);
                    }
                }

                runOnUiThread(() -> {
                    if (wedCardData != null && wedCardData.folds != null && !imageMap.isEmpty()) {
                        Toolbar cardViewerToolBar = findViewById(R.id.card_viewer_toolBar);
                        cardViewerToolBar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

                        // Use appropriate adapter based on card type
                        if (isImageOnlyCard) {
                            // For visual editor cards - show only images
                            viewPager.setAdapter(new ImageOnlyPagerAdapter(this, wedCardData.folds, imageMap));
                        } else {
                            // For form-generated cards - show images with text overlay
                            viewPager.setAdapter(new FoldPagerAdapter(this, wedCardData.folds, imageMap));
                        }
                    } else if (!imageMap.isEmpty()) {
                        // Fallback: if we have images but no proper card.json, show images only
                        Log.w(TAG, "No proper card data, showing images only");
                        Toast.makeText(this, "Showing card preview", Toast.LENGTH_SHORT).show();

                        // Create minimal folds structure for images
                        wedCardData = new WedCard();
                        wedCardData.folds = new java.util.ArrayList<>();

                        String[] foldNames = {"front", "left", "right", "back"};
                        for (String foldName : foldNames) {
                            String imagePath = "images/" + foldName + ".jpg";
                            if (imageMap.containsKey(imagePath)) {
                                WedCard.Fold fold = new WedCard.Fold();
                                fold.fold = foldName;
                                fold.image = imagePath;
                                fold.blocks = new java.util.ArrayList<>();
                                wedCardData.folds.add(fold);
                            }
                        }

                        if (!wedCardData.folds.isEmpty()) {
                            Toolbar cardViewerToolBar = findViewById(R.id.card_viewer_toolBar);
                            cardViewerToolBar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
                            viewPager.setAdapter(new ImageOnlyPagerAdapter(this, wedCardData.folds, imageMap));
                        } else {
                            Toast.makeText(this, "Error: No pages found in wedding card", Toast.LENGTH_LONG).show();
                            finish();
                        }
                    } else {
                        Log.e(TAG, "No images found in the wed card");
                        Toast.makeText(this, "Error: No pages found in wedding card", Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "Error loading and displaying wed card", e);
                runOnUiThread(() -> {
                    Toast.makeText(this, "Error loading card: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    finish();
                });
            }
        }).start();
    }
}