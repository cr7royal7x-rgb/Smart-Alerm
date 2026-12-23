package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.ChronoXCard
import com.example.ui.components.ChronoXTopBar
import com.example.ui.theme.EmeraldSleep
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.StopwatchUiState

@Composable
fun StopwatchScreen(
    uiState: StopwatchUiState,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onRecordLap: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    val fastestLapNumber = remember(uiState.laps) {
        if (uiState.laps.size >= 2) uiState.laps.minByOrNull { it.lapDurationMillis }?.lapNumber else null
    }
    val slowestLapNumber = remember(uiState.laps) {
        if (uiState.laps.size >= 2) uiState.laps.maxByOrNull { it.lapDurationMillis }?.lapNumber else null
    }

    val secondSweepAngle = ((uiState.elapsedMillis % 60_000L) / 60_000f) * 360f

    Column(modifier = modifier.fillMaxSize()) {
        ChronoXTopBar(
            title = "Stopwatch",
            subtitle = if (uiState.laps.isNotEmpty()) "${uiState.laps.size} laps recorded" else "Precision timing",
            onSettingsClick = onNavigateToSettings
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("stopwatch_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .padding(vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10.dp.toPx()
                        val diameter = minOf(size.width, size.height) - strokeWidth
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val arcSize = Size(diameter, diameter)

                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth)
                        )

                        if (uiState.elapsedMillis > 0L) {
                            drawArc(
                                color = if (uiState.isRunning) tertiaryColor else primaryColor,
                                startAngle = -90f,
                                sweepAngle = secondSweepAngle,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatStopwatchMillis(uiState.elapsedMillis),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 36.sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        if (uiState.laps.isNotEmpty()) {
                            val currentLapStart = uiState.laps.first().totalElapsedMillis
                            val currentLapSplit = (uiState.elapsedMillis - currentLapStart).coerceAtLeast(0L)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Lap ${uiState.laps.size + 1} • ${formatStopwatchMillis(currentLapSplit)}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        enabled = uiState.elapsedMillis > 0L || uiState.laps.isNotEmpty(),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("stopwatch_reset_button")
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Reset stopwatch")
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset")
                    }

                    Button(
                        onClick = { if (uiState.isRunning) onPause() else onStartOrResume() },
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(56.dp)
                            .width(142.dp)
                            .testTag("stopwatch_start_pause_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                uiState.isRunning -> "Pause"
                                uiState.elapsedMillis > 0L -> "Resume"
                                else -> "Start"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }

                    FilledTonalButton(
                        onClick = onRecordLap,
                        enabled = uiState.elapsedMillis > 0L,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("stopwatch_lap_button")
                    ) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Record lap")
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Lap")
                    }
                }
            }

            if (uiState.laps.isEmpty()) {
                item {
                    ChronoXCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No Laps Recorded",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Lap while timing to record split durations.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(uiState.laps, key = { it.lapNumber }) { lap ->
                    val isFastest = lap.lapNumber == fastestLapNumber
                    val isSlowest = lap.lapNumber == slowestLapNumber
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Lap ${lap.lapNumber}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isFastest || isSlowest) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isFastest) {
                                            EmeraldSleep.copy(alpha = 0.2f)
                                        } else {
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                                        }
                                    ) {
                                        Text(
                                            text = if (isFastest) "Fastest" else "Slowest",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isFastest) {
                                                EmeraldSleep
                                            } else {
                                                MaterialTheme.colorScheme.error
                                            },
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text(
                                    text = "+${formatStopwatchMillis(lap.lapDurationMillis)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = formatStopwatchMillis(lap.totalElapsedMillis),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

fun formatStopwatchMillis(millis: Long): String {
    val safe = millis.coerceAtLeast(0L)
    val centiseconds = (safe / 10L) % 100L
    val totalSeconds = safe / 1000L
    val seconds = totalSeconds % 60L
    val minutes = (totalSeconds / 60L) % 60L
    val hours = totalSeconds / 3600L
    return if (hours > 0) {
        "%d:%02d:%02d.%02d".format(hours, minutes, seconds, centiseconds)
    } else {
        "%02d:%02d.%02d".format(minutes, seconds, centiseconds)
    }
}
