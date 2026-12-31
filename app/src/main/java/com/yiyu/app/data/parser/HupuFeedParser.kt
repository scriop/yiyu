package com.yiyu.app.data.parser

import com.yiyu.app.data.BoardCategory
import com.yiyu.app.data.BoardTopic
import com.yiyu.app.data.FeedItem
import com.yiyu.app.data.TeamNewsLogic
import com.yiyu.app.data.WalkingStreetPage
import org.json.JSONArray
import org.json.JSONObject

object HupuFeedParser {

    fun parseBoardThreads(html: String): List<FeedItem> {
        val pd = HupuHtml.extractDollarData(html)?.optObj("pageData") ?: return emptyList()
        val threads = pd.optArr("threads")
        val source = if (threads != null && threads.length() > 0) threads else pd.optArr("recommend")
        return parseThreadArray(source, defaultBoardName = pd.optObj("category")?.optText("name"))
    }

    fun parseTopicThreads(html: String): Pair<String?, List<FeedItem>> {
        val t = HupuHtml.extractDollarData(html)?.optObj("topic") ?: return null to emptyList()
        val topicJson = t.optObj("topic")
        val boardName = topicJson?.optTextOrNull("name")
        val list = t.optObj("threads")?.optArr("list")
        return boardName to parseThreadArray(list, defaultBoardName = boardName)
    }

    fun parseCategories(html: String): List<BoardCategory> {
        val arr = HupuHtml.extractDollarData(html)?.optObj("pageData")?.optArr("categories")
            ?: return emptyList()
        val out = ArrayList<BoardCategory>()
        for (i in 0 until arr.length()) {
            val c = arr.objAt(i) ?: continue
            val name = c.optText("name")
            if (name.isEmpty()) continue
            val ts = c.optArr("topics")
            val topics = ArrayList<BoardTopic>()
            if (ts != null) {
                for (j in 0 until ts.length()) {
                    val o = ts.objAt(j) ?: continue
                    val tName = o.optText("name")
                    val url = o.optText("url")
                    if (tName.isEmpty() || url.isEmpty()) continue
                    topics.add(
                        BoardTopic(
                            topicId = o.optText("topicId"),
                            name = tName,
                            url = url,
                            countText = o.optText("countText"),
                            logo = HupuHtml.toHttps(o.optTextOrNull("logo")),
                        )
                    )
                }
            }
            if (topics.isNotEmpty()) out.add(BoardCategory(name, topics))
        }
        return out
    }

