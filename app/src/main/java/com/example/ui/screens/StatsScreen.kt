package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DateUtils
import com.example.data.DaySchedule
import com.example.data.Lecture
import com.example.data.MistakeItem
import com.example.data.PlannerSettings
import com.example.data.ScheduleEngine
import com.example.data.StepKey
import com.example.data.Subject
import com.example.ui.components.AnimatedLinearProgress
import com.example.ui.components.InfoIconButton
import com.example.ui.components.ProgressRing
import com.example.ui.components.StudioCard
import com.example.ui.components.StudioExpandSection
import com.example.ui.components.StudioMotion
import com.example.ui.components.WebSegmentedToggle
import com.example.ui.components.rememberReplayProgress
import com.example.ui.components.studioEntrance
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import kotlinx.coroutines.delay
import kotlin.math.max
import kotlin.math.roundToInt

private data class SvgPoint(
    val label: String,
    val value: Float,
    val color: Color,
    val icon: ImageVector? = null
)

/**
 * Exact 1-to-1 Focus Studio HTML renderStatsView() implementation:
 * - Section 1: 1. الإحصائيات العامة للمديول
 *   - Expandable Pomodoro pill -> vertical bar / multi-color curve chart
 *   - Expandable Module Ring card -> subject % chart
 *   - Expandable Subject Hours card -> horizontal bars + expandable vertical bar / curve chart
 *   - Cumulative Hours Over Time (Planned dashed vs Actual emerald area) + 3 compact insight strips
 * - Per-subject expandable cards (Anatomy, Physiology, Histology, Pathology) with 2x2 step chips + chart
 * - Section 2: 2. إحصائيات خاصة بالأسئلة الغلط
 *   - Outlined red link button + 4 expandable KPI cards (each reveals vertical bar / curve chart on tap!)
 */
