# Build and source audit — 2026-12-05

## Baseline reviewed

Source archive: `modern-audio-player-fixed-gradle-repositories.zip` (71,385 bytes), recovered from the project conversation Library. The prior GitHub Actions run `e7146f5` failed during root Gradle Kotlin DSL configuration, before Kotlin compilation.

The captured log reported:

- `Unresolved reference: foreachDependency` in root `build.gradle.kts`.
- Type inference failure on the same invalid dependency-resolution block.
- Invalid `tasks.register("clean", Delete)` registration.

## Changes made in this checkpoint

- Removed the unnecessary root dependency-resolution hook and invalid custom `clean` task.
- Added the Kotlin KAPT plugin required by the existing `kapt(...)` dependencies.
- Removed references to absent debug/release keystore files from the debug build path; Gradle's normal debug signing is used.
- Added environment-driven release signing configuration.
- Updated Java/Kotlin bytecode targets to 17, matching AGP 8.2/JDK 17.
- Corrected Media3 datasource imports and the playback-speed API usage.
- Corrected the Media3 player discontinuity callback signature and enabled ExoPlayer audio-focus handling.
- Replaced the legacy framework MediaSession service implementation with a Media3 `MediaSessionService`.
- Fixed DataStore delegate/key imports, the broken Now Playing screen structure, navigation imports, Compose switch/card usage, and several UI layout issues.
- Made visualizer/audio-effect initialization tolerate devices where Android audio effects are unavailable or permission-restricted.
- Fixed the Room playlist-track query to return a complete `TrackEntity` row.
- Fixed lyrics API callback wiring, invalid `const` declarations, HTTP request-property calls, and LRC fractional timestamp parsing.
- Fixed malformed vector XML and added the missing widget album-art vector.
- Repaired the existing unit-test Flow setup and multiple-timestamp lyric expectation.
- Added standalone debug and release GitHub Actions workflows for a project-root checkout.

## Validation performed in this environment

- All XML files parse successfully after corrections.
- Resource references were scanned; the missing widget drawable was added.
- The LRC parser was reviewed and its time conversion corrected.
- The archive structure and Gradle configuration were inspected.

## Validation not performed

A complete Gradle/Android build was **not run in this environment**: Gradle and the Android SDK are not installed here. Therefore this archive is a build-fix candidate, not a confirmed successful APK build. The next required gate is the GitHub Actions `assembleDebug` run; its first compiler output must be reviewed before feature work continues.

## Known product gaps (not represented as completed)

- MediaStore scanning, permission request flow, and incremental library synchronization.
- Complete navigation and working controls for every screen.
- Persistent playlist creation/editing and queue management.
- Accurate progress polling and current-media metadata transitions.
- Sleep timer countdown persistence and fade-out cancellation handling.
- Widget content refresh and reliable service/controller routing.
- Real synchronized lyric provider integration; Genius token/configuration and provider licensing need decisions.
- Runtime audio-effect permission/capability handling and effect lifecycle management.
- Device/API compatibility, battery, performance, and physical-device regression testing.
- Signed release APK validation with the user's own signing secrets.
