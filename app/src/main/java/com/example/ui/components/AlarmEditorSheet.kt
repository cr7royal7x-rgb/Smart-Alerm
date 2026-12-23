package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.AlarmEntity
import com.example.data.preferences.ChronoXSettings

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorSheet(
    existingAlarm: AlarmEntity?,
    settings: ChronoXSettings,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onDelete: ((AlarmEntity) -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val initialHour = existingAlarm?.hour ?: 7
    val initialMinute = existingAlarm?.minute ?: 0

    val timeState = rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = settings.use24HourFormat
    )
    var label by remember(existingAlarm) { mutableStateOf(existingAlarm?.label.orEmpty()) }
    var repeatMask by remember(existingAlarm) { mutableIntStateOf(existingAlarm?.repeatDaysMask ?: 0) }
    var soundUri by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.soundUri ?: settings.defaultSoundUri)
    }
    var soundTitle by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.soundTitle ?: settings.defaultSoundTitle)
    }
    var vibrate by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.vibrate ?: settings.defaultVibration)
    }
    var gradualVolume by remember(existingAlarm) {
        mutableStateOf(existingAlarm?.gradualVolume ?: settings.defaultGradualVolume)
    }
    var gradualSeconds by remember(existingAlarm) {
        mutableIntStateOf(existingAlarm?.gradualDurationSeconds ?: settings.defaultGradualSeconds)
    }
    var snoozeMinutes by remember(existingAlarm) {
        mutableIntStateOf(existingAlarm?.snoozeMinutes ?: -1)
    }
    var showSoundPicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingAlarm == null) "New Alarm" else "Edit Alarm",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Rounded.AccessTime,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            }

            // Time Input Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 18.dp, horizontal = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    TimeInput(state = timeState)
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Alarm Label") },
                placeholder = { Text("e.g. Morning Workout, Flight") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alarm_label_input")
            )

            // Repeat Days
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Repeat Schedule",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                WeekdaySelectorRow(
                    selectedMask = repeatMask,
                    onMaskChange = { repeatMask = it },
                    showQuickPresets = true
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Sound Selection Row
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showSoundPicker = true }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Alarm Sound", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = soundTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = "Choose sound",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Gradual Volume & Vibration Controls
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Gradual Volume Fade-In", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Gently increase volume over time",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = gradualVolume,
                            onCheckedChange = { gradualVolume = it }
                        )
                    }

                    AnimatedVisibility(visible = gradualVolume) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(15, 30, 45, 60).forEach { sec ->
                                    FilterChip(
                                        selected = gradualSeconds == sec,
                                        onClick = { gradualSeconds = sec },
                                        label = { Text("${sec}s") }
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 10.dp),
                        color = MaterialTheme.colorScheme.outlineVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Vibration", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "Vibrate rhythmically when ringing",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = vibrate,
                            onCheckedChange = { vibrate = it }
                        )
                    }
                }
            }

            // Snooze Duration Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Snooze,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(end = 8.dp)
                    )
                    Text(
                        text = "Snooze Duration",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf(
                        -1 to "Default (${settings.defaultSnoozeMinutes}m)",
                        5 to "5m",
                        10 to "10m",
                        15 to "15m",
                        20 to "20m"
                    )
                    options.forEach { (value, text) ->
                        FilterChip(
                            selected = snoozeMinutes == value,
                            onClick = { snoozeMinutes = value },
                            label = { Text(text) }
                        )
                    }
                }
            }

            // Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (existingAlarm != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(existingAlarm) },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Outlined.Delete, contentDescription = "Delete alarm")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Delete")
                    }
                }
                Button(
                    onClick = {
                        val updated = AlarmEntity(
                            id = existingAlarm?.id ?: 0,
                            hour = timeState.hour,
                            minute = timeState.minute,
                            label = label.trim(),
                            isEnabled = true,
                            repeatDaysMask = repeatMask,
                            soundUri = soundUri,
                            soundTitle = soundTitle,
                            vibrate = vibrate,
                            gradualVolume = gradualVolume,
                            gradualDurationSeconds = gradualSeconds,
                            snoozeMinutes = snoozeMinutes,
                            snoozeUntilMillis = null,
                            createdAt = existingAlarm?.createdAt ?: System.currentTimeMillis()
                        )
                        onSave(updated)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("save_alarm_button")
                ) {
                    Text(
                        text = "Save Alarm",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }

    if (showSoundPicker) {
        SoundPickerDialog(
            currentUri = soundUri,
            onDismiss = { showSoundPicker = false },
            onSoundSelected = { uri, title ->
                soundUri = uri
                soundTitle = title
                showSoundPicker = false
            }
        )
    }
}
