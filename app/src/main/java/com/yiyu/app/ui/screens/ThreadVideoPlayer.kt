package com.yiyu.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil3.compose.AsyncImage
import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.formatVideoMs
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import kotlinx.coroutines.delay

private fun videoCtrlText(sp: Int = 12, lh: Int = 16, weight: FontWeight = FontWeight.Normal, color: Color = Color.White): TextStyle =
    TextStyle(
        color = color,
        fontSize = sp.sp,
        lineHeight = lh.sp,
        fontWeight = weight,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )

@Composable
private fun VideoPlayGlyph(playing: Boolean, color: Color = Color.White, sizeDp: Int = 18) {
    Canvas(modifier = Modifier.size(sizeDp.dp)) {
        val w = size.width
        val h = size.height
        if (playing) {
            val bw = w * 0.24f
            drawRect(color = color, topLeft = Offset(w * 0.22f, h * 0.2f), size = androidx.compose.ui.geometry.Size(bw, h * 0.6f))
            drawRect(color = color, topLeft = Offset(w * 0.54f, h * 0.2f), size = androidx.compose.ui.geometry.Size(bw, h * 0.6f))
        } else {
            val p = Path().apply {
                moveTo(w * 0.28f, h * 0.18f)
                lineTo(w * 0.86f, h * 0.5f)
                lineTo(w * 0.28f, h * 0.82f)
                close()
            }
            drawPath(p, color = color)
        }
    }
}

@Composable
private fun VideoBigPlayTriangle() {
    Canvas(modifier = Modifier.size(26.dp)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.26f, h * 0.16f)
            lineTo(w * 0.86f, h * 0.5f)
            lineTo(w * 0.26f, h * 0.84f)
            close()
        }
        drawPath(p, color = Color.White)
    }
}

@Composable
private fun VideoFullscreenGlyph() {
    Canvas(modifier = Modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val st = Stroke(width = 1.9.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val p = Path().apply {
            moveTo(w * 0.36f, h * 0.16f)
            lineTo(w * 0.16f, h * 0.16f)
            lineTo(w * 0.16f, h * 0.36f)
            moveTo(w * 0.64f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.16f)
            lineTo(w * 0.84f, h * 0.36f)
            moveTo(w * 0.16f, h * 0.64f)
            lineTo(w * 0.16f, h * 0.84f)
            lineTo(w * 0.36f, h * 0.84f)
            moveTo(w * 0.84f, h * 0.64f)
            lineTo(w * 0.84f, h * 0.84f)
            lineTo(w * 0.64f, h * 0.84f)
        }
        drawPath(p, color = Color.White, style = st)
    }
}

@Composable
private fun VideoBackGlyph() {
    Canvas(modifier = Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        val p = Path().apply {
            moveTo(w * 0.58f, h * 0.24f)
            lineTo(w * 0.32f, h * 0.5f)
            lineTo(w * 0.58f, h * 0.76f)
        }
        drawPath(p, color = Color.White, style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun VideoSeekBar(
    posMs: Int,
    durMs: Int,
    onSeek: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .pointerInput(durMs) {
                detectTapGestures { p ->
                    val d = durMs
                    if (d > 0) {
                        val f = (p.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek((f * d).toInt())
                    }
                }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0x4DFFFFFF)),
        )
        val frac = if (durMs > 0) (posMs.toFloat() / durMs.toFloat()).coerceIn(0f, 1f) else 0f
        if (frac > 0f) {
            Box(
                Modifier
                    .fillMaxWidth(frac)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFF04444)),
            )
        }
    }
}

