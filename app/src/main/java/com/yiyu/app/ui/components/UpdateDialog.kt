package com.yiyu.app.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.BuildConfig
import com.yiyu.app.data.update.ReleaseImportance
import com.yiyu.app.data.update.RemoteRelease
import com.yiyu.app.data.update.UpdateNotesFade
import com.yiyu.app.data.update.formatReleaseNotes
import com.yiyu.app.data.update.parseReleaseNotes
import com.yiyu.app.data.update.versionLabelOfTag
import com.yiyu.app.ui.liquidglass.LiquidGlassTheme
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme

enum class UpdateDialogAction {
    IGNORE, DOWNLOAD, CANCEL_DOWNLOAD, BACKGROUND, LATER, INSTALL, RETRY, DISMISS,
}

private fun Modifier.updateNotesFade(canScrollUp: () -> Boolean, canScrollDown: () -> Boolean): Modifier =
    graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        .drawWithContent {
            drawContent()
            val stops = UpdateNotesFade.stops(
                canScrollUp = canScrollUp(),
                canScrollDown = canScrollDown(),
                heightPx = size.height,
                topFadePx = 32.dp.toPx(),
                bottomFadePx = 56.dp.toPx(),
            )
            drawRect(
                brush = Brush.verticalGradient(
                    *stops.map { (pos, alpha) ->
                        pos.coerceIn(0f, 1f) to Color.Black.copy(alpha = alpha.coerceIn(0f, 1f))
                    }.toTypedArray(),
                ),
                blendMode = BlendMode.DstIn,
            )
        }

@Composable
fun UpdateDialogHost(
    controller: UpdateController,
    motionReduced: Boolean,
) {
    val download = controller.download
    val showDownload = download != null && download.dialogVisible
    val showAvailable = !showDownload && controller.available != null
    val isOpen = showDownload || showAvailable

    var keepComposed by remember { mutableStateOf(false) }
    LaunchedEffect(isOpen) {
        if (isOpen) keepComposed = true
    }

    val release = controller.available ?: controller.download?.release
    if ((isOpen || keepComposed) && release != null) {
        val dialogKey = if (showDownload) "download_${download?.id}" else "available"
        key(dialogKey) {
            UpdateDialogOverlay(
                release = release,
                download = controller.download,
                showAvailable = controller.available != null && controller.download?.dialogVisible != true,
                motionReduced = motionReduced,
                onExitFinished = { keepComposed = false },
                onAction = { action ->
                    when (action) {
                        UpdateDialogAction.IGNORE -> controller.onIgnoreVersion()
                        UpdateDialogAction.DOWNLOAD, UpdateDialogAction.RETRY -> controller.startDownload()
                        UpdateDialogAction.CANCEL_DOWNLOAD -> controller.cancelDownload()
                        UpdateDialogAction.BACKGROUND, UpdateDialogAction.LATER, UpdateDialogAction.DISMISS -> controller.dismissAvailable()
                        UpdateDialogAction.INSTALL -> controller.installDownloadFromButton()
                    }
                },
            )
        }
    }
}

@Composable
private fun UpdateDialogOverlay(
    release: RemoteRelease,
    download: UpdateDownloadState?,
    showAvailable: Boolean,
    motionReduced: Boolean,
    onExitFinished: () -> Unit,
    onAction: (UpdateDialogAction) -> Unit,
) {
    val colors = LiquidTheme.colors
    val dimColor = if (colors.isDark) Color(0xFF121212).copy(alpha = 0.56f) else Color(0xFF29293A).copy(alpha = 0.23f)
    val pop = remember { Animatable(if (motionReduced) 1f else 0f) }
    val scrim = remember { Animatable(if (motionReduced) 1f else 0f) }
    var closing by remember { mutableStateOf(false) }
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    LaunchedEffect(Unit) {
        if (motionReduced) {
            pop.snapTo(1f)
            scrim.snapTo(1f)
        } else {
            pop.animateTo(
                1f,
                spring(dampingRatio = 1f, stiffness = 460f, visibilityThreshold = 0.001f),
            )
        }
    }
    LaunchedEffect(Unit) {
        if (!motionReduced) scrim.animateTo(1f, tween(180))
    }
    LaunchedEffect(closing) {
        if (!closing) return@LaunchedEffect
        if (motionReduced) {
            pop.snapTo(0f)
            scrim.snapTo(0f)
        } else {
            pop.animateTo(0f, tween(150))
            scrim.animateTo(0f, tween(150))
        }
        pendingAction?.invoke()
        onExitFinished()
    }

    val requestAction: (UpdateDialogAction) -> Unit = { action ->
        if (action == UpdateDialogAction.INSTALL) {
            onAction(action)
        } else if (!closing) {
            pendingAction = { onAction(action) }
            closing = true
        }
    }

    BackHandler(enabled = !closing) {
        if (!closing) {
            pendingAction = { onAction(UpdateDialogAction.DISMISS) }
            closing = true
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = scrim.value }
                .background(dimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    val downloading = download?.status == UpdateDownloadStatus.DOWNLOADING && !showAvailable
                    if (!downloading) requestAction(UpdateDialogAction.DISMISS)
                },
        )
        UpdateDialogCardContent(
            release = release,
            download = download,
            showAvailable = showAvailable,
            onAction = requestAction,
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer {
                    val t = pop.value
                    val s = 0.96f + 0.04f * t
                    scaleX = s
                    scaleY = s
                    alpha = t.coerceIn(0f, 1f)
                },
        )
    }
}

