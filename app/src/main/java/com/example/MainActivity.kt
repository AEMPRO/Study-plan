package com.example

import android.Manifest
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerSnapDistance
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.DateUtils
import com.example.data.PlannerTab
import com.example.data.StepKey
import com.example.notifications.NotificationHelper
import com.example.ui.PlannerViewModel
import com.example.ui.components.AmebroCompanyLogo
import com.example.ui.components.AppBrandLogo
import com.example.ui.components.FloatingFocusOrb
import com.example.ui.components.StudioMotion
import com.example.ui.screens.AddEditLectureDialog
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ConfirmResetDialog
import com.example.ui.screens.InfoExplanationDialog
import com.example.ui.screens.QuestionsScreen
import com.example.ui.screens.RequirementsScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.SmartRescheduleDialog
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TimetableScreen
import com.example.ui.screens.VideoPlayerModal
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.ReproPlannerTheme
import com.example.ui.theme.SplashThemeCache
import com.example.ui.theme.buildAppPalette
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

private data class NavTabSpec(
    val tab: PlannerTab,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val labelRes: Int
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val cachedSettings = SplashThemeCache.readSettings(this)
        setTheme(AppIconManager.themeResFor(cachedSettings.accentColor))
        super.onCreate(savedInstanceState)
        val initialPalette = buildAppPalette(
            style = cachedSettings.themeStyle,
            accent = cachedSettings.accentColor,
            isDark = cachedSettings.isDarkMode
        )
        window.setBackgroundDrawable(ColorDrawable(initialPalette.ground.toArgb()))
        val initBarStyle = if (cachedSettings.isDarkMode) {
            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = initBarStyle, navigationBarStyle = initBarStyle)
        setContent {
            PlannerRoot()
        }
    }

    override fun onResume() {
        super.onResume()
        AppIconManager.clearBackgroundSyncSuppression()
    }

    override fun onStop() {
        super.onStop()
        val isInteractive = getSystemService(PowerManager::class.java)?.isInteractive ?: true
        if (!isChangingConfigurations && isInteractive) {
            AppIconManager.flushPendingLauncherIcon(applicationContext)
        }
    }
}

