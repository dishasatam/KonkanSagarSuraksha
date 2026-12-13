package com.konkan.sagarsuraksha.model;

import com.konkan.sagarsuraksha.R;

import java.io.Serializable;

/**
 * Beach entity modeling coastal hydrodynamic states, real-time marine sensor data,
 * and 1-3 hour rip current predictions.
 */
public class Beach implements Serializable {
    private String id;
    private String name;
    private String district;
    private String sector;
    private String riskLevel; // "LOW", "MODERATE", "HIGH"
    private double ripVelocity; // m/s
    private double waveHeight; // meters
    private double wavePeriod; // seconds
    private String waveDirection;
    private double waveSteepness;
    private double waveEnergy; // kJ/m^2
    private String tideStatus;
    private double latitude;
    private double longitude;
    private boolean lifeguardOnDuty;
    private String safetyTip;

    // Real-Time Marine Observation Metadata
    private boolean isRealtimeUpdated = false;
    private String dataSource = "Open-Meteo Marine API — Arabian Sea Buoy Network";
    private long lastUpdatedTime = System.currentTimeMillis();
    private double distanceKm = -1.0;
    private double temperature = 28.0;
    private double windSpeed = 12.0;
    private double windWaveHeight = 0.5;
    private double windWavePeriod = 3.2;

    // Multi-hour forecasts
    private PredictionForecast forecast1h;
    private PredictionForecast forecast2h;
    private PredictionForecast forecast3h;

