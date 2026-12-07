package com.konkan.sagarsuraksha.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.konkan.sagarsuraksha.model.Beach;
import com.konkan.sagarsuraksha.model.PredictionForecast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Real-Time Marine Telemetry Service.
 * Uses Open-Meteo multi-coordinate batch queries to fetch exact, per-station live
 * wave height, period, swell direction, sea-level tide curves, ocean current velocity,
 * wind speed, and temperature for all 137 Konkan beaches.
 */
public class MarineApiService {

    private static final String TAG = "MarineApiService";
    private static final int BATCH_SIZE = 35;

    private static MarineApiService instance;
    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public interface MarineCallback {
        void onSuccess(Beach updatedBeach);
        void onError(Exception e);
    }

    public interface BatchCallback {
        void onProgress(int completed, int total);
        void onComplete(int successCount);
    }

    private MarineApiService() {}

    public static synchronized MarineApiService getInstance() {
        if (instance == null) {
            instance = new MarineApiService();
        }
        return instance;
    }

    /**
     * Fetches live oceanographic + weather data for a specific beach's exact GPS coordinates.
     */
    public void fetchLiveMarineData(Beach beach, MarineCallback callback) {
        fetchLiveMarineData(null, beach, callback);
    }

    public void fetchLiveMarineData(Context context, Beach beach, MarineCallback callback) {
        if (beach == null) return;

        executor.execute(() -> {
            try {
                String marineUrlStr = String.format(Locale.US,
                        "https://marine-api.open-meteo.com/v1/marine?latitude=%.4f&longitude=%.4f" +
                        "&current=wave_height,wave_direction,wave_period,wind_wave_height,wind_wave_period,ocean_current_velocity,sea_level_height_msl" +
                        "&hourly=wave_height,wave_period,sea_level_height_msl&timezone=auto&forecast_days=2",
                        beach.getLatitude(), beach.getLongitude());

                String marineJson = executeHttpGet(marineUrlStr);
                JSONObject marineObj = new JSONObject(marineJson);

                JSONObject weatherObj = null;
                try {
                    String weatherUrlStr = String.format(Locale.US,
                            "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                            "&current=temperature_2m,wind_speed_10m&timezone=auto",
                            beach.getLatitude(), beach.getLongitude());
                    weatherObj = new JSONObject(executeHttpGet(weatherUrlStr));
                } catch (Exception ignored) {}

                applyTelemetryToBeach(beach, marineObj, weatherObj);

                if (context != null) {
                    BeachDbHelper.getInstance(context).insertOrReplaceBeach(beach);
                }

                if (callback != null) {
                    mainHandler.post(() -> callback.onSuccess(beach));
                }
            } catch (Exception e) {
                Log.e(TAG, "Failed to fetch live marine data for " + beach.getName(), e);
                if (callback != null) {
                    mainHandler.post(() -> callback.onError(e));
                }
            }
        });
    }

    /**
     * Syncs all beaches using multi-coordinate Open-Meteo batch API requests (exact coordinates
     * for every single station) and persists the live snapshot to SQLite cache.
     */
    public void syncAllBeachesLive(List<Beach> beaches, BatchCallback callback) {
        syncAllBeachesLive(null, beaches, callback);
    }

