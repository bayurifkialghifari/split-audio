# Product Requirements Document

## SplitAudio

SplitAudio is a small, honest Android audio routing and focus-lock control app built with Kotlin and Jetpack Compose. It helps users keep music playing smoothly on Bluetooth speakers while browsing social media apps, pick and test their preferred microphone input (`Phone Mic`, `Headset`, `Bluetooth`), inspect real connected audio devices, and check for app updates from GitHub Releases.

- **Package:** `com.karuhundeveloper.splitaudio`
- **Minimum Android:** 8.0 (API 26)
- **License:** GPL-3.0
- **Status:** v0.1.0

## Problem

When listening to music on a Bluetooth speaker, opening short-video apps (Facebook Reels, Instagram, TikTok, browsers) frequently requests `AUDIOFOCUS_GAIN` and pauses or ducks the music stream. On top of that, Android makes it hard to inspect active output/input routes or test which microphone (`Phone`, `Wired Headset`, `USB`, `Bluetooth SCO`) is actually picking up audio.

## Goals

1. Prevent social media apps from stealing audio focus and pausing music (`TAKE_AUDIO_FOCUS ignore` via Shizuku, Root, or one-time ADB commands).
2. Provide a clean background foreground service and Quick Settings tile to keep monitoring audio devices and active playback sessions.
3. Expose real connected output sinks and input microphones with a live `AudioRecord` RMS/dBFS microphone tester (`setPreferredDevice`).
4. Offer an opt-in Beta `AudioPlaybackCapture` reroute mode for eligible `USAGE_MEDIA` apps.
5. Ship an honest device capability readout so users know exactly what works on non-root Android versus Shizuku or Root.
6. Support self-updating from public GitHub Releases (`bayurifkialghifari/split-audio`).

## Non-goals

- Claiming silent OS-level per-app output separation on non-root Android 12 (`MODIFY_AUDIO_ROUTING` is restricted to system/root privileges).
- Forcing another app's microphone input on non-root Android.
- Accounts, analytics, crash telemetry, or remote servers.

## Functional requirements

- **Home control panel:** Shows real active output device, live Focus Guard service toggle, Device & Mic summary card, 4-option preferred mic input segmented pill, and per-app rules summary card with current privilege mode.
- **Per-app rules (`Apps`):** Lists installed apps with real icons, live search filtering, category filters (`All`, `Music`, `Social`, `Locked`, `Reroute`), `Block focus steal` switch, target output preset selector, and Beta capture inclusion toggle.
- **Privilege bridge:** Detects Standard, Shizuku, and Root modes. Generates safe, injection-checked `adb shell appops` scripts in Standard mode and applies/verifies directly when Shizuku or Root is available.
- **Audio patchbay (`Devices`):** Displays real outputs/inputs via `AudioDeviceCallback`, live mic input tester using `AudioRecord` + `PcmMeter` dBFS bar + optional speaker monitor loopback, and opt-in Beta `AudioPlaybackCapture` reroute service.
- **Session log (`Logs`):** Memory-only ring buffer (max 500 entries) with category filters and clear action.
- **Quick Settings tile:** Toggles the background guard service from the notification shade.
- **Auto-updater:** Queries `https://api.github.com/repos/bayurifkialghifari/split-audio/releases`, checks semver, downloads APK with progress and SHA-256 verification, and launches the system installer via `FileProvider`.
- **Localization and theme:** Full English (`values`) and Indonesian (`values-in`) strings; automatic Light and Dark themes.

## Honest OS capability matrix

| Capability | Standard (no root/ADB) | ADB / Shizuku (no root) | Root (`su`) |
| --- | --- | --- | --- |
| Live output & input device list | Yes | Yes | Yes |
| Mic input selector & dBFS tester | Yes | Yes | Yes |
| Background guard service + QS tile | Yes | Yes | Yes |
| Per-app `TAKE_AUDIO_FOCUS` lock | Copyable ADB script | Automatic / verified | Automatic / verified |
| `AudioPlaybackCapture` mirror (Beta) | Eligible apps only, original not muted | Eligible apps only, original not muted | Eligible apps only |
| Silent OS-level `MODIFY_AUDIO_ROUTING` | No | No (Android 12 shell lacks permission) | Possible via system policy hooks |

## Release plan

- `v0.1.0`: Initial public release with Focus Guard service, Quick Settings tile, Audio Patchbay, Mic Input Tester, Beta `AudioPlaybackCapture` reroute, Shizuku/ADB integration, in-app GitHub updater, English and Indonesian localization.
