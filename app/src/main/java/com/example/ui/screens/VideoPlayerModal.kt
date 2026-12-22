package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.ViewGroup
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.audio.SoundEffects
import com.example.data.Lecture
import com.example.data.LectureSplit
import com.example.ui.components.StudioPillChip
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

private data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

private fun parseTimestampMs(raw: String): Long? {
    val clean = raw.trim().replace(',', '.')
    val parts = clean.split(':')
    return runCatching {
        when (parts.size) {
            3 -> {
                val h = parts[0].toLong()
                val m = parts[1].toLong()
                val secParts = parts[2].split('.')
                val s = secParts[0].toLong()
                val ms = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLong() ?: 0L
                ((h * 3600 + m * 60 + s) * 1000L) + ms
            }
            2 -> {
                val m = parts[0].toLong()
                val secParts = parts[1].split('.')
                val s = secParts[0].toLong()
                val ms = secParts.getOrNull(1)?.padEnd(3, '0')?.take(3)?.toLong() ?: 0L
                ((m * 60 + s) * 1000L) + ms
            }
            else -> null
        }
    }.getOrNull()
}

private fun parseSubtitles(content: String): List<SubtitleCue> {
    val cues = mutableListOf<SubtitleCue>()
    val blocks = content
        .replace("\r\n", "\n")
        .replace('\r', '\n')
        .split(Regex("""\n{2,}"""))
    val tagRegex = Regex("""<[^>]+>""")
    for (block in blocks) {
        val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) continue
        if (lines.first().startsWith("WEBVTT") || lines.first().startsWith("NOTE")) continue
        val arrowIdx = lines.indexOfFirst { it.contains("-->") }
        if (arrowIdx == -1) continue
        val times = lines[arrowIdx].split("-->")
        if (times.size < 2) continue
        val startMs = parseTimestampMs(times[0].trim().split(" ").first()) ?: continue
        val endMs = parseTimestampMs(times[1].trim().split(" ").first()) ?: continue
        val text = lines.drop(arrowIdx + 1)
            .joinToString("\n")
            .replace(tagRegex, "")
            .trim()
        if (text.isNotEmpty() && endMs > startMs) {
            cues.add(SubtitleCue(startMs, endMs, text))
        }
    }
    return cues
}

private fun formatClockSec(totalSec: Int): String {
    val s = totalSec.coerceAtLeast(0)
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return if (h > 0) {
        "${h}:${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
    } else {
        "${m.toString().padStart(2, '0')}:${sec.toString().padStart(2, '0')}"
    }
}

private fun formatSpeedBadge(speed: Float): String {
    val rounded = (speed * 100f).roundToInt() / 100f
    return if (rounded % 1f == 0f) "${rounded.toInt()}x" else "${rounded}x"
}

private fun extractYouTubeId(url: String): String? {
    val clean = url.trim()
    val patterns = listOf(
        Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
        Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
        Regex("""/embed/([A-Za-z0-9_-]{11})""")
    )
    for (p in patterns) {
        val m = p.find(clean)
        if (m != null) return m.groupValues[1]
    }
    return null
}

private enum class TapZone { LEFT, CENTER, RIGHT }

