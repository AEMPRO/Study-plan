package com.example.ui.screens

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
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
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.outlined.BookmarkAdded
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PictureInPictureAlt
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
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
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
import kotlin.math.abs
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
        Regex("""/embed/([A-Za-z0-9_-]{11})"""),
        Regex("""/shorts/([A-Za-z0-9_-]{11})"""),
        Regex("""/live/([A-Za-z0-9_-]{11})""")
    )
    for (p in patterns) {
        val m = p.find(clean)
        if (m != null) return m.groupValues[1]
    }
    return null
}

private fun extractYouTubeStartSec(url: String): Int {
    val m = Regex("""[?&](?:t|start)=(\d+)""").find(url)
    return m?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceAtLeast(0) ?: 0
}

private fun Context.findHostActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

private fun buildYouTubePlayerHtml(videoId: String, startSec: Int): String = """
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8"/>
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"/>
<meta name="referrer" content="strict-origin-when-cross-origin"/>
<style>
  html, body { margin:0; padding:0; width:100%; height:100%; background:#000; overflow:hidden; }
  #player { width:100%; height:100%; border:0; }
</style>
</head>
<body>
<div id="player"></div>
<script>
  var ytPlayer = null;
  var tag = document.createElement('script');
  tag.src = 'https://www.youtube.com/iframe_api';
  var firstScriptTag = document.getElementsByTagName('script')[0];
  firstScriptTag.parentNode.insertBefore(tag, firstScriptTag);

  function onYouTubeIframeAPIReady() {
    ytPlayer = new YT.Player('player', {
      videoId: '$videoId',
      host: 'https://www.youtube-nocookie.com',
      playerVars: {
        autoplay: 0,
        controls: 1,
        playsinline: 1,
        rel: 0,
        modestbranding: 1,
        enablejsapi: 1,
        start: $startSec,
        origin: 'https://www.youtube-nocookie.com'
      },
      events: {
        onReady: function(e) {
          try {
            var d = Math.floor(e.target.getDuration() || 0);
            if (window.AndroidPlayerBridge) window.AndroidPlayerBridge.onReady(d);
          } catch (err) {}
        },
        onStateChange: function(e) {
          try {
            if (window.AndroidPlayerBridge) window.AndroidPlayerBridge.onStateChange(e.data);
          } catch (err) {}
        },
        onError: function(e) {
          try {
            if (window.AndroidPlayerBridge) window.AndroidPlayerBridge.onError(e.data);
          } catch (err) {}
        }
      }
    });
  }

  setInterval(function() {
    if (ytPlayer && typeof ytPlayer.getCurrentTime === 'function') {
      try {
        var t = Math.floor(ytPlayer.getCurrentTime() || 0);
        var d = Math.floor(ytPlayer.getDuration() || 0);
        var s = (typeof ytPlayer.getPlayerState === 'function') ? ytPlayer.getPlayerState() : -1;
        if (window.AndroidPlayerBridge) window.AndroidPlayerBridge.onTimeUpdate(t, d, s);
      } catch (err) {}
    }
  }, 1000);
</script>
</body>
</html>
""".trimIndent()

