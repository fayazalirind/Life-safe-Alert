# Life Saving Alert

An Android emergency preparedness app built with Kotlin, Jetpack Compose, and Material 3. It includes live earthquake and weather information, offline survival guides, emergency dialing and message sharing, and English, Sindhi, and Urdu interfaces.

## Build

Requirements: JDK 17, Android SDK Platform 35, and Gradle 8.9.

```sh
gradle assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Features

- Live earthquake feed from USGS and current weather from Open-Meteo (Karachi coordinates); offline preparedness guidance appears if the network sources are unavailable.
- Offline guides for earthquakes, floods, cyclones, fires, heatwaves, and tsunamis, plus an emergency-kit checklist.
- SOS dialer shortcuts for 112, 911, 1122, and 999, plus a user-initiated share message.
- English, Sindhi, and Urdu localization.

## Automated builds and release

GitHub Actions builds the debug APK on pushes to `main` and on manual runs. The APK is available as the `app-debug` workflow artifact and is attached to the `v1.0.0` GitHub Release.

Live alerts need internet access. Weather alerts currently use fixed Karachi coordinates; emergency numbers and availability vary by location. This app does not replace official warnings or emergency services.
