package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.alarm.AlarmTimeCalculator
import com.example.data.local.WorldCitiesCatalog
import com.example.data.local.WorldCityOption
import com.example.data.local.WorldClockEntity
import com.example.ui.components.ChronoXCard
import com.example.ui.components.ChronoXHeroGlowSurface
import com.example.ui.components.ChronoXTopBar
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OutfitFontFamily
import com.example.ui.viewmodel.ClockUiState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

@Composable
fun ClockScreen(
    uiState: ClockUiState,
    onAddWorldClock: (String, String, String) -> Unit,
    onRemoveWorldClock: (Int) -> Unit,
    onNavigateToAlarms: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCityPicker by remember { mutableStateOf(false) }
    val now = uiState.nowMillis
    val use24h = uiState.settings.use24HourFormat
    val showSeconds = uiState.settings.showSecondsOnClock

    val mainTimeText = remember(now, use24h) {
        val pattern = if (use24h) "HH:mm" else "h:mm"
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date(now))
    }
    val secondsText = remember(now) {
        SimpleDateFormat("ss", Locale.getDefault()).format(Date(now))
    }
    val amPmText = remember(now, use24h) {
        if (use24h) "" else SimpleDateFormat("a", Locale.getDefault()).format(Date(now)).uppercase()
    }
    val dateText = remember(now) {
        SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault()).format(Date(now))
    }
    val localZoneName = remember {
        val tz = TimeZone.getDefault()
        tz.getDisplayName(tz.inDaylightTime(Date()), TimeZone.SHORT)
    }

    Column(modifier = modifier.fillMaxSize()) {
        ChronoXTopBar(
            title = "ChronoX",
            subtitle = "Local time • $localZoneName",
            onSettingsClick = onNavigateToSettings
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("clock_list"),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Live Digital Clock Card
            item {
                ChronoXHeroGlowSurface {
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = mainTimeText,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 62.sp,
                            lineHeight = 66.sp,
                            letterSpacing = (-2).sp,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1
                        )
                        if (showSeconds || !use24h) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Column(
                                modifier = Modifier.padding(bottom = 8.dp),
                                horizontalAlignment = Alignment.Start
                            ) {
                                if (!use24h) {
                                    Text(
                                        text = amPmText,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                if (showSeconds) {
                                    Text(
                                        text = ":$secondsText",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 22.sp,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Next Alarm Countdown Badge
                    val nextAlarm = uiState.nextAlarm
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (nextAlarm != null) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onNavigateToAlarms)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (nextAlarm != null) Icons.Rounded.Alarm else Icons.Rounded.AlarmOff,
                                contentDescription = null,
                                tint = if (nextAlarm != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            if (nextAlarm != null) {
                                val countdown = AlarmTimeCalculator.formatCountdown(nextAlarm.triggerAtMillis, now)
                                val triggerStr = AlarmTimeCalculator.formatTriggerTimestamp(
                                    nextAlarm.triggerAtMillis,
                                    use24h
                                )
                                Text(
                                    text = "${nextAlarm.label} in $countdown ($triggerStr)",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            } else {
                                Text(
                                    text = "No upcoming alarms • Tap to set",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // World Clock Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "World Clock",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    FilledTonalButton(
                        onClick = { showCityPicker = true },
                        modifier = Modifier.testTag("add_city_button")
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Add City")
                    }
                }
            }

            if (uiState.worldClocks.isEmpty()) {
                item {
                    ChronoXCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Track global time zones",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Tap Add City or pick a quick hub below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                val quickCities = listOf(
                                    WorldCityOption("London", "United Kingdom", "Europe/London"),
                                    WorldCityOption("New York", "United States", "America/New_York"),
                                    WorldCityOption("Tokyo", "Japan", "Asia/Tokyo"),
                                    WorldCityOption("Dubai", "UAE", "Asia/Dubai")
                                )
                                items(quickCities) { city ->
                                    AssistChip(
                                        onClick = {
                                            onAddWorldClock(city.cityName, city.countryName, city.zoneId)
                                        },
                                        label = { Text("+ ${city.cityName}") },
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(uiState.worldClocks, key = { it.id }) { clock ->
                    WorldClockCard(
                        clock = clock,
                        nowMillis = now,
                        use24Hour = use24h,
                        onRemove = { onRemoveWorldClock(clock.id) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showCityPicker) {
        WorldCityPickerSheet(
            existingZoneCities = uiState.worldClocks.map { it.cityName to it.zoneId }.toSet(),
            use24Hour = use24h,
            nowMillis = now,
            onDismiss = { showCityPicker = false },
            onSelectCity = { city ->
                onAddWorldClock(city.cityName, city.countryName, city.zoneId)
                showCityPicker = false
            }
        )
    }
}

@Composable
private fun WorldClockCard(
    clock: WorldClockEntity,
    nowMillis: Long,
    use24Hour: Boolean,
    onRemove: () -> Unit
) {
    val tz = remember(clock.zoneId) { TimeZone.getTimeZone(clock.zoneId) }
    val localTz = remember { TimeZone.getDefault() }

    val formattedTime = remember(nowMillis, use24Hour, clock.zoneId) {
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        SimpleDateFormat(pattern, Locale.getDefault()).apply { timeZone = tz }.format(Date(nowMillis))
    }

    val cityHour = remember(nowMillis, clock.zoneId) {
        Calendar.getInstance(tz).apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
    }
    val isDaytime = cityHour in 6..18

    val relativeOffsetText = remember(nowMillis, clock.zoneId) {
        val diffMs = tz.getOffset(nowMillis) - localTz.getOffset(nowMillis)
        val diffMinutes = diffMs / 60_000
        val hours = diffMinutes / 60
        val mins = kotlin.math.abs(diffMinutes % 60)

        val cityCal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val localCal = Calendar.getInstance(localTz).apply { timeInMillis = nowMillis }
        val dayDiff = cityCal.get(Calendar.DAY_OF_YEAR) - localCal.get(Calendar.DAY_OF_YEAR)
        val dayLabel = when {
            dayDiff == 0 -> "Today"
            dayDiff == 1 || dayDiff < -300 -> "Tomorrow"
            else -> "Yesterday"
        }

        val offsetStr = when {
            diffMinutes == 0 -> "Same time"
            mins == 0 -> if (hours > 0) "+${hours}h" else "${hours}h"
            else -> {
                val sign = if (diffMinutes > 0) "+" else "-"
                "$sign${kotlin.math.abs(hours)}h ${mins}m"
            }
        }
        "$dayLabel • $offsetStr"
    }

    ChronoXCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDaytime) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isDaytime) Icons.Outlined.WbSunny else Icons.Outlined.NightsStay,
                    contentDescription = if (isDaytime) "Daytime" else "Nighttime",
                    tint = if (isDaytime) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = clock.cityName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${clock.countryName} • $relativeOffsetText",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = formattedTime,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            IconButton(
                onClick = onRemove,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Remove ${clock.cityName}",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WorldCityPickerSheet(
    existingZoneCities: Set<Pair<String, String>>,
    use24Hour: Boolean,
    nowMillis: Long,
    onDismiss: () -> Unit,
    onSelectCity: (WorldCityOption) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }

    val filteredCities = remember(query, existingZoneCities) {
        WorldCitiesCatalog.cities.filter { city ->
            val notAdded = (city.cityName to city.zoneId) !in existingZoneCities
            val matches = query.isBlank() ||
                city.cityName.contains(query, ignoreCase = true) ||
                city.countryName.contains(query, ignoreCase = true) ||
                city.zoneId.contains(query, ignoreCase = true)
            notAdded && matches
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text("Add World City", style = MaterialTheme.typography.headlineSmall)
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search city or country...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    AnimatedVisibility(visible = query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("world_city_search_input")
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredCities, key = { it.cityName + it.zoneId }) { city ->
                    val tz = TimeZone.getTimeZone(city.zoneId)
                    val pattern = if (use24Hour) "HH:mm" else "h:mm a"
                    val cityTime = SimpleDateFormat(pattern, Locale.getDefault())
                        .apply { timeZone = tz }
                        .format(Date(nowMillis))

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectCity(city) }
                            .testTag("city_option_${city.cityName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(city.cityName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    city.countryName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = cityTime,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
