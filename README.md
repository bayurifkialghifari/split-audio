# SplitAudio

A small, honest Android app for keeping music playing smoothly on Bluetooth speakers while social media apps run, picking your preferred microphone input, inspecting real audio devices, and testing opt-in audio capture rerouting.

Built with Kotlin and Jetpack Compose (`com.karuhundeveloper.splitaudio`, GPL-3.0).

## Screenshots

Screenshots captured directly from a POCO X3 NFC (`M2007J20CG`, Android 12, MIUI 14).

| Home (Light) | Home (Dark) | Apps Rules | Audio Patchbay |
| :---: | :---: | :---: | :---: |
| ![Home Light](docs/screenshots/home_light.png) | ![Home Dark](docs/screenshots/home_dark.png) | ![Apps Rules](docs/screenshots/apps.png) | ![Audio Patchbay](docs/screenshots/devices.png) |

## What works on non-root Android

Android restricts silent OS-level per-app output separation (`MODIFY_AUDIO_ROUTING`) to system and root apps. SplitAudio is upfront about what genuinely works on each privilege level:

| Feature | Standard | ADB / Shizuku (no root) | Root (`su`) |
| --- | :---: | :---: | :---: |
| Live output & input device list | Yes | Yes | Yes |
| Background guard service + Quick Settings tile | Yes | Yes | Yes |
| Preferred mic input selector (`Auto`, `Phone`, `Headset`, `Bluetooth`) | Yes | Yes | Yes |
| Live `AudioRecord` RMS/dBFS mic tester + monitor loopback | Yes | Yes | Yes |
| Per-app `TAKE_AUDIO_FOCUS` lock (stop Reels/TikTok/FB from pausing music) | Copyable ADB script | One-tap apply & verify | One-tap apply & verify |
| `AudioPlaybackCapture` reroute (Beta) | Eligible apps only | Eligible apps only | Eligible apps only |
| Silent OS-level `MODIFY_AUDIO_ROUTING` | No | No | Possible on rooted builds |

## Quick setup for stopping focus steals (no root)

1. Open **SplitAudio -> Apps**.
2. Turn on **Block focus steal** on social apps (for example Facebook, Instagram, TikTok, Chrome).
3. Tap **ADB commands** and copy the generated command:

```bash
adb shell appops set com.facebook.katana TAKE_AUDIO_FOCUS ignore
```

If you install **Shizuku** ([Google Play](https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api) or [GitHub APK](https://github.com/RikkaApps/Shizuku/releases/latest)), SplitAudio can apply and verify those rules directly on the phone without a computer.

To restore an app back to Android's default behavior:

```bash
adb shell appops set com.facebook.katana TAKE_AUDIO_FOCUS default
```

## MIUI / HyperOS background tip

On Xiaomi devices, open **Capabilities -> Battery optimization** and set SplitAudio to **No restrictions** so the background guard service stays alive.

## In-app auto-update

SplitAudio checks public GitHub Releases from [`bayurifkialghifari/split-audio`](https://github.com/bayurifkialghifari/split-audio/releases), displays release notes, downloads the APK with progress and SHA-256 verification (when available), and opens Android's package installer via `FileProvider`.

## Building from source

```bash
./gradlew testDebugUnitTest assembleDebug lintDebug
```

Requires JDK 17+ and Android SDK 36 (`local.properties` pointing to your SDK directory).

On MIUI/HyperOS, if `adb install` fails with `INSTALL_FAILED_USER_RESTRICTED`, push and install instead:

```bash
adb push app/build/outputs/apk/debug/app-debug.apk /data/local/tmp/splitaudio.apk
adb shell pm install -r -t /data/local/tmp/splitaudio.apk
```

## Documentation

- [PRD.md](PRD.md)
- [DESIGN.md](DESIGN.md)
- [AGENTS.md](AGENTS.md)
- [CHANGELOG.md](CHANGELOG.md)

## License

GPL-3.0. See [LICENSE](LICENSE).
