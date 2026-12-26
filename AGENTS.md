# AGENTS.md

Guidance for coding agents and contributors working in this repository.

## Build and test

Windows PowerShell:

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assembleDebug lintDebug
```

- `local.properties` is required and gitignored.
- Compile SDK and target SDK are 36; min SDK is 26; JVM target is 17.
- `testDebugUnitTest` must pass before any commit touching `engine/`.

## Architecture rules

- Keep everything under `engine/` strictly free of Android imports so it stays JVM unit-testable.
- Never fabricate device metrics, dBFS readings, or AppOps verification states.
- Never claim silent OS-level per-app output separation on non-root Android 12 without `MODIFY_AUDIO_ROUTING`.
- Keep `SessionLog` in memory only. Never write logs to disk.
- Keep `CaptureRerouteService` separate from `SplitAudioService` so the background guard does not require a `MediaProjection` token.
- Put every user-facing string in **both** `res/values/strings.xml` and `res/values-in/strings.xml`.
- Validate package names through `AdbCommandBuilder.isSafePackage()` before building any shell command.

## Visual & copy rules

- Single UI accent: **Signal Crimson** (`#C81E1E` light, `#FF5A52` dark) on matte monochrome stone/carbon base.
- No em dashes, no decorative emojis, no AI buzzwords, no endless pulsing animations.
- Verify both light and dark themes on real device screens.

## Release process

- Version defaults live in `app/build.gradle.kts`.
- Pushing a `v*` tag triggers `.github/workflows/release.yml` (`v0.1.0` becomes versionName `0.1.0`, versionCode `100`).
- Never commit `keystore/`, `keystore.properties`, or signing secrets.
- Use atomic Conventional Commits (`feat:`, `fix:`, `test:`, `docs:`, `chore:`).
