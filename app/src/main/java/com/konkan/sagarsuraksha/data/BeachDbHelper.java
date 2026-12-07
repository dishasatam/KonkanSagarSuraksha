package com.konkan.sagarsuraksha.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.konkan.sagarsuraksha.model.Beach;
import com.konkan.sagarsuraksha.model.PredictionForecast;

import java.util.ArrayList;
import java.util.List;

/**
 * SQLite Database Helper for persistent on-device storage of 137 Konkan coastal
 * surveillance stations, real-time marine sensor logs, and multi-hour predictions.
 */
public class BeachDbHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "konkan_sagar_suraksha.db";
    private static final int DATABASE_VERSION = 2;

    // Table: Beaches
    public static final String TABLE_BEACHES = "beaches";
    public static final String COL_ID = "id";
    public static final String COL_NAME = "name";
    public static final String COL_DISTRICT = "district";
    public static final String COL_SECTOR = "sector";
    public static final String COL_RISK = "risk_level";
    public static final String COL_RIP_VELOCITY = "rip_velocity";
    public static final String COL_WAVE_HEIGHT = "wave_height";
    public static final String COL_WAVE_PERIOD = "wave_period";
    public static final String COL_WAVE_DIR = "wave_direction";
    public static final String COL_STEEPNESS = "wave_steepness";
    public static final String COL_ENERGY = "wave_energy";
    public static final String COL_TIDE = "tide_status";
    public static final String COL_LATITUDE = "latitude";
    public static final String COL_LONGITUDE = "longitude";
    public static final String COL_LIFEGUARD = "lifeguard_on_duty";
    public static final String COL_SAFETY_TIP = "safety_tip";
    public static final String COL_LAST_UPDATED = "last_updated";
    public static final String COL_IS_REALTIME = "is_realtime";
    public static final String COL_IS_FAVORITE = "is_favorite";

    // Table: Forecasts
    public static final String TABLE_FORECASTS = "forecasts";
    public static final String COL_FC_ID = "fc_id";
    public static final String COL_FC_BEACH_ID = "beach_id";
    public static final String COL_FC_HOUR = "hour_offset";
    public static final String COL_FC_RISK = "risk_level";
    public static final String COL_FC_VELOCITY = "rip_velocity";
    public static final String COL_FC_WAVE_HEIGHT = "wave_height";
    public static final String COL_FC_TIDAL_PHASE = "tidal_phase";
    public static final String COL_FC_CONFIDENCE = "confidence";
    public static final String COL_FC_ADVISORY = "advisory";

    // Table: Alert Logs
    public static final String TABLE_ALERTS = "alert_logs";
    public static final String COL_ALERT_ID = "alert_id";
    public static final String COL_ALERT_BEACH_ID = "beach_id";
    public static final String COL_ALERT_BEACH_NAME = "beach_name";
    public static final String COL_ALERT_DISTRICT = "district";
    public static final String COL_ALERT_RISK = "risk_level";
    public static final String COL_ALERT_VELOCITY = "rip_velocity";
    public static final String COL_ALERT_TIMESTAMP = "timestamp";

    private static BeachDbHelper instance;

    public static synchronized BeachDbHelper getInstance(Context context) {
        if (instance == null) {
            instance = new BeachDbHelper(context.getApplicationContext());
        }
        return instance;
    }

    public BeachDbHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createBeachesTable = "CREATE TABLE " + TABLE_BEACHES + " (" +
                COL_ID + " TEXT PRIMARY KEY, " +
                COL_NAME + " TEXT NOT NULL, " +
                COL_DISTRICT + " TEXT NOT NULL, " +
                COL_SECTOR + " TEXT, " +
                COL_RISK + " TEXT NOT NULL, " +
                COL_RIP_VELOCITY + " REAL, " +
                COL_WAVE_HEIGHT + " REAL, " +
                COL_WAVE_PERIOD + " REAL, " +
                COL_WAVE_DIR + " TEXT, " +
                COL_STEEPNESS + " REAL, " +
                COL_ENERGY + " REAL, " +
                COL_TIDE + " TEXT, " +
                COL_LATITUDE + " REAL, " +
                COL_LONGITUDE + " REAL, " +
                COL_LIFEGUARD + " INTEGER DEFAULT 1, " +
                COL_SAFETY_TIP + " TEXT, " +
                COL_LAST_UPDATED + " INTEGER, " +
                COL_IS_REALTIME + " INTEGER DEFAULT 0, " +
                COL_IS_FAVORITE + " INTEGER DEFAULT 0" +
                ");";

        String createForecastsTable = "CREATE TABLE " + TABLE_FORECASTS + " (" +
                COL_FC_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_FC_BEACH_ID + " TEXT NOT NULL, " +
                COL_FC_HOUR + " INTEGER NOT NULL, " +
                COL_FC_RISK + " TEXT, " +
                COL_FC_VELOCITY + " REAL, " +
                COL_FC_WAVE_HEIGHT + " REAL, " +
                COL_FC_TIDAL_PHASE + " TEXT, " +
                COL_FC_CONFIDENCE + " REAL, " +
                COL_FC_ADVISORY + " TEXT, " +
                "FOREIGN KEY(" + COL_FC_BEACH_ID + ") REFERENCES " + TABLE_BEACHES + "(" + COL_ID + ") ON DELETE CASCADE" +
                ");";

        String createAlertsTable = "CREATE TABLE " + TABLE_ALERTS + " (" +
                COL_ALERT_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_ALERT_BEACH_ID + " TEXT, " +
                COL_ALERT_BEACH_NAME + " TEXT, " +
                COL_ALERT_DISTRICT + " TEXT, " +
                COL_ALERT_RISK + " TEXT, " +
                COL_ALERT_VELOCITY + " REAL, " +
                COL_ALERT_TIMESTAMP + " INTEGER" +
                ");";

        db.execSQL(createBeachesTable);
        db.execSQL(createForecastsTable);
        db.execSQL(createAlertsTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_FORECASTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_ALERTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_BEACHES);
        onCreate(db);
    }

    public synchronized void insertOrReplaceBeach(Beach beach) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_ID, beach.getId());
        cv.put(COL_NAME, beach.getName());
        cv.put(COL_DISTRICT, beach.getDistrict());
        cv.put(COL_SECTOR, beach.getSector());
        cv.put(COL_RISK, beach.getRiskLevel());
        cv.put(COL_RIP_VELOCITY, beach.getRipVelocity());
        cv.put(COL_WAVE_HEIGHT, beach.getWaveHeight());
        cv.put(COL_WAVE_PERIOD, beach.getWavePeriod());
        cv.put(COL_WAVE_DIR, beach.getWaveDirection());
        cv.put(COL_STEEPNESS, beach.getWaveSteepness());
        cv.put(COL_ENERGY, beach.getWaveEnergy());
        cv.put(COL_TIDE, beach.getTideStatus());
        cv.put(COL_LATITUDE, beach.getLatitude());
        cv.put(COL_LONGITUDE, beach.getLongitude());
        cv.put(COL_LIFEGUARD, beach.isLifeguardOnDuty() ? 1 : 0);
        cv.put(COL_SAFETY_TIP, beach.getSafetyTip());
        cv.put(COL_LAST_UPDATED, beach.getLastUpdatedTime());
        cv.put(COL_IS_REALTIME, beach.isRealtimeUpdated() ? 1 : 0);

        db.insertWithOnConflict(TABLE_BEACHES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);

        // Store Forecasts
        saveForecast(db, beach.getId(), beach.getForecast1h());
        saveForecast(db, beach.getId(), beach.getForecast2h());
        saveForecast(db, beach.getId(), beach.getForecast3h());
    }

    public synchronized void saveAllBeachesBatch(List<Beach> beaches) {
        if (beaches == null || beaches.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (Beach beach : beaches) {
                ContentValues cv = new ContentValues();
                cv.put(COL_ID, beach.getId());
                cv.put(COL_NAME, beach.getName());
                cv.put(COL_DISTRICT, beach.getDistrict());
                cv.put(COL_SECTOR, beach.getSector());
                cv.put(COL_RISK, beach.getRiskLevel());
                cv.put(COL_RIP_VELOCITY, beach.getRipVelocity());
                cv.put(COL_WAVE_HEIGHT, beach.getWaveHeight());
                cv.put(COL_WAVE_PERIOD, beach.getWavePeriod());
                cv.put(COL_WAVE_DIR, beach.getWaveDirection());
                cv.put(COL_STEEPNESS, beach.getWaveSteepness());
                cv.put(COL_ENERGY, beach.getWaveEnergy());
                cv.put(COL_TIDE, beach.getTideStatus());
                cv.put(COL_LATITUDE, beach.getLatitude());
                cv.put(COL_LONGITUDE, beach.getLongitude());
                cv.put(COL_LIFEGUARD, beach.isLifeguardOnDuty() ? 1 : 0);
                cv.put(COL_SAFETY_TIP, beach.getSafetyTip());
                cv.put(COL_LAST_UPDATED, beach.getLastUpdatedTime());
                cv.put(COL_IS_REALTIME, beach.isRealtimeUpdated() ? 1 : 0);

                db.insertWithOnConflict(TABLE_BEACHES, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
                saveForecast(db, beach.getId(), beach.getForecast1h());
                saveForecast(db, beach.getId(), beach.getForecast2h());
                saveForecast(db, beach.getId(), beach.getForecast3h());
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private void saveForecast(SQLiteDatabase db, String beachId, PredictionForecast f) {
        if (f == null) return;
        ContentValues cv = new ContentValues();
        cv.put(COL_FC_BEACH_ID, beachId);
        cv.put(COL_FC_HOUR, f.getHourOffset());
        cv.put(COL_FC_RISK, f.getRiskLevel());
        cv.put(COL_FC_VELOCITY, f.getRipVelocity());
        cv.put(COL_FC_WAVE_HEIGHT, f.getWaveHeight());
        cv.put(COL_FC_TIDAL_PHASE, f.getTidalPhase());
        cv.put(COL_FC_CONFIDENCE, f.getConfidencePercentage());
        cv.put(COL_FC_ADVISORY, f.getAdvisory());

        db.delete(TABLE_FORECASTS, COL_FC_BEACH_ID + "=? AND " + COL_FC_HOUR + "=?",
                new String[]{beachId, String.valueOf(f.getHourOffset())});
        db.insert(TABLE_FORECASTS, null, cv);
    }

    public synchronized void updateBeachTelemetry(String beachId, String newRisk, double newRipVel,
                                                   double newWaveH, double newWaveP, String newWaveDir,
                                                   double newSteepness, double newEnergy, String newSafetyTip,
                                                   PredictionForecast f1, PredictionForecast f2, PredictionForecast f3) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_RISK, newRisk);
        cv.put(COL_RIP_VELOCITY, newRipVel);
        cv.put(COL_WAVE_HEIGHT, newWaveH);
        cv.put(COL_WAVE_PERIOD, newWaveP);
        cv.put(COL_WAVE_DIR, newWaveDir);
        cv.put(COL_STEEPNESS, newSteepness);
        cv.put(COL_ENERGY, newEnergy);
        cv.put(COL_SAFETY_TIP, newSafetyTip);
        cv.put(COL_LAST_UPDATED, System.currentTimeMillis());
        cv.put(COL_IS_REALTIME, 1);

        db.update(TABLE_BEACHES, cv, COL_ID + "=?", new String[]{beachId});

        saveForecast(db, beachId, f1);
        saveForecast(db, beachId, f2);
        saveForecast(db, beachId, f3);
    }

    public synchronized void logAlert(String beachId, String name, String district, String risk, double ripVel) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_ALERT_BEACH_ID, beachId);
        cv.put(COL_ALERT_BEACH_NAME, name);
        cv.put(COL_ALERT_DISTRICT, district);
        cv.put(COL_ALERT_RISK, risk);
        cv.put(COL_ALERT_VELOCITY, ripVel);
        cv.put(COL_ALERT_TIMESTAMP, System.currentTimeMillis());
        db.insert(TABLE_ALERTS, null, cv);
    }

    public int getBeachCount() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_BEACHES, null);
        int count = 0;
        if (cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        cursor.close();
        return count;
    }

    public List<Beach> getAllBeaches() {
        return queryBeaches(null, null);
    }

    public List<Beach> queryBeaches(String selection, String[] selectionArgs) {
        List<Beach> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_BEACHES, null, selection, selectionArgs, null, null, COL_NAME + " ASC");

        if (cursor.moveToFirst()) {
            do {
                Beach b = parseBeachFromCursor(cursor);
                loadForecastsForBeach(db, b);
                list.add(b);
            } while (cursor.moveToNext());
        }
        cursor.close();
        return list;
    }

    public Beach getBeachById(String id) {
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.query(TABLE_BEACHES, null, COL_ID + "=?", new String[]{id}, null, null, null);
        Beach b = null;
        if (cursor.moveToFirst()) {
            b = parseBeachFromCursor(cursor);
            loadForecastsForBeach(db, b);
        }
        cursor.close();
        return b;
    }

    private Beach parseBeachFromCursor(Cursor c) {
        String id = c.getString(c.getColumnIndexOrThrow(COL_ID));
        String name = c.getString(c.getColumnIndexOrThrow(COL_NAME));
        String district = c.getString(c.getColumnIndexOrThrow(COL_DISTRICT));
        String sector = c.getString(c.getColumnIndexOrThrow(COL_SECTOR));
        String risk = c.getString(c.getColumnIndexOrThrow(COL_RISK));
        double ripVel = c.getDouble(c.getColumnIndexOrThrow(COL_RIP_VELOCITY));
        double waveH = c.getDouble(c.getColumnIndexOrThrow(COL_WAVE_HEIGHT));
        double waveP = c.getDouble(c.getColumnIndexOrThrow(COL_WAVE_PERIOD));
        String waveDir = c.getString(c.getColumnIndexOrThrow(COL_WAVE_DIR));
        double steepness = c.getDouble(c.getColumnIndexOrThrow(COL_STEEPNESS));
        double energy = c.getDouble(c.getColumnIndexOrThrow(COL_ENERGY));
        String tide = c.getString(c.getColumnIndexOrThrow(COL_TIDE));
        double lat = c.getDouble(c.getColumnIndexOrThrow(COL_LATITUDE));
        double lon = c.getDouble(c.getColumnIndexOrThrow(COL_LONGITUDE));
        boolean lifeguard = c.getInt(c.getColumnIndexOrThrow(COL_LIFEGUARD)) == 1;
        String tip = c.getString(c.getColumnIndexOrThrow(COL_SAFETY_TIP));
        long lastUpdated = c.getLong(c.getColumnIndexOrThrow(COL_LAST_UPDATED));
        boolean isRealtime = c.getInt(c.getColumnIndexOrThrow(COL_IS_REALTIME)) == 1;

        Beach b = new Beach(id, name, district, sector, risk, ripVel, waveH, waveP, waveDir,
                steepness, energy, tide, lat, lon, lifeguard, tip, null, null, null);
        b.setLastUpdatedTime(lastUpdated);
        b.setRealtimeUpdated(isRealtime);
        return b;
    }

    private void loadForecastsForBeach(SQLiteDatabase db, Beach beach) {
        if (beach == null) return;
        Cursor c = db.query(TABLE_FORECASTS, null, COL_FC_BEACH_ID + "=?",
                new String[]{beach.getId()}, null, null, COL_FC_HOUR + " ASC");

        PredictionForecast f1 = null, f2 = null, f3 = null;
        if (c.moveToFirst()) {
            do {
                int hour = c.getInt(c.getColumnIndexOrThrow(COL_FC_HOUR));
                String r = c.getString(c.getColumnIndexOrThrow(COL_FC_RISK));
                double vel = c.getDouble(c.getColumnIndexOrThrow(COL_FC_VELOCITY));
                double wh = c.getDouble(c.getColumnIndexOrThrow(COL_FC_WAVE_HEIGHT));
                String phase = c.getString(c.getColumnIndexOrThrow(COL_FC_TIDAL_PHASE));
                double conf = c.getDouble(c.getColumnIndexOrThrow(COL_FC_CONFIDENCE));
                String adv = c.getString(c.getColumnIndexOrThrow(COL_FC_ADVISORY));

                PredictionForecast f = new PredictionForecast(hour, r, vel, wh, phase, conf, adv);
                if (hour == 1) f1 = f;
                else if (hour == 2) f2 = f;
                else if (hour == 3) f3 = f;
            } while (c.moveToNext());
        }
        c.close();

        // If forecasts were not stored yet, create derived forecasts
        if (f1 == null) {
            f1 = new PredictionForecast(1, beach.getRiskLevel(), beach.getRipVelocity(), beach.getWaveHeight(), "Ebb Tide", 94.0, "Watch for channel foam");
        }
        if (f2 == null) {
            String r2 = "HIGH".equals(beach.getRiskLevel()) ? "HIGH" : ("MODERATE".equals(beach.getRiskLevel()) ? "HIGH" : "LOW");
            f2 = new PredictionForecast(2, r2, Math.min(2.8, beach.getRipVelocity() + 0.2), beach.getWaveHeight() + 0.2, "Low Tide Peak", 91.5, "Strongest rip pull expected");
        }
        if (f3 == null) {
            f3 = new PredictionForecast(3, "HIGH".equals(beach.getRiskLevel()) ? "MODERATE" : "LOW", Math.max(0.4, beach.getRipVelocity() - 0.2), Math.max(0.6, beach.getWaveHeight() - 0.2), "Slack Tide", 88.0, "Conditions normalizing");
        }

        beach.setForecast1h(f1);
        beach.setForecast2h(f2);
        beach.setForecast3h(f3);
    }
}
