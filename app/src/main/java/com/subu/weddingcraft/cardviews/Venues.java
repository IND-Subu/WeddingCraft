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

import androidx.annotation.NonNull;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.subu.weddingcraft.BaseActivity;
import com.subu.weddingcraft.CardCatalog;
import com.subu.weddingcraft.CardViewerActivity;
import com.subu.weddingcraft.Helper.WedCardDirScanner;
import com.subu.weddingcraft.Managers.DriveManager;
import com.subu.weddingcraft.R;
import com.subu.weddingcraft.adapters.VenuesViewAdapter;
import com.subu.weddingcraft.card.WedCardMediaStoreScanner;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Venues - Shows received wedding invitations
 * Uses MANAGE_EXTERNAL_STORAGE for system-wide scanning
 */
public class Venues extends BaseActivity {
    private static final String TAG = "Venues";
    private final List<CardCatalog> cardList = new ArrayList<>();
    private final VenuesViewAdapter.OnItemClickListener listener = position -> {
        CardCatalog clickedCard = cardList.get(position);
        File file = clickedCard.getWedCardFile();

        if (file != null && file.exists()) {
            Intent intent = new Intent(Venues.this, CardViewerActivity.class);
            intent.putExtra("wedCardPath", file.getAbsolutePath());
            startActivity(intent);
        } else {
            Log.e(TAG, "File not found: " + (file != null ? file.getAbsolutePath() : "null"));
        }
    };
    private final List<File> localFiles = new ArrayList<>();
    private VenuesViewAdapter adapter;
    private LinearLayout emptyVenuesContainer;
    private TextView emptyVenuesTitle;
    private ProgressBar progressBar;
    private WedCardDirScanner scanner;
    private File receivedDir;
    private List<CardCatalog> foundCards;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_venues);

        // Initialize views
        emptyVenuesContainer = findViewById(R.id.emptyVenuesContainer);
        emptyVenuesTitle = findViewById(R.id.emptyVenuesTitle);

        scanner = new WedCardDirScanner();
        DriveManager driveManager = new DriveManager(this);

        Toolbar toolbar = findViewById(R.id.venuesToolBar);
        RecyclerView recyclerView = findViewById(R.id.venues_recyclerView);
        progressBar = findViewById(R.id.venuesProgressBar);

        setSupportActionBar(toolbar);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new VenuesViewAdapter(this, cardList, listener);
        recyclerView.setAdapter(adapter);

        // scan for wedcard through MediaStore ApI
        scanForInvitations();
        // Load invitations
//        loadInvitations();

        if (driveManager.isReady()) {
            Log.d(TAG, "Drive Manager is ready to sync");
            driveManager.syncUp(localFiles, new DriveManager.SyncCallback() {
                @Override
                public void onProgress(int completed, int total, String currentFile) {
                    runOnUiThread(()->showLoading());
                }

                @Override
                public void onComplete(DriveManager.SyncResult result) {
                    runOnUiThread(()->showToast("Sync completed"));
                }

                @Override
                public void onError(Exception e) {
                    runOnUiThread(()->showToast("Sync failed: "+e.getMessage()));
                }
            });
        } else Log.e(TAG, "Drive Manager is not ready");
    }

    private void scanForInvitations() {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        executor.execute(()->{
            WedCardMediaStoreScanner.ScanResult result = WedCardMediaStoreScanner.scan(this);

            runOnUiThread(()->{
                progressBar.setVisibility(View.GONE);
                emptyVenuesContainer.setVisibility(View.GONE);
                if (result.failed > 0) {
                    emptyVenuesTitle.setText("Error loading cards");
                    emptyVenuesContainer.setVisibility(View.VISIBLE);
                }
                else if (result.pdfsSeen == 0) {
                    emptyVenuesTitle.setText("No cards founjjd");
                    emptyVenuesContainer.setVisibility(View.VISIBLE);
                }
                else {
                    emptyVenuesContainer.setVisibility(View.GONE);
                    loadInvitations();
                }
            });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadInvitations();
    }

    @SuppressLint({"SetTextI18n", "NotifyDataSetChanged"})
    private void loadInvitations() {
        progressBar.setVisibility(View.VISIBLE);
        emptyVenuesContainer.setVisibility(View.GONE);

        new Thread(() -> {
            try {
                receivedDir = new File(Environment.getExternalStorageDirectory(), "Android/media/com.subu.weddingcraft/received");

                foundCards = scanner.scanSpecificFolder(receivedDir);
                if (foundCards != null) {
                    for (CardCatalog card : foundCards) {
                        File file = card.getWedCardFile();
                        if (file != null) {
                            localFiles.add(file);
                        }
                    }
                }

                runOnUiThread(() -> {
                    cardList.clear();
                    cardList.addAll(foundCards);
                    adapter.notifyDataSetChanged();
                    progressBar.setVisibility(View.GONE);
                    emptyVenuesContainer.setVisibility(cardList.isEmpty() ? View.VISIBLE : View.GONE);
                });

            } catch (Exception e) {
                Log.e(TAG, "Error loading invitations", e);
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    emptyVenuesTitle.setText("Error loading cards");
                    emptyVenuesContainer.setVisibility(View.VISIBLE);
                });
            }
        }).start();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.searchCard) {
            // TODO: implement search functionality
        }
        if (id == R.id.filterCard) {
            // TODO: implement filter functionality
        }
        if (id == R.id.venuesMenuImport) {
            // TODO: delete this function
        }
        return super.onOptionsItemSelected(item);
    }
}