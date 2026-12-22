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
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.FullscreenExit
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.Lecture
import com.example.data.LectureSplit
import com.example.data.VideoSpeed
import com.example.ui.components.StudioExpandSection
import com.example.ui.components.StudioPillChip
import com.example.ui.theme.AppIconManager
import com.example.ui.theme.MonoBadgeStyle
import com.example.ui.theme.PlannerTheme
import kotlinx.coroutines.delay
import java.util.UUID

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

    var activeLocalUri by remember(lecture.id, lecture.localVideoUri) {
        mutableStateOf(lecture.localVideoUri.ifBlank { null })
    }
    var showYouTubeEmbed by remember(lecture.id) {
        mutableStateOf(false)
    }
    var selectedYtUrl by remember(lecture.id) {
        mutableStateOf(lecture.link)
    }

    var isPlaying by remember { mutableStateOf(false) }
    var isMuted by remember { mutableStateOf(false) }
    var isFullscreen by remember { mutableStateOf(false) }
    var showPlayerSettings by remember { mutableStateOf(false) }
    var playbackSpeed by remember { mutableFloatStateOf(defaultSpeed.toFloat().coerceIn(0.75f, 2.0f)) }
    var seekStepSec by remember { mutableIntStateOf(10) }

    var currentSec by remember(lecture.id) { mutableIntStateOf(lecture.videoLastSec) }
    var durationSec by remember { mutableIntStateOf(0) }
    var sessionWatchedSecs by remember(lecture.id) { mutableIntStateOf(lecture.watchedSecs) }

    var splits by remember(lecture.id, lecture.splits) { mutableStateOf(lecture.splits) }
    var newSplitLabel by remember { mutableStateOf("") }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var playerError by remember { mutableStateOf<String?>(null) }

    val applySpeed: (MediaPlayer?, Float) -> Unit = { mp, spd ->
        if (mp != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                mp.playbackParams = mp.playbackParams.setSpeed(spd)
            }
        }
    }

    val applyMute: (MediaPlayer?, Boolean) -> Unit = { mp, mute ->
        runCatching {
            val v = if (mute) 0f else 1f
            mp?.setVolume(v, v)
        }
    }

    // Zero-permission SAF video picker (Play Policy compliant!)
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
        }
    }

    // Track current playback position & autosave every 3 seconds
    LaunchedEffect(activeLocalUri, isPlaying) {
        var tick = 0
        while (activeLocalUri != null) {
            delay(1000L)
            val vv = videoViewRef
            if (vv != null && vv.isPlaying) {
                isPlaying = true
                currentSec = (vv.currentPosition / 1000).coerceAtLeast(0)
                if (vv.duration > 0) durationSec = vv.duration / 1000
                sessionWatchedSecs++
                tick++
                if (tick % 3 == 0) {
                    onSaveProgress(currentSec, sessionWatchedSecs)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            onSaveProgress(currentSec, sessionWatchedSecs)
        }
    }

    val allYtLinks = remember(lecture) {
        buildList {
            if (lecture.link.isNotBlank()) add(lecture.link)
            addAll(lecture.extraLinks.filter { it.isNotBlank() })
        }
    }

    val seekToSec: (Int) -> Unit = { target ->
        val safeTarget = target.coerceIn(0, if (durationSec > 0) durationSec else target.coerceAtLeast(0))
        currentSec = safeTarget
        videoViewRef?.seekTo(safeTarget * 1000)
        onSaveProgress(safeTarget, sessionWatchedSecs)
    }

    Dialog(
        onDismissRequest = {
            onSaveProgress(currentSec, sessionWatchedSecs)
            onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (isFullscreen) 1f else 0.96f)
                .then(if (isFullscreen) Modifier.fillMaxSize() else Modifier),
            shape = RoundedCornerShape(if (isFullscreen) 0.dp else 20.dp),
            color = p.surface,
            border = if (isFullscreen) null else BorderStroke(1.dp, p.border)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                // Header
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
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (currentSec > 0) {
                                "آخر توقف عند ${formatClockSec(currentSec)} • شاهدت ${sessionWatchedSecs / 60} د"
                            } else {
                                "اختر فيديو من جهازك أو شغّل رابط اليوتيوب داخل التطبيق"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted)
                        )
                    }
                    IconButton(
                        onClick = {
                            onSaveProgress(currentSec, sessionWatchedSecs)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("close_video_modal_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "إغلاق المشغل", tint = p.onSurface)
                    }
                }

                HorizontalDivider(color = p.border)

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Action Source Row: Local Video Picker + YouTube Embed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                AppIconManager.suppressNextBackgroundSync()
                                videoPicker.launch(arrayOf("video/*"))
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.primary,
                                contentColor = p.onPrimary
                            ),
                            shape = RoundedCornerShape(p.buttonRadius),
                            modifier = Modifier.weight(1f).testTag("vp_pick_local_button")
                        ) {
                            Icon(Icons.Outlined.VideoFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (activeLocalUri != null) "تغيير الفيديو" else "فيديو من الجهاز",
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (allYtLinks.isNotEmpty()) {
                            OutlinedButton(
                                onClick = {
                                    showYouTubeEmbed = true
                                    isPlaying = false
                                    videoViewRef?.pause()
                                },
                                border = BorderStroke(1.dp, p.secondary),
                                shape = RoundedCornerShape(p.buttonRadius),
                                modifier = Modifier.weight(1f).testTag("vp_play_yt_button")
                            ) {
                                Icon(Icons.Outlined.SmartDisplay, contentDescription = null, tint = p.secondary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("يوتيوب هنا", color = p.secondary, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    // Extra YouTube links strip
                    if (allYtLinks.size > 1) {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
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

                    if (activeLocalUri != null && !showYouTubeEmbed) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(p.primarySoft)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "مرتبط بملفك المحفوظ على الجهاز ✓",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = p.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    // Video Display Area
                    when {
                        showYouTubeEmbed && selectedYtUrl.isNotBlank() -> {
                            val ytId = extractYouTubeId(selectedYtUrl)
                            val embedUrl = if (ytId != null) {
                                "https://www.youtube.com/embed/$ytId?rel=0&modestbranding=1&playsinline=1"
                            } else {
                                selectedYtUrl
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(14.dp))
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
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            AppIconManager.suppressNextBackgroundSync()
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(selectedYtUrl)))
                                        }
                                    },
                                    border = BorderStroke(1.dp, p.border),
                                    shape = RoundedCornerShape(p.buttonRadius),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("فتح في تطبيق YouTube الخارجي", color = p.onSurface)
                                }
                            }
                        }

                        activeLocalUri != null -> {
                            // Custom Studio Local Video Player
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.Black),
                                    contentAlignment = Alignment.Center
                                ) {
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
                                                }
                                                setOnCompletionListener {
                                                    isPlaying = false
                                                    onSaveProgress(durationSec, sessionWatchedSecs)
                                                }
                                                setOnErrorListener { _, _, _ ->
                                                    playerError = "تعذّر تشغيل الفيديو المحفوظ. اضغط (تغيير الفيديو) لإعادة ربطه."
                                                    isPlaying = false
                                                    true
                                                }
                                                setVideoURI(Uri.parse(activeLocalUri))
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
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                    }

                                    // Bottom gradient mini bar
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomCenter)
                                            .fillMaxWidth()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color(0xBB000000))
                                                )
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${formatClockSec(currentSec)} / ${formatClockSec(durationSec)}",
                                                    style = MonoBadgeStyle.copy(color = Color.White, fontSize = 11.sp)
                                                )
                                                Text(
                                                    text = "${playbackSpeed}x",
                                                    style = MonoBadgeStyle.copy(color = p.primary, fontSize = 11.sp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // Seek bar
                                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                    Slider(
                                        value = currentSec.toFloat().coerceIn(0f, durationSec.coerceAtLeast(1).toFloat()),
                                        onValueChange = { currentSec = it.toInt() },
                                        onValueChangeFinished = { seekToSec(currentSec) },
                                        valueRange = 0f..durationSec.coerceAtLeast(1).toFloat(),
                                        colors = SliderDefaults.colors(
                                            thumbColor = p.primary,
                                            activeTrackColor = p.primary,
                                            inactiveTrackColor = p.surfaceAlt
                                        )
                                    )
                                }

                                // Controls Row: Rewind, Play/Pause, Forward, Mute, Settings, Fullscreen
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(onClick = { seekToSec(currentSec - seekStepSec) }) {
                                        Icon(Icons.Rounded.Replay10, contentDescription = "ترجيع", tint = p.onSurface)
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(50.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                val vv = videoViewRef
                                                if (vv != null) {
                                                    if (vv.isPlaying) {
                                                        vv.pause()
                                                        isPlaying = false
                                                        onSaveProgress(currentSec, sessionWatchedSecs)
                                                    } else {
                                                        vv.start()
                                                        isPlaying = true
                                                    }
                                                }
                                            },
                                        shape = CircleShape,
                                        color = p.primary
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            AnimatedContent(
                                                targetState = isPlaying,
                                                transitionSpec = {
                                                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.65f)) togetherWith
                                                        (fadeOut(tween(110)) + scaleOut(targetScale = 0.65f))
                                                },
                                                label = "vpPlayPause"
                                            ) { playing ->
                                                Icon(
                                                    imageVector = if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    contentDescription = if (playing) "إيقاف مؤقت" else "تشغيل",
                                                    tint = p.onPrimary,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = { seekToSec(currentSec + seekStepSec) }) {
                                        Icon(Icons.Rounded.Forward10, contentDescription = "تقديم", tint = p.onSurface)
                                    }
                                    IconButton(onClick = {
                                        isMuted = !isMuted
                                        applyMute(mediaPlayerRef, isMuted)
                                    }) {
                                        Icon(
                                            imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                            contentDescription = "كتم الصوت",
                                            tint = if (isMuted) p.error else p.onSurface
                                        )
                                    }
                                    IconButton(onClick = { showPlayerSettings = !showPlayerSettings }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Settings,
                                            contentDescription = "إعدادات المشغل",
                                            tint = if (showPlayerSettings) p.primary else p.onSurfaceMuted
                                        )
                                    }
                                    IconButton(onClick = { isFullscreen = !isFullscreen }) {
                                        Icon(
                                            imageVector = if (isFullscreen) Icons.Outlined.FullscreenExit else Icons.Outlined.Fullscreen,
                                            contentDescription = "ملء الشاشة",
                                            tint = p.onSurfaceMuted
                                        )
                                    }
                                }

                                // Player Settings Panel (Speed + Skip Step)
                                StudioExpandSection(visible = showPlayerSettings) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = p.surfaceAlt,
                                        border = BorderStroke(1.dp, p.border)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            var speedDdOpen by remember { mutableStateOf(false) }
                                            val speedLabel = VideoSpeed.entries
                                                .find { kotlin.math.abs(playbackSpeed - it.value.toFloat()) < 0.05f }?.label
                                                ?: "${playbackSpeed}x"
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text("سرعة التشغيل:", style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted))
                                                Box {
                                                    Surface(
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .clip(RoundedCornerShape(999.dp))
                                                            .clickable { speedDdOpen = true },
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = p.surface,
                                                        border = BorderStroke(1.dp, if (speedDdOpen) p.primary else p.border)
                                                    ) {
                                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                            ) {
                                                                Icon(Icons.Outlined.Speed, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                                                Text(speedLabel, style = MonoBadgeStyle.copy(color = p.onSurface, fontWeight = FontWeight.Bold, fontSize = 11.5.sp))
                                                                val vpChevRot by animateFloatAsState(
                                                                    targetValue = if (speedDdOpen) 180f else 0f,
                                                                    animationSpec = tween(220),
                                                                    label = "vpSpeedChev"
                                                                )
                                                                Icon(
                                                                    Icons.Rounded.ExpandMore,
                                                                    contentDescription = null,
                                                                    tint = p.onSurfaceMuted,
                                                                    modifier = Modifier
                                                                        .size(16.dp)
                                                                        .graphicsLayer { rotationZ = vpChevRot }
                                                                )
                                                            }
                                                        }
                                                    }
                                                    DropdownMenu(
                                                        expanded = speedDdOpen,
                                                        onDismissRequest = { speedDdOpen = false },
                                                        shape = RoundedCornerShape(12.dp),
                                                        containerColor = p.surface,
                                                        border = BorderStroke(1.dp, p.border),
                                                        modifier = Modifier.width(128.dp)
                                                    ) {
                                                        VideoSpeed.entries.forEach { sp ->
                                                            val sel = kotlin.math.abs(playbackSpeed - sp.value.toFloat()) < 0.05f
                                                            DropdownMenuItem(
                                                                text = {
                                                                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                                                        Row(
                                                                            modifier = Modifier.fillMaxWidth(),
                                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                                            verticalAlignment = Alignment.CenterVertically
                                                                        ) {
                                                                            Text(
                                                                                text = sp.label,
                                                                                style = MonoBadgeStyle.copy(
                                                                                    color = if (sel) p.primary else p.onSurface,
                                                                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                                                    fontSize = 12.sp
                                                                                )
                                                                            )
                                                                            if (sel) {
                                                                                Icon(Icons.Rounded.Check, contentDescription = null, tint = p.primary, modifier = Modifier.size(16.dp))
                                                                            }
                                                                        }
                                                                    }
                                                                },
                                                                onClick = {
                                                                    playbackSpeed = sp.value.toFloat()
                                                                    applySpeed(mediaPlayerRef, playbackSpeed)
                                                                    speedDdOpen = false
                                                                }
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Text("مقدار التقديم والترجيع: ${seekStepSec} ثانية", style = MaterialTheme.typography.labelSmall.copy(color = p.onSurfaceMuted))
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(5, 10, 15, 30, 45, 60).forEach { sec ->
                                                    StudioPillChip(
                                                        label = "${sec}s",
                                                        selected = seekStepSec == sec,
                                                        onClick = { seekStepSec = sec }
                                                    )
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
                                    modifier = Modifier.fillMaxWidth().padding(22.dp),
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
                                        text = "اختيار الفيديو المحمّل من جهازك يحفظ رابطه فقط بدون نسخ الملف، وعند الرجوع يكمل من آخر ثانية تلقائياً. أو شغّل رابط اليوتيوب هنا مباشرة.",
                                        style = MaterialTheme.typography.bodySmall.copy(color = p.onSurfaceMuted)
                                    )
                                }
                            }
                        }
                    }

                    // Chapter Splits Section
                    HorizontalDivider(color = p.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.ContentCut, contentDescription = null, tint = p.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "التقسيمات والفصول (${splits.size})",
                                style = MaterialTheme.typography.titleSmall.copy(color = p.onSurface)
                            )
                        }
                        Text(
                            text = formatClockSec(currentSec),
                            style = MonoBadgeStyle.copy(color = p.primary)
                        )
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
                            onClick = {
                                val nextSplit = LectureSplit(
                                    id = "sp-${UUID.randomUUID().toString().take(6)}",
                                    label = newSplitLabel.trim().ifBlank { "جزء ${splits.size + 1}" },
                                    startSec = currentSec
                                )
                                val nextList = (splits + nextSplit).sortedBy { it.startSec }
                                splits = nextList
                                newSplitLabel = ""
                                onSaveSplits(nextList)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = p.primarySoft, contentColor = p.primary),
                            shape = RoundedCornerShape(p.buttonRadius),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                        ) {
                            Text("إضافة")
                        }
                    }

                    if (splits.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            splits.forEach { sp ->
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { seekToSec(sp.startSec) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = p.surfaceAlt,
                                    border = BorderStroke(1.dp, p.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(p.primarySoft)
                                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = formatClockSec(sp.startSec),
                                                    style = MonoBadgeStyle.copy(color = p.primary, fontSize = 10.sp)
                                                )
                                            }
                                            Text(
                                                text = sp.label,
                                                style = MaterialTheme.typography.bodySmall.copy(color = p.onSurface),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = {
                                            val next = splits.filterNot { it.id == sp.id }
                                            splits = next
                                            onSaveSplits(next)
                                        }) {
                                            Icon(Icons.Outlined.Delete, contentDescription = "حذف التقسيم", tint = p.onSurfaceMuted, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Mark Video Done button
                    Button(
                        onClick = onMarkVideoDone,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (lecture.videoDone) p.success else p.primary,
                            contentColor = if (lecture.videoDone) Color.White else p.onPrimary
                        ),
                        shape = RoundedCornerShape(p.buttonRadius),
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