@Composable
fun UpdateDialogCardContent(
    release: RemoteRelease,
    download: UpdateDownloadState?,
    showAvailable: Boolean,
    onAction: (UpdateDialogAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    LiquidDialogPanel(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = 300.dp)
            .fillMaxWidth(),
    ) {
    Column(
        modifier = Modifier
            .padding(14.dp)
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { },
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp)) {
        val parsedNotes = remember(release.body) { parseReleaseNotes(release.body) }
        BasicText(
            text = "发现新版本 v${versionLabelOfTag(release.tag)}",
            modifier = Modifier
                .padding(top = 8.dp)
                .fillMaxWidth(),
            style = TextStyle(
                color = colors.text1,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                lineHeight = 22.sp,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        val badgeBg = when (parsedNotes.importance) {
            ReleaseImportance.MAJOR -> colors.accentFill
            else -> colors.innerFill
        }
        val badgeFg = when (parsedNotes.importance) {
            ReleaseImportance.MAJOR -> Color.White
            ReleaseImportance.RECOMMENDED -> colors.accentText
            ReleaseImportance.MINOR -> colors.text3
        }
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(badgeBg, RoundedCornerShape(12.dp))
                .padding(horizontal = 9.dp, vertical = 3.dp),
        ) {
            BasicText(
                text = parsedNotes.importance.badgeLabel,
                style = TextStyle(
                    color = badgeFg,
                    fontSize = 11.sp,
                    lineHeight = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (parsedNotes.headline.isNotBlank()) {
            BasicText(
                text = parsedNotes.headline,
                modifier = Modifier.padding(top = 8.dp),
                style = TextStyle(
                    color = colors.text1,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicText(
            text = "当前版本 v${BuildConfig.VERSION_NAME}",
            modifier = Modifier.padding(top = 8.dp),
            style = TextStyle(
                color = colors.text2,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                letterSpacing = 0.sp,
                lineHeightStyle = LiquidLineHeightStyle,
            ),
        )
        val notesScroll = rememberScrollState()
        Box(
            modifier = Modifier
                .padding(top = 12.dp)
                .heightIn(max = 280.dp)
                .updateNotesFade(
                    canScrollUp = { notesScroll.canScrollBackward },
                    canScrollDown = { notesScroll.canScrollForward },
                )
                .verticalScroll(notesScroll),
        ) {
            BasicText(
                text = formatReleaseNotes(parsedNotes.cleanNotes),
                style = TextStyle(
                    color = colors.text1,
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
            )
        }

        val status = if (showAvailable) null else download?.status
        when (status) {
            null -> {
                Row(
                    modifier = Modifier
                        .padding(top = 20.dp, bottom = 22.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CapsuleTextButton(
                        text = "忽略此版本",
                        backgroundColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF111418).copy(alpha = 0.08f),
                        textColor = colors.text1,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.IGNORE) },
                    )
                    CapsuleTextButton(
                        text = "去下载",
                        backgroundColor = colors.accentFill,
                        textColor = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.DOWNLOAD) },
                    )
                }
            }
            UpdateDownloadStatus.DOWNLOADING -> {
                val progress = (download?.progress ?: 0).coerceIn(0, 100)
                Box(
                    modifier = Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.innerFillStrong),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(progress / 100f)
                            .height(6.dp)
                            .background(colors.accent),
                    )
                }
                BasicText(
                    text = "下载中… $progress%",
                    modifier = Modifier.padding(top = 8.dp),
                    style = TextStyle(
                        color = colors.text2,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                )
                Row(
                    modifier = Modifier
                        .padding(top = 16.dp, bottom = 22.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CapsuleTextButton(
                        text = "取消下载",
                        backgroundColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF111418).copy(alpha = 0.08f),
                        textColor = colors.text1,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.CANCEL_DOWNLOAD) },
                    )
                    CapsuleTextButton(
                        text = "后台下载",
                        backgroundColor = colors.accentFill,
                        textColor = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.BACKGROUND) },
                    )
                }
            }
            UpdateDownloadStatus.COMPLETED -> {
                BasicText(
                    text = "下载完成",
                    modifier = Modifier.padding(top = 14.dp),
                    style = TextStyle(
                        color = colors.text2,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                )
                Row(
                    modifier = Modifier
                        .padding(top = 16.dp, bottom = 22.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CapsuleTextButton(
                        text = "稍后",
                        backgroundColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF111418).copy(alpha = 0.08f),
                        textColor = colors.text1,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.LATER) },
                    )
                    CapsuleTextButton(
                        text = "立即安装",
                        backgroundColor = colors.accentFill,
                        textColor = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.INSTALL) },
                    )
                }
            }
            UpdateDownloadStatus.FAILED -> {
                BasicText(
                    text = download?.errorMessage ?: "下载失败，请检查网络后重试",
                    modifier = Modifier.padding(top = 14.dp),
                    style = TextStyle(
                        color = colors.accentText,
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        letterSpacing = 0.sp,
                        lineHeightStyle = LiquidLineHeightStyle,
                    ),
                )
                Row(
                    modifier = Modifier
                        .padding(top = 16.dp, bottom = 22.dp)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CapsuleTextButton(
                        text = "关闭",
                        backgroundColor = if (colors.isDark) Color.White.copy(alpha = 0.12f) else Color(0xFF111418).copy(alpha = 0.08f),
                        textColor = colors.text1,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.DISMISS) },
                    )
                    CapsuleTextButton(
                        text = "重试",
                        backgroundColor = colors.accentFill,
                        textColor = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                        onClick = { onAction(UpdateDialogAction.RETRY) },
                    )
                }
            }
        }
        }
    }
    }
}

