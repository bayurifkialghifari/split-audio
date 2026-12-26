package com.karuhundeveloper.splitaudio.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Headset
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdateAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.engine.AudioDeviceClassifier
import com.karuhundeveloper.splitaudio.engine.AudioDeviceSnapshot
import com.karuhundeveloper.splitaudio.engine.CapabilityReport
import com.karuhundeveloper.splitaudio.engine.InputTarget
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import com.karuhundeveloper.splitaudio.engine.PrivilegeMode
import com.karuhundeveloper.splitaudio.engine.RuleSummary
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioThemeTokens

/**
 * SplitAudio home control panel: adapted from CameraTransfer's crisp visual rhythm
 * with Studio Cobalt patchbay identity, live Focus Guard toggle, Device & Mic summary,
 * segmented input selector, and calm bottom per-app rules card.
 */
@Composable
fun HomeScreen(
    running: Boolean,
    outputs: List<AudioDeviceSnapshot>,
    inputs: List<AudioDeviceSnapshot>,
    selectedInput: InputTarget,
    activePlaybackCount: Int,
    summary: RuleSummary,
    capabilities: CapabilityReport,
    hasUpdateAvailable: Boolean,
    onToggleService: () -> Unit,
    onSelectInput: (InputTarget) -> Unit,
    onOpenApps: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenCapabilities: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenMenu: () -> Unit,
    onOpenGitHub: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    val activeOut = AudioDeviceClassifier.pickBestOutput(outputs, OutputTarget.SYSTEM)
    val selectedMicConnected = AudioDeviceClassifier.pickBestInput(inputs, selectedInput) != null
    val hasCustomRules = summary.focusLockedCount > 0 || summary.captureRerouteCount > 0

    Column(modifier = Modifier.fillMaxSize()) {
        // Top navigation bar (every control maps to a real action or screen)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 6.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SplitAudioMark(modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleMedium,
                color = palette.text,
            )
            Spacer(modifier = Modifier.weight(1f))
            if (hasUpdateAvailable) {
                IconButton(onClick = onOpenUpdates) {
                    Box {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdateAlt,
                            contentDescription = stringResource(R.string.updates),
                            tint = palette.accent,
                        )
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .align(Alignment.TopEnd)
                                .clip(CircleShape)
                                .background(palette.accent),
                        )
                    }
                }
            }
            IconButton(onClick = onOpenGitHub) {
                Icon(
                    painter = painterResource(R.drawable.ic_github),
                    contentDescription = stringResource(R.string.github),
                    tint = palette.text,
                )
            }
            IconButton(onClick = onOpenCapabilities) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.capabilities),
                    tint = palette.text,
                )
            }
            IconButton(onClick = onOpenMenu) {
                Icon(
                    imageVector = Icons.Rounded.Menu,
                    contentDescription = stringResource(R.string.menu),
                    tint = palette.text,
                )
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val compact = maxHeight < 600.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (compact) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                    .padding(horizontal = 20.dp),
                verticalArrangement = if (compact) Arrangement.Top else Arrangement.Center,
            ) {
                if (compact) Spacer(modifier = Modifier.height(14.dp))

                // Left-aligned hardware-style brand header
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SplitAudioMark(modifier = Modifier.size(58.dp))
                    Spacer(modifier = Modifier.width(16.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.displaySmall.copy(fontSize = 30.sp),
                            color = palette.text,
                        )
                        Text(
                            text = stringResource(R.string.brand_tagline),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Medium,
                            ),
                            color = palette.accent,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.brand_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Real live hardware output readout (no fabricated metrics)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (running) palette.success else palette.muted.copy(alpha = 0.45f)),
                    )
                    Text(
                        text = "${stringResource(R.string.active_output_prefix)} ${activeOut?.name ?: stringResource(R.string.output_speaker)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (activePlaybackCount > 0) {
                        Text(
                            text = stringResource(R.string.active_sessions_meta, activePlaybackCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Dual primary action cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HomeActionCard(
                        title = stringResource(R.string.card_focus_title),
                        subtitle = stringResource(
                            if (running) R.string.card_focus_running else R.string.card_focus_stopped,
                        ),
                        meta = stringResource(R.string.card_focus_meta, summary.focusLockedCount),
                        icon = Icons.Rounded.Shield,
                        filled = running,
                        onClick = onToggleService,
                        modifier = Modifier.weight(1f),
                    )
                    HomeActionCard(
                        title = stringResource(R.string.card_devices_title),
                        subtitle = activeOut?.name ?: stringResource(R.string.output_speaker),
                        meta = stringResource(R.string.card_devices_meta, outputs.size, inputs.size),
                        icon = Icons.Rounded.Headset,
                        filled = false,
                        onClick = onOpenDevices,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                // Preferred input mic bus
                Text(
                    text = stringResource(R.string.input_bus_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.muted,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                InputSegmentedPill(
                    selected = selectedInput,
                    onSelect = onSelectInput,
                )
                if (!selectedMicConnected && selectedInput != InputTarget.AUTO) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.input_not_connected),
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.warningText,
                    )
                }

                if (compact) Spacer(modifier = Modifier.height(18.dp))
            }
        }

        // Bottom full-width Per-App Rules summary card
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            shape = RoundedCornerShape(20.dp),
            color = palette.surface,
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 1.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenApps)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.card_rules_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.muted,
                        )
                        StatusTag(
                            text = when (capabilities.privilegeMode) {
                                PrivilegeMode.ROOT -> stringResource(R.string.card_privilege_root)
                                PrivilegeMode.SHIZUKU -> stringResource(R.string.card_privilege_shizuku)
                                PrivilegeMode.STANDARD -> stringResource(R.string.card_privilege_standard)
                            },
                            backgroundColor = if (capabilities.privilegeMode == PrivilegeMode.STANDARD) {
                                palette.surfaceMuted
                            } else {
                                palette.successSoft
                            },
                            contentColor = if (capabilities.privilegeMode == PrivilegeMode.STANDARD) {
                                palette.muted
                            } else {
                                palette.success
                            },
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (hasCustomRules) {
                            "${summary.focusLockedCount + summary.captureRerouteCount}"
                        } else {
                            "0"
                        },
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 28.sp),
                        color = palette.text,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (hasCustomRules) {
                            stringResource(
                                R.string.card_rules_counts,
                                summary.focusLockedCount,
                                summary.captureRerouteCount,
                            )
                        } else {
                            stringResource(R.string.card_rules_empty)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.apps_title),
                    tint = palette.muted,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun HomeActionCard(
    title: String,
    subtitle: String,
    meta: String,
    icon: ImageVector,
    filled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SplitAudioThemeTokens.palette
    val bg = if (filled) palette.accent else palette.surface
    val fg = if (filled) palette.onAccent else palette.text
    val subFg = if (filled) palette.onAccent.copy(alpha = 0.86f) else palette.muted
    val iconTint = if (filled) palette.onAccent else palette.accent
    val iconBg = if (filled) palette.onAccent.copy(alpha = 0.16f) else palette.accentSoft
    val border = if (filled) null else BorderStroke(1.dp, palette.border)

    Surface(
        modifier = modifier.height(178.dp),
        shape = RoundedCornerShape(20.dp),
        color = bg,
        border = border,
        shadowElevation = if (filled) 2.dp else 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onClick)
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = iconBg,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Text(
                    text = meta,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = subFg,
                    maxLines = 1,
                )
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp, lineHeight = 17.sp),
                    color = subFg,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
