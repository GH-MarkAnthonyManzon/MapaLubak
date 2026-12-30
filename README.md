<div align="center">
  <img src="app/src/main/ic_launcher-playstore.png" alt="MapaLubak App Icon" width="120" />
  <h1>MapaLubak</h1>
  <p><em>"Mapa-lubak man ang daan, tiyak na maiiwasan."</em></p>
  <p>
    An open-source IoT and Android platform that automatically detects, maps, and warns motorcycle riders about road hazards in real time.
  </p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Hardware-ESP32%20%2B%20MPU6050-E7352C?logo=espressif&logoColor=white" alt="ESP32 + MPU6050" />
    <img src="https://img.shields.io/badge/Backend-Firebase-FFCA28?logo=firebase&logoColor=black" alt="Firebase" />
    <img src="https://img.shields.io/badge/License-MIT-blue.svg" alt="License: MIT" />
  </p>
</div>

---

## About the Project

**MapaLubak** turns everyday motorcycle commutes into real-time road-quality mapping. A compact **ESP32 + MPU-6050** sensor node mounted on the motorcycle detects road impacts and sends them over Bluetooth Low Energy (BLE) to the Android app. The app tags each hit with the rider's GPS coordinates, displays hazardous roads on an interactive map, warns riders approaching severe potholes, and logs weekly riding telemetry.

Aligned with **UN SDG 9** *(Industry, Innovation, and Infrastructure)* and **UN SDG 11** *(Sustainable Cities and Communities)*, MapaLubak was built to help everyday commuters, delivery riders, and eventually LGUs / DPWH move from slow, manual pothole complaints to proactive road safety.

> **Official Entry & Representative** — **Internet of Things (IoT) Category**, *IT Skills Olympics UMak 2026*  
> **Polytechnic University of the Philippines – San Pedro Campus (PUP-SPC)**

---

## Key Features

- **Hands-Free IoT Detection** — Connects via BLE (`MapaLubak_Node`) to an ESP32 + MPU-6050 node to classify `Moderate` and `Severe` impacts without phone-mount wobble.
- **Background Ride Tracking** — Uses an Android Foreground Service and Fused Location Provider to log distance, duration, bump count, and route polylines even with the screen off.
- **Interactive Hazard Map** — Powered by OSMDroid (OpenStreetMap + Esri Satellite toggle) with color-coded severity pins, heat auras, and *My Detections / All Users* filters.
- **Proximity Hazard Alerts** — Calculates distance to nearby potholes using the Haversine formula and triggers a high-priority Android notification within 100 meters.
- **Weekly Telemetry & Ride Sharing** — Summarizes rides, distance, daily detection charts, and activity logs with shareable ride links.
- **Account & Theme Controls** — Email/username sign-in, Data Privacy Act consent on sign-up, profile editing, and Light/Dark mode.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Android App** | Kotlin, Jetpack Compose (Material 3), Navigation Compose, Coroutines & StateFlow |
| **Mapping & Location** | OSMDroid (`6.1.20`), OpenStreetMap & Esri World Imagery, Google Fused Location Provider |
| **Backend** | Firebase Authentication (Email/Password), Cloud Firestore |
| **IoT Hardware** | ESP32 DevKit V1, MPU-6050 (6-axis IMU), Bluetooth Low Energy (GATT) |

---

## Getting Started

Follow these steps in order to run the Android app locally.

### 1. Prerequisites

Before cloning, make sure you have:
- **Android Studio** (recent version supporting AGP 9.x / Kotlin 2.2)
- **JDK 11** or higher
- An **Android device running Android 8.0 (API 26)+** *(recommended over an emulator if you plan to test GPS and Bluetooth)*
- A free **Firebase** account (for Auth and Firestore)

### 2. Clone the Repository

```bash
git clone https://github.com/GH-MarkAnthonyManzon/MapaLubak.git
cd MapaLubak
```

### 3. Connect Firebase

Because `google-services.json` is excluded from Git for security, you will link your own Firebase project:

1. Go to the [Firebase Console](https://console.firebase.google.com/) and create a new project.
2. Add an **Android app** with package name `com.pupspc.mapalubak`.
3. Download `google-services.json` and place it inside the `app/` folder:
   ```text
   MapaLubak/app/google-services.json
   ```
4. In Firebase Console, enable **Authentication → Sign-in method → Email/Password**.
5. Enable **Cloud Firestore**, then open the **Rules** tab and publish:
   ```javascript
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /users/{userId} {
         allow read: if true; // Needed for username lookup during login & sign-up
         allow write: if request.auth != null && request.auth.uid == userId;
       }
       match /detections/{detectionId} {
         allow read, write: if request.auth != null;
       }
       match /rides/{rideId} {
         allow read, write: if request.auth != null;
       }
       match /shared_links/{token} {
         allow read: if true;
         allow write: if request.auth != null;
       }
     }
   }
   ```

> **No Map API Key Needed:** OSMDroid fetches OpenStreetMap and Esri Satellite tiles directly, so the map works out of the box once the app has internet access.

### 4. Build & Run

1. Open the `MapaLubak` folder in **Android Studio** and wait for Gradle Sync to finish.
2. Connect your Android phone with **USB Debugging** enabled (or select an emulator).
3. Click **Run** (`Shift + F10`), or build from the terminal:
   ```bash
   ./gradlew assembleDebug
   ```
4. Grant **Location**, **Bluetooth**, and **Notification** permissions when prompted.

---

## Using the App (With or Without Hardware)

- **Without the IoT hardware:** You can still create an account, track GPS rides, browse crowdsourced potholes on the map, receive proximity warnings near recorded hazards, and view ride reports.
- **With the ESP32 + MPU-6050 hardware node:**
  1. Power on the sensor node (advertising via BLE as `MapaLubak_Node`).
  2. Toggle **Sensor Node Status** on the Home screen to connect via BLE.
  3. Tap the center **Play** button on the navigation bar to begin recording your ride.

<details>
<summary><strong>BLE Protocol Reference (for DIY Hardware Builders)</strong></summary>

- **Device Name:** `MapaLubak_Node`
- **Service UUID:** `4fafc201-1fb5-459e-8fcc-c5c9c331914b`
- **Characteristic UUID (Notify):** `beb5483e-36e1-4688-b7f5-ea07361b26a8`
- **Expected UTF-8 Payloads:** `MODERATE_HIT` or `SEVERE_HIT`

</details>

---

## Current Status & Roadmap

MapaLubak was built as a functional competition prototype. Core features (Auth, BLE detection, Foreground GPS tracking, OSMDroid hazard map, proximity notifications, and Firestore sync) are working, while the following are planned for upcoming updates:

- [ ] Built-in phone accelerometer / demo mode for riders without the ESP32 node
- [ ] Reverse geocoding to resolve street names automatically on new detections
- [ ] Offline local caching (Room/SQLite) for cellular dead zones
- [ ] In-app BLE sensor calibration and device picker
- [ ] OSRM hazard-aware routing and LGU/DPWH reporting dashboard
- [ ] Shared-ride deep link viewer and link revocation

---

## Team

**Polytechnic University of the Philippines – San Pedro Campus (PUP-SPC)**  
*IT Skills Olympics UMak 2026 — Internet of Things (IoT) Representative*

- **Ibias, Carl Ivan J.**
- **Flordeliza, Tomas Josh B.**
- **Manzon, Mark Anthony D.**
- **Coach:** Timblaco, John Kenneth L.

---

## License

This project is open source under the **MIT License** — see the `LICENSE` file for details.
