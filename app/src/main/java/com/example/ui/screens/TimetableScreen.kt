package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Coffee
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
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
import com.example.data.StudyMode
import com.example.data.Subject
import com.example.data.TimetableLayout
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioExpandSection
import com.example.ui.components.StudioMotion
import com.example.ui.components.StudioPillChip
import com.example.ui.components.StudioPulseDot
import com.example.ui.components.WebSegmentedToggle
import com.example.ui.components.rememberReplayProgress
import com.example.ui.components.studioEntrance
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.TimelineBreakGray
import kotlinx.coroutines.delay
import java.util.Calendar
import kotlin.math.roundToInt

private enum class TimetableFilter(val label: String) {
    ALL("الكل"),
    PENDING("متبقي"),
    DONE("مكتمل"),
    OVERDUE("متأخر")
}

/**
 * 1:1 native replica of the Focus Studio HTML renderTimetableView (lines 1298–1522):
 * - Header card with title, mode/hours subtitle & compact pill toggle (خط زمني | جدول المديول)
 * - Horizontal Day Time-Axis Bar with live red now indicator & 2h tick labels
 * - Vertical Hourly Timeline with continuous rail, start/end badges, colored edge stripes,
 *   and chronological LIVE current-time red marker line ("الوقت الحالي • HH:MM")
 * - Module Schedule Grid ("جدول المديول") with filter pills, total duration readout,
 *   collapsible dashed past-days toggle, colored subject dot pills & "فتح اليوم" action
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimetableScreen(
    schedule: List<DaySchedule>,
    lectures: List<Lecture>,
    settings: PlannerSettings,
    activeDayIndex: Int,
    onOpenDay: (Int) -> Unit,
    onSelectDayIndex: (Int) -> Unit = onOpenDay
) {
    val p = PlannerTheme.palette
    val lecById = remember(lectures) { lectures.associateBy { it.id } }
    val today = remember { DateUtils.todayStr() }

    // Live updating current minute for the timeline "الوقت الحالي" indicator line
    var nowMin by remember {
        val cal = Calendar.getInstance()
        mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE))
    }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            val cal = Calendar.getInstance()
            nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        }
    }

    var layout by remember { mutableStateOf(TimetableLayout.TIMELINE) }
    var filter by remember { mutableStateOf(TimetableFilter.ALL) }
    var subjectFilter by remember { mutableStateOf<Subject?>(null) }
    var pastExpanded by remember { mutableStateOf(false) }

    val safeDayIdx = activeDayIndex.coerceIn(0, (schedule.size - 1).coerceAtLeast(0))
    val activeDay = schedule.getOrNull(safeDayIdx)

    val dayStartM = if (settings.mode == StudyMode.NORMAL) {
        DateUtils.parseHHMM(settings.normalStart)
    } else {
        settings.mode.defaultStartMin
    }
    val rawDayEndM = if (settings.mode == StudyMode.NORMAL) {
        DateUtils.parseHHMM(settings.normalEnd)
    } else {
        settings.mode.defaultEndMin
    }
    val dayEndM = if (rawDayEndM <= dayStartM) rawDayEndM + 1440 else rawDayEndM

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Exact HTML toggleBar header card
        item {
            StudioCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "الجدول الزمني ليوم ${activeDay?.let { DateUtils.formatDayAr(it.date) }.orEmpty()}",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "الوضع: ${settings.mode.labelAr} • من ${DateUtils.fmtMin(dayStartM)} إلى ${DateUtils.fmtMin(dayEndM)}",
                                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted),
                                maxLines = 1
                            )
                        }
                    }
                    WebSegmentedToggle(
                        options = TimetableLayout.entries,
                        selected = layout,
                        labelOf = { it.labelAr },
                        onSelect = { layout = it },
                        modifier = Modifier.align(Alignment.Start)
                    )
                }
            }
        }

        item(key = "timetable-body-switch") {
            AnimatedContent(
                targetState = layout,
                transitionSpec = {
                    fadeIn(tween(100, easing = StudioMotion.EaseOut)) togetherWith fadeOut(tween(65))
                },
                label = "timetableLayoutSwitch"
            ) { currentLayout ->
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (currentLayout == TimetableLayout.TIMELINE) {
                        if (activeDay != null) {
                            val allSlots = remember(activeDay) {
                                activeDay.allSlots
                                    .filter { it.startMin != null && it.endMin != null }
                                    .sortedBy { it.startMin }
                            }
                            val axisStart = minOf(dayStartM, allSlots.minOfOrNull { it.startMin ?: dayStartM } ?: dayStartM)
                            val axisEnd = maxOf(dayEndM, allSlots.maxOfOrNull { it.endMin ?: dayEndM } ?: dayEndM)
                            val totalSpanM = (axisEnd - axisStart).coerceAtLeast(60).toFloat()
                            val axisBuildProg = rememberReplayProgress(replayKey = activeDay.date to settings.mode, durationMs = 380)

                            // 2. Exact HTML horizontalAxisHtml card
                            StudioCard(
                                modifier = Modifier.studioEntrance(0, replayKey = currentLayout),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "المحور الأفقي لساعات اليوم",
                                            style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                        )
                                        Text(
                                            text = "الآن: ${DateUtils.fmtMin(nowMin)}",
                                            style = MonoBadgeStyle.copy(
                                                color = p.error,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }

                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(18.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(p.surfaceAlt)
                                        ) {
                                            Canvas(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                                                clipRect(right = size.width * axisBuildProg) {
                                                    allSlots.forEach { s ->
                                                        val st = (s.startMin ?: axisStart).toFloat()
                                                        val en = (s.endMin ?: (st.toInt() + s.mins)).toFloat()
                                                        val leftFrac = ((st - axisStart) / totalSpanM).coerceIn(0f, 1f)
                                                        val wFrac = ((en - st) / totalSpanM).coerceAtLeast(0.02f).coerceAtMost(1f - leftFrac)
                                                        val color = when (s.type) {
                                                            SlotType.BREAK -> TimelineBreakGray.copy(alpha = 0.45f)
                                                            SlotType.REVISION -> p.revision
                                                            SlotType.EXAM -> p.secondary
                                                            SlotType.STUDY -> p.subjectColor(s.subject)
                                                        }
                                                        drawRoundRect(
                                                            color = color,
                                                            topLeft = Offset(leftFrac * size.width, 0f),
                                                            size = androidx.compose.ui.geometry.Size(wFrac * size.width, size.height),
                                                            cornerRadius = CornerRadius(4f, 4f)
                                                        )
                                                    }
                                                }
                                                // Red live now line on axis bar
                                                val nowAdj = if (nowMin < axisStart && nowMin + 1440 in axisStart..axisEnd) nowMin + 1440 else nowMin
                                                if (nowAdj in axisStart..axisEnd) {
                                                    val nx = ((nowAdj - axisStart) / totalSpanM) * size.width
                                                    drawRect(
                                                        color = p.error,
                                                        topLeft = Offset(nx - 2f, 0f),
                                                        size = androidx.compose.ui.geometry.Size(4f, size.height)
                                                    )
                                                }
                                            }
                                        }

                                // 2-hour ticks underneath
                                val ticks = remember(axisStart, axisEnd) {
                                    val list = mutableListOf<Int>()
                                    var t = axisStart
                                    while (t <= axisEnd) {
                                        list.add(t)
                                        t += 120
                                    }
                                    if (list.lastOrNull() != axisEnd && list.size < 9) list.add(axisEnd)
                                    list
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    ticks.forEach { tk ->
                                        Text(
                                            text = DateUtils.fmtMin(tk % 1440),
                                            style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 9.sp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                            // 3. Exact HTML Vertical Timeline Container with continuous rail & LIVE now line
                            val nowAdj = if (nowMin < axisStart && nowMin + 1440 <= axisEnd + 180) nowMin + 1440 else nowMin
                            var nowInjected = false

                            StudioCard(
                                modifier = Modifier.studioEntrance(1, replayKey = currentLayout),
                                contentPadding = PaddingValues(14.dp)
                            ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(0.dp)
                        ) {
                            // If current time is BEFORE day start, show now line first
                            if (nowAdj < axisStart) {
                                nowInjected = true
                                TimelineNowMarkerRow(nowMin = nowMin, hasLineAbove = false, hasLineBelow = true)
                            }

                            // Start Badge (wb_sunny)
                            TimelineBoundaryBadgeRow(
                                timeText = DateUtils.fmtMin(axisStart % 1440),
                                label = "ساعة البداية • انطلاق يوم المذاكرة",
                                icon = Icons.Outlined.WbSunny,
                                tint = p.primary,
                                hasLineAbove = nowInjected,
                                hasLineBelow = true
                            )

                            // Chronological slots with live red now-line injected at exact position
                            allSlots.forEach { s ->
                                val sStart = s.startMin ?: axisStart
                                val sEnd = s.endMin ?: (sStart + s.mins)
                                val isCurrent = nowAdj in sStart until sEnd
                                if (!nowInjected && (isCurrent || nowAdj < sStart)) {
                                    nowInjected = true
                                    TimelineNowMarkerRow(nowMin = nowMin, hasLineAbove = true, hasLineBelow = true)
                                }
                                TimelineSlotRow(
                                    slot = s,
                                    lecture = s.lectureId?.let { lecById[it] },
                                    isCurrent = isCurrent
                                )
                            }

                            // End Badge (bedtime)
                            TimelineBoundaryBadgeRow(
                                timeText = DateUtils.fmtMin(axisEnd % 1440),
                                label = "ساعة النهاية • ختام الجدول اليومي",
                                icon = Icons.Outlined.Bedtime,
                                tint = p.secondary,
                                hasLineAbove = true,
                                hasLineBelow = !nowInjected
                            )

                                // If current time is AFTER day end, show now line at the bottom!
                                if (!nowInjected) {
                                    TimelineNowMarkerRow(nowMin = nowMin, hasLineAbove = true, hasLineBelow = false)
                                }
                            }
                        }
                    }
                } else {
                    // ===== EXACT HTML "جدول المديول" GRID VIEW =====
                    val coreSubjects = Subject.coreSubjects
                    val statusFilteredDays = remember(schedule, lecById, filter, today) {
                        schedule.mapIndexed { i, d -> Triple(d, i, ScheduleEngine.getDayStats(d, lecById)) }
                            .filter { (d, _, ds) ->
                                when (filter) {
                                    TimetableFilter.ALL -> true
                                    TimetableFilter.DONE -> ds.pct == 100 && ds.total > 0
                                    TimetableFilter.PENDING -> ds.pct < 100
                                    TimetableFilter.OVERDUE -> d.date < today && ds.pct < 100 && !d.isExamDay
                                }
                            }
                    }
                    val filteredDays = remember(statusFilteredDays, subjectFilter) {
                        val sf = subjectFilter
                        if (sf == null) statusFilteredDays
                        else statusFilteredDays.filter { (d, _, _) ->
                            d.allSlots.any { it.type == SlotType.STUDY && it.subject == sf }
                        }
                    }
                    val pastDays = remember(filteredDays, today) { filteredDays.filter { (d, _, _) -> d.date < today } }
                    val currentAndFuture = remember(filteredDays, today) { filteredDays.filter { (d, _, _) -> d.date >= today } }
                    val totalSchedMins = remember(schedule, lecById) {
                        schedule.sumOf { ScheduleEngine.getDayStats(it, lecById).mins }
                    }
                    val subjectDayCounts = remember(statusFilteredDays, coreSubjects) {
                        coreSubjects.associateWith { sj ->
                            statusFilteredDays.count { (d, _, _) ->
                                d.allSlots.any { it.type == SlotType.STUDY && it.subject == sj }
                            }
                        }
                    }

                    // Exact HTML Filter bar card + Subject filter strip + total duration readout
                    StudioCard(
                        modifier = Modifier.studioEntrance(0, replayKey = currentLayout),
                        contentPadding = PaddingValues(13.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                TimetableFilter.entries.forEach { f ->
                                    val label = if (f == TimetableFilter.ALL) "الكل (${schedule.size})" else f.label
                                    val sel = filter == f
                                    Surface(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable { filter = f },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (sel) p.primary else p.surfaceAlt,
                                        border = if (sel) null else BorderStroke(1.dp, p.border)
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = if (sel) p.onPrimary else p.onSurfaceMuted,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            // Subject filter chip strip
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val allSubjSelected = subjectFilter == null
                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { subjectFilter = null }
                                        .testTag("timetable_subject_filter_all"),
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (allSubjSelected) p.primary.copy(alpha = if (p.isDark) 0.22f else 0.14f) else p.surfaceAlt,
                                    border = BorderStroke(
                                        1.dp,
                                        if (allSubjSelected) p.primary else p.border
                                    )
                                ) {
                                    Text(
                                        text = "كل المواد (${statusFilteredDays.size})",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (allSubjSelected) p.primary else p.onSurfaceMuted,
                                            fontWeight = if (allSubjSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 10.5.sp
                                        ),
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                                coreSubjects.forEach { sj ->
                                    val sel = subjectFilter == sj
                                    val sc = p.subjectColor(sj)
                                    val cnt = subjectDayCounts[sj] ?: 0
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { subjectFilter = if (sel) null else sj }
                                                .testTag("timetable_subject_filter_${sj.key.lowercase()}"),
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (sel) sc.copy(alpha = if (p.isDark) 0.24f else 0.16f) else p.surfaceAlt,
                                            border = BorderStroke(
                                                1.dp,
                                                if (sel) sc else p.border
                                            )
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(sc)
                                                )
                                                Text(
                                                    text = "${sj.label} ($cnt)",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = if (sel) sc else p.onSurfaceMuted,
                                                        fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                        fontSize = 10.5.sp
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = if (subjectFilter != null) {
                                    "تصفية ${subjectFilter!!.label}: ${filteredDays.size} يوم • الإجمالي: ${DateUtils.fmtDuration(totalSchedMins)}"
                                } else {
                                    "إجمالي جدول المديول: ${DateUtils.fmtDuration(totalSchedMins)}"
                                },
                                style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 11.sp)
                            )
                        }
                    }
                    // Collapsible dashed Past Days section matching HTML
                    if (pastDays.isNotEmpty()) {
                        val dashColor = p.border
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(p.surfaceAlt.copy(alpha = 0.7f))
                                .clickable { pastExpanded = !pastExpanded }
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawRoundRect(
                                    color = dashColor,
                                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                                    style = Stroke(
                                        width = 1.2.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                    )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (pastExpanded) Icons.Rounded.ExpandLess else Icons.Outlined.History,
                                    contentDescription = null,
                                    tint = p.onSurfaceMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (pastExpanded) "إخفاء الأيام الماضية" else "عرض الأيام الماضية (${pastDays.size}) ↑",
                                    style = MaterialTheme.typography.labelMedium.copy(color = p.onSurfaceMuted)
                                )
                            }
                        }
                        StudioExpandSection(visible = pastExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                pastDays.forEachIndexed { pi, (d, idx, _) ->
                                    Box(modifier = Modifier.studioEntrance(pi, replayKey = pastExpanded)) {
                                        HtmlModuleGridCard(
                                            day = d,
                                            lecById = lecById,
                                            isToday = false,
                                            isPast = true,
                                            highlightedSubject = subjectFilter,
                                            onOpenDay = { onOpenDay(idx) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (currentAndFuture.isEmpty()) {
                        StudioCard {
                            Text(
                                text = "لا توجد أيام مطابقة لهذا الفلتر.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = p.onSurfaceMuted)
                            )
                        }
                    } else {
                        currentAndFuture.forEachIndexed { i, (d, idx, _) ->
                            Box(modifier = Modifier.studioEntrance(i, replayKey = filter to subjectFilter, stepDelayMs = 15, durationMs = 150)) {
                                HtmlModuleGridCard(
                                    day = d,
                                    lecById = lecById,
                                    isToday = d.date == today,
                                    isPast = false,
                                    highlightedSubject = subjectFilter,
                                    onOpenDay = { onOpenDay(idx) }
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
private fun TimelineBoundaryBadgeRow(
    timeText: String,
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    hasLineAbove: Boolean,
    hasLineBelow: Boolean
) {
    val p = PlannerTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = timeText,
            style = MonoBadgeStyle.copy(
                color = tint,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.width(56.dp),
            maxLines = 1
        )
        Box(
            modifier = Modifier.width(16.dp).fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            if (hasLineAbove) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxHeight(0.5f)
                        .width(2.dp)
                        .background(p.border)
                )
            }
            if (hasLineBelow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxHeight(0.5f)
                        .width(2.dp)
                        .background(p.border)
                )
            }
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(tint)
                    .border(2.5.dp, p.surface, CircleShape)
            )
        }
        Surface(
            modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            shape = RoundedCornerShape(999.dp),
            color = tint.copy(alpha = if (p.isDark) 0.18f else 0.13f),
            border = BorderStroke(1.dp, tint.copy(alpha = 0.42f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = tint,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Exact HTML red live current-time line ("الوقت الحالي • HH:MM") inside the vertical timeline.
 */
