# Design

## Architecture

SplitAudio is a single-module Kotlin + Jetpack Compose Android app with a **zero-Android-dependency** pure-Kotlin engine layer (`engine/`) so rule logic, device classification, command building, semver comparison, and PCM metering stay fast and JVM unit-testable.

```text
app/src/main/java/com/karuhundeveloper/splitaudio/
├── SplitAudioApp.kt                Restores saved rules & preferences, creates channels
├── MainActivity.kt                 Edge-to-edge, runtime permissions, MediaProjection hand-off
├── engine/                         PURE KOTLIN (ZERO Android imports, JVM tested)
│   ├── AudioModels.kt              OutputTarget, InputTarget, AppRule, CapabilityReport
│   ├── AudioDeviceClassifier.kt    Maps Android AudioDeviceInfo.TYPE_* integers to kinds
│   ├── RuleEngine.kt               Music/social/call categorization, summary, honest warnings
│   ├── AdbCommandBuilder.kt        Validated appops commands (rejects unsafe package tokens)
│   ├── SemverComparator.kt         Semantic version comparator for GitHub releases
│   └── PcmMeter.kt                 Real RMS and dBFS computation from PCM-16 mono samples
├── core/
│   ├── RuntimeState.kt             Process-global StateFlow shared by UI, services, tile
│   ├── Prefs.kt                    SharedPreferences persistence (never stores logs)
│   ├── SessionLog.kt               Memory-only ring buffer (max 500 entries)
│   └── AppInventory.kt             Installed app scanner with real icons & category tags
├── audio/
│   ├── AudioDeviceMonitor.kt       Live AudioDeviceCallback + communication/SCO routing
│   ├── MicTester.kt                AudioRecord + setPreferredDevice + optional loopback
│   └── PlaybackMonitor.kt          AudioPlaybackCallback (API 26+) session counter
├── privilege/
│   ├── PrivilegeDetector.kt        Probes Root, Shizuku, and MODIFY_AUDIO_ROUTING honestly
│   └── FocusGuardApplier.kt        Executes & verifies TAKE_AUDIO_FOCUS ignore/default
├── service/
│   ├── SplitAudioService.kt        connectedDevice|mediaPlayback foreground service
│   ├── CaptureRerouteService.kt    Separate mediaProjection FGS for Beta capture reroute
│   └── SplitAudioTileService.kt    Quick Settings tile synced with RuntimeState
├── update/
│   └── Updater.kt                  GitHub Releases check, SHA-256 download, FileProvider install
├── ui/
│   ├── SplitAudioRoot.kt           Navigation shell, lifecycle startup checks, snackbars
│   ├── HomeScreen.kt               Hero, dual action cards, input segmented pill, status card
│   ├── AppsScreen.kt               Searchable/filterable per-app rules & ADB/Shizuku banner
│   ├── DevicesScreen.kt            Live outputs/inputs, Mic Tester, Beta capture card
│   ├── LogsScreen.kt               Filterable memory-only session event log
│   ├── Sheets.kt                   Menu, Capabilities, ADB Commands, App Updates sheets
│   ├── Components.kt               SplitAudioMark, InputSegmentedPill, RmsMeterBar, StatusTag
│   └── theme/Theme.kt              Studio Cobalt Light & Dark palettes, tabular numerals
└── util/
    ├── Notifications.kt            IMPORTANCE_LOW status & capture channels
    └── Formatters.kt               Bytes, dBFS, sample rates, timestamps
```

## Visual identity

Design Read: *utility audio-routing control panel for Android listeners using Bluetooth speakers and social media apps, in a Braun / Leica-inspired matte monochrome studio hardware style, dial **ENERGY 2 / RHYTHM 2 / MOTION 1**.*

Distinct from sibling apps:
- `CameraTransfer`: Signal Vermilion (`#D1431B`)
- `TeddyGuard`: Warm Orange (`#ED6A1E`)
- `ToneDrop`: Acoustic Teal
- **SplitAudio**: **Matte Monochrome + Signal Crimson** (`#C81E1E` light, `#FF5A52` dark) on stone paper (`#F3F3F1`) and deep carbon (`#0B0B0C`).

### Palette tokens

| Token | Light | Dark | Purpose |
| --- | --- | --- | --- |
| `background` | `#F3F3F1` | `#0B0B0C` | Neutral matte ground plane |
| `surface` | `#FFFFFF` | `#141416` | Cards and bottom sheets |
| `surfaceMuted` | `#E6E6E2` | `#1E1E22` | Segmented tracks and command blocks |
| `text` | `#121214` | `#F5F5F4` | Primary readable text |
| `muted` | `#57575C` | `#9B9BA3` | Secondary labels (WCAG AA contrast) |
| `accent` | `#C81E1E` | `#FF5A52` | Restrained ON-AIR / active state accent |
| `onAccent` | `#FFFFFF` | `#180807` | High-contrast text on accent fill |
| `success` | `#166534` | `#3CCB88` | Verified active / available state |
| `warningText` | `#784A00` | `#F2C16E` | OS limitation and pending notices |
| `error` | `#B91C1C` | `#FF6B63` | Real failures and stop action |

### Icon & identity motif

`SplitAudioMark` depicts a matte graphite studio mixer tile with two bold vertical fader tracks: a high **Signal Crimson** fader on the left (Music / Bluetooth) and a low matte white fader on the right (Social / Speaker), each with a crisp detent line.

### Design decisions (one-line reasons)

- **Why Matte Monochrome + Signal Crimson:** Gives SplitAudio a calm, unmistakable audio-hardware character (like a physical REC/ON-AIR switch) with zero generic AI blue.
- **Why system sans-serif with `tnum`:** Keeps device readouts, dBFS meters, and counters aligned with zero decorative monospace bloat.
- **Why dual primary cards + calm bottom card:** Preserves the clean muscle memory from `CameraTransfer` while elevating live Focus Guard state and connected devices as the clear focal point.
- **Why collapsed Beta mirror section:** Keeps the `Audio Patchbay` screen focused on real mic testing and connected hardware while leaving `AudioPlaybackCapture` accessible for users who want to experiment.
- **Why no endless pulsing dots or loops (MOTION 1):** Audio utilities should stay calm during playback; motion is limited to spring thumb slides and color state changes.
- **Why separate `CaptureRerouteService`:** Keeps the always-on guard service free of `mediaProjection` type requirements on Android 14+ so toggling Focus Guard never triggers projection prompts.
