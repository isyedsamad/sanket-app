<h1 align="center">Sanket - Offline Mesh-based Communication System</h1>

<p align="center">
  <b>Offline mesh-based communication system powered by Google Nearby Connections API</b><br>
  <i>Built to communicate without cellular network or internet—peer-to-peer mesh networking for real-time disaster alerts.</i>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android-green?style=for-the-badge" />
  <img src="https://img.shields.io/badge/Language-Java-blue?style=for-the-badge" />
  <img src="https://img.shields.io/badge/API-Nearby_Connections-red?style=for-the-badge" />
  <img src="https://img.shields.io/badge/Android_12--16-Resilient-orange?style=for-the-badge" />
</p>

---

## 📱 About the Project

**Sanket (संकेत)** is an offline SOS mesh chat application designed to facilitate peer-to-peer communication during natural disasters, network blackouts, or remote search-and-rescue operations. By utilizing **Google's Nearby Connections API**, Sanket builds local, dynamic device-to-device mesh networks entirely offline. 

The application has been restructured to support bilingual regional languages (English & Hindi) and features a location-attached, category-tagged emergency alert framework.

---

## ⚙️ Core Architecture & Features

### 1. 🚨 Emergency Tag Selection System
- Select from scrollable categories: **Rescue / बचाओ**, **Food / भोजन**, **Medical / चिकित्सा**, and **Fire / आग**.
- Discovered alerts feature badges displaying requested rescue categories.

### 2. 🔋 Background Persistence & Swipe Survival
- Integrates partial CPU `WakeLock` to keep the offline receiver active even during low-power, screen-off states.
- Utilizes `AlarmManager` for 1-second auto-restart of foreground scanning service if the app is swiped away from recent apps.

### 3. 🇮🇳 Bilingual Regional Hindi Support
- Translates dynamic warnings, titles, text entries, and layout buttons directly to assist local search-and-rescue teams.

### 4. 🛰️ FusedLocation & Broadcaster Controls
- Real-time FusedLocationProviderClient coordinates displayed directly on the broadcaster dashboard.
- Features a **STOP SOS / रोकें** control button to clear current advertisements and reset the UI immediately.

---

## 🗺️ How It Works

```mermaid
graph TD
    A[SOS Broadcaster] -->|"Pack JSON Payload"| B[Nearby Connection Advertiser]
    B -->|"Bluetooth BLE / Wi-Fi Mesh"| C[Nearby Connection Scanner]
    C -->|"Unpack JSON Payload"| D[Discovered Alert Dashboard]
    D -->|"Request Connection"| E[P2P Mesh Chat Room]
```

### 1. Broadcasting (SOS Host)
- Broadcasters enter details into a crimson-bordered text field and select help tags.
- The app compiles a compressed JSON payload:
  - `n`: Truncated device name (max 10 chars)
  - `m`: Truncated SOS message (max 30 chars)
  - `lat` / `lon`: Coordinates
  - `id`: Shorter random 4-digit unique identifier
  - `t`: 10-digit Unix timestamp
  - `tg`: Selected categories (e.g. `res,fod`)
- Starts advertising this payload as its Nearby Connections device nickname (under **~80 bytes** to stay safely below the 131-byte limit).

### 2. Monitoring (Discoverer)
- Scanners monitor the environment. If a broadcast is discovered, `onEndpointFound` parses the JSON and populates the list.
- Tap any alert card to send a mesh connection request and launch an offline peer-to-peer chat session.

---

## 🧾 Permissions Model

| Permission | API Level | Purpose |
|-------------|-----------|---------|
| `ACCESS_FINE_LOCATION` | All | High-accuracy GPS coordinates attachment |
| `ACCESS_COARSE_LOCATION` | All | Baseline location verification and Wi-Fi scans |
| `BLUETOOTH_SCAN` | 31+ | Bluetooth Low Energy discovery |
| `BLUETOOTH_ADVERTISE` | 31+ | Bluetooth Low Energy broadcast |
| `BLUETOOTH_CONNECT` | 31+ | P2P device handshakes |
| `NEARBY_WIFI_DEVICES` | 33+ | Wi-Fi Direct scanning (exclusive to Android 13+) |
| `POST_NOTIFICATIONS` | 33+ | Heads-up emergency warning cards |

---

## 🚀 Setup & Installation

### 1️⃣ Clone the Repository
```bash
git clone https://github.com/isyedsamad/sanket-app.git
```

### 2️⃣ Compile and Run
- Open the root folder inside Android Studio.
- Sync Gradle scripts to download Google Play Services Nearby (`21.3.0`+) and Location dependencies.
- Compile the debug APK using Gradle command:
  ```bash
  ./gradlew assembleDebug
  ```
- Install the generated APK on two or more physical Android devices to test mesh discovery.
