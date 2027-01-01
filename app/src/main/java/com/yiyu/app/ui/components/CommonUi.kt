package com.yiyu.app.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.yiyu.app.R
import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.MatchEspnOverlay
import com.yiyu.app.data.MatchFilterLogic
import com.yiyu.app.data.MatchItem
import com.yiyu.app.data.MatchStatus
import com.yiyu.app.data.MatchTeam
import com.yiyu.app.data.PlayerAvatarLogic
import com.yiyu.app.data.splitLoserScore
import com.yiyu.app.data.FestivalTheme
import com.yiyu.app.data.LocalTeamLogos
import com.yiyu.app.data.TeamBrandColors
import com.yiyu.app.data.TeamDirectory
import com.yiyu.app.ui.festival.FestivalBadgeOrnament
import com.yiyu.app.ui.festival.FestivalOverParticleLayer
import com.yiyu.app.ui.festival.FestivalRingLayer
import com.yiyu.app.ui.festival.FestivalTopCornice
import com.yiyu.app.ui.festival.FestivalUnderParticleLayer
import com.yiyu.app.ui.festival.FestivalWashLayer
import com.yiyu.app.ui.festival.rememberFestParticles
import com.yiyu.app.ui.festival.rememberFestivalClock
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.navigation.ThreadRoute
import com.yiyu.app.ui.navigation.matchExpansionRoute
import com.yiyu.app.ui.navigation.matchExpansionSourceKey
import top.yukonga.miuix.kmp.nav.transition.navTransitionSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun formatCompactCount(n: Int): String =
    if (n >= 10000) String.format(Locale.CHINA, "%.1f", n / 10000.0).removeSuffix(".0") + "w" else n.toString()

fun formatProbPct(v: Double): String =
    if (kotlin.math.abs(v - v.toInt()) < 0.001) v.toInt().toString() else String.format(Locale.CHINA, "%.1f", v)

fun formatClockHm(ms: Long): String {
    val sdf = SimpleDateFormat("HH:mm", Locale.CHINA)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    return sdf.format(Date(ms))
}

fun formatFullDateTime(ms: Long): String {
    val sdf = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    return sdf.format(Date(ms))
}

fun formatMonthDayCn(ms: Long): String {
    val sdf = SimpleDateFormat("M月d日", Locale.CHINA)
    sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
    return sdf.format(Date(ms))
}

