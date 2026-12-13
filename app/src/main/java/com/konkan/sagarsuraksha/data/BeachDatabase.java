package com.konkan.sagarsuraksha.data;

import android.content.Context;

import com.konkan.sagarsuraksha.model.Beach;
import com.konkan.sagarsuraksha.model.PredictionForecast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * In-memory repository of all Konkan coastal beaches and monitoring sectors.
 * Contains exactly the 137 stations from the official Maharashtra coastal CSV.
 */
public class BeachDatabase {

    private static BeachDatabase instance;
    private final List<Beach> beaches = new ArrayList<>();

    private BeachDatabase() {
        populateBeaches();
    }

    public static synchronized BeachDatabase getInstance() {
        if (instance == null) {
            instance = new BeachDatabase();
        }
        return instance;
    }

    public List<Beach> getAllBeaches() {
        return new ArrayList<>(beaches);
    }

    /**
     * Restores the last live-synced telemetry from SQLite so the app starts
     * with real previous readings even before network sync completes.
     */
    public synchronized boolean restoreCachedTelemetry(Context context) {
        if (context == null) return false;
        try {
            BeachDbHelper helper = BeachDbHelper.getInstance(context);
            List<Beach> cached = helper.getAllBeaches();
            if (cached.isEmpty()) return false;

            Map<String, Beach> map = new HashMap<>();
            for (Beach c : cached) {
                map.put(c.getId(), c);
            }
            boolean anyRestored = false;
            for (Beach b : beaches) {
                Beach c = map.get(b.getId());
                if (c != null && c.isRealtimeUpdated()) {
                    b.setRiskLevel(c.getRiskLevel());
                    b.setRipVelocity(c.getRipVelocity());
                    b.setWaveHeight(c.getWaveHeight());
                    b.setWavePeriod(c.getWavePeriod());
                    b.setWaveDirection(c.getWaveDirection());
                    b.setWaveSteepness(c.getWaveSteepness());
                    b.setWaveEnergy(c.getWaveEnergy());
                    b.setTideStatus(c.getTideStatus());
                    b.setLifeguardOnDuty(c.isLifeguardOnDuty());
                    b.setSafetyTip(c.getSafetyTip());
                    b.setForecast1h(c.getForecast1h());
                    b.setForecast2h(c.getForecast2h());
                    b.setForecast3h(c.getForecast3h());
                    b.setLastUpdatedTime(c.getLastUpdatedTime());
                    b.setRealtimeUpdated(true);
                    anyRestored = true;
                }
            }
            return anyRestored;
        } catch (Exception ignored) {
            return false;
        }
    }

    public synchronized void persistToCache(Context context) {
        if (context == null) return;
        try {
            BeachDbHelper.getInstance(context).saveAllBeachesBatch(beaches);
        } catch (Exception ignored) {}
    }

    public List<Beach> getBeachesByDistrict(String district) {
        if (district == null || district.equalsIgnoreCase("All") || district.isEmpty()) {
            return getAllBeaches();
        }
        List<Beach> filtered = new ArrayList<>();
        for (Beach b : beaches) {
            if (b.getDistrict().equalsIgnoreCase(district)) {
                filtered.add(b);
            }
        }
        return filtered;
    }

    public List<Beach> getHighRiskBeaches() {
        List<Beach> highRisk = new ArrayList<>();
        for (Beach b : beaches) {
            if ("HIGH".equalsIgnoreCase(b.getRiskLevel())) {
                highRisk.add(b);
            }
        }
        return highRisk;
    }

    public List<Beach> searchBeaches(String query, String districtFilter) {
        return searchBeachesWithRisk(query, districtFilter, "All");
    }

