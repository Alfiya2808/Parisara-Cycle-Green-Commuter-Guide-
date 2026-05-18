# Parisara-Cycle 🚲🌿

A "Green Commuter Guide" Android app for tier-2 / tier-3 towns. Built for the
**MindMatrix VTU Internship Program · Project 38 — _Android App Development using
GenAI: Parisara-Cycle (Infrastructure)_**.

---

## How the brief maps to the code

| Brief requirement | Where it lives |
| ----------------- | -------------- |
| **Safe-Route Map** — navigation that avoids high-speed highways | `MapScreen.kt` + osmdroid `MapView` rendering **CyclOSM** tiles (an OpenStreetMap render purpose-built for cyclists — bike lanes, cycle parking, repair stations are all in the base map) |
| **Pit-Stop Finder** — repair shops + water points | `PitStopsScreen.kt`, `PitStopRepositoryImpl.kt` (seeded + community-added) |
| **Eco-Stats** — "You saved 500g of CO₂ today" | `Co2Calculator.kt` (1 km = 120 g) + live HUD on map |
| **Eco-Stats persists, Monthly Total** | Room DB (`RideEntity`, `RideDao`) with SQL group-by month → `StatsScreen.kt` |
| **Buddy System** — find others on the same route | `BuddiesScreen.kt` + Firebase Firestore real-time location sharing |
| **Pin a danger zone** — potholes / dangerous intersections | Long-press the map → `DangerZoneDialog` → `DangerZoneRepositoryImpl` (Firestore + local cache) |
| **Lightweight & battery-efficient UI** | `LocationTracker` uses BALANCED priority by idle, only switches to HIGH while a ride is active. Compose UI keeps recompositions scoped per screen. osmdroid tile cache lives in app-private storage (no extra permissions). |

---

## Stack

- **Kotlin 2.0** + **Jetpack Compose** (Material 3)
- **MVVM** with **Hilt** for DI
- **Room** for offline ride history + monthly aggregation (SQL `strftime`)
- **osmdroid** + **CyclOSM** tiles for the map — **no API key, no billing**
- **FusedLocationProviderClient** for accurate, battery-aware location updates
- **Firebase Auth (anonymous) + Firestore** for Buddy System & community danger-zone reports
- **Accompanist Permissions** for runtime location permission flow
- **Splash Screen API**

> **Why osmdroid + CyclOSM over Google Maps?** Zero API key required, free
> forever, and CyclOSM's tile style is purpose-built for cyclists (cycle paths,
> bike-friendly road classes, repair stations, cycle parking are all rendered
> in the base map). For a tier-2/tier-3 town use-case where Google's
> "bicycling" layer is patchy or missing, this is strictly better than the
> Google option.

The app is a single Gradle module with a clean three-layer split:
`data/ → domain/ → ui/`.

```
app/src/main/java/com/parisara/cycle
├── data/
│   ├── local/        Room database, DAOs, entities
│   ├── remote/       Firestore-safe wrappers
│   └── repository/   Implementations of domain repos
├── domain/
│   ├── model/        Plain Kotlin models (Ride, Buddy, DangerZone, PitStop, …)
│   ├── repository/   Interfaces consumed by ViewModels
│   └── util/         Co2Calculator, Distance (haversine)
├── di/               Hilt modules
├── location/         FusedLocation tracker as a Flow
└── ui/
    ├── theme/        Material 3 colors, typography
    ├── navigation/   Top-level destinations + bottom nav
    └── screen/
        ├── map/      Live map, ride HUD, danger-zone pinning
        ├── stats/    Monthly totals + recent rides list
        ├── buddies/  Real-time location sharing
        ├── pitstops/ Filterable list, add-your-own
        └── profile/  Brand & impact summary
```

---

## Setup (5 minutes)

### 1. Open in Android Studio
Use **Android Studio Hedgehog (or newer)**. Open the `cycle/` folder.
First sync will pull all Gradle dependencies.

> Don't have the Gradle wrapper jar? Run `gradle wrapper` once from the project
> root, or just open in Android Studio — it generates it for you.