@Composable
private fun PlannerRoot(vm: PlannerViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var hasNotifPermission by remember { mutableStateOf(NotificationHelper.hasNotificationPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (granted) {
            vm.showToast("تم تفعيل الإشعارات المخصصة بنجاح ✓")
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = vm.exportBackupJson()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    vm.showToast("تم تصدير النسخة الاحتياطية بنجاح ✓")
                }.onFailure {
                    vm.showToast("تعذّر حفظ ملف النسخة الاحتياطية")
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    if (!raw.isNullOrBlank()) {
                        vm.importBackupJson(raw)
                    }
                }.onFailure {
                    vm.showToast("تعذّر فتح ملف النسخة الاحتياطية")
                }
            }
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    BackHandler(enabled = !state.showSplash && (drawerState.isOpen || state.showRequirements || state.currentTab != PlannerTab.TASKS)) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            state.showRequirements -> vm.setShowRequirements(false)
            state.currentTab != PlannerTab.TASKS -> vm.selectTab(PlannerTab.TASKS)
        }
    }

    ReproPlannerTheme(
        themeStyle = state.settings.themeStyle,
        accentColor = state.settings.accentColor,
        isDarkMode = state.settings.isDarkMode
    ) {
        val p = PlannerTheme.palette
        val activity = context as? ComponentActivity
        LaunchedEffect(
            state.settings.isDarkMode,
            state.settings.themeStyle,
            state.settings.accentColor,
            state.settings.soundMuted,
            state.settings.soundPack,
            state.settings.mutedEffectsCsv,
            state.settings.effectPacksJson
        ) {
            SplashThemeCache.writeSettings(context, state.settings)
            com.example.audio.SoundEffects.isMuted = state.settings.soundMuted
            com.example.audio.SoundEffects.activePack = state.settings.soundPack
            com.example.audio.SoundEffects.mutedEffects = state.settings.mutedEffectsSet
            com.example.audio.SoundEffects.effectPacks = state.settings.effectPacksMap
        }
        LaunchedEffect(state.settings.isDarkMode) {
            AppIconManager.applyNightMode(context, state.settings.isDarkMode)
        }
        LaunchedEffect(p.ground, state.settings.isDarkMode) {
            activity?.let { act ->
                act.window.setBackgroundDrawable(ColorDrawable(p.ground.toArgb()))
                val barStyle = if (state.settings.isDarkMode) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                act.enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }
        }
        val examDaysLeft = remember(state.settings.examDate) {
            val todayMs = DateUtils.parseDate(DateUtils.todayStr()).timeInMillis
            val examMs = DateUtils.parseDate(state.settings.examDate).timeInMillis
            TimeUnit.MILLISECONDS.toDays(examMs - todayMs).toInt().coerceAtLeast(0)
        }
        val navItems = remember {
            listOf(
                NavTabSpec(PlannerTab.TASKS, Icons.Rounded.TaskAlt, Icons.Outlined.TaskAlt, R.string.nav_tasks),
                NavTabSpec(PlannerTab.TIMETABLE, Icons.Rounded.Schedule, Icons.Outlined.Schedule, R.string.nav_timetable),
                NavTabSpec(PlannerTab.CALENDAR, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth, R.string.nav_calendar),
                NavTabSpec(PlannerTab.QUESTIONS, Icons.Rounded.Quiz, Icons.Outlined.Quiz, R.string.nav_questions),
                NavTabSpec(PlannerTab.STATS, Icons.Rounded.Analytics, Icons.Outlined.Analytics, R.string.nav_stats)
            )
        }

        Box(modifier = Modifier.fillMaxSize().background(p.ground)) {
            if (!state.showSplash) {
                // Keep drawer + pager mounted so opening/closing Requirements is instant and preserves scroll/tab state.
                // Wrap drawer in opposite direction (LTR) so it opens from the LEFT side in Arabic RTL,
                // while keeping all sheet & screen content properly RTL.
                val appLayoutDir = LocalLayoutDirection.current
                val oppositeDir = if (appLayoutDir == LayoutDirection.Rtl) LayoutDirection.Ltr else LayoutDirection.Rtl
                CompositionLocalProvider(LocalLayoutDirection provides oppositeDir) {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    gesturesEnabled = !state.showSplash,
                    drawerContent = {
                        CompositionLocalProvider(LocalLayoutDirection provides appLayoutDir) {
                        ModalDrawerSheet(
                            drawerContainerColor = p.surface,
                            drawerContentColor = p.onSurface,
                            modifier = Modifier
                                .widthIn(max = 310.dp)
                                .fillMaxHeight()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .windowInsetsPadding(WindowInsets.safeDrawing)
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Brand Header inside Side Drawer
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
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(p.surfaceAlt),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            AppBrandLogo(accentColor = p.primary, size = 34.dp)
                                        }
                                        Column {
                                            Text(
                                                text = "Study Planner",
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    color = p.onSurface,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "باقي $examDaysLeft يوم • ${state.settings.examDate}",
                                                style = MonoBadgeStyle.copy(
                                                    fontSize = 10.sp,
                                                    color = p.primary,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }
                                    IconButton(onClick = {
                                        com.example.audio.SoundEffects.playTap()
                                        scope.launch { drawerState.close() }
                                    }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق القائمة", tint = p.onSurfaceMuted)
                                    }
                                }

                                HorizontalDivider(color = p.border)

                                // Quick actions: Settings + Dark/Light Mode inside Side Drawer
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            scope.launch { drawerState.close() }
                                            vm.setShowSettings(true)
                                        }
                                        .testTag("drawer_settings_button"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = p.primarySoft,
                                    border = BorderStroke(1.dp, p.primary.copy(alpha = 0.45f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(Icons.Rounded.Settings, contentDescription = null, tint = p.primary, modifier = Modifier.size(21.dp))
                                        Column {
                                            Text(
                                                text = "الإعدادات والثيم والإشعارات",
                                                style = MaterialTheme.typography.titleSmall.copy(color = p.primary, fontWeight = FontWeight.Bold)
                                            )
                                            Text(
                                                text = "تغيير الثيم، لون الأيقونة، إضافة محاضرة، كتم الصوت",
                                                style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 9.5.sp)
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(onClick = vm::toggleDarkMode)
                                        .testTag("drawer_theme_toggle"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = p.surfaceAlt,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (state.settings.isDarkMode) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                                contentDescription = null,
                                                tint = p.secondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = if (state.settings.isDarkMode) "التبديل إلى الوضع النهاري" else "التبديل إلى الوضع الليلي",
                                                style = MaterialTheme.typography.labelMedium.copy(color = p.onSurface)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = p.border)

                                // Navigation Tabs
                                Text(
                                    text = "الأقسام",
                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted),
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    navItems.forEach { spec ->
                                        val selected = state.currentTab == spec.tab
                                        NavigationDrawerItem(
                                            selected = selected,
                                            onClick = {
                                                vm.selectTab(spec.tab)
                                                scope.launch { drawerState.close() }
                                            },
                                            icon = {
                                                Icon(
                                                    if (selected) spec.selectedIcon else spec.unselectedIcon,
                                                    contentDescription = stringResource(spec.labelRes)
                                                )
                                            },
                                            label = { Text(stringResource(spec.labelRes)) },
                                            colors = NavigationDrawerItemDefaults.colors(
                                                selectedContainerColor = p.primarySoft,
                                                selectedIconColor = p.primary,
                                                selectedTextColor = p.primary,
                                                unselectedIconColor = p.onSurfaceMuted,
                                                unselectedTextColor = p.onSurface
                                            ),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                    }
                                    NavigationDrawerItem(
                                        selected = false,
                                        onClick = {
                                            scope.launch { drawerState.close() }
                                            vm.setShowRequirements(true)
                                        },
                                        icon = { Icon(Icons.Outlined.Checklist, contentDescription = null) },
                                        label = { Text("متطلبات التطبيق") },
                                        colors = NavigationDrawerItemDefaults.colors(
                                            unselectedIconColor = p.onSurfaceMuted,
                                            unselectedTextColor = p.onSurface
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.weight(1f))

                                // Footer Company Branding
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AmebroCompanyLogo(
                                        accentColor = p.primary,
                                        textColor = p.onSurfaceMuted,
                                        fontSizeSp = 16f
                                    )
                                }
                            }
                        }
                        }
                    }
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides appLayoutDir) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useNavRail = maxWidth >= 700.dp

                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useNavRail) {
                                Row(modifier = Modifier.fillMaxHeight()) {
                                    NavigationRail(
                                        containerColor = p.surface,
                                        contentColor = p.onSurface,
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .windowInsetsPadding(WindowInsets.safeDrawing)
                                            .padding(vertical = 8.dp),
                                        header = {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(44.dp)
                                                        .clip(RoundedCornerShape(13.dp))
                                                        .background(p.surfaceAlt)
                                                        .clickable {
                                                            com.example.audio.SoundEffects.playSheetOpen()
                                                            scope.launch { drawerState.open() }
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    AppBrandLogo(accentColor = p.primary, size = 32.dp)
                                                }
                                            }
                                        }
                                    ) {
                                        Spacer(modifier = Modifier.weight(0.35f))
                                        navItems.forEach { spec ->
                                            val selected = state.currentTab == spec.tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { vm.selectTab(spec.tab) },
                                                icon = {
                                                    Icon(
                                                        if (selected) spec.selectedIcon else spec.unselectedIcon,
                                                        contentDescription = stringResource(spec.labelRes)
                                                    )
                                                },
                                                label = { Text(stringResource(spec.labelRes), maxLines = 1, fontSize = 11.sp) },
                                                colors = NavigationRailItemDefaults.colors(
                                                    selectedIconColor = p.primary,
                                                    selectedTextColor = p.primary,
                                                    indicatorColor = p.primarySoft,
                                                    unselectedIconColor = p.onSurfaceMuted,
                                                    unselectedTextColor = p.onSurfaceMuted
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(onClick = vm::toggleDarkMode) {
                                            Icon(
                                                imageVector = if (state.settings.isDarkMode) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                                contentDescription = stringResource(R.string.cd_theme_toggle),
                                                tint = p.primary
                                            )
                                        }
                                        IconButton(onClick = { vm.setShowSettings(true) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.Settings,
                                                contentDescription = "الإعدادات",
                                                tint = p.onSurfaceMuted
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    VerticalDivider(color = p.border, thickness = 1.dp)
                                }
                            }

                            Scaffold(
                                modifier = Modifier.weight(1f).fillMaxSize(),
                                containerColor = p.ground,
                                contentWindowInsets = WindowInsets(0),
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                topBar = {
                                    // Slim top strip cleanly below the status/notification bar
                                    if (!useNavRail) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .windowInsetsPadding(WindowInsets.statusBars)
                                                .padding(start = 12.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(38.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable(onClick = vm::toggleDarkMode)
                                                        .testTag("top_theme_toggle"),
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = p.surface,
                                                    border = BorderStroke(1.dp, p.border)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        AnimatedContent(
                                                            targetState = state.settings.isDarkMode,
                                                            transitionSpec = {
                                                                (fadeIn(tween(80)) + scaleIn(initialScale = 0.85f)) togetherWith
                                                                    (fadeOut(tween(65)) + scaleOut(targetScale = 0.85f))
                                                            },
                                                            label = "topThemeIcon"
                                                        ) { dark ->
                                                            Icon(
                                                                imageVector = if (dark) Icons.Outlined.WbSunny else Icons.Outlined.Bedtime,
                                                                contentDescription = stringResource(R.string.cd_theme_toggle),
                                                                tint = p.primary,
                                                                modifier = Modifier.size(20.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = stringResource(navItems.first { it.tab == state.currentTab }.labelRes),
                                                    style = MaterialTheme.typography.titleSmall.copy(
                                                        color = p.onSurfaceMuted,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        com.example.audio.SoundEffects.playSheetOpen()
                                                        scope.launch { drawerState.open() }
                                                    }
                                                    .testTag("open_side_drawer_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                color = p.surface,
                                                border = BorderStroke(1.dp, p.border)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Menu,
                                                        contentDescription = "فتح القائمة الجانبية",
                                                        tint = p.primary,
                                                        modifier = Modifier.size(21.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                },
                                bottomBar = {
                                    if (!useNavRail) {
                                        Surface(color = p.surface) {
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .windowInsetsPadding(WindowInsets.navigationBars)
                                            ) {
                                                HorizontalDivider(color = p.border, thickness = 1.dp)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 6.dp, vertical = 6.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    navItems.forEach { spec ->
                                                        val selected = state.currentTab == spec.tab
                                                        val tabBg by animateColorAsState(
                                                            targetValue = if (selected) p.primarySoft else Color.Transparent,
                                                            animationSpec = tween(70),
                                                            label = "navBg"
                                                        )
                                                        val tabFg by animateColorAsState(
                                                            targetValue = if (selected) p.primary else p.onSurfaceMuted,
                                                            animationSpec = tween(70),
                                                            label = "navFg"
                                                        )
                                                        val iconScale by animateFloatAsState(
                                                            targetValue = if (selected) 1.08f else 1f,
                                                            animationSpec = StudioMotion.snappySpring(),
                                                            label = "navScale"
                                                        )
                                                        Column(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .background(tabBg)
                                                                .clickable { vm.selectTab(spec.tab) }
                                                                .padding(vertical = 7.dp)
                                                                .testTag("nav_${spec.tab.key}"),
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = if (selected) spec.selectedIcon else spec.unselectedIcon,
                                                                contentDescription = stringResource(spec.labelRes),
                                                                tint = tabFg,
                                                                modifier = Modifier
                                                                    .size(21.dp)
                                                                    .graphicsLayer {
                                                                        scaleX = iconScale
                                                                        scaleY = iconScale
                                                                    }
                                                            )
                                                            Text(
                                                                text = stringResource(spec.labelRes),
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    color = tabFg,
                                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                                    fontSize = 10.sp
                                                                ),
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                val tabs = remember { PlannerTab.entries }
                                val pagerState = rememberPagerState(
                                    initialPage = tabs.indexOf(state.currentTab).coerceAtLeast(0),
                                    pageCount = { tabs.size }
                                )
                                val easySwipeFling = PagerDefaults.flingBehavior(
                                    state = pagerState,
                                    pagerSnapDistance = PagerSnapDistance.atMost(1),
                                    snapPositionalThreshold = 0.14f,
                                    snapAnimationSpec = tween(durationMillis = 135, easing = StudioMotion.EaseOut)
                                )

                                // Sync ViewModel -> Pager cleanly without ever fighting an active user swipe
                                var isProgrammaticScroll by remember { mutableStateOf(false) }
                                var lastSwipedPage by remember { mutableStateOf(pagerState.settledPage) }
                                LaunchedEffect(state.currentTab) {
                                    val target = tabs.indexOf(state.currentTab).coerceAtLeast(0)
                                    if (target == lastSwipedPage && pagerState.settledPage == target) return@LaunchedEffect
                                    if (pagerState.isScrollInProgress) return@LaunchedEffect
                                    val diff = kotlin.math.abs(pagerState.currentPage - target)
                                    if (diff > 0) {
                                        isProgrammaticScroll = true
                                        try {
                                            if (diff > 1) {
                                                pagerState.scrollToPage(target)
                                            } else {
                                                pagerState.animateScrollToPage(
                                                    page = target,
                                                    animationSpec = tween(durationMillis = 120, easing = StudioMotion.EaseOut)
                                                )
                                            }
                                            lastSwipedPage = target
                                        } finally {
                                            isProgrammaticScroll = false
                                        }
                                    } else {
                                        lastSwipedPage = target
                                    }
                                }

                                // Sync Pager -> ViewModel once settled (never ping-pongs or snaps back mid-gesture)
                                val currentTabState by rememberUpdatedState(state.currentTab)
                                LaunchedEffect(pagerState) {
                                    snapshotFlow { pagerState.settledPage }.collect { page ->
                                        lastSwipedPage = page
                                        if (!isProgrammaticScroll) {
                                            val swipedTab = tabs.getOrNull(page)
                                            if (swipedTab != null && swipedTab != currentTabState) {
                                                vm.selectTab(swipedTab)
                                            }
                                        }
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                        .then(
                                            if (useNavRail) {
                                                Modifier.windowInsetsPadding(WindowInsets.statusBars)
                                            } else Modifier
                                        ),
                                    contentAlignment = Alignment.TopCenter
                                ) {
                                    HorizontalPager(
                                        state = pagerState,
                                        flingBehavior = easySwipeFling,
                                        beyondViewportPageCount = 1,
                                        key = { tabs[it].key },
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .widthIn(max = if (useNavRail) 1140.dp else 760.dp)
                                            .then(
                                                if (useNavRail) Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                else Modifier
                                            )
                                    ) { page ->
                                        when (tabs[page]) {
                                            PlannerTab.TASKS -> TasksScreen(
                                                schedule = state.schedule,
                                                lectures = state.lectures,
                                                settings = state.settings,
                                                activeDayIndex = state.activeDayIndex,
                                                overdueLectures = state.overdueLectures,
                                                activeFocusId = state.activeFocusId,
                                                pomoSecondsLeft = state.pomoSecondsLeft,
                                                pomoTotalSeconds = state.pomoTotalSeconds,
                                                pomoRunning = state.pomoRunning,
                                                onSelectDayIndex = vm::selectDayIndex,
                                                onJumpToday = vm::jumpToday,
                                                onToggleKpi = vm::toggleKpiVisible,
                                                onSwitchMode = vm::switchMode,
                                                onSetVideoSpeed = vm::setVideoSpeed,
                                                onToggleStep = vm::toggleStep,
                                                onToggleAllDone = vm::toggleAllDone,
                                                onUpdateNote = vm::updateLectureNote,
                                                onSetConfidence = vm::setLectureConfidence,
                                                onSelectFocusLecture = vm::selectFocusLecture,
                                                onTogglePomoRun = vm::togglePomoRun,
                                                onResetPomo = vm::resetPomo,
                                                onToggleFloatOrb = vm::toggleFloatOrb,
                                                onShowRescheduleDialog = { vm.setShowRescheduleDialog(true) },
                                                onShowInfo = vm::showInfo,
                                                onEditLecture = vm::openEditLecture,
                                                onWatchLecture = { lec -> vm.openVideoPlayer(lec.id) },
                                                onSolveLecture = { lec -> vm.openQuestionsForLecture(lec.id) },
                                                onSetLecturePomodoroMins = vm::setLecturePomodoroMins,
                                                onPomoCardVisibilityChanged = vm::setPomoCardVisible
                                            )

                                            PlannerTab.TIMETABLE -> TimetableScreen(
                                                schedule = state.schedule,
                                                lectures = state.lectures,
                                                settings = state.settings,
                                                activeDayIndex = state.activeDayIndex,
                                                onOpenDay = vm::openDay,
                                                onSelectDayIndex = vm::selectDayIndex
                                            )

                                            PlannerTab.CALENDAR -> CalendarScreen(
                                                schedule = state.schedule,
                                                lectures = state.lectures,
                                                onOpenDay = vm::openDay,
                                                onShowInfo = vm::showInfo
                                            )

                                            PlannerTab.QUESTIONS -> QuestionsScreen(
                                                questions = state.questions,
                                                lectures = state.lectures,
                                                schedule = state.schedule,
                                                mistakes = state.mistakes,
                                                initialWrongOpen = state.openWrongDrawerOnQuestions,
                                                initialLectureFilter = state.solveLectureId,
                                                onLectureQuizPassed = vm::completeMcqStepForLecture,
                                                onAddQuizSeconds = vm::addQuizSeconds,
                                                onAddMistake = vm::addMistake,
                                                onToggleMistakeResolved = vm::toggleMistakeResolved,
                                                onDeleteMistake = vm::deleteMistake
                                            )

                                            PlannerTab.STATS -> StatsScreen(
                                                schedule = state.schedule,
                                                lectures = state.lectures,
                                                mistakes = state.mistakes,
                                                settings = state.settings,
                                                onOpenWrongDrawer = vm::openWrongDrawer,
                                                onShowInfo = vm::showInfo
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    }
                }

                val showOrb = (state.pomoStarted || state.floatOrbVisible) && !state.pomoCardVisible
                FloatingFocusOrb(
                    visible = showOrb && !state.showRequirements,
                    secondsLeft = state.pomoSecondsLeft,
                    totalSeconds = state.pomoTotalSeconds,
                    isRunning = state.pomoRunning,
                    onToggleRun = vm::togglePomoRun,
                    onDismiss = vm::dismissFloatOrb
                )
            }

            AnimatedVisibility(
                visible = state.showRequirements,
                enter = fadeIn(tween(90)),
                exit = fadeOut(tween(70))
            ) {
                Box(modifier = Modifier.fillMaxSize().background(p.ground)) {
                    RequirementsScreen(
                        checkedIds = state.settings.reqChecks,
                        onToggleReq = vm::toggleRequirement,
                        onBack = { vm.setShowRequirements(false) }
                    )
                }
            }

            if (state.showSettings) {
                SettingsSheet(
                    settings = state.settings,
                    hasNotifPermission = hasNotifPermission,
                    canScheduleExact = vm.scheduler.canScheduleExact(),
                    onDismiss = { vm.setShowSettings(false) },
                    onToggleDarkMode = vm::toggleDarkMode,
                    onToggleSoundMuted = vm::toggleSoundMuted,
                    onSelectSoundPack = vm::setSoundPack,
                    onToggleEffectMuted = vm::toggleEffectMuted,
                    onSetEffectPack = vm::setEffectPack,
                    onAddLecture = {
                        vm.setShowSettings(false)
                        vm.openAddLecture()
                    },
                    onSelectThemeStyle = vm::setThemeStyle,
                    onSelectAccentColor = vm::setAccentColor,
                    onSaveDates = vm::updateDatesAndHours,
                    onSaveNotifications = vm::updateNotificationSettings,
                    onRequestNotifPermission = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            AppIconManager.suppressNextBackgroundSync()
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    },
                    onOpenExactAlarmSettings = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            runCatching {
                                AppIconManager.suppressNextBackgroundSync()
                                context.startActivity(
                                    Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                )
                            }
                        }
                    },
                    onTestNotification = {
                        if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            AppIconManager.suppressNextBackgroundSync()
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            NotificationHelper.showTestNotification(
                                context = context,
                                accentColorInt = state.settings.accentColor.darkPrimaryHex.toInt()
                            )
                            vm.showToast("تم إرسال الإشعار المخصص التجريبي")
                        }
                    },
                    onExportBackup = {
                        AppIconManager.suppressNextBackgroundSync()
                        exportLauncher.launch("focus_studio_backup.json")
                    },
                    onImportBackup = {
                        AppIconManager.suppressNextBackgroundSync()
                        importLauncher.launch(arrayOf("application/json", "*/*"))
                    },
                    onRestoreSnapshot = vm::restoreLatestSnapshot,
                    onOpenRequirements = { vm.setShowRequirements(true) },
                    onResetAll = { vm.setShowResetConfirm(true) }
                )
            }

            if (state.showAddLectureDialog) {
                AddEditLectureDialog(
                    editing = state.editingLecture,
                    onDismiss = vm::closeLectureDialog,
                    onSave = vm::saveLecture,
                    onDelete = if (state.editingLecture != null) vm::deleteEditingLecture else null
                )
            }

            if (state.showRescheduleDialog) {
                SmartRescheduleDialog(
                    overdueLectures = state.overdueLectures,
                    onDismiss = { vm.setShowRescheduleDialog(false) },
                    onConfirm = vm::confirmSmartReschedule
                )
            }

            if (state.showResetConfirm) {
                ConfirmResetDialog(
                    onDismiss = { vm.setShowResetConfirm(false) },
                    onConfirm = vm::confirmResetAll
                )
            }

            state.infoDialog?.let { content ->
                InfoExplanationDialog(content = content, onDismiss = vm::dismissInfo)
            }

            val videoLec = state.videoPlayerLectureId?.let { id ->
                state.lectures.find { it.id == id }
            }
            if (videoLec != null) {
                VideoPlayerModal(
                    lecture = videoLec,
                    defaultSpeed = state.settings.videoSpeed,
                    onDismiss = vm::closeVideoPlayer,
                    onSaveLocalUri = { uri -> vm.saveLocalVideoUri(videoLec.id, uri) },
                    onSaveProgress = { lastSec, watchedSecs -> vm.saveVideoProgress(videoLec.id, lastSec, watchedSecs) },
                    onSaveSplits = { splits -> vm.saveLectureSplits(videoLec.id, splits) },
                    onMarkVideoDone = { vm.toggleStep(videoLec.id, StepKey.VIDEO) },
                    onSaveLink = { url -> vm.saveLectureLink(videoLec.id, url) }
                )
            }

            } // end if (!state.showSplash)

            AnimatedVisibility(
                visible = state.showSplash,
                exit = fadeOut(tween(90))
            ) {
                SplashScreen(
                    accentColor = p.primary,
                    soundMuted = state.settings.soundMuted,
                    onFinished = vm::dismissSplash
                )
            }
        }
    }
}
