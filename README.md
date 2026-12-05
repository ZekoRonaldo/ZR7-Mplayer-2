# Modern Audio Player (Android)

Kotlin + Jetpack Compose music-player project using AndroidX Media3, Room, DataStore, Hilt, and Android audio effects.

## Build

Requirements: JDK 17, Android SDK Platform 34, Android Build Tools compatible with AGP 8.2.0, and Gradle 8.2.

```bash
gradle --no-daemon assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/`.

## Current implementation status

This repository is an early development baseline, not yet a feature-complete release. The current source includes initial playback, a Media3 media-session service, Compose screens, Room entities/repositories, DataStore settings, initial audio-effect wrappers, lyrics parsing/API scaffolding, and a basic widget.

Important unfinished work includes MediaStore library scanning and runtime permission flow, full navigation and playlist persistence UI, proper seek-position updates, sleep-timer countdown state, notification/widget metadata refresh, per-device audio-effect capability UX, lyrics provider configuration/licensing, and end-to-end testing on physical Android devices.

See `docs/BUILD_AUDIT.md` and `docs/IMPLEMENTATION_ROADMAP.md` before extending the project.
