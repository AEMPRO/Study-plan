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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.example.data.StudyMode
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

    val openUrl: (String) -> Unit = { url ->
        if (url.isNotBlank()) {
            runCatching {
                AppIconManager.suppressNextBackgroundSync()
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        }
    }

    val listState = rememberLazyListState()
    val isPomoCardVisible by remember {
        derivedStateOf {
            listState.layoutInfo.visibleItemsInfo.any { it.key == "pomo_studio_card" }
        }
    }
    LaunchedEffect(isPomoCardVisible) {
        onPomoCardVisibilityChanged(isPomoCardVisible)
    }
    DisposableEffect(Unit) {
        onDispose { onPomoCardVisibilityChanged(false) }
    }

    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KPI toggle header & 4-KPI Strip matching Focus Studio HTML
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Insights,
                        contentDescription = null,
                        tint = p.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "ملخص اليوم والمديول",
                        style = MaterialTheme.typography.titleSmall.copy(color = p.onSurfaceMuted)
                    )
                }
                Surface(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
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
                            modifier = Modifier.size(16.dp),
                            tint = p.onSurfaceMuted
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            StudioExpandSection(visible = settings.kpiVisible) {
                Column(
                    modifier = Modifier.studioEntrance(0),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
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
        }

        // Overdue Alert Banner + Smart Reschedule
        if (overdueLectures.isNotEmpty()) {
            item {
                StudioCard(
                    modifier = Modifier.studioEntrance(1),
                    backgroundColor = p.error.copy(alpha = if (p.isDark) 0.14f else 0.08f),
                    borderColor = p.error.copy(alpha = 0.55f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.WarningAmber,
                            contentDescription = null,
                            tint = p.error,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "متأخرات: ${overdueLectures.size} محاضرة غير مكتملة",
                                style = MaterialTheme.typography.titleSmall.copy(color = p.error)
                            )
                            Text(
                                text = "أعد توزيع المتبقي بذكاء بدءاً من اليوم",
                                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                            )
                        }
                        Button(
                            onClick = onShowRescheduleDialog,
                            colors = ButtonDefaults.buttonColors(containerColor = p.error, contentColor = Color.White),
                            shape = RoundedCornerShape(p.buttonRadius),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("smart_reschedule_button")
                        ) {
                            Text("إعادة جدولة", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        // Exact HTML unified controlsBarHtml:
        // Row 1: compact mode switcher [عادي | مضغوط | فائق] + [start – end] time badge
        // Row 2: custom video speed dropdown [speed 1.0x v] + compact day navigator [> date <]
        item {
            val modeStartM = if (settings.mode == StudyMode.NORMAL) DateUtils.parseHHMM(settings.normalStart) else settings.mode.defaultStartMin
            val modeEndM = if (settings.mode == StudyMode.NORMAL) DateUtils.parseHHMM(settings.normalEnd) else settings.mode.defaultEndMin
            var speedMenuOpen by remember { mutableStateOf(false) }
            val currentSpeedLabel = VideoSpeed.entries
                .find { kotlin.math.abs(settings.videoSpeed - it.value) < 0.05 }?.label
                ?: "${settings.videoSpeed}x"

            StudioCard(contentPadding = PaddingValues(12.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Row 1: Compact mode toggle + start–end time pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            WebSegmentedToggle(
                                options = StudyMode.entries,
                                selected = settings.mode,
                                labelOf = { it.labelAr },
                                onSelect = onSwitchMode,
                                compact = true
                            )
                            InfoIconButton(onClick = { onShowInfo("mode-switch") })
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.surfaceAlt)
                                .border(1.dp, p.border, RoundedCornerShape(999.dp))
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${DateUtils.fmtMin(modeStartM)} – ${DateUtils.fmtMin(modeEndM)}",
                                style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 10.sp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Row 2: Custom speed dropdown (start) + Day Navigator (end)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Speed,
                                            contentDescription = "سرعة الفيديو",
                                            tint = p.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = currentSpeedLabel,
                                            style = MonoBadgeStyle.copy(
                                                color = p.onSurface,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.sp
                                            )
                                        )
                                        val speedChevronRot by animateFloatAsState(
                                            targetValue = if (speedMenuOpen) 180f else 0f,
                                            animationSpec = tween(220),
                                            label = "speedChevron"
                                        )
                                        Icon(
                                            imageVector = Icons.Rounded.ExpandMore,
                                            contentDescription = null,
                                            tint = p.onSurfaceMuted,
                                            modifier = Modifier
                                                .size(15.dp)
                                                .graphicsLayer { rotationZ = speedChevronRot }
                                        )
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
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = sp.label,
                                                        style = MonoBadgeStyle.copy(
                                                            color = if (selected) p.primary else p.onSurface,
                                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                            fontSize = 12.sp
                                                        )
                                                    )
                                                    if (selected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = p.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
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
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = safeDayIdx > 0) { onSelectDayIndex(safeDayIdx - 1) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = "اليوم السابق",
                                            tint = if (safeDayIdx > 0) p.onSurface else p.onSurfaceMuted.copy(alpha = 0.35f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .clip(RoundedCornerShape(8.dp))
                                        .combinedClickable(
                                            onClick = {},
                                            onDoubleClick = onJumpToday
                                        ),
                                    shape = RoundedCornerShape(8.dp),
                                    color = p.surfaceAlt,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    AnimatedContent(
                                        targetState = activeDay.date to isToday,
                                        transitionSpec = {
                                            (fadeIn(tween(200)) + slideInHorizontally { it / 6 }) togetherWith
                                                (fadeOut(tween(130)) + slideOutHorizontally { -it / 6 })
                                        },
                                        label = "dayNavLabel"
                                    ) { (dStr, todayFlag) ->
                                        Text(
                                            text = DateUtils.formatDayAr(dStr) + if (todayFlag) " • اليوم" else "",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = p.onSurface,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 11.sp
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(enabled = safeDayIdx < schedule.lastIndex) { onSelectDayIndex(safeDayIdx + 1) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronLeft,
                                            contentDescription = "اليوم التالي",
                                            tint = if (safeDayIdx < schedule.lastIndex) p.onSurface else p.onSurfaceMuted.copy(alpha = 0.35f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pomodoro Studio moved to bottom of TasksScreen matching Focus Studio HTML

        // Section Header (Add Lecture moved to Settings per user request)
        item {
            Text(
                text = "مهام اليوم",
                style = MaterialTheme.typography.titleMedium.copy(color = p.onSurface),
                modifier = Modifier.padding(top = 4.dp, start = 2.dp)
            )
        }

        // Active Day Slots wrapped in smooth AnimatedContent on day change
        item(key = "active-day-slots-container") {
            AnimatedContent(
                targetState = safeDayIdx,
                transitionSpec = {
                    val dir = if (targetState >= initialState) 1 else -1
                    (fadeIn(tween(240, easing = StudioMotion.EaseOut)) +
                        slideInHorizontally(tween(260, easing = StudioMotion.EaseOut)) { -dir * (it / 8) }) togetherWith
                        (fadeOut(tween(150)) +
                            slideOutHorizontally(tween(200)) { dir * (it / 10) })
                },
                label = "daySlotsTransition"
            ) { dayIdxNow ->
                val dayNow = schedule.getOrNull(dayIdxNow)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (dayNow == null || dayNow.slots.isEmpty()) {
                        StudioCard(modifier = Modifier.studioEntrance(0, replayKey = dayIdxNow)) {
                            Text(
                                text = if (dayNow?.isExamDay == true) "🎓 يوم امتحان موديول Reproductive — بالتوفيق!" else "لا توجد مهام نشطة متبقية في هذا اليوم 🎉",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = if (dayNow?.isExamDay == true) p.primary else p.success
                                )
                            )
                        }
                    } else {
                        dayNow.slots.forEachIndexed { sIdx, slot ->
                            Box(modifier = Modifier.studioEntrance(sIdx, replayKey = dayIdxNow, offsetYDp = 12f, stepDelayMs = 45)) {
                                when (slot.type) {
                                    SlotType.BREAK -> BreakSlotCard(slot)
                                    SlotType.EXAM -> StudioCard(
                                        backgroundColor = p.primarySoft,
                                        borderColor = p.primary
                                    ) {
                                        Text(
                                            text = slot.title,
                                            style = MaterialTheme.typography.titleMedium.copy(color = p.primary)
                                        )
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
        }

        // Collapsible Completed Section
        val doneSlots = activeDay?.doneSlots.orEmpty()
        if (doneSlots.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(p.cardRadius))
                        .clickable { doneCollapsed = !doneCollapsed },
                    shape = RoundedCornerShape(p.cardRadius),
                    color = p.success.copy(alpha = if (p.isDark) 0.14f else 0.10f),
                    border = BorderStroke(1.dp, p.success.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = p.success, modifier = Modifier.size(18.dp))
                            Text(
                                text = "تم إنجازها (${doneSlots.size})",
                                style = MaterialTheme.typography.titleSmall.copy(color = p.success)
                            )
                        }
                        val doneRot by animateFloatAsState(
                            targetValue = if (doneCollapsed) 0f else 180f,
                            animationSpec = tween(220),
                            label = "doneChevron"
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = "طي أو توسيع",
                            tint = p.success,
                            modifier = Modifier.graphicsLayer { rotationZ = doneRot }
                        )
                    }
                }
                StudioExpandSection(visible = !doneCollapsed) {
                    Column(
                        modifier = Modifier.padding(top = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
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

        // Focus Studio Pomodoro Card at the VERY BOTTOM matching user request & HTML
        if (focusLecture != null) {
            item(key = "pomo_studio_card") {
                val mins = pomoSecondsLeft / 60
                val secs = pomoSecondsLeft % 60
                val clock = "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
                val progress = if (pomoTotalSeconds > 0) (1f - pomoSecondsLeft.toFloat() / pomoTotalSeconds.toFloat()).coerceIn(0f, 1f) else 0f

                Spacer(modifier = Modifier.height(6.dp))
                StudioCard(
                    borderColor = if (pomoRunning) p.primary.copy(alpha = 0.7f) else p.border,
                    backgroundColor = if (pomoRunning) p.primarySoft.copy(alpha = if (p.isDark) 0.16f else 0.12f) else p.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StudioPulseDot(
                                color = if (pomoRunning) p.primary else p.secondary,
                                active = pomoRunning,
                                dotSize = 9.dp,
                                haloSize = 18.dp
                            )
                            Text(
                                text = "استوديو التركيز (بومودورو)",
                                style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface)
                            )
                            InfoIconButton(onClick = { onShowInfo("focus-pomo") })
                        }
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(onClick = onToggleFloatOrb),
                            shape = RoundedCornerShape(999.dp),
                            color = p.surfaceAlt,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PictureInPictureAlt,
                                    contentDescription = "مؤقت عائم",
                                    tint = p.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "عائم",
                                    style = MaterialTheme.typography.labelSmall.copy(color = p.primary)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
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
                                Text(
                                    text = focusLecture.title,
                                    style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "الوقت الفعلي المسجّل: ${focusLecture.actualMins} دقيقة",
                                style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onTogglePomoRun,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = p.primary,
                                        contentColor = p.onPrimary
                                    ),
                                    shape = RoundedCornerShape(p.buttonRadius),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("pomo_toggle_button")
                                ) {
                                    AnimatedContent(
                                        targetState = pomoRunning,
                                        transitionSpec = {
                                            (fadeIn(tween(180)) + scaleIn(initialScale = 0.7f)) togetherWith
                                                (fadeOut(tween(120)) + scaleOut(targetScale = 0.7f))
                                        },
                                        label = "pomoBtnIcon"
                                    ) { running ->
                                        Icon(
                                            imageVector = if (running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (pomoRunning) "إيقاف" else "ابدأ التركيز")
                                }
                                IconButton(
                                    onClick = onResetPomo,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(p.surfaceAlt)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "إعادة ضبط المؤقت",
                                        tint = p.onSurfaceMuted
                                    )
                                }
                            }
                        }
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

                // Bottom row matching HTML lines 1052–1060: 5 Stars | مشاهدة + حل + إنجاز الكل
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Confidence stars (compact filled star icon like HTML)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        (1..5).forEach { star ->
                            val filled = star <= lecture.confidence
                            val starScale by animateFloatAsState(
                                targetValue = if (filled) 1.12f else 0.92f,
                                animationSpec = StudioMotion.bouncySpring(),
                                label = "starScale"
                            )
                            val starTint by animateColorAsState(
                                targetValue = if (filled) p.secondary else p.border,
                                animationSpec = tween(200),
                                label = "starTint"
                            )
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onSetConfidence(star) },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = "ثقة $star نجوم",
                                    tint = starTint,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer {
                                            scaleX = starScale
                                            scaleY = starScale
                                        }
                                )
                            }
                        }
                    }

                    // Action buttons: مشاهدة (or استكمال) + حل + إنجاز الكل
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onWatch)
                                .testTag("watch_lec_${lecture.id}"),
                            shape = RoundedCornerShape(8.dp),
                            color = p.primary
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = p.onPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = resumeText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.onPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onSolve)
                                .testTag("solve_lec_${lecture.id}"),
                            shape = RoundedCornerShape(8.dp),
                            color = p.primarySoft,
                            border = BorderStroke(1.dp, p.primary.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Outlined.Quiz, contentDescription = null, tint = p.primary, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "حل",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.primary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    ),
                                    maxLines = 1
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onToggleAllDone(!done) }
                                .testTag("mark_all_${lecture.id}"),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Rounded.DoneAll, contentDescription = null, tint = p.onSurface, modifier = Modifier.size(15.dp))
                                Text(
                                    text = if (done) "تراجع" else "إنجاز الكل",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.onSurface,
                                        fontSize = 10.5.sp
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
}
