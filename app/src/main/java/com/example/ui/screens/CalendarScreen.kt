package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarMode
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.Lecture
import com.example.data.ScheduleEngine
import com.example.data.SlotType
import com.example.data.Subject
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.InfoIconButton
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioMotion
import com.example.ui.components.SubjectChip
import com.example.ui.components.WebSegmentedToggle
import com.example.ui.components.rememberReplayProgress
import com.example.ui.components.studioEntrance
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import kotlin.math.roundToInt

@Composable
fun CalendarScreen(
    schedule: List<DaySchedule>,
    lectures: List<Lecture>,
    onOpenDay: (Int) -> Unit,
    onShowInfo: (String) -> Unit
) {
    val p = PlannerTheme.palette
    val lecById = remember(lectures) { lectures.associateBy { it.id } }
    val today = remember { DateUtils.todayStr() }
    var mode by remember { mutableStateOf(CalendarMode.MONTH) }
    var selectedIdx by remember(schedule) {
        mutableIntStateOf(ScheduleEngine.findTodayOrNearestIndex(schedule))
    }

    val safeIdx = selectedIdx.coerceIn(0, (schedule.size - 1).coerceAtLeast(0))
    val selectedDay = schedule.getOrNull(safeIdx)

    val spacedRepLectures = remember(lectures) {
        lectures.filter { it.confidence in 1..3 }.sortedBy { it.confidence }
    }
    val orphanLectures = remember(lectures) {
        lectures.filter { it.isOrphan }
    }

    val weekDays = listOf("سبت", "أحد", "إثن", "ثلا", "أرب", "خمي", "جمع")

    val headerBlock: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "التقويم والمراجعة",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = p.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                )
                InfoIconButton(onClick = { onShowInfo("cal-modes") })
            }
            WebSegmentedToggle(
                options = CalendarMode.entries,
                selected = mode,
                labelOf = { it.labelAr },
                onSelect = { mode = it }
            )
        }
    }

    val calendarGridBlock: @Composable () -> Unit = {
        StudioCard(
            modifier = Modifier.studioEntrance(0),
            contentPadding = PaddingValues(10.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    weekDays.forEach { wd ->
                        Text(
                            text = wd,
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = p.onSurfaceMuted,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                AnimatedContent(
                    targetState = mode,
                    transitionSpec = {
                        val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                        (fadeIn(tween(240, easing = StudioMotion.EaseOut)) +
                            slideInHorizontally(tween(260, easing = StudioMotion.EaseOut)) { -dir * (it / 8) }) togetherWith
                            (fadeOut(tween(150)) +
                                slideOutHorizontally(tween(200)) { dir * (it / 10) })
                    },
                    label = "calModeSwitch"
                ) { modeNow ->
                    val visiblePairs = remember(schedule, modeNow, safeIdx) {
                        if (modeNow == CalendarMode.MONTH) {
                            schedule.mapIndexed { i, d -> i to d }
                        } else {
                            val start = (safeIdx - (safeIdx % 7)).coerceAtLeast(0)
                            schedule.mapIndexed { i, d -> i to d }.drop(start).take(7)
                        }
                    }
                    val leadOffset = if (modeNow == CalendarMode.MONTH && visiblePairs.isNotEmpty()) {
                        DateUtils.saturdayBasedOffset(visiblePairs.first().second.date)
                    } else 0
                    val ringSweepAnim = rememberReplayProgress(replayKey = modeNow, durationMs = 760, delayMs = 60)
                    val totalCells = leadOffset + visiblePairs.size
                    val rows = (totalCells + 6) / 7
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c - leadOffset
                                if (cellIndex !in visiblePairs.indices) {
                                    Spacer(modifier = Modifier.weight(1f))
                                } else {
                                    val (origIdx, day) = visiblePairs[cellIndex]
                                    val st = ScheduleEngine.getDayStats(day, lecById)
                                    val isSel = origIdx == safeIdx
                                    val isToday = day.date == today
                                    val subjRings = day.allSlots
                                        .filter { it.type == SlotType.STUDY && it.subject != null }
                                        .groupBy { it.subject ?: Subject.OTHER }
                                        .entries
                                        .take(4)
                                        .map { (subj, list) ->
                                            val wSum = list.sumOf { s -> s.lectureId?.let { lecById[it]?.doneWeight } ?: 0.0 }
                                            subj to (wSum / list.size.toDouble()).toFloat().coerceIn(0f, 1f)
                                        }

                                    val badgeBg = when {
                                        day.isExamDay -> p.secondary.copy(alpha = if (p.isDark) 0.22f else 0.14f)
                                        st.pct == 100 -> p.primary.copy(alpha = if (p.isDark) 0.22f else 0.14f)
                                        st.pct > 0 -> p.secondary.copy(alpha = if (p.isDark) 0.20f else 0.12f)
                                        else -> p.surfaceAlt.copy(alpha = 0.8f)
                                    }
                                    val badgeFg = when {
                                        day.isExamDay -> p.secondary
                                        st.pct == 100 -> p.primary
                                        st.pct > 0 -> p.secondary
                                        else -> p.onSurfaceMuted
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        // Percentage badge ABOVE cell (exact HTML layout)
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            if (isToday) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(5.dp)
                                                        .clip(CircleShape)
                                                        .background(p.primary)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(badgeBg)
                                                    .padding(horizontal = 4.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = if (day.isExamDay) "★" else "${st.pct}%",
                                                    style = MonoBadgeStyle.copy(
                                                        fontSize = 8.sp,
                                                        color = badgeFg,
                                                        fontWeight = if (st.pct > 0 || day.isExamDay) FontWeight.Bold else FontWeight.Normal
                                                    ),
                                                    maxLines = 1
                                                )
                                            }
                                        }

                                        // Rounded square day tile with smooth selection scale & border color
                                        val tileScale by animateFloatAsState(
                                            targetValue = if (isSel) 1.05f else 1f,
                                            animationSpec = StudioMotion.bouncySpring(),
                                            label = "calTileScale"
                                        )
                                        val tileBorder by animateColorAsState(
                                            targetValue = when {
                                                isSel -> p.primary
                                                isToday -> p.primary.copy(alpha = 0.65f)
                                                day.isExamDay -> p.secondary.copy(alpha = 0.55f)
                                                else -> p.border
                                            },
                                            animationSpec = tween(220),
                                            label = "calTileBorder"
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .aspectRatio(1f)
                                                .graphicsLayer {
                                                    scaleX = tileScale
                                                    scaleY = tileScale
                                                }
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { selectedIdx = origIdx },
                                            shape = RoundedCornerShape(10.dp),
                                            color = when {
                                                isSel -> p.primary.copy(alpha = if (p.isDark) 0.16f else 0.10f)
                                                isToday -> p.surface
                                                day.isExamDay -> p.secondary.copy(alpha = if (p.isDark) 0.10f else 0.06f)
                                                else -> p.surfaceAlt.copy(alpha = 0.7f)
                                            },
                                            border = BorderStroke(
                                                width = if (isSel) 2.dp else 1.dp,
                                                color = tileBorder
                                            )
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 2.dp, vertical = 4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = DateUtils.dayOfMonthNumber(day.date).toString(),
                                                    style = MaterialTheme.typography.labelMedium.copy(
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = when {
                                                            isSel || isToday -> p.primary
                                                            day.isExamDay -> p.secondary
                                                            else -> p.onSurface
                                                        }
                                                    )
                                                )
                                                if (day.isExamDay) {
                                                    Text(
                                                        text = "امتحان",
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 7.5.sp,
                                                            color = p.secondary,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        maxLines = 1
                                                    )
                                                } else {
                                                    // SEPARATE mini circular progress ring per subject (matching HTML!)
                                                    Row(
                                                        modifier = Modifier.height(10.dp),
                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        subjRings.forEach { (subj, prog) ->
                                                            val cColor = p.subjectColor(subj)
                                                            Canvas(modifier = Modifier.size(8.dp)) {
                                                                val strokePx = 1.9.dp.toPx()
                                                                drawArc(
                                                                    color = cColor.copy(alpha = 0.28f),
                                                                    startAngle = 0f,
                                                                    sweepAngle = 360f,
                                                                    useCenter = false,
                                                                    style = Stroke(width = strokePx)
                                                                )
                                                                if (prog > 0f && ringSweepAnim > 0.02f) {
                                                                    drawArc(
                                                                        color = cColor,
                                                                        startAngle = -90f,
                                                                        sweepAngle = (prog * 360f).coerceAtLeast(18f) * ringSweepAnim,
                                                                        useCenter = false,
                                                                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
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
                            }
                        }
                    }
                }
            }
        }
    }

    val selectedDayBlock: @Composable () -> Unit = {
        if (selectedDay != null) {
            AnimatedContent(
                    targetState = selectedDay,
                    transitionSpec = {
                        (fadeIn(tween(220)) + scaleIn(initialScale = 0.97f, animationSpec = StudioMotion.smoothSpring())) togetherWith
                            (fadeOut(tween(130)) + scaleOut(targetScale = 0.97f))
                    },
                    label = "selectedDayPreview"
                ) { dayNow ->
                    val st = ScheduleEngine.getDayStats(dayNow, lecById)
                    StudioCard(borderColor = p.primary.copy(alpha = 0.55f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = DateUtils.formatDayAr(dayNow.date),
                                    style = MaterialTheme.typography.titleMedium.copy(color = p.onSurface)
                                )
                                Text(
                                    text = if (dayNow.isExamDay) "يوم امتحان المديول" else "${st.done}/${st.total} محاضرات • ${DateUtils.fmtDuration(st.mins)}",
                                    style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                                )
                            }
                            Button(
                                onClick = { onOpenDay(safeIdx) },
                                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                                shape = RoundedCornerShape(p.buttonRadius),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("فتح اليوم", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        if (!dayNow.isExamDay) {
                            Spacer(modifier = Modifier.height(8.dp))
                            val bySubj = dayNow.allSlots
                                .filter { it.type == SlotType.STUDY && it.subject != null }
                                .groupBy { it.subject ?: Subject.OTHER }
                            if (bySubj.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    bySubj.forEach { (subj, list) ->
                                        val w = list.sumOf { s -> s.lectureId?.let { lecById[it]?.doneWeight } ?: 0.0 }
                                        val pct = ((w / list.size) * 100.0).roundToInt()
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            SubjectChip(subject = subj)
                                            AnimatedLinearProgress(
                                                progress = pct / 100f,
                                                color = p.subjectColor(subj),
                                                trackColor = p.surfaceAlt,
                                                height = 6.dp,
                                                durationMs = 620,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Text(
                                                text = "$pct%",
                                                style = MonoBadgeStyle.copy(color = p.subjectColor(subj))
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

    val spacedRepBlock: @Composable () -> Unit = {
        StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Star, contentDescription = null, tint = p.secondary, modifier = Modifier.size(18.dp))
                        Text(
                            text = "التكرار المتباعد (${spacedRepLectures.size})",
                            style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface)
                        )
                    }
                    InfoIconButton(onClick = { onShowInfo("cal-spaced") })
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (spacedRepLectures.isEmpty()) {
                    Text(
                        text = "قيّم ثقتك (1–3 نجوم) في أي محاضرة من شاشة اليوم لتظهر هنا تلقائياً للمراجعة.",
                        style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                    )
                } else {
                    spacedRepLectures.forEach { lec ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = lec.title,
                                    style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "★".repeat(lec.confidence),
                                style = MaterialTheme.typography.labelMedium.copy(color = p.secondary)
                            )
                        }
                    }
                }
        }
    }

    val orphanBlock: @Composable () -> Unit = {
        StudioCard {
                Text(
                    text = "الخطوة اليتيمة (${orphanLectures.size})",
                    style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface)
                )
                Spacer(modifier = Modifier.height(6.dp))
                if (orphanLectures.isEmpty()) {
                    Text(
                        text = "رائع! لا توجد محاضرات متوقفة عند 3 خطوات من 4.",
                        style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                    )
                } else {
                    orphanLectures.forEach { lec ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = lec.title,
                                    style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(p.secondary.copy(alpha = 0.16f))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = lec.remainingStep?.labelAr.orEmpty(),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isTablet = maxWidth >= 720.dp
        if (isTablet) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                headerBlock()
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.32f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        calendarGridBlock()
                    }
                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .verticalScroll(rememberScrollState())
                            .padding(bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        selectedDayBlock()
                        spacedRepBlock()
                        orphanBlock()
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { headerBlock() }
                item { calendarGridBlock() }
                if (selectedDay != null) {
                    item { selectedDayBlock() }
                }
                item { spacedRepBlock() }
                item { orphanBlock() }
            }
        }
    }
}
