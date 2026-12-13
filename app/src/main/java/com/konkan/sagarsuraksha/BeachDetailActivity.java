package com.konkan.sagarsuraksha;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.konkan.sagarsuraksha.data.BeachDatabase;
import com.konkan.sagarsuraksha.data.MarineApiService;
import com.konkan.sagarsuraksha.model.Beach;
import com.konkan.sagarsuraksha.model.PredictionForecast;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BeachDetailActivity extends AppCompatActivity {

    private Beach beach;
    private int selectedForecastHour = 1;

    private TextView tvBeachName, tvDistrictSector, tvRiskBadge, tvSafetyTip;
    private TextView tvWaveHeight, tvWavePeriod, tvSteepness, tvEnergy;
    private TextView tab1h, tab2h, tab3h;
    private TextView tvForecastRiskLevel, tvForecastVelocity, tvForecastTide, tvForecastConfidence;
    private TextView tvModelPinn, tvModelTft, tvModelCatboost, tvModelNgboost;
    private TextView tvLiveSyncBadge, tvLiveSyncText, btnDetailRefreshLive;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_beach_detail);

        Beach extraBeach = (Beach) getIntent().getSerializableExtra("EXTRA_BEACH");
        if (extraBeach == null) {
            finish();
            return;
        }
        beach = extraBeach;
        for (Beach b : BeachDatabase.getInstance().getAllBeaches()) {
            if (b.getId() != null && b.getId().equals(extraBeach.getId())) {
                beach = b;
                break;
            }
        }

        initViews();
        bindBeachData();
        setupForecastTabs();
        setupActions();

        // Auto-fetch real-time Open-Meteo telemetry for this beach
        fetchLiveMarineReport();
    }

    private void initViews() {
        tvBeachName = findViewById(R.id.tvDetailBeachName);
        tvDistrictSector = findViewById(R.id.tvDetailDistrictSector);
        tvRiskBadge = findViewById(R.id.tvDetailRiskBadge);
        tvSafetyTip = findViewById(R.id.tvSafetyTip);

        tvWaveHeight = findViewById(R.id.tvDetailWaveHeight);
        tvWavePeriod = findViewById(R.id.tvDetailWavePeriod);
        tvSteepness = findViewById(R.id.tvDetailSteepness);
        tvEnergy = findViewById(R.id.tvDetailEnergy);

        tab1h = findViewById(R.id.tab1h);
        tab2h = findViewById(R.id.tab2h);
        tab3h = findViewById(R.id.tab3h);

        tvForecastRiskLevel = findViewById(R.id.tvForecastRiskLevel);
        tvForecastVelocity = findViewById(R.id.tvForecastVelocity);
        tvForecastTide = findViewById(R.id.tvForecastTide);
        tvForecastConfidence = findViewById(R.id.tvForecastConfidence);

        tvModelPinn = findViewById(R.id.tvModelPinn);
        tvModelTft = findViewById(R.id.tvModelTft);
        tvModelCatboost = findViewById(R.id.tvModelCatboost);
        tvModelNgboost = findViewById(R.id.tvModelNgboost);

        tvLiveSyncBadge = findViewById(R.id.tvLiveSyncBadge);
        tvLiveSyncText = findViewById(R.id.tvLiveSyncText);
        btnDetailRefreshLive = findViewById(R.id.btnDetailRefreshLive);
    }

    private void bindBeachData() {
        ImageView ivDetailBeachPhoto = findViewById(R.id.ivDetailBeachPhoto);
        if (ivDetailBeachPhoto != null) {
            ivDetailBeachPhoto.setImageResource(beach.getImageResId());
        }
        tvBeachName.setText(beach.getName());
        tvDistrictSector.setText(String.format(Locale.US, "%s District • %s • GPS: %.4f° N, %.4f° E",
                beach.getDistrict(), beach.getSector(), beach.getLatitude(), beach.getLongitude()));

        // Risk badge
        String risk = beach.getRiskLevel();
        String liveSuffix = beach.isRealtimeUpdated() ? " • LIVE" : "";
        if ("HIGH".equalsIgnoreCase(risk)) {
            tvRiskBadge.setText("HIGH RISK" + liveSuffix);
            tvRiskBadge.setTextColor(ContextCompat.getColor(this, R.color.risk_high));
            tvRiskBadge.setBackgroundResource(R.drawable.bg_risk_pill_high);
        } else if ("MODERATE".equalsIgnoreCase(risk)) {
            tvRiskBadge.setText("MODERATE" + liveSuffix);
            tvRiskBadge.setTextColor(ContextCompat.getColor(this, R.color.risk_moderate));
            tvRiskBadge.setBackgroundResource(R.drawable.bg_risk_pill_moderate);
        } else {
            tvRiskBadge.setText("LOW RISK" + liveSuffix);
            tvRiskBadge.setTextColor(ContextCompat.getColor(this, R.color.risk_low));
            tvRiskBadge.setBackgroundResource(R.drawable.bg_risk_pill_low);
        }

        tvSafetyTip.setText(beach.getSafetyTip());
        tvWaveHeight.setText(String.format(Locale.US, "%.1f m", beach.getWaveHeight()));
        tvWavePeriod.setText(String.format(Locale.US, "%.1f s", beach.getWavePeriod()));
        tvSteepness.setText(String.format(Locale.US, "%.4f", beach.getWaveSteepness()));
        tvEnergy.setText(String.format(Locale.US, "%.1f kJ/m²", beach.getWaveEnergy()));

        // Station data info
        if (tvModelPinn != null) {
            tvModelPinn.setText("• Data Source: Open-Meteo Marine API — Arabian Sea Ingestion");
        }
        if (tvModelTft != null) {
            tvModelTft.setText(String.format(Locale.US, "• Station Coordinates: %.4f°N, %.4f°E | Sea Temp: %.1f°C",
                    beach.getLatitude(), beach.getLongitude(), beach.getTemperature()));
        }
        if (tvModelCatboost != null) {
            tvModelCatboost.setText(String.format(Locale.US, "• Wind Speed: %.1f km/h | Rip Velocity: %.1f m/s",
                    beach.getWindSpeed(), beach.getRipVelocity()));
        }
        if (tvModelNgboost != null) {
            tvModelNgboost.setText(String.format(Locale.US, "• Swell Direction: %s | Tide: %s",
                    beach.getWaveDirection(), beach.getTideStatus()));
        }

        // Live badge text
        if (tvLiveSyncText != null) {
            String timeStr = new SimpleDateFormat("HH:mm:ss", Locale.US).format(new Date(beach.getLastUpdatedTime()));
            tvLiveSyncText.setText("Open-Meteo Telemetry Synced at " + timeStr);
        }

        // Keep active forecast horizon selected
        if (selectedForecastHour == 2) {
            selectForecast(2, beach.getForecast2h());
        } else if (selectedForecastHour == 3) {
            selectForecast(3, beach.getForecast3h());
        } else {
            selectForecast(1, beach.getForecast1h());
        }
    }

    private void fetchLiveMarineReport() {
        if (tvLiveSyncBadge != null) {
            tvLiveSyncBadge.setText("🟡 FETCHING...");
        }
        MarineApiService.getInstance().fetchLiveMarineData(this, beach, new MarineApiService.MarineCallback() {
            @Override
            public void onSuccess(Beach updatedBeach) {
                beach = updatedBeach;
                bindBeachData();
                if (tvLiveSyncBadge != null) {
                    tvLiveSyncBadge.setText("🟢 LIVE");
                }
            }

            @Override
            public void onError(Exception e) {
                if (tvLiveSyncBadge != null) {
                    tvLiveSyncBadge.setText("⚪ CACHED");
                }
                if (tvLiveSyncText != null) {
                    tvLiveSyncText.setText("Offline Marine Cache (Active)");
                }
            }
        });
    }

    private void setupForecastTabs() {
        tab1h.setOnClickListener(v -> {
            selectedForecastHour = 1;
            updateTabStyles(tab1h);
            selectForecast(1, beach.getForecast1h());
        });

        tab2h.setOnClickListener(v -> {
            selectedForecastHour = 2;
            updateTabStyles(tab2h);
            selectForecast(2, beach.getForecast2h());
        });

        tab3h.setOnClickListener(v -> {
            selectedForecastHour = 3;
            updateTabStyles(tab3h);
            selectForecast(3, beach.getForecast3h());
        });
    }

    private void updateTabStyles(TextView selectedTab) {
        TextView[] tabs = {tab1h, tab2h, tab3h};
        for (TextView t : tabs) {
            if (t == selectedTab) {
                t.setBackgroundResource(R.drawable.bg_chip_selected);
                t.setTextColor(ContextCompat.getColor(this, R.color.deep_navy));
            } else {
                t.setBackgroundResource(R.drawable.bg_chip_unselected);
                t.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            }
        }
    }

    private void selectForecast(int hour, PredictionForecast forecast) {
        if (forecast == null) return;
        tvForecastRiskLevel.setText(forecast.getRiskLevel());
        if ("HIGH".equalsIgnoreCase(forecast.getRiskLevel())) {
            tvForecastRiskLevel.setTextColor(Color.parseColor("#FF1744"));
        } else if ("MODERATE".equalsIgnoreCase(forecast.getRiskLevel())) {
            tvForecastRiskLevel.setTextColor(Color.parseColor("#FFB703"));
        } else {
            tvForecastRiskLevel.setTextColor(Color.parseColor("#00E676"));
        }

        tvForecastVelocity.setText(String.format(Locale.US, "%.1f m/s (%s)", forecast.getRipVelocity(), forecast.getAdvisory()));
        tvForecastTide.setText(forecast.getTidalPhase());
        tvForecastConfidence.setText(String.format(Locale.US, "%.1f%% (Multi-Horizon Forecast)", forecast.getConfidencePercentage()));
    }

    private void setupActions() {
        ImageButton btnBack = findViewById(R.id.btnBack);
        btnBack.setOnClickListener(v -> finish());

        if (btnDetailRefreshLive != null) {
            btnDetailRefreshLive.setOnClickListener(v -> {
                Toast.makeText(this, "Querying live Arabian Sea buoy telemetry...", Toast.LENGTH_SHORT).show();
                fetchLiveMarineReport();
            });
        }

        Button btnCallLifeguard = findViewById(R.id.btnCallLifeguard);
        btnCallLifeguard.setOnClickListener(v -> {
            try {
                Intent callIntent = new Intent(Intent.ACTION_DIAL);
                callIntent.setData(Uri.parse("tel:112"));
                startActivity(callIntent);
            } catch (Exception e) {
                Toast.makeText(this, "Emergency Helpline: 112 (Police/Coast Guard)", Toast.LENGTH_LONG).show();
            }
        });

        Button btnEscapeGuide = findViewById(R.id.btnEscapeGuide);
        btnEscapeGuide.setOnClickListener(v -> {
            Intent intent = new Intent(BeachDetailActivity.this, SafetyGuideActivity.class);
            startActivity(intent);
        });

        Button btnNavigateMaps = findViewById(R.id.btnNavigateMaps);
        if (btnNavigateMaps != null) {
            btnNavigateMaps.setOnClickListener(v -> {
                try {
                    Uri mapUri = Uri.parse(String.format(Locale.US, "geo:%.5f,%.5f?q=%.5f,%.5f(%s)",
                            beach.getLatitude(), beach.getLongitude(),
                            beach.getLatitude(), beach.getLongitude(),
                            Uri.encode(beach.getName())));
                    Intent mapIntent = new Intent(Intent.ACTION_VIEW, mapUri);
                    startActivity(mapIntent);
                } catch (Exception e) {
                    // Fallback to web browser
                    Uri webUri = Uri.parse(String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.5f,%.5f",
                            beach.getLatitude(), beach.getLongitude()));
                    startActivity(new Intent(Intent.ACTION_VIEW, webUri));
                }
            });
        }

        Button btnShareBeachReport = findViewById(R.id.btnShareBeachReport);
        if (btnShareBeachReport != null) {
            btnShareBeachReport.setOnClickListener(v -> {
                String shareText = String.format(Locale.US,
                        "🌊 KONKAN COASTAL SAFETY REPORT — %s\n\n" +
                        "📍 Location: %s (%s District)\n" +
                        "⚠️ Risk Status: %s RISK\n" +
                        "🌊 Wave Height: %.1f m | Wave Period: %.1f s\n" +
                        "⚡ Rip Current Velocity: %.1f m/s\n" +
                        "🧭 Tide Condition: %s\n" +
                        "📢 Advisory: %s\n\n" +
                        "🗺 Map Pin: https://maps.google.com/?q=%.5f,%.5f\n\n" +
                        "Shared via Konkan Sagar Suraksha.",
                        beach.getName(), beach.getSector(), beach.getDistrict(),
                        beach.getRiskLevel(), beach.getWaveHeight(), beach.getWavePeriod(),
                        beach.getRipVelocity(), beach.getTideStatus(), beach.getSafetyTip(),
                        beach.getLatitude(), beach.getLongitude());

                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Coastal Safety: " + beach.getName());
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                startActivity(Intent.createChooser(shareIntent, "Share Beach Advisory"));
            });
        }
    }
}