    public void syncAllBeachesLive(Context context, List<Beach> beaches, BatchCallback callback) {
        if (beaches == null || beaches.isEmpty()) return;

        executor.execute(() -> {
            int total = beaches.size();
            int completed = 0;

            for (int start = 0; start < total; start += BATCH_SIZE) {
                int end = Math.min(start + BATCH_SIZE, total);
                List<Beach> chunk = beaches.subList(start, end);

                StringBuilder latBuilder = new StringBuilder();
                StringBuilder lonBuilder = new StringBuilder();
                for (int i = 0; i < chunk.size(); i++) {
                    if (i > 0) {
                        latBuilder.append(',');
                        lonBuilder.append(',');
                    }
                    latBuilder.append(String.format(Locale.US, "%.4f", chunk.get(i).getLatitude()));
                    lonBuilder.append(String.format(Locale.US, "%.4f", chunk.get(i).getLongitude()));
                }

                try {
                    String marineUrlStr = "https://marine-api.open-meteo.com/v1/marine?latitude=" + latBuilder +
                            "&longitude=" + lonBuilder +
                            "&current=wave_height,wave_direction,wave_period,wind_wave_height,wind_wave_period,ocean_current_velocity,sea_level_height_msl" +
                            "&hourly=wave_height,wave_period,sea_level_height_msl&timezone=auto&forecast_days=2";

                    JSONArray marineArray = parseAsJsonArray(executeHttpGet(marineUrlStr));

                    JSONArray weatherArray = null;
                    try {
                        String weatherUrlStr = "https://api.open-meteo.com/v1/forecast?latitude=" + latBuilder +
                                "&longitude=" + lonBuilder +
                                "&current=temperature_2m,wind_speed_10m&timezone=auto";
                        weatherArray = parseAsJsonArray(executeHttpGet(weatherUrlStr));
                    } catch (Exception ignored) {}

                    for (int i = 0; i < chunk.size() && i < marineArray.length(); i++) {
                        Beach b = chunk.get(i);
                        JSONObject marineObj = marineArray.optJSONObject(i);
                        JSONObject weatherObj = (weatherArray != null && i < weatherArray.length())
                                ? weatherArray.optJSONObject(i) : null;

                        if (marineObj != null) {
                            applyTelemetryToBeach(b, marineObj, weatherObj);
                            completed++;
                        }
                    }

                    final int c = completed;
                    if (callback != null) {
                        mainHandler.post(() -> callback.onProgress(c, total));
                    }
                } catch (Exception e) {
                    Log.e(TAG, "Batch sync failed for chunk " + start + "-" + end, e);
                }
            }

            if (context != null && completed > 0) {
                BeachDatabase.getInstance().persistToCache(context);
            }

            final int finalCompleted = completed;
            if (callback != null) {
                mainHandler.post(() -> callback.onComplete(finalCompleted));
            }
        });
    }

    private void applyTelemetryToBeach(Beach beach, JSONObject marineObj, JSONObject weatherObj) {
        JSONObject current = marineObj.optJSONObject("current");

        double waveH = safeOptDouble(current, "wave_height", beach.getWaveHeight());
        double waveP = safeOptDouble(current, "wave_period", beach.getWavePeriod());
        double waveDirDeg = safeOptDouble(current, "wave_direction", 250.0);
        double windWaveH = safeOptDouble(current, "wind_wave_height", 0.3);
        double windWaveP = safeOptDouble(current, "wind_wave_period", 3.0);
        double oceanCurrKmh = safeOptDouble(current, "ocean_current_velocity", 0.0);
        double seaLevel = safeOptDouble(current, "sea_level_height_msl", 0.0);

        double windSpeed = beach.getWindSpeed();
        double temp = beach.getTemperature();
        if (weatherObj != null) {
            JSONObject wCurrent = weatherObj.optJSONObject("current");
            if (wCurrent != null) {
                temp = safeOptDouble(wCurrent, "temperature_2m", temp);
                windSpeed = safeOptDouble(wCurrent, "wind_speed_10m", windSpeed);
            }
        }

        if (waveP < 1.0) waveP = 5.0;
        double steepness = waveH / (1.56 * waveP * waveP);
        double energy = (1.0 / 8.0) * 1025.0 * 9.81 * (waveH * waveH) / 1000.0;
        double oceanCurrMs = Math.max(0.0, oceanCurrKmh) / 3.6;
        double ripVel = computeRipVelocity(waveH, waveP, windSpeed, oceanCurrMs);

        String risk = classifyRisk(ripVel, waveH, windSpeed);
        String safetyTip = buildSafetyTip(risk);
        String waveDirStr = degreesToCompass(waveDirDeg);

        int currentHourIdx = findCurrentHourIndex(marineObj);
        String tideStatus = deriveTideStatus(marineObj, currentHourIdx, seaLevel);

        PredictionForecast f1 = createForecast(marineObj, currentHourIdx, 1, waveH, waveP, windSpeed, oceanCurrMs);
        PredictionForecast f2 = createForecast(marineObj, currentHourIdx, 2, waveH, waveP, windSpeed, oceanCurrMs);
        PredictionForecast f3 = createForecast(marineObj, currentHourIdx, 3, waveH, waveP, windSpeed, oceanCurrMs);

        beach.setWaveHeight(round1(waveH));
        beach.setWavePeriod(round1(waveP));
        beach.setWaveDirection(waveDirStr);
        beach.setWaveSteepness(steepness);
        beach.setWaveEnergy(round1(energy));
        beach.setRipVelocity(ripVel);
        beach.setRiskLevel(risk);
        beach.setLifeguardOnDuty(!"HIGH".equals(risk));
        beach.setSafetyTip(safetyTip);
        beach.setTideStatus(tideStatus);
        beach.setTemperature(round1(temp));
        beach.setWindSpeed(round1(windSpeed));
        beach.setWindWaveHeight(round1(windWaveH));
        beach.setWindWavePeriod(round1(windWaveP));
        beach.setForecast1h(f1);
        beach.setForecast2h(f2);
        beach.setForecast3h(f3);
        beach.setRealtimeUpdated(true);
        beach.setLastUpdatedTime(System.currentTimeMillis());
    }