@Composable
fun StatsScreen(
    schedule: List<DaySchedule>,
    lectures: List<Lecture>,
    mistakes: List<MistakeItem>,
    settings: PlannerSettings,
    onOpenWrongDrawer: () -> Unit,
    onShowInfo: (String) -> Unit
) {
    val p = PlannerTheme.palette
    val coreSubjects = Subject.coreSubjects

    // Expandable card states mirroring HTML <details> elements
    var pomoOpen by remember { mutableStateOf(false) }
    var ringOpen by remember { mutableStateOf(false) }
    var hoursOpen by remember { mutableStateOf(false) }
    val subjOpen = remember { mutableStateMapOf<String, Boolean>() }
    val studySubjOpen = remember { mutableStateMapOf<String, Boolean>() }
    var mSubjOpen by remember { mutableStateOf(false) }
    var mStatusOpen by remember { mutableStateOf(false) }
    var mSourceOpen by remember { mutableStateOf(false) }
    var mReasonOpen by remember { mutableStateOf(false) }

    // Per-chart "أعمدة" / "منحنى" toggle states mirroring HTML [data-chart-box]
    val chartMode = remember { mutableStateMapOf<String, String>() }
    fun isCurve(key: String) = chartMode[key] == "curve"
    fun setMode(key: String, mode: String) { chartMode[key] = mode }

    val totalLecs = max(1, lectures.size)
    val overallPct = remember(lectures) {
        ((lectures.sumOf { it.doneWeight } / totalLecs) * 100.0).roundToInt()
    }
    val totalHours = remember(lectures) { lectures.sumOf { it.normalHours } }
    val doneHours = remember(lectures) { lectures.sumOf { it.normalHours * it.doneWeight } }
    val totalPomoMins = remember(lectures) { lectures.sumOf { it.actualMins } }

    val subjPctPoints = remember(lectures, p) {
        coreSubjects.map { sj ->
            val list = lectures.filter { it.subject == sj }
            val pct = if (list.isEmpty()) 0 else ((list.sumOf { it.doneWeight } / list.size) * 100.0).roundToInt()
            SvgPoint(sj.label.take(4), pct.toFloat(), p.subjectColor(sj))
        }
    }
    val subjHoursPoints = remember(lectures, p) {
        coreSubjects.map { sj ->
            val doneH = lectures.filter { it.subject == sj }.sumOf { it.normalHours * it.doneWeight }
            SvgPoint(sj.label.take(4), ((doneH * 10).roundToInt() / 10f), p.subjectColor(sj))
        }
    }
    val pomoPoints = remember(lectures, p) {
        coreSubjects.map { sj ->
            val mins = lectures.filter { it.subject == sj }.sumOf { it.actualMins }
            SvgPoint(sj.label.take(4), mins.toFloat(), p.subjectColor(sj))
        }
    }

    // Time-series cumulative planned vs actual hours
    val studyDays = remember(schedule) { schedule.filter { !it.isExamDay } }
    val cumData = remember(studyDays, lectures) {
        val lecById = lectures.associateBy { it.id }
        var cumPlan = 0.0
        var cumActual = 0.0
        val pts = studyDays.map { d ->
            val ds = ScheduleEngine.getDayStats(d, lecById)
            val dayHrs = ds.mins / 60.0
            cumPlan += dayHrs
            cumActual += dayHrs * (ds.pct / 100.0)
            Triple(d.date.drop(5), cumPlan.toFloat(), cumActual.toFloat())
        }
        val sampled = if (pts.size <= 10) pts else pts.filterIndexed { i, _ ->
            i % ((pts.size + 7) / 8).coerceAtLeast(1) == 0 || i == pts.lastIndex
        }
        Triple(sampled, cumPlan, cumActual)
    }

    val remHoursTotal = max(0.0, totalHours - doneHours)
    val today = remember { DateUtils.todayStr() }
    val remStudyDays = remember(studyDays, today) { max(1, studyDays.count { it.date >= today }) }
    val reqPace = "%.1f".format(remHoursTotal / remStudyDays)
    val lowestSubj = remember(subjPctPoints) { subjPctPoints.minByOrNull { it.value } }
    val totalMistakes = mistakes.size
    val activeMistakes = remember(mistakes) { mistakes.count { !it.resolved } }
    val resolvedMistakes = remember(mistakes) { mistakes.count { it.resolved } }
    val resolvedRatio = if (totalMistakes == 0) 100 else ((resolvedMistakes / totalMistakes.toDouble()) * 100).roundToInt()

    val mcqMistakes = remember(mistakes) {
        mistakes.count { it.source.isBlank() || it.source.equals("MCQ", ignoreCase = true) }
    }
    val fcMistakes = remember(mistakes) {
        mistakes.count { it.source.equals("Flashcard", ignoreCase = true) }
    }
    val reasons = remember { listOf("لخبطة بين اختيارين", "نسيان", "تسرع", "عدم فهم") }
    val reasonColors = remember { listOf(Color(0xFFF59E0B), Color(0xFFEF4444), Color(0xFF8B5CF6), Color(0xFFEC4899)) }
    val topReason = remember(mistakes, reasons) {
        reasons.maxByOrNull { r -> mistakes.count { it.reason == r } }
            ?.takeIf { mistakes.isNotEmpty() } ?: "لا يوجد"
    }

    val mistakeSubjPts = remember(mistakes, p) {
        coreSubjects.map { sj -> SvgPoint(sj.label.take(4), mistakes.count { it.subject == sj }.toFloat(), p.subjectColor(sj)) }
    }
    val mistakeStatusPts = remember(activeMistakes, resolvedMistakes) {
        listOf(
            SvgPoint("نشطة", activeMistakes.toFloat(), Color(0xFFEF4444)),
            SvgPoint("محلولة", resolvedMistakes.toFloat(), Color(0xFF10B981))
        )
    }
    val mistakeSourcePts = remember(mcqMistakes, fcMistakes) {
        listOf(
            SvgPoint("MCQ", mcqMistakes.toFloat(), Color(0xFF0EA5E9)),
            SvgPoint("Flashcard", fcMistakes.toFloat(), Color(0xFF8B5CF6))
        )
    }
    val mistakeReasonPts = remember(mistakes, reasons, reasonColors) {
        reasons.mapIndexed { idx, r ->
            SvgPoint(r.split(" ").first(), mistakes.count { it.reason == r }.toFloat(), reasonColors[idx])
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ===== SECTION 1: 1. الإحصائيات العامة للمديول =====
        item {
            StudioCard(modifier = Modifier.studioEntrance(0)) {
                Column(
                    modifier = Modifier.animateContentSize(StudioMotion.smoothSpring()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header + expandable Pomodoro pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "1. الإحصائيات العامة للمديول",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            InfoIconButton(onClick = { onShowInfo("stats-chart") })
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { pomoOpen = !pomoOpen },
                            shape = RoundedCornerShape(999.dp),
                            color = p.surfaceAlt,
                            border = BorderStroke(1.dp, if (pomoOpen) p.primary else p.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = "بومودورو: $totalPomoMins د",
                                    style = MonoBadgeStyle.copy(color = p.onSurface, fontSize = 10.5.sp)
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ShowChart,
                                    contentDescription = "عرض منحنى التركيز",
                                    tint = p.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }

                    StudioExpandSection(visible = pomoOpen) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = p.surfaceAlt,
                            border = BorderStroke(1.dp, p.border)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                                Text(
                                    text = "دقائق التركيز لكل مادة",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = p.onSurfaceMuted,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                WebSvgChart(
                                    points = pomoPoints,
                                    suffix = "د",
                                    curveMode = isCurve("pomo"),
                                    onModeChange = { setMode("pomo", it) }
                                )
                            }
                        }
                    }

                    // Module Progress Ring Card (tap to expand Subject % Bar/Curve chart)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { ringOpen = !ringOpen },
                        shape = RoundedCornerShape(14.dp),
                        color = p.surfaceAlt,
                        border = BorderStroke(1.dp, if (ringOpen) p.primary.copy(alpha = 0.6f) else p.border)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ProgressRing(
                                        progress = overallPct / 100f,
                                        color = p.primary,
                                        trackColor = p.border,
                                        size = 86.dp,
                                        strokeWidth = 9.dp
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = "$overallPct%",
                                            style = MaterialTheme.typography.headlineSmall.copy(
                                                color = p.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        )
                                        Text(
                                            text = "إنجاز المديول",
                                            style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface)
                                        )
                                        Text(
                                            text = "${"%.1f".format(doneHours)} / ${"%.1f".format(totalHours)} س",
                                            style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 11.sp)
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Outlined.ShowChart,
                                    contentDescription = "تبديل الرسم البياني",
                                    tint = p.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            StudioExpandSection(visible = ringOpen) {
                                WebSvgChart(
                                    points = subjPctPoints,
                                    suffix = "%",
                                    curveMode = isCurve("ring"),
                                    onModeChange = { setMode("ring", it) }
                                )
                            }
                        }
                    }

                    // Subject Hours Card (horizontal bars + tap to expand Bar/Curve vertical chart)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { hoursOpen = !hoursOpen },
                        shape = RoundedCornerShape(14.dp),
                        color = p.surfaceAlt.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, if (hoursOpen) p.primary.copy(alpha = 0.6f) else p.border)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الساعات المنجزة حسب المادة (اضغط لعرض المنحنى)",
                                    style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface),
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    imageVector = Icons.Outlined.ShowChart,
                                    contentDescription = null,
                                    tint = p.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            coreSubjects.forEach { subj ->
                                val list = lectures.filter { it.subject == subj }
                                val sTotalH = list.sumOf { it.normalHours }
                                val sDoneH = list.sumOf { it.normalHours * it.doneWeight }
                                val pct = if (sTotalH > 0) ((sDoneH / sTotalH) * 100.0).roundToInt() else 0
                                val sc = p.subjectColor(subj)
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(sc))
                                                Text(subj.label, style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface))
                                            }
                                        }
                                        Text(
                                            text = "${"%.1f".format(sDoneH)} / ${"%.1f".format(sTotalH)} س ($pct%)",
                                            style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 10.sp)
                                        )
                                    }
                                    AnimatedLinearProgress(
                                        progress = pct / 100f,
                                        color = sc,
                                        trackColor = p.surface,
                                        height = 10.dp,
                                        durationMs = 780
                                    )
                                }
                            }
                            StudioExpandSection(visible = hoursOpen) {
                                WebSvgChart(
                                    points = subjHoursPoints,
                                    suffix = "س",
                                    curveMode = isCurve("hours"),
                                    onModeChange = { setMode("hours", it) }
                                )
                            }
                        }
                    }

                    // Cumulative Hours Over Time (Planned dashed vs Actual emerald filled) + 3 insight strips
                    val (sampled, cumPlanTotal, _) = cumData
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = p.surfaceAlt.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, p.border)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الساعات التراكمية عبر الزمن (المخطط × الفعلي)",
                                    style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.width(12.dp).height(2.dp).background(Color(0xFF94A3B8)))
                                    Text(
                                        text = "المخطط (${cumPlanTotal.roundToInt()}س)",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(modifier = Modifier.width(12.dp).height(2.dp).background(Color(0xFF10B981)))
                                    Text(
                                        text = "المنجز (${"%.1f".format(doneHours)}س)",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.primary)
                                    )
                                }
                            }

                            // 3 horizontal insight strips matching HTML exactly
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                InsightStripRow("المعدل المطلوب يومياً", "$reqPace س/يوم", p.primary)
                                InsightStripRow("نسبة معالجة الأخطاء", "$resolvedRatio%", Color(0xFF10B981))
                                InsightStripRow(
                                    "أولوية المراجعة",
                                    if (lowestSubj != null) "${lowestSubj.label} (${lowestSubj.value.roundToInt()}%)" else "—",
                                    lowestSubj?.color ?: p.primary
                                )
                            }

                            if (sampled.size >= 2) {
                                val maxH = max(10f, sampled.maxOf { max(it.second, it.third) })
                                val cumDrawPlan = rememberReplayProgress(replayKey = sampled, durationMs = 950, delayMs = 80)
                                val cumDrawActual = rememberReplayProgress(replayKey = sampled, durationMs = 1150, delayMs = 260)
                                val planMeasure = remember { PathMeasure() }
                                val actMeasure = remember { PathMeasure() }
                                val planPartial = remember { Path() }
                                val actPartial = remember { Path() }

                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Column {
                                        Canvas(modifier = Modifier.fillMaxWidth().height(160.dp)) {
                                            val w = size.width
                                            val h = size.height - 20f
                                            val padL = 28.dp.toPx()
                                            val padR = 12.dp.toPx()
                                            val padT = 14.dp.toPx()
                                            val plotW = (w - padL - padR).coerceAtLeast(1f)
                                            val plotH = (h - padT).coerceAtLeast(1f)

                                            // Dashed horizontal grid
                                            listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { f ->
                                                val gy = padT + plotH - f * plotH
                                                drawLine(
                                                    color = p.onSurfaceMuted.copy(alpha = 0.22f),
                                                    start = Offset(padL, gy),
                                                    end = Offset(w - padR, gy),
                                                    strokeWidth = 1.dp.toPx(),
                                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                                                )
                                            }
                                            // Axes
                                            drawLine(p.onSurfaceMuted.copy(alpha = 0.45f), Offset(padL, padT), Offset(padL, padT + plotH), 1.2.dp.toPx())
                                            drawLine(p.onSurfaceMuted.copy(alpha = 0.45f), Offset(padL, padT + plotH), Offset(w - padR, padT + plotH), 1.2.dp.toPx())

                                            val stepX = plotW / (sampled.size - 1).coerceAtLeast(1)
                                            fun buildCurvePath(useActual: Boolean): Pair<Path, List<Offset>> {
                                                val coords = sampled.mapIndexed { i, t ->
                                                    val v = if (useActual) t.third else t.second
                                                    Offset(padL + i * stepX, padT + plotH - (v / maxH) * plotH)
                                                }
                                                val path = Path().apply {
                                                    moveTo(coords[0].x, coords[0].y)
                                                    for (i in 0 until coords.lastIndex) {
                                                        val cx = (coords[i].x + coords[i + 1].x) / 2f
                                                        cubicTo(cx, coords[i].y, cx, coords[i + 1].y, coords[i + 1].x, coords[i + 1].y)
                                                    }
                                                }
                                                return path to coords
                                            }

                                            // Animated Planned Curve (left-to-right draw)
                                            val (planPath, _) = buildCurvePath(false)
                                            planMeasure.setPath(planPath, false)
                                            val planStop = planMeasure.length * cumDrawPlan
                                            if (planStop > 1f) {
                                                planPartial.reset()
                                                planMeasure.getSegment(0f, planStop, planPartial, true)
                                                drawPath(
                                                    path = planPartial,
                                                    color = Color(0xFF94A3B8),
                                                    style = Stroke(
                                                        width = 2.dp.toPx(),
                                                        cap = StrokeCap.Round,
                                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                                    )
                                                )
                                            }

                                            // Animated Actual Curve + clipped left-to-right gradient fill + popping dots
                                            val (actPath, actCoords) = buildCurvePath(true)
                                            val fillPath = Path().apply {
                                                addPath(actPath)
                                                lineTo(actCoords.last().x, padT + plotH)
                                                lineTo(actCoords.first().x, padT + plotH)
                                                close()
                                            }
                                            if (cumDrawActual > 0.01f) {
                                                clipRect(right = padL + plotW * cumDrawActual + 2f) {
                                                    drawPath(
                                                        path = fillPath,
                                                        brush = Brush.verticalGradient(
                                                            listOf(Color(0xFF10B981).copy(alpha = 0.28f), Color(0xFF10B981).copy(alpha = 0.02f))
                                                        )
                                                    )
                                                }
                                            }
                                            actMeasure.setPath(actPath, false)
                                            val actStop = actMeasure.length * cumDrawActual
                                            if (actStop > 1f) {
                                                actPartial.reset()
                                                actMeasure.getSegment(0f, actStop, actPartial, true)
                                                drawPath(
                                                    path = actPartial,
                                                    color = Color(0xFF10B981),
                                                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                                )
                                            }
                                            actCoords.forEachIndexed { i, pt ->
                                                val threshold = if (actCoords.lastIndex <= 0) 0f else i.toFloat() / actCoords.lastIndex
                                                val dotT = ((cumDrawActual - threshold * 0.85f) / 0.18f).coerceIn(0f, 1f)
                                                if (dotT > 0.01f) {
                                                    drawCircle(
                                                        Color(0xFF10B981),
                                                        radius = 3.8.dp.toPx() * dotT,
                                                        center = pt
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 24.dp, end = 6.dp)
                                                .graphicsLayer { alpha = (cumDrawActual * 1.4f).coerceIn(0f, 1f) },
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            sampled.forEach { (lbl, _, act) ->
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = "${"%.0f".format(act)}h",
                                                        style = MonoBadgeStyle.copy(color = Color(0xFF10B981), fontSize = 8.5.sp)
                                                    )
                                                    Text(
                                                        text = lbl,
                                                        style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 8.sp)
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

        // ===== STUDY HOURS BREAKDOWN: VIDEO WATCH TIME + QUESTION SOLVING TIME =====
        item(key = "study-hours-breakdown-card") {
            val subjectQuizExtras = settings.subjectQuizSecsMap
            val totalVideoSecs = remember(lectures) { lectures.sumOf { it.watchedSecs } }
            val totalQuizSecs = remember(lectures, subjectQuizExtras) {
                lectures.sumOf { it.quizSecs } + subjectQuizExtras.values.sum()
            }
            val grandTotalSecs = totalVideoSecs + totalQuizSecs
            val displaySubjects = remember(coreSubjects, lectures, subjectQuizExtras) {
                val extraOtherQuiz = subjectQuizExtras[Subject.OTHER.key] ?: 0
                val hasOther = extraOtherQuiz > 0 || lectures.any { it.subject == Subject.OTHER && (it.watchedSecs > 0 || it.quizSecs > 0) }
                if (hasOther) coreSubjects + Subject.OTHER else coreSubjects
            }

            StudioCard(
                modifier = Modifier
                    .studioEntrance(1)
                    .animateContentSize(StudioMotion.smoothSpring())
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = p.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "ساعات المذاكرة (فيديو + أسئلة)",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        if (totalPomoMins > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Timer,
                                        contentDescription = null,
                                        tint = p.secondary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "بومودورو: ${totalPomoMins}د",
                                        style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 9.5.sp)
                                    )
                                }
                            }
                        }
                    }

                    // 3 KPI summary tiles
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudyTimeKpiTile(
                            label = "مشاهدة الفيديو",
                            value = fmtStudySecs(totalVideoSecs),
                            color = Color(0xFF0EA5E9),
                            icon = Icons.Outlined.PlayCircleOutline,
                            modifier = Modifier.weight(1f)
                        )
                        StudyTimeKpiTile(
                            label = "حل الأسئلة",
                            value = fmtStudySecs(totalQuizSecs),
                            color = Color(0xFF10B981),
                            icon = Icons.Outlined.Quiz,
                            modifier = Modifier.weight(1f)
                        )
                        StudyTimeKpiTile(
                            label = "الإجمالي الفعلي",
                            value = fmtStudySecs(grandTotalSecs),
                            color = p.primary,
                            icon = Icons.Outlined.Schedule,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Per-subject expandable breakdown with per-lecture details
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        displaySubjects.forEach { subj ->
                            val sc = p.subjectColor(subj)
                            val subjLecs = lectures.filter { it.subject == subj }
                            val subjVideoSecs = subjLecs.sumOf { it.watchedSecs }
                            val unlinkedQuizSecs = subjectQuizExtras[subj.key] ?: 0
                            val subjQuizSecs = subjLecs.sumOf { it.quizSecs } + unlinkedQuizSecs
                            val subjTotalSecs = subjVideoSecs + subjQuizSecs
                            val isExpanded = studySubjOpen[subj.key] == true
                            val videoFrac = if (subjTotalSecs > 0) subjVideoSecs.toFloat() / subjTotalSecs.toFloat() else 0f
                            val quizFrac = if (subjTotalSecs > 0) subjQuizSecs.toFloat() / subjTotalSecs.toFloat() else 0f

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { studySubjOpen[subj.key] = !isExpanded },
                                shape = RoundedCornerShape(12.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, if (isExpanded) sc.copy(alpha = 0.65f) else p.border)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(sc))
                                                Text(
                                                    text = subj.label,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        color = p.onSurface,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                )
                                            }
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = fmtStudySecs(subjTotalSecs),
                                                style = MonoBadgeStyle.copy(
                                                    color = sc,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 11.5.sp
                                                )
                                            )
                                            Icon(
                                                imageVector = if (isExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                                contentDescription = if (isExpanded) "إخفاء المحاضرات" else "عرض المحاضرات",
                                                tint = p.onSurfaceMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }

                                    // Compact Video / Quiz split pills
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF0EA5E9)))
                                            Text(
                                                text = "فيديو: ${fmtStudySecs(subjVideoSecs)}",
                                                style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 10.sp)
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(Color(0xFF10B981)))
                                            Text(
                                                text = "أسئلة: ${fmtStudySecs(subjQuizSecs)}",
                                                style = MonoBadgeStyle.copy(color = p.onSurfaceMuted, fontSize = 10.sp)
                                            )
                                        }
                                    }

                                    // Stacked proportional mini bar (video = sky, quiz = emerald)
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(p.surface)
                                    ) {
                                        if (subjTotalSecs > 0) {
                                            Row(modifier = Modifier.fillMaxWidth()) {
                                                if (videoFrac > 0f) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(videoFrac.coerceAtLeast(0.01f))
                                                            .height(6.dp)
                                                            .background(Color(0xFF0EA5E9))
                                                    )
                                                }
                                                if (quizFrac > 0f) {
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(quizFrac.coerceAtLeast(0.01f))
                                                            .height(6.dp)
                                                            .background(Color(0xFF10B981))
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    StudioExpandSection(visible = isExpanded) {
                                        val sortedLecs = subjLecs.sortedByDescending { it.watchedSecs + it.quizSecs + it.actualMins * 60 }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            HorizontalDivider(color = p.border.copy(alpha = 0.6f))
                                            if (unlinkedQuizSecs > 0) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(p.surface)
                                                        .padding(horizontal = 9.dp, vertical = 7.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "أسئلة عامة للمادة (غير مرتبطة بمحاضرة)",
                                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted),
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    Text(
                                                        text = "أسئلة ${fmtStudySecs(unlinkedQuizSecs)}",
                                                        style = MonoBadgeStyle.copy(color = Color(0xFF10B981), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                            if (sortedLecs.isEmpty() && unlinkedQuizSecs == 0) {
                                                Text(
                                                    text = "لا توجد محاضرات في هذه المادة بعد.",
                                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted),
                                                    modifier = Modifier.padding(vertical = 4.dp)
                                                )
                                            } else {
                                                sortedLecs.forEach { lec ->
                                                    val lecTotal = lec.watchedSecs + lec.quizSecs
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = p.surface,
                                                        border = BorderStroke(1.dp, p.border.copy(alpha = 0.6f))
                                                    ) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .padding(horizontal = 10.dp, vertical = 7.dp),
                                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.fillMaxWidth(),
                                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                                    Text(
                                                                        text = lec.title,
                                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                                            color = p.onSurface,
                                                                            fontWeight = FontWeight.SemiBold
                                                                        ),
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f)
                                                                    )
                                                                }
                                                                Spacer(modifier = Modifier.width(6.dp))
                                                                Text(
                                                                    text = fmtStudySecs(lecTotal),
                                                                    style = MonoBadgeStyle.copy(
                                                                        color = if (lecTotal > 0) sc else p.onSurfaceMuted,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 10.sp
                                                                    )
                                                                )
                                                            }
                                                            Row(
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                                verticalAlignment = Alignment.CenterVertically
                                                            ) {
                                                                Text(
                                                                    text = "فيديو ${fmtStudySecs(lec.watchedSecs)}",
                                                                    style = MonoBadgeStyle.copy(
                                                                        color = Color(0xFF0EA5E9),
                                                                        fontSize = 9.5.sp
                                                                    )
                                                                )
                                                                Text(
                                                                    text = "أسئلة ${fmtStudySecs(lec.quizSecs)}",
                                                                    style = MonoBadgeStyle.copy(
                                                                        color = Color(0xFF10B981),
                                                                        fontSize = 9.5.sp
                                                                    )
                                                                )
                                                                Text(
                                                                    text = "بومودورو ${lec.effectivePomodoroMins}د",
                                                                    style = MonoBadgeStyle.copy(
                                                                        color = p.onSurfaceMuted,
                                                                        fontSize = 9.5.sp
                                                                    )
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

        // ===== PER-SUBJECT EXPANDABLE CARDS WITH 2x2 STEP CHIPS & BAR/CURVE SVG CHART =====
        itemsIndexed(coreSubjects, key = { _, sj -> "subj-card-${sj.key}" }) { idx, subj ->
            val list = lectures.filter { it.subject == subj }
            val doneCnt = list.count { it.isDone }
            val pct = if (list.isEmpty()) 0 else ((list.sumOf { it.doneWeight } / list.size) * 100.0).roundToInt()
            val sc = p.subjectColor(subj)
            val isOpen = subjOpen[subj.key] == true
            val cardBorder by animateColorAsState(
                targetValue = if (isOpen) sc.copy(alpha = 0.7f) else p.border,
                animationSpec = tween(220),
                label = "subjCardBorder"
            )

            val stepPoints = StepKey.entries.map { st ->
                val cnt = list.count { it.isStepDone(st) }
                val icon = when (st) {
                    StepKey.VIDEO -> Icons.Outlined.PlayCircleOutline
                    StepKey.SUMMARY -> Icons.Outlined.EditNote
                    StepKey.BOOK -> Icons.Outlined.MenuBook
                    StepKey.MCQ -> Icons.Outlined.Quiz
                }
                SvgPoint(st.labelAr, cnt.toFloat(), p.stepColor(st), icon)
            }

            StudioCard(
                modifier = Modifier
                    .studioEntrance(idx + 1)
                    .animateContentSize(StudioMotion.smoothSpring())
                    .clickable { subjOpen[subj.key] = !isOpen },
                borderColor = cardBorder
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(sc))
                                Text(
                                    text = "${subj.label} ($doneCnt/${list.size})",
                                    style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "$pct%",
                                style = MonoBadgeStyle.copy(color = p.onSurface, fontWeight = FontWeight.Bold)
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(Icons.Outlined.ShowChart, contentDescription = null, tint = p.primary, modifier = Modifier.size(17.dp))
                                if (!isOpen) {
                                    Text("منحنى", style = MaterialTheme.typography.labelSmall.copy(color = p.primary))
                                }
                            }
                        }
                    }

                    // 2x2 step chips matching HTML grid-cols-2
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        StepKey.entries.chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                pair.forEach { st ->
                                    val cnt = list.count { it.isStepDone(st) }
                                    val stColor = p.stepColor(st)
                                    val icon = when (st) {
                                        StepKey.VIDEO -> Icons.Outlined.PlayCircleOutline
                                        StepKey.SUMMARY -> Icons.Outlined.EditNote
                                        StepKey.BOOK -> Icons.Outlined.MenuBook
                                        StepKey.MCQ -> Icons.Outlined.Quiz
                                    }
                                    Surface(
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(8.dp),
                                        color = p.surfaceAlt,
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(icon, contentDescription = null, tint = stColor, modifier = Modifier.size(15.dp))
                                                Text(st.labelAr, style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface))
                                            }
                                            Text("$cnt/${list.size}", style = MonoBadgeStyle.copy(color = p.onSurface, fontSize = 10.5.sp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    StudioExpandSection(visible = isOpen) {
                        WebSvgChart(
                            points = stepPoints,
                            suffix = "",
                            curveMode = isCurve("subj-${subj.key}"),
                            onModeChange = { setMode("subj-${subj.key}", it) }
                        )
                    }
                }
            }
        }

        // ===== SECTION 2: 2. إحصائيات خاصة بالأسئلة الغلط =====
        item {
            StudioCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "2. إحصائيات خاصة بالأسئلة الغلط",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = p.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            InfoIconButton(onClick = { onShowInfo("stats-mistakes") })
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenWrongDrawer),
                            shape = RoundedCornerShape(8.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, p.error.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "فتح قائمة الأسئلة الغلط في قسم الأسئلة",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = p.error,
                                    fontWeight = FontWeight.Bold
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // 4 expandable mistake KPI cards mirroring HTML EXACTLY
                    MistakeExpandableCard(
                        label = "إجمالي الأسئلة الغلط",
                        value = "$totalMistakes",
                        accent = p.error,
                        isOpen = mSubjOpen,
                        onToggle = { mSubjOpen = !mSubjOpen },
                        points = mistakeSubjPts,
                        curveMode = isCurve("m-subj"),
                        onModeChange = { setMode("m-subj", it) }
                    )
                    MistakeExpandableCard(
                        label = "غير محلولة (نشطة)",
                        value = "$activeMistakes",
                        accent = p.error,
                        isOpen = mStatusOpen,
                        onToggle = { mStatusOpen = !mStatusOpen },
                        points = mistakeStatusPts,
                        curveMode = isCurve("m-status"),
                        onModeChange = { setMode("m-status", it) }
                    )
                    MistakeExpandableCard(
                        label = "أخطاء MCQ / Flashcard",
                        value = "$mcqMistakes MCQ • $fcMistakes FC",
                        accent = p.secondary,
                        isOpen = mSourceOpen,
                        onToggle = { mSourceOpen = !mSourceOpen },
                        points = mistakeSourcePts,
                        curveMode = isCurve("m-src"),
                        onModeChange = { setMode("m-src", it) }
                    )
                    MistakeExpandableCard(
                        label = "أكثر سبب للخطأ",
                        value = topReason,
                        accent = p.secondary,
                        isOpen = mReasonOpen,
                        onToggle = { mReasonOpen = !mReasonOpen },
                        points = mistakeReasonPts,
                        curveMode = isCurve("m-reason"),
                        onModeChange = { setMode("m-reason", it) }
                    )
                }
            }
        }
    }
}

