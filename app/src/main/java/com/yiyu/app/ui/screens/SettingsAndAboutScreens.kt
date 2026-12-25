package com.yiyu.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yiyu.app.BuildConfig
import com.yiyu.app.HuJrsApp
import com.yiyu.app.R
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.ui.components.AccentTextButton
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.legal.LegalCopy
import com.yiyu.app.ui.liquidglass.AccentPresets
import com.yiyu.app.ui.liquidglass.GlassLookLevels
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LargeSegmentedControl
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidSlider
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.glassCard
import kotlin.math.roundToInt

@Composable
fun AppearanceScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
) {
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors

    SubPageScaffold(title = "外观与玻璃", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "cap_theme", contentType = "caption") {
                GroupCaption("外观模式")
            }
            item(key = "theme_mode_card", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(16.dp),
                ) {
                    val modes = listOf("system", "light", "dark")
                    LargeSegmentedControl(
                        options = listOf("跟随系统", "浅色玻璃", "深色玻璃"),
                        selectedIndex = when (settings.themeMode) {
                            "light" -> 1
                            "dark" -> 2
                            else -> 0
                        },
                        onSelected = { i -> settingsStore.setThemeMode(modes[i]) },
                        modifier = Modifier.fillMaxWidth(),
                        backdrop = LocalContentBackdrop.current,
                        reduceMotion = settings.motionReduced,
                    )
                }
            }
            item(key = "foot_theme", contentType = "footer") {
                SectionFooter("默认「跟随系统」，随系统深浅色自动切换；手动选择浅色或深色则固定应用内外观，不更改系统全局设置。")
            }

            item(key = "cap_accent", contentType = "caption") {
                GroupCaption("主题强调色")
            }
            item(key = "accent_card", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    AccentPresets.forEachIndexed { i, preset ->
                        val active = settings.accentIndex == i
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .clickable(role = Role.Button, onClick = { settingsStore.setAccentIndex(i) })
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .background(preset.color, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (active) {
                                        AppIcon(AppIcons.Check, Color.White, size = 16.dp, strokeWidth = 2.6f)
                                    }
                                }
                                BasicText(
                                    text = preset.label,
                                    style = TextStyle(
                                        color = colors.text1,
                                        fontSize = 17.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                        lineHeight = 22.sp,
                                        letterSpacing = 0.sp,
                                        lineHeightStyle = LiquidLineHeightStyle,
                                    ),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                )
                            }
                            if (i < AccentPresets.lastIndex) {
                                Box(
                                    Modifier
                                        .fillMaxWidth()
                                        .padding(start = 60.dp)
                                        .height(0.5.dp)
                                        .background(colors.hairline),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "cap_glass", contentType = "caption") {
                GroupCaption("液态玻璃与动效")
            }
            item(key = "glass_level_card", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            "玻璃通透度",
                            style = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                        BasicText(
                            GlassLookLevels[settings.glassLevel.coerceIn(0, 4)],
                            style = TextStyle(color = colors.accent, fontSize = 15.sp, fontWeight = FontWeight.Medium, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 14.dp),
                    ) {
                        LiquidSlider(
                            value = { settings.glassLevel.toFloat() },
                            onValueChange = { v -> settingsStore.setGlassLevel(v.roundToInt()) },
                            valueRange = 0f..4f,
                            visibilityThreshold = 0.01f,
                            backdrop = LocalContentBackdrop.current,
                            modifier = Modifier.fillMaxWidth(),
                            snapIntervals = 4,
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(0.5.dp)
                            .background(colors.hairline),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .toggleable(
                                value = settings.motionReduced,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Switch,
                                onValueChange = { settingsStore.setMotionReduced(it) },
                            )
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BasicText(
                            "减少动态效果",
                            style = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(12.dp))
                        GlassSwitch(
                            checked = settings.motionReduced,
                            onCheckedChange = { settingsStore.setMotionReduced(it) },
                            reduceMotion = settings.motionReduced,
                        )
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(0.5.dp)
                            .background(colors.hairline),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 64.dp)
                            .toggleable(
                                value = settings.festivalCards,
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Switch,
                                onValueChange = { settingsStore.setFestivalCards(it) },
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                "节日卡片装饰",
                                style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(2.dp))
                            BasicText(
                                "圣诞、春节等节日期间自动装扮比赛卡片",
                                style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        GlassSwitch(
                            checked = settings.festivalCards,
                            onCheckedChange = { settingsStore.setFestivalCards(it) },
                            reduceMotion = settings.motionReduced,
                        )
                    }
                }
            }
            item(key = "foot_glass", contentType = "footer") {
                SectionFooter("通透度分为超清、清透、默认、柔润、全着色五档，档位越高越柔润；减少动态效果会关闭页面推入返回滑动与滑块过冲。")
            }
        }
    }
}

