<div align="center">

# 🚗 Carside

### Modern Android Auto Coolwalk-Style Car Launcher & Dashboard for Android Head Units

[![Latest Release](https://img.shields.io/github/v/release/Kyrozyn/carside?style=for-the-badge&logo=github&color=18E0FF&labelColor=0A0C10)](https://github.com/Kyrozyn/carside/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/Kyrozyn/carside/total?style=for-the-badge&color=34D399&labelColor=0A0C10)](https://github.com/Kyrozyn/carside/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0A0C10)](https://github.com/Kyrozyn/carside/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white&labelColor=0A0C10)](https://developer.android.com/jetpack/compose)
[![Stars](https://img.shields.io/github/stars/Kyrozyn/carside?style=for-the-badge&color=FBBF24&labelColor=0A0C10)](https://github.com/Kyrozyn/carside/stargazers)

**[⬇️ Download Latest APK](https://github.com/Kyrozyn/carside/releases/latest)** · **[✨ Features](#-key-features)** · **[📲 Installation](#-installation--setup)** · **[🛠️ Build from Source](#%EF%B8%8F-build-from-source)**

<br/>

<img src="docs/images/carside-dashboard-preview.jpg" alt="Carside Android Head Unit Car Launcher — Coolwalk Style Dashboard Preview" width="100%" />

<sub><em>UI Preview of Carside's Coolwalk-inspired landscape dashboard (Left Navigation Rail, Full-Bleed Map, Driving Telemetry & Smart Notifications, and Material You Media Card).</em></sub>

</div>

---

## 🌟 What is Carside?

**Carside** is a free, open-source **Android Car Launcher & Head Unit Dashboard** built with **Kotlin** and **Jetpack Compose**, inspired by the modern **Android Auto Coolwalk** interface. Designed specifically for **widescreen landscape Android car head units** (and tablets used as car dashboards), Carside brings navigation, live GPS telemetry, universal media controls, synced lyrics, internet radio, weather forecasts, and trip/fuel tracking into one distraction-free home screen.

> **Bahasa Indonesia:** Carside adalah aplikasi **Car Launcher & Dashboard Android Head Unit** gratis bergaya **Android Auto Coolwalk** — lengkap dengan **Google Maps & Peta Offline**, **Speedometer GPS**, **Pemutar Media + Lirik Lagu**, **Radio Internet**, **Notifikasi Pesan Masuk**, **Cuaca**, serta **Garage (Pencatat Perjalanan & BBM)**.

---

## ✨ Key Features

| Category | Highlights |
| :--- | :--- |
| 🧭 **Coolwalk Car Launcher UI** | Full landscape `CATEGORY_HOME` launcher with a left vertical dock (clock, GPS status, 4 customizable circular app shortcuts, settings, and app drawer), rounded full-bleed map canvas, and floating right-side cards. |
| 🗺️ **Dual Map Engines & Offline Maps** | Switch seamlessly between **Auto Mode** (Google Maps SDK or MapLibre Google Tiles with place search, quick categories like SPBU/Restoran/Parkir/Kafe, multi-route selection, live turn-by-turn maneuvers, and ETA card) and **Standard Map Mode** (Google Traffic, Dark Mode, OpenFreeMap Vector, and downloadable **Offline Maps**). |
| ⚡ **Smart Driving Info & Message Card** | Top-right floating card displays live **GPS Speedometer** (with optional 90 km/h soft audio alert), **smoothed GPS Compass**, and **Open-Meteo Weather** (tap for 24-hour forecast charts) — and automatically pops up **incoming messages** from WhatsApp, Telegram, SMS, and more with quick Open/Dismiss actions. |
| 🎵 **Modern Media Player + Synced Lyrics** | Controls any active system media app (Spotify, YouTube Music, Apple Music, etc.) via Notification Access. Features album art backdrop, **animated squiggly progress bar** with seek support, live **synced lyrics** via LRCLIB (plus fullscreen lyrics mode), and one-tap **Bluetooth Music** launcher. |
| 📻 **Built-in Internet Radio** | Stream live radio stations worldwide via RadioBrowser API directly from the dashboard with a dedicated mini-player card. |
| ⛽ **Garage — Trip & Fuel Tracker** | Automatically records GPS trips (distance, duration, max speed, route map) and tracks fuel fill-ups & fuel economy (`km/L`) stored locally in Room DB. |
| 🎨 **7 Custom Theme Palettes** | Choose from 4 dark themes (*Biru Malam*, *Merah Api*, *Hijau Neon*, *Ungu Cyber*) and 3 light themes (*Putih Bersih*, *Amber Siang*, *Hijau Alam*). |
| 🔋 **Head Unit Sleep/Wake Resilient** | Built for real car head units: automatically recovers GPS listeners, location dot rendering, and active media sessions after ACC off/on sleep cycles. |

---

## 📲 Installation & Setup

### 1. Download APK
Download the latest release APK directly from **[GitHub Releases](https://github.com/Kyrozyn/carside/releases/latest)** and install it on your Android head unit (Android 8.0 / API 26 or higher).

### 2. Recommended Head Unit Setup
1. **Set as Default Car Launcher:** Open **Settings → Launcher** inside Carside (or Android System Settings → Default Apps → Home App) and select **Carside**.
2. **Grant Location Permission:** Allow precise GPS access for live map positioning, speedometer, compass, weather, and automatic trip tracking.
3. **Enable Notification Access:** Allow Notification Listener access for Carside so it can read now-playing music (Spotify, YouTube Music, etc.), show synced lyrics, and surface incoming message alerts on the top-right card.
4. **Customize Left Dock Shortcuts:** Tap or **long-press** any of the 4 circular shortcut slots on the left rail to pin your favorite apps (e.g. Spotify, Google Maps, Waze, WhatsApp).

---

## 🛠️ Build from Source

### Prerequisites
- **JDK 21**
- **Android SDK** (`compileSdk 36`, `minSdk 26`)
- Optional: a **Google Maps Platform API Key** (for official Google Maps SDK, Places Search, and Directions API in Auto Mode; MapLibre + OpenFreeMap works without an API key).

### Steps
```bash
git clone https://github.com/Kyrozyn/carside.git
cd carside

# Build debug APK (optionally pass MAPS_API_KEY)
./gradlew assembleDebug -PMAPS_API_KEY="YOUR_GOOGLE_MAPS_API_KEY"
```

The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## 🧱 Tech Stack

- **Language & UI:** Kotlin, Jetpack Compose, Material 3
- **Maps & Location:** MapLibre Android SDK, Google Maps SDK, Fused Location Provider + GNSS fallback
- **Media & Streaming:** Android `MediaSessionManager`, `NotificationListenerService`, Media3 ExoPlayer (HLS/HTTP Internet Radio), LRCLIB Synced Lyrics
- **Local Storage:** Room Database (Trips & Fuel Logs), SharedPreferences
- **Networking & Weather:** OkHttp, Coil, Open-Meteo API, RadioBrowser API

---

## 🔒 Privacy & Contributing

- **Privacy Policy:** [carside.kyrozyn.web.id/carside-privacy-policy.html](https://carside.kyrozyn.web.id/carside-privacy-policy.html)
- **Issues & Feature Requests:** Found a bug on your head unit or want a new feature? [Open an issue](https://github.com/Kyrozyn/carside/issues) or submit a Pull Request!

<div align="center">
  <br/>
  <sub>Built with ❤️ for Android Head Units by <a href="https://github.com/Kyrozyn">Kyrozyn</a></sub>
</div>
