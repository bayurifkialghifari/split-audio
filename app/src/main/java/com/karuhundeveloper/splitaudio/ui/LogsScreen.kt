package com.karuhundeveloper.splitaudio.ui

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.core.LogCategory
import com.karuhundeveloper.splitaudio.core.LogEntry
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioThemeTokens
import com.karuhundeveloper.splitaudio.util.Formatters

@Composable
fun LogsScreen(
    entries: List<LogEntry>,
    onBack: () -> Unit,
    onClear: () -> Unit,
) {
    val palette = SplitAudioThemeTokens.palette
    var selectedCategory by remember { mutableStateOf<LogCategory?>(null) }

    val visible = remember(entries, selectedCategory) {
        if (selectedCategory == null) entries
        else entries.filter { it.category == selectedCategory }
    }

    Column(modifier = Modifier.fillMaxSize()) {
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
                text = stringResource(R.string.logs_title),
                style = MaterialTheme.typography.titleLarge,
                color = palette.text,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onClear, enabled = entries.isNotEmpty()) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = stringResource(R.string.action_clear),
                    tint = if (entries.isNotEmpty()) palette.text else palette.muted,
                )
            }
        }

        Text(
            text = stringResource(R.string.logs_memory_note),
            style = MaterialTheme.typography.labelSmall,
            color = palette.muted,
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val chips: List<Pair<LogCategory?, Int>> = listOf(
                null to R.string.log_filter_all,
                LogCategory.FOCUS to R.string.log_filter_focus,
                LogCategory.DEVICES to R.string.log_filter_devices,
                LogCategory.CAPTURE to R.string.log_filter_capture,
                LogCategory.SYSTEM to R.string.log_filter_system,
                LogCategory.UPDATE to R.string.log_filter_update,
            )
            chips.forEach { (cat, res) ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(stringResource(res)) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentSoft,
                        selectedLabelColor = palette.accent,
                    ),
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        if (visible.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.logs_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.muted,
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(vertical = 8.dp),
            ) {
                items(visible, key = { it.id }) { entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = Formatters.formatTime(entry.timestampMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted,
                            modifier = Modifier.width(62.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (entry.isError) palette.error else palette.text,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = entry.category.name,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                            )
                        }
                    }
                    HorizontalDivider(
                        color = palette.divider,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }
            }
        }
    }
}
