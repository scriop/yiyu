package com.yiyu.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.legal.LegalCopy
import com.yiyu.app.ui.liquidglass.AccentPresets
import com.yiyu.app.ui.liquidglass.AppHapticLogic
import com.yiyu.app.ui.liquidglass.GlassLookLevels
import com.yiyu.app.ui.liquidglass.GlassSwitch
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidSlider
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.LocalContentBackdrop
import com.yiyu.app.ui.liquidglass.LocalHapticsEnabled
import com.yiyu.app.ui.liquidglass.glassCard
import kotlin.math.roundToInt

private fun sAppearanceText(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle = TextStyle(
    color = color,
    fontSize = sp.sp,
    lineHeight = lh.sp,
    fontWeight = weight,
    letterSpacing = 0.sp,
    lineHeightStyle = LiquidLineHeightStyle,
)

@Composable
private fun ThemePreviewItem(
    label: String,
    isSelected: Boolean,
    dimmed: Boolean,
    isLightPreview: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LiquidTheme.colors
    val bgFixed = if (isLightPreview) Color(0xFFEDF0F6) else Color(0xFF0F1217)
    val cardFixed = if (isLightPreview) Color(0xFFFFFFFF) else Color(0xFF22262E)
    val lineFixed = if (isLightPreview) Color(0xFFD7DCE6) else Color(0xFF3B414E)

    Column(
        modifier = modifier
            .alpha(if (dimmed) 0.55f else 1f)
            .heightIn(min = 44.dp)
            .liquidRowPress(shape = RoundedCornerShape(16.dp), role = Role.Button, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .padding(2.dp)
                .then(if (isSelected) Modifier.border(2.dp, colors.accent, RoundedCornerShape(16.dp)) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .width(88.dp)
                    .height(112.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgFixed)
                    .border(1.dp, lineFixed, RoundedCornerShape(14.dp))
                    .padding(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(30.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(lineFixed))
                    Spacer(Modifier.weight(1f))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(cardFixed).border(1.dp, lineFixed, CircleShape))
                }
                Spacer(Modifier.height(9.dp))
                Box(Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(6.dp)).background(cardFixed))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth().height(24.dp).clip(RoundedCornerShape(6.dp)).background(cardFixed))
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(4) {
                        Box(Modifier.size(7.dp).clip(RoundedCornerShape(2.dp)).background(lineFixed))
                    }
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Color(0xFFF04444)))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        BasicText(
            text = label,
            style = sAppearanceText(colors.text1, 14, 20, if (isSelected) FontWeight.SemiBold else FontWeight.Normal),
            maxLines = 1,
            softWrap = false,
        )
        Spacer(Modifier.height(6.dp))
        if (isSelected) {
            Box(
                modifier = Modifier.size(20.dp).clip(CircleShape).background(colors.accent),
                contentAlignment = Alignment.Center,
            ) {
                AppIcon(pathData = AppIcons.Check, tint = Color.White, size = 13.dp, strokeWidth = 2.6f)
            }
        } else {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .border(1.5.dp, colors.text3.copy(alpha = 0.5f), CircleShape),
            )
        }
    }
}

