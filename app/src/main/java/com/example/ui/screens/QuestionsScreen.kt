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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.DefaultCatalog
import com.example.data.FlashcardEntry
import com.example.data.Lecture
import com.example.data.MistakeItem
import com.example.data.QuestionItem
import com.example.data.QuestionsMode
import com.example.data.SlotType
import com.example.data.Subject
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioExpandSection
import com.example.ui.components.StudioMotion
import com.example.ui.components.WebSegmentedToggle
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestionsScreen(
    questions: List<QuestionItem>,
    lectures: List<Lecture>,
    schedule: List<DaySchedule>,
    mistakes: List<MistakeItem>,
    initialWrongOpen: Boolean = false,
    initialLectureFilter: String? = null,
    onLectureQuizPassed: (lectureId: String, accuracyPct: Int) -> Unit = { _, _ -> },
    onAddQuizSeconds: (lectureId: String?, subject: Subject, addSecs: Int) -> Unit = { _, _, _ -> },
    onAddMistake: (subject: Subject, lectureId: String?, source: String, reason: String, text: String) -> Unit,
    onToggleMistakeResolved: (String) -> Unit,
    onDeleteMistake: (String) -> Unit
) {
    val p = PlannerTheme.palette
    var mode by remember(initialLectureFilter) { mutableStateOf(QuestionsMode.MCQ) }
    var filterOpen by remember { mutableStateOf(false) }
    var wrongOpen by remember(initialWrongOpen) { mutableStateOf(initialWrongOpen) }

    val initialLecObj = remember(initialLectureFilter, lectures) {
        initialLectureFilter?.let { id -> lectures.find { it.id == id } }
    }
    val initialDayStr = remember(initialLectureFilter, schedule) {
        initialLectureFilter?.let { id ->
            schedule.find { d -> d.allSlots.any { it.type == SlotType.STUDY && it.lectureId == id } }?.date
        }
    }

    // Separate subject filter per mode matching HTML (mcqFilter vs cardFilter)
    var mcqSubjFilter by remember(initialLectureFilter, initialLecObj) { mutableStateOf(initialLecObj?.subject) }
    var cardSubjFilter by remember(initialLectureFilter, initialLecObj) { mutableStateOf(initialLecObj?.subject) }
    var lectureFilter by remember(initialLectureFilter) { mutableStateOf(initialLectureFilter) }
    var dayFilter by remember(initialLectureFilter, initialDayStr) { mutableStateOf(initialDayStr) }

    val activeSubjFilter = if (mode == QuestionsMode.MCQ) mcqSubjFilter else cardSubjFilter
    val setActiveSubjFilter: (Subject?) -> Unit = { sj ->
        if (mode == QuestionsMode.MCQ) mcqSubjFilter = sj else cardSubjFilter = sj
        // Clear incompatible lecture filter when subject narrows
        if (sj != null && lectureFilter != null) {
            val lObj = lectures.find { it.id == lectureFilter }
            if (lObj != null && lObj.subject != sj) lectureFilter = null
        }
    }
    val hasActiveFilter = activeSubjFilter != null || lectureFilter != null || dayFilter != null

    val activeMistakes = remember(mistakes) { mistakes.filter { !it.resolved } }
    val dayLectureIds = remember(schedule, dayFilter) {
        if (dayFilter == null) null
        else schedule.find { it.date == dayFilter }?.allSlots
            ?.filter { it.type == SlotType.STUDY }
            ?.mapNotNull { it.lectureId }
            ?.toSet()
    }

    val filteredLecsForDropdown = remember(lectures, activeSubjFilter) {
        if (activeSubjFilter == null) lectures else lectures.filter { it.subject == activeSubjFilter }
    }
    val selectedLecObj = remember(filteredLecsForDropdown, lectureFilter) {
        filteredLecsForDropdown.find { it.id == lectureFilter }
    }

    val filteredQuestions = remember(questions, mcqSubjFilter, lectureFilter, dayLectureIds) {
        questions.filter { q ->
            val okSubj = mcqSubjFilter == null || q.subject == mcqSubjFilter
            val okLec = lectureFilter == null || q.lectureId == lectureFilter
            val okDay = dayLectureIds == null || (q.lectureId != null && q.lectureId in dayLectureIds)
            okSubj && okLec && okDay
        }
    }

    val flashcardDeck = remember(mistakes, lectures, cardSubjFilter, lectureFilter, dayLectureIds) {
        val fromMistakes = mistakes.filter { !it.resolved }.map { m ->
            FlashcardEntry(
                id = "fc-m-${m.id}",
                subject = m.subject,
                badge = m.source.ifBlank { "فخ امتحاني" },
                front = m.text,
                back = "سبب الخطأ: ${m.reason} — ثبّت المعلومة قبل الامتحان.",
                lectureId = m.lectureId,
                mistakeId = m.id
            )
        }
        val fromLectures = lectures.filter { it.note.isNotBlank() || it.confidence in 1..3 || !it.isDone }.map { lec ->
            FlashcardEntry(
                id = "fc-l-${lec.id}",
                subject = lec.subject,
                badge = "استرجاع نشط",
                front = lec.title,
                back = if (lec.note.isNotBlank()) {
                    "ملاحظتك: ${lec.note}"
                } else {
                    "المرجع: ${lec.pagesRef.ifBlank { "بدون مرجع" }} • الثقة: ${lec.confidence}/5"
                },
                lectureId = lec.id
            )
        }
        (fromMistakes + fromLectures).filter { fc ->
            val okSubj = cardSubjFilter == null || fc.subject == cardSubjFilter
            val okLec = lectureFilter == null || fc.lectureId == lectureFilter
            val okDay = dayLectureIds == null || (fc.lectureId != null && fc.lectureId in dayLectureIds)
            okSubj && okLec && okDay
        }
    }

    var mcqIdx by remember(mcqSubjFilter, lectureFilter, dayFilter) { mutableIntStateOf(0) }
    var pickedOptionIdx by remember(mcqSubjFilter, lectureFilter, dayFilter, mcqIdx) { mutableStateOf<Int?>(null) }
    val quizAnswers = remember(lectureFilter, filteredQuestions) { mutableStateMapOf<Int, Boolean>() }
    val passedLectureIds = remember { mutableStateMapOf<String, Boolean>() }

    var cardIdx by remember(cardSubjFilter, lectureFilter, dayFilter) { mutableIntStateOf(0) }
    var cardFlipped by remember(cardIdx, cardSubjFilter, lectureFilter, dayFilter) { mutableStateOf(false) }

    // Dropdown menu states
    var lecDropdownOpen by remember { mutableStateOf(false) }
    var mistakeSubjDropdownOpen by remember { mutableStateOf(false) }
    var mistakeReasonDropdownOpen by remember { mutableStateOf(false) }

    // Manual mistake form inside Wrong Drawer
    var manualText by remember { mutableStateOf("") }
    var manualSubject by remember { mutableStateOf(Subject.ANATOMY) }
    var manualReason by remember { mutableStateOf(DefaultCatalog.MISTAKE_REASONS.first()) }

    val safeMcqIdx = mcqIdx.coerceIn(0, (filteredQuestions.size - 1).coerceAtLeast(0))
    val currentQ = filteredQuestions.getOrNull(safeMcqIdx)
    val safeCardIdxTop = cardIdx.coerceIn(0, (flashcardDeck.size - 1).coerceAtLeast(0))
    val currentCardTop = flashcardDeck.getOrNull(safeCardIdxTop)

    // Active question-solving timer (pauses after 90s idle, flushes every 10s + on target change / dispose)
    val trackingTarget: Pair<String?, Subject> = if (mode == QuestionsMode.MCQ) {
        currentQ?.let { (it.lectureId ?: lectureFilter) to it.subject }
            ?: (lectureFilter to (mcqSubjFilter ?: Subject.OTHER))
    } else {
        currentCardTop?.let { (it.lectureId ?: lectureFilter) to it.subject }
            ?: (lectureFilter to (cardSubjFilter ?: Subject.OTHER))
    }
    val hasTrackableContent = if (mode == QuestionsMode.MCQ) currentQ != null else currentCardTop != null
    val currentOnAddQuizSeconds by rememberUpdatedState(onAddQuizSeconds)
    val currentHasTrackable by rememberUpdatedState(hasTrackableContent)
    var sessionQuizSecs by remember { mutableIntStateOf(0) }
    var pendingQuizSecs by remember { mutableIntStateOf(0) }
    var idleSecs by remember { mutableIntStateOf(0) }

    val resetQuizIdle: () -> Unit = { idleSecs = 0 }

    DisposableEffect(trackingTarget) {
        val target = trackingTarget
        onDispose {
            if (pendingQuizSecs > 0) {
                currentOnAddQuizSeconds(target.first, target.second, pendingQuizSecs)
                pendingQuizSecs = 0
            }
        }
    }

    LaunchedEffect(trackingTarget) {
        while (true) {
            delay(1000L)
            if (currentHasTrackable && idleSecs < 90) {
                idleSecs++
                sessionQuizSecs++
                pendingQuizSecs++
                if (pendingQuizSecs >= 10) {
                    currentOnAddQuizSeconds(trackingTarget.first, trackingTarget.second, pendingQuizSecs)
                    pendingQuizSecs = 0
                }
            }
        }
    }

    val quizTimerText = remember(sessionQuizSecs) {
        val mm = sessionQuizSecs / 60
        val ss = sessionQuizSecs % 60
        "%02d:%02d".format(mm, ss)
    }

    val miniCalWeekdays = listOf("سبت", "أحد", "إث", "ثل", "أر", "خم", "جم")
    val coreSubjects = listOf(Subject.ANATOMY, Subject.PHYSIOLOGY, Subject.HISTOLOGY, Subject.PATHOLOGY)

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Exact HTML 3-column Questions Header inside main StudioCard container
        item {
            StudioCard(contentPadding = PaddingValues(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // 3-column header: Title + subtle session timer | Centered MCQ/Flashcard pill | Tune + Error Flag circular icons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "الأسئلة",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            val isIdlePaused = idleSecs >= 90
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (isIdlePaused) p.surfaceAlt else p.primary.copy(alpha = if (p.isDark) 0.16f else 0.10f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isIdlePaused) p.border else p.primary.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.testTag("quiz_session_timer_badge")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = "وقت حل الأسئلة",
                                        tint = if (isIdlePaused) p.onSurfaceMuted else p.primary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = quizTimerText,
                                        style = MonoBadgeStyle.copy(
                                            fontSize = 9.5.sp,
                                            color = if (isIdlePaused) p.onSurfaceMuted else p.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }

                        // Centered exact HTML capsule toggle — swapped positions (Flashcard | MCQ)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            WebSegmentedToggle(
                                options = listOf(QuestionsMode.FLASHCARD, QuestionsMode.MCQ),
                                selected = mode,
                                labelOf = { if (it == QuestionsMode.MCQ) "MCQ" else "Flashcard" },
                                onSelect = {
                                    resetQuizIdle()
                                    mode = it
                                }
                            )
                        }

                        // Right/End cluster: Tune Filter button + Wrong Questions Flag button with count badge
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { filterOpen = !filterOpen }
                                        .testTag("questions_filter_button"),
                                    shape = CircleShape,
                                    color = if (filterOpen || hasActiveFilter) p.primary else p.surfaceAlt,
                                    border = BorderStroke(1.dp, if (filterOpen || hasActiveFilter) Color.Transparent else p.border)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.Tune,
                                            contentDescription = "تصفية الأسئلة",
                                            tint = if (filterOpen || hasActiveFilter) p.onPrimary else p.onSurfaceMuted,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                if (hasActiveFilter) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(p.secondary)
                                            .border(1.5.dp, p.surface, CircleShape)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box {
                                Surface(
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .clickable { wrongOpen = !wrongOpen }
                                        .testTag("questions_wrong_button"),
                                    shape = CircleShape,
                                    color = if (wrongOpen) p.error else p.error.copy(alpha = if (p.isDark) 0.16f else 0.10f),
                                    border = BorderStroke(1.dp, if (wrongOpen) Color.Transparent else p.error.copy(alpha = 0.45f))
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.BookmarkBorder,
                                            contentDescription = "الأسئلة الغلط",
                                            tint = if (wrongOpen) Color.White else p.error,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                                if (activeMistakes.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .clip(CircleShape)
                                            .background(p.error)
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = activeMistakes.size.toString(),
                                            style = MonoBadgeStyle.copy(
                                                fontSize = 8.5.sp,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // ===== EXACT WEB HTML FILTER PANEL =====
                    StudioExpandSection(visible = filterOpen) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = p.surfaceAlt,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Header
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "تصفية الأسئلة",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = p.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                    if (hasActiveFilter) {
                                        Text(
                                            text = "مسح الفلاتر",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = p.error,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            modifier = Modifier.clickable {
                                                setActiveSubjFilter(null)
                                                lectureFilter = null
                                                dayFilter = null
                                            }
                                        )
                                    }
                                }

                                // 1. Subject filter pills (exact HTML: الكل + colored dot subject pills wrapping cleanly)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "حسب المادة:",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        val allActive = activeSubjFilter == null
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { setActiveSubjFilter(null) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (allActive) p.primary else p.surface,
                                            border = if (allActive) null else BorderStroke(1.dp, p.border)
                                        ) {
                                            Text(
                                                text = "الكل",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (allActive) p.onPrimary else p.onSurfaceMuted,
                                                    fontWeight = if (allActive) FontWeight.Bold else FontWeight.Medium
                                                ),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                        coreSubjects.forEach { subj ->
                                            val sel = activeSubjFilter == subj
                                            val sColor = p.subjectColor(subj)
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Surface(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable { setActiveSubjFilter(subj) },
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = if (sel) p.primary else p.surface,
                                                    border = if (sel) null else BorderStroke(1.dp, p.border)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(8.dp)
                                                                .clip(CircleShape)
                                                                .background(if (sel) p.onPrimary else sColor)
                                                        )
                                                        Text(
                                                            text = subj.label,
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = if (sel) p.onPrimary else p.onSurfaceMuted,
                                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // 2. Lecture DROPDOWN MENU (exact HTML custom-dd-menu!)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "حسب المحاضرة:",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                    )
                                    Box(modifier = Modifier.fillMaxWidth()) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { lecDropdownOpen = true }
                                                .testTag("lecture_filter_dropdown"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = p.surface,
                                            border = BorderStroke(1.dp, if (lecDropdownOpen) p.primary else p.border)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = if (selectedLecObj != null) {
                                                        "${selectedLecObj.subject.label} — ${selectedLecObj.title}"
                                                    } else {
                                                        "كل المحاضرات"
                                                    },
                                                    style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                val lecChevRot by animateFloatAsState(
                                                    targetValue = if (lecDropdownOpen) 180f else 0f,
                                                    animationSpec = tween(220),
                                                    label = "lecDdChevron"
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.ExpandMore,
                                                    contentDescription = "فتح قائمة المحاضرات",
                                                    tint = p.onSurfaceMuted,
                                                    modifier = Modifier
                                                        .size(19.dp)
                                                        .graphicsLayer { rotationZ = lecChevRot }
                                                )
                                            }
                                        }
                                        DropdownMenu(
                                            expanded = lecDropdownOpen,
                                            onDismissRequest = { lecDropdownOpen = false },
                                            modifier = Modifier
                                                .widthIn(min = 260.dp, max = 340.dp)
                                                .heightIn(max = 300.dp)
                                                .background(p.surface)
                                        ) {
                                            DropdownMenuItem(
                                                text = {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text("كل المحاضرات", color = p.onSurface)
                                                        if (lectureFilter == null) {
                                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = p.primary, modifier = Modifier.size(17.dp))
                                                        }
                                                    }
                                                },
                                                onClick = {
                                                    lectureFilter = null
                                                    lecDropdownOpen = false
                                                }
                                            )
                                            filteredLecsForDropdown.forEach { lec ->
                                                val isMatch = lectureFilter == lec.id
                                                val sc = p.subjectColor(lec.subject)
                                                DropdownMenuItem(
                                                    text = {
                                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.weight(1f),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(sc))
                                                                    Text(
                                                                        text = "${lec.subject.label} — ${lec.title}",
                                                                        style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis
                                                                    )
                                                                }
                                                                if (isMatch) {
                                                                    Spacer(modifier = Modifier.width(6.dp))
                                                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = p.primary, modifier = Modifier.size(17.dp))
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onClick = {
                                                        lectureFilter = lec.id
                                                        lecDropdownOpen = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                // 3. Day filter as MINI CALENDAR GRID (exact HTML miniCalCells!)
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "حسب اليوم (التقويم):",
                                            style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                        )
                                        val allDaysActive = dayFilter == null
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable { dayFilter = null },
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (allDaysActive) p.primary else p.surface,
                                            border = if (allDaysActive) null else BorderStroke(1.dp, p.border)
                                        ) {
                                            Text(
                                                text = "كل الأيام",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (allDaysActive) p.onPrimary else p.onSurfaceMuted,
                                                    fontWeight = if (allDaysActive) FontWeight.Bold else FontWeight.Medium,
                                                    fontSize = 10.5.sp
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    // Mini calendar box
                                    val leadOffset = if (schedule.isNotEmpty()) {
                                        DateUtils.saturdayBasedOffset(schedule.first().date)
                                    } else 0
                                    val totalCells = leadOffset + schedule.size
                                    val rows = (totalCells + 6) / 7

                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = p.surface.copy(alpha = 0.7f),
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                miniCalWeekdays.forEach { w ->
                                                    Text(
                                                        text = w,
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontSize = 9.5.sp,
                                                            color = p.onSurfaceMuted
                                                        ),
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                            for (r in 0 until rows) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    for (c in 0 until 7) {
                                                        val idx = r * 7 + c - leadOffset
                                                        if (idx !in schedule.indices) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .aspectRatio(1f)
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(p.surface.copy(alpha = 0.35f))
                                                            )
                                                        } else {
                                                            val d = schedule[idx]
                                                            val hasLecs = !d.isExamDay && d.allSlots.any { it.type == SlotType.STUDY }
                                                            val active = dayFilter == d.date
                                                            val subjs = d.allSlots
                                                                .filter { it.type == SlotType.STUDY && it.subject != null }
                                                                .mapNotNull { it.subject }
                                                                .distinct()
                                                                .take(4)

                                                            Box(
                                                                modifier = Modifier
                                                                    .weight(1f)
                                                                    .aspectRatio(1f)
                                                                    .clip(RoundedCornerShape(6.dp))
                                                                    .background(
                                                                        when {
                                                                            active -> p.primary
                                                                            hasLecs -> p.surface
                                                                            else -> p.surface.copy(alpha = 0.35f)
                                                                        }
                                                                    )
                                                                    .border(
                                                                        width = 1.dp,
                                                                        color = if (active) p.primary else if (hasLecs) p.border else Color.Transparent,
                                                                        shape = RoundedCornerShape(6.dp)
                                                                    )
                                                                    .clickable(enabled = hasLecs) { dayFilter = d.date },
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Column(
                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                                                ) {
                                                                    Text(
                                                                        text = DateUtils.dayOfMonthNumber(d.date).toString(),
                                                                        style = MonoBadgeStyle.copy(
                                                                            fontSize = 10.sp,
                                                                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                                                            color = when {
                                                                                active -> p.onPrimary
                                                                                hasLecs -> p.onSurface
                                                                                else -> p.onSurfaceMuted.copy(alpha = 0.4f)
                                                                            }
                                                                        )
                                                                    )
                                                                    Row(
                                                                        modifier = Modifier.height(6.dp),
                                                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                                        verticalAlignment = Alignment.CenterVertically
                                                                    ) {
                                                                        subjs.forEach { sj ->
                                                                            Box(
                                                                                modifier = Modifier
                                                                                    .size(5.dp)
                                                                                    .clip(CircleShape)
                                                                                    .background(if (active) p.onPrimary else p.subjectColor(sj))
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

                    // ===== MAIN BODY: Animated MCQ <-> FLASHCARD switch =====
                    AnimatedContent(
                        targetState = mode,
                        transitionSpec = {
                            val dir = if (targetState == QuestionsMode.MCQ) 1 else -1
                            (fadeIn(tween(240, easing = StudioMotion.EaseOut)) +
                                slideInHorizontally(tween(260, easing = StudioMotion.EaseOut)) { -dir * (it / 8) }) togetherWith
                                (fadeOut(tween(150)) +
                                    slideOutHorizontally(tween(200)) { dir * (it / 10) })
                        },
                        label = "questionsModeSwitch"
                    ) { modeNow ->
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (modeNow == QuestionsMode.MCQ) {
                                if (currentQ == null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceAlt
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (questions.isEmpty()) "جاري تحميل بنك الأسئلة (954 سؤالاً)..." else "لا توجد أسئلة MCQ مطابقة للفلاتر المختارة.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = p.onSurfaceMuted),
                                        textAlign = TextAlign.Center
                                    )
                                    if (questions.isNotEmpty()) {
                                        Button(
                                            onClick = {
                                                mcqSubjFilter = null
                                                lectureFilter = null
                                                dayFilter = null
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary)
                                        ) {
                                            Text("عرض كل الأسئلة")
                                        }
                                    }
                                }
                            }
                        } else {
                            // Live Lecture Quiz Score Strip when filtered to a specific lecture
                            val activeLecFilter = lectureFilter
                            val gradableTotal = remember(filteredQuestions) {
                                filteredQuestions.count { it.answer?.firstOrNull()?.uppercaseChar()?.let { ch -> ch - 'A' in it.options.indices } == true }
                            }
                            val answeredCount = quizAnswers.size
                            val correctCount = quizAnswers.values.count { it }
                            val accuracyPct = if (answeredCount > 0) (correctCount * 100) / answeredCount else 0
                            val quizFinished = gradableTotal > 0 && answeredCount >= gradableTotal
                            val quizPassed = quizFinished && (correctCount * 100 > gradableTotal * 90)

                            if (activeLecFilter != null && gradableTotal > 0) {
                                val filteredLecName = lectures.find { it.id == activeLecFilter }?.title.orEmpty()
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (quizPassed) p.success.copy(alpha = if (p.isDark) 0.18f else 0.12f) else p.surfaceAlt,
                                    border = BorderStroke(
                                        1.dp,
                                        if (quizPassed) p.success.copy(alpha = 0.55f) else p.primary.copy(alpha = 0.35f)
                                    )
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "تقدم حل المحاضرة: $answeredCount / $gradableTotal",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (quizPassed) p.success else p.onSurface,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                            Text(
                                                text = "الدقة: $accuracyPct%",
                                                style = MonoBadgeStyle.copy(
                                                    color = when {
                                                        answeredCount == 0 -> p.onSurfaceMuted
                                                        accuracyPct > 90 -> p.success
                                                        else -> p.secondary
                                                    },
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                        AnimatedLinearProgress(
                                            progress = (answeredCount.toFloat() / gradableTotal.coerceAtLeast(1)).coerceIn(0f, 1f),
                                            color = if (quizPassed) p.success else p.primary,
                                            trackColor = p.surface,
                                            height = 5.dp,
                                            durationMs = 450
                                        )
                                        if (filteredLecName.isNotBlank()) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Text(
                                                    text = filteredLecName,
                                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 10.sp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (quizPassed) {
                                            Text(
                                                text = "ممتاز! تجاوزت 90% وتم إكمال مهمة (أسئلة) للمحاضرة تلقائياً ✓",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = p.success,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        } else if (quizFinished) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "حققت $accuracyPct% — يلزم فوق 90% للإكمال التلقائي",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = p.error)
                                                )
                                                Text(
                                                    text = "إعادة",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = p.primary,
                                                        fontWeight = FontWeight.Bold
                                                    ),
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable {
                                                            quizAnswers.clear()
                                                            mcqIdx = 0
                                                            pickedOptionIdx = null
                                                        }
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            val correctIdx = currentQ.answer?.firstOrNull()?.let { ch ->
                                (ch.uppercaseChar() - 'A').takeIf { it in currentQ.options.indices }
                            }
                            val hasAnswer = correctIdx != null
                            val subjColor = p.subjectColor(currentQ.subject)

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceAlt.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    // Subject colored edge stripe matching HTML borderClass
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(100.dp)
                                            .background(subjColor)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f).padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(p.surface)
                                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(subjColor))
                                                    Text(currentQ.subject.label, style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface))
                                                }
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = "${safeMcqIdx + 1} / ${filteredQuestions.size}",
                                                    style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 11.5.sp)
                                                )
                                                IconButton(
                                                    onClick = {
                                                        onAddMistake(
                                                            currentQ.subject,
                                                            currentQ.lectureId,
                                                            "MCQ",
                                                            "لخبطة بين اختيارين",
                                                            currentQ.stem + (correctIdx?.let { "\n✓ ${currentQ.options[it]}" }.orEmpty())
                                                        )
                                                    },
                                                    modifier = Modifier.size(30.dp)
                                                ) {
                                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "حفظ كخطأ", tint = p.secondary, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }

                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Text(
                                                text = currentQ.stem,
                                                style = MaterialTheme.typography.titleMedium.copy(
                                                    color = p.onSurface,
                                                    lineHeight = 23.sp
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        // Options matching HTML exact styling
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            currentQ.options.forEachIndexed { idx, opt ->
                                                val letter = ('A' + idx).toString()
                                                val picked = pickedOptionIdx == idx
                                                val isCorrectOpt = correctIdx == idx
                                                val reveal = pickedOptionIdx != null && hasAnswer

                                                val bgColor by animateColorAsState(
                                                    targetValue = when {
                                                        reveal && isCorrectOpt -> p.primary.copy(alpha = if (p.isDark) 0.22f else 0.14f)
                                                        reveal && picked && !isCorrectOpt -> p.error.copy(alpha = if (p.isDark) 0.22f else 0.14f)
                                                        else -> p.surfaceAlt
                                                    },
                                                    animationSpec = tween(240),
                                                    label = "mcqOptBg"
                                                )
                                                val borderColor by animateColorAsState(
                                                    targetValue = when {
                                                        reveal && isCorrectOpt -> p.primary
                                                        reveal && picked && !isCorrectOpt -> p.error
                                                        else -> p.border
                                                    },
                                                    animationSpec = tween(240),
                                                    label = "mcqOptBorder"
                                                )
                                                val txtColor by animateColorAsState(
                                                    targetValue = when {
                                                        reveal && isCorrectOpt -> p.primary
                                                        reveal && picked && !isCorrectOpt -> p.error
                                                        else -> p.onSurface
                                                    },
                                                    animationSpec = tween(240),
                                                    label = "mcqOptTxt"
                                                )
                                                val optScale by animateFloatAsState(
                                                    targetValue = if (reveal && (picked || isCorrectOpt)) 1.015f else 1f,
                                                    animationSpec = StudioMotion.bouncySpring(),
                                                    label = "mcqOptScale"
                                                )

                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .graphicsLayer {
                                                                scaleX = optScale
                                                                scaleY = optScale
                                                            }
                                                            .clip(RoundedCornerShape(12.dp))
                                                            .clickable(enabled = pickedOptionIdx == null) {
                                                                resetQuizIdle()
                                                                pickedOptionIdx = idx
                                                                if (hasAnswer) {
                                                                    val isRight = idx == correctIdx
                                                                    quizAnswers[safeMcqIdx] = isRight
                                                                    if (isRight) {
                                                                        com.example.audio.SoundEffects.playQuizCorrect()
                                                                    } else {
                                                                        com.example.audio.SoundEffects.playQuizWrong()
                                                                    }
                                                                    val activeLecId = lectureFilter
                                                                    if (!isRight) {
                                                                        val ansText = currentQ.options.getOrNull(correctIdx ?: -1).orEmpty()
                                                                        onAddMistake(
                                                                            currentQ.subject,
                                                                            currentQ.lectureId,
                                                                            "MCQ",
                                                                            "لخبطة بين اختيارين",
                                                                            "${currentQ.stem}\n✓ $ansText"
                                                                        )
                                                                    }
                                                                    // Auto-complete lecture MCQ step when all lecture questions answered > 90%
                                                                    if (activeLecId != null && passedLectureIds[activeLecId] != true) {
                                                                        val totalGradable = filteredQuestions.count {
                                                                            it.answer?.firstOrNull()?.uppercaseChar()?.let { ch -> ch - 'A' in it.options.indices } == true
                                                                        }
                                                                        if (totalGradable > 0 && quizAnswers.size >= totalGradable) {
                                                                            val rights = quizAnswers.values.count { it }
                                                                            val pct = (rights * 100) / totalGradable
                                                                            if (rights * 100 > totalGradable * 90) {
                                                                                passedLectureIds[activeLecId] = true
                                                                                onLectureQuizPassed(activeLecId, pct)
                                                                            }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                            .testTag("mcq_option_$idx"),
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = bgColor,
                                                        border = BorderStroke(1.dp, borderColor)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = "$letter. $opt",
                                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                                    color = txtColor,
                                                                    fontWeight = if (reveal && isCorrectOpt) FontWeight.Bold else FontWeight.Normal
                                                                ),
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            if (reveal && isCorrectOpt) {
                                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = p.primary, modifier = Modifier.size(19.dp))
                                                            } else if (reveal && picked && !isCorrectOpt) {
                                                                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = p.error, modifier = Modifier.size(19.dp))
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        StudioExpandSection(visible = pickedOptionIdx != null && hasAnswer) {
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = p.surface,
                                                border = BorderStroke(1.dp, p.border)
                                            ) {
                                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                        Text(
                                                            text = "Answer: ${currentQ.answer}" + (currentQ.answerSource?.let { " ($it)" }.orEmpty()),
                                                            style = MaterialTheme.typography.bodySmall.copy(color = p.primary, fontWeight = FontWeight.Bold)
                                                        )
                                                    }
                                                    if (pickedOptionIdx != correctIdx) {
                                                        Text(
                                                            text = "تمت إضافة هذا السؤال تلقائياً لقائمة الأسئلة الغلط.",
                                                            style = MaterialTheme.typography.labelSmall.copy(color = p.error)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Bottom Previous / Next row matching HTML
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        resetQuizIdle()
                                        if (filteredQuestions.isNotEmpty()) {
                                            mcqIdx = if (safeMcqIdx > 0) safeMcqIdx - 1 else filteredQuestions.lastIndex
                                            pickedOptionIdx = null
                                        }
                                    },
                                    border = BorderStroke(1.dp, p.border),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("→ السؤال السابق", color = p.onSurface, style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = {
                                        resetQuizIdle()
                                        if (filteredQuestions.isNotEmpty()) {
                                            mcqIdx = if (safeMcqIdx < filteredQuestions.lastIndex) safeMcqIdx + 1 else 0
                                            pickedOptionIdx = null
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("mcq_next_button")
                                ) {
                                    Text("السؤال التالي ←", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    } else {
                        // ===== EXACT WEB HTML FLASHCARD DESIGN =====
                        val safeCardIdx = cardIdx.coerceIn(0, (flashcardDeck.size - 1).coerceAtLeast(0))
                        val card = flashcardDeck.getOrNull(safeCardIdx)
                        if (card == null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceAlt
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "لا توجد بطاقات مطابقة للفلاتر المختارة.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = p.onSurfaceMuted),
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            cardSubjFilter = null
                                            lectureFilter = null
                                            dayFilter = null
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary)
                                    ) {
                                        Text("عرض كل البطاقات")
                                    }
                                }
                            }
                        } else {
                            val sc = p.subjectColor(card.subject)
                            val dashColor = p.primary.copy(alpha = 0.45f)
                            val flipAngle by animateFloatAsState(
                                targetValue = if (cardFlipped) 180f else 0f,
                                animationSpec = tween(durationMillis = 420, easing = StudioMotion.EaseInOut),
                                label = "flashcardFlip"
                            )
                            val showBack = flipAngle > 90f

                            // Dashed rounded Flashcard box with smooth 3D Y-axis flip!
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 215.dp)
                                    .graphicsLayer {
                                        rotationY = flipAngle
                                        cameraDistance = 14f * density
                                    }
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(p.surfaceAlt)
                                    .clickable {
                                        resetQuizIdle()
                                        cardFlipped = !cardFlipped
                                        com.example.audio.SoundEffects.playCardFlip()
                                    }
                                    .testTag("flashcard_box")
                            ) {
                                Canvas(modifier = Modifier.matchParentSize()) {
                                    drawRoundRect(
                                        color = dashColor,
                                        cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                                        style = Stroke(
                                            width = 2.dp.toPx(),
                                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                                        )
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 215.dp)
                                        .graphicsLayer {
                                            rotationY = if (showBack) 180f else 0f
                                        }
                                        .padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    // Top Row: Subject dot pill + Kind badge | Index counter
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                Row(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(p.surface)
                                                        .padding(horizontal = 9.dp, vertical = 3.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(sc))
                                                    Text(card.subject.label, style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface))
                                                }
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .background(p.primary.copy(alpha = if (p.isDark) 0.20f else 0.14f))
                                                    .padding(horizontal = 9.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = card.badge,
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        color = p.primary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                        Text(
                                            text = "${safeCardIdx + 1} / ${flashcardDeck.size}",
                                            style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 11.5.sp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Center Bold Front Headline (LTR)
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Text(
                                            text = card.front,
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                color = p.onSurface,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 27.sp
                                            ),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(14.dp))

                                    // Back answer revealed OR tap hint (synced cleanly with 3D flip angle)
                                    if (showBack) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = p.surface,
                                            border = BorderStroke(1.dp, p.primary.copy(alpha = 0.45f))
                                        ) {
                                            Text(
                                                text = card.back,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = p.primary,
                                                    textAlign = TextAlign.Center
                                                ),
                                                modifier = Modifier.fillMaxWidth().padding(12.dp)
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "اضغط على البطاقة لكشف الإجابة / الملاحظة",
                                            style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            // Action buttons matching HTML exact layout:
                            // Row 1: كشف الإجابة | عرفتها ✓ | غلطت فيها ✗
                            // Row 2: centered square chevron prev / next buttons
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            resetQuizIdle()
                                            cardFlipped = !cardFlipped
                                            com.example.audio.SoundEffects.playCardFlip()
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                    ) {
                                        Text(if (cardFlipped) "إخفاء" else "كشف الإجابة", style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            resetQuizIdle()
                                            card.mistakeId?.let { onToggleMistakeResolved(it) }
                                            cardFlipped = false
                                            cardIdx = if (safeCardIdx < flashcardDeck.lastIndex) safeCardIdx + 1 else 0
                                        },
                                        border = BorderStroke(1.dp, p.primary.copy(alpha = 0.55f)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text("عرفتها ✓", color = p.primary, style = MaterialTheme.typography.labelSmall)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            resetQuizIdle()
                                            onAddMistake(card.subject, card.lectureId, "Flashcard", "نسيان", card.front)
                                            cardFlipped = false
                                            cardIdx = if (safeCardIdx < flashcardDeck.lastIndex) safeCardIdx + 1 else 0
                                        },
                                        border = BorderStroke(1.dp, p.error.copy(alpha = 0.65f)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                    ) {
                                        Text("غلطت فيها ✗", color = p.error, style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Surface(
                                        modifier = Modifier
                                            .size(width = 42.dp, height = 36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                resetQuizIdle()
                                                cardFlipped = false
                                                cardIdx = if (safeCardIdx > 0) safeCardIdx - 1 else flashcardDeck.lastIndex
                                            },
                                        shape = RoundedCornerShape(8.dp),
                                        color = p.surface,
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "البطاقة السابقة", tint = p.onSurface)
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .size(width = 42.dp, height = 36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                resetQuizIdle()
                                                cardFlipped = false
                                                cardIdx = if (safeCardIdx < flashcardDeck.lastIndex) safeCardIdx + 1 else 0
                                            },
                                        shape = RoundedCornerShape(8.dp),
                                        color = p.surface,
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "البطاقة التالية", tint = p.onSurface)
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

        // ===== WRONG QUESTIONS DRAWER (matching HTML aside drawer) =====
        item {
            StudioExpandSection(visible = wrongOpen) {
                StudioCard(borderColor = p.error.copy(alpha = 0.45f)) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = p.error, modifier = Modifier.size(19.dp))
                                Text(
                                    text = "قائمة الأسئلة الغلط (${activeMistakes.size})",
                                    style = MaterialTheme.typography.titleMedium.copy(color = p.onSurface, fontWeight = FontWeight.Bold)
                                )
                            }
                            IconButton(onClick = {
                                com.example.audio.SoundEffects.playTap()
                                wrongOpen = false
                            }) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق القائمة", tint = p.onSurfaceMuted)
                            }
                        }
                        Text(
                            text = "أي سؤال تغلط فيه في MCQ أو Flashcard يتجمع هنا تلقائياً، أو أضف سؤالاً يدوياً:",
                            style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                        )

                        // Subject & Reason Dropdown pair matching HTML grid-cols-2
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { mistakeSubjDropdownOpen = true },
                                    shape = RoundedCornerShape(8.dp),
                                    color = p.surfaceAlt,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(manualSubject.label, style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface), maxLines = 1)
                                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = p.onSurfaceMuted, modifier = Modifier.size(17.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = mistakeSubjDropdownOpen,
                                    onDismissRequest = { mistakeSubjDropdownOpen = false },
                                    modifier = Modifier.background(p.surface)
                                ) {
                                    coreSubjects.forEach { s ->
                                        DropdownMenuItem(
                                            text = { Text(s.label, color = p.onSurface) },
                                            onClick = {
                                                manualSubject = s
                                                mistakeSubjDropdownOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f)) {
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { mistakeReasonDropdownOpen = true },
                                    shape = RoundedCornerShape(8.dp),
                                    color = p.surfaceAlt,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            manualReason,
                                            style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = p.onSurfaceMuted, modifier = Modifier.size(17.dp))
                                    }
                                }
                                DropdownMenu(
                                    expanded = mistakeReasonDropdownOpen,
                                    onDismissRequest = { mistakeReasonDropdownOpen = false },
                                    modifier = Modifier.background(p.surface)
                                ) {
                                    DefaultCatalog.MISTAKE_REASONS.forEach { r ->
                                        DropdownMenuItem(
                                            text = { Text(r, color = p.onSurface) },
                                            onClick = {
                                                manualReason = r
                                                mistakeReasonDropdownOpen = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = manualText,
                                onValueChange = { manualText = it },
                                placeholder = { Text("أضف سؤالاً غلط...") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = p.primary,
                                    unfocusedBorderColor = p.border,
                                    focusedTextColor = p.onSurface,
                                    unfocusedTextColor = p.onSurface
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (manualText.isNotBlank()) {
                                        onAddMistake(manualSubject, lectureFilter, "MCQ", manualReason, manualText)
                                        manualText = ""
                                    }
                                },
                                enabled = manualText.isNotBlank(),
                                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                            ) {
                                Text("إضافة")
                            }
                        }

                        if (mistakes.isEmpty()) {
                            Text(
                                text = "لا توجد أسئلة غلط مسجلة بعد.",
                                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                textAlign = TextAlign.Center
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                mistakes.take(25).forEach { m ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = p.surfaceAlt.copy(alpha = if (m.resolved) 0.55f else 1f),
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(p.error.copy(alpha = 0.16f))
                                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(m.source.ifBlank { "MCQ" }, style = MaterialTheme.typography.labelSmall.copy(color = p.error, fontSize = 9.5.sp))
                                                    }
                                                    Text(m.subject.label, style = MaterialTheme.typography.labelSmall.copy(color = p.primary, fontSize = 10.sp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .background(p.surface)
                                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                                    ) {
                                                        Text(m.reason, style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 9.5.sp))
                                                    }
                                                }
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Text(
                                                        text = m.text,
                                                        style = MaterialTheme.typography.bodySmall.copy(
                                                            color = p.onSurface,
                                                            textDecoration = if (m.resolved) TextDecoration.LineThrough else TextDecoration.None
                                                        ),
                                                        maxLines = 3,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            Row {
                                                IconButton(onClick = { onToggleMistakeResolved(m.id) }, modifier = Modifier.size(30.dp)) {
                                                    Icon(
                                                        imageVector = if (m.resolved) Icons.Rounded.Undo else Icons.Rounded.Check,
                                                        contentDescription = if (m.resolved) "إعادة للنشط" else "تم الحل",
                                                        tint = if (m.resolved) p.onSurfaceMuted else p.success,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = { onDeleteMistake(m.id) }, modifier = Modifier.size(30.dp)) {
                                                    Icon(Icons.Rounded.Delete, contentDescription = "حذف", tint = p.error, modifier = Modifier.size(18.dp))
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
