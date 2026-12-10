# Konkan Sagar Suraksha (कोंकण सागर सुरक्षा)
### Real-Time Rip Current Prediction, Coastal Telemetry & Safety System for Maharashtra's Konkan Coast

<p align="center">
  <img src="app/src/main/res/drawable/app_logo.jpg" alt="Konkan Sagar Suraksha Crest" width="150" />
</p>

<p align="center">
  <a href="https://dishasatam.github.io/KonkanSagarSuraksha/">
    <img src="https://img.shields.io/badge/🌐_Live_Interactive_Demo-Open_Web_App-0284C7?style=for-the-badge" alt="Live Interactive Demo" />
  </a>
  <img src="https://img.shields.io/badge/Platform-Android_(Java)-16A34A?style=for-the-badge" alt="Android Java" />
  <img src="https://img.shields.io/badge/Telemetry-Open--Meteo_Marine_API-0EA5E9?style=for-the-badge" alt="Open-Meteo Marine API" />
  <img src="https://img.shields.io/badge/Stations-137_Konkan_Beaches-0F172A?style=for-the-badge" alt="137 Stations" />
</p>

A real-time Android application built in **Java** for live coastal surveillance, hydrodynamic rip current risk assessment, GPS nearest-beach detection, and emergency SOS dispatch across **137 monitoring stations** along Maharashtra's Konkan coastline (**Palghar, Raigad, Ratnagiri, and Sindhudurg**).

> **Live Web Demo:** **[https://dishasatam.github.io/KonkanSagarSuraksha/](https://dishasatam.github.io/KonkanSagarSuraksha/)** *(runs live Open-Meteo Marine & Weather telemetry directly in your browser)*

---

## 📲 Install Debug App on Mobile via QR Code

| Scan to Install Android Debug APK | Scan for Live Debug Web View (iPhone / Android) |
| :---: | :---: |
| <img src="screenshots/qr_install_apk.png" width="210" alt="QR Code to Install Konkan Sagar Suraksha Debug APK" /> | <img src="screenshots/qr_web_app.png" width="210" alt="QR Code for Konkan Sagar Suraksha Live Debug View" /> |
| **[⬇️ Direct Download Debug APK (v1.0.0 • 36.9 MB)](https://dishasatam.github.io/KonkanSagarSuraksha/downloads/KonkanSagarSuraksha-debug.apk)**<br><sub>Scan with Android camera → Open APK → Tap **Install** (allow browser/unknown apps if prompted).</sub> | **[📱 Open Live Debug Phone View](https://dishasatam.github.io/KonkanSagarSuraksha/?view=debug)**<br><sub>Scan on iPhone or Android → Preview the debug app UI live or tap **Add to Home Screen**.</sub> |

> **Shareable QR Poster Card:** [View / Download `qr_install_card.png`](screenshots/qr_install_card.png)

---

## 📱 Live App Working Demo (Verified on Android)

| Surveillance & Nearest Beach | All 137 Beaches (Live Telemetry) |
| :---: | :---: |
| <img src="screenshots/02_dashboard_nearest.png" width="270" alt="Surveillance Dashboard & Nearest Beach" /> | <img src="screenshots/03_all_beaches.png" width="270" alt="All 137 Beaches Live Directory" /> |
| **Detects device location**, computes distance to the nearest beach (`Khavane Beach • 15.4 km`), suggests **3 nearby beaches** to check risk, and displays live coast-wide risk counts (`High / Moderate / Safe`). | **Live Open-Meteo sync** for all 137 beaches with rip velocity ($m/s$), wave height ($m$), sea-level tide phase, `+1h / +2h / +3h` forecasts, district chips, and **`📍 Nearest First`** sorting. |

| Live Hydrodynamic Radar & Rip Diagram | Emergency SOS & Coastal Lifeline | Splash Launch Screen |
| :---: | :---: | :---: |
| <img src="screenshots/04_rip_radar.png" width="230" alt="Live Rip Radar & Anatomy Diagram" /> | <img src="screenshots/05_safety_sos.png" width="230" alt="Emergency SOS & Alert Settings" /> | <img src="screenshots/01_splash.png" width="230" alt="Animated Splash Screen" /> |
| **Reactive `PulseRadarView` & `RipCurrentDiagramView`** dynamically change color and speed to match live risk & rip speed, with a **Switch Station** picker. | **One-tap emergency contacts** (`112`, Coast Guard `1554`, Ambulance `108`), live GPS SOS broadcast, acoustic rescue siren, and configurable rip-current alerts. | **Animated coastal crest** launching into SQLite cache restore + background Open-Meteo sync. |

---

## ⚙️ How the App Works in Real Life

1. **Instant Cache + Live Per-Station Sync (`MarineApiService.java`)**:
   - Restores the last synced telemetry immediately from SQLite (`BeachDbHelper.java`), then fetches live **Open-Meteo Marine** (`wave_height`, `wave_period`, `wave_direction`, `ocean_current_velocity`, `sea_level_height_msl`) and **Weather** (`temperature_2m`, `wind_speed_10m`) data in batches across all **137 stations**.
   - Computes wave steepness, wave energy density ($kJ/m^2$), rip current velocity ($m/s$), real tide slope (`Rising Flood`, `Falling Ebb`, `High Slack`, `Low Slack`), risk classification (`LOW` / `MODERATE` / `HIGH`), and `+1h`, `+2h`, `+3h` forecasts.
2. **Real-Time GPS & Nearby Beach Suggestions (`LocationHelper.java`)**:
   - Uses Android `FUSED_PROVIDER` (API 31+), `NETWORK_PROVIDER`, and `GPS_PROVIDER` with reverse-geocoding (plus automatic network fallback for unconfigured emulators and a city calibration picker).
   - Calculates Haversine distances to all 137 stations, highlights your **Nearest Coastal Sector**, and recommends **3 other nearby beaches** with live risk pills.
3. **Emergency Lifeline & Alerts (`SosEmergencyHelper.java`, `RipAlertNotificationHelper.java`)**:
   - Shares exact GPS coordinates and a Google Maps pin via SMS/WhatsApp, dials `112` / `1554` / `108`, sounds an acoustic rescue siren, and sends real-time danger notifications based on user-configured thresholds in `AlertSettingsActivity`.

---

## 🚀 How to Clone & Run in Android Studio

1. **Clone the repository**:
   ```bash
   git clone https://github.com/dishasatam/KonkanSagarSuraksha.git
   ```
2. **Open in Android Studio**:
   - Select **File → Open...** and choose the cloned `KonkanSagarSuraksha` folder.
   - Allow Android Studio to sync Gradle and create `local.properties` for your local Android SDK.
3. **Run on Phone or Emulator**:
   - Connect an Android device (`minSdk 24` / `targetSdk 34`) with USB debugging enabled or launch an Android Emulator.
   - Click **Run (`Shift + F10`)** and allow **Location** & **Notification** permissions.

---

## 📁 Project Structure
```text
KonkanSagarSuraksha/
├── index.html                                # Live interactive GitHub Pages web demo
├── screenshots/                              # Verified Android app demo screenshots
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
