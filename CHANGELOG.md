# Changelog

## v0.1.3

- Clarified focus-lock status in Standard mode (`Selected (cannot verify without Shizuku)`) instead of showing a misleading `Pending ADB / Shizuku` label after running ADB commands externally.
- Automatically verifies `TAKE_AUDIO_FOCUS` status for locked apps when Shizuku or Root is active.

## v0.1.2

- Added direct official **Shizuku** download buttons (**Google Play Store** and **GitHub Releases APK**) inside both `Apply Focus Lock` and `Device Capabilities` sheets, plus links in `README.md`.

## v0.1.1

- Redesigned visual identity to Matte Monochrome + Signal Crimson (replacing Studio Cobalt).
- Replaced launcher icon, top-bar brand mark, monochrome icon, and Quick Settings tile icon with Dual Mixer Faders.
- Collapsed experimental `AudioPlaybackCapture` mirror/reroute (Beta) inside `Devices` with clearer non-root limitations copy.
- Toned down secondary chrome accents so Signal Crimson highlights active hardware states cleanly.
- Requests audio, Bluetooth, and notification permissions together on first launch.
- Added one-tap **Lock social apps** shortcut in `Apps` and direct **Shizuku** / **Developer options** buttons in the Focus Lock sheet.

## v0.1.0

- Initial public release of SplitAudio (`com.karuhundeveloper.splitaudio`).
- Background Focus Guard foreground service and Quick Settings tile.
- Per-app `TAKE_AUDIO_FOCUS` lock manager with live search, category filtering, Shizuku/Root execution, and safe copyable ADB commands for non-root Standard mode.
- Audio Patchbay showing live output sinks and input microphones via `AudioDeviceCallback`.
- Preferred microphone input selector (`Auto`, `Phone mic`, `Headset`, `Bluetooth`) and live `AudioRecord` RMS/dBFS tester with optional speaker monitor loopback.
- Opt-in Beta `AudioPlaybackCapture` reroute service (`MediaProjection`) with honest non-root limitations.
- Device Capabilities diagnostics sheet (Android API, privilege mode, `TAKE_AUDIO_FOCUS` status, `MODIFY_AUDIO_ROUTING` status, MIUI battery optimization shortcut).
- Memory-only Session Log with category filters.
- In-app GitHub Releases auto-updater with download progress, SHA-256 verification, and `FileProvider` install hand-off.
- English and Indonesian localization with Light and Dark Studio Cobalt themes.
