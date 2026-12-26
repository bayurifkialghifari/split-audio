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

Design Read: *utility audio-routing control panel for Android listeners using Bluetooth speakers and social media apps, in a matte Studio Patchbay style, dial **ENERGY 2 / RHYTHM 2 / MOTION 1**.*

Distinct from sibling apps:
- `CameraTransfer`: Signal Vermilion (`#D1431B`)
- `TeddyGuard`: Warm Orange (`#ED6A1E`)
- `ToneDrop`: Acoustic Teal
- **SplitAudio**: **Studio Cobalt** (`#1B4FD8` light, `#5A8BFF` dark) on cool matte slate paper (`#F4F5F7`) and deep slate carbon (`#0B0D11`).

### Palette tokens

| Token | Light | Dark | Purpose |
| --- | --- | --- | --- |
| `background` | `#F4F5F7` | `#0B0D11` | Neutral ground plane |
| `surface` | `#FFFFFF` | `#14171E` | Cards and bottom sheets |
| `surfaceMuted` | `#E8EAEF` | `#1E222C` | Segmented tracks and command blocks |
| `text` | `#111318` | `#F2F4F8` | Primary readable text |
| `muted` | `#5A606D` | `#9AA2B1` | Secondary labels (WCAG AA contrast) |
| `accent` | `#1B4FD8` | `#5A8BFF` | Primary interactive accent |
| `onAccent` | `#FFFFFF` | `#07122B` | High-contrast text on accent fill |
| `success` | `#127347` | `#3CCB88` | Verified active / available state |
| `warningText` | `#7A4800` | `#F5BE69` | OS limitation and pending notices |
| `error` | `#B42318` | `#F97066` | Real failures and stop action |

### Icon & identity motif

`SplitAudioMark` depicts a rounded matte Studio Cobalt hardware tile with one incoming white bus stem splitting through a central obsidian junction node into two parallel rails: upper crisp white rail (Bluetooth/Music) and lower obsidian rail (Phone Speaker/Social).

### Design decisions (one-line reasons)

- **Why Studio Cobalt:** Evokes studio audio patchbays and cleanly separates SplitAudio from sibling Karuhun Developer apps without using generic purple-neon gradients.
- **Why system sans-serif with `tnum`:** Keeps device readouts, dBFS meters, and counters aligned with zero decorative monospace bloat.
- **Why dual primary cards + calm bottom card:** Preserves the clean muscle memory from `CameraTransfer` while elevating live Focus Guard state and connected devices as the clear focal point.
- **Why no endless pulsing dots or loops (MOTION 1):** Audio utilities should stay calm during playback; motion is limited to spring thumb slides and color state changes.
- **Why separate `CaptureRerouteService`:** Keeps the always-on guard service free of `mediaProjection` type requirements on Android 14+ so toggling Focus Guard never triggers projection prompts.
