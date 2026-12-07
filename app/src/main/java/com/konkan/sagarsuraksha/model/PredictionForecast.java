package com.konkan.sagarsuraksha.model;

import java.io.Serializable;

/**
 * Encapsulates AI forecast predictions for 1h, 2h, and 3h horizons.
 */
public class PredictionForecast implements Serializable {
    private int hourOffset;
    private String riskLevel; // LOW, MODERATE, HIGH
    private double ripVelocity; // in m/s
    private double waveHeight; // in meters
    private String tidalPhase; // Ebb, Flood, Slack
    private double confidencePercentage;
    private String advisory;

    public PredictionForecast(int hourOffset, String riskLevel, double ripVelocity, 
                              double waveHeight, String tidalPhase, double confidencePercentage, String advisory) {
        this.hourOffset = hourOffset;
        this.riskLevel = riskLevel;
        this.ripVelocity = ripVelocity;
        this.waveHeight = waveHeight;
        this.tidalPhase = tidalPhase;
        this.confidencePercentage = confidencePercentage;
        this.advisory = advisory;
    }

    public int getHourOffset() { return hourOffset; }
    public String getRiskLevel() { return riskLevel; }
    public double getRipVelocity() { return ripVelocity; }
    public double getWaveHeight() { return waveHeight; }
    public String getTidalPhase() { return tidalPhase; }
    public double getConfidencePercentage() { return confidencePercentage; }
    public String getAdvisory() { return advisory; }
}