private fun fmtStudySecs(secs: Int): String {
    val safe = secs.coerceAtLeast(0)
    if (safe == 0) return "0د"
    if (safe < 60) return "${safe}ث"
    val totalMins = safe / 60
    val hrs = totalMins / 60
    val remMins = totalMins % 60
    return when {
        hrs > 0 && remMins > 0 -> "${hrs}س ${remMins}د"
        hrs > 0 -> "${hrs}س"
        else -> "${remMins}د"
    }
}

@Composable
private fun StudyTimeKpiTile(
    label: String,
    value: String,
    color: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val p = PlannerTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = if (p.isDark) 0.14f else 0.09f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                style = MonoBadgeStyle.copy(
                    color = color,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = p.onSurfaceMuted,
                    fontSize = 9.5.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun InsightStripRow(label: String, value: String, valueColor: Color) {
    val p = PlannerTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(p.surface)
            .border(1.dp, p.border, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted))
        Text(value, style = MonoBadgeStyle.copy(color = valueColor, fontWeight = FontWeight.Bold, fontSize = 11.sp))
    }
}

@Composable
private fun MistakeExpandableCard(
    label: String,
    value: String,
    accent: Color,
    isOpen: Boolean,
    onToggle: () -> Unit,
    points: List<SvgPoint>,
    curveMode: Boolean,
    onModeChange: (String) -> Unit
) {
    val p = PlannerTheme.palette
    val mBorder by animateColorAsState(
        targetValue = if (isOpen) accent.copy(alpha = 0.6f) else p.border,
        animationSpec = tween(220),
        label = "mistakeBorder"
    )
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(StudioMotion.smoothSpring())
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(12.dp),
        color = p.surfaceAlt,
        border = BorderStroke(1.dp, mBorder)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (label.contains("نشطة")) p.error else p.onSurfaceMuted
                        )
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = if (label.contains("نشطة")) p.error else p.onSurface,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ShowChart,
                    contentDescription = "عرض الرسم البياني",
                    tint = accent,
                    modifier = Modifier.size(19.dp)
                )
            }
            StudioExpandSection(visible = isOpen) {
                WebSvgChart(
                    points = points,
                    suffix = "",
                    curveMode = curveMode,
                    onModeChange = onModeChange
                )
            }
        }
    }
}

