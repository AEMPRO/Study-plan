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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.DayStats
import com.example.data.Lecture
import com.example.data.ScheduleSlot
import com.example.data.SlotType
import com.example.data.StepKey
import com.example.data.Subject
import com.example.ui.components.CollapseChevronButton
import com.example.ui.components.DayNavBar
import com.example.ui.components.MetaPill
import com.example.ui.components.ProgressBarTrack
import com.example.ui.components.ProgressRing
import com.example.ui.components.SubjectTag
import com.example.ui.components.openUrlSafely
import com.example.ui.theme.NeutralMutedSlate
import com.example.ui.theme.PlannerTheme
import com.example.ui.theme.progressColor
import com.example.ui.theme.stepColor

@Composable
fun TasksScreen(
    day: DaySchedule,
    dayStats: DayStats,
    dayIndex: Int,
    totalDays: Int,
    lecturesById: Map<String, Lecture>,
    expandedMainCards: Set<String>,
    openSubtasks: Set<String>,
    doneSectionCollapsed: Boolean,
    onStepDay: (Int) -> Unit,
    onToggleMainCard: (String) -> Unit,
    onToggleSubtasks: (String) -> Unit,
    onToggleStep: (String, StepKey) -> Unit,
    onMarkAllToggle: (String) -> Unit,
    onToggleDoneSection: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp)
) {
    val allSlots = day.allSlots
    val pendingSlots = allSlots.filter { slot ->
        when (slot.type) {
            SlotType.STUDY -> {
                val lec = slot.lectureId?.let { lecturesById[it] }
                lec != null && !lec.isDone
            }
            else -> true
        }
    }
    val doneSlots = allSlots.filter { slot ->
        slot.type == SlotType.STUDY && (slot.lectureId?.let { lecturesById[it]?.isDone } == true)
    }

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
        item(key = "progress_card") {
            TodayProgressCard(dayStats = dayStats)
        }

        item(key = "day_nav") {
            DayNavBar(
                day = day,
                dayStats = dayStats,
                dayIndex = dayIndex,
                totalDays = totalDays,
                onStepDay = onStepDay
            )
        }

        if (pendingSlots.isEmpty() && doneSlots.isEmpty()) {
            item(key = "rest_day") {
                RestDayCard()
            }
        } else {
            items(
                items = pendingSlots,
                key = { slot -> "p_${slot.date}_${slot.type.key}_${slot.lectureId ?: slot.orderIndex}_${slot.startMin}" }
            ) { slot ->
                when (slot.type) {
                    SlotType.EXAM -> ExamDayCard(title = slot.title)
                    SlotType.BREAK -> BreakRowCard(slot = slot)
                    SlotType.REVISION -> RevisionCard(slot = slot)
                    SlotType.STUDY -> {
                        val lec = slot.lectureId?.let { lecturesById[it] }
                        if (lec != null) {
                            PendingLectureCard(
                                slot = slot,
                                lecture = lec,
                                isExpanded = expandedMainCards.contains(lec.id),
                                isSubtasksOpen = openSubtasks.contains(lec.id),
                                onToggleMain = { onToggleMainCard(lec.id) },
                                onToggleSub = { onToggleSubtasks(lec.id) },
                                onToggleStep = { step -> onToggleStep(lec.id, step) },
                                onMarkAll = { onMarkAllToggle(lec.id) }
                            )
                        }
                    }
                }
            }
        }

        if (doneSlots.isNotEmpty()) {
            item(key = "done_header") {
                DoneSectionHeader(
                    count = doneSlots.size,
                    isCollapsed = doneSectionCollapsed,
                    onClick = onToggleDoneSection
                )
            }

            if (!doneSectionCollapsed) {
                items(
                    items = doneSlots,
                    key = { slot -> "d_${slot.date}_${slot.lectureId}_${slot.orderIndex}" }
                ) { slot ->
                    val lec = slot.lectureId?.let { lecturesById[it] }
                    if (lec != null) {
                        DoneLectureCard(
                            slot = slot,
                            lecture = lec,
                            isOpen = openSubtasks.contains(lec.id),
                            onToggleSub = { onToggleSubtasks(lec.id) },
                            onToggleStep = { step -> onToggleStep(lec.id, step) },
                            onMarkAll = { onMarkAllToggle(lec.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayProgressCard(dayStats: DayStats) {
    val p = PlannerTheme.palette
    val col = progressColor(dayStats.pct)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "إنجاز اليوم: ${dayStats.done} / ${dayStats.total}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = p.textSecondary
                    )
                    Text(
                        text = "مدة اليوم: ${DateUtils.fmtDuration(dayStats.mins)}",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = p.textSecondary
                    )
                }
                Text(
                    text = "${dayStats.pct}%",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = col
                )
            }
            ProgressBarTrack(pct = dayStats.pct, color = col, height = 7.dp)
        }
    }
}

@Composable
private fun RestDayCard() {
    val p = PlannerTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Text(
            text = "يوم راحة — خذ نفساً عميقاً واستعد لليوم التالي.",
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
            color = p.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(24.dp)
        )
    }
}

@Composable
private fun ExamDayCard(title: String) {
    val p = PlannerTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.success.copy(alpha = 0.14f),
        border = BorderStroke(1.5.dp, p.success.copy(alpha = 0.6f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = p.doneTitleText,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = p.text,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun BreakRowCard(slot: ScheduleSlot) {
    val p = PlannerTheme.palette
    val dashColor = p.border
    val radius = p.cardRadius * 0.75f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(radius))
            .background(Color.White.copy(alpha = 0.02f))
            .drawWithContent {
                drawContent()
                drawRoundRect(
                    color = dashColor,
                    style = Stroke(
                        width = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx(), radius.toPx())
                )
            }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Coffee,
                contentDescription = null,
                tint = p.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "استراحة",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = p.textSecondary
            )
        }
        val rangeText = if (slot.startMin != null && slot.endMin != null) {
            "${DateUtils.fmtMin(slot.startMin)} – ${DateUtils.fmtMin(slot.endMin)} (${DateUtils.fmtDuration(slot.mins)})"
        } else {
            DateUtils.fmtDuration(slot.mins)
        }
        Text(
            text = rangeText,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = p.textSecondary
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RevisionCard(slot: ScheduleSlot) {
    val p = PlannerTheme.palette
    val accent = p.revision
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .drawWithContent {
                drawContent()
                drawLine(
                    color = accent,
                    start = Offset(size.width - 2.dp.toPx(), 10.dp.toPx()),
                    end = Offset(size.width - 2.dp.toPx(), size.height - 10.dp.toPx()),
                    strokeWidth = 4.dp.toPx()
                )
            },
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(p.surface, accent.copy(alpha = 0.14f))
                    )
                )
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = slot.title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = p.text
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SubjectTag(subject = Subject.REVISION, labelOverride = "مراجعة")
                if (slot.startMin != null && slot.endMin != null) {
                    MetaPill(text = "${DateUtils.fmtMin(slot.startMin)} – ${DateUtils.fmtMin(slot.endMin)}")
                }
                MetaPill(text = "⏱ ${DateUtils.fmtDuration(slot.mins)}", highlighted = true)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PendingLectureCard(
    slot: ScheduleSlot,
    lecture: Lecture,
    isExpanded: Boolean,
    isSubtasksOpen: Boolean,
    onToggleMain: () -> Unit,
    onToggleSub: () -> Unit,
    onToggleStep: (StepKey) -> Unit,
    onMarkAll: () -> Unit
) {
    val p = PlannerTheme.palette
    val context = LocalContext.current
    val subjCol = p.subjectColor(lecture.subject)
    val doneCount = lecture.doneStepsCount
    val subPct = lecture.progressPct
    val ringCol = if (doneCount > 0) progressColor(subPct) else NeutralMutedSlate

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lecture_card_${lecture.id}"),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.surface,
        border = BorderStroke(1.dp, p.border)
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(p.surface, subjCol.copy(alpha = 0.14f))
                    )
                )
                .drawWithContent {
                    drawContent()
                    drawLine(
                        color = subjCol,
                        start = Offset(size.width - 2.dp.toPx(), 0f),
                        end = Offset(size.width - 2.dp.toPx(), size.height),
                        strokeWidth = 4.dp.toPx()
                    )
                }
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleMain),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = lecture.title,
                            style = if (isExpanded) {
                                MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black)
                            } else {
                                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            },
                            color = p.text,
                            maxLines = if (isExpanded) 4 else 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (!isExpanded) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SubjectTag(subject = lecture.subject)
                            if (lecture.link.isNotBlank()) {
                                WatchPillButton(
                                    label = "مشاهدة",
                                    compact = true,
                                    onClick = { openUrlSafely(context, lecture.link) },
                                    testTag = "watch_compact_${lecture.id}"
                                )
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SubjectTag(subject = lecture.subject)
                            if (lecture.pagesRef.isNotBlank()) {
                                MetaPill(text = lecture.pagesRef)
                            }
                            MetaPill(text = "⏱ ${DateUtils.fmtDuration(slot.mins)}", highlighted = true)
                            if (slot.startMin != null && slot.endMin != null) {
                                MetaPill(text = "${DateUtils.fmtMin(slot.startMin)} – ${DateUtils.fmtMin(slot.endMin)}")
                            }
                        }
                    }
                }

                if (!isExpanded) {
                    ProgressRing(
                        pct = subPct,
                        size = 40.dp,
                        strokeWidth = 3.8.dp,
                        color = ringCol
                    )
                }

                CollapseChevronButton(
                    isOpen = isExpanded,
                    onClick = onToggleMain,
                    testTag = "expand_main_${lecture.id}"
                )

                MainCheckButton(
                    checked = false,
                    onClick = onMarkAll,
                    testTag = "check_all_${lecture.id}"
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (lecture.link.isNotBlank() || lecture.extraLinks.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (lecture.link.isNotBlank()) {
                                WatchPillButton(
                                    label = "مشاهدة المحاضرة",
                                    compact = false,
                                    onClick = { openUrlSafely(context, lecture.link) },
                                    testTag = "watch_full_${lecture.id}"
                                )
                            }
                            lecture.extraLinks.forEachIndexed { idx, url ->
                                ExtraLinkChip(
                                    label = "جزء ${idx + 2}",
                                    onClick = { openUrlSafely(context, url) }
                                )
                            }
                        }
                    }

                    SubtasksBox(
                        lecture = lecture,
                        isOpen = isSubtasksOpen,
                        onToggleOpen = onToggleSub,
                        onToggleStep = onToggleStep
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DoneLectureCard(
    slot: ScheduleSlot,
    lecture: Lecture,
    isOpen: Boolean,
    onToggleSub: () -> Unit,
    onToggleStep: (StepKey) -> Unit,
    onMarkAll: () -> Unit
) {
    val p = PlannerTheme.palette
    val context = LocalContext.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("done_lecture_${lecture.id}"),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.success.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, p.success.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onToggleSub),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Text(
                            text = lecture.title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = if (!isOpen) FontStyle.Italic else FontStyle.Normal,
                                textDecoration = if (!isOpen) TextDecoration.LineThrough else TextDecoration.None
                            ),
                            color = if (!isOpen) p.doneTitleText else p.text,
                            maxLines = if (isOpen) 4 else 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Start,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (!isOpen) {
                        SubjectTag(subject = lecture.subject)
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            SubjectTag(subject = lecture.subject)
                            if (lecture.pagesRef.isNotBlank()) MetaPill(text = lecture.pagesRef)
                            MetaPill(text = "⏱ ${DateUtils.fmtDuration(slot.mins)}", highlighted = true)
                            if (slot.startMin != null && slot.endMin != null) {
                                MetaPill(text = "${DateUtils.fmtMin(slot.startMin)} – ${DateUtils.fmtMin(slot.endMin)}")
                            }
                        }
                    }
                }

                if (!isOpen) {
                    ProgressRing(
                        pct = 100,
                        size = 40.dp,
                        strokeWidth = 3.8.dp,
                        color = p.success
                    )
                }

                CollapseChevronButton(
                    isOpen = isOpen,
                    onClick = onToggleSub,
                    testTag = "expand_done_${lecture.id}"
                )

                MainCheckButton(
                    checked = true,
                    onClick = onMarkAll,
                    testTag = "undo_done_${lecture.id}"
                )
            }

            AnimatedVisibility(
                visible = isOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (lecture.extraLinks.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            lecture.extraLinks.forEachIndexed { idx, url ->
                                ExtraLinkChip(
                                    label = "جزء ${idx + 2}",
                                    onClick = { openUrlSafely(context, url) }
                                )
                            }
                        }
                    }
                    SubtasksBox(
                        lecture = lecture,
                        isOpen = true,
                        onToggleOpen = onToggleSub,
                        onToggleStep = onToggleStep
                    )
                }
            }
        }
    }
}

