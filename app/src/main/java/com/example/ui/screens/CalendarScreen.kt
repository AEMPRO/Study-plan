package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CalendarMode
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.Lecture
import com.example.data.ScheduleEngine
import com.example.data.SlotType
import com.example.ui.components.SegmentedOptionBar
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.progressColor

private val ARABIC_DOW_SHORT = listOf("سبت", "أحد", "إثنين", "ثلاثاء", "أربعاء", "خميس", "جمعة")

@Composable
fun CalendarScreen(
    schedule: List<DaySchedule>,
    lecturesById: Map<String, Lecture>,
    activeDayIndex: Int,
    calendarMode: CalendarMode,
    onSelectMode: (CalendarMode) -> Unit,
    onOpenDay: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val p = PlannerTheme.palette
    val today = DateUtils.todayStr()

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
        item(key = "cal_container") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(p.cardRadius),
                color = p.surface,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "التقويم",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = p.textSecondary
                        )
                        SegmentedOptionBar(
                            options = listOf(
                                CalendarMode.MONTH to "▦ شهر",
                                CalendarMode.WEEK to "◫ أسبوع",
                                CalendarMode.CARDS to "▤ بطاقات"
                            ),
                            selected = calendarMode,
                            onSelect = onSelectMode
                        )
                    }

                    when (calendarMode) {
                        CalendarMode.MONTH, CalendarMode.WEEK -> {
                            val startW = if (calendarMode == CalendarMode.WEEK) (activeDayIndex / 7) * 7 else 0
                            val visibleList = if (calendarMode == CalendarMode.WEEK) {
                                schedule.drop(startW).take(7)
                            } else {
                                schedule
                            }
                            CalendarGridSection(
                                days = visibleList,
                                startIndex = startW,
                                blankLeading = if (calendarMode == CalendarMode.MONTH && visibleList.isNotEmpty()) {
                                    DateUtils.saturdayBasedOffset(visibleList.first().date)
                                } else 0,
                                lecturesById = lecturesById,
                                today = today,
                                onOpenDay = onOpenDay
                            )
                        }
                        CalendarMode.CARDS -> {
                            CalendarCardsSection(
                                schedule = schedule,
                                lecturesById = lecturesById,
                                today = today,
                                onOpenDay = onOpenDay
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarGridSection(
    days: List<DaySchedule>,
    startIndex: Int,
    blankLeading: Int,
    lecturesById: Map<String, Lecture>,
    today: String,
    onOpenDay: (Int) -> Unit
) {
    val p = PlannerTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Day of week header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ARABIC_DOW_SHORT.forEach { dow ->
                Text(
                    text = dow,
                    color = p.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        val cells = buildList<Pair<Int, DaySchedule>?> {
            repeat(blankLeading) { add(null) }
            days.forEachIndexed { offset, day -> add((startIndex + offset) to day) }
        }
        val rows = cells.chunked(7)
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                for (i in 0 until 7) {
                    val item = row.getOrNull(i)
                    if (item == null) {
                        Box(modifier = Modifier.weight(1f))
                    } else {
                        val (realIdx, day) = item
                        val ds = ScheduleEngine.getDayStats(day, lecturesById)
                        val isToday = day.date == today
                        val bgBrush = when {
                            day.isExamDay || ds.pct == 100 -> Brush.linearGradient(
                                listOf(p.success.copy(alpha = 0.42f), p.modeColor.copy(alpha = 0.25f))
                            )
                            ds.pct >= 50 -> Brush.linearGradient(
                                listOf(p.success.copy(alpha = 0.26f), p.surface)
                            )
                            ds.done > 0 -> Brush.linearGradient(
                                listOf(p.modeColor.copy(alpha = 0.18f), p.surface)
                            )
                            else -> Brush.linearGradient(
                                listOf(Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.03f))
                            )
                        }
                        val borderCol = when {
                            isToday -> p.modeColor
                            day.isExamDay || ds.pct == 100 -> Color(0xFF34D399)
                            else -> p.border
                        }
                        val studySlots = day.allSlots.filter { it.type == SlotType.STUDY }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenDay(realIdx) }
                                .testTag("cal_day_$realIdx"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(bgBrush)
                                    .border(if (isToday) 2.dp else 1.dp, borderCol, RoundedCornerShape(11.dp))
                                    .padding(4.dp)
                            ) {
                                Text(
                                    text = DateUtils.dayOfMonthNumber(day.date).toString(),
                                    color = p.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                                Row(
                                    modifier = Modifier.align(Alignment.BottomStart),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    studySlots.take(5).forEach { sl ->
                                        val done = sl.lectureId?.let { lecturesById[it]?.isDone } == true
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(if (done) Color(0xFF34D399) else p.modeColor)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (day.isExamDay) "🎓" else "${ds.pct}%",
                                color = if (day.isExamDay) p.modeColor else progressColor(ds.pct),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarCardsSection(
    schedule: List<DaySchedule>,
    lecturesById: Map<String, Lecture>,
    today: String,
    onOpenDay: (Int) -> Unit
) {
    val p = PlannerTheme.palette
    val rows = schedule.mapIndexed { idx, day -> idx to day }.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { (idx, day) ->
                    val ds = ScheduleEngine.getDayStats(day, lecturesById)
                    val isToday = day.date == today
                    val items = day.allSlots.filter { it.type == SlotType.STUDY || it.type == SlotType.REVISION }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenDay(idx) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.03f),
                        border = BorderStroke(if (isToday) 1.5.dp else 1.dp, if (isToday) p.modeColor else p.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = DateUtils.monthDayShort(day.date),
                                    color = p.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (day.isExamDay) "🎓" else "${ds.pct}%",
                                    color = progressColor(ds.pct),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                            if (items.isEmpty()) {
                                Text(
                                    text = if (day.isExamDay) "يوم الامتحان" else "راحة",
                                    color = p.textSecondary,
                                    fontSize = 11.sp
                                )
                            } else {
                                items.take(4).forEach { sl ->
                                    Text(
                                        text = "• ${sl.title}",
                                        color = p.textSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
                if (pair.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
