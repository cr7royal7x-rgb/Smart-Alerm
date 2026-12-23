package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.alarm.AlarmReceiver
import com.example.alarm.AlarmRingingActivity
import com.example.alarm.AlarmService
import com.example.alarm.AlarmStateHolder
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.ClockScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SleepScreen
import com.example.ui.screens.StopwatchScreen
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.ChronoXTheme
import com.example.ui.viewmodel.AlarmViewModel
import com.example.ui.viewmodel.ClockViewModel
import com.example.ui.viewmodel.SleepSettingsViewModel
import com.example.ui.viewmodel.TimerStopwatchViewModel

object ChronoXRoutes {
    const val ROUTE_CLOCK = "clock"
    const val ROUTE_ALARMS = "alarms"
    const val ROUTE_TIMER = "timer"
    const val ROUTE_STOPWATCH = "stopwatch"
    const val ROUTE_SLEEP = "sleep"
    const val ROUTE_SETTINGS = "settings"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val mainTabs = listOf(
    NavTab(ChronoXRoutes.ROUTE_CLOCK, "Clock", Icons.Filled.AccessTime, Icons.Outlined.AccessTime),
    NavTab(ChronoXRoutes.ROUTE_ALARMS, "Alarms", Icons.Filled.Alarm, Icons.Outlined.Alarm),
    NavTab(ChronoXRoutes.ROUTE_TIMER, "Timer", Icons.Filled.HourglassTop, Icons.Outlined.HourglassTop),
    NavTab(ChronoXRoutes.ROUTE_STOPWATCH, "Stopwatch", Icons.Filled.Timer, Icons.Outlined.Timer),
    NavTab(ChronoXRoutes.ROUTE_SLEEP, "Sleep", Icons.Filled.Bedtime, Icons.Outlined.Bedtime)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as ChronoXApp).container

        setContent {
            val clockViewModel: ClockViewModel = viewModel(factory = ClockViewModel.factory(container))
            val alarmViewModel: AlarmViewModel = viewModel(factory = AlarmViewModel.factory(container))
            val timerStopwatchViewModel: TimerStopwatchViewModel = viewModel(
                factory = TimerStopwatchViewModel.factory(container)
            )
            val sleepSettingsViewModel: SleepSettingsViewModel = viewModel(
                factory = SleepSettingsViewModel.factory(container)
            )

            val settings by sleepSettingsViewModel.settings.collectAsStateWithLifecycle()

            ChronoXTheme(themeMode = settings.themeMode) {
                ChronoXAppRoot(
                    clockViewModel = clockViewModel,
                    alarmViewModel = alarmViewModel,
                    timerStopwatchViewModel = timerStopwatchViewModel,
                    sleepSettingsViewModel = sleepSettingsViewModel
                )
            }
        }
    }
}