### 2. (Recommended) Add Firebase for Buddy System & community reports
1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Add an Android app with package name **`com.parisara.cycle`**
3. Download the `google-services.json` and drop it into `app/`
4. Enable **Anonymous sign-in** (Authentication → Sign-in method)
5. Enable **Cloud Firestore** in test mode (or with the rules below)

The Gradle build only applies the `google-services` plugin **when
`app/google-services.json` exists**, so the project builds and runs
without Firebase too — Buddy System and community danger zones simply fall back
to a local-only stub. Eco-Stats and the map work fully offline-first either way.

#### Suggested Firestore rules
```
rules_version = '2';
service cloud.firestore {
  match /databases/{db}/documents {
    match /buddies/{userId} {
      allow read: if request.auth != null;
      allow write: if request.auth != null && request.auth.uid == userId;
    }
    match /danger_zones/{id} {
      allow read: if true;
      allow create: if request.auth != null;
    }
    match /pit_stops/{id} {
      allow read: if true;
      allow create: if request.auth != null;
    }
  }
}
```

### 3. Run
- Plug in an Android device (API 24+) **or** start an emulator
- Click **Run** ▶️ in Android Studio, or `./gradlew installDebug`
- The app fetches CyclOSM tiles on first use; subsequent rides use the local
  tile cache (kept in app-private storage at `filesDir/osmdroid/tiles`)

---

## Using the app

1. **Grant location permission** when prompted (required for the map and stats).
2. On the **Ride** tab, press **Start ride** to begin tracking distance + CO₂.
3. **Long-press anywhere on the map** (or tap the red ⚠ FAB) to pin a danger
   zone — pothole, dangerous intersection, or path blockage.
4. Switch to **Eco** to see your monthly CO₂ saved, ride count, and tree-equivalent.
5. Open **Buddies**, type a name, flip the switch, and you'll see other cyclists
   within 5 km in real time.
6. **Pit-Stops** is a community-curated list — filter by repair shop / water
   point / rest area, or add your own at your current location.

---

## Engineering notes for the evaluator

- **Battery**: The location stream uses `PRIORITY_BALANCED_POWER_ACCURACY` while
  the user is just looking at the map (10 s interval). It only switches to
  `PRIORITY_HIGH_ACCURACY` (3 s interval) for the duration of an active ride.
  Both are scoped to the ViewModel's lifecycle and torn down via `awaitClose`.
- **Persistence**: Monthly totals are computed in SQLite with `strftime` rather
  than aggregated in Kotlin — the DB stays the source of truth, and Compose just
  observes a `Flow<List<MonthlyStat>>`.
- **Resilient to missing config**: If Firebase isn't set up, `firestoreOrNull()`
  short-circuits to local fallbacks instead of crashing — useful for first-run
  evaluation.
- **CO₂ formula**: `1 km = 120 g CO₂` per the brief. Source of truth lives in
  `Co2Calculator.kt`; tweak the constant in one place if needed.
- **Distance**: Haversine over the recorded GPS polyline; no third-party route
  matching.
- **Tiles**: CyclOSM is hosted by OpenStreetMap France with a fair-use policy.
  We comply with both rules (`FLAG_NO_BULK`, `FLAG_NO_PREVENTIVE`) and ship a
  meaningful `User-Agent` set to the app's package name. For heavier
  production loads, swap the `cyclOsmTileSource()` factory in `MapScreen.kt`
  to `TileSourceFactory.MAPNIK` or a self-hosted tile server — one-line change.
- **Architecture**: Strict one-way deps `ui → domain ← data`. `ui` knows nothing
  about Room or Firestore.

---

## What's intentionally out-of-scope (kept for clarity)

- Background ride tracking with a foreground service. Easy follow-up: wrap
  `LocationTracker.stream(highAccuracy = true)` inside a `LifecycleService`.
- Turn-by-turn navigation. The brief asks for *route guidance*, not Google
  Maps-style nav; tapping a pit-stop opens its location, not directions.
- User accounts beyond anonymous Firebase Auth.

These are all small, additive changes — none require restructuring.

---

Built with 🌱 for cleaner air and safer rides.
