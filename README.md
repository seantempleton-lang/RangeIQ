# RangeIQ

RangeIQ is a focused Android Native MVP for real-world EV trip energy estimates. It is built with Kotlin, Jetpack Compose, Material 3, ViewModel + StateFlow, Room, and a small repository-backed offline data layer.

## What is included

- Home screen with Plan Trip and Vehicle Setup actions.
- Vehicle setup form with local Room persistence.
- Vehicle-specific everyday and towing consumption profiles, defaulting to 19 and 55 kWh/100 km.
- RangeIQ launcher icon resources for legacy and Android 8+ adaptive icons.
- Trip calculator with distance, elevation, speed, temperature, wind, and towing inputs.
- Charge-target planner that answers what percentage to charge to before leaving a charger.
- Trip workflow for selecting vehicle, entering current battery, using device current location, entering destination coordinates, and choosing everyday/towing mode.
- Deterministic first-pass range calculation engine in `domain/calculation`.
- Results card with energy required, consumption, arrival battery, status, suggested safe distance, and a plain-English explanation.
- Charge Target card with charge-to percent, charge needed, kWh to add, arrival reserve, and charging-band recommendation.
- Unit tests for the calculation engine.
- Sample Hyundai Ioniq 5 77.4 kWh profile inserted locally on first launch.

## How to run

1. Open this folder in Android Studio.
2. Optional: add a Google Maps Platform key to `local.properties`.
3. Let Gradle sync the project.
4. Select an Android emulator or connected device.
5. Run the `app` configuration.

```properties
GOOGLE_MAPS_API_KEY=your_key_here
```

The key should have the Geocoding API, Routes API, and Elevation API enabled. Keep `local.properties` out of source control.

From a terminal with a JDK and Android SDK available, you can also run:

```powershell
.\gradlew.bat test
.\gradlew.bat assembleDebug
```

## Launcher icon

The source launcher artwork is stored at `app/src/main/assets/branding/rangeiq_launcher_icon_source.png`. The generated Android launcher assets live in `app/src/main/res/mipmap-*` as density-specific `ic_launcher.png`, `ic_launcher_round.png`, and `ic_launcher_foreground.png` files. Android 8+ adaptive icon XML is in `app/src/main/res/mipmap-anydpi-v26`.

## Current model

The MVP uses a deterministic model:

- Current and destination locations accept addresses, place names, plus codes, or `lat,lng` coordinates when `GOOGLE_MAPS_API_KEY` is configured.
- The current location `Get` button reads the device's last known Android location after permission is granted.
- Distance comes from Google Routes API drive routing.
- Elevation gain/loss and elevation difference are sampled along the route polyline using Google Elevation API, which matches the Google Maps/Elevation service lineage used by the original Flattest Route setup.
- Base energy is distance multiplied by the selected vehicle usage profile: everyday kWh/100 km or towing kWh/100 km.
- Speed adjusts around 90 km/h, clamped from 0.85x to 1.35x.
- Elevation adds gravitational climb energy using 2200 kg solo or 3200 kg towing, with 0.78 drivetrain efficiency.
- Temperature adds simple cold/hot penalties.
- Headwind adds 0.3% per km/h, capped at 1.25x.
- Arrival battery is calculated from total energy divided by battery capacity.
- Charge target is calculated from estimated trip energy plus the selected arrival reserve.

## Charging buffer logic

RangeIQ stores default trip-planning preferences on the vehicle profile:

- Arrival reserve buffer, default 10%.
- Preferred fast-charge window, default 20-80%.
- Current battery at charger, default 20%.

For each trip, the app calculates:

```text
requiredBatteryPercentForTrip = estimatedTripEnergyKwh / batteryCapacityKwh * 100
requiredChargeToPercent = requiredBatteryPercentForTrip + arrivalReservePercent
chargeNeededPercent = requiredChargeToPercent - currentBatteryPercent
chargeNeededKwh = batteryCapacityKwh * chargeNeededPercent / 100
```

The charge target is classified as optimal when it stays within the configured fast-charge max, extended from that threshold to 90%, long from 90-100%, and impossible above 100% without another stop.

This version deliberately does not include maps, charger search, OBD data, cloud sync, accounts, or weather APIs. The package structure leaves room for those later through dedicated data sources, repositories, and domain services.
