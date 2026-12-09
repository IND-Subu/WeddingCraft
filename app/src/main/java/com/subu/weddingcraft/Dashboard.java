package com.subu.weddingcraft;

import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.navigation.NavigationView;
import com.google.android.material.textfield.TextInputEditText;
import com.subu.weddingcraft.Helper.DashboardHelper;
import com.subu.weddingcraft.Helper.WedCardDirScanner;
import com.subu.weddingcraft.Login.Login;
import com.subu.weddingcraft.Login.SessionManager;
import com.subu.weddingcraft.Managers.DriveManager;
import com.subu.weddingcraft.cardviews.BudgetActivity;
import com.subu.weddingcraft.cardviews.GuestListActivity;
import com.subu.weddingcraft.cardviews.MyCards;
import com.subu.weddingcraft.cardviews.TimelineActivity;
import com.subu.weddingcraft.cardviews.VendorsActivity;
import com.subu.weddingcraft.cardviews.Venues;
import com.subu.weddingcraft.db.WeddingDatabase;

import java.io.File;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Dashboard extends BaseActivity {
    private static final String TAG = "Dashboard";
    DashboardHelper dashboardHelper = new DashboardHelper();
    WedCardDirScanner scanner;
    SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setBaseContentView(R.layout.activity_dashboard);

        session = new SessionManager(this);

        setupToolbars();
        setupFloatingToolbar();
        setupBottomNavigationView();
        setWelcomeText();
        setupCardView();
        setupUserDetails();

        scanner = new WedCardDirScanner();
    }

    @SuppressLint("SetTextI18n")
    private void setupToolbars() {
        DrawerLayout drawerLayout = findViewById(R.id.dashboard_drawer_layout);
        Toolbar toolbar = findViewById(R.id.dashboard_toolbar);
        setSupportActionBar(toolbar);

        toolbar.setNavigationOnClickListener(v -> drawerLayout.openDrawer(GravityCompat.START));

        NavigationView navigationView = findViewById(R.id.dashboard_navigation_view);
        View headerView = navigationView.getHeaderView(0);

        TextView headerUserName = headerView.findViewById(R.id.userName);
        TextView headerUserEmail = headerView.findViewById(R.id.emailId);
        TextView headerLogoutText = findViewById(R.id.headerLogoutText);

        SessionManager sessionManager = new SessionManager(this);

        if (sessionManager.isLoggedIn()) {
            headerUserName.setText(dashboardHelper.capitalizeWords(sessionManager.getName()));
            headerUserEmail.setText(sessionManager.getEmail());
            headerLogoutText.setText("Log Out");
        } else {
            headerUserName.setText("Welcome, User");
            headerUserEmail.setText("Login first");
            headerLogoutText.setText("Log In");
        }

        findViewById(R.id.add_new_card).setOnClickListener(v -> {
            Intent intent = new Intent(Dashboard.this, WedCardEditorActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.my_cards).setOnClickListener(v -> {
            Intent intent = new Intent(Dashboard.this, MyCards.class);
            startActivity(intent);
        });
        findViewById(R.id.shareApp).setOnClickListener(v -> dashboardHelper.shareApp(this));
        findViewById(R.id.settings).setOnClickListener(v -> {
            Intent intent = new Intent(Dashboard.this, SettingsActivity.class);
            startActivity(intent);
        });
        findViewById(R.id.logout_button).setOnClickListener(v -> Executors.newSingleThreadExecutor().execute(() -> {
            if (sessionManager.isLoggedIn()) sessionManager.logout();
            runOnUiThread(() -> {
                Intent loginIntent = new Intent(Dashboard.this, Login.class);
                loginIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(loginIntent);
                finish();
            });
        }));
    }

    private void setupFloatingToolbar() {
        FloatingActionButton floatingToolbar = findViewById(R.id.fab_create);
        floatingToolbar.setOnClickListener(v -> {
            Intent intent = new Intent(Dashboard.this, WedCardEditorActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
        });

    }

    private void setupBottomNavigationView() {
        BottomNavigationView bottomView = findViewById(R.id.bottomNavigation);
        bottomView.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                return true;
            } else if (id == R.id.nav_create) {
                Intent intent = new Intent(Dashboard.this, WedCardEditorActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                return true;
            } else return id == R.id.nav_profile;
        });
    }

    @SuppressLint("SetTextI18n")
    private void setWelcomeText() {
        SharedPreferences prefs = getSharedPreferences("wedding_prefs", MODE_PRIVATE);

        // Setup event details in dashboard main card
        TextView welcomeText = findViewById(R.id.dashboardWelcomeText);
        String eventTitle = prefs.getString("eventTitle", null);

        if (eventTitle != null) {
            welcomeText.setText(eventTitle);
        }

        welcomeText.setOnLongClickListener(v -> {

            AlertDialog.Builder builder = new AlertDialog.Builder(this);
            View view = getLayoutInflater().inflate(R.layout.dashboard_welcome_text_dialog, null);
            builder.setView(view);
            builder.setPositiveButton("OK", null);
            builder.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss());

            AlertDialog dialog = builder.create();
            dialog.show();

            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v1 -> {

                TextInputEditText dashboardTitle = view.findViewById(R.id.dashboardEventTitle);
                TextInputEditText dashboardTitleType = view.findViewById(R.id.dashboardEventType);

                String title = dashboardTitle.getText() != null
                        ? dashboardTitle.getText().toString().trim()
                        : "";

                String titleType = dashboardTitleType.getText() != null
                        ? dashboardTitleType.getText().toString().trim()
                        : "";

                if (title.isEmpty()) {
                    dashboardTitle.setError("Enter event title");
                    return;
                }

                if (titleType.isEmpty()) {
                    dashboardTitleType.setError("Enter event type");
                    return;
                }

                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("eventTitle", title);
                editor.putString("eventTitleType", titleType);
                editor.apply();

                welcomeText.setText(title);
                dialog.dismiss();
            });

            return true;
        });


        // Setup event date in dashboard main card
        TextView eventDateView = findViewById(R.id.eventDate);
        String eventDate = prefs.getString("wedding_date", null);
        if (eventDate != null) {
            eventDateView.setText(eventDate);
        }
    }

    private void setupCardView() {
        // set per card details like invitation count, guest list count
        initiateCardProperties();
        dashboardHelper.applyCardClickAnimation(findViewById(R.id.card_invitations), () -> {
            Intent intent = new Intent(Dashboard.this, Venues.class);
            startActivity(intent);
        });

        dashboardHelper.applyCardClickAnimation(findViewById(R.id.card_timeline), () -> {
            Intent intent = new Intent(Dashboard.this, TimelineActivity.class);
            startActivity(intent);
        });
        dashboardHelper.applyCardClickAnimation(findViewById(R.id.card_guest_list), () -> {
            Intent intent = new Intent(Dashboard.this, GuestListActivity.class);
            startActivity(intent);
        });
        dashboardHelper.applyCardClickAnimation(findViewById(R.id.card_budget), () -> {
            Intent intent = new Intent(Dashboard.this, BudgetActivity.class);
            startActivity(intent);
        });
        dashboardHelper.applyCardClickAnimation(findViewById(R.id.card_vendors), () -> {
            Intent intent = new Intent(Dashboard.this, VendorsActivity.class);
            startActivity(intent);
        });
        dashboardHelper.applyCardClickAnimation(findViewById(R.id.dashboard_my_cards), () -> {
            Intent intent = new Intent(Dashboard.this, MyCards.class);
            startActivity(intent);
        });
    }

    @SuppressLint("SetTextI18n")
    private void setupUserDetails() {
        // TODO: Implement user details GAuth0
    }

    @SuppressLint("SetTextI18n")
    private void initiateCardProperties() {
        // implement my card badge count
        File myCardDir = new File(Environment.getExternalStorageDirectory(), "Android/media/com.weddingcraft/My Cards");
        if (myCardDir.exists()) {
            String cardCount = String.valueOf(Objects.requireNonNull(myCardDir.listFiles()).length);
            TextView cardCountText = findViewById(R.id.mycard_count_badge);
            cardCountText.setText(cardCount);
        }

        // Implement received invitation badge count
        File receivedCards = new File(Environment.getExternalStorageDirectory(), "Android/media/com.weddingcraft/Received Cards");
        if (!receivedCards.exists()) receivedCards.mkdirs();
        if (receivedCards.exists()) {
            String cardCount = String.valueOf(Objects.requireNonNull(receivedCards.listFiles()).length);
            TextView cardCountBadge = findViewById(R.id.invitation_count_badge);
            TextView cardCountText = findViewById(R.id.invitation_count);
            cardCountBadge.setText(cardCount);
            cardCountText.setText(cardCount + " invitations received");
        }

        // Implement Timeline card countdown time
        String eventDate = getSharedPreferences("wedding_prefs", MODE_PRIVATE).getString("wedding_date", null);
        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        if (eventDate != null) {
            try {
                Date countDownDate = sdf.parse(eventDate);
                if (countDownDate != null) {
                    long diff = countDownDate.getTime() - System.currentTimeMillis();
                    if (diff > 0) {
                        long days = TimeUnit.MILLISECONDS.toDays(diff);
                        TextView countDownTextView = findViewById(R.id.dashboardTimeLineCounter);

                        switch ((int) days) {
                            case 0:
                                countDownTextView.setTextColor(Color.BLUE);
                                countDownTextView.setText("Today");
                                break;
                            case 1:
                                countDownTextView.setTextColor(Color.RED);
                                countDownTextView.setText("Tomorrow");
                                break;
                            case 5:
                                countDownTextView.setTextColor(Color.RED);
                                countDownTextView.setText("In 5 days");
                                break;
                            case 10:
                                countDownTextView.setText("In 10 days");
                                break;
                            default:
                                countDownTextView.setText(days + " days left");
                                break;
                        }
                    }
                }
            } catch (ParseException e) {
                Log.e(TAG, "Error parsing wedding date", e);
            }
        }

        // Implement guest counts
        Executors.newSingleThreadExecutor().execute(() -> {
            int confirmedAttendees = WeddingDatabase.getInstance(this).guestDao().getConfirmedAttendeeCount();
            TextView guestCount = findViewById(R.id.dashboardGuestCount);
            runOnUiThread(() -> guestCount.setText(confirmedAttendees + " Guests confirmed"));
        });

        // Implement dashboard budget amount view
        Executors.newSingleThreadExecutor().execute(() -> {
            int totalBudget = (int) WeddingDatabase.getInstance(this).budgetDao().getTotalActualBudget();
            TextView budgetAmountView = findViewById(R.id.dashboardBudgetAmount);
            runOnUiThread(() -> budgetAmountView.setText(totalBudget + " Spent"));
        });

        // Implement dashboard vendor count
        Executors.newSingleThreadExecutor().execute(() -> {
            int vendorCount = WeddingDatabase.getInstance(this).vendorDao().getTotalVendorCount();
            TextView vendorCountView = findViewById(R.id.dashboardVendorCount);
            runOnUiThread(() -> vendorCountView.setText(vendorCount + " Vendors"));
        });
    }
}