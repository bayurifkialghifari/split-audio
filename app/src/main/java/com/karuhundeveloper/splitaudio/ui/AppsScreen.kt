package com.karuhundeveloper.splitaudio.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.core.InstalledAppItem
import com.karuhundeveloper.splitaudio.engine.AppCategory
import com.karuhundeveloper.splitaudio.engine.AppRule
import com.karuhundeveloper.splitaudio.engine.CapabilityReport
import com.karuhundeveloper.splitaudio.engine.FocusAction
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import com.karuhundeveloper.splitaudio.engine.PrivilegeMode
import com.karuhundeveloper.splitaudio.engine.RuleEngine
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioThemeTokens

private enum class AppFilter {
    ALL,
    MUSIC,
    SOCIAL,
    LOCKED,
    REROUTE,
}

@Composable
fun AppsScreen(
    apps: List<InstalledAppItem>,
    loading: Boolean,
    errorMessage: String?,
    rules: Map<String, AppRule>,
    focusVerified: Map<String, Boolean>,
    capabilities: CapabilityReport,
    applying: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onUpdateRule: (AppRule) -> Unit,
    onLockAllSocial: () -> Unit,
    onApplyFocusLocks: () -> Unit,
    onOpenAdbSheet: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.ALL) }
    var expandedPackage by remember { mutableStateOf<String?>(null) }

    val filtered = remember(apps, rules, query, filter) {
        val q = query.trim().lowercase()
        val matched = apps.filter { app ->
            val rule = rules[app.packageName]
            val matchesQuery = q.isEmpty() ||
                app.label.lowercase().contains(q) ||
                app.packageName.lowercase().contains(q)
            val matchesFilter = when (filter) {
                AppFilter.ALL -> true
                AppFilter.MUSIC -> app.category == AppCategory.MUSIC
                AppFilter.SOCIAL -> app.category == AppCategory.SOCIAL
                AppFilter.LOCKED -> rule?.focusAction == FocusAction.BLOCK_FOCUS_STEAL
                AppFilter.REROUTE -> rule?.captureReroute == true
            }
            matchesQuery && matchesFilter
        }
        val order = RuleEngine.sortForDisplay(
            packages = matched.map { it.packageName },
            categories = matched.associate { it.packageName to it.category },
            rules = rules,
            labels = matched.associate { it.packageName to it.label },
        )
        val byPkg = matched.associateBy { it.packageName }
        order.mapNotNull { byPkg[it] }
    }

    val lockedCount = rules.values.count { it.focusAction == FocusAction.BLOCK_FOCUS_STEAL }

    Column(modifier = Modifier.fillMaxSize()) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.back),
                    tint = palette.text,
                )
            }
            Text(
                text = stringResource(R.string.apps_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    tint = palette.text,
                )
            }
        }

        // Honest privilege banner + real apply / ADB action
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (capabilities.privilegeMode == PrivilegeMode.STANDARD) {
                palette.warningBackground
            } else {
                palette.accentSoft
            },
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = if (capabilities.privilegeMode == PrivilegeMode.STANDARD) {
                        stringResource(R.string.banner_standard_mode)
                    } else {
                        stringResource(R.string.banner_output_limit)
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
                    color = if (capabilities.privilegeMode == PrivilegeMode.STANDARD) {
                        palette.warningText
                    } else {
                        palette.text
                    },
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onLockAllSocial,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.text,
                            contentColor = palette.surface,
                        ),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text(stringResource(R.string.action_lock_social))
                    }
                    if (capabilities.canModifyAppOpsFocus) {
                        Button(
                            onClick = onApplyFocusLocks,
                            enabled = !applying && lockedCount > 0,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent,
                            ),
                            shape = RoundedCornerShape(10.dp),
                        ) {
                            Text(stringResource(R.string.action_apply_now))
                        }
                    }
                    OutlinedButton(
                        onClick = onOpenAdbSheet,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, palette.border),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.action_adb_commands))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Search input
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(stringResource(R.string.apps_search_hint)) },
            leadingIcon = {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.muted)
            },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.action_clear))
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.border,
                focusedContainerColor = palette.surface,
                unfocusedContainerColor = palette.surface,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Filter row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                AppFilter.ALL to R.string.filter_all,
                AppFilter.MUSIC to R.string.filter_music,
                AppFilter.SOCIAL to R.string.filter_social,
                AppFilter.LOCKED to R.string.filter_locked,
                AppFilter.REROUTE to R.string.filter_reroute,
            ).forEach { (item, labelRes) ->
                val selected = filter == item
                FilterChip(
                    selected = selected,
                    onClick = { filter = item },
                    label = { Text(stringResource(labelRes)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                    ),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        when {
            loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = palette.accent)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(stringResource(R.string.apps_loading), color = palette.muted)
                    }
                }
            }
            errorMessage != null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.apps_error),
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.error,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(errorMessage, color = palette.muted, style = MaterialTheme.typography.bodyMedium)
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(onClick = onRefresh) {
                            Text(stringResource(R.string.action_refresh))
                        }
                    }
                }
            }
            filtered.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.apps_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.muted,
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    items(filtered, key = { it.packageName }) { app ->
                        val rule = rules[app.packageName] ?: AppRule(app.packageName)
                        val expanded = expandedPackage == app.packageName
                        val verified = focusVerified[app.packageName]
                        AppRuleRow(
                            app = app,
                            rule = rule,
                            expanded = expanded,
                            focusVerified = verified,
                            canVerifyFocus = capabilities.canModifyAppOpsFocus,
                            onToggleExpand = {
                                expandedPackage = if (expanded) null else app.packageName
                            },
                            onToggleFocusLock = { checked ->
                                onUpdateRule(
                                    rule.copy(
                                        focusAction = if (checked) FocusAction.BLOCK_FOCUS_STEAL else FocusAction.ALLOW,
                                    ),
                                )
                            },
                            onSelectOutput = { target ->
                                onUpdateRule(rule.copy(outputTarget = target))
                            },
                            onToggleCapture = { checked ->
                                onUpdateRule(rule.copy(captureReroute = checked))
                            },
                        )
                        HorizontalDivider(
                            color = palette.divider,
                            modifier = Modifier.padding(start = 72.dp, end = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppRuleRow(
    app: InstalledAppItem,
    rule: AppRule,
    expanded: Boolean,
    focusVerified: Boolean?,
    canVerifyFocus: Boolean,
    onToggleExpand: () -> Unit,
    onToggleFocusLock: (Boolean) -> Unit,
    onSelectOutput: (OutputTarget) -> Unit,
    onToggleCapture: (Boolean) -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    val isLocked = rule.focusAction == FocusAction.BLOCK_FOCUS_STEAL

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (expanded) palette.surface else palette.background)
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconBitmap(
                drawable = app.icon,
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp)),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = palette.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    when (app.category) {
                        AppCategory.MUSIC -> StatusTag(
                            stringResource(R.string.cat_music),
                            palette.accentSoft,
                            palette.accent,
                        )
                        AppCategory.SOCIAL -> StatusTag(
                            stringResource(R.string.cat_social),
                            palette.surfaceMuted,
                            palette.text,
                        )
                        AppCategory.CALLS -> StatusTag(
                            stringResource(R.string.cat_calls),
                            palette.surfaceMuted,
                            palette.muted,
                        )
                        AppCategory.OTHER -> Unit
                    }
                }
                Text(
                    text = app.packageName,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isLocked) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = when {
                            focusVerified == true -> stringResource(R.string.focus_verified_on)
                            canVerifyFocus -> stringResource(R.string.focus_pending_apply)
                            else -> stringResource(R.string.focus_unverified_standard)
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = when {
                            focusVerified == true -> palette.success
                            canVerifyFocus -> palette.warningText
                            else -> palette.muted
                        },
                    )
                }
            }
            Switch(
                checked = isLocked,
                onCheckedChange = onToggleFocusLock,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accent,
                ),
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.capture_target_label),
                style = MaterialTheme.typography.labelMedium,
                color = palette.muted,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutputTarget.entries.forEach { target ->
                    FilterChip(
                        selected = rule.outputTarget == target,
                        onClick = { onSelectOutput(target) },
                        label = { Text(outputTargetLabel(target)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentSoft,
                            selectedLabelColor = palette.accent,
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.capture_flag_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.text,
                )
                Switch(
                    checked = rule.captureReroute,
                    onCheckedChange = onToggleCapture,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AppIconBitmap(
    drawable: Drawable?,
    modifier: Modifier = Modifier,
) {
    val palette = SplitAudioThemeTokens.palette
    val bitmap = remember(drawable) {
        drawable?.let { d ->
            runCatching {
                val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bmp)
                d.setBounds(0, 0, canvas.width, canvas.height)
                d.draw(canvas)
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }
    if (bitmap != null) {
        Image(bitmap = bitmap, contentDescription = null, modifier = modifier)
    } else {
        Box(modifier = modifier.background(palette.surfaceMuted))
    }
}
