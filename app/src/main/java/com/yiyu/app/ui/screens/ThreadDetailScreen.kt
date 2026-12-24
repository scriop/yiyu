package com.yiyu.app.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.ReplyItem
import com.yiyu.app.data.ThreadDetail
import com.yiyu.app.ui.components.AppIcons
import com.yiyu.app.ui.components.ErrorRetryCard
import com.yiyu.app.ui.components.MatchTeamBadge
import com.yiyu.app.ui.components.RichTextContent
import com.yiyu.app.ui.components.SubPageScaffold
import com.yiyu.app.ui.components.formatCompactCount
import com.yiyu.app.ui.liquidglass.LiquidLineHeightStyle
import com.yiyu.app.ui.liquidglass.LiquidTheme
import com.yiyu.app.ui.liquidglass.TopBarIconButton
import com.yiyu.app.ui.liquidglass.glassCapsule
import com.yiyu.app.ui.liquidglass.glassCard
import com.yiyu.app.ui.state.ThreadDetailViewModel

@Composable
fun ThreadDetailScreen(
    vm: ThreadDetailViewModel,
    initialBoardName: String,
    onBack: () -> Unit,
) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val colors = LiquidTheme.colors
    val context = LocalContext.current
    val d = ui.detail

    SubPageScaffold(
        title = d?.topicName ?: initialBoardName.ifBlank { "帖子详情" },
        onBack = onBack,
        rightAction = { bd ->
            if (d != null) {
                TopBarIconButton(
                    iconPath = AppIcons.Share,
                    contentDescription = "分享",
                    onClick = {
                        runCatching {
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, d.title)
                                putExtra(Intent.EXTRA_TEXT, "${d.title}\nhttps://bbs.hupu.com/${d.tid}.html")
                            }
                            context.startActivity(Intent.createChooser(send, "分享帖子"))
                        }
                    },
                    backdrop = bd,
                )
            }
        },
        bottomBar = { bd ->
            if (d != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .glassCapsule(backdrop = bd)
                        .padding(horizontal = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.yiyu.app.ui.components.AppIcon(AppIcons.Light, colors.gold, size = 16.dp, strokeWidth = 1.9f)
                        BasicText(
                            "点亮 ${formatCompactCount(d.lights)}",
                            style = TextStyle(color = colors.gold, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                    }
                    BasicText(
                        "共 ${formatCompactCount(d.replyCount)} 条回复",
                        style = TextStyle(color = colors.text2, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    )
                }
            }
        },
    ) { pad ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = pad,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                ui.loading && d == null -> {
                    item(key = "t_skel_0", contentType = "skeleton") { PostSkeletonCard() }
                    items(count = 3, key = { "r_skel_$it" }, contentType = { "skeleton" }) { FeedLikeReplySkeleton() }
                }
                ui.error != null && d == null -> {
                    item(key = "t_err", contentType = "error") {
                        ErrorRetryCard(message = ui.error ?: "帖子加载失败", onRetry = { vm.load() })
                    }
                }
                d != null -> {
                    item(key = "main_post", contentType = "main_post") {
                        MainPostCard(d)
                    }
                    item(key = "reply_caption", contentType = "caption") {
                        BasicText(
                            text = "全部回复 · ${formatCompactCount(d.replyCount)}",
                            style = TextStyle(color = colors.text2, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp),
                        )
                    }
                    items(items = d.replies.distinctBy { it.pid }, key = { it.pid }, contentType = { "reply" }) { r ->
                        ReplyCard(r)
                    }
                    if (d.replies.isEmpty()) {
                        item(key = "no_reply", contentType = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .glassCard(26.dp)
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                BasicText("暂无回复", style = TextStyle(color = colors.text3, fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MainPostCard(d: ThreadDetail) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(18.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MatchTeamBadge(
                logoUrl = d.avatarUrl,
                teamName = d.authorName,
                size = 42.dp,
                textOverride = d.authorName.take(1),
                cornerRadius = 21.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                BasicText(
                    d.authorName,
                    style = TextStyle(color = colors.text1, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = buildString {
                        append("楼主 · ${d.createdAtText}")
                        if (d.location.isNotBlank()) append(" · ${d.location}")
                        if (d.topicName.isNotBlank()) append(" · 发布于 ${d.topicName}")
                    },
                    style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.height(14.dp))
        BasicText(
            text = d.title,
            style = TextStyle(color = colors.text1, fontSize = 22.sp, fontWeight = FontWeight.Bold, lineHeight = 28.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
        )

        Spacer(Modifier.height(12.dp))
        ContentBlocksView(blocks = d.content, fontSize = 16.sp, lineHeight = 23.sp, imageMaxHeight = 480.dp)
    }
}

@Composable
fun ContentBlocksView(
    blocks: List<ContentBlock>,
    fontSize: androidx.compose.ui.unit.TextUnit,
    lineHeight: androidx.compose.ui.unit.TextUnit,
    imageMaxHeight: androidx.compose.ui.unit.Dp,
) {
    val colors = LiquidTheme.colors
    Column {
        for ((idx, b) in blocks.withIndex()) {
            when (b) {
                is ContentBlock.Text -> {
                    RichTextContent(
                        text = b.text,
                        emojis = b.emojis,
                        style = TextStyle(color = colors.text1, fontSize = fontSize, lineHeight = lineHeight, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                is ContentBlock.Image -> {
                    AsyncImage(
                        model = b.url,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = imageMaxHeight)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.innerFill),
                        contentScale = ContentScale.FillWidth,
                    )
                }
            }
            if (idx < blocks.lastIndex) Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun ReplyCard(r: ReplyItem) {
    val colors = LiquidTheme.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            MatchTeamBadge(
                logoUrl = r.avatarUrl,
                teamName = r.authorName,
                size = 32.dp,
                textOverride = r.authorName.take(1),
                cornerRadius = 16.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BasicText(
                        r.authorName,
                        style = TextStyle(color = colors.text1, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, lineHeight = 18.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (r.isStarter) {
                        BasicText(
                            "楼主",
                            style = TextStyle(color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.Bold, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                BasicText(
                    text = buildString {
                        append(r.createdAtText)
                        if (r.location.isNotBlank()) append(" · ${r.location}")
                    },
                    style = TextStyle(color = colors.text3, fontSize = 11.sp, lineHeight = 13.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .background(colors.innerFill, RoundedCornerShape(13.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                com.yiyu.app.ui.components.AppIcon(AppIcons.Light, colors.gold, size = 13.dp, strokeWidth = 1.9f)
                BasicText(
                    "${r.lights}",
                    style = TextStyle(color = colors.text2, fontSize = 12.sp, fontFeatureSettings = "tnum", lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                )
            }
        }

        if (!r.quoteText.isNullOrBlank()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp)
                    .background(colors.innerFill, RoundedCornerShape(12.dp))
                    .padding(10.dp),
            ) {
                BasicText(
                    text = if (!r.quoteAuthor.isNullOrBlank()) "@${r.quoteAuthor}：${r.quoteText}" else r.quoteText!!,
                    style = TextStyle(color = colors.text2, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                    maxLines = 3,
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        ContentBlocksView(blocks = r.content, fontSize = 15.sp, lineHeight = 22.sp, imageMaxHeight = 260.dp)

        if (r.replyNum > 0) {
            Spacer(Modifier.height(8.dp))
            BasicText(
                text = "${r.replyNum} 条楼中楼回复",
                style = TextStyle(color = colors.text3, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.sp, lineHeightStyle = LiquidLineHeightStyle),
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

@Composable
private fun PostSkeletonCard() {
    val ph = LiquidTheme.colors.innerFillStrong
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(18.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(RoundedCornerShape(percent = 50)).background(ph))
            Column {
                Box(Modifier.size(width = 100.dp, height = 14.dp).clip(RoundedCornerShape(4.dp)).background(ph))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.size(width = 150.dp, height = 10.dp).clip(RoundedCornerShape(4.dp)).background(ph))
            }
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth(0.8f).height(20.dp).clip(RoundedCornerShape(4.dp)).background(ph))
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(14.dp).clip(RoundedCornerShape(4.dp)).background(ph))
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(0.7f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(ph))
    }
}

@Composable
private fun FeedLikeReplySkeleton() {
    val ph = LiquidTheme.colors.innerFillStrong
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassCard(26.dp)
            .padding(14.dp),
    ) {
        Box(Modifier.fillMaxWidth(0.45f).height(14.dp).clip(RoundedCornerShape(4.dp)).background(ph))
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(13.dp).clip(RoundedCornerShape(4.dp)).background(ph))
    }
}