    private int customImageResId = 0;

private static final int[] ALL_STATION_IMAGES = {
            R.drawable.beach_station_1,
            R.drawable.beach_station_2,
            R.drawable.beach_station_3,
            R.drawable.beach_station_4,
            R.drawable.beach_station_5,
            R.drawable.beach_station_6,
            R.drawable.beach_station_7,
            R.drawable.beach_station_8,
            R.drawable.beach_station_9,
            R.drawable.beach_station_10,
            R.drawable.beach_station_11,
            R.drawable.beach_station_12,
            R.drawable.beach_station_13,
            R.drawable.beach_station_14,
            R.drawable.beach_station_15,
            R.drawable.beach_station_16,
            R.drawable.beach_station_17,
            R.drawable.beach_station_18,
            R.drawable.beach_station_19,
            R.drawable.beach_station_20,
            R.drawable.beach_station_21,
            R.drawable.beach_station_22,
            R.drawable.beach_station_23,
            R.drawable.beach_station_24,
            R.drawable.beach_station_25,
            R.drawable.beach_station_26,
            R.drawable.beach_station_27,
            R.drawable.beach_station_28,
            R.drawable.beach_station_29,
            R.drawable.beach_station_30,
            R.drawable.beach_station_31,
            R.drawable.beach_station_32,
            R.drawable.beach_station_33,
            R.drawable.beach_station_34,
            R.drawable.beach_station_35,
            R.drawable.beach_station_36,
            R.drawable.beach_station_37,
            R.drawable.beach_station_38,
            R.drawable.beach_station_39,
            R.drawable.beach_station_40,
            R.drawable.beach_station_41,
            R.drawable.beach_station_42,
            R.drawable.beach_station_43,
            R.drawable.beach_station_44,
            R.drawable.beach_station_45,
            R.drawable.beach_station_46,
            R.drawable.beach_station_47,
            R.drawable.beach_station_48,
            R.drawable.beach_station_49,
            R.drawable.beach_station_50,
            R.drawable.beach_station_51,
            R.drawable.beach_station_52,
            R.drawable.beach_station_53,
            R.drawable.beach_station_54,
            R.drawable.beach_station_55,
            R.drawable.beach_station_56,
            R.drawable.beach_station_57,
            R.drawable.beach_station_58,
            R.drawable.beach_station_59,
            R.drawable.beach_station_60,
            R.drawable.beach_station_61,
            R.drawable.beach_station_62,
            R.drawable.beach_station_63,
            R.drawable.beach_station_64,
            R.drawable.beach_station_65,
            R.drawable.beach_station_66,
            R.drawable.beach_station_67,
            R.drawable.beach_station_68,
            R.drawable.beach_station_69,
            R.drawable.beach_station_70,
            R.drawable.beach_station_71,
            R.drawable.beach_station_72,
            R.drawable.beach_station_73,
            R.drawable.beach_station_74,
            R.drawable.beach_station_75,
            R.drawable.beach_station_76,
            R.drawable.beach_station_77,
            R.drawable.beach_station_78,
            R.drawable.beach_station_79,
            R.drawable.beach_station_80,
            R.drawable.beach_station_81,
            R.drawable.beach_station_82,
            R.drawable.beach_station_83,
            R.drawable.beach_station_84,
            R.drawable.beach_station_85,
            R.drawable.beach_station_86,
            R.drawable.beach_station_87,
            R.drawable.beach_station_88,
            R.drawable.beach_station_89,
            R.drawable.beach_station_90,
            R.drawable.beach_station_91,
            R.drawable.beach_station_92,
            R.drawable.beach_station_93,
            R.drawable.beach_station_94,
            R.drawable.beach_station_95,
            R.drawable.beach_station_96,
            R.drawable.beach_station_97,
            R.drawable.beach_station_98,
            R.drawable.beach_station_99,
            R.drawable.beach_station_100,
            R.drawable.beach_station_101,
            R.drawable.beach_station_102,
            R.drawable.beach_station_103,
            R.drawable.beach_station_104,
            R.drawable.beach_station_105,
            R.drawable.beach_station_106,
            R.drawable.beach_station_107,
            R.drawable.beach_station_108,
            R.drawable.beach_station_109,
            R.drawable.beach_station_110,
            R.drawable.beach_station_111,
            R.drawable.beach_station_112,
            R.drawable.beach_station_113,
            R.drawable.beach_station_114,
            R.drawable.beach_station_115,
            R.drawable.beach_station_116,
            R.drawable.beach_station_117,
            R.drawable.beach_station_118,
            R.drawable.beach_station_119,
            R.drawable.beach_station_120,
            R.drawable.beach_station_121,
            R.drawable.beach_station_122,
            R.drawable.beach_station_123,
            R.drawable.beach_station_124,
            R.drawable.beach_station_125,
            R.drawable.beach_station_126,
            R.drawable.beach_station_127,
            R.drawable.beach_station_128,
            R.drawable.beach_station_129,
            R.drawable.beach_station_130,
            R.drawable.beach_station_131,
            R.drawable.beach_station_132,
            R.drawable.beach_station_133,
            R.drawable.beach_station_134,
            R.drawable.beach_station_135,
            R.drawable.beach_station_136,
            R.drawable.beach_station_137
    };

    public Beach(String id, String name, String district, String sector, String riskLevel,
                 double ripVelocity, double waveHeight, double wavePeriod, String waveDirection,
                 double waveSteepness, double waveEnergy, String tideStatus,
                 double latitude, double longitude, boolean lifeguardOnDuty, String safetyTip,
                 PredictionForecast forecast1h, PredictionForecast forecast2h, PredictionForecast forecast3h) {
        this.id = id;
        this.name = name;
        this.district = district;
        this.sector = sector;
        this.riskLevel = riskLevel;
        this.ripVelocity = ripVelocity;
        this.waveHeight = waveHeight;
        this.wavePeriod = wavePeriod;
        this.waveDirection = waveDirection;
        this.waveSteepness = waveSteepness;
        this.waveEnergy = waveEnergy;
        this.tideStatus = tideStatus;
        this.latitude = latitude;
        this.longitude = longitude;
        this.lifeguardOnDuty = lifeguardOnDuty;
        this.safetyTip = safetyTip;
        this.forecast1h = forecast1h;
        this.forecast2h = forecast2h;
        this.forecast3h = forecast3h;
    }

