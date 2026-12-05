# Implementation roadmap

## Gate 0 — Establish a reproducible build

1. Run the repository's debug workflow.
2. Fix all Kotlin, resource, KAPT, and manifest errors from the actual compiler log.
3. Run unit tests.
4. Install the debug APK on a physical Android device.

## Gate 1 — Real local music library

1. Add version-aware `READ_MEDIA_AUDIO` / legacy storage permission requests.
2. Implement MediaStore queries with content URIs and metadata extraction.
3. Add incremental rescan and missing-file handling.
4. Connect the Library screen's scan action to the scanner.

## Gate 2 — Playback lifecycle

1. Route UI commands through a MediaController.
2. Keep the ExoPlayer instance owned by `MediaSessionService` rather than a UI-created singleton.
3. Synchronize queue/current item/metadata across UI, notification, lock screen, Bluetooth, and widgets.
4. Implement periodic playback position updates and interruption handling.

## Gate 3 — Playlists and user data

1. Implement playlist CRUD and ordered track membership.
2. Add favorites, history, queue persistence, and backup/restore.
3. Add robust Room migrations and database tests.

## Gate 4 — Audio and lyrics

1. Probe available audio effects and expose only supported controls.
2. Add preset persistence and device/output-route behavior.
3. Keep visualizer optional and lifecycle-bound.
4. Add local LRC/embedded lyrics first; integrate an external provider only after API, rights, and credential decisions.

## Gate 5 — UX and release

1. Complete navigation, themes, accessibility, responsive layouts, and widget refresh.
2. Add sleep timer state flow, fade envelopes, and cancellation tests.
3. Add instrumented playback tests across Android versions and OEM devices.
4. Verify battery, memory, and long-duration playback.
5. Configure release signing secrets and produce a signed APK/AAB.