@Composable
private fun TimelineNowMarkerRow(
    nowMin: Int,
    hasLineAbove: Boolean,
    hasLineBelow: Boolean
) {
    val p = PlannerTheme.palette
    val errColor = p.error
    val timeStr = DateUtils.fmtMin(nowMin % 1440)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .testTag("timeline_now_line"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = timeStr,
            style = MonoBadgeStyle.copy(
                color = errColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            modifier = Modifier.width(56.dp),
            maxLines = 1
        )
        Box(
            modifier = Modifier.width(16.dp).fillMaxHeight(),
            contentAlignment = Alignment.Center
        ) {
            if (hasLineAbove) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxHeight(0.5f)
                        .width(2.dp)
                        .background(p.border)
                )
            }
            if (hasLineBelow) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxHeight(0.5f)
                        .width(2.dp)
                        .background(p.border)
                )
            }
            StudioPulseDot(
                color = errColor,
                active = true,
                dotSize = 9.dp,
                haloSize = 18.dp
            )
        }
        Row(
            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(2.dp)
                    .background(errColor)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(errColor)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "الوقت الحالي • $timeStr",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun TimelineSlotRow(
    slot: ScheduleSlot,
    lecture: Lecture?,
    isCurrent: Boolean
) {
    val p = PlannerTheme.palette
    val dotColor = when (slot.type) {
        SlotType.BREAK -> TimelineBreakGray
        SlotType.REVISION -> p.revision
        SlotType.EXAM -> p.secondary
        SlotType.STUDY -> p.subjectColor(slot.subject)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = slot.startMin?.let { DateUtils.fmtMin(it % 1440) }.orEmpty(),
            style = MonoBadgeStyle.copy(
                color = if (isCurrent) p.primary else p.onSurfaceMuted,
                fontSize = 11.sp,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
            ),
            modifier = Modifier.width(56.dp).padding(top = 12.dp),
            maxLines = 1
        )
        Box(
            modifier = Modifier.width(16.dp).fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(2.dp)
                    .background(p.border)
            )
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(11.dp)
                    .clip(CircleShape)
                    .background(dotColor)
                    .border(2.dp, p.surface, CircleShape)
            )
        }

        if (slot.type == SlotType.BREAK) {
            val dashColor = p.border
            Box(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 6.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.surfaceAlt)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRoundRect(
                        color = dashColor,
                        cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                        style = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Icon(Icons.Outlined.Coffee, contentDescription = null, tint = p.onSurfaceMuted, modifier = Modifier.size(17.dp))
                        Text(
                            text = "ساعة راحة واستشفاء",
                            style = MaterialTheme.typography.titleSmall.copy(color = p.onSurfaceMuted)
                        )
                    }
                    Text(
                        text = DateUtils.fmtDuration(slot.mins),
                        style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontWeight = FontWeight.Bold)
                    )
                }
            }
        } else {
            val lecPct = lecture?.progressPct ?: 0
            val lecDone = lecture?.isDone ?: false
            val statusLabel = when {
                lecDone -> "تمت ✓"
                lecPct > 0 -> "قيد التنفيذ"
                else -> "متبقي"
            }
            val statusColor = when {
                lecDone -> p.primary
                lecPct > 0 -> p.secondary
                else -> p.onSurfaceMuted
            }

            Surface(
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                shape = RoundedCornerShape(12.dp),
                color = p.surface,
                border = BorderStroke(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = if (isCurrent) p.primary else p.border
                )
            ) {
                Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    // Subject colored start stripe matching HTML border-inline-start: 4px solid
                    Box(
                        modifier = Modifier
                            .width(4.dp)
                            .fillMaxHeight()
                            .background(dotColor)
                    )
                    Column(
                        modifier = Modifier.weight(1f).padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(dotColor))
                                    Text(
                                        text = slot.subject?.label ?: "مراجعة",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                    )
                                }
                            }
                            if (isCurrent) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.primarySoft)
                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "جاري الآن",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = p.primary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp
                                        )
                                    )
                                }
                            }
                        }

                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Text(
                                text = slot.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    color = p.onSurface.copy(alpha = if (lecDone) 0.7f else 1f),
                                    textDecoration = if (lecDone) TextDecoration.LineThrough else TextDecoration.None
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(p.surfaceAlt)
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = DateUtils.fmtDuration(slot.mins),
                                    style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 10.sp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(statusColor.copy(alpha = if (p.isDark) 0.18f else 0.12f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = statusColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp
                                    )
                                )
                            }
                            Text(
                                text = "$lecPct%",
                                style = MonoBadgeStyle.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HtmlModuleGridCard(
    day: DaySchedule,
    lecById: Map<String, Lecture>,
    isToday: Boolean,
    isPast: Boolean,
    highlightedSubject: Subject? = null,
    onOpenDay: () -> Unit
) {
    val p = PlannerTheme.palette
    val ds = ScheduleEngine.getDayStats(day, lecById)
    val isOverdue = isPast && ds.pct < 100 && !day.isExamDay
    val timed = day.allSlots.filter { it.startMin != null && it.endMin != null }.sortedBy { it.startMin }
    val firstStart = timed.firstOrNull()?.startMin
    val lastEnd = timed.lastOrNull()?.endMin
    val windowStr = if (firstStart != null && lastEnd != null) {
        "${DateUtils.fmtMin(firstStart % 1440)} – ${DateUtils.fmtMin(lastEnd % 1440)}"
    } else "راحة"
    val subjs = day.allSlots.filter { it.type == SlotType.STUDY && it.subject != null }
        .mapNotNull { it.subject }
        .distinct()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isPast) Modifier else Modifier),
        shape = RoundedCornerShape(14.dp),
        color = if (isPast) p.surfaceAlt.copy(alpha = 0.55f) else p.surface,
        border = BorderStroke(
            width = if (isToday) 1.5.dp else 1.dp,
            color = if (isToday) p.primary else p.border
        )
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = DateUtils.formatDayAr(day.date),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = p.onSurface.copy(alpha = if (isPast) 0.78f else 1f),
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (isToday) GridBadge("اليوم", p.primary)
                        if (isPast) GridBadge("يوم ماضي", p.onSurfaceMuted)
                        if (isOverdue) GridBadge("متأخر", p.error)
                        if (day.isExamDay) GridBadge("الامتحان", p.secondary)
                    }
                    Text(
                        text = "$windowStr • ${ds.total} مهام (${DateUtils.fmtDuration(ds.mins)})",
                        style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 10.5.sp)
                    )
                }
                Text(
                    text = "${ds.pct}%",
                    style = MonoBadgeStyle.copy(
                        color = p.primary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                )
            }

            // Colored subject dot pills row matching HTML
            if (subjs.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjs.forEach { sj ->
                        val sc = p.subjectColor(sj)
                        val isHl = highlightedSubject == sj
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (isHl) sc.copy(alpha = if (p.isDark) 0.25f else 0.16f) else p.surfaceAlt)
                                    .then(if (isHl) Modifier.border(1.dp, sc, RoundedCornerShape(999.dp)) else Modifier)
                                    .padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(sc))
                                Text(
                                    text = sj.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (isHl) sc else p.onSurface,
                                        fontWeight = if (isHl) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 10.5.sp
                                    )
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    text = "مراجعة عامة",
                    style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                )
            }

            // Bottom progress bar + "فتح اليوم" button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AnimatedLinearProgress(
                    progress = (ds.pct / 100f).coerceIn(0f, 1f),
                    color = p.primary,
                    trackColor = p.surfaceAlt,
                    height = 7.dp,
                    durationMs = 700,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onOpenDay),
                    shape = RoundedCornerShape(8.dp),
                    color = p.surfaceAlt,
                    border = BorderStroke(1.dp, p.border)
                ) {
                    Text(
                        text = "فتح اليوم",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = p.onSurface,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GridBadge(text: String, color: Color) {
    val p = PlannerTheme.palette
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = if (p.isDark) 0.18f else 0.13f))
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = color,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp
            )
        )
    }
}
