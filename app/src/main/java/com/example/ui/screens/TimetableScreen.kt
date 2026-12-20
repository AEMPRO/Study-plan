package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.DayStats
import com.example.data.ScheduleSlot
import com.example.data.SlotType
import com.example.data.TimetableLayout
import com.example.ui.components.DayNavBar
import com.example.ui.components.MetaPill
import com.example.ui.components.SegmentedOptionBar
import com.example.ui.components.SubjectTag
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.TimelineBreakGray
import com.example.ui.theme.TimelineEndRose
import com.example.ui.theme.TimelineStartGreen

@Composable
fun TimetableScreen(
    day: DaySchedule,
    dayStats: DayStats,
    dayIndex: Int,
    totalDays: Int,
    layout: TimetableLayout,
    onSelectLayout: (TimetableLayout) -> Unit,
    onStepDay: (Int) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val p = PlannerTheme.palette
    val slots = day.slots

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
        item(key = "tt_day_nav") {
            DayNavBar(
                day = day,
                dayStats = dayStats,
                dayIndex = dayIndex,
                totalDays = totalDays,
                onStepDay = onStepDay
            )
        }

        item(key = "tt_card") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(p.cardRadius),
                color = p.surface,
                border = BorderStroke(1.dp, p.border)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الخط الزمني",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = p.textSecondary
                        )
                        SegmentedOptionBar(
                            options = listOf(
                                TimetableLayout.VERTICAL to "↕ رأسي",
                                TimetableLayout.HORIZONTAL to "↔ أفقي"
                            ),
                            selected = layout,
                            onSelect = onSelectLayout
                        )
                    }

                    if (slots.isEmpty()) {
                        Text(
                            text = "لا توجد حصص متبقية في هذا اليوم.",
                            color = p.textSecondary,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                            textAlign = TextAlign.Center
                        )
                    } else if (layout == TimetableLayout.VERTICAL) {
                        VerticalTimelineRail(slots = slots)
                    } else {
                        HorizontalTimelineRail(slots = slots)
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalTimelineRail(slots: List<ScheduleSlot>) {
    val p = PlannerTheme.palette
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        slots.forEachIndexed { idx, slot ->
            val isFirst = idx == 0
            val isLast = idx == slots.lastIndex
            val isBreak = slot.type == SlotType.BREAK
            val prevIsBreak = idx > 0 && slots[idx - 1].type == SlotType.BREAK
            val startCol = when {
                isFirst -> TimelineStartGreen
                isBreak || prevIsBreak -> TimelineBreakGray
                else -> p.modeColor
            }
            val endCol = when {
                isLast -> TimelineEndRose
                isBreak -> TimelineBreakGray
                else -> p.modeColor
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                verticalAlignment = Alignment.Top
            ) {
                // Rail dot + connecting vertical line
                Box(
                    modifier = Modifier
                        .width(20.dp)
                        .fillMaxHeight()
                        .drawBehind {
                            val cx = size.width / 2f
                            if (isBreak) {
                                drawLine(
                                    color = TimelineBreakGray.copy(alpha = 0.85f),
                                    start = Offset(cx, 0f),
                                    end = Offset(cx, size.height),
                                    strokeWidth = 2.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                )
                            } else {
                                drawLine(
                                    brush = Brush.verticalGradient(listOf(p.modeColor, p.accent)),
                                    start = Offset(cx, 0f),
                                    end = Offset(cx, size.height),
                                    strokeWidth = 2.5.dp.toPx(),
                                    alpha = 0.8f
                                )
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(startCol)
                            .border(2.dp, p.modeBg, CircleShape)
                    )
                    if (isLast && slot.endMin != null) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(endCol)
                                .border(2.dp, p.modeBg, CircleShape)
                        )
                    }
                }

                // Start/End time labels column
                Column(
                    modifier = Modifier
                        .width(74.dp)
                        .fillMaxHeight()
                        .padding(horizontal = 4.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = if (slot.type == SlotType.EXAM) "اليوم"
                            else slot.startMin?.let { DateUtils.fmtMin(it) }.orEmpty(),
                            color = startCol,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1
                        )
                        if (isFirst && slot.type != SlotType.EXAM) {
                            Text(
                                text = "بداية اليوم",
                                color = TimelineStartGreen,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (isLast && slot.endMin != null) {
                        Column(modifier = Modifier.padding(top = 6.dp)) {
                            Text(
                                text = DateUtils.fmtMin(slot.endMin),
                                color = endCol,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                            Text(
                                text = "نهاية اليوم",
                                color = TimelineEndRose,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Content block
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(vertical = 4.dp)
                ) {
                    TimelineBlockCard(slot = slot)
                }
            }
        }
    }
}

@Composable
private fun HorizontalTimelineRail(slots: List<ScheduleSlot>) {
    val p = PlannerTheme.palette
    val scrollState = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        slots.forEachIndexed { idx, slot ->
            val isFirst = idx == 0
            val isLast = idx == slots.lastIndex
            val isBreak = slot.type == SlotType.BREAK
            val startCol = when {
                isFirst -> TimelineStartGreen
                isBreak -> TimelineBreakGray
                else -> p.modeColor
            }
            val endCol = if (isLast) TimelineEndRose else p.modeColor

            Column(
                modifier = Modifier.width(215.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        if (isFirst && slot.type != SlotType.EXAM) {
                            Text(
                                text = "بداية اليوم",
                                color = TimelineStartGreen,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = if (slot.type == SlotType.EXAM) "اليوم"
                            else slot.startMin?.let { DateUtils.fmtMin(it) }.orEmpty(),
                            color = startCol,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (isLast && slot.endMin != null) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "نهاية اليوم",
                                color = TimelineEndRose,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = DateUtils.fmtMin(slot.endMin),
                                color = endCol,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                // Track line + node dot
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .drawBehind {
                            val cy = size.height / 2f
                            if (isBreak) {
                                drawLine(
                                    color = TimelineBreakGray.copy(alpha = 0.85f),
                                    start = Offset(0f, cy),
                                    end = Offset(size.width, cy),
                                    strokeWidth = 2.5.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))
                                )
                            } else {
                                drawLine(
                                    brush = Brush.horizontalGradient(listOf(p.accent, p.modeColor)),
                                    start = Offset(0f, cy),
                                    end = Offset(size.width, cy),
                                    strokeWidth = 2.5.dp.toPx(),
                                    alpha = 0.85f
                                )
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(startCol)
                    )
                    if (isLast) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(endCol)
                        )
                    }
                }

                TimelineBlockCard(slot = slot, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun TimelineBlockCard(
    slot: ScheduleSlot,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val isBreak = slot.type == SlotType.BREAK
    val accent = when (slot.type) {
        SlotType.BREAK -> TimelineBreakGray
        SlotType.EXAM -> p.success
        else -> p.subjectColor(slot.subject)
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        shape = RoundedCornerShape(12.dp),
        color = if (isBreak) TimelineBreakGray.copy(alpha = 0.08f) else p.surfaceSoft,
        border = BorderStroke(
            1.dp,
            if (isBreak) TimelineBreakGray.copy(alpha = 0.35f) else p.border
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (slot.type == SlotType.EXAM) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.School, contentDescription = null, tint = p.success, modifier = Modifier.size(18.dp))
                    Text(
                        text = slot.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = p.text
                    )
                }
            } else if (isBreak) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Coffee, contentDescription = null, tint = TimelineBreakGray, modifier = Modifier.size(16.dp))
                    Text(
                        text = "استراحة",
                        color = p.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                MetaPill(text = DateUtils.fmtDuration(slot.mins))
            } else {
                Box(
                    modifier = Modifier
                        .width(3.5.dp)
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = slot.title,
                            color = p.text,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SubjectTag(
                        subject = slot.subject,
                        labelOverride = if (slot.type == SlotType.REVISION) "مراجعة" else null
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                MetaPill(text = DateUtils.fmtDuration(slot.mins), highlighted = true)
            }
        }
    }
}
