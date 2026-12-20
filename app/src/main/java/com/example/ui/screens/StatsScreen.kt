package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.DayStats
import com.example.data.Lecture
import com.example.data.ScheduleEngine
import com.example.data.StepKey
import com.example.data.Subject
import com.example.ui.components.CollapseChevronButton
import com.example.ui.components.ProgressBarTrack
import com.example.ui.components.ProgressRing
import com.example.ui.theme.NeutralMutedSlate
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.progressColor
import com.example.ui.theme.stepColor
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    schedule: List<DaySchedule>,
    lectures: List<Lecture>,
    lecturesById: Map<String, Lecture>,
    activeDayIndex: Int,
    dayStats: DayStats,
    openStatsSubjects: Set<Subject>,
    onToggleSubjectAccordion: (Subject) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val p = PlannerTheme.palette
    val weekSlice = schedule.drop(activeDayIndex).take(7)
    var weekPctSum = 0
    var weekDone = 0
    var weekTotal = 0
    var weekMins = 0
    weekSlice.forEach { d ->
        val s = ScheduleEngine.getDayStats(d, lecturesById)
        weekPctSum += s.pct
        weekDone += s.done
        weekTotal += s.total
        weekMins += s.mins
    }
    val weekPct = if (weekSlice.isNotEmpty()) (weekPctSum.toFloat() / weekSlice.size).roundToInt() else 0

    val modTotal = lectures.size
    val modDone = lectures.count { it.isDone }
    val modStepsDone = lectures.sumOf { it.doneStepsCount }
    val modPct = if (modTotal > 0) ((modStepsDone / (modTotal * 4.0)) * 100.0).roundToInt() else 0
    val modRemHours = lectures.sumOf { ScheduleEngine.remainingHoursFor(it) }

    val chartDays = schedule.filter { !it.isExamDay }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            start = 14.dp,
            end = 14.dp,
            top = 8.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "stats_cards") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryStatCard(
                    title = "إحصائيات اليوم",
                    pct = dayStats.pct,
                    subtitle = "${dayStats.done}/${dayStats.total} محاضرات • ${DateUtils.fmtDuration(dayStats.mins)}"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SummaryStatCard(
                        title = "الأسبوع",
                        pct = weekPct,
                        subtitle = "$weekDone/$weekTotal محاضرات\n${DateUtils.fmtDuration(weekMins)}",
                        modifier = Modifier.weight(1f),
                        compact = true
                    )
                    SummaryStatCard(
                        title = "المديول كامل",
                        pct = modPct,
                        subtitle = "$modDone/$modTotal محاضرات\nمتبقي ${String.format(java.util.Locale.US, "%.1f", modRemHours)}س",
                        modifier = Modifier.weight(1f),
                        compact = true
                    )
                }
            }
        }

        item(key = "chart_daily_hours") {
            DailyHoursChartCard(
                days = chartDays,
                lecturesById = lecturesById,
                activeDayIndex = activeDayIndex
            )
        }

        item(key = "chart_subjects") {
            SubjectCompletionChartCard(lectures = lectures)
        }

        item(key = "chart_steps") {
            SubtaskCompletionChartCard(lectures = lectures)
        }

        item(key = "chart_grouped") {
            SubjectSubtasksGroupedChartCard(lectures = lectures)
        }

        item(key = "subject_accordions") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(p.cardRadius),
                color = p.surface,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "تفاصيل المواد والمهام الفرعية",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = p.modeColor
                    )
                    Subject.coreSubjects.forEach { subj ->
                        SubjectAccordionCard(
                            subject = subj,
                            lectures = lectures.filter { it.subject == subj },
                            isOpen = openStatsSubjects.contains(subj),
                            onToggle = { onToggleSubjectAccordion(subj) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    pct: Int,
    subtitle: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val p = PlannerTheme.palette
    val col = progressColor(pct)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 14.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = p.modeColor
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$pct%",
                    fontSize = if (compact) 24.sp else 30.sp,
                    fontWeight = FontWeight.Black,
                    color = col
                )
                ProgressRing(
                    pct = pct,
                    size = if (compact) 46.dp else 56.dp,
                    strokeWidth = if (compact) 4.5.dp else 5.dp,
                    color = col
                )
            }
            ProgressBarTrack(pct = pct, color = col, height = 6.dp)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = p.textSecondary
            )
        }
    }
}

