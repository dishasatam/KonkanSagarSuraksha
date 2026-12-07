# Konkan Sagar Suraksha (कोंकण सागर सुरक्षा)
### AI-Based Real-Time Rip Current Prediction & Early Warning System for Konkan Coast

![App Crest](app/src/main/res/drawable/app_logo.jpg)

A production-grade, state-of-the-art Android Frontend Application built in **Java** using **Android Studio** for coastal safety and real-time rip current forecasting across Maharashtra's Konkan coastline (Palghar, Raigad, Ratnagiri, Sindhudurg).

---

## 🌊 Key Features & UI/UX Highlights
- **Stunning Marine Glassmorphism & 3D Aesthetics**: Layered deep ocean gradients (`#070F1E` to `#0A192F`), translucent acrylic card elevation, neon hazard indicators, and custom vector icons.
- **Dynamic Real-Time Canvas `WaveView`**:
  - Superimposed dual-harmonic sine waves drawn smoothly on Android Canvas at 60 FPS.
  - Dynamically modulates wave height, speed, and color according to rip danger levels (Emerald green for Safe, Solar amber for Caution, Turbulent crimson red for Critical Hazard).
- **Interactive Educational `RipCurrentDiagramView`**:
  - Live animated visual diagram illustrating incoming waves, sandbars, feeder currents, the seaward rip neck, and the green dashed escape route (**"Swim Parallel to Shore"**).
- **Pulsating Radar Surveillance (`PulseRadarView`)**:
  - Real-time animated radar rings symbolizing live sensor ingestion and hydrodynamic pings.
- **Comprehensive Beach Database**:
  - Full catalog of **137+ beaches and sectors** across all 4 Konkan districts:
    - **Palghar**: Arnala, Bordi, and all 8 offshore sectors.
    - **Raigad**: Kashid, Alibag, Murud, Kihim, Nagaon, Revadanda, Kondvil, Awas, and all 27 sectors.
    - **Ratnagiri**: Ganpatipule, Guhagar, Aare Ware, Bhatye, Malgund, Marine, Nandivade, Jaitapur, and all 25 sectors.
    - **Sindhudurg**: Tarkarli, Malvan, Devgarh, Achra, Chiwla, Paradise, Bhogave, and all 16 sectors.
- **Hourly Rip Prediction Engine (1h, 2h, 3h Ahead)**:
  - Multi-horizon forecast tabs displaying predicted rip current velocity ($m/s$), tidal phase shifts, wave steepness ($H_s/L_0$), wave energy ($kJ/m^2$), and AI ensemble confidence.
- **AI Research Methodology Pipeline (Figure 1)**:
  - Interactive walkthrough of the 10-step AI pipeline:
    1. Study Area & Beach Selection
    2. Data Collection (Wave, Wind, Tide, Bathymetry)
    3. Data Preprocessing
    4. Feature Engineering (Steepness, Energy, Direction, Lags)
    5. AI Model Ensemble (PINN, TFT, iTransformer, CatBoost, NGBoost)
    6. Rip-Current Risk Prediction (1h, 2h, 3h Horizons)
    7. 3-Tier Risk Classification (Low, Moderate, High)
    8. Model Evaluation (F1-score 0.941, ROC-AUC 0.978)
    9. Early Warning System (Alert cards, Siren, Lifeguard dashboard)
    10. Beach Safety & Coastal Management
- **Emergency Lifeline & SOS**:
  - Instant one-tap dialer for National Emergency 112, Coast Guard 1554, and district coastal control stations.

---

## 🚀 How to Open and Run in Android Studio

1. **Launch Android Studio**:
   - Open Android Studio (`D:\Android2026` or from your desktop/Start menu).
2. **Open the Project**:
   - Select **File -> Open...** (or click **Open** on the Welcome screen).
   - Navigate to `D:\Rip Current` and click **OK**.
3. **Gradle Sync**:
   - Android Studio will automatically recognize `settings.gradle`, `app/build.gradle`, and the local SDK at `C:\Users\disha\AppData\Local\Android\Sdk`.
   - Click **Sync Project with Gradle Files** if prompted.
4. **Run the Application**:
   - Connect an Android device with USB debugging enabled OR start an Android Emulator (Pixel 7 / 8 running Android 12, 13, or 14).
   - Click the green **Run (Shift + F10)** button in the top toolbar.

---

## 📁 Project Directory Structure
```
D:\Rip Current\
├── app/
│   ├── build.gradle                          # Dependencies (Material3, CardView, ConstraintLayout)
│   ├── src/main/
│   │   ├── AndroidManifest.xml               # Activities, Permissions, and App Icon configuration
│   │   ├── java/com/konkan/sagarsuraksha/
│   │   │   ├── model/
│   │   │   │   ├── Beach.java                # Beach hydrodynamic entity & metrics
│   │   │   │   └── PredictionForecast.java   # 1h, 2h, 3h forecast model
│   │   │   ├── data/
│   │   │   │   └── BeachDatabase.java        # 137+ Konkan beaches & hydrodynamic dataset
│   │   │   ├── ui/
│   │   │   │   ├── WaveView.java             # Dynamic real-time dual-sine wave canvas
│   │   │   │   ├── PulseRadarView.java       # Real-time AI scanning radar rings
│   │   │   │   └── RipCurrentDiagramView.java# Interactive rip anatomy & escape path
│   │   │   ├── adapter/
│   │   │   │   ├── BeachAdapter.java         # 3D glassmorphic card list adapter
│   │   │   │   └── AlertCarouselAdapter.java # Horizontal high-priority alert carousel
│   │   │   ├── SplashActivity.java           # Animated splash launch screen
│   │   │   ├── MainActivity.java             # Main surveillance dashboard & district filters
│   │   │   ├── BeachDetailActivity.java      # 1h-3h prediction & AI ensemble diagnostics
│   │   │   ├── SafetyGuideActivity.java      # Survival guide & coastal emergency numbers
│   │   │   └── MethodologyActivity.java      # Figure 1 technical methodology screen
│   │   └── res/
│   │       ├── drawable/                     # App logo, flowchart, glass cards, risk pills
│   │       ├── layout/                       # All XML layout files
│   │       ├── anim/                         # Fade, pulse, and slide transitions
│   │       └── values/                       # Colors, strings, and dark ocean theme
├── build.gradle                              # Root gradle configuration
├── settings.gradle                           # Project settings
├── gradle.properties                         # AndroidX & JVM tuning
└── local.properties                          # Configured SDK pointer
```