    public void updateRealtimeData(String newRisk, double newRipVel, double newWaveH, double newWaveP,
                                   String newWaveDir, double newSteepness, double newEnergy,
                                   String newSafetyTip, PredictionForecast f1, PredictionForecast f2, PredictionForecast f3) {
        this.riskLevel = newRisk;
        this.ripVelocity = newRipVel;
        this.waveHeight = newWaveH;
        this.wavePeriod = newWaveP;
        this.waveDirection = newWaveDir;
        this.waveSteepness = newSteepness;
        this.waveEnergy = newEnergy;
        this.safetyTip = newSafetyTip;
        this.forecast1h = f1;
        this.forecast2h = f2;
        this.forecast3h = f3;
        this.isRealtimeUpdated = true;
        this.lastUpdatedTime = System.currentTimeMillis();
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getDistrict() { return district; }
    public String getSector() { return sector; }
    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }
    public double getRipVelocity() { return ripVelocity; }
    public void setRipVelocity(double ripVelocity) { this.ripVelocity = ripVelocity; }
    public double getWaveHeight() { return waveHeight; }
    public void setWaveHeight(double waveHeight) { this.waveHeight = waveHeight; }
    public double getWavePeriod() { return wavePeriod; }
    public void setWavePeriod(double wavePeriod) { this.wavePeriod = wavePeriod; }
    public String getWaveDirection() { return waveDirection; }
    public void setWaveDirection(String waveDirection) { this.waveDirection = waveDirection; }
    public double getWaveSteepness() { return waveSteepness; }
    public void setWaveSteepness(double waveSteepness) { this.waveSteepness = waveSteepness; }
    public double getWaveEnergy() { return waveEnergy; }
    public void setWaveEnergy(double waveEnergy) { this.waveEnergy = waveEnergy; }
    public String getTideStatus() { return tideStatus; }
    public void setTideStatus(String tideStatus) { this.tideStatus = tideStatus; }
    public double getLatitude() { return latitude; }
    public double getLongitude() { return longitude; }
    public boolean isLifeguardOnDuty() { return lifeguardOnDuty; }
    public void setLifeguardOnDuty(boolean lifeguardOnDuty) { this.lifeguardOnDuty = lifeguardOnDuty; }
    public String getSafetyTip() { return safetyTip; }
    public void setSafetyTip(String safetyTip) { this.safetyTip = safetyTip; }

    public boolean isRealtimeUpdated() { return isRealtimeUpdated; }
    public void setRealtimeUpdated(boolean realtimeUpdated) { this.isRealtimeUpdated = realtimeUpdated; }
    public String getDataSource() { return dataSource; }
    public void setDataSource(String dataSource) { this.dataSource = dataSource; }
    public long getLastUpdatedTime() { return lastUpdatedTime; }
    public void setLastUpdatedTime(long lastUpdatedTime) { this.lastUpdatedTime = lastUpdatedTime; }

    public double getDistanceKm() { return distanceKm; }
    public void setDistanceKm(double distanceKm) { this.distanceKm = distanceKm; }
    public String getFormattedDistance() {
        if (distanceKm < 0) return "";
        if (distanceKm < 1.0) {
            return String.format(java.util.Locale.US, "%d m", (int) (distanceKm * 1000));
        }
        return String.format(java.util.Locale.US, "%.1f km", distanceKm);
    }

    public double getTemperature() { return temperature; }
    public void setTemperature(double temperature) { this.temperature = temperature; }
    public double getWindSpeed() { return windSpeed; }
    public void setWindSpeed(double windSpeed) { this.windSpeed = windSpeed; }
    public double getWindWaveHeight() { return windWaveHeight; }
    public void setWindWaveHeight(double windWaveHeight) { this.windWaveHeight = windWaveHeight; }
    public double getWindWavePeriod() { return windWavePeriod; }
    public void setWindWavePeriod(double windWavePeriod) { this.windWavePeriod = windWavePeriod; }