@Composable
fun AppearanceScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
) {
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val isSystemDark = isSystemInDarkTheme()
    val onSystemSwitchChange: (Boolean) -> Unit = { on ->
        settingsStore.setThemeMode(if (on) "system" else if (isSystemDark) "dark" else "light")
    }

    SubPageScaffold(title = "外观与液态玻璃", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "theme_mode_card", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("外观模式")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            ThemePreviewItem(
                                label = "浅色玻璃",
                                isSelected = settings.themeMode == "light",
                                dimmed = settings.themeMode == "system",
                                isLightPreview = true,
                                onClick = { settingsStore.setThemeMode("light") },
                                modifier = Modifier.weight(1f),
                            )
                            ThemePreviewItem(
                                label = "深色玻璃",
                                isSelected = settings.themeMode == "dark",
                                dimmed = settings.themeMode == "system",
                                isLightPreview = false,
                                onClick = { settingsStore.setThemeMode("dark") },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp)
                                .height(0.5.dp)
                                .background(colors.hairline),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .toggleable(
                                    value = settings.themeMode == "system",
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Switch,
                                    onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); onSystemSwitchChange(v) },
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                "跟随系统",
                                style = sAppearanceText(colors.text1, 17, 22),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            GlassSwitch(
                                checked = settings.themeMode == "system",
                                onCheckedChange = onSystemSwitchChange,
                                reduceMotion = settings.motionReduced,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    SectionFooter("开启「跟随系统」时随系统深浅色自动切换；关闭后可固定选择上方浅色或深色外观。")
                }
            }

            item(key = "accent_card", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("主题强调色")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AccentPresets.forEachIndexed { i, preset ->
                                val active = settings.accentIndex == i
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(CircleShape)
                                        .liquidRowPress(shape = CircleShape, role = Role.Button, onClick = { settingsStore.setAccentIndex(i) })
                                        .semantics(mergeDescendants = true) { contentDescription = preset.label },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (active) {
                                        Box(
                                            modifier = Modifier.size(38.dp).border(2.dp, preset.color, CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Box(
                                                modifier = Modifier.size(32.dp).clip(CircleShape).background(preset.color),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                AppIcon(pathData = AppIcons.Check, tint = Color.White, size = 16.dp, strokeWidth = 2.6f)
                                            }
                                        }
                                    } else {
                                        Box(modifier = Modifier.size(32.dp).clip(CircleShape).background(preset.color))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "glass_level_card", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("液态玻璃与动效")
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
                                style = sAppearanceText(colors.text1, 17, 22),
                            )
                            BasicText(
                                GlassLookLevels[settings.glassLevel.coerceIn(0, 4)],
                                style = sAppearanceText(colors.text2, 17, 22, FontWeight.Normal),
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
                                .padding(start = 16.dp)
                                .height(0.5.dp)
                                .background(colors.hairline),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .toggleable(
                                    value = settings.motionReduced,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Switch,
                                    onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); settingsStore.setMotionReduced(v) },
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            BasicText(
                                "减少动态效果",
                                style = sAppearanceText(colors.text1, 17, 22),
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
                                .padding(start = 16.dp)
                                .height(0.5.dp)
                                .background(colors.hairline),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .toggleable(
                                    value = settings.hapticsEnabled,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Switch,
                                    onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); settingsStore.setHapticsEnabled(v) },
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            BasicText(
                                "轻触反馈",
                                style = sAppearanceText(colors.text1, 17, 22),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(12.dp))
                            GlassSwitch(
                                checked = settings.hapticsEnabled,
                                onCheckedChange = { settingsStore.setHapticsEnabled(it) },
                                reduceMotion = settings.motionReduced,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    SectionFooter("通透度分为超清、清透、默认、柔润、全着色五档，档位越高越柔润；减少动态效果会关闭页面推入返回滑动与滑块过冲。轻触反馈在开关与选项切换时提供轻微震动，也可在系统设置中关闭触摸振动。")
                }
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
private fun AboutNavRow(title: String, showDivider: Boolean, trailingText: String = "", onClick: () -> Unit) {
    val colors = LiquidTheme.colors
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .liquidRowPress(shape = RoundedCornerShape(0.dp), role = Role.Button, onClick = onClick)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicText(
                text = title,
                style = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (trailingText.isNotBlank()) {
                BasicText(
                    text = trailingText,
                    style = TextStyle(color = colors.text2, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    softWrap = false,
                )
                Spacer(Modifier.width(6.dp))
            }
            AppIcon(pathData = AppIcons.Chevron, tint = colors.text3, size = 16.dp, strokeWidth = 2f)
        }
        if (showDivider) {
            Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(0.5.dp).background(colors.hairline))
        }
    }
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
    onOpenVersionLog: () -> Unit = {},
) {
    val colors = LiquidTheme.colors
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current

    SubPageScaffold(title = "关于", onBack = onBack) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "brand", contentType = "brand") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_brand_logo),
                        contentDescription = "一域品牌图标",
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(13.dp)),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        BasicText(
                            "一域",
                            style = TextStyle(color = colors.text1, fontSize = 20.sp, fontWeight = FontWeight.Bold, lineHeight = 25.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(3.dp))
                        BasicText(
                            "OneField · 不止于比赛",
                            style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicText(
                        "v${BuildConfig.VERSION_NAME}",
                        style = TextStyle(color = colors.text2, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }

            item(key = "update_card", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("版本与更新")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .liquidRowPress(shape = RoundedCornerShape(0.dp), enabled = !checkingUpdate, role = Role.Button, onClick = onCheckUpdate)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = "检查更新",
                                style = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (checkingUpdate) {
                                BasicText(
                                    text = "检查中…",
                                    style = TextStyle(color = colors.accentText, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                    maxLines = 1,
                                    softWrap = false,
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
                        AboutNavRow(
                            title = "当前版本日志",
                            showDivider = true,
                            trailingText = "v${BuildConfig.VERSION_NAME}",
                            onClick = onOpenVersionLog,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .toggleable(
                                    value = autoCheckUpdate,
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Switch,
                                    onValueChange = { v -> if (hapticsEnabled) view.performHapticFeedback(AppHapticLogic.constantForToggle()); onToggleAutoCheck(v) },
                                )
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            BasicText(
                                text = "自动检查更新",
                                style = TextStyle(color = colors.text1, fontSize = 17.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            GlassSwitch(
                                checked = autoCheckUpdate,
                                onCheckedChange = onToggleAutoCheck,
                                reduceMotion = motionReduced,
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    SectionFooter("安装包下载自 Gitee 发布仓库；检测与下载不读取账号 Cookie。")
                }
            }

            item(key = "legal_entries", contentType = "group") {
                Column(modifier = Modifier.fillMaxWidth()) {
                    GroupCaption("信息与条款")
                    Column(modifier = Modifier.fillMaxWidth().glassCard(26.dp)) {
                        AboutNavRow(title = "数据来源", showDivider = true, onClick = onOpenDataSources)
                        LegalCopy.LEGAL_ENTRY_TITLES.forEachIndexed { i, title ->
                            AboutNavRow(
                                title = title,
                                showDivider = i < LegalCopy.LEGAL_ENTRY_TITLES.lastIndex,
                                onClick = { onOpenLegal(title) },
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    SectionFooter("一域为非官方第三方客户端，与虎扑、ESPN 均无隶属、合作或背书关系。")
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
                    SettingLabel("社区与文字直播")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "信息流、板块列表、帖子正文、分页回复与楼中楼、搜索及「篮球资讯」官方板块的球队资讯来自虎扑公开网页与接口；文字直播采用虎扑中文实录（按虎扑比赛日赛程定位实录页）。球员中文名映射参考虎扑统计页与阵容页公开名单。内容版权与商标归虎扑及原作者。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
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
                    SettingLabel("赛程比分与胜率模型")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "NBA 赛程比分优先结合 ESPN 公开赛程比分补全，CBA、足球、电竞等来自虎扑公开赛程；赛前模型预测（predictor）与实时/回放胜率（winprobability）来自 ESPN。模型概率仅供参考，不构成结果承诺；未提供时不展示赛前模型。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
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
                    SettingLabel("球队、球员与热区数据")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "积分排名（含赛区 13 列）、球员与球队场均榜单、逐场日志、伤停与伤病速览、赛后技术统计来自 ESPN 公开接口；虎扑补充中文名与球员个人页的合同明细，并提供 14 区投篮热区、球员基础/进阶与生涯极值、队史与退役球衣公开数据；散点图坐标来自 ESPN。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "ds_card_trade_media", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                ) {
                    SettingLabel("交易流言与机器翻译")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "官方交易达成记录与 Shams Charania 爆料来自 ESPN 公开交易与专栏接口；英文机器翻译调用 MyMemory 公开翻译接口，译文本地缓存节省配额，仅供参考（球员名优先用虎扑词典）。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "ds_card_trade_sim", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                ) {
                    SettingLabel("球队薪资与交易模拟台账")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "按需读取 SalarySwish（salaryswish.com）公开球队合同台账并本地缓存，供球队详情「薪资」页与交易模拟共用：标准/双向合同人数与薪资、死钱与名单帽占、工资帽/奢侈税/一土二土线与空间、硬帽状态、交易特例（TPE）余额与到期日、合同覆盖年限及球员/球队选项标记（P/T），以及未来 7 年选秀权归属、保护与互换条件。两处页面共用同一份台账缓存与同一项更新频率设置（前台按需拉取，默认缓存 12 小时，可选立即更新或 6/12/24 小时有效，不做后台定时唤醒）；球员行跳转详情所用的球员 ID 与球衣号辅助参考 ESPN 公开阵容名单。交易模拟规则公式参考 NBA 劳资协议公开条款与 Fanspo 公开规则手册。台账与模拟结果仅供对照和娱乐参考，以球队官方公告为准。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "ds_card_update_local", contentType = "card") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassCard(26.dp)
                        .padding(18.dp),
                ) {
                    SettingLabel("版本更新与本机数据")
                    Spacer(Modifier.height(10.dp))
                    BasicText(
                        "应用内检查更新匿名只读 Gitee 公开仓库 scrip_shr/release 的版本清单与安装包（不读取个人令牌或 Cookie）。收藏、关注、最近浏览、搜索历史、屏蔽词、阅读位置与备份文件均存于本机私有目录，不上传服务器。",
                        style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }

            item(key = "ds_footer", contentType = "footer") {
                SectionFooter("一域为非官方第三方客户端，与虎扑、ESPN、MyMemory、SalarySwish、Fanspo 均无隶属、合作或背书关系。")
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
                            style = TextStyle(color = colors.text1, fontSize = 15.sp, lineHeight = 22.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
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