@Composable
private fun SubtasksBox(
    lecture: Lecture,
    isOpen: Boolean,
    onToggleOpen: () -> Unit,
    onToggleStep: (StepKey) -> Unit
) {
    val p = PlannerTheme.palette
    val doneCount = lecture.doneStepsCount
    val pct = lecture.progressPct
    val barColor = if (doneCount > 0) progressColor(pct) else NeutralMutedSlate

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(p.cardRadius * 0.7f))
            .background(Color.Black.copy(alpha = 0.22f))
            .border(1.dp, p.border, RoundedCornerShape(p.cardRadius * 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleOpen)
                .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المهام الفرعية ($doneCount/4)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = p.text
                    )
                    Text(
                        text = "$pct%",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Black),
                        color = barColor
                    )
                }
                ProgressBarTrack(pct = pct, color = barColor, height = 5.dp)
            }

            CollapseChevronButton(
                isOpen = isOpen,
                onClick = onToggleOpen,
                testTag = "toggle_sub_${lecture.id}"
            )
        }

        AnimatedVisibility(
            visible = isOpen,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, p.border.copy(alpha = 0.5f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val rows = StepKey.entries.chunked(2)
                rows.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        pair.forEach { step ->
                            StepChipItem(
                                step = step,
                                checked = lecture.isStepDone(step),
                                onClick = { onToggleStep(step) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("step_${lecture.id}_${step.key}")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepChipItem(
    step: StepKey,
    checked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    val col = stepColor(step)
    val bg = if (checked) p.success.copy(alpha = 0.16f) else col.copy(alpha = 0.09f)
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, col.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(19.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (checked) p.success else Color.Transparent)
                .border(1.5.dp, if (checked) p.success else col, RoundedCornerShape(6.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF022C22),
                    modifier = Modifier.size(13.dp)
                )
            }
        }
        Text(
            text = step.labelAr,
            color = col,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontStyle = if (checked) FontStyle.Italic else FontStyle.Normal,
            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
            maxLines = 1
        )
    }
}

@Composable
private fun MainCheckButton(
    checked: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val p = PlannerTheme.palette
    val cd = stringResource(R.string.cd_mark_complete)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = cd }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (checked) p.success else Color.Transparent)
                .border(
                    width = 2.dp,
                    color = if (checked) p.success else p.borderStrong,
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (checked) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = Color(0xFF022C22),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun WatchPillButton(
    label: String,
    compact: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    val p = PlannerTheme.palette
    val shape = if (compact) CircleShape else RoundedCornerShape(p.cardRadius * 0.65f)
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(Brush.horizontalGradient(listOf(p.watchStart, p.watchEnd)))
            .clickable(onClick = onClick)
            .padding(
                horizontal = if (compact) 11.dp else 14.dp,
                vertical = if (compact) 5.dp else 10.dp
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PlayArrow,
                contentDescription = null,
                tint = p.watchText,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Text(
                text = label,
                color = p.watchText,
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ExtraLinkChip(
    label: String,
    onClick: () -> Unit
) {
    val p = PlannerTheme.palette
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .background(p.surfaceSoft)
            .border(1.dp, p.borderStrong, CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = p.accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            Icon(
                imageVector = Icons.Rounded.OpenInNew,
                contentDescription = null,
                tint = p.accent,
                modifier = Modifier.size(13.dp)
            )
        }
    }
}

@Composable
private fun DoneSectionHeader(
    count: Int,
    isCollapsed: Boolean,
    onClick: () -> Unit
) {
    val p = PlannerTheme.palette
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp)
            .clip(RoundedCornerShape(p.cardRadius))
            .clickable(onClick = onClick)
            .testTag("done_section_header"),
        shape = RoundedCornerShape(p.cardRadius),
        color = p.doneHeaderBg,
        border = BorderStroke(1.dp, p.doneHeaderBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = p.doneHeaderText,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "المهام المنجزة ($count)",
                    color = p.doneHeaderText,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.success.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = p.doneHeaderText,
                    modifier = Modifier
                        .size(18.dp)
                        .rotate(if (!isCollapsed) 180f else 0f)
                )
            }
        }
    }
}
