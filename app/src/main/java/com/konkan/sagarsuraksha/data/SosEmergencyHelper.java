package com.konkan.sagarsuraksha.data;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.location.Location;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.os.Vibrator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.Window;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import com.konkan.sagarsuraksha.R;
import com.konkan.sagarsuraksha.model.Beach;

import java.util.Locale;

/**
 * Real-Life Emergency SOS Helper.
 * Dispatches live GPS distress alerts, dials coastal emergency lines,
 * and sounds acoustic beach rescue sirens.
 */
public class SosEmergencyHelper {

    private final Context context;
    private ToneGenerator toneGenerator;
    private Vibrator vibrator;
    private final Handler sirenHandler = new Handler(Looper.getMainLooper());
    private Runnable sirenRunnable;
    private boolean isSirenActive = false;

    public SosEmergencyHelper(Context context) {
        this.context = context;
        try {
            toneGenerator = new ToneGenerator(AudioManager.STREAM_ALARM, 100);
            vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);
        } catch (Exception ignored) {}
    }

    /**
     * Opens the full Emergency Dispatch & Siren Dialog.
     */
    public void showEmergencyDialog(Location userLoc, Beach nearestBeach) {
        Dialog dialog = new Dialog(context);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setContentView(R.layout.dialog_sos_emergency);

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            dialog.getWindow().setLayout(
                    (int) (context.getResources().getDisplayMetrics().widthPixels * 0.92),
                    android.view.ViewGroup.LayoutParams.WRAP_CONTENT
            );
        }

        TextView tvGpsCoords = dialog.findViewById(R.id.tvSosGpsCoords);
        TextView tvNearestBeach = dialog.findViewById(R.id.tvSosNearestBeach);
        Button btnCallCoastGuard = dialog.findViewById(R.id.btnSosCallCoastGuard);
        Button btnCall112 = dialog.findViewById(R.id.btnSosCall112);
        Button btnCall108 = dialog.findViewById(R.id.btnSosCall108);
        Button btnShareDistress = dialog.findViewById(R.id.btnSosShareGps);
        Button btnToggleSiren = dialog.findViewById(R.id.btnSosToggleSiren);
        View btnClose = dialog.findViewById(R.id.btnSosClose);

        // Populate location
        double lat = userLoc != null ? userLoc.getLatitude() : (nearestBeach != null ? nearestBeach.getLatitude() : 18.6414);
        double lon = userLoc != null ? userLoc.getLongitude() : (nearestBeach != null ? nearestBeach.getLongitude() : 72.8722);
        String beachName = nearestBeach != null ? nearestBeach.getName() + " (" + nearestBeach.getDistrict() + ")" : "Konkan Coastline";

        tvGpsCoords.setText(String.format(Locale.US, "GPS: %.4f° N, %.4f° E", lat, lon));
        tvNearestBeach.setText("Sector: " + beachName);

        // Dial 1554 (Coast Guard)
        btnCallCoastGuard.setOnClickListener(v -> dialNumber("1554"));

        // Dial 112 (National Emergency)
        btnCall112.setOnClickListener(v -> dialNumber("112"));

        // Dial 108 (Medical Ambulance)
        if (btnCall108 != null) {
            btnCall108.setOnClickListener(v -> dialNumber("108"));
        }

        // Share Distress Message via WhatsApp / SMS
        btnShareDistress.setOnClickListener(v -> {
            String mapUrl = String.format(Locale.US, "https://maps.google.com/?q=%.5f,%.5f", lat, lon);
            String message = String.format(Locale.US,
                    "🚨 EMERGENCY SOS — ARABIAN SEA / KONKAN COAST!\n\n" +
                    "I need immediate coastal rescue/assistance near %s.\n\n" +
                    "📍 Coordinates: %.4f° N, %.4f° E\n" +
                    "🗺 Live Google Maps Pin: %s\n\n" +
                    "Sent from Konkan Sagar Suraksha Lifeline.",
                    beachName, lat, lon, mapUrl);

            Intent sendIntent = new Intent(Intent.ACTION_SEND);
            sendIntent.setType("text/plain");
            sendIntent.putExtra(Intent.EXTRA_SUBJECT, "EMERGENCY SOS: Coastal Distress Alert");
            sendIntent.putExtra(Intent.EXTRA_TEXT, message);
            context.startActivity(Intent.createChooser(sendIntent, "Broadcast Emergency Location"));
        });

        // Toggle Acoustic Siren
        btnToggleSiren.setOnClickListener(v -> {
            if (isSirenActive) {
                stopSiren();
                btnToggleSiren.setText("🔊 SOUND BEACH RESCUE SIREN");
                btnToggleSiren.setBackgroundResource(R.drawable.bg_btn_sos);
            } else {
                startSiren();
                btnToggleSiren.setText("🛑 STOP RESCUE SIREN");
                btnToggleSiren.setBackgroundColor(0xFFFF1744);
            }
        });

        btnClose.setOnClickListener(v -> {
            stopSiren();
            dialog.dismiss();
        });

        dialog.setOnDismissListener(d -> stopSiren());
        dialog.show();
    }

    public void startSiren() {
        if (isSirenActive) return;
        isSirenActive = true;

        sirenRunnable = new Runnable() {
            private int count = 0;
            @Override
            public void run() {
                if (!isSirenActive) return;
                try {
                    if (toneGenerator != null) {
                        toneGenerator.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 300);
                    }
                    if (vibrator != null) {
                        vibrator.vibrate(280);
                    }
                } catch (Exception ignored) {}

                count++;
                sirenHandler.postDelayed(this, 500);
            }
        };
        sirenHandler.post(sirenRunnable);
    }

    public void stopSiren() {
        isSirenActive = false;
        if (sirenHandler != null && sirenRunnable != null) {
            sirenHandler.removeCallbacks(sirenRunnable);
        }
        if (toneGenerator != null) {
            try {
                toneGenerator.stopTone();
            } catch (Exception ignored) {}
        }
    }

    private void dialNumber(String phoneNumber) {
        try {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + phoneNumber));
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "Dialing: " + phoneNumber, Toast.LENGTH_SHORT).show();
        }
    }
}
