package com.konkan.sagarsuraksha.data;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import com.konkan.sagarsuraksha.model.Beach;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Real-Time GPS & Location Helper using Android FUSED_PROVIDER (API 31+), GPS_PROVIDER,
 * and NETWORK_PROVIDER, with automatic IP geolocation fallback when an Android Emulator
 * reports its hardcoded Mountain View coordinates (37.422, -122.084).
 */
public class LocationHelper {

    private static final String TAG = "LocationHelper";
    private static final String PREFS_NAME = "konkan_location_prefs";
    private static final String KEY_MANUAL_LAT = "manual_lat";
    private static final String KEY_MANUAL_LON = "manual_lon";
    private static final String KEY_MANUAL_LABEL = "manual_label";
    private static final String KEY_HAS_MANUAL = "has_manual";

    public interface LocationResultCallback {
        void onLocationResolved(Location location, String locationLabel, Beach nearestBeach);
        void onPermissionNeeded();
        void onLocationUnavailable();
    }

    private final Context context;
    private final LocationManager locationManager;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private LocationListener activeListener;

    public LocationHelper(Context context) {
        this.context = context.getApplicationContext();
        this.locationManager = (LocationManager) this.context.getSystemService(Context.LOCATION_SERVICE);
    }

    public boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
               ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public void saveManualLocation(double lat, double lon, String label) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit()
                .putBoolean(KEY_HAS_MANUAL, true)
                .putString(KEY_MANUAL_LAT, String.valueOf(lat))
                .putString(KEY_MANUAL_LON, String.valueOf(lon))
                .putString(KEY_MANUAL_LABEL, label)
                .apply();
    }

    public void clearManualLocation() {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
    }

    public boolean hasManualLocation() {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_HAS_MANUAL, false);
    }

    @SuppressLint("MissingPermission")
    public void resolveUserLocation(List<Beach> beaches, LocationResultCallback callback) {
        // Check if user explicitly calibrated a manual city/coordinate
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        if (prefs.getBoolean(KEY_HAS_MANUAL, false)) {
            try {
                double lat = Double.parseDouble(prefs.getString(KEY_MANUAL_LAT, "18.6414"));
                double lon = Double.parseDouble(prefs.getString(KEY_MANUAL_LON, "72.8722"));
                String label = prefs.getString(KEY_MANUAL_LABEL, "Custom Location");
                Location manual = new Location("manual");
                manual.setLatitude(lat);
                manual.setLongitude(lon);
                Beach nearest = updateDistancesAndFindNearest(beaches, manual);
                if (callback != null) callback.onLocationResolved(manual, label, nearest);
                return;
            } catch (Exception ignored) {}
        }

        if (!hasLocationPermission()) {
            if (callback != null) callback.onPermissionNeeded();
            return;
        }

        if (locationManager == null) {
            resolveViaNetworkIp(beaches, callback);
            return;
        }

        // 1. Check freshest last-known location across FUSED, GPS, NETWORK, PASSIVE
        Location freshestLastKnown = getFreshestLastKnown();
        if (freshestLastKnown != null && !isDefaultEmulatorCoordinates(freshestLastKnown)) {
            deliverLocationWithGeocode(beaches, freshestLastKnown, callback);
        } else if (isDefaultEmulatorCoordinates(freshestLastKnown)) {
            resolveViaNetworkIp(beaches, callback);
        }

        // 2. Request a fresh live fix from Fused / Network / GPS provider
        final boolean[] freshFixReceived = {false};
        Runnable timeoutRunnable = () -> {
            if (!freshFixReceived[0]) {
                if (freshestLastKnown == null || isDefaultEmulatorCoordinates(freshestLastKnown)) {
                    resolveViaNetworkIp(beaches, callback);
                }
            }
        };

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                String provider = getBestEnabledProvider();
                if (provider != null) {
                    CancellationSignal signal = new CancellationSignal();
                    mainHandler.postDelayed(() -> {
                        if (!freshFixReceived[0]) {
                            signal.cancel();
                            timeoutRunnable.run();
                        }
                    }, 8000);

                    locationManager.getCurrentLocation(provider, signal, ContextCompat.getMainExecutor(context), location -> {
                        if (location != null) {
                            freshFixReceived[0] = true;
                            if (isDefaultEmulatorCoordinates(location)) {
                                resolveViaNetworkIp(beaches, callback);
                            } else {
                                deliverLocationWithGeocode(beaches, location, callback);
                            }
                        } else if (freshestLastKnown == null) {
                            resolveViaNetworkIp(beaches, callback);
                        }
                    });
                }
            } catch (Exception ignored) {}
        }

        startLiveLocationUpdates(beaches, callback, freshestLastKnown, freshFixReceived, timeoutRunnable);
    }

    private String getBestEnabledProvider() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
            return LocationManager.FUSED_PROVIDER;
        }
        if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
            return LocationManager.NETWORK_PROVIDER;
        }
        if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            return LocationManager.GPS_PROVIDER;
        }
        return null;
    }

    @SuppressLint("MissingPermission")
    private void startLiveLocationUpdates(List<Beach> beaches, LocationResultCallback callback,
                                          Location initialLoc, boolean[] freshFixReceived, Runnable timeoutRunnable) {
        stopLocationUpdates();
        try {
            activeListener = new LocationListener() {
                @Override
                public void onLocationChanged(@NonNull Location location) {
                    freshFixReceived[0] = true;
                    mainHandler.removeCallbacks(timeoutRunnable);
                    if (isDefaultEmulatorCoordinates(location)) {
                        resolveViaNetworkIp(beaches, callback);
                    } else {
                        deliverLocationWithGeocode(beaches, location, callback);
                    }
                }

                @Override
                public void onStatusChanged(String provider, int status, Bundle extras) {}
                @Override
                public void onProviderEnabled(@NonNull String provider) {}
                @Override
                public void onProviderDisabled(@NonNull String provider) {}
            };

            boolean requested = false;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && locationManager.isProviderEnabled(LocationManager.FUSED_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.FUSED_PROVIDER, 6000L, 50f, activeListener, Looper.getMainLooper());
                requested = true;
            }
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 6000L, 50f, activeListener, Looper.getMainLooper());
                requested = true;
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 6000L, 50f, activeListener, Looper.getMainLooper());
                requested = true;
            }

            if (requested) {
                mainHandler.postDelayed(timeoutRunnable, 8000);
            } else if (initialLoc == null) {
                resolveViaNetworkIp(beaches, callback);
            }
        } catch (Exception e) {
            if (initialLoc == null) {
                resolveViaNetworkIp(beaches, callback);
            }
        }
    }

    private void deliverLocationWithGeocode(List<Beach> beaches, Location location, LocationResultCallback callback) {
        Beach nearest = updateDistancesAndFindNearest(beaches, location);
        String fallbackLabel = String.format(Locale.US, "%.3f°N, %.3f°E", location.getLatitude(), location.getLongitude());
        mainHandler.post(() -> {
            if (callback != null) callback.onLocationResolved(location, fallbackLabel, nearest);
        });

        executor.execute(() -> {
            try {
                if (Geocoder.isPresent()) {
                    Geocoder geocoder = new Geocoder(context, Locale.getDefault());
                    List<Address> addresses = geocoder.getFromLocation(location.getLatitude(), location.getLongitude(), 1);
                    if (addresses != null && !addresses.isEmpty()) {
                        Address addr = addresses.get(0);
                        String city = addr.getLocality() != null ? addr.getLocality() : addr.getSubAdminArea();
                        String state = addr.getAdminArea();
                        String label = (city != null && state != null) ? (city + ", " + state)
                                : (city != null ? city : (state != null ? state : fallbackLabel));
                        mainHandler.post(() -> {
                            if (callback != null) callback.onLocationResolved(location, label, nearest);
                        });
                    }
                }
            } catch (Exception ignored) {}
        });
    }

    private void resolveViaNetworkIp(List<Beach> beaches, LocationResultCallback callback) {
        executor.execute(() -> {
            Location ipLoc = null;
            String label = "ISP Network Location";

            try {
                String json = httpGet("https://ipwho.is/");
                JSONObject obj = new JSONObject(json);
                if (obj.optBoolean("success", false)) {
                    double lat = obj.optDouble("latitude", Double.NaN);
                    double lon = obj.optDouble("longitude", Double.NaN);
                    if (!Double.isNaN(lat) && !Double.isNaN(lon)) {
                        ipLoc = new Location("ipwho.is");
                        ipLoc.setLatitude(lat);
                        ipLoc.setLongitude(lon);
                        String city = obj.optString("city", "");
                        String region = obj.optString("region", "");
                        if (!city.isEmpty() && !region.isEmpty()) {
                            label = city + ", " + region + " (ISP Network)";
                        } else if (!region.isEmpty()) {
                            label = region + " (ISP Network)";
                        }
                    }
                }
            } catch (Exception e) {
                Log.w(TAG, "ipwho.is lookup failed", e);
            }

            if (ipLoc != null) {
                final Location resolved = ipLoc;
                final String finalLabel = label;
                Beach nearest = updateDistancesAndFindNearest(beaches, resolved);
                mainHandler.post(() -> {
                    if (callback != null) callback.onLocationResolved(resolved, finalLabel, nearest);
                });
            } else {
                mainHandler.post(() -> {
                    if (callback != null) callback.onLocationUnavailable();
                });
            }
        });
    }

    private String httpGet(String urlStr) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(6000);
        conn.setRequestProperty("User-Agent", "KonkanSagarSuraksha-Android/1.0");
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line);
        }
        reader.close();
        conn.disconnect();
        return sb.toString();
    }

    public static boolean isDefaultEmulatorCoordinates(Location loc) {
        if (loc == null) return false;
        return calculateDistanceKm(loc.getLatitude(), loc.getLongitude(), 37.4220, -122.0840) < 2.5;
    }

    @SuppressLint("MissingPermission")
    public void stopLocationUpdates() {
        if (locationManager != null && activeListener != null) {
            try {
                locationManager.removeUpdates(activeListener);
            } catch (Exception ignored) {}
            activeListener = null;
        }
    }

    @SuppressLint("MissingPermission")
    private Location getFreshestLastKnown() {
        Location best = null;
        List<String> providers = new ArrayList<>();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            providers.add(LocationManager.FUSED_PROVIDER);
        }
        providers.add(LocationManager.GPS_PROVIDER);
        providers.add(LocationManager.NETWORK_PROVIDER);
        providers.add(LocationManager.PASSIVE_PROVIDER);

        for (String p : providers) {
            try {
                Location loc = locationManager.getLastKnownLocation(p);
                if (loc != null && (best == null || loc.getTime() > best.getTime())) {
                    best = loc;
                }
            } catch (Exception ignored) {}
        }
        return best;
    }

    public static Beach updateDistancesAndFindNearest(List<Beach> beaches, Location userLoc) {
        if (beaches == null || beaches.isEmpty() || userLoc == null) return null;

        Beach nearest = null;
        double minDistance = Double.MAX_VALUE;

        for (Beach b : beaches) {
            double dist = calculateDistanceKm(userLoc.getLatitude(), userLoc.getLongitude(),
                    b.getLatitude(), b.getLongitude());
            b.setDistanceKm(dist);
            if (dist < minDistance) {
                minDistance = dist;
                nearest = b;
            }
        }
        return nearest;
    }

    public static List<Beach> getSuggestedNearbyBeaches(List<Beach> beaches, Beach primaryNearest, int maxCount) {
        List<Beach> sorted = new ArrayList<>();
        if (beaches == null || beaches.isEmpty()) return sorted;

        for (Beach b : beaches) {
            if (primaryNearest != null && b.getId() != null && b.getId().equals(primaryNearest.getId())) {
                continue;
            }
            sorted.add(b);
        }
        sortByProximity(sorted);

        List<Beach> suggestions = new ArrayList<>();
        Set<String> seenBaseNames = new HashSet<>();
        if (primaryNearest != null) {
            seenBaseNames.add(extractBaseBeachName(primaryNearest.getName()));
        }

        for (Beach b : sorted) {
            String base = extractBaseBeachName(b.getName());
            if (!seenBaseNames.contains(base)) {
                seenBaseNames.add(base);
                suggestions.add(b);
                if (suggestions.size() >= maxCount) return suggestions;
            }
        }

        for (Beach b : sorted) {
            if (!suggestions.contains(b)) {
                suggestions.add(b);
                if (suggestions.size() >= maxCount) break;
            }
        }
        return suggestions;
    }

    private static String extractBaseBeachName(String name) {
        if (name == null) return "";
        String clean = name.toLowerCase(Locale.ROOT).trim();
        clean = clean.replace("near ", "");
        int dashIdx = clean.indexOf(" - ");
        if (dashIdx > 0) {
            clean = clean.substring(0, dashIdx);
        }
        return clean.trim();
    }

    public static double calculateDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        final double R = 6371.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0) +
                   Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) *
                   Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return Math.round(R * c * 10.0) / 10.0;
    }

    public static void sortByProximity(List<Beach> beaches) {
        if (beaches == null) return;
        Collections.sort(beaches, (b1, b2) -> {
            if (b1.getDistanceKm() < 0 && b2.getDistanceKm() < 0) return 0;
            if (b1.getDistanceKm() < 0) return 1;
            if (b2.getDistanceKm() < 0) return -1;
            return Double.compare(b1.getDistanceKm(), b2.getDistanceKm());
        });
    }
}
