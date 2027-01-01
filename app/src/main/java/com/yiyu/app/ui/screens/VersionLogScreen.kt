package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yiyu.app.BuildConfig
import com.yiyu.app.data.AppVersionLogEntry
import com.yiyu.app.data.BUILT_IN_VERSION_LOGS
import com.yiyu.app.data.resolveCurrentLogEntry
import com.yiyu.app.data.update.ReleaseImportance
import com.yiyu.app.data.update.importanceFromId
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard

private fun vlogStyle(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal) = TextStyle(
    color = color,
    fontSize = sp.sp,
    lineHeight = lh.sp,
    fontWeight = weight,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

@Composable
fun VersionLogScreen(onBack: () -> Unit) {
    val colors = LiquidTheme.colors
    val installedVersionName = BuildConfig.VERSION_NAME
    var tab by remember { mutableIntStateOf(0) }

    SubPageScaffold(title = "当前版本日志", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item(key = "vlog_seg") {
                LargeSegmentedControl(
                    options = listOf("当前版本", "全部历史版本"),
                    selectedIndex = tab,
                    onSelected = { tab = it },
                    backdrop = null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (tab == 0) {
                val resolved = resolveCurrentLogEntry(BUILT_IN_VERSION_LOGS, installedVersionName)
                if (resolved != null) {
                    item(key = "vlog_current_${resolved.first.version}") {
                        VersionLogCard(
                            entry = resolved.first,
                            exact = resolved.second,
                            installedVersionName = installedVersionName,
                            compactSecondary = false,
                        )
                    }
                } else {
                    item(key = "vlog_empty") {
                        Column(
                            modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(16.dp),
                        ) {
                            BasicText(
                                text = "暂无与安装版本 v$installedVersionName 对应的内置日志",
                                style = vlogStyle(colors.text2, 13, 20),
                            )
                        }
                    }
                }
            } else {
                items(BUILT_IN_VERSION_LOGS, key = { "vlog_${it.version}" }) { entry ->
                    VersionLogCard(
                        entry = entry,
                        exact = entry.version == installedVersionName,
                        installedVersionName = installedVersionName,
                        compactSecondary = true,
                    )
                }
            }
        }
    }
}

@Composable
private fun VersionLogCard(
    entry: AppVersionLogEntry,
    exact: Boolean,
    installedVersionName: String,
    compactSecondary: Boolean,
) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(text = "v${entry.version}", style = vlogStyle(colors.accentText, 17, 22, FontWeight.SemiBold))
            BasicText(text = entry.date, style = vlogStyle(colors.text3, 12, 16))
        }
        if (compactSecondary) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (exact) {
                    Box(
                        modifier = Modifier
                            .background(colors.innerFill, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        BasicText(text = "当前安装版本", style = vlogStyle(colors.accentText, 11, 13))
                    }
                }
                BasicText(text = "内置离线日志 · 无需联网", style = vlogStyle(colors.text3, 12, 16))
            }
        } else if (exact) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .background(colors.innerFill, RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    BasicText(text = "当前安装版本", style = vlogStyle(colors.accentText, 11, 13))
                }
                BasicText(text = "内置离线日志 · 无需联网", style = vlogStyle(colors.text3, 12, 16))
            }
        } else {
            BasicText(
                text = "安装版本 v$installedVersionName · 对应最近发布日志",
                style = vlogStyle(colors.text3, 12, 16),
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        val levelImp = importanceFromId(entry.level)
        val (levelBg, levelFg) = when (levelImp) {
            ReleaseImportance.MAJOR -> Pair(colors.accentFill, Color.White)
            ReleaseImportance.RECOMMENDED -> Pair(colors.innerFill, colors.accentText)
            ReleaseImportance.MINOR -> Pair(colors.innerFill, colors.text3)
        }
        Box(
            modifier = Modifier
                .padding(top = 8.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(levelBg)
                .padding(horizontal = 9.dp, vertical = 3.dp),
        ) {
            BasicText(
                text = levelImp.badgeLabel,
                style = vlogStyle(levelFg, 11, 14, FontWeight.SemiBold),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (entry.headline.isNotBlank()) {
            BasicText(
                text = entry.headline,
                modifier = Modifier.padding(top = 6.dp),
                style = vlogStyle(colors.text1, 13, 18, FontWeight.Medium),
            )
        }
        entry.groups.forEach { (groupName, lines) ->
            if (lines.isNotEmpty()) {
                BasicText(
                    text = groupName,
                    style = vlogStyle(colors.text1, 14, 20, FontWeight.SemiBold),
                    modifier = Modifier.padding(top = 14.dp),
                )
                lines.forEach { line ->
                    BasicText(
                        text = "· $line",
                        style = TextStyle(
                            color = colors.text1,
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 4.dp),
                    )
                }
            }
        }
    }
}
