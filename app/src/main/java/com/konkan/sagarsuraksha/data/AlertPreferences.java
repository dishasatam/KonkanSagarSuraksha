package com.konkan.sagarsuraksha.data;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Manages user preferences for Rip Current danger alerts and notifications.
 */
public class AlertPreferences {

    private static final String PREF_NAME = "rip_alert_settings";

    public static final String KEY_ALERTS_ENABLED = "key_alerts_enabled";
    public static final String KEY_DANGER_THRESHOLD = "key_danger_threshold";
    public static final String KEY_SOUND_ENABLED = "key_sound_enabled";
    public static final String KEY_VIBRATE_ENABLED = "key_vibrate_enabled";
    public static final String KEY_HEADSUP_ENABLED = "key_headsup_enabled";

    public static final String KEY_DISTRICT_PALGHAR = "key_dist_palghar";
    public static final String KEY_DISTRICT_RAIGAD = "key_dist_raigad";
    public static final String KEY_DISTRICT_RATNAGIRI = "key_dist_ratnagiri";
    public static final String KEY_DISTRICT_SINDHUDURG = "key_dist_sindhudurg";

    public static final String THRESHOLD_HIGH_ONLY = "HIGH";
    public static final String THRESHOLD_MODERATE_HIGH = "MODERATE";
    public static final String THRESHOLD_ALL = "ALL";

    private static SharedPreferences getPrefs(Context context) {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public static boolean isAlertsEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_ALERTS_ENABLED, true);
    }

    public static void setAlertsEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_ALERTS_ENABLED, enabled).apply();
    }

    public static String getDangerThreshold(Context context) {
        return getPrefs(context).getString(KEY_DANGER_THRESHOLD, THRESHOLD_MODERATE_HIGH);
    }

    public static void setDangerThreshold(Context context, String threshold) {
        getPrefs(context).edit().putString(KEY_DANGER_THRESHOLD, threshold).apply();
    }

    public static boolean isSoundEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_SOUND_ENABLED, true);
    }

    public static void setSoundEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_SOUND_ENABLED, enabled).apply();
    }

    public static boolean isVibrateEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_VIBRATE_ENABLED, true);
    }

    public static void setVibrateEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_VIBRATE_ENABLED, enabled).apply();
    }

    public static boolean isHeadsUpEnabled(Context context) {
        return getPrefs(context).getBoolean(KEY_HEADSUP_ENABLED, true);
    }

    public static void setHeadsUpEnabled(Context context, boolean enabled) {
        getPrefs(context).edit().putBoolean(KEY_HEADSUP_ENABLED, enabled).apply();
    }

    public static boolean isDistrictMonitored(Context context, String district) {
        if (district == null) return true;
        SharedPreferences prefs = getPrefs(context);
        String d = district.toLowerCase().trim();
        if (d.contains("palghar")) return prefs.getBoolean(KEY_DISTRICT_PALGHAR, true);
        if (d.contains("raigad")) return prefs.getBoolean(KEY_DISTRICT_RAIGAD, true);
        if (d.contains("ratnagiri")) return prefs.getBoolean(KEY_DISTRICT_RATNAGIRI, true);
        if (d.contains("sindhudurg")) return prefs.getBoolean(KEY_DISTRICT_SINDHUDURG, true);
        return true;
    }

    public static void setDistrictMonitored(Context context, String district, boolean monitored) {
        if (district == null) return;
        SharedPreferences.Editor editor = getPrefs(context).edit();
        String d = district.toLowerCase().trim();
        if (d.contains("palghar")) editor.putBoolean(KEY_DISTRICT_PALGHAR, monitored);
        else if (d.contains("raigad")) editor.putBoolean(KEY_DISTRICT_RAIGAD, monitored);
        else if (d.contains("ratnagiri")) editor.putBoolean(KEY_DISTRICT_RATNAGIRI, monitored);
        else if (d.contains("sindhudurg")) editor.putBoolean(KEY_DISTRICT_SINDHUDURG, monitored);
        editor.apply();
    }
}