    public List<Beach> searchBeachesWithRisk(String query, String districtFilter, String riskFilter) {
        List<Beach> baseList = getBeachesByDistrict(districtFilter);
        List<Beach> results = new ArrayList<>();
        String q = (query != null) ? query.toLowerCase(Locale.ROOT).trim() : "";
        boolean filterRisk = (riskFilter != null && !riskFilter.equalsIgnoreCase("All") && !riskFilter.isEmpty());

        for (Beach b : baseList) {
            boolean matchesQuery = q.isEmpty() ||
                    b.getName().toLowerCase(Locale.ROOT).contains(q) ||
                    b.getDistrict().toLowerCase(Locale.ROOT).contains(q) ||
                    b.getSector().toLowerCase(Locale.ROOT).contains(q);
            boolean matchesRisk = !filterRisk || b.getRiskLevel().equalsIgnoreCase(riskFilter);

            if (matchesQuery && matchesRisk) {
                results.add(b);
            }
        }
        return results;
    }

    /**
     * Adds a beach with hydrodynamic parameters. All risk, wave and tide data
     * is derived from the risk level for initial seed values, and will be
     * overridden by real-time Open-Meteo API calls at runtime.
     */
    private void addBeach(String district, String name, String risk, double ripVel,
                          double waveH, double waveP, String waveDir, double lat, double lon) {
        String id = "B_" + (beaches.size() + 1);
        String sector = name.contains("Sector") ? name.substring(name.indexOf("Sector")) : "Main Beach Shore";
        double waveSteepness = waveH / (1.56 * waveP * waveP);
        double waveEnergy = (1.0 / 8.0) * 1025.0 * 9.81 * (waveH * waveH) / 1000.0;

        String tideStatus = "HIGH".equals(risk) ? "Falling Ebb Tide (Critical Danger)" :
                            ("MODERATE".equals(risk) ? "Slack Water to Ebb" : "Rising Flood Tide (Calm)");

        boolean lifeguard = !"HIGH".equals(risk);
        String safetyTip = "HIGH".equals(risk)
                ? "STRICT RED FLAG: Strong seaward rip current detected. Avoid water entering."
                : ("MODERATE".equals(risk)
                        ? "YELLOW FLAG: Moderate rip cells near sandbar channels. Swim only near patrol."
                        : "GREEN FLAG: Gentle conditions. Safe recreational swimming zone.");

        String r1 = risk;
        double v1 = ripVel;
        String r2 = "HIGH".equals(risk) ? "HIGH" : ("MODERATE".equals(risk) ? "HIGH" : "LOW");
        double v2 = Math.min(2.8, ripVel + 0.2);
        String r3 = "HIGH".equals(risk) ? "MODERATE" : "MODERATE";
        double v3 = Math.max(0.4, ripVel - 0.1);

        PredictionForecast f1 = new PredictionForecast(1, r1, v1, waveH, "Ebb Tide", 94.0, "Watch for channel foam");
        PredictionForecast f2 = new PredictionForecast(2, r2, v2, waveH + 0.2, "Low Tide Peak", 91.5, "Strongest rip pull expected");
        PredictionForecast f3 = new PredictionForecast(3, r3, v3, waveH - 0.1, "Slack Tide", 87.2, "Conditions normalizing");

        beaches.add(new Beach(id, name, district, sector, risk, ripVel, waveH, waveP, waveDir,
                waveSteepness, waveEnergy, tideStatus, lat, lon, lifeguard, safetyTip,
                f1, f2, f3));
    }

