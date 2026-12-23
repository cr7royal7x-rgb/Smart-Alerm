package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ChronoXCard
import com.example.ui.components.ChronoXTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.TimerUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    uiState: TimerUiState,
    onSetDuration: (Long) -> Unit,
    onSetLabel: (String) -> Unit,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onAddOneMinute: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    val animatedProgress by animateFloatAsState(
        targetValue = uiState.progress,
        animationSpec = tween(durationMillis = 120),
        label = "timer_progress"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(modifier = modifier.fillMaxSize()) {
        ChronoXTopBar(
            title = "Timer",
            subtitle = if (uiState.isRunning) "Counting down" else if (uiState.isPaused) "Paused" else "Ready",
            onSettingsClick = onNavigateToSettings
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("timer_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Circular Timer Dial
            item {
                Box(
                    modifier = Modifier
                        .size(270.dp)
                        .padding(8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 14.dp.toPx()
                        val diameter = minOf(size.width, size.height) - strokeWidth
                        val topLeft = Offset(
                            (size.width - diameter) / 2f,
                            (size.height - diameter) / 2f
                        )
                        val arcSize = Size(diameter, diameter)

                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )

                        if (animatedProgress > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(primaryColor, tertiaryColor, primaryColor)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatTimerMillis(uiState.remainingMillis),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 38.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = uiState.label.ifBlank { "Tap below to customize" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!uiState.isRunning && !uiState.isPaused) {
                            TextButton(onClick = { showCustomDialog = true }) {
                                Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Custom Time")
                            }
                        }
                    }
                }
            }

            // Primary Transport Controls
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("timer_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset timer")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset")
                    }

                    Button(
                        onClick = {
                            if (uiState.isRunning) onPause() else onStartOrResume()
                        },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .width(148.dp)
                            .testTag("timer_start_pause_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                uiState.isRunning -> "Pause"
                                uiState.isPaused -> "Resume"
                                else -> "Start"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    FilledTonalButton(
                        onClick = onAddOneMinute,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text("1m")
                    }
                }
            }

            // Quick Presets & Label
            item {
                ChronoXCard {
                    Text("Quick Presets", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val presets = listOf(
                            "1 min" to 60_000L,
                            "3 min" to 3 * 60_000L,
                            "5 min" to 5 * 60_000L,
                            "10 min" to 10 * 60_000L,
                            "15 min" to 15 * 60_000L,
                            "25 min" to 25 * 60_000L,
                            "45 min" to 45 * 60_000L,
                            "1 hr" to 60 * 60_000L
                        )
                        presets.forEach { (title, millis) ->
                            FilterChip(
                                selected = uiState.targetDurationMillis == millis && !uiState.isRunning && !uiState.isPaused,
                                onClick = { onSetDuration(millis) },
                                label = { Text(title) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    OutlinedTextField(
                        value = uiState.label,
                        onValueChange = onSetLabel,
                        label = { Text("Timer Label (optional)") },
                        placeholder = { Text("e.g. Deep Focus, Tea") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showCustomDialog) {
        val currentTotalSec = (uiState.targetDurationMillis / 1000L).toInt()
        CustomTimerDurationDialog(
            initialHours = (currentTotalSec / 3600).coerceIn(0, 23),
            initialMinutes = ((currentTotalSec % 3600) / 60).coerceIn(0, 59),
            initialSeconds = (currentTotalSec % 60).coerceIn(0, 59),
            onDismiss = { showCustomDialog = false },
            onConfirm = { h, m, s ->
                val totalMs = ((h * 3600L) + (m * 60L) + s) * 1000L
                if (totalMs > 0L) onSetDuration(totalMs)
                showCustomDialog = false
            }
        )
    }
}

@Composable
private fun CustomTimerDurationDialog(
    initialHours: Int,
    initialMinutes: Int,
    initialSeconds: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, Int) -> Unit
) {
    var hours by remember { mutableIntStateOf(initialHours) }
    var minutes by remember { mutableIntStateOf(initialMinutes) }
    var seconds by remember { mutableIntStateOf(initialSeconds) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text("Set Timer Duration", style = MaterialTheme.typography.titleLarge) },
        text = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                DurationUnitStepper("HR", hours, 0..23) { hours = it }
                Text(":", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                DurationUnitStepper("MIN", minutes, 0..59) { minutes = it }
                Text(":", fontSize = 26.sp, fontWeight = FontWeight.Bold)
                DurationUnitStepper("SEC", seconds, 0..59) { seconds = it }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(hours, minutes, seconds) },
                enabled = (hours + minutes + seconds) > 0
            ) {
                Text("Set")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun DurationUnitStepper(
    label: String,
    value: Int,
    range: IntRange,
    onValueChange: (Int) -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        IconButton(
            onClick = { onValueChange(if (value >= range.last) range.first else value + 1) },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Increase $label")
        }
        Text(
            text = "%02d".format(value),
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp
        )
        IconButton(
            onClick = { onValueChange(if (value <= range.first) range.last else value - 1) },
            modifier = Modifier.minimumInteractiveComponentSize()
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Decrease $label")
        }
    }
}

fun formatTimerMillis(millis: Long): String {
    val totalSeconds = ((millis + 999L) / 1000L).coerceAtLeast(0L)
    val h = totalSeconds / 3600L
    val m = (totalSeconds % 3600L) / 60L
    val s = totalSeconds % 60L
    return "%02d:%02d:%02d".format(h, m, s)
}
