package com.subu.weddingcraft.cardviews;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.Helper.WedCardDirScanner;
import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.CardCatalog;
import com.subu.weddingcraft.CardViewerActivity;
import com.subu.weddingcraft.MyApp;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.WedCardEditorActivity;
import com.subu.weddingcraft.adapters.MyCardsAdapter;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * MyCards - Shows wedding cards created by the user
 * Scans entire storage except Received folder
 */
public class MyCards extends BaseActivity {

    private static final String TAG = "MyCards";

    private final List<CardCatalog> cardList = new ArrayList<>();
    private final MyCardsAdapter.OnItemClickListener listener = position -> {
        CardCatalog card = cardList.get(position);
        File file = card.getWedCardFile();

        if (file != null && file.exists()) {
            Intent intent = new Intent(this, CardViewerActivity.class);
            intent.putExtra("wedCardPath", file.getAbsolutePath());
            startActivity(intent);
        } else {
            Toast.makeText(this, "Wedding card file not found", Toast.LENGTH_SHORT).show();
        }
    };
    private MyCardsAdapter adapter;
    private LinearLayout emptyCardContainer;
    private TextView emptyCardTitle;
    private ProgressBar progressBar;
    private WedCardDirScanner scanner;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.open_activity_my_cards);

        Toolbar toolbar = findViewById(R.id.my_cards_toolBar);
        RecyclerView recyclerView = findViewById(R.id.myCards_recyclerView);
        progressBar = findViewById(R.id.myCardProgressBar);
        emptyCardContainer = findViewById(R.id.emptyDraftContainer);
        emptyCardTitle = findViewById(R.id.emptyDraftTitle);

        scanner = new WedCardDirScanner();

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v ->
                getOnBackPressedDispatcher().onBackPressed());

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MyCardsAdapter(this, cardList, listener);
        recyclerView.setAdapter(adapter);

        loadWedCards();
        setupCTA();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadWedCards();
    }

    @SuppressLint({"SetTextI18n", "notifyDataSetChanged"})
    private void loadWedCards() {
        progressBar.setVisibility(View.VISIBLE);
        emptyCardContainer.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                File scanFolder = new File(getApplicationContext().getFilesDir(),
                        "wedcard/created"
                );
                Log.d(TAG, "Path: "+ scanFolder);
                List<CardCatalog> foundCards = scanner.scanHybridPdfFolder(scanFolder, this);

                runOnUiThread(() -> {
                    cardList.clear();
                    cardList.addAll(foundCards);
                    adapter.notifyDataSetChanged();
                    progressBar.setVisibility(View.GONE);
                    emptyCardContainer.setVisibility(cardList.isEmpty() ? View.VISIBLE : View.GONE);
                });

            } catch (Exception e) {
                Log.e(TAG, "Failed to load cards", e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    emptyCardTitle.setText("Error loading cards");
                    emptyCardContainer.setVisibility(View.VISIBLE);
                });
            }

        }).start();
    }

    private void setupCTA() {
        findViewById(R.id.emptyDraftAction).setOnClickListener(v ->
                startActivity(new Intent(this, WedCardEditorActivity.class)));
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        return super.onOptionsItemSelected(item);
    }
}
