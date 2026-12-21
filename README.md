# Life Saving Alert 2.0.0

An Android emergency preparedness app built with Kotlin, Jetpack Compose, and Material 3. It includes live earthquake and weather information, offline survival guides, emergency dialing and message sharing, and English, Sindhi, and Urdu interfaces.

## Build

Requirements: JDK 17 and Android SDK Platform 35.

```sh
./gradlew assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Features

- Global M2.5+ (or configured threshold) earthquakes from USGS; Open-Meteo weather and air quality for the selected world region.
- Weather-derived flood, storm, heat, cold, and air-quality advisories, clearly distinguished from official warnings.
- Offline guides for earthquakes, floods, cyclones, wildfires, tsunamis, heatwaves, landslides, and air/health events, plus an interactive emergency-kit checklist.
- SOS dialer shortcuts for 112, 1122/15, 911, 999, 108, and 000, personal contacts, and permission-based location sharing.
- English, Sindhi, and Urdu localization.

## Automated builds

GitHub Actions builds the debug APK on pushes to `main` and on manual runs. Dispatching the workflow with a release tag (default `v2.0.0`) publishes the APK to that GitHub Release as well as a workflow artifact.

Live alerts need internet access. The Global weather selection is a representative point, not a worldwide aggregate. Weather advisories are generated from threshold measurements and are not official warnings. Emergency numbers and availability vary by location. This app does not replace official warnings or emergency services.
