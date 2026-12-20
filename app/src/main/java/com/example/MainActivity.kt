package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.PlannerTab
import com.example.data.ScheduleEngine
import com.example.data.StudyMode
import com.example.notifications.NotificationHelper
import com.example.ui.PlannerUiState
import com.example.ui.PlannerViewModel
import com.example.ui.components.AmbientBackground
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.SettingsBottomSheet
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.ReproPlannerTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val app = application as ReproPlannerApp
        setContent {
            val vm: PlannerViewModel = viewModel(
                factory = PlannerViewModel.Factory(app.repository)
            )
            val state by vm.uiState.collectAsStateWithLifecycle()

            ReproPlannerTheme(mode = state.settings.mode) {
                PlannerAppShell(
                    state = state,
                    vm = vm,
                    canScheduleExactAlarms = { app.notificationScheduler.canScheduleExact() }
                )
            }
        }
    }
}

@Composable
private fun PlannerAppShell(
    state: PlannerUiState,
    vm: PlannerViewModel,
    canScheduleExactAlarms: () -> Boolean
) {
    val context = LocalContext.current
    val p = PlannerTheme.palette
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var hasNotifPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (granted) {
            vm.rescheduleNotificationsOnPermissionGranted()
            scope.launch { snackbarHostState.showSnackbar("تم تفعيل إشعارات المحاضرات بنجاح") }
        }
    }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    BackHandler(enabled = state.isSettingsOpen || state.activeTab != PlannerTab.TASKS) {
        if (state.isSettingsOpen) {
            vm.closeSettings()
        } else {
            vm.selectTab(PlannerTab.TASKS)
        }
    }

    AmbientBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 700.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        PlannerBottomNavBar(
                            activeTab = state.activeTab,
                            onSelectTab = vm::selectTab
                        )
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        PlannerNavigationRail(
                            activeTab = state.activeTab,
                            onSelectTab = vm::selectTab,
                            modifier = Modifier
                                .fillMaxHeight()
                                .windowInsetsPadding(WindowInsets.navigationBars)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(top = innerPadding.calculateTopPadding()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 760.dp)
                        ) {
                            TopHeaderBar(
                                mode = state.settings.mode,
                                soundMuted = state.settings.soundMuted,
                                notifEnabled = state.settings.notificationsEnabled && hasNotifPermission,
                                onSelectMode = vm::switchMode,
                                onToggleSound = vm::toggleSoundMuted,
                                onOpenSettings = {
                                    hasNotifPermission = NotificationHelper.hasNotificationPermission(context)
                                    vm.openSettings()
                                }
                            )
                        }

                        if (state.isLoading) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = p.modeColor)
                            }
                        } else {
                            val contentBottom = PaddingValues(bottom = innerPadding.calculateBottomPadding())
                            val dayStats = ScheduleEngine.getDayStats(state.activeDay, state.lecturesById)

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .widthIn(max = 760.dp)
                                    .weight(1f)
                            ) {
                                when (state.activeTab) {
                                    PlannerTab.TASKS -> TasksScreen(
                                        day = state.activeDay,
                                        dayStats = dayStats,
                                        dayIndex = state.safeDayIndex,
                                        totalDays = state.schedule.size.coerceAtLeast(1),
                                        lecturesById = state.lecturesById,
                                        expandedMainCards = state.expandedMainCards,
                                        openSubtasks = state.openSubtasks,
                                        doneSectionCollapsed = state.doneSectionCollapsed,
                                        onStepDay = vm::stepDay,
                                        onToggleMainCard = vm::toggleMainCard,
                                        onToggleSubtasks = vm::toggleSubtasks,
                                        onToggleStep = vm::toggleStep,
                                        onMarkAllToggle = vm::toggleMarkAllLecture,
                                        onToggleDoneSection = vm::toggleDoneSection,
                                        contentPadding = contentBottom
                                    )

                                    PlannerTab.TIMETABLE -> TimetableScreen(
                                        day = state.activeDay,
                                        dayStats = dayStats,
                                        dayIndex = state.safeDayIndex,
                                        totalDays = state.schedule.size.coerceAtLeast(1),
                                        layout = state.timetableLayout,
                                        onSelectLayout = vm::selectTimetableLayout,
                                        onStepDay = vm::stepDay,
                                        contentPadding = contentBottom
                                    )

                                    PlannerTab.CALENDAR -> CalendarScreen(
                                        schedule = state.schedule,
                                        lecturesById = state.lecturesById,
                                        activeDayIndex = state.safeDayIndex,
                                        calendarMode = state.calendarMode,
                                        onSelectMode = vm::selectCalendarMode,
                                        onOpenDay = vm::openDay,
                                        contentPadding = contentBottom
                                    )

                                    PlannerTab.STATS -> StatsScreen(
                                        schedule = state.schedule,
                                        lectures = state.lectures,
                                        lecturesById = state.lecturesById,
                                        activeDayIndex = state.safeDayIndex,
                                        dayStats = dayStats,
                                        openStatsSubjects = state.openStatsSubjects,
                                        onToggleSubjectAccordion = vm::toggleSubjectAccordion,
                                        contentPadding = contentBottom
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (state.isSettingsOpen) {
        SettingsBottomSheet(
            settings = state.settings,
            hasNotificationPermission = hasNotifPermission,
            canScheduleExactAlarms = canScheduleExactAlarms(),
            onRequestNotificationPermission = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onRebuildSchedule = { s, e, ns, ne ->
                vm.rebuildSchedule(s, e, ns, ne)
                scope.launch { snackbarHostState.showSnackbar("تم تحديث الجدول وإعادة جدولة الإشعارات") }
            },
            onResetAll = {
                vm.resetAll()
                scope.launch { snackbarHostState.showSnackbar("تمت إعادة ضبط التقدم والجدول") }
            },
            onUpdateNotificationSettings = vm::updateNotificationSettings,
            onSendTestNotification = {
                scope.launch { snackbarHostState.showSnackbar("تم إرسال إشعار تجريبي") }
            },
            onDismiss = vm::closeSettings
        )
    }
}

@Composable
private fun TopHeaderBar(
    mode: StudyMode,
    soundMuted: Boolean,
    notifEnabled: Boolean,
    onSelectMode: (StudyMode) -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val p = PlannerTheme.palette
    val modeIcon = when (mode) {
        StudyMode.NORMAL -> Icons.Rounded.Spa
        StudyMode.COMPRESSED -> Icons.Rounded.Bolt
        StudyMode.ULTRA -> Icons.Rounded.LocalFireDepartment
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(p.modeBg)
                        .border(1.dp, p.borderStrong, RoundedCornerShape(13.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = p.modeColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.brand_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = p.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = mode.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("sound_toggle_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(p.surface)
                            .border(1.dp, p.border, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (soundMuted) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                            contentDescription = stringResource(
                                if (soundMuted) R.string.cd_sound_off else R.string.cd_sound_on
                            ),
                            tint = if (soundMuted) p.textSecondary else p.modeColor,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("settings_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(p.surface)
                            .border(1.dp, p.border, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                            tint = p.text,
                            modifier = Modifier.size(19.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (notifEnabled) p.modeColor else Color(0xFFF59E0B))
                        )
                    }
                }
            }
        }

        // Mode switcher pill bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = CircleShape,
            color = p.surface,
            border = BorderStroke(1.dp, p.border)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StudyMode.entries.forEach { item ->
                    val active = item == mode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .background(if (active) p.modeColor else Color.Transparent)
                            .clickable { onSelectMode(item) }
                            .padding(vertical = 8.dp)
                            .testTag("mode_btn_${item.key}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.labelAr,
                            color = if (active) p.watchText else p.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

private data class NavItemSpec(
    val tab: PlannerTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavItemSpec(PlannerTab.TASKS, "مهام اليوم", Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt),
    NavItemSpec(PlannerTab.TIMETABLE, "Timetable", Icons.Rounded.Schedule, Icons.Outlined.Schedule),
    NavItemSpec(PlannerTab.CALENDAR, "Calendar", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    NavItemSpec(PlannerTab.STATS, "الإحصائيات", Icons.Rounded.BarChart, Icons.Outlined.BarChart)
)

@Composable
private fun PlannerBottomNavBar(
    activeTab: PlannerTab,
    onSelectTab: (PlannerTab) -> Unit
) {
    val p = PlannerTheme.palette
    NavigationBar(
        containerColor = p.surface.copy(alpha = 0.96f),
        tonalElevation = 0.dp,
        windowInsets = WindowInsets.navigationBars
    ) {
        NAV_ITEMS.forEach { item ->
            val selected = item.tab == activeTab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(item.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label,
                        modifier = Modifier.size(22.dp)
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = p.modeColor,
                    selectedTextColor = p.modeColor,
                    unselectedIconColor = p.textSecondary,
                    unselectedTextColor = p.textSecondary,
                    indicatorColor = p.modeBg
                ),
                modifier = Modifier.testTag("nav_tab_${item.tab.key}")
            )
        }
    }
}

@Composable
private fun PlannerNavigationRail(
    activeTab: PlannerTab,
    onSelectTab: (PlannerTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    NavigationRail(
        containerColor = p.surface.copy(alpha = 0.96f),
        modifier = modifier
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        NAV_ITEMS.forEach { item ->
            val selected = item.tab == activeTab
            NavigationRailItem(
                selected = selected,
                onClick = { onSelectTab(item.tab) },
                icon = {
                    Icon(
                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        maxLines = 1
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = p.modeColor,
                    selectedTextColor = p.modeColor,
                    unselectedIconColor = p.textSecondary,
                    unselectedTextColor = p.textSecondary,
                    indicatorColor = p.modeBg
                )
            )
        }
    }
}