@Composable
private fun SettingLabel(text: String) {
    BasicText(
        text,
        style = TextStyle(color = LiquidTheme.colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
    )
}

@Composable
fun AboutScreen(
    onOpenLegal: (String) -> Unit,
    onBack: () -> Unit,
    checkingUpdate: Boolean = false,
    autoCheckUpdate: Boolean = true,
    onCheckUpdate: () -> Unit = {},
    onToggleAutoCheck: (Boolean) -> Unit = {},
    motionReduced: Boolean = false,
    onOpenDataSources: () -> Unit = {},
) {
    val colors = LiquidTheme.colors

    SubPageScaffold(title = "关于", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "brand", contentType = "brand") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "一域品牌图标",
                        modifier = Modifier.size(64.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Column {
                        BasicText("一域", style = TextStyle(color = colors.text1, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                        Spacer(Modifier.height(3.dp))
                        BasicText("ONEFIELD · 不止于比赛", style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                        Spacer(Modifier.height(6.dp))
                        BasicText("v${BuildConfig.VERSION_NAME} · GPL-3.0 开源", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    }
                }
            }

            item(key = "update_card", contentType = "update") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(26.dp),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .clickable(enabled = !checkingUpdate, role = Role.Button, onClick = onCheckUpdate)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "检查更新",
                                    style = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                BasicText(
                                    text = "当前版本 v${BuildConfig.VERSION_NAME}",
                                    style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (checkingUpdate) {
                                BasicText(
                                    text = "检查中…",
                                    style = TextStyle(color = colors.accent, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                )
                            } else {
                                AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .padding(start = 16.dp)
                                .fillMaxWidth()
                                .height(0.5.dp)
                                .background(colors.hairline),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 64.dp)
                                .toggleable(
                                    value = autoCheckUpdate,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Switch,
                                    onValueChange = { onToggleAutoCheck(it) },
                                )
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                BasicText(
                                    text = "自动检查更新",
                                    style = TextStyle(color = colors.text1, fontSize = 16.sp, lineHeight = 21.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(3.dp))
                                BasicText(
                                    text = "每次打开应用时自动检测新版本",
                                    style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            GlassSwitch(
                                checked = autoCheckUpdate,
                                onCheckedChange = onToggleAutoCheck,
                                reduceMotion = motionReduced,
                            )
                        }
                    }
                    BasicText(
                        text = "安装包下载自 Gitee 发布仓库；检测与下载不读取账号 Cookie。",
                        modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp),
                        style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "disclaimer_card", contentType = "disclaimer") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                ) {
                    SettingLabel("非官方免责声明")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "一域为个人独立开发的第三方客户端，与虎扑官方无任何隶属、合作或背书关系。应用内帖子、图片与文字来自虎扑公开网页与接口，内容版权归虎扑平台与原用户作者所有；比赛赛程来自虎扑公开赛程接口，胜率与模型预测概率来自 ESPN 公开赛况模型，仅供观赛参考。应用不含广告或第三方统计埋点 SDK，Cookie 仅保存在本机。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "legal_entries", contentType = "entries") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp),
                ) {
                    LegalCopy.LEGAL_ENTRY_TITLES.forEachIndexed { i, title ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable(role = Role.Button, onClick = { onOpenLegal(title) })
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            BasicText(title, style = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                            AppIcon(AppIcons.Chevron, colors.text3, size = 16.dp, strokeWidth = 2f)
                        }
                        if (i < LegalCopy.LEGAL_ENTRY_TITLES.lastIndex) {
                            Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(colors.hairline))
                        }
                    }
                }
            }

            item(key = "data_sources_entry", contentType = "entry") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(role = Role.Button, onClick = onOpenDataSources)
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(colors.accentSoft, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(AppIcons.Data, colors.accent, size = 17.dp)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            BasicText(
                                "数据来源",
                                style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.Normal, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                            )
                            Spacer(Modifier.height(3.dp))
                            BasicText(
                                "社区内容、赛程比分与胜率模型说明",
                                style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        AppIcon(AppIcons.Chevron, colors.text3, size = 16.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun DataSourcesScreen(onBack: () -> Unit) {
    val colors = LiquidTheme.colors

    SubPageScaffold(title = "数据来源", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "ds_card_community", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                ) {
                    SettingLabel("社区与赛程比分")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "社区帖子、回帖、板块与搜索内容来自虎扑公开网页与公开接口；比赛赛程与比分主要来自虎扑公开赛程接口，NBA 比赛结合 ESPN 公开比分数据补全状态与队徽；文字直播实录与部分球员中文名参考虎扑公开比赛资料。内容版权归虎扑平台与原用户作者所有。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "ds_card_prob", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                ) {
                    SettingLabel("胜率与模型预测")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "比赛胜率走势与赛前模型预测概率来自 ESPN 公开赛况模型（winprobability 与 predictor）。概率数值仅作观赛参考，不代表任何结果承诺；部分场次未提供赛前模型预测时，应用内不展示该概率。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "ds_card_stats", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                ) {
                    SettingLabel("球队、球员与场馆数据")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "积分榜、球队战绩、球员技术统计与赛季场均、伤停报告、数据王、交锋与场馆信息来自 ESPN 公开赛况与统计接口；队徽、赛事名称与相关商标权利归 ESPN、虎扑或各自原始权利人所有。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "ds_footer", contentType = "footer") {
                SectionFooter("一域为非官方第三方客户端，与虎扑、ESPN 均无隶属、合作或背书关系。")
            }
        }
    }
}

@Composable
fun LegalDetailScreen(title: String, onBack: () -> Unit) {
    val colors = LiquidTheme.colors
    val text = remember(title) { LegalCopy.legalTextFor(title) }

    SubPageScaffold(title = title, onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
        ) {
            item(key = "legal_body_$title", contentType = "legal_text") {
                if (text.isBlank()) {
                    Box(Modifier.fillMaxWidth().glassCard(26.dp).padding(24.dp), contentAlignment = Alignment.Center) {
                        BasicText("未找到该法律文档", style = TextStyle(color = colors.text2, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassCard(26.dp)
                            .padding(18.dp),
                    ) {
                        BasicText(
                            text = text,
                            style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LoginPlaceholderScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val app = context.applicationContext as HuJrsApp
    val cookieStore = app.cookieStore
    var hasCookie by remember { mutableStateOf(cookieStore.hasCookie()) }
    val colors = LiquidTheme.colors

    SubPageScaffold(title = "账号登录", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "login_card", contentType = "login_card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(20.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(colors.accentSoft, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            AppIcon(AppIcons.Shield, colors.accent, size = 22.dp, strokeWidth = 1.9f)
                        }
                        BasicText("WebView 官方登录入口占位", style = TextStyle(color = colors.text1, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                    }
                    Spacer(Modifier.height(14.dp))
                    BasicText(
                        "本阶段（阶段 1 垂直切片）已预留 CookieStore 接口与本地私有存储实现；WebView 接管虎扑官方登录页将在下一阶段开启。\n\n" +
                            "安全边界：\n" +
                            "· Cookie 仅写入应用私有 SharedPreferences，保存在本机；\n" +
                            "· 网络层只在请求虎扑域名（*.hupu.com）时附带 Cookie，绝不发送给 ESPN 或任何第三方；\n" +
                            "· 本应用不包含任何第三方登录分析或统计 SDK。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(colors.innerFill, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    ) {
                        BasicText(
                            text = if (hasCookie) "当前状态：本机已存有 Cookie（本地预留）" else "当前状态：未登录（本机无 Cookie）",
                            style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                    }
                    if (hasCookie) {
                        Spacer(Modifier.height(14.dp))
                        AccentTextButton(
                            text = "清除本机 Cookie",
                            onClick = {
                                cookieStore.clear()
                                hasCookie = cookieStore.hasCookie()
                            },
                        )
                    }
                }
            }
        }
    }
}
