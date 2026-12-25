package com.yiyu.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.yiyu.app.ui.liquidglass.BottomSoftScrim
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.UnifiedTopChrome
import com.yiyu.app.ui.liquidglass.liquidBottomBarBottomPadding

@Composable
fun SubPageScaffold(
    title: String,
    onBack: () -> Unit,
    rightAction: (@Composable (Backdrop?) -> Unit)? = null,
    bottomBar: (@Composable (LayerBackdrop) -> Unit)? = null,
    centerContent: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val detailBackdrop = rememberLayerBackdrop()
    val statusBarsTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var rightWidthPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val reserveSlotWidth = maxOf(44.dp, with(density) { rightWidthPx.toDp() })
    val listPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = statusBarsTop + 76.dp,
        bottom = navBottom + (if (bottomBar != null) 86.dp else 34.dp),
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LiquidTheme.colors.bgBase),
    ) {
        Box(Modifier.fillMaxSize().layerBackdrop(detailBackdrop)) {
            content(listPadding)
        }

        BottomSoftScrim(
            solidAboveNavBar = if (bottomBar != null) 14.dp else 0.dp,
            fadeHeight = 40.dp,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        UnifiedTopChrome(
            backdrop = detailBackdrop,
            solidBelowStatusBar = 56.dp,
            fadeBelowStatusBar = 76.dp,
            modifier = Modifier.align(Alignment.TopCenter),
        ) { topBarBackdrop ->
            if (centerContent != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp)
                        .height(56.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier.width(reserveSlotWidth),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        TopBarIconButton(
                            iconPath = AppIcons.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                            backdrop = topBarBackdrop,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        content = centerContent,
                    )

                    Box(
                        modifier = Modifier
                            .width(reserveSlotWidth)
                            .onSizeChanged { rightWidthPx = it.width },
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (rightAction != null) {
                            rightAction(topBarBackdrop)
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .padding(horizontal = 16.dp)
                        .height(56.dp),
                ) {
                    Box(
                        modifier = Modifier.align(Alignment.CenterStart),
                        contentAlignment = Alignment.Center,
                    ) {
                        TopBarIconButton(
                            iconPath = AppIcons.Back,
                            contentDescription = "返回",
                            onClick = onBack,
                            backdrop = topBarBackdrop,
                        )
                    }

                    val titleReserveDp = maxOf(44.dp, with(density) { rightWidthPx.toDp() } + 8.dp)
                    BasicText(
                        text = title,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = titleReserveDp),
                        style = TextStyle(
                            color = LiquidTheme.colors.text1,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 22.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .onSizeChanged { rightWidthPx = it.width },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (rightAction != null) {
                            rightAction(topBarBackdrop)
                        }
                    }
                }
            }
        }

        if (bottomBar != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = liquidBottomBarBottomPadding()),
            ) {
                bottomBar(detailBackdrop)
            }
        }
    }
}
