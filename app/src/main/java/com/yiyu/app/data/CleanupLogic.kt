package com.yiyu.app.data

import java.io.File
import java.util.Locale

enum class CleanupKind { IMAGE_HTTP, DISK_DIRS, POSTER_TMP }

data class CleanupItemSpec(
    val id: String,
    val title: String,
    val subtitle: String,
    val caution: Boolean,
    val kind: CleanupKind,
    val cacheDirNames: List<String> = emptyList(),
)

// 只按下方白名单目录名清理，绝不触碰收藏、词典、设置等用户数据。
val CLEANUP_ITEMS: List<CleanupItemSpec> = listOf(
    CleanupItemSpec(
        id = "img",
        title = "图片缓存",
        subtitle = "球员头像、球队 logo 与帖子图片",
        caution = false,
        kind = CleanupKind.IMAGE_HTTP,
    ),
    CleanupItemSpec(
        id = "match",
        title = "比赛数据缓存",
        subtitle = "赛程、实时比分、排名与赛前模型数据",
        caution = false,
        kind = CleanupKind.DISK_DIRS,
        cacheDirNames = listOf("match_data_cache", "pre_game_prob_v1"),
    ),
    CleanupItemSpec(
        id = "player",
        title = "球员与球队资料缓存",
        subtitle = "详情、场均、热图与合同数据",
        caution = false,
        kind = CleanupKind.DISK_DIRS,
        cacheDirNames = listOf("player_data_cache", "player_team_ext_cache"),
    ),
    CleanupItemSpec(
        id = "pages",
        title = "帖子与交易页面缓存",
        subtitle = "帖子网页、首页列表与交易记录缓存",
        caution = false,
        kind = CleanupKind.DISK_DIRS,
        cacheDirNames = listOf("hujrs_disk_cache_v2", "trade_hub_cache"),
    ),
    CleanupItemSpec(
        id = "trans",
        title = "机器翻译缓存",
        subtitle = "已译中文缓存，重翻再耗配额",
        caution = true,
        kind = CleanupKind.DISK_DIRS,
        cacheDirNames = listOf("trade_translate_cache", "trade_player_name_cache"),
    ),
    CleanupItemSpec(
        id = "poster",
        title = "海报临时分享文件",
        subtitle = "分享临时 PNG，不含相册原图",
        caution = true,
        kind = CleanupKind.POSTER_TMP,
    ),
)

fun folderBytes(dir: File, depth: Int = 0): Long {
    if (depth > 16) return 0L
    return runCatching {
        when {
            !dir.exists() -> 0L
            dir.isFile -> dir.length().coerceAtLeast(0L)
            else -> dir.listFiles()?.sumOf { folderBytes(it, depth + 1) } ?: 0L
        }
    }.getOrDefault(0L)
}

fun formatStorageSize(bytes: Long): String {
    val b = bytes.coerceAtLeast(0L)
    return when {
        b < 1024L -> "$b B"
        b < 1024L * 1024L -> String.format(Locale.US, "%.1f KB", b / 1024.0)
        b < 1024L * 1024L * 1024L -> String.format(Locale.US, "%.1f MB", b / (1024.0 * 1024.0))
        else -> String.format(Locale.US, "%.1f GB", b / (1024.0 * 1024.0 * 1024.0))
    }
}

fun sumSelectedBytes(sizes: Map<String, Long>, selectedIds: Set<String>): Long =
    selectedIds.sumOf { sizes[it] ?: 0L }
