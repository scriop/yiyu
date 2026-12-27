package com.yiyu.app.ui.liquidglass

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kyant.backdrop.Backdrop
import com.kyant.shapes.Capsule
import kotlin.math.roundToInt
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle

@Composable
fun LargeSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = LocalContentBackdrop.current,
    reduceMotion: Boolean = LocalMotionReduced.current,
) {
    val colors = LiquidTheme.colors
    val density = LocalDensity.current
    val view = LocalView.current
    val hapticsEnabled = LocalHapticsEnabled.current
    val latestSelectedIndex by rememberUpdatedState(selectedIndex)
    val lensState = rememberLiquidLensBarState(
        selectedIndex = selectedIndex,
        count = options.size,
        reduceMotion = reduceMotion,
    )
    BoxWithConstraints(
        modifier = modifier
            .height(48.dp)
            .background(color = colors.segTrack, shape = Capsule()),
        contentAlignment = Alignment.CenterStart,
    ) {
        val wPx = constraints.maxWidth.toFloat()
        val padPx = with(density) { 2.dp.toPx() }
        val gapPx = with(density) { 4.dp.toPx() }
        val count = options.size.coerceAtLeast(1)
        val segWpx = (wPx - 2f * padPx - gapPx * (count - 1)) / count
        val segW = with(density) { segWpx.toDp() }
        val pitchPx = segWpx + gapPx

        Box(
            Modifier
                .align(Alignment.TopStart)
                .offset {
                    IntOffset(
                        x = (padPx + lensState.currentVisualPos(null) * pitchPx).roundToInt(),
                        y = padPx.roundToInt(),
                    )
                }
                .width(segW)
                .height(44.dp)
                .liquidLensGlass(
                    backdrop = backdrop,
                    fillColor = colors.segLensFill,
                    pressProgress = lensState.pressProgress,
                    velocity = if (reduceMotion) 0f else lensState.dragVelocity,
                    expandScaleX = 0.06f,
                    expandScaleY = 0.14f,
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEachIndexed { i, label ->
                val active = i == lensState.localIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .semantics {
                            role = Role.Tab
                            this.selected = active
                            onClick { onSelected(i); true }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        text = label,
                        style = TextStyle(
                            color = if (active) colors.accentText else colors.text1,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                            lineHeight = 20.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Box(
            Modifier
                .matchParentSize()
                .liquidLensDrag(
                    state = lensState,
                    itemWidthPx = pitchPx,
                    padInsetPx = padPx - gapPx * 0.5f,
                    count = count,
                    selectedIndex = selectedIndex,
                    onCommit = { target -> if (AppHapticLogic.shouldPlay(hapticsEnabled, target != latestSelectedIndex)) view.performHapticFeedback(AppHapticLogic.constantForSelection()); onSelected(target) },
                ),
        )
    }
}
