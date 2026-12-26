# Changelog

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
