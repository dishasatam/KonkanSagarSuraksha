# Konkan Sagar Suraksha (कोंकण सागर सुरक्षा)
### Real-Time Rip Current Prediction, Coastal Telemetry & Safety System for Maharashtra's Konkan Coast

<p align="center">
  <img src="app/src/main/res/drawable/app_logo.jpg" alt="Konkan Sagar Suraksha Crest" width="160" />
</p>

A real-time Android application built in **Java** for live coastal surveillance, hydrodynamic rip current risk assessment, GPS nearest-beach detection, and emergency SOS dispatch across **137 monitoring stations** along Maharashtra's Konkan coastline (**Palghar, Raigad, Ratnagiri, and Sindhudurg**).

---

## Key Real-Time Features
- **Live Open-Meteo Marine & Weather Telemetry (`MarineApiService.java`)**:
  - Multi-coordinate batch synchronization across all **137 Konkan coastal stations**.
  - Fetches live wave height ($H_s$), wave period ($T_p$), swell direction, ocean current velocity, sea-level tide curves (`sea_level_height_msl`), wind speed, and ambient temperature.
  - Dynamically computes wave steepness, wave energy density ($kJ/m^2$), rip current velocity ($m/s$), 3-tier safety risk (`LOW`, `MODERATE`, `HIGH`), and `+1h`, `+2h`, `+3h` hourly forecasts.
- **Live GPS Proximity & Nearby Beach Suggestions (`LocationHelper.java`)**:
  - Uses Android `FUSED_PROVIDER` (API 31+), `NETWORK_PROVIDER`, and `GPS_PROVIDER` (with reverse-geocoding and automatic network fallback for unconfigured emulators) to detect your location.
  - Displays your **Nearest Coastal Sector**, exact distance in km, live risk level, and **3 other nearby beaches** to check risk, plus a `📍 Nearest First` filter and Google Maps turn-by-turn directions.
- **Persistent On-Device SQLite Cache (`BeachDbHelper.java`)**:
  - Persists synced live ocean telemetry and multi-horizon forecasts locally in `konkan_sagar_suraksha.db` so cached observations load immediately on startup or offline.
- **Reactive Hydrodynamic Radar & Rip Diagram (`PulseRadarView.java`, `RipCurrentDiagramView.java`)**:
  - Pulsing radar rings and animated rip-current anatomy diagram dynamically adapt color, stroke width, and pulse speed to live rip velocity and risk level, with a live station switcher.
- **Emergency Lifeline & Acoustic Rescue Siren (`SosEmergencyHelper.java`)**:
  - One-tap emergency cards for **National Emergency (`112`)**, **Indian Coast Guard MRCC (`1554`)**, and **Emergency Medical Ambulance (`108`)**.
  - Broadcasts live GPS coordinates & Google Maps pin via SMS/WhatsApp and triggers a pulsing beach rescue alarm + vibration alert.
- **Configurable Danger Notifications (`RipAlertNotificationHelper.java`, `AlertSettingsActivity.java`)**:
  - Dispatches real-time rip current danger alerts filtered by risk threshold (`High Only`, `Moderate & High`, `All`) and monitored Konkan districts.

---

## How to Clone & Run in Android Studio

1. **Clone the repository**:
   ```bash
   git clone https://github.com/dishasatam/KonkanSagarSuraksha.git
   ```
2. **Open in Android Studio**:
   - Select **File → Open...** and choose the cloned `KonkanSagarSuraksha` folder.
   - Allow Android Studio to sync Gradle and create `local.properties` for your local Android SDK.
3. **Run on Phone or Emulator**:
   - Connect an Android device (minSdk 24 / targetSdk 34) with USB debugging enabled or launch an Android Emulator.
   - Click **Run (`Shift + F10`)** and allow Location & Notification permissions.

---

## Project Structure
```text
KonkanSagarSuraksha/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/konkan/sagarsuraksha/
│       │   ├── model/
│       │   │   ├── Beach.java
│       │   │   └── PredictionForecast.java
│       │   ├── data/
│       │   │   ├── AlertPreferences.java
│       │   │   ├── BeachDatabase.java
│       │   │   ├── BeachDbHelper.java
│       │   │   ├── LocationHelper.java
│       │   │   ├── MarineApiService.java
│       │   │   └── SosEmergencyHelper.java
│       │   ├── ui/
│       │   │   ├── PulseRadarView.java
│       │   │   ├── RipCurrentDiagramView.java
│       │   │   └── WaveView.java
│       │   ├── adapter/
│       │   │   ├── AlertCarouselAdapter.java
│       │   │   └── BeachAdapter.java
│       │   ├── SplashActivity.java
│       │   ├── MainActivity.java
│       │   ├── BeachDetailActivity.java
│       │   ├── AlertSettingsActivity.java
│       │   ├── RipAlertNotificationHelper.java
│       │   ├── SafetyGuideActivity.java
│       │   └── MethodologyActivity.java
│       └── res/
├── build.gradle
├── settings.gradle
└── gradle.properties
```
