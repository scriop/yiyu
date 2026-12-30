package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kyant.shapes.Capsule
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.decodeBlockedThreadKeywords
import com.yiyu.app.data.decodeRecentThreads
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.solidGlassButton

private fun bkText(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    fontWeight = weight,
    lineHeight = lh.sp,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

@Composable
fun BlockedKeywordsScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
) {
    val colors = LiquidTheme.colors
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val words = remember(settings.blockedThreadKeywordsJson) { decodeBlockedThreadKeywords(settings.blockedThreadKeywordsJson) }
    val recentFive = remember(settings.recentThreadsJson) { decodeRecentThreads(settings.recentThreadsJson).take(5) }
    var input by remember { mutableStateOf("") }

    val onAdd: () -> Unit = {
        val ok = settingsStore.addBlockedThreadKeyword(input)
        if (ok) {
            input = ""
            LiquidToastBus.show("已添加")
        } else {
            LiquidToastBus.show("词为空、超长、已存在或已满 30 个")
        }
    }

    SubPageScaffold(
        title = "标题屏蔽词",
        onBack = onBack,
        rightAction = if (words.isEmpty()) null else {
            { _ ->
                Box(
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .widthIn(min = 56.dp)
                        .liquidButtonPress(onClick = {
                            settingsStore.clearBlockedThreadKeywords()
                            LiquidToastBus.show("已清空屏蔽词")
                        })
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    BasicText("清空", style = bkText(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                }
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) {
            item(key = "bk_input", contentType = "input") {
                Column {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(Capsule())
                                .background(colors.innerFill)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicTextField(
                                value = input,
                                onValueChange = { input = it },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                textStyle = bkText(colors.text1, 14, 20),
                                keyboardOptions = KeyboardOptions.Default,
                                decorationBox = { inner ->
                                    Box(contentAlignment = Alignment.CenterStart) {
                                        if (input.isEmpty()) {
                                            BasicText("输入屏蔽词（最长 30 字）", style = bkText(colors.text3, 13, 18), maxLines = 1, softWrap = false)
                                        }
                                        inner()
                                    }
                                },
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .heightIn(min = 44.dp)
                                .widthIn(min = 68.dp)
                                .solidGlassButton(Capsule())
                                .liquidButtonPress(onClick = onAdd)
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            BasicText("添加", style = bkText(colors.accentText, 14, 20, FontWeight.Medium), maxLines = 1, softWrap = false)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    GroupCaption("已设屏蔽词（${words.size} / 30）")
                }
            }

            item(key = "bk_words", contentType = "words_card") {
                if (words.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(vertical = 22.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BasicText("暂无屏蔽词", style = bkText(colors.text3, 14, 20), maxLines = 1)
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(vertical = 2.dp)) {
                        words.forEachIndexed { idx, w ->
                            Row(
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    text = w,
                                    style = bkText(colors.text1, 15, 20),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    softWrap = false,
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .widthIn(min = 52.dp)
                                        .liquidRowPress(RoundedCornerShape(8.dp), role = Role.Button, onClick = { settingsStore.removeBlockedThreadKeyword(w) }),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    BasicText("删除", style = bkText(colors.accentText, 13, 18, FontWeight.Medium), maxLines = 1, softWrap = false)
                                }
                            }
                            if (idx < words.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 16.dp)
                                        .height(0.5.dp)
                                        .background(colors.hairline),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "bk_recent_group", contentType = "recent") {
                Column {
                    GroupCaption("从最近浏览带入")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(20.dp).padding(horizontal = 16.dp, vertical = 4.dp)) {
                        if (recentFive.isEmpty()) {
                            BasicText(
                                "暂无最近浏览记录",
                                style = bkText(colors.text3, 13, 18),
                                modifier = Modifier.padding(vertical = 12.dp),
                                maxLines = 1,
                            )
                        } else {
                            recentFive.forEachIndexed { idx, r ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BasicText(
                                        text = r.title,
                                        style = bkText(colors.text1, 13, 18),
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        softWrap = false,
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .liquidRowPress(Capsule(), role = Role.Button, onClick = { input = r.title })
                                            .padding(horizontal = 4.dp, vertical = 6.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier.height(30.dp).background(colors.innerFill, Capsule()).padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            BasicText("带入编辑", style = bkText(colors.accentText, 12, 16, FontWeight.Medium), maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                                if (idx < recentFive.lastIndex) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(0.5.dp)
                                            .background(colors.hairline),
                                    )
                                }
                            }
                        }
                    }
                    SectionFooter("屏蔽词仅在首页、板块流与搜索结果的标题中忽略大小写过滤；收藏帖、正文与回复不受影响。")
                }
            }
        }
    }
}
