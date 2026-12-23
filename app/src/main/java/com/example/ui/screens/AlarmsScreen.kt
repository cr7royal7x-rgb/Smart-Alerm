package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmTimeCalculator
import com.example.data.local.AlarmEntity
import com.example.data.local.WeekdayMask
import com.example.ui.components.AlarmEditorSheet
import com.example.ui.components.ChronoXCard
import com.example.ui.components.ChronoXTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.AlarmUiState

@Composable
fun AlarmsScreen(
    uiState: AlarmUiState,
    onSaveAlarm: (AlarmEntity) -> Unit,
    onToggleAlarm: (AlarmEntity, Boolean) -> Unit,
    onDeleteAlarm: (AlarmEntity) -> Unit,
    onClearSnooze: (AlarmEntity) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var editorAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var isEditorVisible by remember { mutableStateOf(false) }

    val nextCountdown = uiState.nextAlarm?.let {
        "Next: ${it.label} in ${AlarmTimeCalculator.formatCountdown(it.triggerAtMillis)}"
    } ?: "No active alarms"

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            ChronoXTopBar(
                title = "Alarms",
                subtitle = nextCountdown,
                onSettingsClick = onNavigateToSettings
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!uiState.exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    item {
                        ChronoXCard(
                            containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Exact alarm permission is paused",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Allow ChronoX to schedule exact alarms so alarms fire on time even in battery saver.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                }
                            ) {
                                Text("Grant Exact Alarm Access")
                            }
                        }
                    }
                }

                if (uiState.alarms.isEmpty()) {
                    item {
                        ChronoXCard(modifier = Modifier.padding(top = 24.dp)) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(24.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    modifier = Modifier.size(72.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.AlarmAdd,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No Alarms Set",
                                    style = MaterialTheme.typography.titleLarge
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Create a smart alarm with gradual fade-in volume, vibration, and custom weekday repeats.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(20.dp))
                                Button(
                                    onClick = {
                                        editorAlarm = null
                                        isEditorVisible = true
                                    }
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Create First Alarm")
                                }
                            }
                        }
                    }
                } else {
                    items(uiState.alarms, key = { it.id }) { alarm ->
                        AlarmItemCard(
                            alarm = alarm,
                            use24Hour = uiState.settings.use24HourFormat,
                            onClick = {
                                editorAlarm = alarm
                                isEditorVisible = true
                            },
                            onToggle = { enabled -> onToggleAlarm(alarm, enabled) },
                            onDelete = { onDeleteAlarm(alarm) },
                            onClearSnooze = { onClearSnooze(alarm) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editorAlarm = null
                isEditorVisible = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_alarm_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Add alarm")
        }
    }

    if (isEditorVisible) {
        AlarmEditorSheet(
            existingAlarm = editorAlarm,
            settings = uiState.settings,
            onDismiss = { isEditorVisible = false },
            onSave = { saved ->
                onSaveAlarm(saved)
                isEditorVisible = false
            },
            onDelete = { target ->
                onDeleteAlarm(target)
                isEditorVisible = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AlarmItemCard(
    alarm: AlarmEntity,
    use24Hour: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onClearSnooze: () -> Unit
) {
    val timeTextColor by animateColorAsState(
        targetValue = if (alarm.isEnabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
        },
        label = "alarm_time_color"
    )

    val formattedTime = remember(alarm.hour, alarm.minute, use24Hour) {
        AlarmTimeCalculator.formatTime(alarm.hour, alarm.minute, use24Hour)
    }
    val repeatSummary = remember(alarm.repeatDaysMask) {
        WeekdayMask.formatMask(alarm.repeatDaysMask)
    }
    val isSnoozed = alarm.isEnabled &&
        alarm.snoozeUntilMillis != null &&
        alarm.snoozeUntilMillis > System.currentTimeMillis()

    ChronoXCard(
        highlighted = alarm.isEnabled,
        onClick = onClick,
        modifier = Modifier.testTag("alarm_card_${alarm.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formattedTime,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 32.sp,
                    color = timeTextColor,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = buildString {
                        if (alarm.label.isNotBlank()) {
                            append(alarm.label)
                            append(" • ")
                        }
                        append(repeatSummary)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (alarm.isEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete alarm",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle,
                    modifier = Modifier.testTag("alarm_toggle_${alarm.id}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AlarmFeatureBadge(
                icon = Icons.Outlined.MusicNote,
                text = alarm.soundTitle
            )
            if (alarm.gradualVolume) {
                AlarmFeatureBadge(
                    icon = Icons.AutoMirrored.Rounded.VolumeUp,
                    text = "Fade ${alarm.gradualDurationSeconds}s"
                )
            }
            if (alarm.vibrate) {
                AlarmFeatureBadge(
                    icon = Icons.Outlined.Vibration,
                    text = "Vibrate"
                )
            }
        }

        AnimatedVisibility(visible = isSnoozed) {
            val snoozeAt = AlarmTimeCalculator.formatTriggerTimestamp(
                alarm.snoozeUntilMillis ?: 0L,
                use24Hour
            )
            AssistChip(
                onClick = onClearSnooze,
                leadingIcon = {
                    Icon(Icons.Outlined.Snooze, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Snoozed until $snoozeAt • Tap to cancel") },
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun AlarmFeatureBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