@Composable
fun VideoBlockView(
    video: ContentBlock.Video,
    isPlayingSlot: Boolean,
    onRequestActive: () -> Unit,
    onStopActive: () -> Unit,
    onRefreshSource: (onNewUrl: (String?) -> Unit) -> Unit,
) {
    var started by remember { mutableStateOf(false) }
    var playUrl by remember { mutableStateOf(video.url) }
    var isPlaying by remember { mutableStateOf(false) }
    var playError by remember { mutableStateOf(false) }
    var retrying by remember { mutableStateOf(false) }
    var posMs by remember { mutableIntStateOf(0) }
    var lastInlinePosMs by remember { mutableIntStateOf(0) }
    var durMs by remember { mutableIntStateOf(0) }
    var controlsVisible by remember { mutableStateOf(true) }
    var retryTick by remember { mutableIntStateOf(0) }
    var fullscreenOpen by remember { mutableStateOf(false) }
    var resumeAfterFs by remember { mutableStateOf<Int?>(null) }
    var wantPlay by remember { mutableStateOf(true) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

    val colors = LiquidTheme.colors
    val hostView = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnStopActive by rememberUpdatedState(onStopActive)
    val latestOnRequestActive by rememberUpdatedState(onRequestActive)

    LaunchedEffect(started, playUrl, retryTick, videoViewRef) {
        val vv = videoViewRef ?: return@LaunchedEffect
        if (!started) return@LaunchedEffect
        playError = false
        retrying = false
        wantPlay = true
        runCatching {
            vv.setVideoURI(Uri.parse(playUrl), mapOf("Referer" to "https://bbs.hupu.com/"))
            vv.start()
        }
    }

    LaunchedEffect(isPlaying, started, playError, videoViewRef) {
        val vv = videoViewRef ?: return@LaunchedEffect
        while (isPlaying && started && !playError) {
            runCatching {
                val p = vv.currentPosition.coerceAtLeast(0)
                posMs = p
                lastInlinePosMs = p
                val d = vv.duration
                if (d > 0) durMs = d
            }
            delay(500L)
        }
    }

    LaunchedEffect(controlsVisible, isPlaying) {
        if (controlsVisible && isPlaying) {
            delay(3000L)
            controlsVisible = false
        }
    }

    LaunchedEffect(isPlayingSlot) {
        if (!isPlayingSlot && started) {
            val vv = videoViewRef
            if (isPlaying || vv?.isPlaying == true) {
                runCatching { vv?.pause() }
                isPlaying = false
                wantPlay = false
                controlsVisible = true
            }
        }
    }

    LaunchedEffect(fullscreenOpen) {
        if (!fullscreenOpen) {
            val target = resumeAfterFs
            if (target != null && started && !playError) {
                resumeAfterFs = null
                val vv = videoViewRef
                if (vv != null) {
                    runCatching {
                        vv.seekTo(target)
                        posMs = target
                        lastInlinePosMs = target
                        wantPlay = true
                        vv.start()
                        isPlaying = true
                        controlsVisible = true
                    }
                }
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE, lifecycleOwner) {
        val vv = videoViewRef
        if (isPlaying || vv?.isPlaying == true) {
            runCatching { vv?.pause() }
            isPlaying = false
            wantPlay = false
            controlsVisible = true
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF16181D))
            .onGloballyPositioned { coords ->
                val b = coords.boundsInWindow()
                val screenH = (hostView.rootView?.height ?: hostView.height).toFloat()
                if (screenH > 0f && b.height > 0f) {
                    val vis = minOf(b.bottom, screenH) - maxOf(b.top, 0f)
                    val frac = (vis / b.height).coerceIn(0f, 1f)
                    if (frac < 0.5f && isPlaying) {
                        runCatching { videoViewRef?.pause() }
                        isPlaying = false
                        wantPlay = false
                        controlsVisible = true
                    }
                }
            },
    ) {
        if (!started) {
            if (!video.coverUrl.isNullOrBlank()) {
                AsyncImage(
                    model = video.coverUrl,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(Modifier.fillMaxSize().background(colors.innerFill))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color(0x7A141820))
                    .border(1.dp, Color(0x73FFFFFF), CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) {
                        latestOnRequestActive()
                        started = true
                        playError = false
                        retrying = false
                        wantPlay = true
                    },
                contentAlignment = Alignment.Center,
            ) {
                VideoBigPlayTriangle()
            }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0x8A141820))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                BasicText(
                    text = if (durMs > 0) formatVideoMs(durMs.toLong()) else "视频",
                    style = videoCtrlText(12, 16, FontWeight.Medium),
                    maxLines = 1,
                    softWrap = false,
                )
            }
        } else {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setOnPreparedListener { mp ->
                            durMs = runCatching { mp.duration.coerceAtLeast(0) }.getOrDefault(durMs)
                            val allowPlay = wantPlay && !fullscreenOpen
                            runCatching {
                                if (lastInlinePosMs > 0) {
                                    seekTo(lastInlinePosMs)
                                    posMs = lastInlinePosMs
                                }
                            }
                            isPlaying = allowPlay
                            runCatching {
                                if (allowPlay) start() else pause()
                            }
                        }
                        setOnCompletionListener {
                            isPlaying = false
                            wantPlay = false
                            controlsVisible = true
                            latestOnStopActive()
                        }
                        setOnErrorListener { _, _, _ ->
                            isPlaying = false
                            wantPlay = false
                            playError = true
                            retrying = false
                            controlsVisible = true
                            true
                        }
                        videoViewRef = this
                    }
                },
                update = {},
            )

            if (!playError && !retrying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            val vv = videoViewRef
                            if (!controlsVisible) {
                                controlsVisible = true
                            } else if (vv != null) {
                                val nowPlaying = runCatching { vv.isPlaying }.getOrDefault(isPlaying)
                                if (nowPlaying) {
                                    runCatching { vv.pause() }
                                    isPlaying = false
                                    wantPlay = false
                                    latestOnStopActive()
                                } else {
                                    latestOnRequestActive()
                                    runCatching { vv.start() }
                                    isPlaying = true
                                    wantPlay = true
                                }
                                controlsVisible = true
                            }
                        },
                )
            }

            if (controlsVisible && !playError && !retrying) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(10.dp)
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xA3141820))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .semantics { contentDescription = "播放暂停" }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                val vv = videoViewRef ?: return@clickable
                                val nowPlaying = runCatching { vv.isPlaying }.getOrDefault(isPlaying)
                                if (nowPlaying) {
                                    runCatching { vv.pause() }
                                    isPlaying = false
                                    wantPlay = false
                                    latestOnStopActive()
                                } else {
                                    latestOnRequestActive()
                                    runCatching { vv.start() }
                                    isPlaying = true
                                    wantPlay = true
                                }
                                controlsVisible = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        VideoPlayGlyph(playing = isPlaying)
                    }
                    BasicText(
                        text = formatVideoMs(posMs.toLong()),
                        style = videoCtrlText(12, 16),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Spacer(Modifier.width(8.dp))
                    VideoSeekBar(
                        posMs = posMs,
                        durMs = durMs,
                        onSeek = { target ->
                            runCatching { videoViewRef?.seekTo(target) }
                            posMs = target
                            controlsVisible = true
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicText(
                        text = formatVideoMs(durMs.toLong()),
                        style = videoCtrlText(12, 16),
                        maxLines = 1,
                        softWrap = false,
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .semantics { contentDescription = "全屏播放" }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                val vv = videoViewRef
                                val cur = runCatching { vv?.currentPosition }.getOrNull()
                                if (cur != null && cur > 0) posMs = cur
                                runCatching { vv?.pause() }
                                isPlaying = false
                                wantPlay = false
                                fullscreenOpen = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        VideoFullscreenGlyph()
                    }
                }
            }

            if (playError || retrying) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xB3141820))
                        .clickable(
                            enabled = !retrying,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                        ) {
                            playError = false
                            retrying = true
                            wantPlay = true
                            latestOnRequestActive()
                            onRefreshSource { newUrl ->
                                if (!newUrl.isNullOrBlank()) playUrl = newUrl
                                retryTick++
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xCC1E222B))
                            .border(0.5.dp, Color(0x40FFFFFF), RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        BasicText(
                            text = if (retrying) "正在重试视频…" else "视频加载失败 · 点击重试",
                            style = videoCtrlText(13, 18, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }
    }

    if (fullscreenOpen) {
        FullscreenVideoDialog(
            playUrl = playUrl,
            startPosMs = posMs,
            onClose = { endPos ->
                resumeAfterFs = endPos
                fullscreenOpen = false
            },
        )
    }
}

