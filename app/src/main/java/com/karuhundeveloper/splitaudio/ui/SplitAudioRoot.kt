package com.karuhundeveloper.splitaudio.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.audio.AudioDeviceMonitor
import com.karuhundeveloper.splitaudio.core.AppInventory
import com.karuhundeveloper.splitaudio.core.InstalledAppItem
import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.Prefs
import com.karuhundeveloper.splitaudio.core.RuntimeState
import com.karuhundeveloper.splitaudio.core.SessionLog
import com.karuhundeveloper.splitaudio.core.UpdateUiState
import com.karuhundeveloper.splitaudio.engine.AppCategory
import com.karuhundeveloper.splitaudio.engine.AppRule
import com.karuhundeveloper.splitaudio.engine.FocusAction
import com.karuhundeveloper.splitaudio.engine.InputTarget
import com.karuhundeveloper.splitaudio.engine.RuleEngine
import com.karuhundeveloper.splitaudio.privilege.FocusGuardApplier
import com.karuhundeveloper.splitaudio.privilege.PrivilegeDetector
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioThemeTokens
import com.karuhundeveloper.splitaudio.update.Updater
import kotlinx.coroutines.launch
import rikka.shizuku.Shizuku
import java.io.File

private enum class Route {
    HOME,
    APPS,
    DEVICES,
    LOGS,
}

