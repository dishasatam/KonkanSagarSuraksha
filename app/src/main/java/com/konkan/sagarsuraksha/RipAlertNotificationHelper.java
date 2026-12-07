package com.konkan.sagarsuraksha;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.konkan.sagarsuraksha.data.AlertPreferences;
import com.konkan.sagarsuraksha.data.BeachDatabase;
import com.konkan.sagarsuraksha.model.Beach;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages rip current danger notifications for Konkan coastal stations.
 * Fully honors user settings from AlertPreferences:
 * enable/disable toggle, severity threshold, district filters, audio and vibration.
 */
public class RipAlertNotificationHelper {

    public static final String CHANNEL_ID = "rip_current_alerts";
    public static final String CHANNEL_NAME = "Rip Current Danger Alerts";
    public static final String CHANNEL_DESC = "Real-time high-risk rip current warnings for Konkan coast";
    private static final int NOTIF_ID_GROUP_SUMMARY = 1001;
    private static final int NOTIF_ID_BASE = 2000;
    private static final int NOTIF_ID_TEST = 9999;

    private final Context context;

    public RipAlertNotificationHelper(Context context) {
        this.context = context.getApplicationContext();
        createNotificationChannel();
    }

    /**
     * Scans the beach database and fires system notifications according to AlertPreferences.
     */
    public void checkAndNotify() {
        if (!AlertPreferences.isAlertsEnabled(context)) {
            return;
        }

        String threshold = AlertPreferences.getDangerThreshold(context);
        List<Beach> candidateBeaches = BeachDatabase.getInstance().getAllBeaches();
        List<Beach> alertBeaches = new ArrayList<>();

        for (Beach b : candidateBeaches) {
            // Check district monitoring filter
            if (!AlertPreferences.isDistrictMonitored(context, b.getDistrict())) {
                continue;
            }

            // Check danger threshold
            String risk = b.getRiskLevel();
            if (AlertPreferences.THRESHOLD_HIGH_ONLY.equalsIgnoreCase(threshold)) {
                if ("HIGH".equalsIgnoreCase(risk)) {
                    alertBeaches.add(b);
                }
            } else if (AlertPreferences.THRESHOLD_MODERATE_HIGH.equalsIgnoreCase(threshold)) {
                if ("HIGH".equalsIgnoreCase(risk) || "MODERATE".equalsIgnoreCase(risk)) {
                    alertBeaches.add(b);
                }
            } else {
                alertBeaches.add(b);
            }
        }

        if (alertBeaches.isEmpty()) return;

        NotificationManagerCompat nm = NotificationManagerCompat.from(context);

        Intent tapIntent = new Intent(context, MainActivity.class);
        tapIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        // Group summary notification
        String summaryTitle = "⚠️ " + alertBeaches.size() + " Rip Current Hazard Zones";
        StringBuilder summaryText = new StringBuilder();
        int count = Math.min(3, alertBeaches.size());
        for (int i = 0; i < count; i++) {
            Beach b = alertBeaches.get(i);
            summaryText.append(b.getName()).append(" (").append(b.getDistrict()).append(" - ").append(b.getRiskLevel()).append(")");
            if (i < count - 1) summaryText.append("\n");
        }
        if (alertBeaches.size() > 3) {
            summaryText.append("\n+ ").append(alertBeaches.size() - 3).append(" more active danger zones");
        }

        NotificationCompat.Builder summaryBuilder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shield_alert)
                .setContentTitle(summaryTitle)
                .setContentText(summaryText.toString())
                .setStyle(new NotificationCompat.BigTextStyle().bigText(summaryText.toString()))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setGroupSummary(true)
                .setGroup("rip_alerts")
                .setColor(0xFFDC2626);

        if (!AlertPreferences.isSoundEnabled(context)) {
            summaryBuilder.setSilent(true);
        }
        if (AlertPreferences.isVibrateEnabled(context)) {
            summaryBuilder.setVibrate(new long[]{0, 400, 200, 400});
        }

        try {
            nm.notify(NOTIF_ID_GROUP_SUMMARY, summaryBuilder.build());
        } catch (SecurityException ignored) {
        }

        // Fire individual alert cards for top 3 hazard zones
        for (int i = 0; i < Math.min(3, alertBeaches.size()); i++) {
            Beach b = alertBeaches.get(i);
            String title = ("HIGH".equalsIgnoreCase(b.getRiskLevel()) ? "🔴 RED ALERT: " : "🟡 ADVISORY: ") + b.getName();
            String body = String.format("Rip speed %.1f m/s · %s Coast · %s",
                    b.getRipVelocity(), b.getDistrict(), b.getSafetyTip());

            NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_shield_alert)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .setGroup("rip_alerts")
                    .setColor("HIGH".equalsIgnoreCase(b.getRiskLevel()) ? 0xFFDC2626 : 0xFFD97706);

            if (!AlertPreferences.isSoundEnabled(context)) {
                builder.setSilent(true);
            }
            if (AlertPreferences.isVibrateEnabled(context)) {
                builder.setVibrate(new long[]{0, 350, 150, 350});
            }

            try {
                nm.notify(NOTIF_ID_BASE + i, builder.build());
            } catch (SecurityException ignored) {
            }
        }
    }

    /**
     * Fires a simulated test alert so the user can verify sound, vibration, and visual banners.
     */
    public void fireTestAlert() {
        NotificationManagerCompat nm = NotificationManagerCompat.from(context);

        Intent tapIntent = new Intent(context, MainActivity.class);
        tapIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                context, 0, tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shield_alert)
                .setContentTitle("🚨 TEST RIP CURRENT ALERT — HIGH RISK")
                .setContentText("Kashid Beach (Raigad) • Rip Velocity 2.7 m/s • Wave 2.9 m. Ocean sirens & coastal safety alerts active!")
                .setStyle(new NotificationCompat.BigTextStyle().bigText(
                        "Kashid Beach (Raigad Coast)\n" +
                        "⚠️ Rip Current Pull: 2.7 m/s (Dangerous seaward channel)\n" +
                        "🌊 Wave Height: 2.9 m | Period: 12.4s (Ebb Tide)\n" +
                        "🛡️ Status: Strict Red Flag Active. All coastal alert systems operational."))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setColor(0xFFDC2626);

        if (!AlertPreferences.isSoundEnabled(context)) {
            builder.setSilent(true);
        } else {
            Uri soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            builder.setSound(soundUri);
        }
        if (AlertPreferences.isVibrateEnabled(context)) {
            builder.setVibrate(new long[]{0, 500, 200, 500});
        }

        try {
            nm.notify(NOTIF_ID_TEST, builder.build());
        } catch (SecurityException ignored) {
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, CHANNEL_NAME, NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(CHANNEL_DESC);
            channel.enableVibration(true);
            channel.setShowBadge(true);

            Uri defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            AudioAttributes audioAttributes = new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                    .build();
            channel.setSound(defaultSound, audioAttributes);

            NotificationManager nm = context.getSystemService(NotificationManager.class);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }
}
