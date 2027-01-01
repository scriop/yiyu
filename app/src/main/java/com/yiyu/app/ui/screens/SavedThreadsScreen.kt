package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.kyant.shapes.Capsule
import com.yiyu.app.data.SavedThreadItem
import com.yiyu.app.data.SavedThreadsStore
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.decodeThreadReadProgress
import com.yiyu.app.data.filterAndSortSavedThreads
import com.yiyu.app.data.pageForThread
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton
import com.yiyu.app.ui.navigation.ThreadRoute

private fun savedText(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal, align: TextAlign = TextAlign.Start): TextStyle =
    TextStyle(
        color = color,
        fontSize = sp.sp,
        lineHeight = lh.sp,
        fontWeight = weight,
        textAlign = align,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )

@Composable
fun SavedThreadsScreen(
    savedStore: SavedThreadsStore,
    onBack: () -> Unit,
    onOpenThread: (ThreadRoute) -> Unit,
    settingsStore: SettingsStore? = null,
) {
    val colors = LiquidTheme.colors
    val savedSettings = if (settingsStore != null) settingsStore.settings.collectAsStateWithLifecycle().value else null
    val progressMap = remember(savedSettings?.threadReadProgressJson) { decodeThreadReadProgress(savedSettings?.threadReadProgressJson) }
    LaunchedEffect(Unit) { savedStore.ensureLoaded() }
    val items = savedStore.items.collectAsStateWithLifecycle().value
    var editing by remember { mutableStateOf(false) }
    var selectedTids by remember { mutableStateOf<Set<String>>(emptySet()) }
    var confirmDelete by remember { mutableStateOf(false) }
    var pendingDeleteTids by remember { mutableStateOf<Set<String>>(emptySet()) }

    val setEditing: (Boolean) -> Unit = { next ->
        editing = next
        if (!next) selectedTids = emptySet()
    }
    var queryText by rememberSaveable { mutableStateOf("") }
    var selectedBoard by rememberSaveable { mutableStateOf("") }
    var byLights by rememberSaveable { mutableStateOf(false) }
    val filtered = remember(items, queryText, selectedBoard, byLights) {
        filterAndSortSavedThreads(items, queryText, selectedBoard, byLights)
    }
    val boardCounts = remember(items) {
        items.groupingBy { it.boardName }.eachCount().filterKeys { it.isNotBlank() }
            .entries.sortedByDescending { it.value }.take(8)
    }

    LaunchedEffect(items) {
        val alive = items.mapTo(HashSet()) { it.tid }
        val pruned = selectedTids.filterTo(HashSet()) { it in alive }
        if (pruned != selectedTids) selectedTids = pruned
        if (editing && items.isEmpty()) setEditing(false)
        if (items.isEmpty() && confirmDelete) {
            confirmDelete = false
            pendingDeleteTids = emptySet()
        }
    }

    if (confirmDelete && pendingDeleteTids.isNotEmpty()) {
        Dialog(
            onDismissRequest = { confirmDelete = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(LiquidDialogOverlayColor(colors.isDark))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { confirmDelete = false },
                )
                LiquidDialogPanel(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .widthIn(max = 320.dp)
                        .fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        BasicText(
                            text = "确认删除收藏",
                            style = savedText(colors.text1, 17, 22, FontWeight.SemiBold),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(8.dp))
                        BasicText(
                            text = "将从本机移除选中的 ${pendingDeleteTids.size} 条收藏，原帖与最近浏览记录不受影响。",
                            style = savedText(colors.text2, 13, 19),
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LiquidDialogButton(
                                text = "取消",
                                primary = false,
                                onClick = { confirmDelete = false },
                                modifier = Modifier.weight(1f),
                            )
                            LiquidDialogButton(
                                text = "确认删除",
                                primary = true,
                                onClick = {
                                    val toRemove = pendingDeleteTids
                                    val n = toRemove.size
                                    confirmDelete = false
                                    pendingDeleteTids = emptySet()
                                    savedStore.remove(toRemove)
                                    selectedTids = emptySet()
                                    if (items.size - n <= 0) setEditing(false)
                                    LiquidToastBus.show("已取消收藏 $n 条")
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }

    SubPageScaffold(
        title = "我的收藏",
        onBack = onBack,
        rightAction = if (items.isEmpty()) null else {
            { _ ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 56.dp)
                        .liquidButtonPress(onClick = { setEditing(!editing) })
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    BasicText(
                        text = if (editing) "完成" else "编辑",
                        style = savedText(colors.accentText, 15, 20, FontWeight.Medium),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        },
        bottomBar = if (editing && items.isNotEmpty()) {
            { _ ->
                val allSelected = items.isNotEmpty() && items.all { it.tid in selectedTids }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .weight(0.36f)
                            .solidGlassButton(Capsule())
                            .liquidButtonPress(onClick = {
                                selectedTids = if (allSelected) emptySet() else items.mapTo(HashSet()) { it.tid }
                            }),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = if (allSelected) "取消全选" else "全选",
                            style = savedText(colors.text1, 15, 20, FontWeight.Medium),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .weight(0.64f)
                            .clip(Capsule())
                            .background(colors.accentFill)
                            .liquidButtonPress(onClick = {
                                if (selectedTids.isEmpty()) {
                                    LiquidToastBus.show("请先选择要取消的收藏")
                                } else {
                                    pendingDeleteTids = selectedTids
                                    confirmDelete = true
                                }
                            }),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText(
                            text = "取消收藏所选 ${selectedTids.size} 条",
                            style = savedText(Color.White, 15, 20, FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        } else null,
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (items.isEmpty()) {
                item(key = "saved_empty", contentType = "empty") {
                    Column(
                        modifier = Modifier.fillMaxWidth().glassCard(26.dp).padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        BasicText(
                            text = "还没有收藏帖子",
                            style = savedText(colors.text1, 15, 22, FontWeight.SemiBold, TextAlign.Center),
                            maxLines = 1,
                        )
                        Spacer(Modifier.height(8.dp))
                        BasicText(
                            text = "在帖子详情右上角点书签图标即可收藏到本机，不登录、不上传服务器",
                            style = savedText(colors.text2, 13, 18, FontWeight.Normal, TextAlign.Center),
                        )
                    }
                }
            } else {
                item(key = "saved_search_box", contentType = "saved_search_box") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                            .clip(Capsule())
                            .background(colors.innerFill)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicTextField(
                            value = queryText,
                            onValueChange = { queryText = it },
                            modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                            textStyle = savedText(colors.text1, 14, 20),
                            singleLine = true,
                            decorationBox = { inner ->
                                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
                                    if (queryText.isEmpty()) {
                                        BasicText("搜索收藏标题或作者", style = savedText(colors.text3, 14, 20), maxLines = 1)
                                    }
                                    inner()
                                }
                            },
                        )
                        if (queryText.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { queryText = "" }),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("×", style = savedText(colors.text2, 16, 20, FontWeight.Medium), maxLines = 1)
                            }
                        }
                    }
                }
                item(key = "saved_filter_bar", contentType = "saved_filter_bar") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item(key = "saved_board_all", contentType = "board_chip") {
                                Box(
                                    modifier = Modifier.heightIn(min = 44.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { selectedBoard = "" }),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val active = selectedBoard.isEmpty() || selectedBoard == "全部"
                                    Box(
                                        modifier = Modifier
                                            .height(32.dp)
                                            .then(
                                                if (active) Modifier.solidGlassButton(Capsule())
                                                else Modifier.glassCapsule(backdrop = null),
                                            )
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText("全部 ${items.size}", style = savedText(if (active) colors.accentText else colors.text1, 12, 16, if (active) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                            items(items = boardCounts, key = { it.key }, contentType = { "board_chip" }) { (b, _) ->
                                Box(
                                    modifier = Modifier.heightIn(min = 44.dp).clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { selectedBoard = b }),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val active = selectedBoard == b
                                    Box(
                                        modifier = Modifier
                                            .height(32.dp)
                                            .then(
                                                if (active) Modifier.solidGlassButton(Capsule())
                                                else Modifier.glassCapsule(backdrop = null),
                                            )
                                            .padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText(b, style = savedText(if (active) colors.accentText else colors.text1, 12, 16, if (active) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText("共 ${filtered.size} 条", style = savedText(colors.text3, 12, 16))
                            Row(
                                modifier = Modifier.clip(RoundedCornerShape(15.dp)).background(colors.innerFill).padding(2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                listOf(false to "最近收藏", true to "点亮最多").forEach { (sortVal, label) ->
                                    val active = byLights == sortVal
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .clip(RoundedCornerShape(15.dp))
                                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, role = Role.Button, onClick = { byLights = sortVal }),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .height(30.dp)
                                                .then(if (active) Modifier.solidGlassButton(RoundedCornerShape(15.dp)) else Modifier)
                                                .padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicText(label, style = savedText(if (active) colors.accentText else colors.text2, 12, 16, if (active) FontWeight.SemiBold else FontWeight.Medium), maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (filtered.isEmpty()) {
                    item(key = "saved_no_match", contentType = "saved_no_match") {
                        Box(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(24.dp), contentAlignment = Alignment.Center) {
                            BasicText("无匹配收藏", style = savedText(colors.text2, 14, 20))
                        }
                    }
                }
                items(items = filtered, key = { it.tid }, contentType = { "saved_item" }) { e: SavedThreadItem ->
                    val isSel = e.tid in selectedTids
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(20.dp)
                            .liquidRowPress(RoundedCornerShape(20.dp), role = Role.Button) {
                                if (editing) {
                                    selectedTids = if (isSel) selectedTids - e.tid else selectedTids + e.tid
                                } else {
                                    onOpenThread(ThreadRoute(tid = e.tid, boardName = e.boardName))
                                }
                            }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (editing) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(if (isSel) colors.accentFill else Color.Transparent)
                                    .border(if (isSel) 0.dp else 1.5.dp, if (isSel) colors.accentFill else colors.text3, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isSel) {
                                    AppIcon(pathData = AppIcons.Check, tint = Color.White, size = 14.dp, strokeWidth = 2.4f)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                text = e.title,
                                style = savedText(colors.text1, 15, 21, FontWeight.Medium),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(6.dp))
                            val line1 = listOf(e.authorName, e.boardName).filter { it.isNotBlank() }.joinToString(" · ")
                            if (line1.isNotBlank()) {
                                BasicText(
                                    text = line1,
                                    style = savedText(colors.text2, 12, 16),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            val line2 = buildString {
                                append("点亮 ${e.lights} · 回复 ${e.replyCount}")
                                if (e.createdAtText.isNotBlank()) append(" · ${e.createdAtText}")
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = line2,
                                    style = savedText(colors.text3, 12, 16),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                    modifier = Modifier.weight(1f),
                                )
                                val readPg = pageForThread(progressMap, e.tid)
                                if (savedSettings != null && savedSettings.recordThreadReadPosition && readPg >= 2) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(colors.innerFill).padding(horizontal = 6.dp, vertical = 1.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText("读至 P$readPg", style = savedText(colors.accentText, 10, 14, FontWeight.SemiBold), maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                        val cover = e.coverUrl?.takeIf { it.isNotBlank() }
                        if (cover != null) {
                            Spacer(Modifier.width(10.dp))
                            AsyncImage(
                                model = cover,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(width = 84.dp, height = 64.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.innerFill),
                                contentScale = ContentScale.Crop,
                            )
                        }
                    }
                }
            }
        }
    }
}