@Composable
fun SplitAudioRoot(
    prefs: Prefs,
    deviceMonitor: AudioDeviceMonitor,
    updater: Updater,
    initialRoute: String?,
    onToggleService: () -> Unit,
    onToggleMicTest: () -> Unit,
    onRequestCaptureReroute: (IntArray) -> Unit,
) {
    val context = LocalContext.current
    val palette = SplitAudioThemeTokens.palette
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    var route by remember {
        mutableStateOf(
            when (initialRoute?.lowercase()) {
                "apps" -> Route.APPS
                "devices" -> Route.DEVICES
                "logs" -> Route.LOGS
                else -> Route.HOME
            },
        )
    }

    var showMenu by remember { mutableStateOf(false) }
    var showCapabilities by remember { mutableStateOf(false) }
    var showAdbSheet by remember { mutableStateOf(false) }
    var showUpdates by remember { mutableStateOf(false) }

    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var appsLoading by remember { mutableStateOf(false) }
    var appsError by remember { mutableStateOf<String?>(null) }
    var applyingRules by remember { mutableStateOf(false) }

    val running by RuntimeState.running.collectAsState()
    val outputs by RuntimeState.outputs.collectAsState()
    val inputs by RuntimeState.inputs.collectAsState()
    val selectedInput by RuntimeState.selectedInput.collectAsState()
    val captureOutput by RuntimeState.captureOutput.collectAsState()
    val captureRunning by RuntimeState.captureRunning.collectAsState()
    val captureStatus by RuntimeState.captureStatus.collectAsState()
    val activePlaybackCount by RuntimeState.activePlaybackCount.collectAsState()
    val rules by RuntimeState.rules.collectAsState()
    val focusVerified by RuntimeState.focusVerifiedState.collectAsState()
    val capabilities by RuntimeState.capabilities.collectAsState()
    val micTesting by RuntimeState.micTesting.collectAsState()
    val micMonitorLoopback by RuntimeState.micMonitorLoopback.collectAsState()
    val micLevel by RuntimeState.micLevel.collectAsState()
    val micError by RuntimeState.micError.collectAsState()
    val logs by SessionLog.entries.collectAsState()
    val updateState by RuntimeState.updateState.collectAsState()
    val latestRelease by RuntimeState.latestRelease.collectAsState()
    val autoApplyOnStart by RuntimeState.autoApplyOnStart.collectAsState()

    val summary = remember(rules, capabilities) {
        RuleEngine.summarize(rules, capabilities)
    }
    val hasUpdateAvailable = latestRelease != null && updater.isNewer(latestRelease!!.tag)
    val copiedMsg = stringResource(R.string.action_copied)
    val socialLockedFmt = stringResource(R.string.social_locked_toast)

    fun refreshCapabilities() {
        scope.launch {
            val report = PrivilegeDetector.detect(context)
            RuntimeState.setCapabilities(report)
            if (report.canModifyAppOpsFocus) {
                val lockedPkgs = RuntimeState.rules.value.values
                    .filter { it.focusAction == FocusAction.BLOCK_FOCUS_STEAL }
                    .map { it.packageName }
                lockedPkgs.forEach { pkg ->
                    FocusGuardApplier.verifyPackage(pkg, report.privilegeMode)
                }
            }
        }
    }

    fun loadApps() {
        scope.launch {
            appsLoading = true
            appsError = null
            runCatching { AppInventory.loadApps(context) }
                .onSuccess { apps = it }
                .onFailure { appsError = it.message ?: "Scan failed" }
            appsLoading = false
        }
    }

    fun checkForUpdates(silentIfOffline: Boolean = false) {
        scope.launch {
            RuntimeState.setUpdateState(UpdateUiState.Checking)
            runCatching { updater.fetchReleases() }
                .onSuccess { releases ->
                    val newest = releases.firstOrNull { !it.prerelease } ?: releases.firstOrNull()
                    RuntimeState.setLatestRelease(newest)
                    if (newest != null && updater.isNewer(newest.tag)) {
                        RuntimeState.setUpdateState(UpdateUiState.Available(newest))
                        SessionLog.add(LogCategory.UPDATE, "Update available: ${newest.tag}")
                    } else {
                        RuntimeState.setUpdateState(UpdateUiState.UpToDate(updater.currentVersion))
                        if (!silentIfOffline) {
                            SessionLog.add(LogCategory.UPDATE, "Already up to date (v${updater.currentVersion})")
                        }
                    }
                }
                .onFailure { err ->
                    if (silentIfOffline) {
                        RuntimeState.setUpdateState(UpdateUiState.Idle)
                    } else {
                        val msg = err.message ?: "Network error"
                        RuntimeState.setUpdateState(UpdateUiState.Error(msg))
                        SessionLog.add(LogCategory.UPDATE, "Update check failed: $msg", isError = true)
                    }
                }
        }
    }

    LaunchedEffect(Unit) {
        deviceMonitor.refreshDevices()
        refreshCapabilities()
        loadApps()
        checkForUpdates(silentIfOffline = true)
    }

    BackHandler(enabled = route != Route.HOME) {
        route = Route.HOME
    }

    fun selectInput(target: InputTarget) {
        RuntimeState.setSelectedInput(target)
        prefs.saveInputTarget(target)
        val result = deviceMonitor.applyCommunicationInput(target)
        result.onFailure { err ->
            scope.launch {
                snackbar.showSnackbar(err.message ?: "Could not switch mic input")
            }
        }
    }

    fun updateRule(rule: AppRule) {
        val next = rules.toMutableMap()
        if (rule.hasCustomRule) next[rule.packageName] = rule
        else next.remove(rule.packageName)
        RuntimeState.setRules(next)
        prefs.saveRules(next)
    }

    fun copyToClipboard(text: String) {
        val cm = context.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("SplitAudio ADB", text))
        scope.launch { snackbar.showSnackbar(copiedMsg) }
    }

    fun openUrl(url: String) {
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun openBatterySettings() {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .safeDrawingPadding(),
        containerColor = palette.background,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (route) {
                Route.HOME -> HomeScreen(
                    running = running,
                    outputs = outputs,
                    inputs = inputs,
                    selectedInput = selectedInput,
                    activePlaybackCount = activePlaybackCount,
                    summary = summary,
                    capabilities = capabilities,
                    hasUpdateAvailable = hasUpdateAvailable,
                    onToggleService = onToggleService,
                    onSelectInput = ::selectInput,
                    onOpenApps = { route = Route.APPS },
                    onOpenDevices = { route = Route.DEVICES },
                    onOpenCapabilities = { refreshCapabilities(); showCapabilities = true },
                    onOpenUpdates = { showUpdates = true },
                    onOpenMenu = { showMenu = true },
                    onOpenGitHub = { openUrl(Updater.REPO_URL) },
                )

                Route.APPS -> AppsScreen(
                    apps = apps,
                    loading = appsLoading,
                    errorMessage = appsError,
                    rules = rules,
                    focusVerified = focusVerified,
                    capabilities = capabilities,
                    applying = applyingRules,
                    onBack = { route = Route.HOME },
                    onRefresh = { loadApps(); refreshCapabilities() },
                    onUpdateRule = ::updateRule,
                    onLockAllSocial = {
                        val socialApps = apps.filter { it.category == AppCategory.SOCIAL }
                        if (socialApps.isNotEmpty()) {
                            val next = rules.toMutableMap()
                            socialApps.forEach { app ->
                                val existing = next[app.packageName] ?: AppRule(app.packageName)
                                next[app.packageName] = existing.copy(focusAction = FocusAction.BLOCK_FOCUS_STEAL)
                            }
                            RuntimeState.setRules(next)
                            prefs.saveRules(next)
                            SessionLog.add(LogCategory.FOCUS, "Selected ${socialApps.size} social apps for focus lock")
                            scope.launch {
                                snackbar.showSnackbar(String.format(socialLockedFmt, socialApps.size))
                            }
                        }
                    },
                    onApplyFocusLocks = {
                        scope.launch {
                            applyingRules = true
                            val result = FocusGuardApplier.applyRules(rules, capabilities.privilegeMode)
                            applyingRules = false
                            snackbar.showSnackbar(result.message)
                        }
                    },
                    onOpenAdbSheet = { showAdbSheet = true },
                )

                Route.DEVICES -> DevicesScreen(
                    outputs = outputs,
                    inputs = inputs,
                    selectedInput = selectedInput,
                    captureOutput = captureOutput,
                    captureRunning = captureRunning,
                    captureStatus = captureStatus,
                    micTesting = micTesting,
                    micMonitorLoopback = micMonitorLoopback,
                    micLevel = micLevel,
                    micError = micError,
                    onBack = { route = Route.HOME },
                    onRefresh = { deviceMonitor.refreshDevices() },
                    onSelectInput = ::selectInput,
                    onSelectCaptureOutput = { target ->
                        RuntimeState.setCaptureOutput(target)
                        prefs.saveCaptureOutput(target)
                    },
                    onToggleMicMonitor = { RuntimeState.setMicMonitorLoopback(it) },
                    onToggleMicTest = onToggleMicTest,
                    onToggleCaptureReroute = {
                        val flaggedUids = apps
                            .filter { rules[it.packageName]?.captureReroute == true }
                            .map { it.uid }
                            .toIntArray()
                        onRequestCaptureReroute(flaggedUids)
                    },
                )

                Route.LOGS -> LogsScreen(
                    entries = logs,
                    onBack = { route = Route.HOME },
                    onClear = { SessionLog.clear() },
                )
            }
        }
    }

    if (showMenu) {
        MenuSheet(
            autoApplyOnStart = autoApplyOnStart,
            onToggleAutoApply = { enabled ->
                RuntimeState.setAutoApplyOnStart(enabled)
                prefs.saveAutoApplyOnStart(enabled)
            },
            onOpenApps = { route = Route.APPS },
            onOpenDevices = { route = Route.DEVICES },
            onOpenLogs = { route = Route.LOGS },
            onOpenCapabilities = { refreshCapabilities(); showCapabilities = true },
            onOpenUpdates = { showUpdates = true },
            onOpenBatterySettings = ::openBatterySettings,
            onOpenGitHub = { openUrl(Updater.REPO_URL) },
            onDismiss = { showMenu = false },
        )
    }

    if (showCapabilities) {
        CapabilitiesSheet(
            capabilities = capabilities,
            onRequestShizuku = {
                runCatching { Shizuku.requestPermission(1001) }
                    .onFailure {
                        scope.launch { snackbar.showSnackbar(it.message ?: "Shizuku request failed") }
                    }
            },
            onOpenShizukuPlay = {
                openUrl("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")
            },
            onOpenShizukuApk = {
                openUrl("https://github.com/RikkaApps/Shizuku/releases/latest")
            },
            onOpenBatterySettings = ::openBatterySettings,
            onRefresh = ::refreshCapabilities,
            onDismiss = { showCapabilities = false },
        )
    }

    if (showAdbSheet) {
        val lockedPkgs = rules.values
            .filter { it.focusAction == FocusAction.BLOCK_FOCUS_STEAL }
            .map { it.packageName }
        AdbCommandsSheet(
            lockedPackages = lockedPkgs,
            onCopy = ::copyToClipboard,
            onOpenShizukuPlay = {
                openUrl("https://play.google.com/store/apps/details?id=moe.shizuku.privileged.api")
            },
            onOpenShizukuApk = {
                openUrl("https://github.com/RikkaApps/Shizuku/releases/latest")
            },
            onOpenDevOptions = {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }.onFailure {
                    openUrl("https://shizuku.rikka.app/guide/setup/")
                }
            },
            onDismiss = { showAdbSheet = false },
        )
    }

    if (showUpdates) {
        UpdatesSheet(
            state = updateState,
            canInstallPackages = updater.canInstallPackages(),
            onCheck = { checkForUpdates(silentIfOffline = false) },
            onDownload = {
                val release = (updateState as? UpdateUiState.Available)?.release ?: latestRelease ?: return@UpdatesSheet
                scope.launch {
                    RuntimeState.setUpdateState(UpdateUiState.Downloading(release, 0f))
                    runCatching {
                        updater.download(release) { progress ->
                            RuntimeState.setUpdateState(UpdateUiState.Downloading(release, progress))
                        }
                    }.onSuccess { file ->
                        RuntimeState.setUpdateState(UpdateUiState.ReadyToInstall(release, file.absolutePath))
                        SessionLog.add(LogCategory.UPDATE, "Downloaded ${file.name}")
                    }.onFailure { err ->
                        val msg = err.message ?: "Download failed"
                        RuntimeState.setUpdateState(UpdateUiState.Error(msg))
                        SessionLog.add(LogCategory.UPDATE, msg, isError = true)
                    }
                }
            },
            onInstall = { path ->
                runCatching { updater.install(File(path)) }
                    .onFailure { err ->
                        scope.launch { snackbar.showSnackbar(err.message ?: "Could not launch installer") }
                    }
            },
            onGrantInstall = { updater.openInstallPermissionSettings() },
            onDismiss = { showUpdates = false },
        )
    }
}