@Composable
private fun CapsuleTextButton(
    text: String,
    backgroundColor: Color,
    textColor: Color,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val primary = backgroundColor == LiquidTheme.colors.accentFill && textColor == Color.White
    LiquidDialogButton(
        text = text,
        primary = primary,
        onClick = onClick,
        modifier = modifier,
    )
}

@Preview(name = "UpdateDialog Available", widthDp = 400, heightDp = 720)
@Composable
private fun UpdateDialogPreviewLight() {
    LiquidGlassTheme(themeMode = "light", accentIndex = 0, glassLevel = 2) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF29293A).copy(alpha = 0.23f))) {
            UpdateDialogCardContent(
                release = previewRelease,
                download = null,
                showAvailable = true,
                onAction = {},
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Preview(name = "UpdateDialog Downloading Dark", widthDp = 400, heightDp = 720)
@Composable
private fun UpdateDialogPreviewDarkDownloading() {
    LiquidGlassTheme(themeMode = "dark", accentIndex = 0, glassLevel = 2) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF121212).copy(alpha = 0.56f))) {
            UpdateDialogCardContent(
                release = previewRelease,
                download = UpdateDownloadState(release = previewRelease, id = 1L, progress = 46),
                showAvailable = false,
                onAction = {},
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

private val previewRelease = RemoteRelease(
    tag = "onefield/v1.1.0",
    name = "OneField 1.1.0",
    body = "**新增**\n- 新增检查更新自动检测与手动入口\n- 支持忽略指定版本不重复打扰\n\n**优化**\n- 优化比赛详情滑动联动体验\n- 优化顶栏渐变模糊过渡效果\n\n**修复**\n- 修复部分机型返回手势偏移问题",
    createdAt = "2026-12-24T10:00:00Z",
    apkName = "OneField-1.1.0-release.apk",
    apkUrl = "https://gitee.com/scrip_shr/release/releases/download/onefield/v1.1.0/OneField-1.1.0-release.apk",
    sizeBytes = 9100838L,
    sha256 = "a".repeat(64),
)
