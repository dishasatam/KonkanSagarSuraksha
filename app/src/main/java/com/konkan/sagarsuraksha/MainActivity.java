package com.konkan.sagarsuraksha;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.LinearInterpolator;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.konkan.sagarsuraksha.adapter.AlertCarouselAdapter;
import com.konkan.sagarsuraksha.adapter.BeachAdapter;
import com.konkan.sagarsuraksha.data.BeachDatabase;
import com.konkan.sagarsuraksha.data.LocationHelper;
import com.konkan.sagarsuraksha.data.MarineApiService;
import com.konkan.sagarsuraksha.data.SosEmergencyHelper;
import com.konkan.sagarsuraksha.model.Beach;
import com.konkan.sagarsuraksha.ui.PulseRadarView;
import com.konkan.sagarsuraksha.ui.RipCurrentDiagramView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    private static final int RC_LOCATION = 1001;
    private static final long LIVE_REFRESH_INTERVAL_MS = 5 * 60 * 1000L; // 5 minutes

    private BeachDatabase database;
    private BeachAdapter beachAdapter;
    private AlertCarouselAdapter alertAdapter;
    private RecyclerView rvAlerts;

    // Multi-page Views
    private View pageDashboard;
    private View pageBeaches;
    private View pageRadar;
    private View pageSafety;
    private BottomNavigationView bottomNavigation;

    // Header & Dashboard Views
    private TextView tvLiveHeaderSubtitle;
    private TextView tvCountHigh, tvCountModerate, tvCountSafe, tvTotalMonitored;
    private TextView tvNoActiveAlerts;
    private TextView tvSwellBadge, tvSwellHeight, tvSwellTide, tvSwellTideLabel, tvSwellDirection, tvSwellAlertStrip;
    private View cardNearestBeach, layoutNearbySection;
    private LinearLayout layoutNearbyBeachesContainer;
    private TextView tvNearestBeachBadge, tvNearestBeachName, tvNearestBeachDistance, tvDetectedUserCity, btnRecalibrateGps;
    private Button btnViewNearestDetail, btnNavigateNearest;
    private ImageButton btnSyncLive;

    // Radar Page Views
    private PulseRadarView dashboardRadarView, pageRadarPulseView;
    private RipCurrentDiagramView ripDiagramView;
    private TextView tvRadarStationTitle, tvRadarLiveStats, tvRadarLastSync;
    private Button btnRadarRefresh, btnRadarSelectStation;
    private Beach selectedRadarBeach;
    private ObjectAnimator syncSpinAnimator;

    // Beaches Page Views
    private TextView chipAll, chipPalghar, chipRaigad, chipRatnagiri, chipSindhudurg;
    private TextView chipRiskAll, chipRiskHigh, chipRiskModerate, chipRiskLow, chipSortNearest;
    private TextView tvMatchCount;
    private EditText etSearch;
    private ImageButton btnClearSearch;
    private View layoutEmptyState;
    private RecyclerView rvBeaches;

    // Real-Time Services
    private LocationHelper locationHelper;
    private SosEmergencyHelper sosHelper;
    private Location userLocation;
    private Beach nearestBeach;
    private boolean isSortNearest = false;

    // Filters
    private String currentDistrictFilter = "All";
    private String currentRiskFilter = "All";

    private final Handler simulationHandler = new Handler(Looper.getMainLooper());
    private Runnable simulationRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        database = BeachDatabase.getInstance();
        database.restoreCachedTelemetry(this);
        locationHelper = new LocationHelper(this);
        sosHelper = new SosEmergencyHelper(this);

        initViews();
        setupBottomNavigation();
        setupRecyclerViews();
        setupDistrictFilterChips();
        setupRiskFilterChips();
        setupSearch();
        setupDashboardInteractions();
        setupEmergencyDialers();
        setupAlertSettingsActions();
        setupLiveSync();
        updateStatistics();
        updateLiveSwellAndRadarCards(false);
        schedulePeriodicLiveRefresh();

        // 1. Request runtime permissions (Location + Android 13+ Notifications)
        requestRuntimePermissionsAndGps();

        // 2. Fetch live Arabian Sea telemetry for all 137 stations from Open-Meteo
        syncLiveSeaConditions(false, true);
    }

    private void initViews() {
        // Multi-page containers
        pageDashboard = findViewById(R.id.pageDashboard);
        pageBeaches = findViewById(R.id.pageBeaches);
        pageRadar = findViewById(R.id.pageRadar);
        pageSafety = findViewById(R.id.pageSafety);
        bottomNavigation = findViewById(R.id.bottomNavigation);

        // Header
        btnSyncLive = findViewById(R.id.btnSyncLive);
        tvLiveHeaderSubtitle = findViewById(R.id.tvLiveHeaderSubtitle);

        // Dashboard widgets
        tvCountHigh = findViewById(R.id.tvCountHigh);
        tvCountModerate = findViewById(R.id.tvCountModerate);
        tvCountSafe = findViewById(R.id.tvCountSafe);
        tvTotalMonitored = findViewById(R.id.tvTotalMonitored);
        tvNoActiveAlerts = findViewById(R.id.tvNoActiveAlerts);

        tvSwellBadge = findViewById(R.id.tvSwellBadge);
        tvSwellHeight = findViewById(R.id.tvSwellHeight);
        tvSwellTide = findViewById(R.id.tvSwellTide);
        tvSwellTideLabel = findViewById(R.id.tvSwellTideLabel);
        tvSwellDirection = findViewById(R.id.tvSwellDirection);
        tvSwellAlertStrip = findViewById(R.id.tvSwellAlertStrip);

        cardNearestBeach = findViewById(R.id.cardNearestBeach);
        layoutNearbySection = findViewById(R.id.layoutNearbySection);
        layoutNearbyBeachesContainer = findViewById(R.id.layoutNearbyBeachesContainer);
        tvNearestBeachBadge = findViewById(R.id.tvNearestBeachBadge);
        tvNearestBeachName = findViewById(R.id.tvNearestBeachName);
        tvNearestBeachDistance = findViewById(R.id.tvNearestBeachDistance);
        tvDetectedUserCity = findViewById(R.id.tvDetectedUserCity);
        btnRecalibrateGps = findViewById(R.id.btnRecalibrateGps);
        btnViewNearestDetail = findViewById(R.id.btnViewNearestDetail);
        btnNavigateNearest = findViewById(R.id.btnNavigateNearest);

        // Radar Page widgets
        dashboardRadarView = findViewById(R.id.dashboardRadarView);
        pageRadarPulseView = findViewById(R.id.pageRadarPulseView);
        ripDiagramView = findViewById(R.id.ripDiagramView);
        tvRadarStationTitle = findViewById(R.id.tvRadarStationTitle);
        tvRadarLiveStats = findViewById(R.id.tvRadarLiveStats);
        tvRadarLastSync = findViewById(R.id.tvRadarLastSync);
        btnRadarRefresh = findViewById(R.id.btnRadarRefresh);
        btnRadarSelectStation = findViewById(R.id.btnRadarSelectStation);

        // Beaches Explorer widgets
        chipAll = findViewById(R.id.chipAll);
        chipPalghar = findViewById(R.id.chipPalghar);
        chipRaigad = findViewById(R.id.chipRaigad);
        chipRatnagiri = findViewById(R.id.chipRatnagiri);
        chipSindhudurg = findViewById(R.id.chipSindhudurg);

        chipRiskAll = findViewById(R.id.chipRiskAll);
        chipRiskHigh = findViewById(R.id.chipRiskHigh);
        chipRiskModerate = findViewById(R.id.chipRiskModerate);
        chipRiskLow = findViewById(R.id.chipRiskLow);
        chipSortNearest = findViewById(R.id.chipSortNearest);

        tvMatchCount = findViewById(R.id.tvMatchCount);
        etSearch = findViewById(R.id.etSearch);
        btnClearSearch = findViewById(R.id.btnClearSearch);
        layoutEmptyState = findViewById(R.id.layoutEmptyState);
        rvBeaches = findViewById(R.id.rvBeaches);
    }

    private void setupBottomNavigation() {
        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_dashboard) {
                switchPage(0);
                return true;
            } else if (itemId == R.id.nav_beaches) {
                switchPage(1);
                return true;
            } else if (itemId == R.id.nav_radar) {
                switchPage(2);
                return true;
            } else if (itemId == R.id.nav_safety) {
                switchPage(3);
                return true;
            }
            return false;
        });
    }

    private void switchPage(int pageIndex) {
        pageDashboard.setVisibility(pageIndex == 0 ? View.VISIBLE : View.GONE);
        pageBeaches.setVisibility(pageIndex == 1 ? View.VISIBLE : View.GONE);
        pageRadar.setVisibility(pageIndex == 2 ? View.VISIBLE : View.GONE);
        pageSafety.setVisibility(pageIndex == 3 ? View.VISIBLE : View.GONE);
    }

    private void setupRecyclerViews() {
        // 1. High Risk Alert Carousel on Dashboard
        rvAlerts = findViewById(R.id.rvAlerts);
        rvAlerts.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        alertAdapter = new AlertCarouselAdapter(this::openBeachDetail);
        rvAlerts.setAdapter(alertAdapter);
        updateAlertsCarousel();

        // 2. Standalone Beaches Directory List
        rvBeaches.setLayoutManager(new LinearLayoutManager(this));
        beachAdapter = new BeachAdapter(this::openBeachDetail);
        rvBeaches.setAdapter(beachAdapter);
        refreshBeachList();
    }

    private void setupDistrictFilterChips() {
        TextView[] chips = {chipAll, chipPalghar, chipRaigad, chipRatnagiri, chipSindhudurg};
        String[] districtNames = {"All", "Palghar", "Raigad", "Ratnagiri", "Sindhudurg"};

        // Dynamic badge counts
        int totalCount = database.getAllBeaches().size();
        int palgharCount = database.getBeachesByDistrict("Palghar").size();
        int raigadCount = database.getBeachesByDistrict("Raigad").size();
        int ratnagiriCount = database.getBeachesByDistrict("Ratnagiri").size();
        int sindhudurgCount = database.getBeachesByDistrict("Sindhudurg").size();

        chipAll.setText(String.format(Locale.US, "All (%d)", totalCount));
        chipPalghar.setText(String.format(Locale.US, "Palghar (%d)", palgharCount));
        chipRaigad.setText(String.format(Locale.US, "Raigad (%d)", raigadCount));
        chipRatnagiri.setText(String.format(Locale.US, "Ratnagiri (%d)", ratnagiriCount));
        chipSindhudurg.setText(String.format(Locale.US, "Sindhudurg (%d)", sindhudurgCount));

        for (int i = 0; i < chips.length; i++) {
            final int index = i;
            chips[i].setOnClickListener(v -> {
                currentDistrictFilter = districtNames[index];
                highlightSelectedChip(chips, chips[index]);
                refreshBeachList();
            });
        }
    }

    private void setupRiskFilterChips() {
        TextView[] riskChips = {chipRiskAll, chipRiskHigh, chipRiskModerate, chipRiskLow};
        String[] riskFilters = {"All", "HIGH", "MODERATE", "LOW"};

        for (int i = 0; i < riskChips.length; i++) {
            final int index = i;
            riskChips[i].setOnClickListener(v -> {
                currentRiskFilter = riskFilters[index];
                highlightRiskChip(riskChips, riskChips[index]);
                refreshBeachList();
            });
        }

        if (chipSortNearest != null) {
            chipSortNearest.setOnClickListener(v -> {
                isSortNearest = !isSortNearest;
                if (isSortNearest) {
                    chipSortNearest.setBackgroundResource(R.drawable.bg_chip_selected);
                    chipSortNearest.setTextColor(ContextCompat.getColor(this, R.color.deep_navy));
                    if (userLocation == null) {
                        requestGpsLocation();
                    }
                } else {
                    chipSortNearest.setBackgroundResource(R.drawable.bg_search_bar);
                    chipSortNearest.setTextColor(ContextCompat.getColor(this, R.color.cyan_accent));
                }
                refreshBeachList();
            });
        }
    }

    private void highlightSelectedChip(TextView[] allChips, TextView selectedChip) {
        for (TextView chip : allChips) {
            if (chip == selectedChip) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected);
                chip.setTextColor(ContextCompat.getColor(this, R.color.deep_navy));
            } else {
                chip.setBackgroundResource(R.drawable.bg_chip_unselected);
                chip.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            }
        }
    }

    private void highlightRiskChip(TextView[] allRiskChips, TextView selected) {
        for (TextView chip : allRiskChips) {
            if (chip == selected) {
                chip.setBackgroundResource(R.drawable.bg_chip_selected);
                chip.setTextColor(ContextCompat.getColor(this, R.color.deep_navy));
            } else {
                chip.setBackgroundResource(R.drawable.bg_search_bar);
                if (chip == chipRiskHigh) {
                    chip.setTextColor(ContextCompat.getColor(this, R.color.risk_high));
                } else if (chip == chipRiskModerate) {
                    chip.setTextColor(ContextCompat.getColor(this, R.color.risk_moderate));
                } else if (chip == chipRiskLow) {
                    chip.setTextColor(ContextCompat.getColor(this, R.color.risk_low));
                } else {
                    chip.setTextColor(ContextCompat.getColor(this, R.color.cyan_accent));
                }
            }
        }
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (btnClearSearch != null) {
                    btnClearSearch.setVisibility(s != null && s.length() > 0 ? View.VISIBLE : View.GONE);
                }
                refreshBeachList();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        if (btnClearSearch != null) {
            btnClearSearch.setOnClickListener(v -> {
                etSearch.setText("");
                btnClearSearch.setVisibility(View.GONE);
            });
        }
    }

    private void setupDashboardInteractions() {
        Button btnExploreBeaches = findViewById(R.id.btnExploreBeaches);
        if (btnExploreBeaches != null) {
            btnExploreBeaches.setOnClickListener(v -> bottomNavigation.setSelectedItemId(R.id.nav_beaches));
        }

        TextView tvViewAllBeachesShortcut = findViewById(R.id.tvViewAllBeachesShortcut);
        if (tvViewAllBeachesShortcut != null) {
            tvViewAllBeachesShortcut.setOnClickListener(v -> bottomNavigation.setSelectedItemId(R.id.nav_beaches));
        }

        View btnStatHigh = findViewById(R.id.btnStatHigh);
        if (btnStatHigh != null) {
            btnStatHigh.setOnClickListener(v -> {
                currentRiskFilter = "HIGH";
                highlightRiskChip(new TextView[]{chipRiskAll, chipRiskHigh, chipRiskModerate, chipRiskLow}, chipRiskHigh);
                bottomNavigation.setSelectedItemId(R.id.nav_beaches);
                refreshBeachList();
            });
        }

        View btnStatModerate = findViewById(R.id.btnStatModerate);
        if (btnStatModerate != null) {
            btnStatModerate.setOnClickListener(v -> {
                currentRiskFilter = "MODERATE";
                highlightRiskChip(new TextView[]{chipRiskAll, chipRiskHigh, chipRiskModerate, chipRiskLow}, chipRiskModerate);
                bottomNavigation.setSelectedItemId(R.id.nav_beaches);
                refreshBeachList();
            });
        }

        View btnStatSafe = findViewById(R.id.btnStatSafe);
        if (btnStatSafe != null) {
            btnStatSafe.setOnClickListener(v -> {
                currentRiskFilter = "LOW";
                highlightRiskChip(new TextView[]{chipRiskAll, chipRiskHigh, chipRiskModerate, chipRiskLow}, chipRiskLow);
                bottomNavigation.setSelectedItemId(R.id.nav_beaches);
                refreshBeachList();
            });
        }

        if (cardNearestBeach != null) {
            cardNearestBeach.setOnClickListener(v -> {
                if (nearestBeach != null) {
                    openBeachDetail(nearestBeach);
                } else {
                    requestGpsLocation();
                }
            });
        }

        if (btnViewNearestDetail != null) {
            btnViewNearestDetail.setOnClickListener(v -> {
                if (nearestBeach != null) {
                    openBeachDetail(nearestBeach);
                } else {
                    requestGpsLocation();
                }
            });
        }

        if (btnRecalibrateGps != null) {
            btnRecalibrateGps.setOnClickListener(v -> {
                locationHelper.clearManualLocation();
                Toast.makeText(this, "Refreshing live GPS / network location...", Toast.LENGTH_SHORT).show();
                requestGpsLocation();
            });
        }

        if (tvDetectedUserCity != null) {
            tvDetectedUserCity.setOnClickListener(v -> showLocationCalibrationDialog());
        }

        if (btnNavigateNearest != null) {
            btnNavigateNearest.setOnClickListener(v -> {
                if (nearestBeach != null) {
                    openMapDirections(nearestBeach);
                } else {
                    requestGpsLocation();
                }
            });
        }
    }

    private void setupEmergencyDialers() {
        View btnDial112 = findViewById(R.id.btnDial112);
        if (btnDial112 != null) {
            btnDial112.setOnClickListener(v -> sosHelper.showEmergencyDialog(userLocation, nearestBeach));
        }

        View btnDial1554 = findViewById(R.id.btnDial1554);
        if (btnDial1554 != null) {
            btnDial1554.setOnClickListener(v -> sosHelper.showEmergencyDialog(userLocation, nearestBeach));
        }

        View btnDial108 = findViewById(R.id.btnDial108);
        if (btnDial108 != null) {
            btnDial108.setOnClickListener(v -> sosHelper.showEmergencyDialog(userLocation, nearestBeach));
        }
    }

    private void setupAlertSettingsActions() {
        View btnSafetyAlertSettings = findViewById(R.id.btnSafetyAlertSettings);
        if (btnSafetyAlertSettings != null) {
            btnSafetyAlertSettings.setOnClickListener(v -> {
                startActivity(new Intent(MainActivity.this, AlertSettingsActivity.class));
            });
        }
    }

    private void setupLiveSync() {
        if (btnSyncLive != null) {
            btnSyncLive.setOnClickListener(v -> syncLiveSeaConditions(true, false));
        }
        if (btnRadarRefresh != null) {
            btnRadarRefresh.setOnClickListener(v -> syncLiveSeaConditions(true, false));
        }
        if (btnRadarSelectStation != null) {
            btnRadarSelectStation.setOnClickListener(v -> showRadarStationPicker());
        }
    }

    private void showRadarStationPicker() {
        List<Beach> all = database.getAllBeaches();
        if (all.isEmpty()) return;
        String[] labels = new String[all.size()];
        for (int i = 0; i < all.size(); i++) {
            Beach b = all.get(i);
            String dist = b.getDistanceKm() >= 0 ? " (" + b.getFormattedDistance() + ")" : "";
            labels[i] = b.getName() + " — " + b.getDistrict() + dist + " [" + b.getRiskLevel() + "]";
        }
        new AlertDialog.Builder(this)
                .setTitle("Select Live Radar Station")
                .setItems(labels, (dialog, which) -> {
                    selectedRadarBeach = all.get(which);
                    Toast.makeText(this, "Syncing live radar for " + selectedRadarBeach.getName() + "...", Toast.LENGTH_SHORT).show();
                    MarineApiService.getInstance().fetchLiveMarineData(this, selectedRadarBeach, new MarineApiService.MarineCallback() {
                        @Override
                        public void onSuccess(Beach updatedBeach) {
                            selectedRadarBeach = updatedBeach;
                            updateStatistics();
                            refreshBeachList();
                            updateAlertsCarousel();
                            updateLiveSwellAndRadarCards(true);
                        }

                        @Override
                        public void onError(Exception e) {
                            updateLiveSwellAndRadarCards(selectedRadarBeach.isRealtimeUpdated());
                        }
                    });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void startSyncSpin() {
        if (btnSyncLive == null) return;
        if (syncSpinAnimator == null) {
            syncSpinAnimator = ObjectAnimator.ofFloat(btnSyncLive, "rotation", 0f, 360f);
            syncSpinAnimator.setDuration(1000);
            syncSpinAnimator.setRepeatCount(ObjectAnimator.INFINITE);
            syncSpinAnimator.setInterpolator(new LinearInterpolator());
        }
        if (!syncSpinAnimator.isRunning()) {
            syncSpinAnimator.start();
        }
    }

    private void stopSyncSpin() {
        if (syncSpinAnimator != null && syncSpinAnimator.isRunning()) {
            syncSpinAnimator.cancel();
            if (btnSyncLive != null) btnSyncLive.setRotation(0f);
        }
    }

    private void syncLiveSeaConditions(boolean showToast, boolean triggerNotifications) {
        if (tvSwellBadge != null) {
            tvSwellBadge.setText("● SYNCING...");
        }
        startSyncSpin();
        if (showToast) {
            Toast.makeText(this, "Fetching live Open-Meteo telemetry for all 137 stations...", Toast.LENGTH_SHORT).show();
        }
        MarineApiService.getInstance().syncAllBeachesLive(this, database.getAllBeaches(), new MarineApiService.BatchCallback() {
            @Override
            public void onProgress(int completed, int total) {
                if (tvSwellBadge != null) {
                    tvSwellBadge.setText(String.format(Locale.US, "● %d/%d", completed, total));
                }
            }

            @Override
            public void onComplete(int successCount) {
                stopSyncSpin();
                boolean liveSuccess = successCount > 0;
                updateStatistics();
                refreshBeachList();
                updateAlertsCarousel();
                if (nearestBeach != null) {
                    updateNearestBeachCard(nearestBeach);
                }
                updateLiveSwellAndRadarCards(liveSuccess);

                if (triggerNotifications) {
                    new RipAlertNotificationHelper(MainActivity.this).checkAndNotify();
                }

                if (showToast) {
                    if (liveSuccess) {
                        Toast.makeText(MainActivity.this,
                                "Synced live marine & weather conditions for " + successCount + " stations!",
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(MainActivity.this,
                                "Unable to reach Open-Meteo API. Showing cached coastal data.",
                                Toast.LENGTH_SHORT).show();
                    }
                }
            }
        });
    }

    private void updateAlertsCarousel() {
        List<Beach> highRisk = database.getHighRiskBeaches();
        alertAdapter.setAlerts(highRisk);
        if (highRisk.isEmpty()) {
            if (rvAlerts != null) rvAlerts.setVisibility(View.GONE);
            if (tvNoActiveAlerts != null) tvNoActiveAlerts.setVisibility(View.VISIBLE);
        } else {
            if (rvAlerts != null) rvAlerts.setVisibility(View.VISIBLE);
            if (tvNoActiveAlerts != null) tvNoActiveAlerts.setVisibility(View.GONE);
        }
    }

    private void updateLiveSwellAndRadarCards(boolean liveSuccess) {
        List<Beach> all = database.getAllBeaches();
        if (all.isEmpty()) return;

        // Use selected radar beach or nearest beach, falling back to first station
        Beach ref = selectedRadarBeach != null ? selectedRadarBeach : (nearestBeach != null ? nearestBeach : all.get(0));

        int highCount = 0;
        int modCount = 0;
        for (Beach b : all) {
            if ("HIGH".equalsIgnoreCase(b.getRiskLevel())) highCount++;
            else if ("MODERATE".equalsIgnoreCase(b.getRiskLevel())) modCount++;
        }

        String overallCoastRisk = highCount > 0 ? "HIGH" : (modCount > 0 ? "MODERATE" : "LOW");
        if (dashboardRadarView != null) {
            dashboardRadarView.setLiveCondition(overallCoastRisk, ref.getRipVelocity());
        }
        if (pageRadarPulseView != null) {
            pageRadarPulseView.setLiveCondition(ref.getRiskLevel(), ref.getRipVelocity());
        }
        if (ripDiagramView != null) {
            ripDiagramView.setLiveRipCondition(ref.getRiskLevel(), ref.getRipVelocity());
        }

        if (tvLiveHeaderSubtitle != null) {
            tvLiveHeaderSubtitle.setText(liveSuccess
                    ? String.format(Locale.US, "🛰 LIVE OPEN-METEO TELEMETRY • %d STATIONS", all.size())
                    : String.format(Locale.US, "🛰 COASTAL SURVEILLANCE • %d STATIONS", all.size()));
        }

        if (tvSwellBadge != null) {
            if (ref.isRealtimeUpdated()) {
                tvSwellBadge.setText("● LIVE");
                tvSwellBadge.setBackgroundResource(R.drawable.bg_risk_pill_low);
                tvSwellBadge.setTextColor(ContextCompat.getColor(this, R.color.risk_low));
            } else {
                tvSwellBadge.setText("⚪ CACHED");
                tvSwellBadge.setBackgroundResource(R.drawable.bg_search_bar);
                tvSwellBadge.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            }
        }

        if (tvSwellHeight != null) {
            tvSwellHeight.setText(String.format(Locale.US, "%.1f m", ref.getWaveHeight()));
        }
        if (tvSwellTide != null) {
            String tide = ref.getTideStatus();
            int paren = tide.indexOf('(');
            String shortTide = paren > 0 ? tide.substring(0, paren).trim() : tide;
            tvSwellTide.setText(shortTide);
        }
        if (tvSwellTideLabel != null) {
            String tide = ref.getTideStatus();
            int open = tide.indexOf('(');
            int close = tide.indexOf(')');
            if (open >= 0 && close > open) {
                tvSwellTideLabel.setText("MSL " + tide.substring(open + 1, close));
            } else {
                tvSwellTideLabel.setText("Tide State");
            }
        }
        if (tvSwellDirection != null) {
            tvSwellDirection.setText(ref.getWaveDirection());
        }

        if (tvSwellAlertStrip != null) {
            if (highCount > 0) {
                tvSwellAlertStrip.setBackgroundResource(R.drawable.bg_risk_pill_high);
                tvSwellAlertStrip.setTextColor(ContextCompat.getColor(this, R.color.risk_high));
                tvSwellAlertStrip.setText(String.format(Locale.US,
                        "⚠  %d HIGH-RISK zones active — Check beach alerts above", highCount));
            } else if (modCount > 0) {
                tvSwellAlertStrip.setBackgroundResource(R.drawable.bg_risk_pill_moderate);
                tvSwellAlertStrip.setTextColor(ContextCompat.getColor(this, R.color.risk_moderate));
                tvSwellAlertStrip.setText(String.format(Locale.US,
                        "🟡 %d MODERATE caution zones active • %s at %.1f m swell",
                        modCount, ref.getName(), ref.getWaveHeight()));
            } else {
                tvSwellAlertStrip.setBackgroundResource(R.drawable.bg_risk_pill_low);
                tvSwellAlertStrip.setTextColor(ContextCompat.getColor(this, R.color.risk_low));
                tvSwellAlertStrip.setText(String.format(Locale.US,
                        "🟢 Calm sea conditions across Konkan coast (%.1f m swell, %.1f km/h wind)",
                        ref.getWaveHeight(), ref.getWindSpeed()));
            }
        }

        // Update Page 3 Radar Telemetry Card
        if (tvRadarStationTitle != null) {
            tvRadarStationTitle.setText(String.format(Locale.US,
                    "Buoy Grid: %s (%s)", ref.getName(), ref.getDistrict()));
        }
        if (tvRadarLiveStats != null) {
            tvRadarLiveStats.setText(String.format(Locale.US,
                    "Wave: %.1f m • Period: %.1f s • Rip: %.1f m/s\nWind: %.1f km/h • Sea Temp: %.1f°C • %s",
                    ref.getWaveHeight(), ref.getWavePeriod(), ref.getRipVelocity(),
                    ref.getWindSpeed(), ref.getTemperature(), ref.getTideStatus()));
        }
        if (tvRadarLastSync != null) {
            if (ref.isRealtimeUpdated()) {
                String timeStr = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(ref.getLastUpdatedTime()));
                tvRadarLastSync.setText("🟢 Live Open-Meteo Synced at " + timeStr);
            } else {
                tvRadarLastSync.setText("⚪ Waiting for live Open-Meteo sync");
            }
        }
    }

    private void requestRuntimePermissionsAndGps() {
        java.util.List<String> perms = new java.util.ArrayList<>();
        if (!locationHelper.hasLocationPermission()) {
            perms.add(Manifest.permission.ACCESS_FINE_LOCATION);
            perms.add(Manifest.permission.ACCESS_COARSE_LOCATION);
        }
        if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS);
        }
        if (!perms.isEmpty()) {
            ActivityCompat.requestPermissions(this, perms.toArray(new String[0]), RC_LOCATION);
        }
        if (locationHelper.hasLocationPermission()) {
            requestGpsLocation();
        }
    }

    private void requestGpsLocation() {
        if (!locationHelper.hasLocationPermission()) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    RC_LOCATION);
            return;
        }

        locationHelper.resolveUserLocation(database.getAllBeaches(), new LocationHelper.LocationResultCallback() {
            @Override
            public void onLocationResolved(Location location, String locationLabel, Beach nearest) {
                userLocation = location;
                nearestBeach = nearest;
                if (tvDetectedUserCity != null && locationLabel != null) {
                    tvDetectedUserCity.setText("📍 Your Location: " + locationLabel + " (Tap to adjust)");
                }
                updateNearestBeachCard(nearest);
                updateLiveSwellAndRadarCards(nearest != null && nearest.isRealtimeUpdated());
                refreshBeachList();
            }

            @Override
            public void onPermissionNeeded() {
                if (tvDetectedUserCity != null) {
                    tvDetectedUserCity.setText("📍 Location permission needed (Tap to select city)");
                }
                if (tvNearestBeachDistance != null) {
                    tvNearestBeachDistance.setText("Location permission needed to compute distance");
                }
            }

            @Override
            public void onLocationUnavailable() {
                if (tvDetectedUserCity != null) {
                    tvDetectedUserCity.setText("📍 GPS unavailable (Tap to select your city)");
                }
                List<Beach> all = database.getAllBeaches();
                if (!all.isEmpty()) {
                    nearestBeach = all.get(0);
                    updateNearestBeachCard(nearestBeach);
                    updateLiveSwellAndRadarCards(nearestBeach.isRealtimeUpdated());
                }
                if (tvNearestBeachBadge != null) {
                    tvNearestBeachBadge.setText("DEFAULT ZONE");
                }
            }
        });
    }

    private void showLocationCalibrationDialog() {
        final String[] cities = {
                "📡 Auto-Detect Live GPS / Network",
                "Kudal (Sindhudurg)",
                "Malvan / Tarkarli (Sindhudurg)",
                "Sawantwadi (Sindhudurg)",
                "Vengurla (Sindhudurg)",
                "Devgad (Sindhudurg)",
                "Ratnagiri",
                "Ganpatipule",
                "Guhagar",
                "Alibag (Raigad)",
                "Mumbai (Colaba / Marine Drive)",
                "Thane / Mira-Bhayandar",
                "Palghar / Virar",
                "Pune",
                "Kolhapur",
                "Sangli / Miraj",
                "✏️ Enter Custom GPS (Lat, Lon)"
        };
        final double[][] coords = {
                {0.0, 0.0},
                {16.0130, 73.6889},
                {16.0590, 73.4650},
                {15.9056, 73.8211},
                {15.8600, 73.6300},
                {16.3780, 73.3760},
                {16.9902, 73.3120},
                {17.1440, 73.2650},
                {17.4850, 73.1950},
                {18.6414, 72.8722},
                {18.9220, 72.8347},
                {19.2183, 72.9781},
                {19.6967, 72.7656},
                {18.5204, 73.8567},
                {16.7050, 74.2433},
                {16.8524, 74.5815},
                {0.0, 0.0}
        };

        new AlertDialog.Builder(this)
                .setTitle("Set Your Location")
                .setItems(cities, (dialog, which) -> {
                    if (which == 0) {
                        locationHelper.clearManualLocation();
                        Toast.makeText(this, "Detecting live GPS / network location...", Toast.LENGTH_SHORT).show();
                        requestGpsLocation();
                    } else if (which == cities.length - 1) {
                        showCustomCoordinateDialog();
                    } else {
                        locationHelper.saveManualLocation(coords[which][0], coords[which][1], cities[which]);
                        requestGpsLocation();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showCustomCoordinateDialog() {
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (18 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);

        final EditText etLat = new EditText(this);
        etLat.setHint("Latitude (e.g. 16.0410)");
        etLat.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        container.addView(etLat);

        final EditText etLon = new EditText(this);
        etLon.setHint("Longitude (e.g. 73.6406)");
        etLon.setInputType(android.text.InputType.TYPE_CLASS_NUMBER | android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL | android.text.InputType.TYPE_NUMBER_FLAG_SIGNED);
        container.addView(etLon);

        new AlertDialog.Builder(this)
                .setTitle("Enter GPS Coordinates")
                .setView(container)
                .setPositiveButton("Apply", (d, w) -> {
                    try {
                        double lat = Double.parseDouble(etLat.getText().toString().trim());
                        double lon = Double.parseDouble(etLon.getText().toString().trim());
                        locationHelper.saveManualLocation(lat, lon, String.format(Locale.US, "%.4f°N, %.4f°E", lat, lon));
                        requestGpsLocation();
                    } catch (Exception e) {
                        Toast.makeText(this, "Invalid coordinates entered", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void updateNearestBeachCard(Beach beach) {
        if (beach == null) return;
        if (tvNearestBeachName != null) {
            tvNearestBeachName.setText(beach.getName() + " (" + beach.getDistrict() + ")");
        }
        if (tvNearestBeachDistance != null) {
            if (beach.getDistanceKm() > 500.0) {
                tvNearestBeachDistance.setText(String.format(Locale.US,
                        "📍 %.0f km away • Waves: %.1f m • Rip: %.1f m/s",
                        beach.getDistanceKm(), beach.getWaveHeight(), beach.getRipVelocity()));
            } else {
                String dist = beach.getFormattedDistance().isEmpty() ? "Proximity active" : beach.getFormattedDistance() + " away";
                tvNearestBeachDistance.setText(String.format(Locale.US,
                        "📍 %s • Waves: %.1f m • Rip: %.1f m/s (%s)",
                        dist, beach.getWaveHeight(), beach.getRipVelocity(), beach.getTideStatus()));
            }
        }
        if (tvNearestBeachBadge != null) {
            styleRiskPill(tvNearestBeachBadge, beach.getRiskLevel(), true);
        }

        // Populate suggested other nearby beaches below the nearest beach
        if (layoutNearbySection != null && layoutNearbyBeachesContainer != null) {
            List<Beach> nearbyList = LocationHelper.getSuggestedNearbyBeaches(database.getAllBeaches(), beach, 3);
            layoutNearbyBeachesContainer.removeAllViews();
            if (nearbyList.isEmpty()) {
                layoutNearbySection.setVisibility(View.GONE);
            } else {
                layoutNearbySection.setVisibility(View.VISIBLE);
                LayoutInflater inflater = LayoutInflater.from(this);
                for (Beach nb : nearbyList) {
                    View row = inflater.inflate(R.layout.item_nearby_beach_row, layoutNearbyBeachesContainer, false);
                    TextView tvName = row.findViewById(R.id.tvNearbyRowName);
                    TextView tvMeta = row.findViewById(R.id.tvNearbyRowMeta);
                    TextView tvRisk = row.findViewById(R.id.tvNearbyRowRisk);

                    tvName.setText(nb.getName());
                    String nbDist = nb.getFormattedDistance().isEmpty() ? "Nearby" : nb.getFormattedDistance();
                    tvMeta.setText(String.format(Locale.US,
                            "%s • %s • Wave %.1f m • Rip %.1f m/s",
                            nb.getDistrict(), nbDist, nb.getWaveHeight(), nb.getRipVelocity()));
                    styleRiskPill(tvRisk, nb.getRiskLevel(), false);

                    row.setOnClickListener(v -> openBeachDetail(nb));
                    layoutNearbyBeachesContainer.addView(row);
                }
            }
        }
    }

    private void styleRiskPill(TextView pill, String riskLevel, boolean includeRiskWord) {
        String suffix = includeRiskWord ? " RISK" : "";
        if ("HIGH".equalsIgnoreCase(riskLevel)) {
            pill.setText("HIGH" + suffix);
            pill.setBackgroundResource(R.drawable.bg_risk_pill_high);
            pill.setTextColor(ContextCompat.getColor(this, R.color.risk_high));
        } else if ("MODERATE".equalsIgnoreCase(riskLevel)) {
            pill.setText(includeRiskWord ? "MODERATE RISK" : "MODERATE");
            pill.setBackgroundResource(R.drawable.bg_risk_pill_moderate);
            pill.setTextColor(ContextCompat.getColor(this, R.color.risk_moderate));
        } else {
            pill.setText("LOW" + suffix);
            pill.setBackgroundResource(R.drawable.bg_risk_pill_low);
            pill.setTextColor(ContextCompat.getColor(this, R.color.risk_low));
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == RC_LOCATION && locationHelper.hasLocationPermission()) {
            requestGpsLocation();
        }
    }

    private void openMapDirections(Beach beach) {
        if (beach == null) return;
        try {
            Uri mapUri = Uri.parse(String.format(Locale.US, "geo:%.5f,%.5f?q=%.5f,%.5f(%s)",
                    beach.getLatitude(), beach.getLongitude(),
                    beach.getLatitude(), beach.getLongitude(),
                    Uri.encode(beach.getName())));
            Intent mapIntent = new Intent(Intent.ACTION_VIEW, mapUri);
            startActivity(mapIntent);
        } catch (Exception e) {
            Uri webUri = Uri.parse(String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.5f,%.5f",
                    beach.getLatitude(), beach.getLongitude()));
            startActivity(new Intent(Intent.ACTION_VIEW, webUri));
        }
    }

    private void refreshBeachList() {
        String query = etSearch.getText() != null ? etSearch.getText().toString() : "";
        List<Beach> filtered = database.searchBeachesWithRisk(query, currentDistrictFilter, currentRiskFilter);

        if (isSortNearest && userLocation != null) {
            LocationHelper.sortByProximity(filtered);
        }

        beachAdapter.setBeaches(filtered);
        tvMatchCount.setText(String.format(Locale.US, "Showing %d", filtered.size()));

        if (filtered.isEmpty()) {
            rvBeaches.setVisibility(View.GONE);
            layoutEmptyState.setVisibility(View.VISIBLE);
        } else {
            rvBeaches.setVisibility(View.VISIBLE);
            layoutEmptyState.setVisibility(View.GONE);
        }
    }

    private void updateStatistics() {
        List<Beach> all = database.getAllBeaches();
        int high = 0, mod = 0, low = 0;
        for (Beach b : all) {
            if ("HIGH".equalsIgnoreCase(b.getRiskLevel())) high++;
            else if ("MODERATE".equalsIgnoreCase(b.getRiskLevel())) mod++;
            else low++;
        }
        tvCountHigh.setText(String.valueOf(high));
        tvCountModerate.setText(String.valueOf(mod));
        tvCountSafe.setText(String.valueOf(low));
        tvTotalMonitored.setText(String.format(Locale.US, "%d Stations", all.size()));
    }

    private void openBeachDetail(Beach beach) {
        Intent intent = new Intent(MainActivity.this, BeachDetailActivity.class);
        intent.putExtra("EXTRA_BEACH", beach);
        startActivity(intent);
    }

    private void schedulePeriodicLiveRefresh() {
        simulationRunnable = new Runnable() {
            @Override
            public void run() {
                syncLiveSeaConditions(false, false);
                simulationHandler.postDelayed(this, LIVE_REFRESH_INTERVAL_MS);
            }
        };
        simulationHandler.postDelayed(simulationRunnable, LIVE_REFRESH_INTERVAL_MS);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateStatistics();
        refreshBeachList();
        updateAlertsCarousel();
        if (locationHelper != null && locationHelper.hasLocationPermission()) {
            requestGpsLocation();
        } else if (nearestBeach != null) {
            updateNearestBeachCard(nearestBeach);
        }
        updateLiveSwellAndRadarCards(nearestBeach != null && nearestBeach.isRealtimeUpdated());
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopSyncSpin();
        if (locationHelper != null) {
            locationHelper.stopLocationUpdates();
        }
        if (simulationHandler != null && simulationRunnable != null) {
            simulationHandler.removeCallbacks(simulationRunnable);
        }
        if (sosHelper != null) {
            sosHelper.stopSiren();
        }
    }
}