@Composable
fun CompactFeedCard(
    item: FeedItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    motionReduced: Boolean = false,
    expansionRoute: ThreadRoute? = null,
) {
    val colors = LiquidTheme.colors
    val hasImg = !item.coverUrl.isNullOrBlank()
    val threadRoute = expansionRoute ?: ThreadRoute(item.tid)
    val threadSourceColor = run {
        val l1 = colors.l1Bg
        val bg = colors.bgBase
        val a = l1.alpha.coerceIn(0f, 1f)
        Color(
            red = l1.red * a + bg.red * (1f - a),
            green = l1.green * a + bg.green * (1f - a),
            blue = l1.blue * a + bg.blue * (1f - a),
            alpha = 1f,
        )
    }

    Row(
        modifier = modifier
            .pressScaleFeedback(targetScale = 0.98f, enabled = !motionReduced)
            .navTransitionSource(
                route = threadRoute,
                cornerRadius = 16.dp,
                containerColor = threadSourceColor,
                sourceKey = "thread_${item.tid}",
            )
            .fillMaxWidth()
            .glassCard(cornerRadius = 16.dp)
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            )
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .then(if (hasImg) Modifier.heightIn(min = 76.dp) else Modifier),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                if (!item.tag.isNullOrBlank()) {
                    val tag = item.tag!!
                    val tagW = (tag.length * 10 + 10).sp
                    val ann = buildAnnotatedString {
                        appendInlineContent("tag", tag)
                        append(" ")
                        append(item.title)
                    }
                    val inline = mapOf(
                        "tag" to InlineTextContent(
                            placeholder = Placeholder(width = tagW, height = 20.sp, placeholderVerticalAlign = PlaceholderVerticalAlign.Center),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(end = 4.dp, top = 2.dp, bottom = 2.dp)
                                    .background(
                                        color = if (tag == "精华") colors.gold.copy(alpha = 0.16f) else colors.accentSoft,
                                        shape = RoundedCornerShape(4.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText(
                                    text = tag,
                                    style = TextStyle(
                                        color = if (tag == "精华") colors.gold else colors.accentText,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 13.sp,
                                        letterSpacing = 0.sp,
                                        lineHeightStyle = LiquidLineHeightStyle,
                                    ),
                                )
                            }
                        }
                    )
                    BasicText(
                        text = ann,
                        style = TextStyle(
                            color = colors.text1,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 21.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        inlineContent = inline,
                    )
                } else {
                    BasicText(
                        text = item.title,
                        style = TextStyle(
                            color = colors.text1,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 21.sp,
                            letterSpacing = 0.sp,
                            lineHeightStyle = LiquidLineHeightStyle,
                        ),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (!item.excerpt.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    BasicText(
                        text = item.excerpt!!,
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(pathData = AppIcons.Light, tint = colors.gold, size = 14.dp, strokeWidth = 1.9f)
                    BasicText(
                        text = formatCompactCount(item.lights),
                        style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AppIcon(pathData = AppIcons.Chat, tint = colors.text2, size = 14.dp, strokeWidth = 1.9f)
                    BasicText(
                        text = formatCompactCount(item.replies),
                        style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
                BasicText(
                    text = item.authorName?.takeIf { it.isNotBlank() } ?: item.boardName,
                    style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
        }

        if (hasImg) {
            AsyncImage(
                model = item.coverUrl,
                contentDescription = null,
                modifier = Modifier
                    .size(width = 100.dp, height = 76.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.innerFill),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

private object LogoLoadHints {
    val loadedUrls: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
}

@Composable
fun MatchTeamBadge(
    logoUrl: String?,
    teamName: String,
    size: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    cornerRadius: androidx.compose.ui.unit.Dp? = null,
    textOverride: String? = null,
) {
    val colors = LiquidTheme.colors
    val localKey = remember(logoUrl, teamName) { LocalTeamLogos.localKeyFor(logoUrl, teamName) }
    val localRes = LocalTeamLogoRes.resForKey(localKey)
    val shape = if (cornerRadius != null) RoundedCornerShape(cornerRadius) else CircleShape

    if (localRes != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(if (cornerRadius != null) colors.innerFill else Color.White),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(localRes),
                contentDescription = teamName,
                modifier = Modifier.fillMaxSize().padding(if (size >= 40.dp) 2.dp else 0.5.dp),
                contentScale = ContentScale.Fit,
            )
        }
        return
    }

    val knownLoaded = logoUrl != null && logoUrl in LogoLoadHints.loadedUrls
    var loadedOnce by remember(logoUrl) { mutableStateOf(knownLoaded) }
    val colorsPair = TeamDirectory.colorsFor(teamName)
    val abbr = textOverride ?: TeamDirectory.abbrFor(teamName)
    val fgHex = TeamBrandColors.readableColor(colorsPair.first, colors.isDark)
    val fg = runCatching { Color(android.graphics.Color.parseColor(fgHex)) }.getOrDefault(colors.text2)
    val fontSize = if (size >= 50.dp) 15.sp else 10.sp

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(colors.innerFill),
        contentAlignment = Alignment.Center,
    ) {
        if (!loadedOnce) {
            BasicText(
                text = abbr,
                style = TextStyle(
                    color = fg,
                    fontSize = fontSize,
                    lineHeight = if (size >= 50.dp) 20.sp else 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.sp,
                    lineHeightStyle = LiquidLineHeightStyle,
                ),
                maxLines = 1,
            )
        }
        AsyncImage(
            model = logoUrl,
            contentDescription = teamName,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            onSuccess = {
                logoUrl?.let { LogoLoadHints.loadedUrls.add(it) }
                loadedOnce = true
            },
        )
    }
}

@Composable
fun PlayerHeadshotImage(
    athleteId: String?,
    url: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val model = PlayerAvatarLogic.resolve(url, athleteId)
    val ph = painterResource(R.drawable.ic_default_player_avatar)
    AsyncImage(
        model = model,
        contentDescription = null,
        placeholder = ph,
        error = ph,
        fallback = ph,
        modifier = modifier,
        contentScale = contentScale,
    )
}

@Composable
fun ColoredScoreText(
    text: String,
    color: Color,
    mutedColor: Color,
    fontSize: TextUnit,
    lineHeight: TextUnit,
    fontWeight: FontWeight,
    modifier: Modifier = Modifier,
    textAlign: TextAlign = TextAlign.Center,
    enabled: Boolean = true,
) {
    val baseStyle = TextStyle(
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFeatureSettings = "tnum",
        lineHeight = lineHeight,
        letterSpacing = 0.sp,
        lineHeightStyle = LiquidLineHeightStyle,
    )
    val p = if (enabled) splitLoserScore(text) else null
    if (p == null || p.loser == 0) {
        BasicText(
            text = text,
            style = baseStyle.copy(color = color, textAlign = textAlign),
            modifier = modifier,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        return
    }
    val leftColor = if (p.loser == 1) mutedColor else color
    val rightColor = if (p.loser == 2) mutedColor else color
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = if (textAlign == TextAlign.End) Arrangement.End else if (textAlign == TextAlign.Start) Arrangement.Start else Arrangement.Center,
    ) {
        BasicText(
            text = p.left,
            style = baseStyle.copy(color = leftColor),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        BasicText(
            text = p.sep,
            style = baseStyle.copy(color = mutedColor),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        BasicText(
            text = p.right,
            style = baseStyle.copy(color = rightColor),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun MatchHorizontalCard(
    match: MatchItem,
    espn: MatchEspnOverlay?,
    timeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    festivalEnabled: Boolean = true,
    festivalTheme: FestivalTheme? = null,
    motionReduced: Boolean = false,
    probDone: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val started = (match.status == MatchStatus.LIVE || match.status == MatchStatus.FINISHED) &&
        match.home.score != null && match.away.score != null
    val expansionRoute = remember(match, espn) { matchExpansionRoute(match, espn) }
    val expansionSourceKey = remember(match.matchId) { matchExpansionSourceKey(match.matchId) }
    val expansionContainerColor = run {
        val l1 = colors.l1Bg
        val bg = colors.bgBase
        val a = l1.alpha.coerceIn(0f, 1f)
        Color(
            red = l1.red * a + bg.red * (1f - a),
            green = l1.green * a + bg.green * (1f - a),
            blue = l1.blue * a + bg.blue * (1f - a),
            alpha = 1f,
        )
    }
    val centerMain = if (started) "${match.home.score} : ${match.away.score}" else timeText
    val centerIsScore = started

    val homeWin = match.winnerMemberId != null && match.winnerMemberId == match.home.memberId ||
        (match.status == MatchStatus.FINISHED && match.home.score != null && match.away.score != null && match.home.score > match.away.score)
    val awayWin = match.winnerMemberId != null && match.winnerMemberId == match.away.memberId ||
        (match.status == MatchStatus.FINISHED && match.home.score != null && match.away.score != null && match.away.score > match.home.score)

    val festTheme = if (festivalEnabled) festivalTheme else null
    val festSeed = remember(match.matchId) { (match.matchId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1) }
    val festParticles = rememberFestParticles(festSeed, festTheme)
    val festClock = rememberFestivalClock(motionReduced = motionReduced || festTheme == null)
    val densityPx = androidx.compose.ui.platform.LocalDensity.current.density
    val hasUnderParticles = themeHasUnderParticles(festTheme) && !motionReduced
    val hasOverParticles = themeHasOverParticles(festTheme) && !motionReduced

    Box(
        modifier = modifier
            .pressScaleFeedback(targetScale = 0.98f, enabled = !motionReduced)
            .navTransitionSource(
                route = expansionRoute,
                cornerRadius = 20.dp,
                containerColor = expansionContainerColor,
                sourceKey = expansionSourceKey,
            )
            .fillMaxWidth()
            .glassCard(cornerRadius = 20.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                indication = null,
                onClick = onClick,
            ),
    ) {
        if (festTheme != null && hasUnderParticles) {
            FestivalUnderParticleLayer(
                theme = festTheme,
                clock = festClock,
                items = festParticles,
                densityPx = densityPx,
                modifier = Modifier.matchParentSize(),
            )
        }
        if (festTheme != null) {
            FestivalWashLayer(theme = festTheme, modifier = Modifier.matchParentSize())
            FestivalTopCornice(theme = festTheme, modifier = Modifier.align(Alignment.TopCenter))
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.Start,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.Start),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(32.dp)) {
                            MatchTeamBadge(logoUrl = espn?.homeLogo ?: match.home.logoUrl, teamName = match.home.name, size = 32.dp)
                            if (festTheme != null) {
                                FestivalBadgeOrnament(theme = festTheme, isHome = true)
                            }
                        }
                        BasicText(
                            text = match.home.name,
                            style = TextStyle(
                                color = colors.text1,
                                fontSize = 15.sp,
                                fontWeight = if (homeWin) FontWeight.Bold else FontWeight.Normal,
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        if (!match.homeRecordText.isNullOrBlank()) {
                            BasicText(
                                text = match.homeRecordText!!,
                                style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .widthIn(min = 88.dp, max = 112.dp)
                        .padding(horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ColoredScoreText(
                        text = centerMain,
                        color = if (centerIsScore) colors.text1 else colors.text2,
                        mutedColor = colors.text2,
                        fontSize = if (centerIsScore) (if (centerMain.length > 7) 17.sp else 20.sp) else 16.sp,
                        lineHeight = 24.sp,
                        fontWeight = if (centerIsScore) FontWeight.Bold else FontWeight.SemiBold,
                        enabled = centerIsScore,
                    )
                    Spacer(Modifier.height(2.dp))
                    val seriesText = match.seriesScoreText?.takeIf { it.isNotBlank() }
                    fun withSeries(stText: String): String =
                        if (seriesText != null && !stText.contains(seriesText)) "$seriesText · $stText" else stText
                    when (match.status) {
                        MatchStatus.NOT_STARTED -> StatusText(withSeries(match.statusDesc.ifBlank { "未开始" }), colors.text3)
                        MatchStatus.FINISHED -> StatusText(withSeries("$timeText · ${match.statusDesc.ifBlank { "已结束" }}"), colors.text3)
                        MatchStatus.CANCELED -> StatusText(withSeries(match.statusDesc.ifBlank { "已取消" }), colors.text3)
                        MatchStatus.LIVE -> Row(
                            modifier = Modifier.widthIn(max = 110.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                Modifier
                                    .size(5.dp)
                                    .background(colors.accent, RoundedCornerShape(percent = 50))
                            )
                            BasicText(
                                text = withSeries(match.liveStageText ?: match.statusDesc.ifBlank { "直播中" }),
                                style = TextStyle(color = colors.accentText, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.End,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BasicText(
                            text = match.away.name,
                            style = TextStyle(
                                color = colors.text1,
                                fontSize = 15.sp,
                                fontWeight = if (awayWin) FontWeight.Bold else FontWeight.Normal,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Right,
                                lineHeight = 20.sp,
                                letterSpacing = 0.sp,
                                lineHeightStyle = LiquidLineHeightStyle,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Box(modifier = Modifier.size(32.dp)) {
                            MatchTeamBadge(logoUrl = espn?.awayLogo ?: match.away.logoUrl, teamName = match.away.name, size = 32.dp)
                            if (festTheme != null) {
                                FestivalBadgeOrnament(theme = festTheme, isHome = false)
                            }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(16.dp),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        if (!match.awayRecordText.isNullOrBlank()) {
                            BasicText(
                                text = match.awayRecordText!!,
                                style = TextStyle(color = colors.text3, fontSize = 11.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Right, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            when {
                MatchFilterLogic.isNbaMatch(match) &&
                    (match.status == MatchStatus.NOT_STARTED || match.status == MatchStatus.LIVE) -> {
                    FixedNbaProbInset(
                        match = match,
                        espn = espn,
                        probDone = probDone,
                        motionReduced = motionReduced,
                    )
                }
                MatchFilterLogic.isNbaMatch(match) &&
                    match.status == MatchStatus.FINISHED &&
                    MatchFilterLogic.shouldShowPreGameProbOnCard(match) &&
                    espn?.preGameProb != null -> {
                    FixedNbaProbInset(
                        match = match,
                        espn = espn,
                        probDone = true,
                        motionReduced = motionReduced,
                    )
                }
                !MatchFilterLogic.isNbaMatch(match) && espn != null -> {
                    WinProbInset(match = match, espn = espn, motionReduced = motionReduced)
                }
            }
        }

        if (festTheme != null && hasOverParticles) {
            FestivalOverParticleLayer(
                theme = festTheme,
                clock = festClock,
                items = festParticles,
                densityPx = densityPx,
                modifier = Modifier.matchParentSize(),
            )
        }
        if (festTheme != null) {
            FestivalRingLayer(theme = festTheme, modifier = Modifier.matchParentSize())
        }
    }
}

private fun themeHasUnderParticles(theme: FestivalTheme?): Boolean =
    theme == FestivalTheme.XMAS || theme == FestivalTheme.SPRING || theme == FestivalTheme.HALLOWEEN

private fun themeHasOverParticles(theme: FestivalTheme?): Boolean =
    theme == FestivalTheme.SPRING || theme == FestivalTheme.NY ||
        theme == FestivalTheme.HALLOWEEN || theme == FestivalTheme.MID_AUTUMN

@Composable
private fun StatusText(text: String, color: Color) {
    BasicText(
        text = text,
        style = TextStyle(color = color, fontSize = 11.sp, fontFeatureSettings = "tnum", lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun FixedNbaProbInset(
    match: MatchItem,
    espn: MatchEspnOverlay?,
    probDone: Boolean,
    motionReduced: Boolean = false,
) {
    val colors = LiquidTheme.colors
    val isLive = match.status == MatchStatus.LIVE
    val title = if (isLive) "实时胜率参考" else "赛前模型预测"
    val pre = espn?.preGameProb
    val liveHp = espn?.liveHomePct
    val skeletonColor = colors.text3.copy(alpha = 0.12f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .height(67.dp)
            .background(color = colors.innerFill, shape = RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
    ) {
        when {
            isLive && liveHp != null -> {
                val hp = kotlin.math.round(liveHp).toInt().coerceIn(0, 100)
                val ap = 100 - hp
                InsetHeader("实时胜率参考", "仅供参考")
                Row(
                    modifier = Modifier.fillMaxWidth().height(22.dp).padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        "${match.home.name} $hp%",
                        style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                    BasicText(
                        "${match.away.name} $ap%",
                        style = TextStyle(color = colors.awayBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
                TwoWayBar(hp.toFloat(), motionReduced = motionReduced)
            }
            !isLive && pre != null -> {
                InsetHeader(left = "赛前模型预测", right = "仅供参考")
                Row(
                    modifier = Modifier.fillMaxWidth().height(22.dp).padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        "${match.home.name} ${formatProbPct(pre.homePct)}%",
                        style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                    BasicText(
                        "${match.away.name} ${formatProbPct(pre.awayPct)}%",
                        style = TextStyle(color = colors.awayBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
                TwoWayBar(pre.homePct.toFloat(), motionReduced = motionReduced)
            }
            !probDone -> {
                InsetHeader(title, "预加载中…")
                Row(
                    modifier = Modifier.fillMaxWidth().height(22.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(54.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(skeletonColor))
                    Box(Modifier.width(54.dp).height(12.dp).clip(RoundedCornerShape(6.dp)).background(skeletonColor))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(colors.text3.copy(alpha = 0.10f)),
                )
            }
            else -> {
                InsetHeader(title, "仅供参考")
                Box(
                    modifier = Modifier.fillMaxWidth().height(27.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    BasicText(
                        text = if (isLive) "实时胜率暂未提供" else "本场暂无赛前模型预测",
                        style = TextStyle(color = colors.text3, fontSize = 12.sp, fontWeight = FontWeight.Normal, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WinProbInset(match: MatchItem, espn: MatchEspnOverlay, motionReduced: Boolean = false) {
    val colors = LiquidTheme.colors
    val liveHp = espn.liveHomePct
    val pre = espn.preGameProb
    if (liveHp == null && pre == null) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .background(color = colors.innerFill, shape = RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
    ) {
        if (liveHp != null) {
            val hp = kotlin.math.round(liveHp).toInt().coerceIn(0, 100)
            val ap = 100 - hp
            InsetHeader("实时胜率参考", "仅供参考")
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    "${match.home.name} $hp%",
                    style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
                BasicText(
                    "${match.away.name} $ap%",
                    style = TextStyle(color = colors.awayBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
            }
            TwoWayBar(hp.toFloat(), motionReduced = motionReduced)
        } else if (pre != null) {
            InsetHeader(
                left = "赛前模型预测",
                right = "仅供参考",
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BasicText(
                    "${match.home.name} ${formatProbPct(pre.homePct)}%",
                    style = TextStyle(color = colors.accentText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
                BasicText(
                    "${match.away.name} ${formatProbPct(pre.awayPct)}%",
                    style = TextStyle(color = colors.awayBlue, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
            }
            TwoWayBar(pre.homePct.toFloat(), motionReduced = motionReduced)
        }
    }
}

@Composable
private fun InsetHeader(left: String, right: String) {
    val colors = LiquidTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        BasicText(
            left,
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
        )
        BasicText(
            right,
            style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
            maxLines = 1,
        )
    }
}

@Composable
private fun TwoWayBar(homePct: Float, motionReduced: Boolean = false) {
    val colors = LiquidTheme.colors
    val frac = (homePct / 100f).coerceIn(0f, 1f)
    val animFrac = animateFloatAsState(
        targetValue = frac,
        animationSpec = tween(500, easing = FastOutSlowInEasing),
        label = "barFrac",
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(colors.awayBlue.copy(alpha = 0.35f)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val f = if (motionReduced) frac else animFrac.value
            drawRect(color = colors.accent, size = Size(size.width * f, size.height))
        }
    }
}

@Composable
fun RichTextContent(
    text: String,
    emojis: List<String>,
    style: TextStyle,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
) {
    if (emojis.isEmpty() || !text.contains('￼')) {
        BasicText(text = text, style = style, modifier = modifier, maxLines = maxLines, overflow = overflow)
        return
    }
    val ann = buildAnnotatedString {
        var emojiIdx = 0
        for (ch in text) {
            if (ch == '￼' && emojiIdx < emojis.size) {
                val key = "emoji_${emojiIdx++}"
                appendInlineContent(key, "[表情]")
            } else {
                append(ch)
            }
        }
    }
    val inline = HashMap<String, InlineTextContent>()
    val boxSize = style.fontSize.let { if (it.isSp) it * 1.15f else 20.sp }
    emojis.forEachIndexed { i, url ->
        inline["emoji_$i"] = InlineTextContent(
            placeholder = Placeholder(width = boxSize, height = boxSize, placeholderVerticalAlign = PlaceholderVerticalAlign.Center),
        ) { alt ->
            AsyncImage(
                model = url,
                contentDescription = alt,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )
        }
    }
    BasicText(text = ann, style = style, modifier = modifier, maxLines = maxLines, overflow = overflow, inlineContent = inline)
}
