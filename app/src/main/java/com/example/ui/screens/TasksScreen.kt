package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.PendingActions
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.Lecture
import com.example.data.PlannerSettings
import com.example.data.ScheduleEngine
import com.example.data.ScheduleSlot
import com.example.data.SlotType
import com.example.data.StepKey
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import com.example.data.StudyMode
import com.example.data.Subject
import com.example.data.VideoSpeed
import com.example.ui.components.InfoIconButton
import com.example.ui.components.KpiMiniCard
import com.example.ui.components.ProgressRing
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioExpandSection
import com.example.ui.components.StudioMotion
import com.example.ui.components.StudioPillChip
import com.example.ui.components.StudioPulseDot
import com.example.ui.components.SubjectChip
import com.example.ui.components.WebSegmentedToggle
import com.example.ui.components.studioEntrance
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.MonoTimerStyle
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.progressColor
import kotlin.math.roundToInt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TasksScreen(
    schedule: List<DaySchedule>,
    lectures: List<Lecture>,
    settings: PlannerSettings,
    activeDayIndex: Int,
    overdueLectures: List<Lecture>,
    activeFocusId: String?,
    pomoSecondsLeft: Int,
    pomoTotalSeconds: Int,
    pomoRunning: Boolean,
    onSelectDayIndex: (Int) -> Unit,
    onJumpToday: () -> Unit,
    onToggleKpi: () -> Unit,
    onSwitchMode: (StudyMode) -> Unit,
    onSetVideoSpeed: (Double) -> Unit,
    onToggleStep: (String, StepKey) -> Unit,
    onToggleAllDone: (String, Boolean) -> Unit,
    onUpdateNote: (String, String) -> Unit,
    onSetConfidence: (String, Int) -> Unit,
    onSelectFocusLecture: (String) -> Unit,
    onTogglePomoRun: () -> Unit,
    onResetPomo: () -> Unit,
    onToggleFloatOrb: () -> Unit,
    onShowRescheduleDialog: () -> Unit,
    onShowInfo: (String) -> Unit,
    onEditLecture: (Lecture) -> Unit,
    onWatchLecture: (Lecture) -> Unit,
    onSolveLecture: (Lecture) -> Unit = {},
    onSetLecturePomodoroMins: (String, Int) -> Unit = { _, _ -> },
    onPomoCardVisibilityChanged: (Boolean) -> Unit = {}
) {
    val p = PlannerTheme.palette
    val context = LocalContext.current
    val lecById = remember(lectures) { lectures.associateBy { it.id } }
    val safeDayIdx = activeDayIndex.coerceIn(0, (schedule.size - 1).coerceAtLeast(0))
    val activeDay = schedule.getOrNull(safeDayIdx)
    val dayStats = remember(activeDay, lecById) { ScheduleEngine.getDayStats(activeDay, lecById) }

    val totalWeight = remember(lectures) { if (lectures.isEmpty()) 0.0 else lectures.sumOf { it.doneWeight } }
    val modulePct = remember(lectures, totalWeight) {
        if (lectures.isEmpty()) 0 else ((totalWeight / lectures.size) * 100.0).roundToInt()
    }
    val remainingHours = remember(lectures, settings.mode, settings.videoSpeed) {
        lectures.filter { !it.isDone }.sumOf {
            ScheduleEngine.effectiveHoursFor(it, settings.mode.compressRatio, settings.videoSpeed)
        }
    }
    val studyDaysLeft = remember(schedule) {
        val today = DateUtils.todayStr()
        schedule.count { !it.isExamDay && it.date >= today }.coerceAtLeast(1)
    }
    val dailyCapHours = remember(settings) {
        val s = if (settings.mode == StudyMode.NORMAL) DateUtils.parseHHMM(settings.normalStart) else settings.mode.defaultStartMin
        val rawE = if (settings.mode == StudyMode.NORMAL) DateUtils.parseHHMM(settings.normalEnd) else settings.mode.defaultEndMin
        val e = if (rawE <= s) rawE + 1440 else rawE
        ((e - s) / 60.0) * 0.82
    }
    val marginHours = remember(remainingHours, studyDaysLeft, dailyCapHours) {
        (studyDaysLeft * dailyCapHours) - remainingHours
    }
    val orphanLectures = remember(lectures) { lectures.filter { it.isOrphan } }

    val focusLecture = remember(activeFocusId, lectures) {
        activeFocusId?.let { id -> lectures.find { it.id == id } }
            ?: lectures.firstOrNull { !it.isDone }
            ?: lectures.firstOrNull()
    }

    var doneCollapsed by remember { mutableStateOf(true) }
    var subjectFilter by remember { mutableStateOf<Subject?>(null) }

    val openUrl: (String) -> Unit = { url ->
        if (url.isNotBlank()) {
            runCatching {
                AppIconManager.suppressNextBackgroundSync()
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    }

    val listState = rememberLazyListState()
    var isTabletLayout by remember { mutableStateOf(false) }
    val isPomoCardVisible by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == "pomo_studio_card" }
        }
    }
    LaunchedEffect(isPomoCardVisible, isTabletLayout) {
        onPomoCardVisibilityChanged(isTabletLayout || isPomoCardVisible)
    }
    DisposableEffect(Unit) {
        onDispose { onPomoCardVisibilityChanged(false) }
    }

    val modeStartM = if (settings.mode == StudyMode.NORMAL) DateUtils.parseHHMM(settings.normalStart) else settings.mode.defaultStartMin
    val modeEndM = if (settings.mode == StudyMode.NORMAL) DateUtils.parseHHMM(settings.normalEnd) else settings.mode.defaultEndMin
    var speedMenuOpen by remember { mutableStateOf(false) }
    val currentSpeedLabel = VideoSpeed.entries
        .find { kotlin.math.abs(settings.videoSpeed - it.value) < 0.05 }?.label
        ?: "${settings.videoSpeed}x"

    val compactControlsBar: @Composable (Boolean) -> Unit = { wideBar ->
        StudioCard(contentPadding = PaddingValues(horizontal = 9.dp, vertical = 7.dp)) {
            if (wideBar) {
                // Tablet: Single ultra-slim horizontal bar for mode + hours + speed + day nav
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WebSegmentedToggle(
                        options = StudyMode.entries,
                        selected = settings.mode,
                        labelOf = { it.labelAr },
                        onSelect = onSwitchMode,
                        compact = true,
                        playSound = false
                    )
                    InfoIconButton(onClick = { onShowInfo("mode-switch") })
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(p.surfaceAlt)
                            .border(1.dp, p.border, RoundedCornerShape(999.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${DateUtils.fmtMin(modeStartM)}–${DateUtils.fmtMin(modeEndM)}",
                            style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 10.sp),
                            maxLines = 1
                        )
                    }
                    Box {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { speedMenuOpen = true }
                                .testTag("speed_dropdown_button"),
                            shape = RoundedCornerShape(999.dp),
                            color = p.surfaceAlt,
                            border = BorderStroke(1.dp, if (speedMenuOpen) p.primary else p.border)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(Icons.Outlined.Speed, contentDescription = "سرعة الفيديو", tint = p.primary, modifier = Modifier.size(14.dp))
                                    Text(currentSpeedLabel, style = MonoBadgeStyle.copy(color = p.onSurface, fontWeight = FontWeight.Bold, fontSize = 10.5.sp))
                                    val speedChevronRot by animateFloatAsState(if (speedMenuOpen) 180f else 0f, tween(180), label = "speedChevronW")
                                    Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = p.onSurfaceMuted, modifier = Modifier.size(14.dp).graphicsLayer { rotationZ = speedChevronRot })
                                }
                            }
                        }
                        DropdownMenu(
                            expanded = speedMenuOpen,
                            onDismissRequest = { speedMenuOpen = false },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = p.surface,
                            border = BorderStroke(1.dp, p.border),
                            modifier = Modifier.width(128.dp)
                        ) {
                            VideoSpeed.entries.forEach { sp ->
                                val selected = kotlin.math.abs(settings.videoSpeed - sp.value) < 0.05
                                DropdownMenuItem(
                                    text = {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                Text(sp.label, style = MonoBadgeStyle.copy(color = if (selected) p.primary else p.onSurface, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 12.sp))
                                                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    },
                                    onClick = {
                                        onSetVideoSpeed(sp.value)
                                        speedMenuOpen = false
                                    }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (activeDay != null) {
                        val isToday = activeDay.date == DateUtils.todayStr()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            Surface(
                                modifier = Modifier.minimumInteractiveComponentSize().size(28.dp).clip(RoundedCornerShape(7.dp)).clickable(enabled = safeDayIdx > 0) { onSelectDayIndex(safeDayIdx - 1) },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "اليوم السابق", tint = if (safeDayIdx > 0) p.onSurface else p.onSurfaceMuted.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                }
                            }
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(7.dp)).combinedClickable(onClick = {}, onDoubleClick = onJumpToday),
                                shape = RoundedCornerShape(7.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Text(
                                    text = DateUtils.formatDayAr(activeDay.date) + if (isToday) " • اليوم" else "",
                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface, fontWeight = FontWeight.Medium, fontSize = 10.5.sp),
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                            Surface(
                                modifier = Modifier.minimumInteractiveComponentSize().size(28.dp).clip(RoundedCornerShape(7.dp)).clickable(enabled = safeDayIdx < schedule.lastIndex) { onSelectDayIndex(safeDayIdx + 1) },
                                shape = RoundedCornerShape(7.dp),
                                color = Color.Transparent,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "اليوم التالي", tint = if (safeDayIdx < schedule.lastIndex) p.onSurface else p.onSurfaceMuted.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            } else {
                // Phone: Ultra-compact tight 2-row controls bar so tasks start right near the top
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                            WebSegmentedToggle(
                                options = StudyMode.entries,
                                selected = settings.mode,
                                labelOf = { it.labelAr },
                                onSelect = onSwitchMode,
                                compact = true,
                                playSound = false
                            )
                            InfoIconButton(onClick = { onShowInfo("mode-switch") })
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.surfaceAlt)
                                .border(1.dp, p.border, RoundedCornerShape(999.dp))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${DateUtils.fmtMin(modeStartM)}–${DateUtils.fmtMin(modeEndM)}",
                                style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 9.5.sp),
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { speedMenuOpen = true }
                                    .testTag("speed_dropdown_button"),
                                shape = RoundedCornerShape(999.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, if (speedMenuOpen) p.primary else p.border)
                            ) {
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Outlined.Speed, contentDescription = "سرعة الفيديو", tint = p.primary, modifier = Modifier.size(13.dp))
                                        Text(currentSpeedLabel, style = MonoBadgeStyle.copy(color = p.onSurface, fontWeight = FontWeight.Bold, fontSize = 10.sp))
                                        val speedChevronRot by animateFloatAsState(if (speedMenuOpen) 180f else 0f, tween(180), label = "speedChevronM")
                                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = p.onSurfaceMuted, modifier = Modifier.size(13.dp).graphicsLayer { rotationZ = speedChevronRot })
                                    }
                                }
                            }
                            DropdownMenu(
                                expanded = speedMenuOpen,
                                onDismissRequest = { speedMenuOpen = false },
                                shape = RoundedCornerShape(12.dp),
                                containerColor = p.surface,
                                border = BorderStroke(1.dp, p.border),
                                modifier = Modifier.width(128.dp)
                            ) {
                                VideoSpeed.entries.forEach { sp ->
                                    val selected = kotlin.math.abs(settings.videoSpeed - sp.value) < 0.05
                                    DropdownMenuItem(
                                        text = {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                    Text(sp.label, style = MonoBadgeStyle.copy(color = if (selected) p.primary else p.onSurface, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, fontSize = 12.sp))
                                                    if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        },
                                        onClick = {
                                            onSetVideoSpeed(sp.value)
                                            speedMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        if (activeDay != null) {
                            val isToday = activeDay.date == DateUtils.todayStr()
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Surface(
                                    modifier = Modifier.minimumInteractiveComponentSize().size(27.dp).clip(RoundedCornerShape(7.dp)).clickable(enabled = safeDayIdx > 0) { onSelectDayIndex(safeDayIdx - 1) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ChevronRight, contentDescription = "اليوم السابق", tint = if (safeDayIdx > 0) p.onSurface else p.onSurfaceMuted.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(3.dp))
                                Surface(
                                    modifier = Modifier.weight(1f, fill = false).clip(RoundedCornerShape(7.dp)).combinedClickable(onClick = {}, onDoubleClick = onJumpToday),
                                    shape = RoundedCornerShape(7.dp),
                                    color = p.surfaceAlt,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Text(
                                        text = DateUtils.formatDayAr(activeDay.date) + if (isToday) " • اليوم" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface, fontWeight = FontWeight.Medium, fontSize = 10.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(3.dp))
                                Surface(
                                    modifier = Modifier.minimumInteractiveComponentSize().size(27.dp).clip(RoundedCornerShape(7.dp)).clickable(enabled = safeDayIdx < schedule.lastIndex) { onSelectDayIndex(safeDayIdx + 1) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "اليوم التالي", tint = if (safeDayIdx < schedule.lastIndex) p.onSurface else p.onSurfaceMuted.copy(alpha = 0.35f), modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val kpiGridContent: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                KpiMiniCard(
                    label = "إنجاز اليوم",
                    value = "${dayStats.pct}%",
                    subtitle = "${dayStats.done}/${dayStats.total} محاضرة",
                    accent = progressColor(dayStats.pct),
                    icon = Icons.Outlined.Today,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiMiniCard(
                    label = "الهامش الآمن",
                    value = "${if (marginHours >= 0) "+" else ""}${marginHours.roundToInt()} س",
                    subtitle = "متبقي ${remainingHours.roundToInt()} س / $studyDaysLeft يوم",
                    accent = if (marginHours >= 0) p.success else p.error,
                    icon = Icons.Outlined.VerifiedUser,
                    onInfoClick = { onShowInfo("kpi-margin") },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
            Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                KpiMiniCard(
                    label = "إنجاز المديول",
                    value = "$modulePct%",
                    subtitle = "${lectures.count { it.isDone }}/${lectures.size} مكتملة",
                    accent = p.primary,
                    icon = Icons.Outlined.DonutLarge,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
                KpiMiniCard(
                    label = "الخطوة اليتيمة",
                    value = "${orphanLectures.size}",
                    subtitle = if (orphanLectures.isEmpty()) "لا يوجد حالياً" else "متبقي خطوة واحدة!",
                    accent = if (orphanLectures.isNotEmpty()) p.secondary else p.onSurfaceMuted,
                    icon = Icons.Outlined.PendingActions,
                    onInfoClick = { onShowInfo("kpi-orphan") },
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }

    val pomoCardContent: @Composable () -> Unit = {
        if (focusLecture != null) {
            val mins = pomoSecondsLeft / 60
            val secs = pomoSecondsLeft % 60
            val clock = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
            val progress = if (pomoTotalSeconds > 0) (1f - pomoSecondsLeft.toFloat() / pomoTotalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

            StudioCard(
                borderColor = if (pomoRunning) p.primary.copy(alpha = 0.7f) else p.border,
                backgroundColor = if (pomoRunning) p.primarySoft.copy(alpha = if (p.isDark) 0.16f else 0.12f) else p.surface
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StudioPulseDot(color = if (pomoRunning) p.primary else p.secondary, active = pomoRunning, dotSize = 9.dp, haloSize = 18.dp)
                        Text("استوديو التركيز (بومودورو)", style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface))
                        InfoIconButton(onClick = { onShowInfo("focus-pomo") })
                    }
                    Surface(
                        modifier = Modifier.minimumInteractiveComponentSize().clip(RoundedCornerShape(999.dp)).clickable(onClick = onToggleFloatOrb),
                        shape = RoundedCornerShape(999.dp),
                        color = p.surfaceAlt,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = "مؤقت عائم", tint = p.primary, modifier = Modifier.size(14.dp))
                            Text("عائم", style = MaterialTheme.typography.labelSmall.copy(color = p.primary))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ProgressRing(
                        progress = progress,
                        color = if (pomoRunning) p.primary else p.secondary,
                        size = 86.dp,
                        strokeWidth = 7.dp,
                        centerText = clock,
                        centerSubText = if (pomoRunning) "يركّز" else "متوقف"
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        SubjectChip(subject = focusLecture.subject)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(focusLecture.title, style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        Text("الوقت الفعلي المسجّل: ${focusLecture.actualMins} دقيقة", style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "مدة البومودورو:",
                                style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 10.5.sp)
                            )
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onSetLecturePomodoroMins(
                                            focusLecture.id,
                                            (focusLecture.effectivePomodoroMins - 5).coerceAtLeast(5)
                                        )
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = "إنقاص 5 دقائق",
                                    tint = p.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp).size(15.dp)
                                )
                            }
                            Text(
                                text = "${focusLecture.effectivePomodoroMins} د" + if (focusLecture.pomodoroMins == 0) " (تلقائي)" else "",
                                style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            )
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onSetLecturePomodoroMins(
                                            focusLecture.id,
                                            (focusLecture.effectivePomodoroMins + 5).coerceAtMost(180)
                                        )
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "زيادة 5 دقائق",
                                    tint = p.onSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp).size(15.dp)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onTogglePomoRun,
                                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                                shape = RoundedCornerShape(p.buttonRadius),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("pomo_toggle_button")
                            ) {
                                AnimatedContent(
                                    targetState = pomoRunning,
                                    transitionSpec = { (fadeIn(tween(180)) + scaleIn(initialScale = 0.7f)) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f)) },
                                    label = "pomoBtnIcon"
                                ) { running ->
                                    Icon(if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (pomoRunning) "إيقاف" else "ابدأ التركيز")
                            }
                            IconButton(
                                onClick = onResetPomo,
                                modifier = Modifier.clip(CircleShape).background(p.surfaceAlt)
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "إعادة ضبط المؤقت", tint = p.onSurfaceMuted)
                            }
                        }
                    }
                }
            }
        }
    }

    val overdueStrip: @Composable () -> Unit = {
        if (overdueLectures.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = p.error.copy(alpha = if (p.isDark) 0.14f else 0.08f),
                border = BorderStroke(1.dp, p.error.copy(alpha = 0.50f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = p.error, modifier = Modifier.size(18.dp))
                    Text(
                        text = "متأخرات: ${overdueLectures.size} محاضرة",
                        style = MaterialTheme.typography.labelLarge.copy(color = p.error, fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Button(
                        onClick = onShowRescheduleDialog,
                        colors = ButtonDefaults.buttonColors(containerColor = p.error, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp),
                        modifier = Modifier.height(30.dp).testTag("smart_reschedule_button")
                    ) {
                        Text("إعادة جدولة", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }

    val tasksHeaderRow: @Composable () -> Unit = {
        val coreSubjects = remember {
            listOf(Subject.ANATOMY, Subject.PHYSIOLOGY, Subject.HISTOLOGY, Subject.PATHOLOGY)
        }
        val filteredCount = remember(subjectFilter, lectures) {
            subjectFilter?.let { sf -> lectures.count { it.subject == sf } } ?: dayStats.total
        }
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (subjectFilter == null) "مهام اليوم" else "محاضرات ${subjectFilter!!.label} ($filteredCount)",
                    style = MaterialTheme.typography.titleMedium.copy(color = p.onSurface, fontWeight = FontWeight.Bold)
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (subjectFilter == null) "${dayStats.pct}% • ${dayStats.done}/${dayStats.total}" else "تصفية فعّالة",
                        style = MonoBadgeStyle.copy(
                            color = if (subjectFilter == null) progressColor(dayStats.pct) else p.subjectColor(subjectFilter!!),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(28.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleKpi),
                        shape = CircleShape,
                        color = p.surface,
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (settings.kpiVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (settings.kpiVisible) "إخفاء المؤشرات" else "إظهار المؤشرات",
                                modifier = Modifier.size(15.dp),
                                tint = p.onSurfaceMuted
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                StudioPillChip(
                    label = "الكل (اليوم)",
                    selected = subjectFilter == null,
                    onClick = { subjectFilter = null }
                )
                coreSubjects.forEach { subj ->
                    val cnt = lectures.count { it.subject == subj }
                    StudioPillChip(
                        label = "${subj.label} ($cnt)",
                        selected = subjectFilter == subj,
                        onClick = { subjectFilter = if (subjectFilter == subj) null else subj },
                        accentColor = p.subjectColor(subj)
                    )
                }
            }
        }
    }

    val daySlotsBlock: @Composable () -> Unit = {
        val activeFilter = subjectFilter
        if (activeFilter != null) {
            val matching = remember(lectures, activeFilter) {
                lectures.filter { it.subject == activeFilter }.sortedBy { it.orderIndex }
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (matching.isEmpty()) {
                    StudioCard {
                        Text(
                            text = "لا توجد محاضرات لمادة ${activeFilter.label} حالياً.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = p.onSurfaceMuted)
                        )
                    }
                } else {
                    matching.forEach { lec ->
                        val syntheticSlot = ScheduleSlot(
                            date = activeDay?.date ?: DateUtils.todayStr(),
                            type = SlotType.STUDY,
                            lectureId = lec.id,
                            subject = lec.subject,
                            title = lec.title,
                            startMin = null,
                            endMin = null,
                            mins = (lec.normalHours * 60).roundToInt()
                        )
                        LectureTaskCard(
                            lecture = lec,
                            slot = syntheticSlot,
                            isFocused = focusLecture?.id == lec.id,
                            onFocusClick = { onSelectFocusLecture(lec.id) },
                            onToggleStep = { step -> onToggleStep(lec.id, step) },
                            onToggleAllDone = { target -> onToggleAllDone(lec.id, target) },
                            onUpdateNote = { text -> onUpdateNote(lec.id, text) },
                            onSetConfidence = { stars -> onSetConfidence(lec.id, stars) },
                            onOpenUrl = openUrl,
                            onEdit = { onEditLecture(lec) },
                            onWatch = { onWatchLecture(lec) },
                            onSolve = { onSolveLecture(lec) }
                        )
                    }
                }
            }
        } else {
            val dayNow = schedule.getOrNull(safeDayIdx)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (dayNow == null || dayNow.slots.isEmpty()) {
                    StudioCard {
                        Text(
                            text = if (dayNow?.isExamDay == true) "🎓 يوم امتحان موديول Reproductive — بالتوفيق!" else "لا توجد مهام نشطة متبقية في هذا اليوم 🎉",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = if (dayNow?.isExamDay == true) p.primary else p.success
                            )
                        )
                    }
                } else {
                    dayNow.slots.forEach { slot ->
                        when (slot.type) {
                            SlotType.BREAK -> BreakSlotCard(slot)
                            SlotType.EXAM -> StudioCard(backgroundColor = p.primarySoft, borderColor = p.primary) {
                                Text(slot.title, style = MaterialTheme.typography.titleMedium.copy(color = p.primary))
                            }
                            SlotType.REVISION -> RevisionSlotCard(slot)
                            SlotType.STUDY -> {
                                val lec = slot.lectureId?.let { lecById[it] }
                                if (lec != null) {
                                    LectureTaskCard(
                                        lecture = lec,
                                        slot = slot,
                                        isFocused = focusLecture?.id == lec.id,
                                        onFocusClick = { onSelectFocusLecture(lec.id) },
                                        onToggleStep = { step -> onToggleStep(lec.id, step) },
                                        onToggleAllDone = { target -> onToggleAllDone(lec.id, target) },
                                        onUpdateNote = { text -> onUpdateNote(lec.id, text) },
                                        onSetConfidence = { stars -> onSetConfidence(lec.id, stars) },
                                        onOpenUrl = openUrl,
                                        onEdit = { onEditLecture(lec) },
                                        onWatch = { onWatchLecture(lec) },
                                        onSolve = { onSolveLecture(lec) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val doneSlots = activeDay?.doneSlots.orEmpty()
    val doneSectionBlock: @Composable () -> Unit = {
        if (doneSlots.isNotEmpty()) {
            Column {
                Surface(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(p.cardRadius)).clickable { doneCollapsed = !doneCollapsed },
                    shape = RoundedCornerShape(p.cardRadius),
                    color = p.success.copy(alpha = if (p.isDark) 0.14f else 0.10f),
                    border = BorderStroke(1.dp, p.success.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = p.success, modifier = Modifier.size(18.dp))
                            Text("تم إنجازها (${doneSlots.size})", style = MaterialTheme.typography.titleSmall.copy(color = p.success))
                        }
                        val doneRot by animateFloatAsState(if (doneCollapsed) 0f else 180f, tween(220), label = "doneChevron")
                        Icon(Icons.Rounded.ExpandMore, contentDescription = "طي أو توسيع", tint = p.success, modifier = Modifier.graphicsLayer { rotationZ = doneRot })
                    }
                }
                StudioExpandSection(visible = !doneCollapsed) {
                    Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        doneSlots.forEach { slot ->
                            val lec = slot.lectureId?.let { lecById[it] }
                            if (lec != null) {
                                LectureTaskCard(
                                    lecture = lec,
                                    slot = slot,
                                    isFocused = focusLecture?.id == lec.id,
                                    onFocusClick = { onSelectFocusLecture(lec.id) },
                                    onToggleStep = { step -> onToggleStep(lec.id, step) },
                                    onToggleAllDone = { target -> onToggleAllDone(lec.id, target) },
                                    onUpdateNote = { text -> onUpdateNote(lec.id, text) },
                                    onSetConfidence = { stars -> onSetConfidence(lec.id, stars) },
                                    onOpenUrl = openUrl,
                                    onEdit = { onEditLecture(lec) },
                                    onWatch = { onWatchLecture(lec) },
                                    onSolve = { onSolveLecture(lec) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 720.dp
        LaunchedEffect(isTablet) { isTabletLayout = isTablet }

        if (isTablet) {
            // ===== Tablet Canonical 2-Column Layout =====
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                compactControlsBar(true)
                overdueStrip()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    // Main tasks column
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1.38f),
                        contentPadding = PaddingValues(bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item { tasksHeaderRow() }
                        item(key = "active-day-slots-container") { daySlotsBlock() }
                        if (doneSlots.isNotEmpty()) {
                            item { doneSectionBlock() }
                        }
                    }

                    // Supporting side pane: KPI Summary + Pomodoro Studio
                    Column(
                        modifier = Modifier
                            .weight(0.92f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 84.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pomoCardContent()
                        StudioExpandSection(visible = settings.kpiVisible) {
                            kpiGridContent()
                        }
                    }
                }
            }
        } else {
            // ===== Phone Layout: Tasks Start Right Near the Top! =====
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { compactControlsBar(false) }
                if (overdueLectures.isNotEmpty()) {
                    item { overdueStrip() }
                }
                item { tasksHeaderRow() }
                item(key = "active-day-slots-container") { daySlotsBlock() }
                if (doneSlots.isNotEmpty()) {
                    item { doneSectionBlock() }
                }
                item {
                    StudioExpandSection(visible = settings.kpiVisible) {
                        kpiGridContent()
                    }
                }
                if (focusLecture != null) {
                    item(key = "pomo_studio_card") {
                        Spacer(modifier = Modifier.height(4.dp))
                        pomoCardContent()
                    }
                }
            }
        }
    }
}

@Composable
private fun BreakSlotCard(slot: ScheduleSlot) {
    val p = PlannerTheme.palette
    val timeText = if (slot.startMin != null && slot.endMin != null) {
        "${DateUtils.fmtMin(slot.startMin)} – ${DateUtils.fmtMin(slot.endMin)}"
    } else ""
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = p.surfaceAlt.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, p.border)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "☕ ${slot.title} • ${DateUtils.fmtDuration(slot.mins)}",
                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
            )
            if (timeText.isNotBlank()) {
                Text(
                    text = timeText,
                    style = MonoBadgeStyle.copy(color = p.onSurfaceMuted)
                )
            }
        }
    }
}

@Composable
private fun RevisionSlotCard(slot: ScheduleSlot) {
    val p = PlannerTheme.palette
    val revColor = p.revision
    StudioCard(
        backgroundColor = revColor.copy(alpha = if (p.isDark) 0.14f else 0.08f),
        borderColor = revColor.copy(alpha = 0.55f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(revColor))
                Text(
                    text = "جلسة مراجعة",
                    style = MaterialTheme.typography.labelMedium.copy(color = revColor, fontWeight = FontWeight.Bold)
                )
            }
            Text(
                text = buildString {
                    if (slot.startMin != null) append(DateUtils.fmtMin(slot.startMin))
                    append(" • ")
                    append(DateUtils.fmtDuration(slot.mins))
                },
                style = MonoBadgeStyle.copy(color = p.onSurfaceMuted)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = slot.title,
            style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface)
        )
    }
}

@Composable
private fun LectureTaskCard(
    lecture: Lecture,
    slot: ScheduleSlot,
    isFocused: Boolean,
    onFocusClick: () -> Unit,
    onToggleStep: (StepKey) -> Unit,
    onToggleAllDone: (Boolean) -> Unit,
    onUpdateNote: (String) -> Unit,
    onSetConfidence: (Int) -> Unit,
    onOpenUrl: (String) -> Unit,
    onEdit: () -> Unit,
    onWatch: () -> Unit,
    onSolve: () -> Unit
) {
    val p = PlannerTheme.palette
    val subjColor = p.subjectColor(lecture.subject)
    var draftNote by remember(lecture.id, lecture.note) { mutableStateOf(lecture.note) }
    val done = lecture.isDone
    val pct = lecture.progressPct

    val timeStr = if (slot.startMin != null && slot.endMin != null) {
        "${DateUtils.fmtMin(slot.startMin % 1440)} – ${DateUtils.fmtMin(slot.endMin % 1440)}"
    } else {
        DateUtils.fmtDuration(slot.mins)
    }

    val borderColor by animateColorAsState(
        targetValue = if (isFocused) p.primary else p.border,
        animationSpec = tween(240),
        label = "lecBorder"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (done) 0.78f else 1f,
        animationSpec = tween(260),
        label = "lecAlpha"
    )

    // Exact HTML article container: full-height subject edge stripe (border-r-4), opacity-75 when done
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(StudioMotion.smoothSpring())
            .graphicsLayer { alpha = cardAlpha },
        shape = RoundedCornerShape(14.dp),
        color = p.surface,
        border = BorderStroke(if (isFocused) 1.5.dp else 1.dp, borderColor),
        tonalElevation = p.cardElevation
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            // Full-height colored subject edge stripe matching HTML sm.borderClass
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .background(subjColor)
            )

            Column(
                modifier = Modifier.weight(1f).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header matching HTML lines 1021–1041
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            // Neutral pill with colored dot matching HTML bg-light-surface-alt
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.surfaceAlt)
                                        .padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(subjColor))
                                    Text(
                                        text = lecture.subject.label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = p.onSurface,
                                            fontWeight = FontWeight.Medium
                                        ),
                                        maxLines = 1
                                    )
                                }
                            }
                            if (lecture.pagesRef.isNotBlank()) {
                                Text(
                                    text = lecture.pagesRef,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = p.onSurfaceMuted,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                            Text(
                                text = timeStr,
                                style = MonoBadgeStyle.copy(
                                    color = p.onSurfaceMuted,
                                    fontSize = 10.5.sp
                                ),
                                maxLines = 1
                            )
                        }

                        // Bold LTR title matching HTML h3
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = lecture.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (done) TextDecoration.LineThrough else TextDecoration.None,
                                    fontSize = 14.5.sp,
                                    lineHeight = 20.sp
                                )
                            )
                        }

                        // Compact per-lecture tracked study-time chips
                        val vMin = lecture.watchedSecs / 60
                        val qMin = lecture.quizSecs / 60
                        val pMin = lecture.actualMins
                        if (vMin > 0 || qMin > 0 || pMin > 0 || lecture.pomodoroMins > 0) {
                            Row(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (vMin > 0) {
                                    Text(
                                        text = "فيديو ${vMin}د",
                                        style = MonoBadgeStyle.copy(color = p.primary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.primarySoft)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (qMin > 0) {
                                    Text(
                                        text = "أسئلة ${qMin}د",
                                        style = MonoBadgeStyle.copy(color = p.secondary, fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.secondary.copy(alpha = 0.14f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                if (pMin > 0) {
                                    Text(
                                        text = "تركيز ${pMin}د",
                                        style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 9.5.sp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.surfaceAlt)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "بومودورو ${lecture.effectivePomodoroMins}د",
                                    style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 9.5.sp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.surfaceAlt)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    // End cluster matching HTML: [pct%] pill + timer icon + edit icon
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.surfaceAlt)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "$pct%",
                                style = MonoBadgeStyle.copy(
                                    color = p.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (isFocused) p.primarySoft else Color.Transparent)
                                .clickable(onClick = onFocusClick)
                                .testTag("focus_lec_${lecture.id}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = "تحديد المحاضرة في المؤقت",
                                tint = if (isFocused) p.primary else p.onSurfaceMuted,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .clickable(onClick = onEdit),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "تعديل المحاضرة",
                                tint = p.onSurfaceMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                // Exact HTML 2×2 horizontal subtask buttons (grid-cols-2, fixed STEPS order/icons/colors/weights)
                val stepRows = remember {
                    listOf(
                        listOf(StepKey.VIDEO, StepKey.SUMMARY),
                        listOf(StepKey.BOOK, StepKey.MCQ)
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    stepRows.forEach { rowSteps ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowSteps.forEach { step ->
                                val active = lecture.isStepDone(step)
                                val exactHtmlColor = Color(step.hex)
                                val icon = when (step) {
                                    StepKey.VIDEO -> Icons.Outlined.PlayCircleOutline
                                    StepKey.SUMMARY -> Icons.Outlined.EditNote
                                    StepKey.BOOK -> Icons.Outlined.MenuBook
                                    StepKey.MCQ -> Icons.Outlined.Quiz
                                }
                                val stepBg by animateColorAsState(
                                    targetValue = if (active) p.primary else p.surfaceAlt,
                                    animationSpec = tween(220),
                                    label = "stepBg"
                                )
                                val stepFg by animateColorAsState(
                                    targetValue = if (active) p.onPrimary else p.onSurface,
                                    animationSpec = tween(220),
                                    label = "stepFg"
                                )
                                val stepTint by animateColorAsState(
                                    targetValue = if (active) p.onPrimary else exactHtmlColor,
                                    animationSpec = tween(220),
                                    label = "stepTint"
                                )
                                val stepScale by animateFloatAsState(
                                    targetValue = if (active) 1f else 0.985f,
                                    animationSpec = StudioMotion.bouncySpring(),
                                    label = "stepScale"
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .graphicsLayer {
                                            scaleX = stepScale
                                            scaleY = stepScale
                                        }
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onToggleStep(step) }
                                        .testTag("step_${lecture.id}_${step.key}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = stepBg,
                                    border = if (active) null else BorderStroke(1.dp, p.border)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            AnimatedContent(
                                                targetState = active,
                                                transitionSpec = {
                                                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.55f, animationSpec = StudioMotion.bouncySpring())) togetherWith
                                                        (fadeOut(tween(110)) + scaleOut(targetScale = 0.55f))
                                                },
                                                label = "stepIcon"
                                            ) { isDoneNow ->
                                                Icon(
                                                    imageVector = if (isDoneNow) Icons.Rounded.CheckCircle else icon,
                                                    contentDescription = step.labelAr,
                                                    tint = stepTint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Text(
                                                text = step.labelAr,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = stepFg,
                                                    fontWeight = FontWeight.Medium,
                                                    fontSize = 11.5.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = "${(step.weight * 100).toInt()}%",
                                            style = MonoBadgeStyle.copy(
                                                color = if (active) p.onPrimary.copy(alpha = 0.85f) else p.onSurfaceMuted.copy(alpha = 0.85f),
                                                fontSize = 10.5.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Extra links pills (HTML "جزء 2")
                if (lecture.extraLinks.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        lecture.extraLinks.forEachIndexed { idx, extra ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { onOpenUrl(extra) },
                                shape = RoundedCornerShape(999.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "جزء ${idx + 2}",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface)
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.OpenInNew,
                                        contentDescription = null,
                                        tint = p.onSurfaceMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = p.border, thickness = 1.dp)

                // Exact HTML inline Quick Note input row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.StickyNote2,
                        contentDescription = null,
                        tint = p.onSurfaceMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Box(modifier = Modifier.weight(1f)) {
                        if (draftNote.isEmpty()) {
                            Text(
                                text = "ملاحظة سريعة / دقيقة التوقف...",
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = p.onSurfaceMuted.copy(alpha = 0.65f)
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = draftNote,
                            onValueChange = { draftNote = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                            cursorBrush = SolidColor(p.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onUpdateNote(draftNote) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    AnimatedVisibility(
                        visible = draftNote != lecture.note,
                        enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.75f, animationSpec = StudioMotion.bouncySpring()),
                        exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.75f)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(p.primarySoft)
                                .clickable { onUpdateNote(draftNote) }
                                .padding(horizontal = 7.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "حفظ",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = p.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Confidence stars on their own clean compact row so Watch/Solve/DoneAll never squish or wrap
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "مستوى الثقة:",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = p.onSurfaceMuted,
                                fontSize = 11.sp
                            )
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            (1..5).forEach { star ->
                                val filled = star <= lecture.confidence
                                val starScale by animateFloatAsState(
                                    targetValue = if (filled) 1.12f else 0.92f,
                                    animationSpec = StudioMotion.snappySpring(),
                                    label = "starScale"
                                )
                                val starTint by animateColorAsState(
                                    targetValue = if (filled) p.secondary else p.border,
                                    animationSpec = tween(120),
                                    label = "starTint"
                                )
                                Box(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .clickable { onSetConfidence(star) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "ثقة $star نجوم",
                                        tint = starTint,
                                        modifier = Modifier
                                            .size(19.dp)
                                            .graphicsLayer {
                                                scaleX = starScale
                                                scaleY = starScale
                                            }
                                    )
                                }
                            }
                        }
                    }

                    // Restored spacious action buttons row: مشاهدة (or استكمال) + حل + إنجاز الكل
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val resumeText = if (lecture.videoLastSec > 0) {
                            val rm = lecture.videoLastSec / 60
                            val rs = lecture.videoLastSec % 60
                            "استكمال ${rm.toString().padStart(2, '0')}:${rs.toString().padStart(2, '0')}"
                        } else {
                            "مشاهدة"
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1.15f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onWatch)
                                .testTag("watch_lec_${lecture.id}"),
                            shape = RoundedCornerShape(10.dp),
                            color = p.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = resumeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(0.95f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSolve)
                                .testTag("solve_lec_${lecture.id}"),
                            shape = RoundedCornerShape(10.dp),
                            color = p.primarySoft,
                            border = BorderStroke(1.dp, p.primary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Outlined.Quiz, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "حل",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1.1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleAllDone(!done) }
                                .testTag("mark_all_${lecture.id}"),
                            shape = RoundedCornerShape(10.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = p.onSurface, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (done) "تراجع" else "إنجاز الكل",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.onSurface,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