@OptIn(ExperimentalLayoutApi::class)
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun VideoPlayerModal(
    lecture: Lecture,
    defaultSpeed: Double,
    onDismiss: () -> Unit,
    onSaveLocalUri: (String) -> Unit,
    onSaveProgress: (lastSec: Int, watchedSecs: Int) -> Unit,
    onSaveSplits: (List<LectureSplit>) -> Unit,
    onMarkVideoDone: () -> Unit
) {
    val p = PlannerTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeLocalUri by remember(lecture.id, lecture.localVideoUri) {
        mutableStateOf(lecture.localVideoUri.ifBlank { null })
    }
    var showYouTubeEmbed by remember(lecture.id) { mutableStateOf(false) }
    var selectedYtUrl by remember(lecture.id) { mutableStateOf(lecture.link) }

    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }

    var playbackSpeed by remember {
        mutableFloatStateOf(defaultSpeed.toFloat().coerceIn(0.5f, 2.5f))
    }
    var seekStepSec by remember { mutableIntStateOf(10) }

    var currentSec by remember(lecture.id) { mutableIntStateOf(lecture.videoLastSec) }
    var currentPosMs by remember(lecture.id) { mutableLongStateOf(lecture.videoLastSec * 1000L) }
    var durationSec by remember(lecture.id) { mutableIntStateOf(0) }
    var sessionWatchedSecs by remember(lecture.id) { mutableIntStateOf(lecture.watchedSecs) }

    var splits by remember(lecture.id, lecture.splits) { mutableStateOf(lecture.splits) }
    var newSplitLabel by remember { mutableStateOf("") }

    var subtitles by remember { mutableStateOf<List<SubtitleCue>>(emptyList()) }
    var subtitlesEnabled by remember { mutableStateOf(true) }
    var subtitleFileName by remember { mutableStateOf<String?>(null) }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var playerError by remember { mutableStateOf<String?>(null) }
    var isSeeking by remember { mutableStateOf(false) }

    // Gesture engine state matching Focus Studio web player
    var isSpeedHolding by remember { mutableStateOf(false) }
    var priorSpeed by remember { mutableFloatStateOf(playbackSpeed) }
    var seekFlashZone by remember { mutableStateOf<TapZone?>(null) }
    var seekAccumDelta by remember { mutableIntStateOf(0) }
    var lastTapMs by remember { mutableLongStateOf(0L) }
    var lastTapZone by remember { mutableStateOf<TapZone?>(null) }
    var lastStreakMs by remember { mutableLongStateOf(0L) }
    var lastStreakZone by remember { mutableStateOf<TapZone?>(null) }

    var hideControlsJob by remember { mutableStateOf<Job?>(null) }
    var singleTapJob by remember { mutableStateOf<Job?>(null) }
    var seekFlashJob by remember { mutableStateOf<Job?>(null) }
    var seekAccumJob by remember { mutableStateOf<Job?>(null) }

    val applySpeed: (MediaPlayer?, Float) -> Unit = { mp, spd ->
        if (mp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mp.playbackParams = mp.playbackParams.setSpeed(spd.coerceIn(0.5f, 2.5f))
            }
        }
    }

    val applyMute: (MediaPlayer?, Boolean) -> Unit = { mp, mute ->
        runCatching {
            val v = if (mute) 0f else 1f
            mp?.setVolume(v, v)
        }
    }

    val scheduleAutoHide: (Boolean, Long) -> Unit = { show, delayMs ->
        hideControlsJob?.cancel()
        controlsVisible = show || !isPlaying || showSettingsMenu
        if (show && isPlaying && !showSettingsMenu) {
            hideControlsJob = scope.launch {
                delay(delayMs)
                if (isPlaying && !showSettingsMenu) {
                    controlsVisible = false
                }
            }
        }
    }

    val seekToSec: (Int) -> Unit = { target ->
        val safeTarget = target.coerceIn(0, if (durationSec > 0) durationSec else target.coerceAtLeast(0))
        currentSec = safeTarget
        currentPosMs = safeTarget * 1000L
        videoViewRef?.seekTo(safeTarget * 1000)
        onSaveProgress(safeTarget, sessionWatchedSecs)
    }

    val triggerSeekFeedback: (Int, TapZone) -> Unit = { delta, zone ->
        val sameZone = seekFlashZone == zone
        seekFlashZone = zone
        seekFlashJob?.cancel()
        seekFlashJob = scope.launch {
            delay(460L)
            seekFlashZone = null
        }
        seekAccumDelta = if (sameZone || (seekAccumDelta != 0 && (seekAccumDelta > 0) == (delta > 0))) {
            seekAccumDelta + delta
        } else {
            delta
        }
        seekAccumJob?.cancel()
        seekAccumJob = scope.launch {
            delay(750L)
            seekAccumDelta = 0
        }
        SoundEffects.playSeek(forward = delta >= 0)
    }

    val togglePlayPause: () -> Unit = {
        val vv = videoViewRef
        if (vv != null) {
            if (vv.isPlaying) {
                vv.pause()
                isPlaying = false
                controlsVisible = true
                hideControlsJob?.cancel()
                onSaveProgress(currentSec, sessionWatchedSecs)
            } else {
                vv.start()
                isPlaying = true
                applySpeed(mediaPlayerRef, playbackSpeed)
                scheduleAutoHide(true, 1500L)
            }
            SoundEffects.playTap()
        }
    }

    val addSplitAtCurrent: () -> Unit = {
        val nextSplit = LectureSplit(
            id = "sp-${UUID.randomUUID().toString().take(6)}",
            label = newSplitLabel.trim().ifBlank { "جزء ${splits.size + 1}" },
            startSec = currentSec
        )
        val nextList = (splits + nextSplit).sortedBy { it.startSec }
        splits = nextList
        newSplitLabel = ""
        onSaveSplits(nextList)
        SoundEffects.playSplitAdd()
    }

    // Zero-permission SAF video picker (Play Policy compliant)
    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val uriStr = uri.toString()
            activeLocalUri = uriStr
            showYouTubeEmbed = false
            playerError = null
            onSaveLocalUri(uriStr)
            SoundEffects.playSave()
        }
    }

    // Zero-permission SAF subtitle picker (.vtt / .srt)
    val subtitlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                if (!raw.isNullOrBlank()) {
                    val parsed = parseSubtitles(raw)
                    subtitles = parsed
                    subtitlesEnabled = parsed.isNotEmpty()
                    subtitleFileName = uri.lastPathSegment?.substringAfterLast('/') ?: "ترجمة"
                    SoundEffects.playSave()
                }
            }
        }
    }

    // Sync overlay visibility when play state or settings menu changes
    LaunchedEffect(isPlaying, showSettingsMenu) {
        if (!isPlaying || showSettingsMenu) {
            hideControlsJob?.cancel()
            controlsVisible = true
        } else {
            scheduleAutoHide(true, 1500L)
        }
    }

    // High-frequency position tracker (for live captions + smooth seek bar) & autosave every 3s
    LaunchedEffect(activeLocalUri) {
        var tickMs = 0L
        while (activeLocalUri != null) {
            delay(250L)
            val vv = videoViewRef
            if (vv != null && vv.isPlaying) {
                isPlaying = true
                val posMs = vv.currentPosition.toLong().coerceAtLeast(0L)
                currentPosMs = posMs
                if (!isSeeking) {
                    currentSec = (posMs / 1000L).toInt()
                }
                if (vv.duration > 0) durationSec = vv.duration / 1000
                tickMs += 250L
                if (tickMs % 1000L == 0L) {
                    sessionWatchedSecs++
                }
                if (tickMs % 3000L == 0L) {
                    onSaveProgress(currentSec, sessionWatchedSecs)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            hideControlsJob?.cancel()
            singleTapJob?.cancel()
            seekFlashJob?.cancel()
            seekAccumJob?.cancel()
            onSaveProgress(currentSec, sessionWatchedSecs)
        }
    }

    val allYtLinks = remember(lecture) {
        buildList {
            if (lecture.link.isNotBlank()) add(lecture.link)
            addAll(lecture.extraLinks.filter { it.isNotBlank() })
        }
    }

    val activeCueText = remember(subtitles, subtitlesEnabled, currentPosMs) {
        if (!subtitlesEnabled || subtitles.isEmpty()) null
        else subtitles.firstOrNull { currentPosMs in it.startMs..it.endMs }?.text
    }

    val statsLine = if (sessionWatchedSecs > 0 || currentSec > 0) {
        "تمت مشاهدة ${formatClockSec(sessionWatchedSecs)} • آخر نقطة توقف: ${formatClockSec(currentSec)}"
    } else {
        "اختر ملف الفيديو من جهازك أو شغّل رابط اليوتيوب داخل التطبيق"
    }

    Dialog(
        onDismissRequest = {
            onSaveProgress(currentSec, sessionWatchedSecs)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val stageBg = Color(0xFF020617) // slate-950 cinema ground
        val emeraldGlassBorder = p.primary.copy(alpha = 0.42f)

        Surface(
            modifier = if (isFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth(0.96f)
                    .heightIn(max = 760.dp)
            },
            shape = RoundedCornerShape(if (isFullscreen) 0.dp else 18.dp),
            color = if (isFullscreen) Color.Black else p.surface,
            border = if (isFullscreen) null else BorderStroke(1.dp, p.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isFullscreen) Modifier.fillMaxHeight() else Modifier.verticalScroll(rememberScrollState()))
            ) {
                // Header (hidden only in fullscreen cinema mode)
                if (!isFullscreen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = lecture.title,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = p.onSurface,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    textAlign = TextAlign.Right,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Text(
                                text = statsLine,
                                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = {
                                SoundEffects.playTap()
                                onSaveProgress(currentSec, sessionWatchedSecs)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("close_video_modal_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل", tint = p.onSurface)
                        }
                    }

                    HorizontalDivider(color = p.border)
                }

                Column(
                    modifier = if (isFullscreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.padding(14.dp)
                    },
                    verticalArrangement = Arrangement.spacedBy(if (isFullscreen) 0.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Action Source Row (hidden in fullscreen)
                    if (!isFullscreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        SoundEffects.playTap()
                                        AppIconManager.suppressNextBackgroundSync()
                                        videoPicker.launch(arrayOf("video/*"))
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = p.primary,
                                        contentColor = p.onPrimary
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                                    modifier = Modifier.testTag("vp_pick_local_button")
                                ) {
                                    Icon(Icons.Outlined.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (activeLocalUri != null) "تغيير الفيديو" else "تشغيل فيديو من الجهاز",
                                        maxLines = 1,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                                if (allYtLinks.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = {
                                            SoundEffects.playTap()
                                            showYouTubeEmbed = true
                                            isPlaying = false
                                            videoViewRef?.pause()
                                        },
                                        border = BorderStroke(1.dp, p.secondary.copy(alpha = 0.65f)),
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            containerColor = p.secondary.copy(alpha = 0.10f),
                                            contentColor = p.secondary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 9.dp),
                                        modifier = Modifier.testTag("vp_play_yt_button")
                                    ) {
                                        Icon(Icons.Outlined.SmartDisplay, contentDescription = null, modifier = Modifier.size(17.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "اليوتيوب هنا",
                                            maxLines = 1,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                            }
                        }

                        if (activeLocalUri != null && !showYouTubeEmbed) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Start
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(p.primary.copy(alpha = if (p.isDark) 0.20f else 0.14f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "مرتبط بملفك المحفوظ ✓",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = p.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }

                        // Extra YouTube links strip
                        if (allYtLinks.size > 1) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allYtLinks.forEachIndexed { idx, url ->
                                    StudioPillChip(
                                        label = "فيديو ${idx + 1}",
                                        selected = showYouTubeEmbed && selectedYtUrl == url,
                                        onClick = {
                                            selectedYtUrl = url
                                            showYouTubeEmbed = true
                                            isPlaying = false
                                            videoViewRef?.pause()
                                        },
                                        accentColor = p.secondary
                                    )
                                }
                            }
                        }
                    }

                    // Main Video Area (Cinema Stage / YouTube Embed / Empty State)
                    when {
                        showYouTubeEmbed && selectedYtUrl.isNotBlank() -> {
                            val ytId = extractYouTubeId(selectedYtUrl)
                            val embedUrl = if (ytId != null) {
                                "https://www.youtube.com/embed/$ytId?rel=0&modestbranding=1&playsinline=1"
                            } else {
                                selectedYtUrl
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color.Black,
                                border = BorderStroke(1.dp, p.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(16f / 9f)
                                            .background(Color.Black)
                                    ) {
                                        AndroidView(
                                            factory = { ctx ->
                                                WebView(ctx).apply {
                                                    layoutParams = ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT
                                                    )
                                                    settings.javaScriptEnabled = true
                                                    settings.domStorageEnabled = true
                                                    settings.mediaPlaybackRequiresUserGesture = false
                                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                                    webChromeClient = WebChromeClient()
                                                    webViewClient = WebViewClient()
                                                    loadUrl(embedUrl)
                                                }
                                            },
                                            update = { wv ->
                                                if (wv.url != embedUrl) wv.loadUrl(embedUrl)
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                    // Web-matched YouTube error 153 footer bar
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(p.surfaceAlt)
                                            .border(BorderStroke(0.5.dp, p.border))
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "لو ظهر خطأ 153 داخل المشغل:",
                                            style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(
                                                onClick = {
                                                    SoundEffects.playTap()
                                                    runCatching {
                                                        AppIconManager.suppressNextBackgroundSync()
                                                        val target = if (ytId != null) "https://www.youtube-nocookie.com/embed/$ytId" else selectedYtUrl
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target)))
                                                    }
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = p.primary, contentColor = p.onPrimary),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                                modifier = Modifier.height(32.dp)
                                            ) {
                                                Icon(Icons.Outlined.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("مشغل منبثق", style = MaterialTheme.typography.labelSmall)
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .height(32.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        SoundEffects.playTap()
                                                        runCatching {
                                                            AppIconManager.suppressNextBackgroundSync()
                                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedYtUrl)))
                                                        }
                                                    },
                                                shape = RoundedCornerShape(8.dp),
                                                color = p.secondary.copy(alpha = 0.16f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Text("يوتيوب", style = MaterialTheme.typography.labelSmall.copy(color = p.secondary, fontWeight = FontWeight.Bold))
                                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, tint = p.secondary, modifier = Modifier.size(14.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        activeLocalUri != null -> {
                            // ===== Focus Studio Cinema Stage (1:1 Match with Web App) =====
                            val overlayAlpha by animateFloatAsState(
                                targetValue = if (controlsVisible || !isPlaying || showSettingsMenu) 1f else 0f,
                                animationSpec = tween(200),
                                label = "vpOverlayAlpha"
                            )
                            val leftFlashAlpha by animateFloatAsState(
                                targetValue = if (seekFlashZone == TapZone.LEFT) 1f else 0f,
                                animationSpec = tween(180),
                                label = "vpLeftFlash"
                            )
                            val rightFlashAlpha by animateFloatAsState(
                                targetValue = if (seekFlashZone == TapZone.RIGHT) 1f else 0f,
                                animationSpec = tween(180),
                                label = "vpRightFlash"
                            )

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .then(
                                        if (isFullscreen) Modifier.fillMaxSize()
                                        else Modifier
                                            .aspectRatio(16f / 9f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(1.dp, p.border, RoundedCornerShape(14.dp))
                                    )
                                    .background(Color.Black)
                                    .pointerInput(seekStepSec, isPlaying, durationSec, showSettingsMenu, playbackSpeed) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false)
                                            val w = size.width.coerceAtLeast(1)
                                            val rx = down.position.x / w.toFloat()
                                            val zone = when {
                                                rx < 0.35f -> TapZone.LEFT
                                                rx > 0.65f -> TapZone.RIGHT
                                                else -> TapZone.CENTER
                                            }

                                            // Long-press 400ms => temporary 2x boost
                                            val holdJob = scope.launch {
                                                delay(400L)
                                                isSpeedHolding = true
                                                priorSpeed = playbackSpeed
                                                applySpeed(mediaPlayerRef, 2.0f)
                                                SoundEffects.playSpeedChange(2.0)
                                            }

                                            val up = waitForUpOrCancellation()
                                            holdJob.cancel()

                                            if (isSpeedHolding) {
                                                isSpeedHolding = false
                                                applySpeed(mediaPlayerRef, priorSpeed)
                                                return@awaitEachGesture
                                            }
                                            if (up == null) return@awaitEachGesture

                                            val now = System.currentTimeMillis()
                                            // Consecutive seek streak
                                            if ((zone == TapZone.LEFT || zone == TapZone.RIGHT) &&
                                                now - lastStreakMs < 460L && lastStreakZone == zone
                                            ) {
                                                singleTapJob?.cancel()
                                                lastStreakMs = now
                                                val delta = if (zone == TapZone.LEFT) -seekStepSec else seekStepSec
                                                seekToSec(currentSec + delta)
                                                triggerSeekFeedback(delta, zone)
                                                return@awaitEachGesture
                                            }

                                            // Double tap
                                            if (now - lastTapMs < 290L && lastTapZone == zone) {
                                                singleTapJob?.cancel()
                                                lastTapMs = 0L
                                                when (zone) {
                                                    TapZone.LEFT -> {
                                                        lastStreakMs = now
                                                        lastStreakZone = TapZone.LEFT
                                                        seekToSec(currentSec - seekStepSec)
                                                        triggerSeekFeedback(-seekStepSec, TapZone.LEFT)
                                                    }
                                                    TapZone.RIGHT -> {
                                                        lastStreakMs = now
                                                        lastStreakZone = TapZone.RIGHT
                                                        seekToSec(currentSec + seekStepSec)
                                                        triggerSeekFeedback(seekStepSec, TapZone.RIGHT)
                                                    }
                                                    TapZone.CENTER -> togglePlayPause()
                                                }
                                            } else {
                                                lastTapMs = now
                                                lastTapZone = zone
                                                singleTapJob?.cancel()
                                                singleTapJob = scope.launch {
                                                    delay(250L)
                                                    if (showSettingsMenu) {
                                                        showSettingsMenu = false
                                                    } else if (!isPlaying) {
                                                        controlsVisible = true
                                                    } else if (controlsVisible) {
                                                        controlsVisible = false
                                                    } else {
                                                        scheduleAutoHide(true, 1500L)
                                                    }
                                                }
                                            }
                                        }
                                    }
                            ) {
                                // Native VideoView layer
                                AndroidView(
                                    factory = { ctx ->
                                        VideoView(ctx).apply {
                                            layoutParams = ViewGroup.LayoutParams(
                                                ViewGroup.LayoutParams.MATCH_PARENT,
                                                ViewGroup.LayoutParams.MATCH_PARENT
                                            )
                                            setOnPreparedListener { mp ->
                                                mediaPlayerRef = mp
                                                durationSec = (mp.duration / 1000).coerceAtLeast(1)
                                                applySpeed(mp, playbackSpeed)
                                                applyMute(mp, isMuted)
                                                if (currentSec in 1 until durationSec) {
                                                    seekTo(currentSec * 1000)
                                                }
                                                start()
                                                isPlaying = true
                                                playerError = null
                                                scheduleAutoHide(true, 1500L)
                                            }
                                            setOnCompletionListener {
                                                isPlaying = false
                                                controlsVisible = true
                                                onSaveProgress(durationSec, sessionWatchedSecs)
                                            }
                                            setOnErrorListener { _, _, _ ->
                                                playerError = "تعذّر تشغيل الفيديو المحفوظ. اضغط (تغيير الفيديو) لإعادة ربطه."
                                                isPlaying = false
                                                controlsVisible = true
                                                true
                                            }
                                            setVideoURI(Uri.parse(activeLocalUri))
                                            tag = activeLocalUri
                                            videoViewRef = this
                                        }
                                    },
                                    update = { vv ->
                                        videoViewRef = vv
                                        if (vv.tag != activeLocalUri) {
                                            vv.tag = activeLocalUri
                                            vv.setVideoURI(Uri.parse(activeLocalUri))
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize()
                                )

                                // Error overlay
                                if (playerError != null) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Color(0xCC000000))
                                            .padding(16.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = playerError.orEmpty(),
                                            color = Color.White,
                                            textAlign = TextAlign.Center,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }

                                // Side-dimming & Vignette Overlay (synced with controls visibility)
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer { alpha = overlayAlpha }
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    stageBg.copy(alpha = 0.78f),
                                                    stageBg.copy(alpha = 0.20f),
                                                    stageBg.copy(alpha = 0.78f)
                                                )
                                            )
                                        )
                                )

                                // Curved Double-Tap Side Flash Overlays
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .fillMaxHeight()
                                        .fillMaxWidth(0.46f)
                                        .graphicsLayer { alpha = leftFlashAlpha }
                                        .clip(RoundedCornerShape(topEnd = 180.dp, bottomEnd = 180.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    p.primary.copy(alpha = 0.34f),
                                                    p.primary.copy(alpha = 0.12f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .fillMaxWidth(0.46f)
                                        .graphicsLayer { alpha = rightFlashAlpha }
                                        .clip(RoundedCornerShape(topStart = 180.dp, bottomStart = 180.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    p.primary.copy(alpha = 0.12f),
                                                    p.primary.copy(alpha = 0.34f)
                                                )
                                            )
                                        )
                                )

                                // Long-press 2x Speed Floating Badge (top center)
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = isSpeedHolding,
                                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
                                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(top = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(stageBg.copy(alpha = 0.92f))
                                            .border(1.dp, emeraldGlassBorder, RoundedCornerShape(999.dp))
                                            .padding(horizontal = 12.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.FastForward, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                        Text("2x", style = MonoBadgeStyle.copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp))
                                    }
                                }

                                // Double-tap Cumulative Seek Feedback Pill
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = seekAccumDelta != 0,
                                    enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.85f),
                                    exit = fadeOut(tween(180)),
                                    modifier = Modifier
                                        .align(if (seekAccumDelta < 0) Alignment.CenterStart else Alignment.CenterEnd)
                                        .padding(horizontal = 24.dp)
                                ) {
                                    val sign = if (seekAccumDelta > 0) "+" else ""
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(stageBg.copy(alpha = 0.88f))
                                                .border(1.dp, emeraldGlassBorder, RoundedCornerShape(999.dp))
                                                .padding(horizontal = 13.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (seekAccumDelta >= 0) Icons.Rounded.Forward10 else Icons.Rounded.Replay10,
                                                contentDescription = null,
                                                tint = p.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = "${sign}${seekAccumDelta}s",
                                                style = MonoBadgeStyle.copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            )
                                        }
                                    }
                                }

                                // Live Subtitle Caption Overlay
                                if (!activeCueText.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .padding(
                                                start = 16.dp,
                                                end = 16.dp,
                                                bottom = if (overlayAlpha > 0.2f) 68.dp else 16.dp
                                            )
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xC8020617))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = activeCueText,
                                            color = Color.White,
                                            style = MaterialTheme.typography.bodySmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                lineHeight = 18.sp
                                            ),
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }

                                // Top Video Title Header (inside stage)
                                if (overlayAlpha > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .fillMaxWidth()
                                            .graphicsLayer { alpha = overlayAlpha }
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(stageBg.copy(alpha = 0.90f), stageBg.copy(alpha = 0.45f), Color.Transparent)
                                                )
                                            )
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = lecture.title,
                                                    style = MaterialTheme.typography.labelLarge.copy(
                                                        color = Color.White.copy(alpha = 0.95f),
                                                        fontWeight = FontWeight.SemiBold
                                                    ),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(p.primary.copy(alpha = 0.22f))
                                                        .border(1.dp, p.primary.copy(alpha = 0.40f), RoundedCornerShape(6.dp))
                                                        .padding(horizontal = 7.dp, vertical = 2.dp)
                                                ) {
                                                    Text(
                                                        text = "Studio",
                                                        style = MonoBadgeStyle.copy(
                                                            color = p.primary,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Large Centered Play/Pause Glass Button
                                if (overlayAlpha > 0.01f && !showSettingsMenu) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.Center)
                                            .minimumInteractiveComponentSize()
                                            .size(58.dp)
                                            .graphicsLayer {
                                                alpha = overlayAlpha
                                                scaleX = 0.92f + 0.08f * overlayAlpha
                                                scaleY = 0.92f + 0.08f * overlayAlpha
                                            }
                                            .clip(CircleShape)
                                            .clickable { togglePlayPause() },
                                        shape = CircleShape,
                                        color = stageBg.copy(alpha = 0.78f),
                                        border = BorderStroke(1.2.dp, emeraldGlassBorder)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPlaying) "إيقاف مؤقت" else "تشغيل",
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                }

                                // Floating Glass Settings Popover (1:1 match with web app!)
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = showSettingsMenu,
                                    enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.92f),
                                    exit = fadeOut(tween(110)) + scaleOut(targetScale = 0.92f),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(end = 10.dp, bottom = 58.dp)
                                ) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = stageBg.copy(alpha = 0.95f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                                            shadowElevation = 10.dp,
                                            modifier = Modifier
                                                .width(248.dp)
                                                .heightIn(max = if (isFullscreen) 320.dp else 188.dp)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .verticalScroll(rememberScrollState())
                                                    .padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                // 1. Speed Slider (0.5x .. 2.5x step 0.25x)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("1. سرعة التشغيل", style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .background(p.primary.copy(alpha = 0.22f))
                                                            .border(1.dp, p.primary.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = formatSpeedBadge(playbackSpeed),
                                                            style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                        )
                                                    }
                                                }
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Column {
                                                        Slider(
                                                            value = playbackSpeed,
                                                            onValueChange = { raw ->
                                                                val snapped = ((raw * 4f).roundToInt() / 4f).coerceIn(0.5f, 2.5f)
                                                                if (snapped != playbackSpeed) {
                                                                    playbackSpeed = snapped
                                                                    applySpeed(mediaPlayerRef, snapped)
                                                                    SoundEffects.playSpeedChange(snapped.toDouble())
                                                                }
                                                            },
                                                            valueRange = 0.5f..2.5f,
                                                            steps = 7,
                                                            colors = SliderDefaults.colors(
                                                                thumbColor = p.primary,
                                                                activeTrackColor = p.primary,
                                                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                                            ),
                                                            modifier = Modifier.height(24.dp)
                                                        )
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            listOf("0.5x", "1x", "1.5x", "2x", "2.5x").forEach { lbl ->
                                                                Text(lbl, style = MonoBadgeStyle.copy(color = Color.White.copy(alpha = 0.45f), fontSize = 8.5.sp))
                                                            }
                                                        }
                                                    }
                                                }

                                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                                                // 2. Subtitles (.vtt / .srt)
                                                Text("2. الترجمة (Subtitles)", style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp))
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                subtitlesEnabled = !subtitlesEnabled
                                                                SoundEffects.playTap()
                                                            },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (subtitlesEnabled && subtitles.isNotEmpty()) p.primary.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.08f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Text(
                                                                text = when {
                                                                    subtitles.isEmpty() -> "تشغيل / إيقاف"
                                                                    subtitlesEnabled -> "مفعّلة (${subtitleFileName ?: "ملف"})"
                                                                    else -> "موقفة"
                                                                },
                                                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis,
                                                                modifier = Modifier.weight(1f)
                                                            )
                                                            Icon(Icons.Outlined.Subtitles, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    Surface(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                SoundEffects.playTap()
                                                                AppIconManager.suppressNextBackgroundSync()
                                                                subtitlePicker.launch(arrayOf("text/vtt", "application/x-subrip", "text/plain", "*/*"))
                                                            },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = Color.White.copy(alpha = 0.14f)
                                                    ) {
                                                        Text(
                                                            text = "ملف",
                                                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                        )
                                                    }
                                                }

                                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                                                // 3. Skip Step Slider (5s .. 60s step 5s)
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("3. مقدار التقديم / الترجيع", style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp))
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(5.dp))
                                                            .background(p.primary.copy(alpha = 0.22f))
                                                            .border(1.dp, p.primary.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
                                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                                    ) {
                                                        Text(
                                                            text = "${seekStepSec}s",
                                                            style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                        )
                                                    }
                                                }
                                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                    Column {
                                                        Slider(
                                                            value = seekStepSec.toFloat(),
                                                            onValueChange = { raw ->
                                                                val snapped = ((raw / 5f).roundToInt() * 5).coerceIn(5, 60)
                                                                if (snapped != seekStepSec) {
                                                                    seekStepSec = snapped
                                                                    SoundEffects.playTap()
                                                                }
                                                            },
                                                            valueRange = 5f..60f,
                                                            steps = 10,
                                                            colors = SliderDefaults.colors(
                                                                thumbColor = p.primary,
                                                                activeTrackColor = p.primary,
                                                                inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                                                            ),
                                                            modifier = Modifier.height(24.dp)
                                                        )
                                                        Row(
                                                            modifier = Modifier.fillMaxWidth(),
                                                            horizontalArrangement = Arrangement.SpaceBetween
                                                        ) {
                                                            listOf("5s", "15s", "30s", "45s", "60s").forEach { lbl ->
                                                                Text(lbl, style = MonoBadgeStyle.copy(color = Color.White.copy(alpha = 0.45f), fontSize = 8.5.sp))
                                                            }
                                                        }
                                                    }
                                                }

                                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                                                // 4. Add Chapter Split Button inside popover
                                                Text("4. التقسيمات (Chapters)", style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp))
                                                Surface(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            addSplitAtCurrent()
                                                            showSettingsMenu = false
                                                        },
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = p.primary.copy(alpha = 0.22f),
                                                    border = BorderStroke(1.dp, p.primary.copy(alpha = 0.35f))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Text(
                                                            text = "إضافة تقسيم عند اللحظة الحالية",
                                                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp)
                                                        )
                                                        Icon(Icons.Outlined.ContentCut, contentDescription = null, tint = p.primary, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Floating Bottom Control Bar (LTR, with seek bar chapter markers)
                                if (overlayAlpha > 0.01f) {
                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                        Column(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .graphicsLayer { alpha = overlayAlpha }
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, stageBg.copy(alpha = 0.78f), stageBg.copy(alpha = 0.96f))
                                                    )
                                                )
                                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                        ) {
                                            // Seek bar with chapter markers overlaid directly on the track
                                            val maxSec = durationSec.coerceAtLeast(1)
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(22.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Slider(
                                                    value = currentSec.toFloat().coerceIn(0f, maxSec.toFloat()),
                                                    onValueChange = {
                                                        isSeeking = true
                                                        currentSec = it.toInt()
                                                        scheduleAutoHide(true, 2200L)
                                                    },
                                                    onValueChangeFinished = {
                                                        isSeeking = false
                                                        seekToSec(currentSec)
                                                        SoundEffects.playTap()
                                                    },
                                                    valueRange = 0f..maxSec.toFloat(),
                                                    colors = SliderDefaults.colors(
                                                        thumbColor = p.primary,
                                                        activeTrackColor = p.primary,
                                                        inactiveTrackColor = Color.White.copy(alpha = 0.28f)
                                                    ),
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                                if (durationSec > 0 && splits.isNotEmpty()) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 10.dp)
                                                    ) {
                                                        // Render exact chapter tick positions along track
                                                        androidx.compose.foundation.Canvas(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .height(8.dp)
                                                        ) {
                                                            splits.forEach { sp ->
                                                                val frac = (sp.startSec.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)
                                                                val x = frac * size.width
                                                                drawCircle(
                                                                    color = Color.White,
                                                                    radius = 3.2.dp.toPx(),
                                                                    center = androidx.compose.ui.geometry.Offset(x, size.height / 2f)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            // Control Row (exact web layout)
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(0.dp)
                                                ) {
                                                    IconButton(
                                                        onClick = togglePlayPause,
                                                        modifier = Modifier.size(34.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                            contentDescription = if (isPlaying) "إيقاف" else "تشغيل",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(21.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            seekToSec(currentSec - seekStepSec)
                                                            triggerSeekFeedback(-seekStepSec, TapZone.LEFT)
                                                            scheduleAutoHide(true, 1500L)
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Replay10, contentDescription = "ترجيع", tint = Color.White, modifier = Modifier.size(19.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            seekToSec(currentSec + seekStepSec)
                                                            triggerSeekFeedback(seekStepSec, TapZone.RIGHT)
                                                            scheduleAutoHide(true, 1500L)
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Forward10, contentDescription = "تقديم", tint = Color.White, modifier = Modifier.size(19.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            isMuted = !isMuted
                                                            applyMute(mediaPlayerRef, isMuted)
                                                            SoundEffects.playTap()
                                                            scheduleAutoHide(true, 1500L)
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                                            contentDescription = "كتم الصوت",
                                                            tint = if (isMuted) Color(0xFFFCA5A5) else Color.White,
                                                            modifier = Modifier.size(19.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = "${formatClockSec(currentSec)} / ${formatClockSec(durationSec)}",
                                                        style = MonoBadgeStyle.copy(
                                                            color = Color.White.copy(alpha = 0.92f),
                                                            fontSize = 10.5.sp
                                                        ),
                                                        modifier = Modifier.padding(start = 4.dp)
                                                    )
                                                }

                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                                ) {
                                                    Surface(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .clickable {
                                                                showSettingsMenu = !showSettingsMenu
                                                                SoundEffects.playTap()
                                                            },
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = if (showSettingsMenu) Color.White.copy(alpha = 0.20f) else Color.Transparent
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Icon(Icons.Outlined.Settings, contentDescription = "إعدادات المشغل", tint = Color.White, modifier = Modifier.size(17.dp))
                                                            Text(
                                                                text = formatSpeedBadge(playbackSpeed),
                                                                style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                            )
                                                        }
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            isFullscreen = !isFullscreen
                                                            SoundEffects.playTap()
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (isFullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                                                            contentDescription = "ملء الشاشة",
                                                            tint = Color.White,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            // Empty State matching Focus Studio HTML
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.PlayCircleOutline,
                                        contentDescription = null,
                                        tint = p.primary,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "مشغل Focus Studio المخصص",
                                        style = MaterialTheme.typography.titleMedium.copy(color = p.onSurface)
                                    )
                                    Text(
                                        text = "اختيار الفيديو من جهازك يحفظ مكانه فقط بدون نسخ الملف، وعند الرجوع يكمل من آخر ثانية تلقائياً. أو شغّل رابط اليوتيوب هنا مباشرة.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    // Chapter Splits Pill Strip + Quick Editor + Done button (hidden in fullscreen)
                    if (!isFullscreen) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Outlined.ContentCut, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "تقسيمات وفصول المحاضرة (اضغط للانتقال):",
                                        style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                                    )
                                }
                                Text(
                                    text = formatClockSec(currentSec),
                                    style = MonoBadgeStyle.copy(color = p.primary, fontSize = 11.sp)
                                )
                            }

                            if (splits.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    splits.forEach { sp ->
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .clickable {
                                                    seekToSec(sp.startSec)
                                                    SoundEffects.playTap()
                                                },
                                            shape = RoundedCornerShape(999.dp),
                                            color = p.surfaceAlt,
                                            border = BorderStroke(1.dp, p.border)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .background(p.primarySoft)
                                                        .padding(horizontal = 6.dp, vertical = 1.dp)
                                                ) {
                                                    Text(
                                                        text = formatClockSec(sp.startSec),
                                                        style = MonoBadgeStyle.copy(color = p.primary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                                Text(
                                                    text = sp.label,
                                                    style = MaterialTheme.typography.labelSmall.copy(color = p.onSurface),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            val next = splits.filterNot { it.id == sp.id }
                                                            splits = next
                                                            onSaveSplits(next)
                                                            SoundEffects.playDelete()
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Close, contentDescription = "حذف التقسيم", tint = p.onSurfaceMuted, modifier = Modifier.size(13.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = newSplitLabel,
                                    onValueChange = { newSplitLabel = it },
                                    label = { Text("اسم الجزء (اختياري)") },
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
                                    onClick = addSplitAtCurrent,
                                    colors = ButtonDefaults.buttonColors(containerColor = p.primarySoft, contentColor = p.primary),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                                ) {
                                    Text("إضافة")
                                }
                            }
                        }

                        // Bottom Mark Video Done button
                        Button(
                            onClick = {
                                onMarkVideoDone()
                                if (!lecture.videoDone) SoundEffects.playComplete() else SoundEffects.playUndo()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (lecture.videoDone) p.success else p.primary,
                                contentColor = if (lecture.videoDone) Color.White else p.onPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (lecture.videoDone) "تمت مشاهدة المحاضرة ✓" else "تحديد خطوة المشاهدة كمكتملة")
                        }
                    }
                }
            }
        }
    }
}