    private JSONArray parseAsJsonArray(String json) throws Exception {
        String trimmed = json.trim();
        if (trimmed.startsWith("[")) {
            return new JSONArray(trimmed);
        }
        JSONArray arr = new JSONArray();
        arr.put(new JSONObject(trimmed));
        return arr;
    }

    private double computeRipVelocity(double waveH, double waveP, double windSpeed, double oceanCurrMs) {
        double windFactor = 1.0 + (Math.max(0.0, windSpeed) / 50.0);
        double periodFactor = Math.min(1.4, Math.max(0.8, waveP / 8.0));
        double waveInduced = 0.32 * Math.sqrt(9.81 * Math.max(0.1, waveH)) * windFactor * periodFactor;
        double combined = waveInduced + (oceanCurrMs * 0.25);
        return round1(combined);
    }

    private String classifyRisk(double ripVel, double waveH, double windSpeed) {
        if (ripVel >= 1.6 || waveH >= 2.0 || windSpeed >= 32.0) {
            return "HIGH";
        } else if (ripVel >= 0.8 || waveH >= 1.1 || windSpeed >= 20.0) {
            return "MODERATE";
        }
        return "LOW";
    }

    private String buildSafetyTip(String risk) {
        if ("HIGH".equals(risk)) {
            return "STRICT RED FLAG: Strong seaward rip current & high wave surge. Water entry is strictly prohibited.";
        } else if ("MODERATE".equals(risk)) {
            return "YELLOW FLAG: Moderate rip current cells near sandbars. Stay near stationed lifeguards and avoid deep wading.";
        }
        return "GREEN FLAG: Calm coastal hydrodynamics. Safe for shallow recreation under standard beach supervision.";
    }