@Composable
private fun ChronoXAppRoot(
    clockViewModel: ClockViewModel,
    alarmViewModel: AlarmViewModel,
    timerStopwatchViewModel: TimerStopwatchViewModel,
    sleepSettingsViewModel: SleepSettingsViewModel
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ChronoXRoutes.ROUTE_CLOCK

    val snackbarHostState = remember { SnackbarHostState() }

    val clockState by clockViewModel.uiState.collectAsStateWithLifecycle()
    val alarmState by alarmViewModel.uiState.collectAsStateWithLifecycle()
    val timerState by timerStopwatchViewModel.timerState.collectAsStateWithLifecycle()
    val stopwatchState by timerStopwatchViewModel.stopwatchState.collectAsStateWithLifecycle()
    val sleepState by sleepSettingsViewModel.sleepSchedule.collectAsStateWithLifecycle()
    val settings by sleepSettingsViewModel.settings.collectAsStateWithLifecycle()
    val activeRing by AlarmStateHolder.activeRing.collectAsStateWithLifecycle()

    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(alarmViewModel) {
        alarmViewModel.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val isTopLevelRoute = currentRoute != ChronoXRoutes.ROUTE_SETTINGS

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val openSettings: () -> Unit = {
        navController.navigate(ChronoXRoutes.ROUTE_SETTINGS) {
            launchSingleTop = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        mainTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(visible = activeRing != null) {
                        activeRing?.let { ring ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .clickable {
                                        val intent = Intent(context, AlarmRingingActivity::class.java).apply {
                                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                            putExtra(AlarmService.EXTRA_ALARM_ID, ring.alarmId)
                                            putExtra(AlarmService.EXTRA_LABEL, ring.label)
                                            putExtra(AlarmService.EXTRA_IS_TIMER, ring.isTimer)
                                            putExtra(AlarmService.EXTRA_IS_SLEEP_WAKE, ring.isSleepWake)
                                            putExtra(AlarmService.EXTRA_SNOOZE_MINUTES, ring.snoozeMinutes)
                                        }
                                        context.startActivity(intent)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "${ring.label} is ringing",
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(
                                        onClick = {
                                            context.sendBroadcast(
                                                Intent(context, AlarmReceiver::class.java).apply {
                                                    action = AlarmReceiver.ACTION_DISMISS
                                                    putExtra(AlarmReceiver.EXTRA_ALARM_ID, ring.alarmId)
                                                }
                                            )
                                        }
                                    ) {
                                        Text("Dismiss")
                                    }
                                }
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ChronoXRoutes.ROUTE_CLOCK,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ChronoXRoutes.ROUTE_CLOCK) {
                            ClockScreen(
                                uiState = clockState,
                                onAddWorldClock = clockViewModel::addWorldClock,
                                onRemoveWorldClock = clockViewModel::removeWorldClock,
                                onNavigateToAlarms = { navigateToTab(ChronoXRoutes.ROUTE_ALARMS) },
                                onNavigateToSettings = openSettings
                            )
                        }
                        composable(ChronoXRoutes.ROUTE_ALARMS) {
                            AlarmsScreen(
                                uiState = alarmState,
                                onSaveAlarm = alarmViewModel::saveAlarm,
                                onToggleAlarm = alarmViewModel::toggleAlarm,
                                onDeleteAlarm = alarmViewModel::deleteAlarm,
                                onClearSnooze = alarmViewModel::clearSnooze,
                                onNavigateToSettings = openSettings
                            )
                        }
                        composable(ChronoXRoutes.ROUTE_TIMER) {
                            TimerScreen(
                                uiState = timerState,
                                onSetDuration = timerStopwatchViewModel::setTimerDuration,
                                onSetLabel = timerStopwatchViewModel::setTimerLabel,
                                onStartOrResume = timerStopwatchViewModel::startOrResumeTimer,
                                onPause = timerStopwatchViewModel::pauseTimer,
                                onReset = timerStopwatchViewModel::resetTimer,
                                onAddOneMinute = timerStopwatchViewModel::addOneMinuteToTimer,
                                onNavigateToSettings = openSettings
                            )
                        }
                        composable(ChronoXRoutes.ROUTE_STOPWATCH) {
                            StopwatchScreen(
                                uiState = stopwatchState,
                                onStartOrResume = timerStopwatchViewModel::startOrResumeStopwatch,
                                onPause = timerStopwatchViewModel::pauseStopwatch,
                                onReset = timerStopwatchViewModel::resetStopwatch,
                                onRecordLap = timerStopwatchViewModel::recordLap,
                                onNavigateToSettings = openSettings
                            )
                        }
                        composable(ChronoXRoutes.ROUTE_SLEEP) {
                            SleepScreen(
                                sleepState = sleepState,
                                settings = settings,
                                onUpdateSleep = sleepSettingsViewModel::updateSleepSchedule,
                                onNavigateToSettings = openSettings
                            )
                        }
                        composable(ChronoXRoutes.ROUTE_SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                viewModel = sleepSettingsViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