    private void populateBeaches() {
        // ── PALGHAR (10 stations) ─────────────────────────────────────────────
        addBeach("Palghar", "Arnala Beach",                    "MODERATE", 1.2, 1.8, 9.2,  "WSW 240°", 19.4526, 72.7483);
        addBeach("Palghar", "Bordi Beach",                     "LOW",      0.5, 1.1, 7.5,  "W 260°",   20.1064, 72.7302);
        addBeach("Palghar", "Near Arnala Beach - Sector 01",   "HIGH",     2.1, 2.4, 11.0, "WSW 245°", 19.4580, 72.7490);
        addBeach("Palghar", "Near Arnala Beach - Sector 02",   "MODERATE", 1.4, 1.9, 9.8,  "W 250°",   19.4620, 72.7501);
        addBeach("Palghar", "Near Arnala Beach - Sector 03",   "LOW",      0.6, 1.2, 8.0,  "WSW 235°", 19.4680, 72.7512);
        addBeach("Palghar", "Near Arnala Beach - Sector 04",   "HIGH",     2.3, 2.5, 11.4, "SW 230°",  19.4720, 72.7525);
        addBeach("Palghar", "Near Bordi Beach - Sector 01",    "LOW",      0.4, 0.9, 7.0,  "W 265°",   20.1120, 72.7320);
        addBeach("Palghar", "Near Bordi Beach - Sector 02",    "MODERATE", 1.1, 1.5, 8.8,  "WSW 245°", 20.1190, 72.7340);
        addBeach("Palghar", "Near Arnala Beach - Sector 05",   "MODERATE", 1.3, 1.7, 9.4,  "W 255°",   19.4770, 72.7538);
        addBeach("Palghar", "Near Arnala Beach - Sector 06",   "LOW",      0.5, 1.0, 7.8,  "WSW 240°", 19.4820, 72.7550);

        // ── RAIGAD (36 stations) ──────────────────────────────────────────────
        addBeach("Raigad", "Kihim Beach",                       "LOW",      0.6, 1.2, 8.1,  "W 255°",   18.7230, 72.8710);
        addBeach("Raigad", "Awas Beach",                        "LOW",      0.4, 1.0, 7.5,  "W 250°",   18.7610, 72.8550);
        addBeach("Raigad", "Alibag Beach",                      "MODERATE", 1.3, 1.6, 9.0,  "WSW 240°", 18.6414, 72.8722);
        addBeach("Raigad", "Akshi Beach",                       "LOW",      0.5, 1.1, 7.9,  "WSW 242°", 18.6010, 72.8830);
        addBeach("Raigad", "Nagaon Beach",                      "MODERATE", 1.4, 1.7, 9.5,  "SW 235°",  18.5710, 72.8940);
        addBeach("Raigad", "Revadanda Beach",                   "HIGH",     2.2, 2.6, 11.2, "WSW 248°", 18.5280, 72.9150);
        addBeach("Raigad", "Near Kondvil Beach - Sector 01",    "HIGH",     2.4, 2.7, 11.8, "SW 230°",  18.4910, 72.9300);
        addBeach("Raigad", "Near Kondvil Beach - Sector 02",    "MODERATE", 1.5, 1.9, 9.6,  "WSW 245°", 18.4850, 72.9340);
        addBeach("Raigad", "Murud Beach",                       "LOW",      0.7, 1.3, 8.2,  "W 260°",   18.3300, 72.9600);
        addBeach("Raigad", "Near Kondvil Beach - Sector 03",    "HIGH",     2.0, 2.4, 10.9, "SW 232°",  18.4790, 72.9380);
        addBeach("Raigad", "Near Murud Beach - Sector 01",      "MODERATE", 1.2, 1.6, 8.9,  "WSW 240°", 18.3240, 72.9630);
        addBeach("Raigad", "Kashid Beach",                      "HIGH",     2.7, 2.9, 12.4, "SW 225°",  18.4380, 72.9060);
        addBeach("Raigad", "Near Kashid Beach - Sector 01",     "HIGH",     2.6, 2.8, 12.0, "SW 228°",  18.4440, 72.9080);
        addBeach("Raigad", "Near Kashid Beach - Sector 02",     "HIGH",     2.3, 2.5, 11.5, "WSW 240°", 18.4500, 72.9100);
        addBeach("Raigad", "Near Kashid Beach - Sector 03",     "MODERATE", 1.6, 1.9, 9.7,  "WSW 245°", 18.4560, 72.9120);
        addBeach("Raigad", "Near Alibag Beach - Sector 01",     "LOW",      0.6, 1.2, 8.0,  "W 255°",   18.6470, 72.8740);
        addBeach("Raigad", "Near Alibag Beach - Sector 02",     "MODERATE", 1.2, 1.5, 8.7,  "WSW 240°", 18.6530, 72.8760);
        addBeach("Raigad", "Near Kondvil Beach - Sector 04",    "MODERATE", 1.3, 1.6, 9.1,  "SW 235°",  18.4720, 72.9410);
        addBeach("Raigad", "Near Kondvil Beach - Sector 05",    "LOW",      0.5, 1.0, 7.6,  "WSW 245°", 18.4660, 72.9440);
        addBeach("Raigad", "Near Kondvil Beach - Sector 06",    "MODERATE", 1.4, 1.8, 9.4,  "SW 230°",  18.4600, 72.9470);
        addBeach("Raigad", "Near Kondvil Beach - Sector 07",    "HIGH",     2.1, 2.4, 11.1, "SW 228°",  18.4540, 72.9500);
        addBeach("Raigad", "Near Kashid Beach - Sector 04",     "HIGH",     2.5, 2.7, 11.9, "SW 226°",  18.4620, 72.9140);
        addBeach("Raigad", "Near Awas Beach - Sector 01",       "LOW",      0.4, 0.9, 7.3,  "W 260°",   18.7660, 72.8570);
        addBeach("Raigad", "Near Awas Beach - Sector 02",       "LOW",      0.5, 1.1, 7.8,  "W 255°",   18.7720, 72.8590);
        addBeach("Raigad", "Near Awas Beach - Sector 03",       "MODERATE", 1.1, 1.4, 8.6,  "WSW 248°", 18.7780, 72.8610);
        addBeach("Raigad", "Near Awas Beach - Sector 04",       "LOW",      0.4, 1.0, 7.4,  "W 258°",   18.7840, 72.8630);
        addBeach("Raigad", "Near Awas Beach - Sector 05",       "MODERATE", 1.2, 1.5, 8.8,  "WSW 245°", 18.7900, 72.8650);
        addBeach("Raigad", "Near Awas Beach - Sector 06",       "LOW",      0.5, 1.1, 7.9,  "W 250°",   18.7960, 72.8670);
        addBeach("Raigad", "Near Murud Beach - Sector 02",      "LOW",      0.6, 1.2, 8.0,  "WSW 242°", 18.3180, 72.9660);
        addBeach("Raigad", "Near Murud Beach - Sector 03",      "MODERATE", 1.3, 1.6, 9.2,  "SW 236°",  18.3120, 72.9690);
        addBeach("Raigad", "Near Murud Beach - Sector 04",      "HIGH",     2.2, 2.5, 11.3, "SW 230°",  18.3060, 72.9720);
        addBeach("Raigad", "Near Murud Beach - Sector 05",      "MODERATE", 1.4, 1.8, 9.5,  "WSW 245°", 18.3000, 72.9750);
        addBeach("Raigad", "Near Murud Beach - Sector 06",      "LOW",      0.5, 1.1, 7.7,  "W 255°",   18.2940, 72.9780);
        addBeach("Raigad", "Near Revadanda Beach - Sector 01",  "HIGH",     2.3, 2.6, 11.4, "WSW 246°", 18.5220, 72.9180);
        addBeach("Raigad", "Near Kondvil Beach - Sector 08",    "MODERATE", 1.5, 1.8, 9.7,  "SW 232°",  18.4480, 72.9530);
        addBeach("Raigad", "Kondvil Beach",                     "HIGH",     2.4, 2.7, 11.7, "SW 230°",  18.4420, 72.9560);

        // ── RATNAGIRI (46 stations) ───────────────────────────────────────────
        addBeach("Ratnagiri", "Near Guhagar Beach - Sector 01",   "LOW",      0.6, 1.2, 8.1,  "W 250°",   17.4910, 73.1900);
        addBeach("Ratnagiri", "Mandvi Marine Beach",               "MODERATE", 1.3, 1.7, 9.3,  "WSW 242°", 16.9850, 73.2840);
        addBeach("Ratnagiri", "Guhagar Beach",                     "MODERATE", 1.4, 1.8, 9.5,  "W 248°",   17.4850, 73.1950);
        addBeach("Ratnagiri", "Near Mirya Beach - Sector 01",      "HIGH",     2.1, 2.4, 11.0, "SW 232°",  17.0520, 73.2680);
        addBeach("Ratnagiri", "Near Mirya Beach - Sector 02",      "HIGH",     2.2, 2.5, 11.2, "SW 230°",  17.0580, 73.2700);
        addBeach("Ratnagiri", "Bhatye Beach",                      "LOW",      0.5, 1.1, 7.8,  "WSW 245°", 16.9740, 73.2920);
        addBeach("Ratnagiri", "Nandivade Beach",                   "MODERATE", 1.2, 1.5, 8.9,  "W 252°",   17.1350, 73.2250);
        addBeach("Ratnagiri", "Near Nandivade Beach - Sector 01",  "LOW",      0.5, 1.0, 7.5,  "W 255°",   17.1410, 73.2270);
        addBeach("Ratnagiri", "Near Ganpatipule Beach - Sector 01","HIGH",     2.5, 2.8, 12.1, "SW 228°",  17.1490, 73.2620);
        addBeach("Ratnagiri", "Near Nandivade Beach - Sector 02",  "MODERATE", 1.3, 1.6, 9.0,  "WSW 244°", 17.1470, 73.2290);
        addBeach("Ratnagiri", "Near Nandivade Beach - Sector 03",  "LOW",      0.6, 1.2, 8.2,  "W 250°",   17.1530, 73.2310);
        addBeach("Ratnagiri", "Near Malgund Beach - Sector 01",    "MODERATE", 1.4, 1.7, 9.4,  "SW 235°",  17.1680, 73.2590);
        addBeach("Ratnagiri", "Malgund Beach",                     "MODERATE", 1.5, 1.8, 9.6,  "SW 234°",  17.1620, 73.2570);
        addBeach("Ratnagiri", "Near Nandivade Beach - Sector 04",  "HIGH",     2.0, 2.3, 10.8, "SW 232°",  17.1590, 73.2330);
        addBeach("Ratnagiri", "Near Wayangani Beach - Sector 01",  "LOW",      0.4, 0.9, 7.4,  "W 260°",   16.9150, 73.3100);
        addBeach("Ratnagiri", "Wayangani Beach",                   "LOW",      0.5, 1.1, 7.7,  "W 258°",   16.9100, 73.3080);
        addBeach("Ratnagiri", "Guhagar Beach (South)",             "HIGH",     2.3, 2.6, 11.5, "SW 229°",  17.4780, 73.1960);
        addBeach("Ratnagiri", "Near Nandivade Beach - Sector 05",  "MODERATE", 1.3, 1.6, 9.1,  "WSW 242°", 17.1650, 73.2350);
        addBeach("Ratnagiri", "Near Nandivade Beach - Sector 06",  "LOW",      0.6, 1.2, 8.0,  "W 250°",   17.1710, 73.2370);
        addBeach("Ratnagiri", "Near Nandivade Beach - Sector 07",  "HIGH",     2.2, 2.5, 11.3, "SW 229°",  17.1770, 73.2390);
        addBeach("Ratnagiri", "Near Guhagar Beach - Sector 02",    "MODERATE", 1.2, 1.5, 8.8,  "WSW 246°", 17.4790, 73.1970);
        addBeach("Ratnagiri", "Near Guhagar Beach - Sector 03",    "LOW",      0.5, 1.1, 7.9,  "W 252°",   17.4730, 73.1990);
        addBeach("Ratnagiri", "Near Guhagar Beach - Sector 04",    "HIGH",     2.1, 2.4, 11.1, "SW 231°",  17.4670, 73.2010);
        addBeach("Ratnagiri", "Madban Beach",                      "LOW",      0.6, 1.2, 8.1,  "W 255°",   16.6120, 73.3450);
        addBeach("Ratnagiri", "Ranpar Beach",                      "MODERATE", 1.3, 1.7, 9.2,  "WSW 243°", 16.8920, 73.3180);
        addBeach("Ratnagiri", "Aare Ware Beach",                   "HIGH",     2.6, 2.9, 12.3, "SW 226°",  17.0850, 73.2680);
        addBeach("Ratnagiri", "Near Mandvi Marine Beach - Sector 01", "MODERATE", 1.4, 1.8, 9.4, "WSW 240°", 16.9910, 73.2860);
        addBeach("Ratnagiri", "Near Mandvi Marine Beach - Sector 02", "LOW",      0.5, 1.0, 7.6, "W 250°",   16.9970, 73.2880);
        addBeach("Ratnagiri", "Ganpatipule Beach",                 "HIGH",     2.7, 3.0, 12.6, "SW 225°",  17.1440, 73.2650);
        addBeach("Ratnagiri", "Near Ganpatipule Beach - Sector 02","HIGH",     2.4, 2.7, 11.8, "SW 227°",  17.1380, 73.2670);
        addBeach("Ratnagiri", "Jaitapur - Kuveshi Beach",          "MODERATE", 1.5, 1.8, 9.7,  "WSW 241°", 16.5920, 73.3520);
        addBeach("Ratnagiri", "Ambolgad Beach",                    "HIGH",     2.3, 2.6, 11.5, "SW 230°",  16.5780, 73.3590);
        addBeach("Ratnagiri", "Vetye Beach",                       "LOW",      0.5, 1.1, 7.8,  "W 254°",   16.8200, 73.3280);
        addBeach("Ratnagiri", "Gavkhadi Beach",                    "LOW",      0.4, 0.9, 7.4,  "W 258°",   16.8120, 73.3320);
        addBeach("Ratnagiri", "Near Mirya Beach - Sector 03",      "MODERATE", 1.3, 1.6, 9.0,  "WSW 244°", 17.0640, 73.2720);
        addBeach("Ratnagiri", "Near Mandvi Marine Beach - Sector 03", "HIGH",     2.0, 2.3, 10.9, "SW 232°", 17.0030, 73.2900);
        addBeach("Ratnagiri", "Zanzavat Beach",                    "LOW",      0.5, 1.0, 7.5,  "W 256°",   17.2100, 73.2200);
        addBeach("Ratnagiri", "Near Aare Ware Beach - Sector 01",  "HIGH",     2.5, 2.8, 12.0, "SW 227°",  17.0910, 73.2700);
        addBeach("Ratnagiri", "Near Vetye Beach - Sector 01",      "LOW",      0.6, 1.2, 8.0,  "W 252°",   16.8260, 73.3300);
        addBeach("Ratnagiri", "Bandwadi Beach",                    "MODERATE", 1.2, 1.5, 8.8,  "WSW 245°", 17.0250, 73.2800);
        addBeach("Ratnagiri", "Near Ganpatipule Beach - Sector 03","HIGH",     2.3, 2.6, 11.6, "SW 229°",  17.1320, 73.2690);
        addBeach("Ratnagiri", "Mandvi Beach",                      "LOW",      0.7, 1.3, 8.3,  "W 250°",   16.9890, 73.2780);
        addBeach("Ratnagiri", "Devghali Beach",                    "MODERATE", 1.4, 1.7, 9.3,  "WSW 242°", 16.6340, 73.3400);
        addBeach("Ratnagiri", "Mirya Beach",                       "HIGH",     2.2, 2.5, 11.2, "SW 230°",  17.0460, 73.2660);
        addBeach("Ratnagiri", "Kurli Beach",                       "LOW",      0.5, 1.1, 7.8,  "W 255°",   16.8500, 73.3240);
        addBeach("Ratnagiri", "Anjanvel Beach",                    "MODERATE", 1.3, 1.6, 9.1,  "WSW 244°", 17.5300, 73.1800);
        addBeach("Ratnagiri", "Near Mandvi Beach - Sector 01",     "LOW",      0.6, 1.2, 8.1,  "W 253°",   16.9950, 73.2800);

        // ── SINDHUDURG (45 stations) ──────────────────────────────────────────
        addBeach("Sindhudurg", "Achara Beach",                      "HIGH",     2.4, 2.7, 11.7, "SW 228°",  16.2160, 73.4420);
        addBeach("Sindhudurg", "Tondavali-Talashil Beach",          "MODERATE", 1.5, 1.8, 9.6,  "WSW 242°", 16.1420, 73.4680);
        addBeach("Sindhudurg", "Chiwla Beach",                      "LOW",      0.5, 1.1, 7.8,  "W 255°",   16.0590, 73.4650);
        addBeach("Sindhudurg", "Kolamb Beach, Malvan",              "MODERATE", 1.3, 1.6, 9.0,  "WSW 245°", 16.0720, 73.4610);
        addBeach("Sindhudurg", "Talashil Beach",                    "LOW",      0.6, 1.2, 8.0,  "W 252°",   16.1360, 73.4700);
        addBeach("Sindhudurg", "Near Achara Beach - Sector 01",     "HIGH",     2.5, 2.8, 12.0, "SW 226°",  16.2220, 73.4440);
        addBeach("Sindhudurg", "Apaiwadi Beach",                    "LOW",      0.5, 1.0, 7.6,  "W 258°",   16.1850, 73.4530);
        addBeach("Sindhudurg", "Keundala Beach",                    "MODERATE", 1.2, 1.5, 8.7,  "WSW 246°", 16.1950, 73.4500);
        addBeach("Sindhudurg", "Munge Beach",                       "LOW",      0.4, 0.9, 7.4,  "W 260°",   16.2640, 73.4280);
        addBeach("Sindhudurg", "Dagarewadi Beach",                  "MODERATE", 1.4, 1.7, 9.3,  "SW 236°",  16.2750, 73.4240);
        addBeach("Sindhudurg", "Tambaldeg Beach",                   "HIGH",     2.1, 2.4, 11.0, "SW 230°",  16.2900, 73.4180);
        addBeach("Sindhudurg", "Dhamale Beach",                     "LOW",      0.5, 1.1, 7.7,  "W 254°",   16.3100, 73.4110);
        addBeach("Sindhudurg", "Vijaydurg Beach",                   "HIGH",     2.3, 2.6, 11.5, "SW 229°",  16.5540, 73.3320);
        addBeach("Sindhudurg", "Vijaydurg Beach (North)",           "MODERATE", 1.6, 2.0, 10.0, "SW 231°",  16.5560, 73.3340);
        addBeach("Sindhudurg", "Girye Mini Beach",                  "MODERATE", 1.3, 1.6, 9.1,  "WSW 243°", 16.5380, 73.3380);
        addBeach("Sindhudurg", "Vijaydurg Beach (South)",           "HIGH",     2.5, 2.7, 11.8, "SW 227°",  16.5580, 73.3360);
        addBeach("Sindhudurg", "Kunkeshwar Beach",                  "HIGH",     2.6, 2.9, 12.2, "SW 225°",  16.3350, 73.3980);
        addBeach("Sindhudurg", "Tarkarli Beach",                    "HIGH",     2.8, 3.1, 12.8, "SW 224°",  15.9960, 73.4890);
        addBeach("Sindhudurg", "Paradise Beach",                    "LOW",      0.6, 1.2, 8.1,  "W 251°",   15.7360, 73.6640);
        addBeach("Sindhudurg", "Near Bhogave / Kolvel Beach - Sector 01", "MODERATE", 1.5, 1.8, 9.6, "SW 234°", 15.9680, 73.5120);
        addBeach("Sindhudurg", "Near Tarkarli Beach - Sector 01",   "HIGH",     2.7, 3.0, 12.5, "SW 225°",  16.0020, 73.4870);
        addBeach("Sindhudurg", "Near Paradise Beach - Sector 01",   "LOW",      0.5, 1.1, 7.8,  "W 254°",   15.7420, 73.6660);
        addBeach("Sindhudurg", "Aravali Beach",                     "LOW",      0.6, 1.2, 8.0,  "W 252°",   15.8200, 73.6100);
        addBeach("Sindhudurg", "Mochemad Beach",                    "MODERATE", 1.4, 1.7, 9.4,  "WSW 242°", 15.7950, 73.6280);
        addBeach("Sindhudurg", "Vengurla Beach",                    "MODERATE", 1.3, 1.6, 9.0,  "WSW 244°", 15.8600, 73.6300);
        addBeach("Sindhudurg", "Kondura Beach",                     "HIGH",     2.2, 2.5, 11.2, "SW 231°",  15.8750, 73.6180);
        addBeach("Sindhudurg", "Ubhadanda Beach",                   "LOW",      0.5, 1.0, 7.6,  "W 257°",   15.8850, 73.6100);
        addBeach("Sindhudurg", "Kalavi Beach",                      "MODERATE", 1.2, 1.5, 8.8,  "WSW 246°", 15.9000, 73.5950);
        addBeach("Sindhudurg", "Khavane Beach",                     "LOW",      0.7, 1.3, 8.2,  "W 250°",   15.9200, 73.5700);
        addBeach("Sindhudurg", "Mithmumbari Beach",                 "HIGH",     2.1, 2.4, 11.0, "SW 232°",  16.3750, 73.3850);
        addBeach("Sindhudurg", "Kohl Beach",                        "MODERATE", 1.4, 1.7, 9.2,  "WSW 243°", 16.3880, 73.3800);
        addBeach("Sindhudurg", "Taramumbari Beach",                 "LOW",      0.6, 1.2, 8.0,  "W 253°",   16.4100, 73.3720);
        addBeach("Sindhudurg", "Devgad Beach",                      "HIGH",     2.4, 2.7, 11.6, "SW 228°",  16.3780, 73.3760);
        addBeach("Sindhudurg", "Phanse Beach",                      "LOW",      0.5, 1.1, 7.9,  "W 255°",   16.4350, 73.3650);
        addBeach("Sindhudurg", "Padavane Beach",                    "MODERATE", 1.3, 1.6, 8.9,  "WSW 245°", 16.4520, 73.3580);
        addBeach("Sindhudurg", "Suruchi Beach",                     "LOW",      0.4, 1.0, 7.5,  "W 258°",   16.4700, 73.3500);
        addBeach("Sindhudurg", "Tarkarli Beach (South)",            "HIGH",     2.9, 3.2, 13.0, "SW 223°",  16.0080, 73.4850);
        addBeach("Sindhudurg", "Near Chiwla Beach - Sector 01",     "LOW",      0.6, 1.2, 8.0,  "W 253°",   16.0650, 73.4630);
        addBeach("Sindhudurg", "Near Tambaldeg Beach - Sector 01",  "HIGH",     2.2, 2.5, 11.1, "SW 230°",  16.2960, 73.4160);
        addBeach("Sindhudurg", "Near Apaiwadi Beach - Sector 01",   "LOW",      0.5, 1.1, 7.7,  "W 256°",   16.1910, 73.4510);
        addBeach("Sindhudurg", "Near Paradise Beach - Sector 02",   "LOW",      0.5, 1.0, 7.6,  "W 255°",   15.7480, 73.6680);
        addBeach("Sindhudurg", "Near Paradise Beach - Sector 03",   "MODERATE", 1.2, 1.5, 8.8,  "WSW 247°", 15.7540, 73.6700);
        addBeach("Sindhudurg", "Near Bhogave / Kolvel Beach - Sector 02", "HIGH", 2.3, 2.6, 11.4, "SW 229°", 15.9740, 73.5100);
        addBeach("Sindhudurg", "Bhogave / Kolvel Beach",            "HIGH",     2.5, 2.8, 12.0, "SW 227°",  15.9620, 73.5150);
    }
}