    fun parseWalkingStreet(json: String): WalkingStreetPage {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return WalkingStreetPage(emptyList(), "", false)
        val data = root.optObj("data") ?: return WalkingStreetPage(emptyList(), "", false)
        val arr = data.optArr("threadList") ?: return WalkingStreetPage(emptyList(), data.optText("cursor"), data.optBool2("nextPage"))
        val out = ArrayList<FeedItem>()
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            val tid = o.optText("tid")
            val title = o.optText("title")
            if (tid.isEmpty() || title.isEmpty()) continue
            val picUrl = o.optArr("picList")?.let { it.optJSONObject(0) }?.optTextOrNull("url")
                ?: o.optObj("video")?.optTextOrNull("img")
            val tag = when {
                o.optBool2("topThread") -> "置顶"
                title.startsWith("【投票】") -> "投票"
                else -> null
            }
            out.add(
                FeedItem(
                    tid = tid,
                    title = title,
                    excerpt = null,
                    coverUrl = HupuHtml.thumbUrl(picUrl),
                    lights = o.optInt2("recommendCount", o.optInt2("lights")),
                    replies = o.optInt2("replies"),
                    boardName = o.optText("topicName").ifEmpty { "步行街" },
                    topicUrl = null,
                    authorName = o.optTextOrNull("userName"),
                    avatarUrl = HupuHtml.toHttps(o.optTextOrNull("userHeader")),
                    tag = tag,
                )
            )
        }
        return WalkingStreetPage(
            items = out,
            cursor = data.optText("cursor"),
            nextPage = data.optBool2("nextPage", data.optBool2("hasNextPage", false)),
        )
    }

    fun parseSearch(html: String): List<FeedItem> {
        val root = HupuHtml.extractDollarData(html) ?: return emptyList()
        val arr = root.optObj("searchRes")?.optArr("data") ?: return emptyList()
        val out = ArrayList<FeedItem>()
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            if (o.optText("itemType").let { it.isNotEmpty() && it != "post" }) continue
            val tid = o.optText("id").ifEmpty { o.optText("tid") }
            val title = HupuHtml.stripHtmlToText(o.optText("title"))
            if (tid.isEmpty() || title.isEmpty()) continue
            val tag = when {
                title.startsWith("【投票】") -> "投票"
                title.startsWith("[流言板]") -> null
                else -> null
            }
            out.add(
                FeedItem(
                    tid = tid,
                    title = title,
                    excerpt = HupuHtml.stripHtmlToText(o.optText("content")).takeIf { it.isNotEmpty() },
                    coverUrl = HupuHtml.thumbUrl(o.optTextOrNull("picture") ?: o.optTextOrNull("img")),
                    lights = o.optInt2("lights"),
                    replies = o.optInt2("replies"),
                    boardName = o.optText("forum_name").ifEmpty { "社区" },
                    authorName = o.optTextOrNull("username"),
                    avatarUrl = HupuHtml.toHttps(o.optTextOrNull("header")),
                    tag = tag,
                )
            )
        }
        return out
    }

    private fun parseThreadArray(arr: JSONArray?, defaultBoardName: String?): List<FeedItem> {
        if (arr == null) return emptyList()
        val out = ArrayList<FeedItem>()
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            val tid = o.optText("tid")
            val title = o.optText("title")
            if (tid.isEmpty() || title.isEmpty()) continue
            val desc = cleanDesc(o.optText("desc"))
            val topic = o.optObj("topic")
            val author = o.optObj("author")
            val lights = if (o.has("recommend") && !o.isNull("recommend")) o.optInt2("recommend") else o.optInt2("lights")
            val tag = when {
                title.startsWith("【投票】") -> "投票"
                o.optInt2("isEssence") == 1 -> "精华"
                else -> null
            }
            out.add(
                FeedItem(
                    tid = tid,
                    title = title,
                    excerpt = desc,
                    coverUrl = HupuHtml.thumbUrl(coverUrlOf(o)),
                    lights = lights,
                    replies = o.optInt2("replies"),
                    boardName = topic?.optTextOrNull("name") ?: defaultBoardName ?: "虎扑",
                    topicUrl = topic?.optTextOrNull("url"),
                    authorName = author?.optText("puname")?.ifEmpty { author.optText("username") }?.ifEmpty { null },
                    avatarUrl = HupuHtml.toHttps(author?.optTextOrNull("header")),
                    tag = tag,
                )
            )
        }
        return out
    }

    fun parseTrending(html: String): List<String> {
        val arr = HupuHtml.extractDollarData(html)?.optObj("pageData")?.optArr("trending")
            ?: return emptyList()
        val out = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val t = arr.objAt(i)?.optTextOrNull("title") ?: continue
            if (t.isNotEmpty() && t !in out) out.add(t)
        }
        return out
    }

    fun parseTeamNews(html: String, nowMs: Long): Pair<List<FeedItem>, Boolean> {
        val root = HupuHtml.extractDollarData(html) ?: return emptyList<FeedItem>() to false
        val sr = root.optObj("searchRes") ?: return emptyList<FeedItem>() to false
        val arr = sr.optArr("data") ?: return emptyList<FeedItem>() to (sr.optInt("hasNextPage", 0) == 1)
        val hasNext = sr.optInt("hasNextPage", 0) == 1
        val map = LinkedHashMap<String, FeedItem>()
        for (i in 0 until arr.length()) {
            val o = arr.objAt(i) ?: continue
            val itType = o.optText("itemType")
            if (itType.isNotEmpty() && itType != "post") continue
            val fid = o.optText("fid")
            if (fid.isNotEmpty() && fid != "502") continue
            val tid = o.optText("id").ifEmpty { o.optText("tid") }
            val title = HupuHtml.stripHtmlToText(o.optText("title"))
            if (tid.isEmpty() || title.isEmpty()) continue
            val excerpt = HupuHtml.stripHtmlToText(o.optText("content")).takeIf { s -> s.isNotEmpty() }
            val coverUrl = HupuHtml.thumbUrl(o.optTextOrNull("picture") ?: o.optTextOrNull("img"))
            val lights = if (o.has("recNum") && !o.isNull("recNum")) o.optInt2("recNum") else o.optInt2("lights")
            val replies = o.optInt2("replies")
            val addSec = o.optLong("addtime", 0L).takeIf { v -> v > 0L } ?: (o.optText("addtime").toLongOrNull() ?: 0L)
            val item = FeedItem(
                tid = tid,
                title = title,
                excerpt = excerpt,
                coverUrl = coverUrl,
                lights = lights,
                replies = replies,
                boardName = "篮球资讯",
                authorName = o.optTextOrNull("username") ?: "虎扑篮球资讯",
                timeText = TeamNewsLogic.relativeTimeText(addSec, nowMs),
            )
            if (!map.containsKey(tid)) map[tid] = item
        }
        return map.values.toList() to hasNext
    }

    private fun coverUrlOf(o: JSONObject): String? {
        val arr = o.optArr("pics") ?: o.optArr("picInfos")
        if (arr != null && arr.length() > 0) {
            val first = arr.objAt(0)
            val u = first?.optText("url")?.ifEmpty { null } ?: arr.opt(0)?.toString()
            if (!u.isNullOrBlank() && u.startsWith("http")) return u
        }
        return o.optTextOrNull("cover")?.takeIf { it.startsWith("http") }
            ?: o.optObj("video")?.optTextOrNull("img")?.takeIf { it.startsWith("http") }
    }

    private fun cleanDesc(raw: String): String? {
        val d = raw.trim()
        if (d.isEmpty()) return null
        if (d.startsWith("{\"team\"")) return null
        if (d == "[图片]") return null
        val cleaned = d.replace("[图片]", " ").replace(Regex("\\s+"), " ").trim()
        return cleaned.ifEmpty { null }
    }
}
