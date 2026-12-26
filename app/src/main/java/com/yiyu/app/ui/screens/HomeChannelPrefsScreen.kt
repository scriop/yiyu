package com.yiyu.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.SettingsStore
import com.yiyu.app.data.parseVisibleHomeChannelIds
import com.yiyu.app.data.resolveHomeDefaultChannelId
import com.yiyu.app.ui.components.AppIcon
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.LiquidToastBus
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.liquidButtonPress
import com.yiyu.app.ui.components.liquidRowPress
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.liquidglass.scheme1Thumb
import com.yiyu.app.ui.liquidglass.scheme1TrackCapsule

private fun hcStyle(color: Color, sp: Int, lh: Int, weight: FontWeight = FontWeight.Normal): TextStyle =
    TextStyle(
        color = color,
        fontSize = sp.sp,
        lineHeight = lh.sp,
        fontWeight = weight,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )

@Composable
private fun HcHairline() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(0.5.dp)
            .background(LiquidTheme.colors.hairline),
    )
}

@Composable
fun HomeChannelPrefsScreen(
    settingsStore: SettingsStore,
    onBack: () -> Unit,
) {
    val settings by settingsStore.settings.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val all = AppRepository.HOME_CHANNELS
    val allIds = all.map { it.id }
    val visibleIds = parseVisibleHomeChannelIds(settings.homeVisibleChannelIds, allIds)
    val defaultId = resolveHomeDefaultChannelId(settings.homeDefaultChannelId, visibleIds)
    val labelOf: (String) -> String = { id -> all.firstOrNull { it.id == id }?.label ?: id }

    SubPageScaffold(
        title = "首页顶栏频道",
        onBack = onBack,
        rightAction = { _ ->
            Box(
                Modifier
                    .heightIn(min = 44.dp)
                    .widthIn(min = 44.dp)
                    .liquidButtonPress {
                        settingsStore.resetHomeChannels()
                        LiquidToastBus.show("已恢复默认首页频道")
                    }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                BasicText("恢复默认", style = hcStyle(colors.accentText, 15, 20, FontWeight.Medium), maxLines = 1, softWrap = false)
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            item(key = "hc_preview", contentType = "group") {
                Column(Modifier.fillMaxWidth().glassCard(26.dp).padding(horizontal = 14.dp, vertical = 12.dp)) {
                    BasicText("顶栏预览（红字为默认频道）", style = hcStyle(colors.text3, 13, 18))
                    Spacer(Modifier.height(10.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .scheme1TrackCapsule(colors.isDark)
                            .padding(4.dp),
                    ) {
                        Row(Modifier.fillMaxSize()) {
                            visibleIds.forEach { id ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .padding(horizontal = 1.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (id == defaultId) {
                                        Box(Modifier.fillMaxSize().scheme1Thumb(Capsule(), colors.isDark, shadowDp = 2.dp))
                                    }
                                    BasicText(
                                        text = labelOf(id),
                                        style = hcStyle(
                                            color = if (id == defaultId) colors.accentText else colors.text1,
                                            sp = 14,
                                            lh = 20,
                                            weight = if (id == defaultId) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    BasicText("顺序与默认频道实时同步下方设置", style = hcStyle(colors.text3, 12, 16))
                }
            }

            item(key = "hc_default", contentType = "group") {
                Column {
                    GroupCaption("默认选中频道")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        visibleIds.forEachIndexed { idx, id ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .liquidRowPress(RoundedCornerShape(0.dp), role = Role.Button) { settingsStore.setHomeDefaultChannel(id) }
                                    .padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                BasicText(
                                    labelOf(id),
                                    style = hcStyle(colors.text1, 17, 22),
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (id == defaultId) {
                                    AppIcon(pathData = AppIcons.Check, tint = colors.accent, size = 20.dp, strokeWidth = 2.2f)
                                }
                            }
                            if (idx < visibleIds.lastIndex) HcHairline()
                        }
                    }
                    SectionFooter("冷启动打开首页时默认选中此项；切换底栏再回首页保持当前浏览频道。")
                }
            }

            item(key = "hc_order", contentType = "group") {
                val orderedIds = visibleIds + allIds.filter { it !in visibleIds }
                Column {
                    GroupCaption("显示与顺序")
                    Column(Modifier.fillMaxWidth().glassCard(26.dp)) {
                        orderedIds.forEachIndexed { idx, id ->
                            val vis = id in visibleIds
                            val idxInVis = visibleIds.indexOf(id)
                            val canUp = idxInVis > 0
                            val canDown = idxInVis in 0 until visibleIds.lastIndex
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .padding(start = 8.dp, end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .liquidRowPress(RoundedCornerShape(10.dp), role = Role.Button) {
                                            val ok = settingsStore.toggleHomeChannel(id)
                                            if (!ok) LiquidToastBus.show("至少保留 1 个首页频道")
                                        }
                                        .padding(horizontal = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .then(
                                                if (vis) Modifier.background(colors.accent, CircleShape)
                                                else Modifier.border(1.5.dp, colors.text3, CircleShape),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (vis) {
                                            AppIcon(pathData = AppIcons.Check, tint = Color.White, size = 16.dp, strokeWidth = 2.6f)
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    BasicText(
                                        labelOf(id),
                                        style = hcStyle(if (vis) colors.text1 else colors.text3, 17, 22),
                                        modifier = Modifier.weight(1f, fill = false),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (vis && id == defaultId) {
                                        Spacer(Modifier.width(6.dp))
                                        BasicText("默认", style = hcStyle(colors.text3, 12, 16), maxLines = 1, softWrap = false)
                                    }
                                }
                                if (vis) {
                                    Box(
                                        Modifier
                                            .width(48.dp)
                                            .height(44.dp)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                enabled = canUp,
                                                role = Role.Button,
                                            ) { settingsStore.moveHomeChannel(id, -1) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText(
                                            "↑",
                                            style = hcStyle(if (canUp) colors.text2 else colors.text3.copy(alpha = 0.45f), 16, 20, FontWeight.Medium),
                                        )
                                    }
                                    Box(
                                        Modifier
                                            .width(48.dp)
                                            .height(44.dp)
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                                enabled = canDown,
                                                role = Role.Button,
                                            ) { settingsStore.moveHomeChannel(id, 1) },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        BasicText(
                                            "↓",
                                            style = hcStyle(if (canDown) colors.text2 else colors.text3.copy(alpha = 0.45f), 16, 20, FontWeight.Medium),
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.width(96.dp).height(44.dp))
                                }
                            }
                            if (idx < orderedIds.lastIndex) HcHairline()
                        }
                    }
                    SectionFooter("点击左侧圆圈或频道名显示或隐藏，至少保留 1 项；取消默认频道时自动改用剩余第一项为默认。")
                }
            }
        }
    }
}
