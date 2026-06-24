# AeroTrack ✈️

An Android app that uses **augmented reality** to identify aircraft visible through your camera and overlay their live flight data in real time.

Point your phone at the sky — AeroTrack projects flight information directly onto the aircraft you see, with no map required.

---

## How It Works

AeroTrack uses a fully custom AR projection pipeline — no Google Maps SDK, no ARCore:

1. **Live ADS-B data** is fetched from the [airplanes.live](https://airplanes.live) public API (no API key required), returning all aircraft within a 50 nautical mile radius of your location.
2. **Device orientation** is read from the accelerometer + magnetometer via Android's `SensorManager`, producing a real-time 3×3 rotation matrix.
3. **3D world-space projection** (`ArProjectionEngine`) converts each aircraft's latitude, longitude, and altitude into a local ENU (East-North-Up) coordinate vector relative to the user.
4. **Camera-space transform** applies the rotation matrix to map world vectors into the camera's coordinate frame.
5. **Screen mapping** projects camera-space coordinates to 2D pixel positions using the camera's field of view. Aircraft outside the FOV get directional off-screen indicators (left, right, up, behind).

---

## Data & Refresh

- **API:** [airplanes.live v2](https://airplanes.live) — free, community-driven ADS-B aggregator. No account or API key required.
- **Refresh:** **Manual only.** Aircraft data is fetched once on location lock, and again each time the user taps the refresh button. There is no background polling or auto-refresh timer.
- **Mock mode:** A local mock aircraft data source is included for offline development and UI testing, togglable from the Developer Settings screen.

---

## Features

- **AR camera overlay** — aircraft labels rendered directly over the live camera feed
- **Off-screen directional indicators** — arrows showing where aircraft are when outside the camera's field of view
- **Aircraft detail view** — callsign, altitude, speed, heading, and distance
- **Radar screen** — 2D top-down radar showing nearby aircraft relative to your position
- **Aircraft list screen** — full list of all aircraft in range with sorting
- **Mock / offline mode** — built-in mock data source, no network needed
- **Developer settings** — toggle mock mode, sensor mode (real/mock/hybrid), and AR debug overlay

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| AR / Projection | Custom sensor-fusion engine (`ArProjectionEngine`) |
| Device orientation | Android `SensorManager` (accelerometer + magnetometer) |
| Networking | Retrofit 2 + OkHttp + Gson |
| Architecture | MVVM — ViewModel + Repository + StateFlow |
| Flight data | airplanes.live v2 ADS-B API |
| Camera | CameraX |
| Location | Google Play Services Location (GPS only) |

> **No Google Maps SDK. No ARCore.**

---

## Project Structure

```
app/src/main/java/com/aerotrack/app/
├── ar/
│   ├── engine/          # ArProjectionEngine — 3D geo → screen projection
│   ├── model/           # ScreenAircraft, DeviceOrientation, CameraFov, etc.
│   ├── sensor/          # OrientationSource interface, RealOrientationSource, MockOrientationSource
│   └── ui/              # AR overlay composables, debug panel
├── core/                # LocationProvider, CompassManager, GeoUtils
├── data/
│   ├── model/           # Aircraft, Destination, DeviceStateModel, DTOs
│   ├── remote/          # AplanesLiveApiService (Retrofit), RetrofitClient
│   ├── repository/      # AircraftRepository, DeviceStateRepository, RealDeviceStateRepository
│   ├── mock/            # MockAircraftSource, MockDeviceStateRepository
│   └── mapper/          # AplanesLiveMapper (DTO → domain)
├── ui/
│   ├── screen/          # HomeScreen, RadarScreen, AircraftListScreen, DebugScreen, DeveloperSettingsScreen
│   ├── components/      # AircraftDetailComponents
│   ├── navigation/      # AppNavHost
│   └── theme/           # Color, Type, Theme
├── viewmodel/           # AircraftViewModel, ArViewModel, DeveloperSettingsViewModel
├── AeroTrackApplication.kt
└── MainActivity.kt
```

---

## Setup

### Prerequisites
- Android Studio Hedgehog or later
- Android SDK 26+ (minSdk 26, targetSdk 34)
- Physical device recommended — AR requires real camera and motion sensors

### Run

1. Clone the repo:
   ```bash
   git clone https://github.com/AdityaSinghEz/AeroTrack.git
   ```

2. Open in Android Studio.

3. Create `secret.properties` in the project root (required by `build.gradle.kts` at build time):
   ```
   # Copy from secret.properties.example
   FLIGHTRADAR24_API_KEY=placeholder
   FLIGHTAWARE_API_KEY=placeholder
   ```
   These keys are not used by any active code path. The live data source (airplanes.live) requires no key.

4. Build and run on a physical Android device.

---

## Architecture

```
UI (Compose)
    └── ViewModel (AircraftViewModel / ArViewModel)
            ├── AircraftRepository → AplanesLiveApiService (Retrofit)
            │                     → MockAircraftSource (offline)
            └── DeviceStateRepository → LocationProvider (GPS)
                                      → CompassManager (sensors)

ArProjectionEngine (stateless, pure functions)
    ← aircraft positions  (from AircraftViewModel)
    ← device orientation  (from ArViewModel / OrientationSource)
    → ScreenAircraft list (screen x/y + frustum status)
```

The projection engine is fully decoupled from networking and lifecycle — it takes aircraft positions and a rotation matrix, and returns screen coordinates.

---

## License

MIT
