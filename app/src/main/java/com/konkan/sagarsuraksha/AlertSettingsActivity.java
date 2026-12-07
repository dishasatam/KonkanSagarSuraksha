package com.konkan.sagarsuraksha;

import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageButton;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.SwitchCompat;

import com.konkan.sagarsuraksha.data.AlertPreferences;

public class AlertSettingsActivity extends AppCompatActivity {

    private SwitchCompat switchMasterAlert;
    private TextView tvAlertStatusSubtitle;
    private RadioGroup rgThreshold;
    private RadioButton rbHighOnly, rbModerateHigh, rbAllAlerts;
    private SwitchCompat switchSound;
    private SwitchCompat switchVibration;
    private CheckBox cbPalghar, cbRaigad, cbRatnagiri, cbSindhudurg;
    private Button btnTestAlert;
    private Button btnSaveAlertSettings;
    private ImageButton btnBack;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_alert_settings);

        initViews();
        loadPreferences();
        setupListeners();
    }

    private void initViews() {
        btnBack = findViewById(R.id.btnBack);
        switchMasterAlert = findViewById(R.id.switchMasterAlert);
        tvAlertStatusSubtitle = findViewById(R.id.tvAlertStatusSubtitle);
        rgThreshold = findViewById(R.id.rgThreshold);
        rbHighOnly = findViewById(R.id.rbHighOnly);
        rbModerateHigh = findViewById(R.id.rbModerateHigh);
        rbAllAlerts = findViewById(R.id.rbAllAlerts);
        switchSound = findViewById(R.id.switchSound);
        switchVibration = findViewById(R.id.switchVibration);
        cbPalghar = findViewById(R.id.cbPalghar);
        cbRaigad = findViewById(R.id.cbRaigad);
        cbRatnagiri = findViewById(R.id.cbRatnagiri);
        cbSindhudurg = findViewById(R.id.cbSindhudurg);
        btnTestAlert = findViewById(R.id.btnTestAlert);
        btnSaveAlertSettings = findViewById(R.id.btnSaveAlertSettings);
    }

    private void loadPreferences() {
        boolean enabled = AlertPreferences.isAlertsEnabled(this);
        switchMasterAlert.setChecked(enabled);
        updateMasterStatus(enabled);

        String threshold = AlertPreferences.getDangerThreshold(this);
        if (AlertPreferences.THRESHOLD_HIGH_ONLY.equalsIgnoreCase(threshold)) {
            rbHighOnly.setChecked(true);
        } else if (AlertPreferences.THRESHOLD_ALL.equalsIgnoreCase(threshold)) {
            rbAllAlerts.setChecked(true);
        } else {
            rbModerateHigh.setChecked(true);
        }

        switchSound.setChecked(AlertPreferences.isSoundEnabled(this));
        switchVibration.setChecked(AlertPreferences.isVibrateEnabled(this));

        cbPalghar.setChecked(AlertPreferences.isDistrictMonitored(this, "Palghar"));
        cbRaigad.setChecked(AlertPreferences.isDistrictMonitored(this, "Raigad"));
        cbRatnagiri.setChecked(AlertPreferences.isDistrictMonitored(this, "Ratnagiri"));
        cbSindhudurg.setChecked(AlertPreferences.isDistrictMonitored(this, "Sindhudurg"));
    }

    private void setupListeners() {
        btnBack.setOnClickListener(v -> finish());

        switchMasterAlert.setOnCheckedChangeListener((buttonView, isChecked) -> {
            updateMasterStatus(isChecked);
            AlertPreferences.setAlertsEnabled(this, isChecked);
        });

        btnTestAlert.setOnClickListener(v -> {
            new RipAlertNotificationHelper(this).fireTestAlert();
            Toast.makeText(this, "🚨 Test Rip Current Alert Dispatched! Check notification shade.", Toast.LENGTH_LONG).show();
        });

        btnSaveAlertSettings.setOnClickListener(v -> {
            savePreferences();
            Toast.makeText(this, "✓ Rip Current Alert settings saved & active!", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void updateMasterStatus(boolean enabled) {
        if (enabled) {
            tvAlertStatusSubtitle.setText("Live coastal monitoring active");
            tvAlertStatusSubtitle.setTextColor(0xFF16A34A);
        } else {
            tvAlertStatusSubtitle.setText("Alert notifications paused");
            tvAlertStatusSubtitle.setTextColor(0xFF64748B);
        }
    }

    private void savePreferences() {
        AlertPreferences.setAlertsEnabled(this, switchMasterAlert.isChecked());

        String threshold = AlertPreferences.THRESHOLD_MODERATE_HIGH;
        if (rbHighOnly.isChecked()) {
            threshold = AlertPreferences.THRESHOLD_HIGH_ONLY;
        } else if (rbAllAlerts.isChecked()) {
            threshold = AlertPreferences.THRESHOLD_ALL;
        }
        AlertPreferences.setDangerThreshold(this, threshold);

        AlertPreferences.setSoundEnabled(this, switchSound.isChecked());
        AlertPreferences.setVibrateEnabled(this, switchVibration.isChecked());

        AlertPreferences.setDistrictMonitored(this, "Palghar", cbPalghar.isChecked());
        AlertPreferences.setDistrictMonitored(this, "Raigad", cbRaigad.isChecked());
        AlertPreferences.setDistrictMonitored(this, "Ratnagiri", cbRatnagiri.isChecked());
        AlertPreferences.setDistrictMonitored(this, "Sindhudurg", cbSindhudurg.isChecked());

        // Trigger notification check with new settings
        new RipAlertNotificationHelper(this).checkAndNotify();
    }
}
