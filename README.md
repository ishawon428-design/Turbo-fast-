# Ultra Charge Pro

Rootless native Android charging telemetry and battery monitoring application built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Android BatteryManager API**, **Foreground Service**, **Room Database**, and **Android Notifications**.

## Primary Target Compatibility
- **Target Device:** Huawei P30 Pro (VOG-L29 / L09 / L04, Kirin 980)
- **OS:** Android 10 / EMUI (supported range: API 24 – API 37)
- **Root Access:** Not required (100% rootless)

## Architecture
- `com.example.monitor` — `BatteryMonitorRepository`: real `ACTION_BATTERY_CHANGED` + `BatteryManager` polling with transparent OEM µA/mA unit normalization. Zero fake readings (`N/A` when unavailable).
- `com.example.analytics` — `ChargingAnalyticsEngine`: ETA calculation, dual-cell voltage signature analysis, battery health estimates with accuracy labels, drain rate analytics, and Feature Classification Matrix.
- `com.example.optimization` — `OptimizationController`: safe, permitted controls (Battery Saver shortcut, brightness preview/system write, screen timeout, connectivity panels, power usage settings).
- `com.example.data.db` — Room Database (`UltraChargeDatabase`, `BatteryDao`, `ChargingSessionEntity`, `BatterySampleEntity`, `BatteryHistoryRepository`).
- `com.example.data.prefs` — `ChargePreferencesRepository` backed by `SharedPreferences`.
- `com.example.notification` & `com.example.service` — `NotificationHelper` & `BatteryMonitorService` (`specialUse` ForegroundService for live telemetry, session logging, full/target charge alarms, and thermal alerts).
- `com.example.ui` — True AMOLED dark Material 3 screens (`DashboardScreen`, `OptimizeScreen`, `DualCellLabScreen`, `HealthCenterScreen`, `AlertsAndMatrixScreen`).

## Safety Guarantees
- Never fakes sensor values or fast-charging speeds.
- Never attempts to boost hardware-supported wattage or alter charging voltage.
- Never bypasses thermal protection or pretends to control physical battery cells.

## Build & Installation
```bash
# Build debug APK
./gradlew :app:assembleDebug

# Run local JVM unit tests
./gradlew :app:testDebugUnitTest
```

Output APK location: `app/build/outputs/apk/debug/app-debug.apk`.

### Huawei EMUI / Android 10 Background Tip
Open **Settings → Battery → App Launch → Ultra Charge Pro**, disable automatic management, and enable **Auto-launch**, **Secondary launch**, and **Run in background** so EMUI PowerGenie does not terminate live thermal and full-charge alerts.