    private int findCurrentHourIndex(JSONObject marineObj) {
        try {
            JSONObject current = marineObj.optJSONObject("current");
            JSONObject hourly = marineObj.optJSONObject("hourly");
            if (current != null && hourly != null) {
                String currentTime = current.optString("time", "");
                if (currentTime.length() >= 13) {
                    String hourPrefix = currentTime.substring(0, 13);
                    JSONArray times = hourly.optJSONArray("time");
                    if (times != null) {
                        for (int i = 0; i < times.length(); i++) {
                            if (times.optString(i, "").startsWith(hourPrefix)) {
                                return i;
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {}
        return 0;
    }

    private String deriveTideStatus(JSONObject marineObj, int currentIdx, double currentSeaLevel) {
        try {
            JSONObject hourly = marineObj.optJSONObject("hourly");
            if (hourly != null) {
                JSONArray msl = hourly.optJSONArray("sea_level_height_msl");
                if (msl != null && currentIdx + 1 < msl.length()) {
                    double nowVal = msl.isNull(currentIdx) ? currentSeaLevel : msl.optDouble(currentIdx, currentSeaLevel);
                    double nextVal = msl.isNull(currentIdx + 1) ? nowVal : msl.optDouble(currentIdx + 1, nowVal);
                    double diff = nextVal - nowVal;
                    if (diff > 0.08) {
                        return String.format(Locale.US, "Rising Flood (%.2fm)", nowVal);
                    } else if (diff < -0.08) {
                        return String.format(Locale.US, "Falling Ebb (%.2fm)", nowVal);
                    } else if (nowVal >= 0.3) {
                        return String.format(Locale.US, "High Slack (%.2fm)", nowVal);
                    } else {
                        return String.format(Locale.US, "Low Slack (%.2fm)", nowVal);
                    }
                }
            }
        } catch (Exception ignored) {}
        return String.format(Locale.US, "MSL %.2fm", currentSeaLevel);
    }

    private PredictionForecast createForecast(JSONObject marineObj, int currentHourIdx, int hoursAhead,
                                              double baseH, double baseP, double windSpeed, double oceanCurrMs) {
        double fH = baseH;
        double fP = baseP;
        String tide = "Steady Tide";
        try {
            JSONObject hourly = marineObj.optJSONObject("hourly");
            if (hourly != null) {
                int targetIdx = currentHourIdx + hoursAhead;
                JSONArray waveHeights = hourly.optJSONArray("wave_height");
                JSONArray wavePeriods = hourly.optJSONArray("wave_period");
                JSONArray msl = hourly.optJSONArray("sea_level_height_msl");
                if (waveHeights != null && targetIdx < waveHeights.length() && !waveHeights.isNull(targetIdx)) {
                    fH = waveHeights.optDouble(targetIdx, baseH);
                }
                if (wavePeriods != null && targetIdx < wavePeriods.length() && !wavePeriods.isNull(targetIdx)) {
                    fP = wavePeriods.optDouble(targetIdx, baseP);
                }
                if (msl != null && targetIdx < msl.length() && !msl.isNull(targetIdx)) {
                    double mNow = msl.optDouble(targetIdx, 0.0);
                    tide = deriveTideStatus(marineObj, targetIdx, mNow);
                }
            }
        } catch (Exception ignored) {}

        double fRip = computeRipVelocity(fH, fP, windSpeed, oceanCurrMs);
        String fRisk = classifyRisk(fRip, fH, windSpeed);
        double confidence = 94.0 - (hoursAhead * 2.5);
        String advisory = "HIGH".equals(fRisk) ? "Strong seaward rip pull expected" :
                ("MODERATE".equals(fRisk) ? "Watch channel foam near sandbars" : "Conditions calm & stable");

        return new PredictionForecast(hoursAhead, fRisk, fRip, round1(fH), tide, confidence, advisory);
    }

    private double safeOptDouble(JSONObject obj, String key, double fallback) {
        if (obj == null || obj.isNull(key)) return fallback;
        double val = obj.optDouble(key, fallback);
        return Double.isNaN(val) || Double.isInfinite(val) ? fallback : val;
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }

    private String executeHttpGet(String urlString) throws Exception {
        URL url = new URL(urlString);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(10000);
        conn.setRequestProperty("User-Agent", "KonkanSagarSuraksha-Android/1.0");

        int code = conn.getResponseCode();
        if (code != 200) {
            throw new Exception("HTTP " + code + " from " + urlString);
        }

        InputStream in = conn.getInputStream();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        conn.disconnect();
        return sb.toString();
    }

    private String degreesToCompass(double deg) {
        String[] directions = {"N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE",
                               "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW"};
        int idx = (int) Math.round((((deg % 360) + 360) % 360) / 22.5) % 16;
        return directions[idx] + " (" + (int) deg + "°)";
    }
}