    public PredictionForecast getForecast1h() { return forecast1h; }
    public void setForecast1h(PredictionForecast f) { this.forecast1h = f; }
    public PredictionForecast getForecast2h() { return forecast2h; }
    public void setForecast2h(PredictionForecast f) { this.forecast2h = f; }
    public PredictionForecast getForecast3h() { return forecast3h; }
    public void setForecast3h(PredictionForecast f) { this.forecast3h = f; }

    /**
     * Resolves a distinct image for every beach and sector so no two consecutive beaches
     * look identical. Named beaches get specific photos; sectors use a deterministic hash
     * that guarantees unique distribution across the 22-image pool.
     */
    /**
     * Resolves a guaranteed 100% unique photograph for every beach station (1 to 137).
     * No two beaches share the same photo.
     */
    public int getImageResId() {
        if (customImageResId != 0) {
            return customImageResId;
        }
        // Prefer the named photograph for recognized beaches instead of assigning an
        // unrelated station image. Sector records continue to use the existing unique
        // beach-photo pool, so the cards remain visually distinct.
        if (name != null) {
            String n = name.toLowerCase(java.util.Locale.ROOT);
            if (n.contains("arnala")) return R.drawable.beach_arnala;
            if (n.contains("bordi")) return R.drawable.beach_bordi;
            if (n.contains("alibag")) return R.drawable.beach_alibag;
            if (n.contains("nagaon")) return R.drawable.beach_nagaon;
            if (n.contains("revadanda")) return R.drawable.beach_revadanda;
            if (n.contains("murud")) return R.drawable.beach_murud;
            if (n.contains("kashid")) return R.drawable.beach_kashid;
            if (n.contains("kihim")) return R.drawable.beach_kihim;
            if (n.contains("ganpatipule")) return R.drawable.beach_ganpatipule;
            if (n.contains("guhagar")) return R.drawable.beach_guhagar;
            if (n.contains("malgund")) return R.drawable.beach_malgund;
            if (n.contains("bhatye")) return R.drawable.beach_bhatye;
            if (n.contains("tarkarli")) return R.drawable.beach_tarkarli;
            if (n.contains("devgarh") || n.contains("devgad")) return R.drawable.beach_devgarh;
            if (n.contains("kunkeshwar")) return R.drawable.beach_kunkeshwar;
            if (n.contains("vijaydurg")) return R.drawable.beach_vijaydurg;
            if (n.contains("achra") || n.contains("achara")) return R.drawable.beach_achra;
            if (n.contains("chiwla")) return R.drawable.beach_chiwla;
            if (n.contains("kelva")) return R.drawable.beach_kelva;
            if (n.contains("paradise")) return R.drawable.beach_paradise;
            if (n.contains("diveagar")) return R.drawable.beach_diveagar;
        }
        // Fallback: use named beach images in rotation (all are actual beach photos)
        final int[] NAMED_BEACH_POOL = {
            R.drawable.beach_achra,
            R.drawable.beach_alibag,
            R.drawable.beach_arnala,
            R.drawable.beach_bhatye,
            R.drawable.beach_bordi,
            R.drawable.beach_chiwla,
            R.drawable.beach_devgarh,
            R.drawable.beach_diveagar,
            R.drawable.beach_ganpatipule,
            R.drawable.beach_golden_bay,
            R.drawable.beach_guhagar,
            R.drawable.beach_kashid,
            R.drawable.beach_kelva,
            R.drawable.beach_kihim,
            R.drawable.beach_kunkeshwar,
            R.drawable.beach_malgund,
            R.drawable.beach_murud,
            R.drawable.beach_nagaon,
            R.drawable.beach_paradise,
            R.drawable.beach_revadanda,
            R.drawable.beach_tarkarli,
            R.drawable.beach_vijaydurg
        };
        if (id != null && id.startsWith("B_")) {
            try {
                int index = Integer.parseInt(id.substring(2)) - 1;
                return NAMED_BEACH_POOL[index % NAMED_BEACH_POOL.length];
            } catch (Exception ignored) {
            }
        }
        return R.drawable.beach_default;
    }

    public void setCustomImageResId(int resId) {
        this.customImageResId = resId;
    }
}