private class YouTubeJsBridge(
    private val onReadyCb: (Int) -> Unit,
    private val onStateCb: (Int) -> Unit,
    private val onTimeCb: (Int, Int, Int) -> Unit,
    private val onErrorCb: (Int) -> Unit
) {
    @JavascriptInterface
    fun onReady(durationSec: Int) = onReadyCb(durationSec)

    @JavascriptInterface
    fun onStateChange(state: Int) = onStateCb(state)

    @JavascriptInterface
    fun onTimeUpdate(sec: Int, durationSec: Int, state: Int) = onTimeCb(sec, durationSec, state)

    @JavascriptInterface
    fun onError(code: Int) = onErrorCb(code)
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
    onMarkVideoDone: () -> Unit,
    onSaveLink: (String) -> Unit = {}
) {
    val p = PlannerTheme.palette
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var activeLocalUri by remember(lecture.id, lecture.localVideoUri) {
        mutableStateOf(lecture.localVideoUri.ifBlank { null })
    }
    var showYouTubeEmbed by remember(lecture.id) { mutableStateOf(false) }
    var selectedYtUrl by remember(lecture.id) { mutableStateOf(lecture.link) }
    var showLinkEditor by remember { mutableStateOf(false) }
    var linkDraft by remember(lecture.id, lecture.link) { mutableStateOf(lecture.link) }
    var ytWebViewRef by remember { mutableStateOf<WebView?>(null) }
    var ytIsPlaying by remember { mutableStateOf(false) }
    var ytEmbedError by remember { mutableStateOf<Int?>(null) }
    var ytCustomView by remember { mutableStateOf<View?>(null) }
    var ytCustomViewCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }

    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showSettingsMenu by remember { mutableStateOf(false) }
    var controlsVisible by remember { mutableStateOf(true) }

    // Pinch-to-zoom & pan state
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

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
        controlsVisible = show || showSettingsMenu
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
        if (showYouTubeEmbed) {
            ytWebViewRef?.evaluateJavascript(
                "try{if(ytPlayer&&ytPlayer.seekTo)ytPlayer.seekTo($safeTarget,true);}catch(e){}",
                null
            )
        } else {
            videoViewRef?.seekTo(safeTarget * 1000)
        }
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

    val togglePlayPause: (Boolean) -> Unit = { silent ->
        val vv = videoViewRef
        if (vv != null) {
            if (vv.isPlaying) {
                vv.pause()
                isPlaying = false
                hideControlsJob?.cancel()
                controlsVisible = !silent
                onSaveProgress(currentSec, sessionWatchedSecs)
            } else {
                vv.start()
                isPlaying = true
                applySpeed(mediaPlayerRef, playbackSpeed)
                if (silent) {
                    hideControlsJob?.cancel()
                    controlsVisible = false
                } else {
                    scheduleAutoHide(true, 1500L)
                }
            }
            if (!silent) SoundEffects.playTap()
        }
    }

    val stopHereAndExit: () -> Unit = {
        runCatching { videoViewRef?.pause() }
        runCatching {
            ytWebViewRef?.evaluateJavascript(
                "try{if(ytPlayer&&ytPlayer.pauseVideo)ytPlayer.pauseVideo();}catch(e){}",
                null
            )
        }
        runCatching { ytCustomViewCallback?.onCustomViewHidden() }
        ytCustomView = null
        ytCustomViewCallback = null
        isPlaying = false
        ytIsPlaying = false
        isFullscreen = false
        showSettingsMenu = false
        onSaveProgress(currentSec, sessionWatchedSecs)
        SoundEffects.playSave()
        onDismiss()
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

    // Sync overlay visibility only when settings popover opens (do NOT force bars open when paused!)
    LaunchedEffect(showSettingsMenu) {
        if (showSettingsMenu) {
            hideControlsJob?.cancel()
            controlsVisible = true
        } else if (isPlaying) {
            scheduleAutoHide(true, 1500L)
        }
    }

    // High-frequency position tracker (local video) & autosave every 3s
    LaunchedEffect(activeLocalUri, showYouTubeEmbed) {
        var tickMs = 0L
        while (activeLocalUri != null && !showYouTubeEmbed) {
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

    // Watch-time tracker while YouTube iframe is playing
    LaunchedEffect(showYouTubeEmbed, ytIsPlaying) {
        var tick = 0
        while (showYouTubeEmbed && ytIsPlaying) {
            delay(1000L)
            sessionWatchedSecs++
            tick++
            if (tick % 3 == 0) {
                onSaveProgress(currentSec, sessionWatchedSecs)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            hideControlsJob?.cancel()
            singleTapJob?.cancel()
            seekFlashJob?.cancel()
            seekAccumJob?.cancel()
            runCatching {
                ytCustomViewCallback?.onCustomViewHidden()
                ytWebViewRef?.onPause()
                ytWebViewRef?.stopLoading()
                ytWebViewRef?.destroy()
            }
            onSaveProgress(currentSec, sessionWatchedSecs)
        }
    }

    val allYtLinks = remember(lecture, selectedYtUrl) {
        buildList {
            if (lecture.link.isNotBlank()) add(lecture.link)
            addAll(lecture.extraLinks.filter { it.isNotBlank() })
            if (selectedYtUrl.isNotBlank() && none { it == selectedYtUrl }) add(0, selectedYtUrl)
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
            stopHereAndExit()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val dialogView = LocalView.current
        val effectiveFullscreen = isFullscreen || ytCustomView != null

        // Truly hide system status bar + navigation bar in fullscreen (both Dialog window & host Activity window)
        DisposableEffect(effectiveFullscreen, dialogView) {
            val dialogWindow = (dialogView.parent as? DialogWindowProvider)?.window
            val activityWindow = context.findHostActivity()?.window
            val windows = listOfNotNull(dialogWindow, activityWindow).distinct()
            if (effectiveFullscreen) {
                windows.forEach { w ->
                    WindowCompat.setDecorFitsSystemWindows(w, false)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        w.attributes = w.attributes.apply {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                    }
                    @Suppress("DEPRECATION")
                    w.addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
                    WindowCompat.getInsetsController(w, w.decorView).apply {
                        systemBarsBehavior =
                            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        hide(WindowInsetsCompat.Type.systemBars())
                    }
                }
            } else {
                windows.forEach { w ->
                    @Suppress("DEPRECATION")
                    w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
                    WindowCompat.getInsetsController(w, w.decorView).show(
                        WindowInsetsCompat.Type.systemBars()
                    )
                }
            }
            onDispose {
                windows.forEach { w ->
                    @Suppress("DEPRECATION")
                    w.clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN)
                    WindowCompat.getInsetsController(w, w.decorView).show(
                        WindowInsetsCompat.Type.systemBars()
                    )
                }
            }
        }
        val stageBg = Color(0xFF020617) // slate-950 cinema ground
        val emeraldGlassBorder = p.primary.copy(alpha = 0.42f)

        Surface(
            modifier = if (effectiveFullscreen) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .fillMaxWidth(0.96f)
                    .heightIn(max = 760.dp)
            },
            shape = RoundedCornerShape(if (effectiveFullscreen) 0.dp else 18.dp),
            color = if (effectiveFullscreen) Color.Black else p.surface,
            border = if (effectiveFullscreen) null else BorderStroke(1.dp, p.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (effectiveFullscreen) Modifier.fillMaxHeight() else Modifier.verticalScroll(rememberScrollState()))
            ) {
                // Header (hidden only in fullscreen cinema mode)
                if (!effectiveFullscreen) {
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(999.dp))
                                    .clickable { stopHereAndExit() }
                                    .testTag("vp_stop_here_header_button"),
                                shape = RoundedCornerShape(999.dp),
                                color = p.primarySoft,
                                border = BorderStroke(1.dp, p.primary.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.BookmarkAdded,
                                        contentDescription = "التوقف هنا",
                                        tint = p.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "التوقف هنا",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = p.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                            IconButton(
                                onClick = {
                                    SoundEffects.playTap()
                                    stopHereAndExit()
                                },
                                modifier = Modifier.testTag("close_video_modal_button")
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل", tint = p.onSurface)
                            }
                        }
                    }

                    HorizontalDivider(color = p.border)
                }

                Column(
                    modifier = if (effectiveFullscreen) {
                        Modifier.fillMaxSize()
                    } else {
                        Modifier.padding(14.dp)
                    },
                    verticalArrangement = Arrangement.spacedBy(if (effectiveFullscreen) 0.dp else 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Action Source Row (hidden in fullscreen)
                    if (!effectiveFullscreen) {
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
                                            ytEmbedError = null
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
                                IconButton(
                                    onClick = {
                                        showLinkEditor = !showLinkEditor
                                        SoundEffects.playTap()
                                    },
                                    modifier = Modifier.testTag("vp_edit_yt_link_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Link,
                                        contentDescription = "إضافة أو تعديل رابط يوتيوب",
                                        tint = if (showLinkEditor) p.primary else p.onSurfaceMuted
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = showLinkEditor) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = p.surfaceAlt,
                                border = BorderStroke(1.dp, p.border)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = linkDraft,
                                        onValueChange = { linkDraft = it },
                                        label = { Text("رابط فيديو YouTube") },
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
                                            val clean = linkDraft.trim()
                                            selectedYtUrl = clean
                                            onSaveLink(clean)
                                            showLinkEditor = false
                                            if (clean.isNotBlank()) {
                                                showYouTubeEmbed = true
                                                ytEmbedError = null
                                                isPlaying = false
                                                videoViewRef?.pause()
                                            }
                                            SoundEffects.playSave()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = p.primary,
                                            contentColor = p.onPrimary
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                                    ) {
                                        Text("تشغيل")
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
                                            ytEmbedError = null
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
                            val initialStartSec = remember(selectedYtUrl, lecture.id) {
                                if (currentSec > 0) currentSec else extractYouTubeStartSec(selectedYtUrl)
                            }
                            val ytHtml = remember(ytId, initialStartSec) {
                                ytId?.let { buildYouTubePlayerHtml(it, initialStartSec) }
                            }
                            val ytHostBase = "https://www.youtube-nocookie.com"
                            val ytKey = "${ytId ?: selectedYtUrl}"

                            Surface(
                                shape = RoundedCornerShape(if (ytCustomView != null) 0.dp else 14.dp),
                                color = Color.Black,
                                border = if (ytCustomView != null) null else BorderStroke(1.dp, p.border),
                                modifier = if (ytCustomView != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = if (ytCustomView != null) Modifier.fillMaxSize() else Modifier.fillMaxWidth()) {
                                    Box(
                                        modifier = if (ytCustomView != null) {
                                            Modifier.fillMaxSize().background(Color.Black)
                                        } else {
                                            Modifier.fillMaxWidth().aspectRatio(16f / 9f).background(Color.Black)
                                        }
                                    ) {
                                        AndroidView(
                                            factory = { ctx ->
                                                val container = FrameLayout(ctx).apply {
                                                    layoutParams = ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT
                                                    )
                                                }
                                                val wv = WebView(ctx).apply {
                                                    layoutParams = ViewGroup.LayoutParams(
                                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                                        ViewGroup.LayoutParams.MATCH_PARENT
                                                    )
                                                    setBackgroundColor(android.graphics.Color.BLACK)
                                                    settings.javaScriptEnabled = true
                                                    settings.domStorageEnabled = true
                                                    settings.mediaPlaybackRequiresUserGesture = false
                                                    settings.loadWithOverviewMode = true
                                                    settings.useWideViewPort = true
                                                    settings.cacheMode = WebSettings.LOAD_DEFAULT
                                                    settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                                    settings.userAgentString =
                                                        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                                                    addJavascriptInterface(
                                                        YouTubeJsBridge(
                                                            onReadyCb = { dur ->
                                                                post {
                                                                    if (dur > 0) durationSec = dur
                                                                    ytEmbedError = null
                                                                }
                                                            },
                                                            onStateCb = { st ->
                                                                post {
                                                                    ytIsPlaying = (st == 1)
                                                                    if (st == 2) onSaveProgress(currentSec, sessionWatchedSecs)
                                                                }
                                                            },
                                                            onTimeCb = { sec, dur, st ->
                                                                post {
                                                                    if (sec >= 0) {
                                                                        currentSec = sec
                                                                        currentPosMs = sec * 1000L
                                                                    }
                                                                    if (dur > 0) durationSec = dur
                                                                    ytIsPlaying = (st == 1)
                                                                }
                                                            },
                                                            onErrorCb = { code ->
                                                                post {
                                                                    ytEmbedError = code
                                                                    ytIsPlaying = false
                                                                }
                                                            }
                                                        ),
                                                        "AndroidPlayerBridge"
                                                    )
                                                    webChromeClient = object : WebChromeClient() {
                                                        override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                                            if (view == null) return
                                                            ytCustomView = view
                                                            ytCustomViewCallback = callback
                                                            container.addView(
                                                                view,
                                                                FrameLayout.LayoutParams(
                                                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                                                    ViewGroup.LayoutParams.MATCH_PARENT
                                                                )
                                                            )
                                                        }

                                                        override fun onHideCustomView() {
                                                            ytCustomView?.let { container.removeView(it) }
                                                            ytCustomView = null
                                                            ytCustomViewCallback?.onCustomViewHidden()
                                                            ytCustomViewCallback = null
                                                        }
                                                    }
                                                    webViewClient = object : WebViewClient() {
                                                        override fun shouldOverrideUrlLoading(
                                                            view: WebView?,
                                                            request: WebResourceRequest?
                                                        ): Boolean {
                                                            val u = request?.url?.toString() ?: return false
                                                            return if (u.startsWith("https://www.youtube") ||
                                                                u.startsWith("https://m.youtube") ||
                                                                u.startsWith("https://accounts.google") ||
                                                                u.startsWith("https://www.google")
                                                            ) {
                                                                false
                                                            } else {
                                                                runCatching {
                                                                    AppIconManager.suppressNextBackgroundSync()
                                                                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u)))
                                                                }
                                                                true
                                                            }
                                                        }
                                                    }
                                                    tag = ytKey
                                                    if (ytHtml != null) {
                                                        loadDataWithBaseURL(ytHostBase, ytHtml, "text/html", "UTF-8", null)
                                                    } else {
                                                        loadUrl(selectedYtUrl)
                                                    }
                                                }
                                                ytWebViewRef = wv
                                                container.addView(wv)
                                                container
                                            },
                                            update = { container ->
                                                val wv = container.getChildAt(0) as? WebView ?: return@AndroidView
                                                ytWebViewRef = wv
                                                if (wv.tag != ytKey) {
                                                    wv.tag = ytKey
                                                    ytEmbedError = null
                                                    if (ytHtml != null) {
                                                        wv.loadDataWithBaseURL(ytHostBase, ytHtml, "text/html", "UTF-8", null)
                                                    } else {
                                                        wv.loadUrl(selectedYtUrl)
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxSize()
                                        )

                                        if (ytCustomView != null) {
                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(12.dp)
                                                    .minimumInteractiveComponentSize()
                                                    .clip(RoundedCornerShape(999.dp))
                                                    .clickable { stopHereAndExit() },
                                                shape = RoundedCornerShape(999.dp),
                                                color = stageBg.copy(alpha = 0.85f),
                                                border = BorderStroke(1.dp, emeraldGlassBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(Icons.Outlined.BookmarkAdded, contentDescription = "التوقف هنا", tint = p.primary, modifier = Modifier.size(16.dp))
                                                    Text("التوقف هنا", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold))
                                                }
                                            }
                                        }
                                    }

                                    if (ytCustomView == null) {
                                        // Compact YouTube status + fallback actions bar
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
                                                text = when (ytEmbedError) {
                                                    101, 150, 153 -> "صاحب الفيديو منع التضمين (خطأ $ytEmbedError) — افتحه في يوتيوب:"
                                                    null -> if (ytIsPlaying) "جاري التشغيل وحساب وقت المذاكرة ✓" else "مشغل YouTube المدمج داخل التطبيق"
                                                    else -> "مشكلة في التشغيل ($ytEmbedError) — جرّب فتحه بالخارج:"
                                                },
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    color = if (ytEmbedError != null) Color(0xFFFCA5A5) else p.onSurfaceMuted
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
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
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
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
                        }

                        activeLocalUri != null -> {
                            // ===== Focus Studio Cinema Stage =====
                            val overlayAlpha by animateFloatAsState(
                                targetValue = if (controlsVisible || showSettingsMenu) 1f else 0f,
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

                            // Force LTR on the entire Cinema Stage so LEFT/RIGHT seek indicators and Settings popover ALWAYS match physical sides!
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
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
                                        .clipToBounds()
                                        .background(Color.Black)
                                        .pointerInput(seekStepSec, isPlaying, durationSec, showSettingsMenu, playbackSpeed, zoomScale) {
                                            awaitEachGesture {
                                                val down = awaitFirstDown(requireUnconsumed = false)
                                                val w = size.width.coerceAtLeast(1)
                                                val h = size.height.coerceAtLeast(1)
                                                val rx = down.position.x / w.toFloat()
                                                val zone = when {
                                                    rx < 0.35f -> TapZone.LEFT
                                                    rx > 0.65f -> TapZone.RIGHT
                                                    else -> TapZone.CENTER
                                                }

                                                // Long-press 400ms => temporary 2x boost (only when single pointer and not moving)
                                                var gestureCancelledByMove = false
                                                var multiTouchUsed = false
                                                val holdJob = scope.launch {
                                                    delay(400L)
                                                    if (!gestureCancelledByMove && !multiTouchUsed) {
                                                        isSpeedHolding = true
                                                        priorSpeed = playbackSpeed
                                                        applySpeed(mediaPlayerRef, 2.0f)
                                                        SoundEffects.playSpeedChange(2.0)
                                                    }
                                                }

                                                val slop = viewConfiguration.touchSlop
                                                var totalDrag = 0f

                                                while (true) {
                                                    val event = awaitPointerEvent()
                                                    val pressed = event.changes.filter { it.pressed }
                                                    if (pressed.isEmpty()) break

                                                    if (pressed.size >= 2) {
                                                        multiTouchUsed = true
                                                        holdJob.cancel()
                                                        val zoomChange = event.calculateZoom()
                                                        val panChange = event.calculatePan()
                                                        if (zoomChange != 1f || panChange != Offset.Zero) {
                                                            val nextScale = (zoomScale * zoomChange).coerceIn(1f, 3f)
                                                            zoomScale = nextScale
                                                            if (nextScale <= 1.01f) {
                                                                panOffset = Offset.Zero
                                                            } else {
                                                                val maxX = (w * (nextScale - 1f)) / 2f
                                                                val maxY = (h * (nextScale - 1f)) / 2f
                                                                panOffset = Offset(
                                                                    x = (panOffset.x + panChange.x).coerceIn(-maxX, maxX),
                                                                    y = (panOffset.y + panChange.y).coerceIn(-maxY, maxY)
                                                                )
                                                            }
                                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                                        }
                                                    } else if (!multiTouchUsed) {
                                                        val ch = pressed.first()
                                                        val d = ch.position - ch.previousPosition
                                                        totalDrag += abs(d.x) + abs(d.y)
                                                        if (totalDrag > slop) {
                                                            gestureCancelledByMove = true
                                                            holdJob.cancel()
                                                            if (zoomScale > 1.01f) {
                                                                val maxX = (w * (zoomScale - 1f)) / 2f
                                                                val maxY = (h * (zoomScale - 1f)) / 2f
                                                                panOffset = Offset(
                                                                    x = (panOffset.x + d.x).coerceIn(-maxX, maxX),
                                                                    y = (panOffset.y + d.y).coerceIn(-maxY, maxY)
                                                                )
                                                                ch.consume()
                                                            }
                                                        }
                                                    }
                                                }
                                                holdJob.cancel()

                                                if (isSpeedHolding) {
                                                    isSpeedHolding = false
                                                    applySpeed(mediaPlayerRef, priorSpeed)
                                                    return@awaitEachGesture
                                                }
                                                if (multiTouchUsed || gestureCancelledByMove) return@awaitEachGesture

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
                                                        // Silent center double-tap: pause/resume WITHOUT showing bars or center icon!
                                                        TapZone.CENTER -> togglePlayPause(true)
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
                                                            // Paused video: tapping anywhere else toggles clean video frame!
                                                            controlsVisible = !controlsVisible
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
                                    // Native VideoView layer (with pinch-to-zoom & pan transform)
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
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .graphicsLayer {
                                                scaleX = zoomScale
                                                scaleY = zoomScale
                                                translationX = panOffset.x
                                                translationY = panOffset.y
                                            }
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
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Surface(
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .clip(RoundedCornerShape(999.dp))
                                                        .clickable { stopHereAndExit() }
                                                        .testTag("vp_stop_here_overlay_button"),
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = p.primary.copy(alpha = 0.92f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.BookmarkAdded,
                                                            contentDescription = "التوقف هنا",
                                                            tint = p.onPrimary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = "التوقف هنا",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                color = p.onPrimary,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 10.5.sp
                                                            )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Floating Zoom Reset Pill (shown when zoomed in)
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = zoomScale > 1.03f,
                                    enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
                                    exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 12.dp, top = if (overlayAlpha > 0.2f) 52.dp else 12.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(999.dp))
                                            .clickable {
                                                zoomScale = 1f
                                                panOffset = Offset.Zero
                                                SoundEffects.playTap()
                                            },
                                        shape = RoundedCornerShape(999.dp),
                                        color = stageBg.copy(alpha = 0.86f),
                                        border = BorderStroke(1.dp, emeraldGlassBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "${((zoomScale * 10).roundToInt() / 10f)}x",
                                                style = MonoBadgeStyle.copy(color = p.primary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            )
                                            Icon(Icons.Rounded.Close, contentDescription = "إعادة التكبير", tint = Color.White, modifier = Modifier.size(13.dp))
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
                                            .clickable { togglePlayPause(false) },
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

                                // Full-stage outside-tap scrim to dismiss Settings popover on any tap outside it
                                if (showSettingsMenu) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) { showSettingsMenu = false }
                                    )
                                }

                                // Floating Glass Settings Popover (aligned to physical RIGHT — exact same side as Settings button!)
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
                                                .heightIn(max = if (isFullscreen) 340.dp else 210.dp)
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) { /* Consume taps inside popover so it stays open */ }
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

                                                HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                                                // 5. Zoom In / Out controls
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text("5. تكبير / تصغير الصورة", style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.85f), fontSize = 10.5.sp))
                                                    Text(
                                                        text = "${(zoomScale * 100).roundToInt()}%",
                                                        style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Surface(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                val next = (zoomScale - 0.25f).coerceAtLeast(1f)
                                                                zoomScale = next
                                                                if (next <= 1.01f) panOffset = Offset.Zero
                                                                SoundEffects.playTap()
                                                            },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = Color.White.copy(alpha = 0.12f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.Center,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(Icons.Outlined.ZoomOut, contentDescription = "تصغير", tint = Color.White, modifier = Modifier.size(16.dp))
                                                        }
                                                    }
                                                    Surface(
                                                        modifier = Modifier
                                                            .weight(1.2f)
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                zoomScale = 1f
                                                                panOffset = Offset.Zero
                                                                SoundEffects.playTap()
                                                            },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = if (zoomScale > 1.02f) p.primary.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.08f)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.padding(vertical = 6.dp),
                                                            contentAlignment = Alignment.Center
                                                        ) {
                                                            Text("إعادة", style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontSize = 10.sp))
                                                        }
                                                    }
                                                    Surface(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable {
                                                                zoomScale = (zoomScale + 0.25f).coerceAtMost(3f)
                                                                SoundEffects.playTap()
                                                            },
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = Color.White.copy(alpha = 0.12f)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(vertical = 6.dp),
                                                            horizontalArrangement = Arrangement.Center,
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            Icon(Icons.Outlined.ZoomIn, contentDescription = "تكبير", tint = Color.White, modifier = Modifier.size(16.dp))
                                                        }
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
                                                        onClick = { togglePlayPause(false) },
                                                        modifier = Modifier.minimumInteractiveComponentSize().size(34.dp)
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
                                                        modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                                                    ) {
                                                        Icon(Icons.Rounded.Replay10, contentDescription = "ترجيع", tint = Color.White, modifier = Modifier.size(19.dp))
                                                    }
                                                    IconButton(
                                                        onClick = {
                                                            seekToSec(currentSec + seekStepSec)
                                                            triggerSeekFeedback(seekStepSec, TapZone.RIGHT)
                                                            scheduleAutoHide(true, 1500L)
                                                        },
                                                        modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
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
                                                        modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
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
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .clickable {
                                                                showSettingsMenu = !showSettingsMenu
                                                                SoundEffects.playTap()
                                                            }
                                                            .testTag("vp_settings_button"),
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
                                                        modifier = Modifier.minimumInteractiveComponentSize().size(32.dp).testTag("vp_fullscreen_button")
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
                    if (!effectiveFullscreen) {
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
