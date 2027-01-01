package com.yiyu.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.shapes.Capsule
import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.ThreadDetail
import com.yiyu.app.data.decodeThreadReadProgress
import com.yiyu.app.data.pageForThread
import com.yiyu.app.data.ThreadReplySortLogic
import com.yiyu.app.poster.ThreadPosterDrawSpec
import com.yiyu.app.poster.posterImageUrls
import com.yiyu.app.poster.posterPlainBodyFull
import com.yiyu.app.poster.renderThreadPoster
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.LiquidToastHost
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.PosterPreviewDialog
import com.yiyu.app.ui.components.RichTextContent
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.formatCompactCount
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidIconButton
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalMotionReduced
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.state.ThreadDetailViewModel
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.hypot

private fun tStyle(
    color: Color,
    sp: Int,
    lh: Int,
    weight: FontWeight = FontWeight.Normal,
): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

private val REPLY_CONTROL_LAZY_INDEX = 2
private val REPLY_START_LAZY_INDEX = 4

@Composable
fun ThreadDetailScreen(
    vm: ThreadDetailViewModel,
    initialBoardName: String,
    onBack: () -> Unit,
    onOpenBoard: (String, String) -> Unit = { _, _ -> },
    settingsStore: SettingsStore? = null,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val savedList by vm.savedItems.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val d = ui.detail
    val threadSettings = if (settingsStore != null) settingsStore.settings.collectAsStateWithLifecycle().value else null
    val progressMap = remember(threadSettings?.threadReadProgressJson) { decodeThreadReadProgress(threadSettings?.threadReadProgressJson) }
    val savedPage = pageForThread(progressMap, d?.tid.orEmpty())
    var resumePromptHidden by remember(d?.tid) { mutableStateOf(false) }
    val shownReplies = remember(ui.replies, ui.hotSort, ui.onlyStarter, d?.authorName) {
        ThreadReplySortLogic.displayReplies(ui.replies, ui.onlyStarter, d?.authorName.orEmpty(), ui.hotSort)
    }
    var activeVideoUrl by remember(d?.tid) { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { vm.ensureSavedLoaded() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val currentUi by rememberUpdatedState(ui)

    var showJumpDialog by remember { mutableStateOf(false) }
    var viewerIndex by remember { mutableIntStateOf(-1) }
    var showThreadShareSheet by remember { mutableStateOf(false) }
    var showThreadPoster by remember { mutableStateOf(false) }
    var tBmp by remember { mutableStateOf<Bitmap?>(null) }
    var tLoading by remember { mutableStateOf(false) }
    var tErr by remember { mutableStateOf(false) }
    var tTick by remember { mutableIntStateOf(0) }

    val imageUrls = remember(d?.content, ui.replies, ui.floorCache) {
        val urls = ArrayList<String>()
        fun collectBlocks(list: List<ContentBlock>) {
            for (b in list) if (b is ContentBlock.Image && b.url.isNotBlank()) urls.add(b.url)
        }
        collectBlocks(d?.content.orEmpty())
        collectBlocks(ui.replies.flatMap { it.content })
        collectBlocks(ui.floorCache.values.flatten().flatMap { it.content })
        urls.distinct()
    }
    val onImageClick: (String) -> Unit = { url ->
        if (imageUrls.isNotEmpty()) {
            val idx = imageUrls.indexOf(url)
            viewerIndex = if (idx >= 0) idx else 0
        }
    }

    LaunchedEffect(listState) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: 0) to info.totalItemsCount
        }.distinctUntilChanged().collect { (lastIdx, total) ->
            if ((!currentUi.onlyStarter || currentUi.hotSort) && total > 0 && lastIdx >= total - 3) {
                vm.loadMore()
            }
        }
    }
    LaunchedEffect(listState, vm) {
        vm.scrollToControlEvents.collect {
            listState.animateScrollToItem(REPLY_CONTROL_LAZY_INDEX)
        }
    }

    val threadDetail = d
    if (showThreadShareSheet && threadDetail != null) {
        ThreadShareActionSheet(
            d = threadDetail,
            onGeneratePoster = {
                tBmp = null
                tErr = false
                tLoading = true
                tTick++
                showThreadPoster = true
            },
            onDismiss = { showThreadShareSheet = false },
        )
    }

    LaunchedEffect(showThreadPoster, tTick) {
        val cur = d
        if (showThreadPoster && cur != null && tBmp == null) {
            tLoading = true
            tErr = false
            try {
                val urls = posterImageUrls(cur.content)
                val spec = ThreadPosterDrawSpec(
                    boardName = cur.topicName.ifBlank { "虎扑" },
                    title = cur.title,
                    authorLine = "楼主 · " + cur.authorName,
                    timeText = cur.createdAtText,
                    bodyText = posterPlainBodyFull(cur.content),
                    lights = cur.lights,
                    replies = cur.replyCount,
                    tid = cur.tid,
                    imageUrl = urls.firstOrNull(),
                    totalImageCount = urls.size,
                )
                tBmp = renderThreadPoster(context, spec, dark = colors.isDark)
                tLoading = false
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                android.util.Log.w("PosterRender", "renderThreadPoster failed", e)
                tErr = true
                tLoading = false
            }
        }
    }

    if (showThreadPoster) {
        PosterPreviewDialog(
            title = "帖子海报",
            bitmap = tBmp,
            loading = tLoading,
            error = tErr,
            fileNameHint = "帖子_${d?.tid ?: "hupu"}",
            onRetry = {
                tBmp = null
                tLoading = true
                tTick++
            },
            onDismiss = { showThreadPoster = false },
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        SubPageScaffold(
            title = d?.topicName ?: initialBoardName.ifBlank { "帖子详情" },
            onBack = onBack,
            rightAction = { bd ->
                if (d != null) {
                    val isSaved = savedList.any { it.tid == d.tid }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TopBarIconButton(
                            iconPath = AppIcons.Share,
                            contentDescription = "分享",
                            onClick = { showThreadShareSheet = true },
                            backdrop = bd,
                        )
                        LiquidIconButton(
                            onClick = {
                                val r = vm.toggleCurrentSaved()
                                LiquidToastBus.show(
                                    when {
                                        r == null -> "帖子尚未加载完成"
                                        r.trimmedOldest -> "已收藏（已满 200 条，移除最早一条）"
                                        r.added -> "已收藏到本机"
                                        else -> "已取消收藏"
                                    },
                                )
                            },
                            backdrop = bd,
                            contentDescription = if (isSaved) "取消收藏" else "收藏帖子",
                            icon = {
                                BookmarkGlyph(
                                    saved = isSaved,
                                    savedColor = colors.accentText,
                                    outlineColor = colors.text1,
                                )
                            },
                        )
                    }
                }
            },
        ) { pad ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = pad,
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                when {
                    ui.loading && d == null -> {
                        item(key = "t_loading", contentType = "loading") {
                            Box(
                                modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("正在加载帖子…", style = tStyle(colors.text3, 13, 18))
                            }
                        }
                    }
                    ui.error != null && d == null -> {
                        item(key = "t_err", contentType = "error") {
                            ErrorRetryCard(message = ui.error ?: "帖子加载失败", onRetry = { vm.load() })
                        }
                    }
                    d != null -> {
                        item(key = "main_post", contentType = "main_post") {
                            val boardUrl = d.topicUrl?.takeIf { it.isNotBlank() }
                            MainPostCard(
                                d = d,
                                onOpenBoard = boardUrl?.let { u -> { onOpenBoard(u, d.topicName) } },
                                onImageClick = onImageClick,
                                activeVideoUrl = activeVideoUrl,
                                onActiveVideoChange = { activeVideoUrl = it },
                                onRefreshVideoSource = { cb -> vm.refreshVideoSource(cb) },
                            )
                        }
                        item(key = "sp_1") { Spacer(Modifier.height(12.dp)) }

                        item(key = "reply_control", contentType = "reply_control") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                val tp = ui.totalPages.coerceAtLeast(1)
                                if (threadSettings != null && threadSettings.recordThreadReadPosition && !resumePromptHidden &&
                                    !ui.onlyStarter && !ui.hotSort && savedPage >= 2 && savedPage != ui.displayPage && savedPage <= tp
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(start = 12.dp, top = 5.dp, end = 10.dp, bottom = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier.size(28.dp).background(colors.accentSoft, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicText("↓", style = tStyle(colors.accentText, 15, 18, FontWeight.Bold), maxLines = 1)
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        BasicText("上次读到第 $savedPage 页", style = tStyle(colors.text1, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                                        Spacer(Modifier.width(4.dp))
                                        BasicText("（共 $tp 页）", style = tStyle(colors.text3, 11, 16), maxLines = 1, softWrap = false)
                                        Spacer(Modifier.weight(1f))
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .widthIn(min = 48.dp)
                                                .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button) { resumePromptHidden = true },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicText("忽略", style = tStyle(colors.text3, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .widthIn(min = 64.dp)
                                                .liquidRowPress(Capsule(), role = Role.Button) {
                                                    resumePromptHidden = true
                                                    vm.jumpToPage(savedPage)
                                                }
                                                .padding(horizontal = 4.dp, vertical = 7.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier.height(30.dp).clip(Capsule()).background(colors.accentFill).padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                BasicText("继续", style = tStyle(Color.White, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }
                                }
                                ReplyControlBar(
                                    onlyStarter = ui.onlyStarter,
                                    displayPage = ui.displayPage,
                                    totalPages = ui.totalPages,
                                    onToggleStarter = { vm.setOnlyStarter(it) },
                                    onOpenJump = { showJumpDialog = true },
                                    hotSort = ui.hotSort,
                                    loadedCount = ui.replies.size,
                                    onToggleHotSort = { vm.setHotSort(it) },
                                )
                            }
                        }
                        item(key = "sp_2") { Spacer(Modifier.height(12.dp)) }

                        if (shownReplies.isEmpty()) {
                            item(key = "reply_empty", contentType = "empty") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BasicText(
                                        text = when {
                                            ui.loadingMore -> "正在加载回复…"
                                            ui.onlyStarter -> "暂未找到楼主回复"
                                            else -> "暂无回复"
                                        },
                                        style = tStyle(colors.text3, 13, 18),
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = shownReplies,
                                key = { _, r -> r.pid },
                                contentType = { _, _ -> "reply_row" },
                            ) { idx, r ->
                                ReplyRowItem(
                                    r = r,
                                    idx = idx,
                                    totalCount = shownReplies.size,
                                    uiExpanded = r.pid in ui.expandedFloors,
                                    ui = ui,
                                    vm = vm,
                                    onImageClick = onImageClick,
                                    onQuoteClick = {
                                        val targetIdx = vm.findReplyIndex(r.quotePid)
                                        if (targetIdx >= 0) {
                                            scope.launch { listState.animateScrollToItem(REPLY_START_LAZY_INDEX + targetIdx) }
                                        } else {
                                            LiquidToastBus.show("该回复不在当前已加载列表中，可加载更多后查看")
                                        }
                                    },
                                )
                            }
                        }

                        item(key = "sp_footer") { Spacer(Modifier.height(12.dp)) }
                        item(key = "reply_footer", contentType = "reply_footer") {
                            Box(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp).padding(12.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                when {
                                    ui.hotSort && ui.loadingMore -> {
                                        BasicText(text = "正在汇总分页…", style = tStyle(colors.text3, 12, 16))
                                    }
                                    ui.hotSort && ui.hasMore -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 44.dp)
                                                .liquidRowPress(Capsule(), role = Role.Button) { vm.loadMore() },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .height(30.dp)
                                                    .solidGlassButton(Capsule())
                                                    .padding(horizontal = 12.dp),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                BasicText(
                                                    text = "继续汇总后续分页",
                                                    style = tStyle(colors.accentText, 13, 18, FontWeight.Medium),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                    ui.hotSort -> {
                                        BasicText(text = "已加载全部回复", style = tStyle(colors.text3, 12, 16))
                                    }
                                    ui.loadingMore -> {
                                        BasicText(
                                            text = if (ui.onlyStarter) "正在查找楼主回复…" else "加载更多中…",
                                            style = tStyle(colors.text3, 13, 18),
                                        )
                                    }
                                    ui.hasMore -> {
                                        Box(
                                            modifier = Modifier
                                                .heightIn(min = 44.dp)
                                                .liquidRowPress(Capsule(), role = Role.Button) {
                                                    if (ui.onlyStarter) vm.loadMoreStarter() else vm.loadMore()
                                                }
                                                .padding(horizontal = 14.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicText(
                                                text = if (ui.onlyStarter) "继续查找楼主" else "加载更多",
                                                style = tStyle(colors.accentText, 14, 20, FontWeight.Medium),
                                                maxLines = 1,
                                                softWrap = false,
                                            )
                                        }
                                    }
                                    else -> {
                                        BasicText(
                                            text = if (ui.onlyStarter) "已显示全部楼主回复" else "已加载全部回复",
                                            style = tStyle(colors.text3, 12, 16),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showJumpDialog) {
            ThreadJumpPageDialog(
                displayPage = ui.displayPage,
                totalPages = ui.totalPages,
                onDismiss = { showJumpDialog = false },
                onJump = { p -> vm.jumpToPage(p); showJumpDialog = false },
            )
        }

        if (viewerIndex in imageUrls.indices) {
            BackHandler { viewerIndex = -1 }
            ThreadImageViewerOverlay(
                urls = imageUrls,
                initialIndex = viewerIndex,
                onClose = { viewerIndex = -1 },
            )
        }
    }
}

@Composable
private fun ReplyControlBar(
    onlyStarter: Boolean,
    displayPage: Int,
    totalPages: Int,
    onToggleStarter: (Boolean) -> Unit,
    onOpenJump: () -> Unit,
    hotSort: Boolean = false,
    loadedCount: Int = 0,
    onToggleHotSort: (Boolean) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LargeSegmentedControl(
            options = listOf("全部回复", "只看楼主"),
            selectedIndex = if (onlyStarter) 1 else 0,
            onSelected = { idx -> onToggleStarter(idx == 1) },
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LargeSegmentedControl(
                options = listOf("正序", "亮评"),
                selectedIndex = if (hotSort) 1 else 0,
                onSelected = { idx -> onToggleHotSort(idx == 1) },
                modifier = Modifier.width(176.dp),
            )
            Spacer(Modifier.weight(1f))
            if (!hotSort) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 112.dp)
                        .liquidButtonPress { onOpenJump() },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .solidGlassButton(Capsule())
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("第 $displayPage/${totalPages.coerceAtLeast(1)} 页 · 跳页", style = tStyle(colors.text1, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                    }
                }
            } else {
                BasicText("已加载 $loadedCount 条", style = tStyle(colors.text3, 12, 16), maxLines = 1, softWrap = false)
            }
        }
    }
}

@Composable
private fun ThreadJumpPageDialog(
    displayPage: Int,
    totalPages: Int,
    onDismiss: () -> Unit,
    onJump: (Int) -> Unit,
) {
    val colors = LiquidTheme.colors
    var pageInput by remember { mutableStateOf("") }
    var jumpError by remember { mutableStateOf<String?>(null) }
    val tp = totalPages.coerceAtLeast(1)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiquidDialogOverlayColor(colors.isDark))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDismiss() },
            )
            LiquidDialogPanel(
                modifier = Modifier
                    .align(Alignment.Center)
                    .imePadding()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 300.dp)
                    .fillMaxWidth(),
            ) {
                Column(Modifier.padding(16.dp)) {
                    BasicText("跳转到页码", style = tStyle(colors.text1, 17, 22, FontWeight.SemiBold))
                    Spacer(Modifier.height(6.dp))
                    BasicText("共 ${tp} 页，当前第 ${displayPage} 页", style = tStyle(colors.text2, 13, 18))
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.innerFill)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        BasicTextField(
                            value = pageInput,
                            onValueChange = {
                                pageInput = it.filter(Char::isDigit).take(6)
                                jumpError = null
                            },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = colors.text1,
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                    if (pageInput.isEmpty()) {
                                        BasicText("1-$tp", style = tStyle(colors.text3, 13, 18))
                                    }
                                    inner()
                                }
                            },
                        )
                    }
                    Box(
                        modifier = Modifier.fillMaxWidth().height(28.dp).padding(top = 4.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (jumpError != null) {
                            BasicText(jumpError.orEmpty(), style = tStyle(colors.accentText, 12, 16), maxLines = 1, softWrap = false)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JumpQuickPill("首页", modifier = Modifier.weight(1f)) { onJump(1) }
                        JumpQuickPill("上一页", modifier = Modifier.weight(1f)) { onJump((displayPage - 1).coerceAtLeast(1)) }
                        JumpQuickPill("末页", modifier = Modifier.weight(1f)) { onJump(tp) }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LiquidDialogButton(
                            text = "取消",
                            primary = false,
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        )
                        LiquidDialogButton(
                            text = "跳转",
                            primary = true,
                            onClick = {
                                val v = pageInput.toIntOrNull()
                                if (v != null && v in 1..tp) {
                                    jumpError = null
                                    onJump(v)
                                } else {
                                    val msg = "请输入 1-$tp 之间的页码"
                                    jumpError = msg
                                    LiquidToastBus.show(msg)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            LiquidToastHost(modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun JumpQuickPill(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Box(
        modifier = modifier
            .heightIn(min = 44.dp)
            .liquidRowPress(Capsule(), role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(Capsule())
                .background(colors.innerFill)
                .padding(horizontal = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            BasicText(label, style = tStyle(colors.text2, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
        }
    }
}

@Composable
private fun BookmarkGlyph(saved: Boolean, savedColor: Color, outlineColor: Color) {
    val path = remember { PathParser().parsePathString(AppIcons.Bookmark).toPath(Path()) }
    Canvas(modifier = Modifier.size(22.dp)) {
        val s = size.minDimension / 24f
        scale(s, s, pivot = Offset.Zero) {
            if (saved) {
                drawPath(path = path, color = savedColor, style = Fill)
            } else {
                drawPath(
                    path = path,
                    color = outlineColor,
                    style = Stroke(width = 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
        }
    }
}

@Composable
private fun MainPostCard(
    d: ThreadDetail,
    onOpenBoard: (() -> Unit)?,
    onImageClick: (String) -> Unit,
    activeVideoUrl: String? = null,
    onActiveVideoChange: (String?) -> Unit = {},
    onRefreshVideoSource: ((String?) -> Unit) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MatchTeamBadge(
                logoUrl = d.avatarUrl,
                teamName = d.authorName,
                size = 42.dp,
                textOverride = d.authorName.take(1),
                cornerRadius = 21.dp,
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    d.authorName,
                    style = tStyle(colors.text1, 15, 20, FontWeight.SemiBold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = buildString {
                        append("楼主")
                        if (d.createdAtText.isNotBlank()) append(" · ${d.createdAtText}")
                        if (d.location.isNotBlank()) append(" · ${d.location}")
                    },
                    style = tStyle(colors.text3, 12, 16),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (onOpenBoard != null) {
                Box(
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .heightIn(min = 44.dp)
                        .liquidRowPress(Capsule(), role = Role.Button, onClick = onOpenBoard),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .height(30.dp)
                            .clip(Capsule())
                            .background(colors.innerFill, Capsule())
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("去板块 ›", style = tStyle(colors.text2, 13, 18), maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        BasicText(
            text = d.title,
            style = tStyle(colors.text1, 20, 25, FontWeight.Bold),
            modifier = Modifier.padding(top = 12.dp),
        )

        if (d.content.isNotEmpty()) {
            Box(Modifier.padding(top = 10.dp)) {
                ContentBlocksView(
                    blocks = d.content,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    imageMaxHeight = 480.dp,
                    onImageClick = onImageClick,
                    activeVideoUrl = activeVideoUrl,
                    onActiveVideoChange = onActiveVideoChange,
                    onRefreshVideoSource = onRefreshVideoSource,
                )
            }
        }

        BasicText(
            text = "${formatCompactCount(d.lights)} 点亮 · ${formatCompactCount(d.replyCount)} 回复",
            style = tStyle(colors.text3, 13, 18),
            modifier = Modifier.padding(top = 12.dp),
        )
    }
}

@Composable
fun ContentBlocksView(
    blocks: List<ContentBlock>,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    imageMaxHeight: Dp,
    onImageClick: (String) -> Unit = {},
    activeVideoUrl: String? = null,
    onActiveVideoChange: (String?) -> Unit = {},
    onRefreshVideoSource: ((String?) -> Unit) -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val density = LocalDensity.current
    Column {
        for ((idx, b) in blocks.withIndex()) {
            when (b) {
                is ContentBlock.Text -> {
                    RichTextContent(
                        text = b.text,
                        emojis = b.emojis,
                        style = TextStyle(color = colors.text1, fontSize = fontSize, lineHeight = lineHeight, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is ContentBlock.Image -> {
                    val decodeH = with(density) { imageMaxHeight.roundToPx() }.coerceAtLeast(240)
                    val imageRequest = remember(b.url, decodeH) {
                        coil3.request.ImageRequest.Builder(context).data(b.url).size(1080, decodeH).scale(coil3.size.Scale.FIT).build()
                    }
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = imageMaxHeight)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.innerFill)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Button,
                            ) { onImageClick(b.url) },
                        contentScale = ContentScale.FillWidth,
                    )
                }
                is ContentBlock.Video -> {
                    VideoBlockView(
                        video = b,
                        isPlayingSlot = activeVideoUrl == b.url,
                        onRequestActive = { onActiveVideoChange(b.url) },
                        onStopActive = { if (activeVideoUrl == b.url) onActiveVideoChange(null) },
                        onRefreshSource = onRefreshVideoSource,
                    )
                }
            }
            if (idx < blocks.lastIndex) Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ReplyRowItem(
    r: com.yiyu.app.data.ReplyItem,
    idx: Int,
    totalCount: Int,
    uiExpanded: Boolean,
    ui: com.yiyu.app.ui.state.ThreadDetailUiState,
    vm: ThreadDetailViewModel,
    onImageClick: (String) -> Unit,
    onQuoteClick: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val reduceMotion = LocalMotionReduced.current
    val rowShape = when {
        totalCount == 1 -> RoundedCornerShape(26.dp)
        idx == 0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
        idx == totalCount - 1 -> RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)
        else -> RoundedCornerShape(0.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = if (reduceMotion) snap() else tween(220, easing = FastOutSlowInEasing))
            .clip(rowShape)
            .background(colors.l1Bg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MatchTeamBadge(
                    logoUrl = r.avatarUrl,
                    teamName = r.authorName,
                    size = 36.dp,
                    textOverride = r.authorName.take(1),
                    cornerRadius = 18.dp,
                )
                Spacer(Modifier.width(10.dp))
                BasicText(
                    r.authorName,
                    style = tStyle(colors.text1, 15, 20, FontWeight.Medium),
                    modifier = Modifier.weight(1f, fill = false),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (r.isStarter) {
                    Spacer(Modifier.width(4.dp))
                    BasicText("楼主", style = tStyle(colors.accentText, 12, 16, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                }
                Spacer(Modifier.weight(1f))
                BasicText(
                    "${formatCompactCount(r.lights)} 亮",
                    style = tStyle(colors.text3, 12, 16),
                    modifier = Modifier.padding(start = 8.dp),
                    maxLines = 1,
                    softWrap = false,
                )
            }

            run {
                val metaParts = listOfNotNull(
                    r.createdAtText.takeIf { it.isNotBlank() },
                    r.location.takeIf { it.isNotBlank() },
                )
                val base = metaParts.joinToString(" · ")
                val floorNo = if (r.replyNum > 0) r.replyNum else idx + 1
                val line = if (base.isNotBlank()) "$base #$floorNo" else "#$floorNo"
                BasicText(
                    text = line,
                    style = tStyle(colors.text3, 12, 16),
                    modifier = Modifier.padding(start = 46.dp, top = 2.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (!r.quoteText.isNullOrBlank() || !r.quoteAuthor.isNullOrBlank()) {
                Box(modifier = Modifier.padding(top = 8.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.innerFill)
                            .then(
                                if (r.quotePid.isNotBlank()) {
                                    Modifier.clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                        role = Role.Button,
                                        onClick = onQuoteClick,
                                    )
                                } else Modifier,
                            )
                            .padding(10.dp),
                    ) {
                        BasicText(
                            text = buildString {
                                if (!r.quoteAuthor.isNullOrBlank()) append("@${r.quoteAuthor} ")
                                if (!r.quoteText.isNullOrBlank()) append(r.quoteText)
                            },
                            style = tStyle(colors.text2, 13, 18),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (r.content.isNotEmpty()) {
                Box(modifier = Modifier.padding(top = 6.dp)) {
                    ContentBlocksView(
                        blocks = r.content,
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        imageMaxHeight = 420.dp,
                        onImageClick = onImageClick,
                    )
                }
            }

            if (r.replyNum > 0 || uiExpanded) {
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button) { vm.toggleFloor(r.pid) },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        text = if (uiExpanded) "收起回复" else "查看 ${r.replyNum} 条回复 ›",
                        style = tStyle(colors.accentText, 14, 20, FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            if (uiExpanded) {
                Box(modifier = Modifier.padding(start = 48.dp, top = 2.dp, bottom = 2.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.innerFill)
                            .padding(12.dp),
                    ) {
                        when {
                            r.pid in ui.floorError -> {
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button) { vm.retryFloor(r.pid) },
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    BasicText("加载失败，点击重试", style = tStyle(colors.accentText, 14, 20, FontWeight.Medium))
                                }
                            }
                            ui.floorCache[r.pid].isNullOrEmpty() && r.pid in ui.floorLoading -> {
                                Box(modifier = Modifier.fillMaxWidth().height(32.dp), contentAlignment = Alignment.CenterStart) {
                                    BasicText("正在加载回复…", style = tStyle(colors.text3, 13, 18))
                                }
                            }
                            ui.floorCache[r.pid].isNullOrEmpty() -> {
                                BasicText("暂无回复内容", style = tStyle(colors.text3, 12, 16), modifier = Modifier.padding(vertical = 8.dp))
                            }
                            else -> {
                                val sub = ui.floorCache[r.pid].orEmpty().distinctBy { it.pid }
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    sub.forEach { s ->
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                MatchTeamBadge(
                                                    logoUrl = s.avatarUrl,
                                                    teamName = s.authorName,
                                                    size = 26.dp,
                                                    textOverride = s.authorName.take(1),
                                                    cornerRadius = 13.dp,
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                BasicText(
                                                    s.authorName,
                                                    style = tStyle(colors.text1, 14, 20, FontWeight.Medium),
                                                    modifier = Modifier.weight(1f, fill = false),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                if (s.isStarter) {
                                                    Spacer(Modifier.width(4.dp))
                                                    BasicText("楼主", style = tStyle(colors.accentText, 11, 13, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                                                }
                                                Spacer(Modifier.weight(1f))
                                                BasicText(
                                                    "${formatCompactCount(s.lights)} 亮",
                                                    style = tStyle(colors.text3, 12, 16),
                                                    modifier = Modifier.padding(start = 8.dp),
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                            if (!s.quoteAuthor.isNullOrBlank()) {
                                                BasicText(
                                                    "@${s.quoteAuthor}",
                                                    style = tStyle(colors.text2, 12, 16),
                                                    modifier = Modifier.padding(top = 3.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (s.content.isNotEmpty()) {
                                                Box(modifier = Modifier.padding(top = 6.dp)) {
                                                    ContentBlocksView(
                                                        blocks = s.content,
                                                        fontSize = 14.sp,
                                                        lineHeight = 20.sp,
                                                        imageMaxHeight = 320.dp,
                                                        onImageClick = onImageClick,
                                                    )
                                                }
                                            }
                                            if (s.createdAtText.isNotBlank()) {
                                                BasicText(
                                                    s.createdAtText,
                                                    style = tStyle(colors.text3, 12, 16),
                                                    modifier = Modifier.padding(top = 4.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (ui.floorNextCursor[r.pid] != null) {
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 44.dp)
                                    .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button) {
                                        if (r.pid !in ui.floorLoadingMore) vm.loadMoreFloorSubReplies(r.pid)
                                    },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                BasicText(
                                    text = if (r.pid in ui.floorLoadingMore) "正在加载…" else "加载更多回复",
                                    style = tStyle(colors.accentText, 14, 20, FontWeight.Medium),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (idx < totalCount - 1) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 64.dp)
                    .height(0.5.dp)
                    .background(colors.hairline),
            )
        }
    }
}

@Composable
private fun ThreadImageViewerOverlay(
    urls: List<String>,
    initialIndex: Int,
    onClose: () -> Unit,
) {
    val pagerState = rememberPagerState(
        initialPage = initialIndex.coerceIn(0, urls.lastIndex.coerceAtLeast(0)),
        pageCount = { urls.size },
    )
    val scaleState = remember { mutableFloatStateOf(1f) }
    val offsetXState = remember { mutableFloatStateOf(0f) }
    val offsetYState = remember { mutableFloatStateOf(0f) }
    val view = LocalView.current

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, window.decorView) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (controller != null && prevStatus != null && prevNav != null) {
                controller.isAppearanceLightStatusBars = prevStatus
                controller.isAppearanceLightNavigationBars = prevNav
            }
        }
    }

    LaunchedEffect(initialIndex) {
        if (pagerState.currentPage != initialIndex && initialIndex in urls.indices) {
            pagerState.scrollToPage(initialIndex)
        }
    }
    LaunchedEffect(pagerState.currentPage) {
        scaleState.value = 1f
        offsetXState.value = 0f
        offsetYState.value = 0f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = scaleState.value <= 1.02f,
            modifier = Modifier.fillMaxSize(),
        ) { page ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        val prev = HashMap<PointerId, Offset>()
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            prev.clear()
                            var pinching = false
                            var accX = 0f
                            var accY = 0f
                            while (true) {
                                val ev = awaitPointerEvent()
                                val pressed = ev.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break
                                if (pressed.size >= 2) {
                                    pinching = true
                                    val a = pressed[0]
                                    val b = pressed[1]
                                    val pa0 = prev[a.id]
                                    val pb0 = prev[b.id]
                                    var zoom = 1f
                                    var panX = 0f
                                    var panY = 0f
                                    if (pa0 != null && pb0 != null) {
                                        val prevDist = hypot(pa0.x - pb0.x, pa0.y - pb0.y)
                                        val curDist = hypot(a.position.x - b.position.x, a.position.y - b.position.y)
                                        if (prevDist > 1f) zoom = (curDist / prevDist).coerceIn(0.8f, 1.25f)
                                        panX = ((a.position.x + b.position.x) - (pa0.x + pb0.x)) * 0.5f
                                        panY = ((a.position.y + b.position.y) - (pa0.y + pb0.y)) * 0.5f
                                    }
                                    val newScale = (scaleState.value * zoom).coerceIn(1f, 4f)
                                    if (newScale <= 1.02f && scaleState.value <= 1.02f) {
                                        scaleState.value = 1f
                                        offsetXState.value = 0f
                                        offsetYState.value = 0f
                                    } else if (newScale > 1.005f || scaleState.value > 1.005f) {
                                        scaleState.value = newScale
                                        if (newScale > 1.01f) {
                                            offsetXState.value += panX
                                            offsetYState.value += panY
                                        } else {
                                            offsetXState.value = 0f
                                            offsetYState.value = 0f
                                        }
                                        ev.changes.forEach { if (it.positionChanged()) it.consume() }
                                    }
                                } else if (!pinching && pressed.size == 1) {
                                    val c = pressed[0]
                                    val p0 = prev[c.id]
                                    if (p0 != null && scaleState.value > 1.02f) {
                                        val dx = c.position.x - p0.x
                                        val dy = c.position.y - p0.y
                                        if (offsetXState.value != 0f || offsetYState.value != 0f || accX != 0f || accY != 0f) {
                                            offsetXState.value += dx
                                            offsetYState.value += dy
                                            if (c.positionChanged()) c.consume()
                                        } else {
                                            accX += dx
                                            accY += dy
                                            if (hypot(accX, accY) > viewConfiguration.touchSlop) {
                                                offsetXState.value += accX
                                                offsetYState.value += accY
                                                accX = 0f
                                                accY = 0f
                                                if (c.positionChanged()) c.consume()
                                            }
                                        }
                                    }
                                }
                                prev.clear()
                                for (p in pressed) prev[p.id] = p.position
                            }
                            prev.clear()
                        }
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onDoubleTap = {
                                if (scaleState.value <= 1.02f) {
                                    scaleState.value = 2.5f
                                } else {
                                    scaleState.value = 1f
                                    offsetXState.value = 0f
                                    offsetYState.value = 0f
                                }
                            },
                            onTap = {
                                if (scaleState.value <= 1.02f) {
                                    onClose()
                                } else {
                                    scaleState.value = 1f
                                    offsetXState.value = 0f
                                    offsetYState.value = 0f
                                }
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = urls[page],
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scaleState.value
                            scaleY = scaleState.value
                            translationX = offsetXState.value
                            translationY = offsetYState.value
                        },
                )
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                BasicText("×", style = tStyle(Color.White, 24, 28, FontWeight.Medium))
            }
            Spacer(Modifier.width(10.dp))
            BasicText(
                text = "${pagerState.currentPage + 1} / ${urls.size}",
                style = tStyle(Color.White, 15, 20, FontWeight.Medium),
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            BasicText(
                text = "左右滑动切换 · 双击放大 · 双指缩放",
                style = tStyle(Color.White.copy(alpha = 0.75f), 12, 16).copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