private tailrec fun Context.findHostActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findHostActivity()
    else -> null
}

@Composable
private fun FullscreenVideoDialog(
    playUrl: String,
    startPosMs: Int,
    onClose: (Int) -> Unit,
) {
    var fsVv by remember { mutableStateOf<VideoView?>(null) }
    var fsPlaying by remember { mutableStateOf(false) }
    var fsPos by remember { mutableIntStateOf(startPosMs) }
    var lastFsPosMs by remember { mutableIntStateOf(startPosMs) }
    var fsDur by remember { mutableIntStateOf(0) }
    var fsControls by remember { mutableStateOf(true) }
    var fsError by remember { mutableStateOf(false) }
    var fsRetryTick by remember { mutableIntStateOf(0) }
    var fsWantPlay by remember { mutableStateOf(true) }
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val activity = remember(context) { context.findHostActivity() }
    val prevOrientation = remember { activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }

    val applyLandscape: () -> Unit = {
        runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE }
    }
    val applyPortrait: () -> Unit = {
        runCatching { activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT }
    }

    val closeNow: () -> Unit = {
        val pos = runCatching { fsVv?.currentPosition }.getOrNull()
        onClose(if (pos != null && pos > 0) pos else lastFsPosMs)
    }

    Dialog(
        onDismissRequest = closeNow,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val dialogView = LocalView.current
        val configuration = LocalConfiguration.current
        DisposableEffect(dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            val controller = window?.let { WindowCompat.getInsetsController(it, window.decorView) }
            controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller?.hide(WindowInsetsCompat.Type.systemBars())
            onDispose {
                runCatching { fsVv?.stopPlayback() }
                runCatching { controller?.show(WindowInsetsCompat.Type.systemBars()) }
                runCatching { activity?.window?.let { WindowCompat.getInsetsController(it, it.decorView).show(WindowInsetsCompat.Type.systemBars()) } }
                runCatching { activity?.requestedOrientation = prevOrientation }
            }
        }

        LaunchedEffect(Unit) {
            applyLandscape()
        }

        LaunchedEffect(configuration, dialogView) {
            val window = (dialogView.parent as? DialogWindowProvider)?.window
            window?.let {
                WindowCompat.getInsetsController(it, it.decorView).hide(WindowInsetsCompat.Type.systemBars())
            }
        }

        LifecycleEventEffect(Lifecycle.Event.ON_PAUSE, lifecycleOwner) {
            runCatching { fsVv?.pause() }
            runCatching { fsVv?.currentPosition?.coerceAtLeast(0)?.let { lastFsPosMs = it } }
            fsWantPlay = false
            fsPlaying = false
            fsControls = true
        }

        LaunchedEffect(fsVv, playUrl, fsRetryTick) {
            val vv = fsVv ?: return@LaunchedEffect
            fsError = false
            fsWantPlay = true
            runCatching {
                vv.setVideoURI(Uri.parse(playUrl), mapOf("Referer" to "https://bbs.hupu.com/"))
                vv.start()
            }
        }

        LaunchedEffect(fsPlaying) {
            while (fsPlaying) {
                runCatching {
                    val vv = fsVv
                    if (vv != null) {
                        val p = vv.currentPosition.coerceAtLeast(0)
                        fsPos = p
                        lastFsPosMs = p
                        val d = vv.duration
                        if (d > 0) fsDur = d
                    }
                }
                delay(500L)
            }
        }

        LaunchedEffect(fsControls, fsPlaying) {
            if (fsControls && fsPlaying) {
                delay(3000L)
                fsControls = false
            }
        }

        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    VideoView(ctx).apply {
                        setOnPreparedListener { mp ->
                            fsDur = runCatching { mp.duration.coerceAtLeast(0) }.getOrDefault(0)
                            val vw = runCatching { mp.videoWidth }.getOrDefault(0)
                            val vh = runCatching { mp.videoHeight }.getOrDefault(0)
                            runCatching {
                                if (lastFsPosMs > 0) {
                                    seekTo(lastFsPosMs)
                                    fsPos = lastFsPosMs
                                }
                            }
                            if (vw > 0 && vh > 0 && vw < vh) applyPortrait() else applyLandscape()
                            runCatching {
                                if (fsWantPlay) start() else pause()
                            }
                            fsPlaying = fsWantPlay
                        }
                        setOnCompletionListener {
                            fsWantPlay = false
                            fsPlaying = false
                            fsControls = true
                        }
                        setOnErrorListener { _, _, _ ->
                            fsWantPlay = false
                            fsPlaying = false
                            fsError = true
                            fsControls = true
                            true
                        }
                        fsVv = this
                    }
                },
                update = {},
            )

            if (fsError) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color(0xB3141820))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                        ) { fsRetryTick++ },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color(0xCC1E222B))
                            .border(0.5.dp, Color(0x40FFFFFF), RoundedCornerShape(22.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        BasicText(
                            text = "全屏播放失败 · 点击重试",
                            style = videoCtrlText(13, 18, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            } else if (fsControls) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            val vv = fsVv
                            if (vv != null) {
                                val nowPlaying = runCatching { vv.isPlaying }.getOrDefault(fsPlaying)
                                if (nowPlaying) {
                                    runCatching { vv.pause() }
                                    fsWantPlay = false
                                    fsPlaying = false
                                } else {
                                    runCatching { vv.start() }
                                    fsWantPlay = true
                                    fsPlaying = true
                                }
                            }
                            fsControls = true
                        },
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(16.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color(0x8A141820))
                    .semantics { contentDescription = "收起全屏" }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { closeNow() },
                contentAlignment = Alignment.Center,
            ) {
                VideoBackGlyph()
            }

            if (fsControls && !fsError) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xA3141820))
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) {
                                val vv = fsVv ?: return@clickable
                                val nowPlaying = runCatching { vv.isPlaying }.getOrDefault(fsPlaying)
                                if (nowPlaying) {
                                    runCatching { vv.pause() }
                                    fsWantPlay = false
                                    fsPlaying = false
                                } else {
                                    runCatching { vv.start() }
                                    fsWantPlay = true
                                    fsPlaying = true
                                }
                                fsControls = true
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        VideoPlayGlyph(playing = fsPlaying)
                    }
                    BasicText(formatVideoMs(fsPos.toLong()), style = videoCtrlText(12, 16), maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(8.dp))
                    VideoSeekBar(
                        posMs = fsPos,
                        durMs = fsDur,
                        onSeek = { target ->
                            runCatching { fsVv?.seekTo(target) }
                            fsPos = target
                            lastFsPosMs = target
                            fsControls = true
                        },
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    BasicText(formatVideoMs(fsDur.toLong()), style = videoCtrlText(12, 16), maxLines = 1, softWrap = false)
                }
            }
        }
    }
}
