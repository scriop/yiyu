package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.yiyu.app.HuJrsApp
import com.yiyu.app.data.CLEANUP_ITEMS
import com.yiyu.app.data.CleanupItemSpec
import com.yiyu.app.data.CleanupKind
import com.yiyu.app.data.folderBytes
import com.yiyu.app.data.formatStorageSize
import com.yiyu.app.data.sumSelectedBytes
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun dcStyle(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    color = color,
    fontSize = sp.sp,
    lineHeight = lh.sp,
    fontWeight = weight,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

private fun isPosterShareTmp(file: File): Boolean =
    file.isFile && file.name.startsWith("poster_") && file.name.endsWith(".png")

@Composable
fun DataCleanupScreen(onBack: () -> Unit) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()

    var sizes by remember { mutableStateOf(emptyMap<String, Long>()) }
    var sizesReady by remember { mutableStateOf(false) }
    var safeSel by remember { mutableStateOf(emptySet<String>()) }
    var cautionSel by remember { mutableStateOf(emptySet<String>()) }
    var busy by remember { mutableStateOf(false) }
    var confirmCaution by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }

    fun posterShareDir(): File? =
        appContext.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)?.let { File(it, "share") }

    LaunchedEffect(tick) {
        val computed = withContext(Dispatchers.IO) {
            CLEANUP_ITEMS.associate { spec ->
                val bytes = when (spec.kind) {
                    CleanupKind.IMAGE_HTTP -> (appContext as? HuJrsApp)?.imageDiskCacheBytes() ?: 0L
                    CleanupKind.DISK_DIRS -> spec.cacheDirNames.sumOf { name -> folderBytes(File(appContext.cacheDir, name)) }
                    CleanupKind.POSTER_TMP -> posterShareDir()
                        ?.listFiles()
                        ?.filter { isPosterShareTmp(it) }
                        ?.sumOf { it.length() }
                        ?: 0L
                }
                spec.id to bytes
            }
        }
        sizes = computed
        sizesReady = true
    }

    fun runClean(ids: Set<String>) {
        if (busy || ids.isEmpty()) return
        val freedBefore = sumSelectedBytes(sizes, ids)
        scope.launch {
            busy = true
            try {
                withContext(Dispatchers.IO) {
                    val app = appContext as? HuJrsApp
                    val targets = CLEANUP_ITEMS.filter { it.id in ids }
                    if (targets.any { it.kind == CleanupKind.IMAGE_HTTP }) {
                        app?.clearImageDiskCache()
                        runCatching { coil3.SingletonImageLoader.get(appContext).memoryCache?.clear() }
                    }
                    targets.filter { it.kind == CleanupKind.DISK_DIRS }.forEach { spec ->
                        spec.cacheDirNames.forEach { dirName ->
                            runCatching {
                                File(appContext.cacheDir, dirName).listFiles()?.forEach { child -> child.delete() }
                            }
                        }
                    }
                    if (targets.any { it.kind == CleanupKind.POSTER_TMP }) {
                        runCatching {
                            posterShareDir()?.listFiles()?.filter { isPosterShareTmp(it) }?.forEach { it.delete() }
                        }
                    }
                    if (targets.any { it.kind == CleanupKind.DISK_DIRS }) {
                        app?.repository?.clearDataMemoryCache()
                    }
                }
            } finally {
                busy = false
                safeSel = safeSel - ids
                cautionSel = cautionSel - ids
                tick++
                LiquidToastBus.show("已释放 " + formatStorageSize(freedBefore))
            }
        }
    }

    SubPageScaffold(title = "数据清理中心", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "dc_total") {
                Row(
                    modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(text = "本机缓存总占用", style = dcStyle(colors.text1, 15, 20, FontWeight.SemiBold))
                    BasicText(
                        text = if (sizesReady) formatStorageSize(sizes.values.sum()) else "统计中…",
                        style = dcStyle(colors.text2, 15, 20),
                    )
                }
            }

            item(key = "dc_safe_group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("放心清理")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp)) {
                        val items = CLEANUP_ITEMS.filter { !it.caution }
                        items.forEachIndexed { index, spec ->
                            CleanupRow(
                                spec = spec,
                                selected = spec.id in safeSel,
                                sizeText = if (sizesReady) formatStorageSize(sizes[spec.id] ?: 0L) else "…",
                                enabled = !busy,
                                showDivider = index < items.lastIndex,
                                onToggle = {
                                    safeSel = if (spec.id in safeSel) safeSel - spec.id else safeSel + spec.id
                                },
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            LiquidDialogButton(
                                text = if (busy) "清理中…" else "清理所选 ${formatStorageSize(sumSelectedBytes(sizes, safeSel))}",
                                primary = true,
                                onClick = { if (!busy && safeSel.isNotEmpty()) runClean(safeSel) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (busy || safeSel.isEmpty()) 0.45f else 1f),
                            )
                        }
                    }
                }
            }

            item(key = "dc_caution_group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("谨慎清理 · 默认不勾选")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp)) {
                        val items = CLEANUP_ITEMS.filter { it.caution }
                        items.forEachIndexed { index, spec ->
                            CleanupRow(
                                spec = spec,
                                selected = spec.id in cautionSel,
                                sizeText = if (sizesReady) formatStorageSize(sizes[spec.id] ?: 0L) else "…",
                                enabled = !busy,
                                showDivider = index < items.lastIndex,
                                onToggle = {
                                    cautionSel = if (spec.id in cautionSel) cautionSel - spec.id else cautionSel + spec.id
                                },
                            )
                        }
                        Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            LiquidDialogButton(
                                text = if (busy) "清理中…" else "清理谨慎项 ${formatStorageSize(sumSelectedBytes(sizes, cautionSel))}",
                                primary = true,
                                onClick = {
                                    if (!busy && cautionSel.isNotEmpty()) confirmCaution = true
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .alpha(if (busy || cautionSel.isEmpty()) 0.45f else 1f),
                            )
                        }
                    }
                }
            }

            item(key = "dc_safe_note") {
                Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(16.dp)) {
                    BasicText(text = "清理范围说明", style = dcStyle(colors.text1, 14, 20, FontWeight.SemiBold))
                    BasicText(
                        text = "只删除网络数据与图片缓存，绝不删除我的收藏、关注、提醒、屏蔽词、阅读位置和偏好设置，也不删除相册已保存的图片。机器翻译缓存清理后重新翻译会再次消耗翻译配额；谨慎项需勾选并二次确认后才会清理。",
                        style = dcStyle(colors.text2, 13, 20),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
        }
    }

    if (confirmCaution) {
        Dialog(
            onDismissRequest = { if (!busy) confirmCaution = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(LiquidDialogOverlayColor(colors.isDark)),
                contentAlignment = Alignment.Center,
            ) {
                LiquidDialogPanel(modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        BasicText(text = "清理所选谨慎缓存？", style = dcStyle(colors.text1, 17, 22, FontWeight.SemiBold))
                        BasicText(
                            text = "将清理已勾选的机器翻译缓存或临时海报文件。机器翻译清理后重翻会重新消耗翻译配额，操作不可撤销；不会删除收藏与相册已存图片。",
                            style = dcStyle(colors.text2, 14, 20),
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            LiquidDialogButton(
                                text = "取消",
                                primary = false,
                                onClick = { if (!busy) confirmCaution = false },
                                modifier = Modifier.weight(1f),
                            )
                            LiquidDialogButton(
                                text = "确认清理",
                                primary = false,
                                destructive = true,
                                onClick = {
                                    if (!busy) {
                                        confirmCaution = false
                                        runClean(cautionSel)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CleanupRow(
    spec: CleanupItemSpec,
    selected: Boolean,
    sizeText: String,
    enabled: Boolean,
    showDivider: Boolean,
    onToggle: () -> Unit,
) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .liquidRowPress(shape = RoundedCornerShape(0.dp), enabled = enabled, role = Role.Button, onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (selected) {
                Box(
                    modifier = Modifier.size(22.dp).background(colors.accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(text = "✓", style = dcStyle(Color.White, 12, 12, FontWeight.Bold))
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .border(1.5.dp, colors.text3.copy(alpha = 0.45f), CircleShape),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    text = spec.title,
                    style = dcStyle(colors.text1, 15, 20, FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                BasicText(
                    text = spec.subtitle,
                    style = dcStyle(colors.text3, 12, 16),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
            Spacer(Modifier.width(8.dp))
            BasicText(
                text = sizeText,
                style = dcStyle(colors.text2, 12, 16),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (showDivider) {
            Box(
                modifier = Modifier
                    .padding(start = 46.dp)
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(colors.hairline),
            )
        }
    }
}