@Composable
private fun DailyHoursChartCard(
    days: List<DaySchedule>,
    lecturesById: Map<String, Lecture>,
    activeDayIndex: Int
) {
    val p = PlannerTheme.palette
    val maxMins = max(180, days.maxOfOrNull { ScheduleEngine.getDayStats(it, lecturesById).mins } ?: 180)
    val scrollState = rememberScrollState()

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "ساعات المذاكرة اليومية",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = p.modeColor
            )
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                LegendChip(color = p.success, label = "الساعات المنجزة")
                LegendChip(color = p.modeColor.copy(alpha = 0.45f), label = "ساعات اليوم")
            }

            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(scrollState)
                        .padding(top = 6.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    days.forEachIndexed { idx, day ->
                        val ds = ScheduleEngine.getDayStats(day, lecturesById)
                        val totalH = ((ds.mins.toFloat() / maxMins) * 90f).coerceAtLeast(10f)
                        val doneH = if (ds.doneMins > 0) ((ds.doneMins.toFloat() / maxMins) * 90f).coerceAtLeast(8f) else 0f
                        val totalLabel = String.format(java.util.Locale.US, "%.1f", ds.mins / 60f)
                        val doneLabel = String.format(java.util.Locale.US, "%.1f", ds.doneMins / 60f)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier.width(38.dp)
                        ) {
                            Text(
                                text = "${totalLabel}س",
                                color = p.textSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .width(30.dp)
                                    .height(92.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(30.dp)
                                        .height(totalH.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(p.modeColor.copy(alpha = if (idx == activeDayIndex) 0.38f else 0.20f))
                                )
                                if (doneH > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .width(20.dp)
                                            .height(doneH.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(p.success)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = DateUtils.dayOfMonthNumber(day.date).toString(),
                                color = if (idx == activeDayIndex) p.modeColor else p.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            if (ds.doneMins > 0) {
                                Text(
                                    text = "${doneLabel}س",
                                    color = p.doneTitleText,
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Spacer(modifier = Modifier.height(11.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    val p = PlannerTheme.palette
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Text(text = label, color = p.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun SubjectCompletionChartCard(lectures: List<Lecture>) {
    val p = PlannerTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "نسب إنجاز المواد",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = p.modeColor
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Subject.coreSubjects.forEach { subj ->
                        val list = lectures.filter { it.subject == subj }
                        val n = max(1, list.size)
                        val pct = ((list.sumOf { it.doneStepsCount } / (n * 4.0)) * 100.0).roundToInt()
                        val col = p.subjectColor(subj)
                        SimpleBarColumn(
                            label = subj.label,
                            pct = pct,
                            labelColor = col,
                            barColor = if (pct == 0) NeutralMutedSlate else col,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtaskCompletionChartCard(lectures: List<Lecture>) {
    val p = PlannerTheme.palette
    val total = max(1, lectures.size)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "توزيع المهام الفرعية",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = p.modeColor
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.Bottom
            ) {
                StepKey.entries.forEach { step ->
                    val count = lectures.count { it.isStepDone(step) }
                    val pct = ((count.toDouble() / total) * 100.0).roundToInt()
                    val col = stepColor(step)
                    SimpleBarColumn(
                        label = step.labelAr,
                        pct = pct,
                        labelColor = col,
                        barColor = if (pct == 0) NeutralMutedSlate else col,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SimpleBarColumn(
    label: String,
    pct: Int,
    labelColor: Color,
    barColor: Color,
    modifier: Modifier = Modifier
) {
    val barHeight = ((pct / 100f) * 86f).coerceAtLeast(6f)
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Bottom
    ) {
        Text(
            text = "$pct%",
            color = barColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(barHeight.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(barColor)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            color = labelColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun SubjectSubtasksGroupedChartCard(lectures: List<Lecture>) {
    val p = PlannerTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "مقارنة المواد مع المهام الفرعية الأربع",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = p.modeColor
            )
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Subject.coreSubjects.forEach { subj ->
                        val list = lectures.filter { it.subject == subj }
                        val n = max(1, list.size)
                        val overallPct = ((list.sumOf { it.doneStepsCount } / (n * 4.0)) * 100.0).roundToInt()
                        val vals = buildList {
                            add(overallPct to p.subjectColor(subj))
                            StepKey.entries.forEach { step ->
                                val sp = ((list.count { it.isStepDone(step) }.toDouble() / n) * 100.0).roundToInt()
                                add(sp to stepColor(step))
                            }
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.Bottom,
                                modifier = Modifier.height(92.dp)
                            ) {
                                vals.forEach { (pct, col) ->
                                    val barCol = if (pct == 0) NeutralMutedSlate else col
                                    val h = ((pct / 100f) * 74f).coerceAtLeast(5f)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Text(
                                            text = "$pct",
                                            color = barCol,
                                            fontSize = 7.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Box(
                                            modifier = Modifier
                                                .width(15.dp)
                                                .height(h.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(barCol)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = subj.label,
                                color = p.subjectColor(subj),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SubjectAccordionCard(
    subject: Subject,
    lectures: List<Lecture>,
    isOpen: Boolean,
    onToggle: () -> Unit
) {
    val p = PlannerTheme.palette
    val n = max(1, lectures.size)
    val doneLectures = lectures.count { it.isDone }
    val pct = ((lectures.sumOf { it.doneStepsCount } / (n * 4.0)) * 100.0).roundToInt()
    val subjCol = p.subjectColor(subject)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Black.copy(alpha = 0.22f))
            .border(1.dp, p.border, RoundedCornerShape(14.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        text = "${subject.label} ($doneLectures/${lectures.size})",
                        color = subjCol,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ProgressRing(
                        pct = pct,
                        size = 38.dp,
                        strokeWidth = 3.8.dp,
                        color = progressColor(pct)
                    )
                    CollapseChevronButton(
                        isOpen = isOpen,
                        onClick = onToggle,
                        testTag = "stat_subj_${subject.key}"
                    )
                }
            }
            ProgressBarTrack(pct = pct, color = subjCol, height = 6.dp)
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StepKey.entries.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { step ->
                            val doneCount = lectures.count { it.isStepDone(step) }
                            val sp = ((doneCount.toDouble() / n) * 100.0).roundToInt()
                            val stepCol = stepColor(step)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color.Black.copy(alpha = 0.25f))
                                    .border(1.dp, stepCol.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                    .padding(9.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = step.labelAr,
                                        color = stepCol,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "($doneCount/${lectures.size})",
                                            color = if (sp == 0) NeutralMutedSlate else stepCol,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        ProgressRing(
                                            pct = sp,
                                            size = 32.dp,
                                            strokeWidth = 3.dp,
                                            color = progressColor(sp)
                                        )
                                    }
                                }
                                ProgressBarTrack(pct = sp, color = progressColor(sp), height = 4.5.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