/**
 * Exact 1-to-1 Focus Studio HTML buildSvgCurve() replica:
 * Centered compact pill toggle ("أعمدة" | "منحنى") above vertical colored bars
 * OR multi-color gradient smooth curve with area fill, dots, values, and optional icon legend.
 */
@Composable
private fun WebSvgChart(
    points: List<SvgPoint>,
    suffix: String,
    curveMode: Boolean,
    onModeChange: (String) -> Unit
) {
    val p = PlannerTheme.palette
    val maxV = max(1f, points.maxOfOrNull { it.value } ?: 1f)
    val hasIcons = points.any { it.icon != null }
    val toggleOptions = listOf("bar", "curve")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        HorizontalDivider(color = p.border.copy(alpha = 0.65f))

        // Centered exact HTML pill toggle ("أعمدة" | "منحنى")
        WebSegmentedToggle(
            options = toggleOptions,
            selected = if (curveMode) "curve" else "bar",
            labelOf = { if (it == "bar") "أعمدة" else "منحنى" },
            onSelect = onModeChange
        )

        // Chart body (LTR matching HTML dir="ltr") — AnimatedContent replays build/draw every time!
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth()) {
                AnimatedContent(
                    targetState = curveMode,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically { it / 12 }) togetherWith
                            (fadeOut(tween(150)) + slideOutVertically { -it / 12 })
                    },
                    label = "chartModeSwitch"
                ) { isCurveNow ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (!isCurveNow) {
                            // Vertical rounded bars building upward from 0 with staggered delay every time!
                            Row(
                                modifier = Modifier.fillMaxWidth().height(114.dp).padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                points.forEachIndexed { idx, pt ->
                                    val barAnim = remember(points, idx, isCurveNow) { Animatable(0f) }
                                    LaunchedEffect(points, idx, isCurveNow) {
                                        barAnim.snapTo(0f)
                                        delay((idx * 18L).coerceAtMost(90L))
                                        barAnim.animateTo(
                                            targetValue = 1f,
                                            animationSpec = tween(durationMillis = 220, easing = StudioMotion.EaseOut)
                                        )
                                    }
                                    val prog = barAnim.value
                                    val frac = (pt.value / maxV).coerceIn(0f, 1f) * prog
                                    val animatedVal = pt.value * prog
                                    val valStr = if (pt.value % 1f == 0f) {
                                        animatedVal.roundToInt().toString()
                                    } else {
                                        "%.1f".format(animatedVal)
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        Text(
                                            text = "$valStr$suffix",
                                            style = MonoBadgeStyle.copy(
                                                color = pt.color,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            maxLines = 1,
                                            modifier = Modifier.graphicsLayer {
                                                alpha = (prog * 1.4f).coerceIn(0f, 1f)
                                                translationY = (1f - prog) * 8.dp.toPx()
                                            }
                                        )
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Box(
                                            modifier = Modifier
                                                .width(28.dp)
                                                .height((frac * 74f).coerceAtLeast(if (prog > 0.02f) 4f else 0f).dp)
                                                .clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp))
                                                .background(pt.color.copy(alpha = 0.92f))
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        if (!hasIcons) {
                                            Text(
                                                text = pt.label,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = p.onSurfaceMuted,
                                                    fontSize = 9.5.sp
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                            // Baseline draws outward from center
                            val baseProg = rememberReplayProgress(replayKey = points to false, durationMs = 450)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp)
                                    .height(1.dp)
                                    .graphicsLayer { scaleX = baseProg }
                                    .background(p.onSurfaceMuted.copy(alpha = 0.28f))
                            )
                        } else {
                            // Multi-color gradient smooth curve drawing left-to-right every single time!
                            val curveProg = rememberReplayProgress(replayKey = points to true, durationMs = 950, delayMs = 60)
                            val curveMeasure = remember { PathMeasure() }
                            val curvePartial = remember { Path() }

                            Canvas(modifier = Modifier.fillMaxWidth().height(96.dp).padding(horizontal = 16.dp)) {
                                val w = size.width
                                val h = size.height
                                val padT = 14.dp.toPx()
                                val padB = 10.dp.toPx()
                                val plotH = (h - padT - padB).coerceAtLeast(1f)
                                val baseLineY = padT + plotH

                                drawLine(
                                    color = p.onSurfaceMuted.copy(alpha = 0.22f),
                                    start = Offset(0f, baseLineY),
                                    end = Offset(w, baseLineY),
                                    strokeWidth = 1.dp.toPx()
                                )

                                if (points.isEmpty()) return@Canvas
                                val coords = points.mapIndexed { i, pt ->
                                    val x = if (points.size == 1) w / 2f else (i / (points.size - 1).toFloat()) * w
                                    val y = padT + plotH - (pt.value / maxV) * plotH
                                    Offset(x, y)
                                }

                                if (coords.size >= 2) {
                                    val linePath = Path().apply {
                                        moveTo(coords[0].x, coords[0].y)
                                        for (i in 0 until coords.lastIndex) {
                                            val cx = (coords[i].x + coords[i + 1].x) / 2f
                                            cubicTo(cx, coords[i].y, cx, coords[i + 1].y, coords[i + 1].x, coords[i + 1].y)
                                        }
                                    }
                                    val areaPath = Path().apply {
                                        addPath(linePath)
                                        lineTo(coords.last().x, baseLineY)
                                        lineTo(coords.first().x, baseLineY)
                                        close()
                                    }
                                    val gradColors = points.map { it.color }
                                    val areaColors = points.map { it.color.copy(alpha = 0.26f) }

                                    if (curveProg > 0.01f) {
                                        clipRect(right = w * curveProg + 2f) {
                                            drawPath(
                                                path = areaPath,
                                                brush = Brush.horizontalGradient(areaColors)
                                            )
                                        }
                                    }
                                    curveMeasure.setPath(linePath, false)
                                    val stopLen = curveMeasure.length * curveProg
                                    if (stopLen > 1f) {
                                        curvePartial.reset()
                                        curveMeasure.getSegment(0f, stopLen, curvePartial, true)
                                        drawPath(
                                            path = curvePartial,
                                            brush = Brush.horizontalGradient(gradColors),
                                            style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                                        )
                                    }
                                }
                                coords.forEachIndexed { i, off ->
                                    val thresh = if (coords.lastIndex <= 0) 0f else i.toFloat() / coords.lastIndex
                                    val dotScale = ((curveProg - thresh * 0.85f) / 0.18f).coerceIn(0f, 1f)
                                    if (dotScale > 0.01f) {
                                        drawCircle(
                                            points[i].color,
                                            radius = 4.5.dp.toPx() * dotScale,
                                            center = off
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                points.forEachIndexed { i, pt ->
                                    val thresh = if (points.lastIndex <= 0) 0f else i.toFloat() / points.lastIndex
                                    val labelAlpha = ((curveProg - thresh * 0.8f) / 0.22f).coerceIn(0f, 1f)
                                    val valStr = if (pt.value % 1f == 0f) pt.value.toInt().toString() else "%.1f".format(pt.value)
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .graphicsLayer {
                                                alpha = labelAlpha
                                                translationY = (1f - labelAlpha) * 6.dp.toPx()
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = "$valStr$suffix",
                                            style = MonoBadgeStyle.copy(color = pt.color, fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                            maxLines = 1
                                        )
                                        if (!hasIcons) {
                                            Text(
                                                text = pt.label,
                                                style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 9.sp),
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Icon legend row matching HTML iconLegendHtml
                if (hasIcons) {
                    Spacer(modifier = Modifier.height(6.dp))
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            points.forEach { pt ->
                                Row(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    pt.icon?.let {
                                        Icon(it, contentDescription = null, tint = pt.color, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(3.dp))
                                    }
                                    Text(
                                        text = pt.label,
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted, fontSize = 9.5.sp),
                                        maxLines = 1,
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
}
