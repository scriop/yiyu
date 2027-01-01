package com.yiyu.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.BuildConfig
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.BACKUP_MAX_BYTES
import com.yiyu.app.data.ParsedBackup
import com.yiyu.app.data.buildBackupJson
import com.yiyu.app.data.decodeRecentEntries
import com.yiyu.app.data.decodeRecentThreads
import com.yiyu.app.data.mergeSettingsForRestore
import com.yiyu.app.data.parseBackupJson
import com.yiyu.app.remind.MatchReminderManager
import com.yiyu.app.remind.MatchResultReminderManager
import com.yiyu.app.remind.TradeAlertManager
import com.yiyu.app.ui.components.AccentTextButton
import com.yiyu.app.ui.components.LiquidDialogButton
import com.yiyu.app.ui.components.LiquidDialogOverlayColor
import com.yiyu.app.ui.components.LiquidDialogPanel
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.LiquidToastHost
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonPrimitive

private fun brTextStyle(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    color = color,
    fontSize = sp.sp,
    lineHeight = lh.sp,
    fontWeight = weight,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

private fun readJsonStringField(obj: kotlinx.serialization.json.JsonObject, key: String): String? {
    val p = obj[key] as? JsonPrimitive ?: return null
    return if (p.isString) p.content else null
}

@Composable
fun BackupRestoreScreen(repo: AppRepository, onBack: () -> Unit) {
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by repo.settingsStore.settings.collectAsStateWithLifecycle()
    val savedItems by repo.savedThreadsStore.items.collectAsStateWithLifecycle()

    var exporting by remember { mutableStateOf(false) }
    var pendingExportJson by remember { mutableStateOf<String?>(null) }
    var pendingImport by remember { mutableStateOf<ParsedBackup?>(null) }
    var mergeMode by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        repo.savedThreadsStore.ensureLoaded()
    }

    val createDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri == null) {
            exporting = false
            pendingExportJson = null
        } else {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val content = pendingExportJson ?: throw IllegalStateException("导出内容为空")
                        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IllegalStateException("无法写入目标文件")
                        stream.use { out -> out.write(content.toByteArray(Charsets.UTF_8)) }
                    }
                    LiquidToastBus.show("备份已导出")
                } catch (e: Exception) {
                    LiquidToastBus.show(e.message ?: "导出失败")
                } finally {
                    exporting = false
                    pendingExportJson = null
                }
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val parsed = withContext(Dispatchers.IO) {
                        val input = context.contentResolver.openInputStream(uri) ?: throw IllegalArgumentException("备份文件读取失败")
                        val bytes = input.use { it.readBytes() }
                        if (bytes.size > BACKUP_MAX_BYTES) throw IllegalArgumentException("备份文件过大（超过 5MB）")
                        parseBackupJson(String(bytes, Charsets.UTF_8))
                    }
                    mergeMode = true
                    pendingImport = parsed
                } catch (e: Exception) {
                    LiquidToastBus.show(e.message ?: "备份文件读取失败")
                }
            }
        }
    }

    val ft = decodeRecentEntries(settings.followedTeamsJson).size
    val fp = decodeRecentEntries(settings.followedPlayersJson).size
    val recentTotal = decodeRecentEntries(settings.recentTeamsJson).size +
        decodeRecentEntries(settings.recentPlayersJson).size +
        decodeRecentThreads(settings.recentThreadsJson).size
    val savedCount = savedItems.size

    SubPageScaffold(title = "本地备份与恢复", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "br_intro", contentType = "card") {
                Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    BasicText(
                        "把关注、收藏与偏好打包成一个本地文件，可保存到系统目录或发送给另一台手机，全程不上传服务器。",
                        style = brTextStyle(colors.text2, 13, 20),
                    )
                }
            }

            item(key = "br_contents", contentType = "card") {
                Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    BasicText("将备份的内容", style = brTextStyle(colors.text1, 15, 20, FontWeight.SemiBold))
                    Spacer(Modifier.height(6.dp))
                    val rows = listOf(
                        "关注球队与球员" to "$ft 队 · $fp 人",
                        "我的收藏与最近浏览" to "$savedCount 帖 · $recentTotal 项",
                        "搜索历史与标题屏蔽词" to "本机全部",
                        "开赛 / 完赛 / 交易提醒" to "恢复后自动重排",
                        "外观主题与联赛显示" to "含液态玻璃设置",
                    )
                    rows.forEachIndexed { idx, (label, value) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().height(40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            BasicText(label, style = brTextStyle(colors.text1, 14, 20), maxLines = 1, softWrap = false)
                            Spacer(Modifier.width(8.dp))
                            BasicText(
                                value,
                                style = brTextStyle(colors.text2, 13, 18),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (idx < rows.lastIndex) {
                            Box(Modifier.fillMaxWidth().height(0.5.dp).background(colors.hairline))
                        }
                    }
                }
            }

            item(key = "br_export_card", contentType = "card") {
                Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    BasicText("导出备份", style = brTextStyle(colors.text1, 15, 20, FontWeight.SemiBold))
                    Spacer(Modifier.height(4.dp))
                    BasicText("生成带日期命名的 .json 文件，保存位置由你选择。", style = brTextStyle(colors.text2, 12, 18))
                    Spacer(Modifier.height(12.dp))
                    AccentTextButton(
                        text = "导出备份文件",
                        onClick = {
                            if (exporting) return@AccentTextButton
                            scope.launch {
                                exporting = true
                                try {
                                    val json = withContext(Dispatchers.IO) {
                                        val s = repo.settingsStore.settings.value
                                        val saved = repo.savedThreadsStore.snapshotForBackup()
                                        buildBackupJson(s, saved, System.currentTimeMillis(), "v" + BuildConfig.VERSION_NAME)
                                    }
                                    pendingExportJson = json
                                    val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(System.currentTimeMillis()))
                                    createDocLauncher.launch("onefield-backup-$stamp.json")
                                } catch (e: Exception) {
                                    exporting = false
                                    pendingExportJson = null
                                    LiquidToastBus.show(e.message ?: "导出失败")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "br_import_card", contentType = "card") {
                Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    BasicText("从备份恢复", style = brTextStyle(colors.text1, 15, 20, FontWeight.SemiBold))
                    Spacer(Modifier.height(4.dp))
                    BasicText("选择此前导出的 .json 文件，先预览内容再确认写入。", style = brTextStyle(colors.text2, 12, 18))
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .clip(CircleShape)
                            .background(colors.innerFill)
                            .liquidButtonPress {
                                runCatching {
                                    openDocLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
                                }.onFailure { e ->
                                    LiquidToastBus.show(e.message ?: "备份文件读取失败")
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("选择备份文件 (.json)", style = brTextStyle(colors.text1, 15, 20, FontWeight.Medium), maxLines = 1)
                    }
                }
            }

            item(key = "br_footer", contentType = "footer") {
                SectionFooter("首次启动免责同意状态、安装包与相册已存图片不包含在备份内。")
            }
        }
    }

    val currentImport = pendingImport
    if (currentImport != null) {
        val bFt = decodeRecentEntries(readJsonStringField(currentImport.settings, "followedTeamsJson")).size
        val bFp = decodeRecentEntries(readJsonStringField(currentImport.settings, "followedPlayersJson")).size
        val bSaved = currentImport.savedThreads.size
        val timeLabel = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(currentImport.exportedAtMs))

        Dialog(
            onDismissRequest = { if (!busy) pendingImport = null },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
        ) {
            Box(
                modifier = Modifier.fillMaxSize().background(LiquidDialogOverlayColor(colors.isDark)),
                contentAlignment = Alignment.Center,
            ) {
                LiquidDialogPanel(
                    Modifier.fillMaxWidth().padding(horizontal = 32.dp),
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        BasicText("确认恢复备份？", style = brTextStyle(colors.text1, 17, 22, FontWeight.SemiBold))
                        Spacer(Modifier.height(14.dp))
                        Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.innerFill).padding(horizontal = 12.dp, vertical = 10.dp)) {
                            val infoRows = listOf(
                                "备份时间" to timeLabel,
                                "App 版本" to currentImport.appVersion.ifBlank { "-" },
                                "文件内容" to "关注 ${bFt}队·${bFp}人 · 收藏 ${bSaved}帖",
                            )
                            infoRows.forEach { (label, value) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    BasicText(label, style = brTextStyle(colors.text2, 12, 20), maxLines = 1, softWrap = false)
                                    Spacer(Modifier.width(8.dp))
                                    BasicText(
                                        value,
                                        style = brTextStyle(colors.text1, 12, 20, FontWeight.Medium),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        BasicText("恢复方式", style = brTextStyle(colors.text1, 13, 18, FontWeight.SemiBold))
                        Spacer(Modifier.height(8.dp))

                        BackupModeOption(
                            title = "合并去重（推荐）",
                            subtitle = "保留本机现有数据，重复项自动合并",
                            selected = mergeMode,
                            enabled = !busy,
                            onClick = { mergeMode = true },
                        )
                        Spacer(Modifier.height(8.dp))
                        BackupModeOption(
                            title = "完全覆盖",
                            subtitle = "清空对应列表后写入备份内容",
                            selected = !mergeMode,
                            enabled = !busy,
                            onClick = { mergeMode = false },
                        )

                        Spacer(Modifier.height(16.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            LiquidDialogButton(
                                text = "取消",
                                primary = false,
                                onClick = { if (!busy) pendingImport = null },
                                modifier = Modifier.weight(1f),
                            )
                            LiquidDialogButton(
                                text = "确认恢复",
                                primary = true,
                                onClick = {
                                    if (busy) return@LiquidDialogButton
                                    scope.launch {
                                        busy = true
                                        try {
                                            val replace = !mergeMode
                                            withContext(Dispatchers.IO) {
                                                val curSettings = repo.settingsStore.settings.value
                                                repo.settingsStore.importBackupSettings(
                                                    mergeSettingsForRestore(curSettings, currentImport.settings, replace),
                                                )
                                                repo.savedThreadsStore.importItems(currentImport.savedThreads, replace)
                                            }
                                            val appCtx = context.applicationContext
                                            MatchReminderManager.rescheduleAllOnAppStart(appCtx, repo.settingsStore)
                                            MatchResultReminderManager.rescheduleAllOnAppStart(appCtx, repo.settingsStore)
                                            if (repo.settingsStore.settings.value.tradeAlertEnabled) {
                                                TradeAlertManager.ensureScheduledOnAppStart(appCtx, repo.settingsStore)
                                            } else {
                                                TradeAlertManager.cancel(appCtx, repo.settingsStore)
                                            }
                                            pendingImport = null
                                            busy = false
                                            LiquidToastBus.show("已恢复备份数据")
                                        } catch (e: Exception) {
                                            busy = false
                                            LiquidToastBus.show(e.message ?: "恢复失败")
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                LiquidToastHost(modifier = Modifier.align(Alignment.BottomCenter))
            }
        }
    }
}

@Composable
private fun BackupModeOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .border(1.dp, if (selected) colors.accent else colors.edgeRing, shape)
            .liquidRowPress(shape, role = Role.RadioButton, onClick = { if (enabled) onClick() })
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .then(
                    if (selected) Modifier.background(colors.accent, CircleShape)
                    else Modifier.border(1.5.dp, colors.text3.copy(alpha = 0.5f), CircleShape),
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Box(Modifier.size(8.dp).background(Color.White, CircleShape))
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            BasicText(title, style = brTextStyle(colors.text1, 14, 20, FontWeight.SemiBold), maxLines = 1, softWrap = false)
            Spacer(Modifier.height(2.dp))
            BasicText(subtitle, style = brTextStyle(colors.text2, 12, 16), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
