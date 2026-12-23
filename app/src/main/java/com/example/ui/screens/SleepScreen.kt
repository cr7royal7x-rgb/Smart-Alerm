package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.alarm.AlarmTimeCalculator
import com.example.data.preferences.ChronoXSettings
import com.example.data.preferences.SleepScheduleState
import com.example.ui.components.ChronoXCard
import com.example.ui.components.ChronoXTimePickerDialog
import com.example.ui.components.ChronoXTopBar
import com.example.ui.components.SoundPickerDialog
import com.example.ui.components.WeekdaySelectorRow
import com.example.ui.theme.EmeraldSleep
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SleepScreen(
    sleepState: SleepScheduleState,
    settings: ChronoXSettings,
    onUpdateSleep: ((SleepScheduleState) -> SleepScheduleState) -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingBedtime by remember { mutableStateOf(false) }
    var editingWake by remember { mutableStateOf(false) }
    var showWakeSoundPicker by remember { mutableStateOf(false) }

    val totalMin = sleepState.sleepDurationMinutes
    val durationHours = totalMin / 60
    val durationMins = totalMin % 60
    val durationLabel = if (durationMins == 0) "${durationHours}h" else "${durationHours}h ${durationMins}m"
    val isHealthyGoal = totalMin in 420..570 // 7h to 9.5h

    Column(modifier = modifier.fillMaxSize()) {
        ChronoXTopBar(
            title = "Sleep Schedule",
            subtitle = if (sleepState.enabled) "Active • $durationLabel target" else "Rest & wake routine",
            onSettingsClick = onNavigateToSettings
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Cosmic Sleep Banner Card
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_sleep_sky_1797312256439),
                            contentDescription = "Night sky sleep banner",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            Color(0xFF0A0714).copy(alpha = 0.88f)
                                        )
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF281A4B).copy(alpha = 0.85f)
                                ) {
                                    Text(
                                        text = if (isHealthyGoal) "Optimal Rest • $durationLabel" else "Sleep Window • $durationLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isHealthyGoal) EmeraldSleep else Color(0xFFE9DDFF),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                Switch(
                                    checked = sleepState.enabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateSleep { it.copy(enabled = enabled) }
                                    }
                                )
                            }

                            Column {
                                Text(
                                    text = "Consistent Sleep Routine",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    text = if (sleepState.enabled) {
                                        "Bedtime reminders & wake alarm are scheduled."
                                    } else {
                                        "Enable schedule to automate wind-down alerts & wake-up."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFD2C7EE)
                                )
                            }
                        }
                    }
                }
            }

            // Bedtime & Wake Time Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ChronoXCard(
                        modifier = Modifier.weight(1f),
                        highlighted = sleepState.enabled,
                        onClick = { editingBedtime = true }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Bedtime,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Bedtime",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = AlarmTimeCalculator.formatTime(
                                sleepState.bedtimeHour,
                                sleepState.bedtimeMinute,
                                settings.use24HourFormat
                            ),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to adjust",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    ChronoXCard(
                        modifier = Modifier.weight(1f),
                        highlighted = sleepState.enabled && sleepState.wakeAlarmEnabled,
                        onClick = { editingWake = true }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.WbTwilight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Wake Up",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = AlarmTimeCalculator.formatTime(
                                sleepState.wakeHour,
                                sleepState.wakeMinute,
                                settings.use24HourFormat
                            ),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 24.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tap to adjust",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            // Active Days
            item {
                ChronoXCard {
                    Text("Schedule Days", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    WeekdaySelectorRow(
                        selectedMask = sleepState.repeatDaysMask,
                        onMaskChange = { mask ->
                            onUpdateSleep { it.copy(repeatDaysMask = mask) }
                        },
                        showQuickPresets = true
                    )
                }
            }

            // Bedtime Reminder & Wake Alarm Options
            item {
                ChronoXCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Bedtime Reminder", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Notify before sleep time to wind down",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0 to "Off", 15 to "15m", 30 to "30m", 45 to "45m", 60 to "1h").forEach { (mins, label) ->
                            FilterChip(
                                selected = sleepState.reminderMinutesBefore == mins,
                                onClick = {
                                    onUpdateSleep { it.copy(reminderMinutesBefore = mins) }
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Alarm,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Wake-Up Alarm", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Gentle fade-in alarm at wake time",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = sleepState.wakeAlarmEnabled,
                            onCheckedChange = { enabled ->
                                onUpdateSleep { it.copy(wakeAlarmEnabled = enabled) }
                            }
                        )
                    }

                    AnimatedVisibility(visible = sleepState.wakeAlarmEnabled) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { showWakeSoundPicker = true }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MusicNote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Wake Sound", style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        text = sleepState.wakeSoundTitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ChevronRight,
                                    contentDescription = "Choose wake sound",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (editingBedtime) {
        ChronoXTimePickerDialog(
            initialHour = sleepState.bedtimeHour,
            initialMinute = sleepState.bedtimeMinute,
            is24Hour = settings.use24HourFormat,
            title = "Set Bedtime",
            onDismiss = { editingBedtime = false },
            onConfirm = { h, m ->
                onUpdateSleep { it.copy(bedtimeHour = h, bedtimeMinute = m, enabled = true) }
                editingBedtime = false
            }
        )
    }

    if (editingWake) {
        ChronoXTimePickerDialog(
            initialHour = sleepState.wakeHour,
            initialMinute = sleepState.wakeMinute,
            is24Hour = settings.use24HourFormat,
            title = "Set Wake-Up Time",
            onDismiss = { editingWake = false },
            onConfirm = { h, m ->
                onUpdateSleep { it.copy(wakeHour = h, wakeMinute = m, enabled = true) }
                editingWake = false
            }
        )
    }

    if (showWakeSoundPicker) {
        SoundPickerDialog(
            currentUri = sleepState.wakeSoundUri,
            onDismiss = { showWakeSoundPicker = false },
            onSoundSelected = { uri, title ->
                onUpdateSleep { it.copy(wakeSoundUri = uri, wakeSoundTitle = title) }
                showWakeSoundPicker = false
            }
        )
    }
}
