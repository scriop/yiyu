package com.yiyu.app.data.parser

import com.yiyu.app.data.ContentBlock
import com.yiyu.app.data.FloorSubReply
import com.yiyu.app.data.ReplyItem
import com.yiyu.app.data.ThreadDetail
import org.json.JSONArray
import org.json.JSONObject

object HupuThreadParser {

    fun parseThreadDetail(html: String): ThreadDetail? {
        val next = HupuHtml.extractNextData(html) ?: return null
        val detail = next.optObj("props")?.optObj("pageProps")?.optObj("detail") ?: return null
        val errCode = detail.optObj("detailErrorInfo")?.optInt("code", 200) ?: 200
        if (errCode != 200) return null
        val th = detail.optObj("thread") ?: return null
        return buildFromThread(th, detail.optObj("replies"), detail.optObj("user"))
    }

    private fun buildFromThread(th: JSONObject, repliesObj: JSONObject?, userObj: JSONObject?): ThreadDetail? {
        val tid = th.optText("tid")
        val title = th.optText("title")
        if (tid.isEmpty() || title.isEmpty()) return null

        val topic = th.optObj("topic")
        val author = th.optObj("author")
        val authorName = author?.optText("puname")?.ifEmpty { author.optText("username") }?.ifEmpty { null } ?: "JRs"

        val lights = if (th.has("recommend") && !th.isNull("recommend")) th.optInt2("recommend") else th.optInt2("lights")

        val content = parseMainContent(th)
        val page = repliesObj?.optInt2("current", 1) ?: 1
        val totalPages = repliesObj?.optInt2("total", 1) ?: 1
        val replyCount = repliesObj?.optInt2("count", th.optInt2("replies")) ?: th.optInt2("replies")

        val replies = ArrayList<ReplyItem>()
        val list = repliesObj?.optArr("list")
        if (list != null) {
            var normalIdx = 0
            for (i in 0 until list.length()) {
                val o = list.objAt(i) ?: continue
                if (o.optBool2("isDelete") || o.optBool2("isSelfDelete")) continue
                val rAuthor = o.optObj("author")
                val rName = rAuthor?.optText("puname")?.ifEmpty { rAuthor.optText("username") }?.ifEmpty { null } ?: "匿名JR"
                val rawHtml = o.optText("content").ifEmpty { o.optText("dealContent") }
                val blocks = HupuHtml.htmlToBlocks(rawHtml)
                if (blocks.isEmpty()) continue
                normalIdx++
                val q = o.optObj("quote")
                val qAuthor = q?.optObj("author")?.let { it.optText("puname").ifEmpty { it.optText("username") } }
                val qPidRaw = q?.opt("pid")?.toString()?.trim().orEmpty()
                val qPid = if (qPidRaw == "null") "" else qPidRaw
                replies.add(
                    ReplyItem(
                        pid = o.optText("pid"),
                        authorName = rName,
                        avatarUrl = HupuHtml.toHttps(rAuthor?.optTextOrNull("header")),
                        content = blocks,
                        lights = o.optInt2("allLightCount", o.optInt2("count")),
                        createdAtText = o.optText("createdAtFormat"),
                        location = o.optText("location"),
                        isStarter = o.optBool2("isStarter"),
                        replyNum = o.optInt2("replyNum"),
                        quoteAuthor = qAuthor?.ifEmpty { null },
                        quoteText = HupuHtml.plainQuoteSnippet(q?.optText("content")),
                        quotePid = qPid,
                    )
                )
            }
        }

        return ThreadDetail(
            tid = tid,
            title = title,
            topicName = topic?.optTextOrNull("name") ?: "虎扑社区",
            topicUrl = topic?.optTextOrNull("url"),
            authorName = authorName,
            avatarUrl = HupuHtml.toHttps(author?.optTextOrNull("header")),
            createdAtText = th.optText("createdAtFormat"),
            location = th.optText("location"),
            lights = lights,
            replyCount = replyCount,
            content = content,
            replies = replies,
            replyPage = page,
            replyTotalPages = totalPages,
        )
    }

    fun parseFloorReplies(json: String): Pair<List<FloorSubReply>, String?> {
        return runCatching {
            val root = JSONObject(json)
            val data = root.optObj("data") ?: return@runCatching (emptyList<FloorSubReply>() to null)
            val arr = data.optArr("replies") ?: return@runCatching (emptyList<FloorSubReply>() to null)
            val nextLong = data.optString("nextPage", "0").trim().toLongOrNull() ?: 0L
            var lastSeenPid: String? = null
            val out = ArrayList<FloorSubReply>()
            for (i in 0 until arr.length()) {
                val o = arr.objAt(i) ?: continue
                val pidRaw = o.opt("pid")?.toString()?.trim().orEmpty()
                val pid = if (pidRaw == "null") "" else pidRaw
                if (pid.isEmpty()) continue
                lastSeenPid = pid
                val u = o.optObj("user")
                val name = u?.optText("username")?.ifBlank { "JRs" } ?: "JRs"
                val av = u?.optTextOrNull("header")?.let { HupuHtml.toHttps(it) }
                val starter = o.optBool2("lz", false)
                val lights = if (!o.has("lights") || o.isNull("lights")) {
                    o.optInt2("allLightCount", 0)
                } else {
                    o.optInt2("lights", 0)
                }
                val html = o.optText("content").ifBlank { o.optText("dealContent") }
                val blocks = HupuHtml.htmlToBlocks(html)
                val q = o.optObj("quote")
                val qAuthor = q?.let { qo ->
                    qo.optText("username").ifBlank { qo.optText("puname") }.ifBlank { null }
                        ?: qo.optObj("author")?.let { ao -> ao.optText("username").ifBlank { ao.optText("puname") }.ifBlank { null } }
                        ?: qo.optObj("user")?.let { uo -> uo.optText("username").ifBlank { uo.optText("puname") }.ifBlank { null } }
                }
                val created = u?.optText("createDt").orEmpty()
                out.add(
                    FloorSubReply(
                        pid = pid,
                        authorName = name,
                        avatarUrl = av,
                        isStarter = starter,
                        lights = lights,
                        content = blocks,
                        quoteAuthor = qAuthor,
                        createdAtText = created,
                    )
                )
            }
            out to (if (nextLong > 0L) lastSeenPid else null)
        }.getOrDefault(emptyList<FloorSubReply>() to null)
    }

    private fun parseMainContent(th: JSONObject): List<ContentBlock> {
        val fmt = th.optTextOrNull("format")
        var baseBlocks: List<ContentBlock>? = null
        if (fmt != null && fmt.startsWith("{")) {
            val fromV3 = runCatching {
                JSONObject(fmt).optObj("jsonV3")?.let { blocksFromJsonV3(it) }
            }.getOrNull()
            if (!fromV3.isNullOrEmpty()) baseBlocks = fromV3
        }
        val resolvedBase = baseBlocks ?: HupuHtml.htmlToBlocks(th.optText("content"))
        val vUrl = HupuHtml.toHttps(th.optTextOrNull("video"))?.takeIf { it.startsWith("http") }
        val vCov = HupuHtml.toHttps(th.optTextOrNull("videoCover"))?.takeIf { it.startsWith("http") }
        if (vUrl != null) {
            val existing = resolvedBase.filterIsInstance<ContentBlock.Video>()
            if (existing.none { it.url == vUrl }) {
                return listOf(ContentBlock.Video(vUrl, vCov)) + resolvedBase.filterNot { it is ContentBlock.Video && it.url == vUrl }
            }
            return resolvedBase.map { b ->
                if (b is ContentBlock.Video && b.url == vUrl && b.coverUrl.isNullOrBlank() && vCov != null) b.copy(coverUrl = vCov) else b
            }
        }
        return resolvedBase
    }

    internal fun blocksFromJsonV3(doc: JSONObject): List<ContentBlock> {
        val content = doc.optArr("content") ?: return emptyList()
        val out = ArrayList<ContentBlock>()
        val textBuf = StringBuilder()
        val emojis = ArrayList<String>()

        fun flushText() {
            val cleaned = textBuf.toString()
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
            textBuf.clear()
            if (cleaned.isNotBlank() || emojis.isNotEmpty()) {
                val list = emojis.toList()
                emojis.clear()
                out.add(ContentBlock.Text(cleaned, list))
            }
        }

        fun walkInline(arr: JSONArray?) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val n = arr.objAt(i) ?: continue
                when (n.optText("type")) {
                    "text" -> textBuf.append(n.optText("text"))
                    "hardBreak" -> textBuf.append('\n')
                    "emoji", "image" -> {
                        val src = HupuHtml.toHttps(n.optObj("attrs")?.optTextOrNull("src"))
                        if (n.optText("type") == "emoji" && !src.isNullOrBlank()) {
                            textBuf.append('￼')
                            emojis.add(src)
                        }
                    }
                    else -> walkInline(n.optArr("content"))
                }
            }
        }

        for (i in 0 until content.length()) {
            val node = content.objAt(i) ?: continue
            when (node.optText("type")) {
                "image" -> {
                    val src = HupuHtml.toHttps(node.optObj("attrs")?.optTextOrNull("src"))
                    if (!src.isNullOrBlank() && src.startsWith("http")) {
                        flushText()
                        out.add(ContentBlock.Image(src))
                    }
                }
                "vote" -> Unit
                "video" -> {
                    flushText()
                    val at = node.optObj("attrs")
                    val u = HupuHtml.toHttps(at?.optTextOrNull("src") ?: at?.optTextOrNull("url") ?: at?.optTextOrNull("video"))
                    val c = HupuHtml.toHttps(at?.optTextOrNull("poster") ?: at?.optTextOrNull("cover"))
                    if (!u.isNullOrBlank() && u.startsWith("http") && out.filterIsInstance<ContentBlock.Video>().none { it.url == u }) {
                        out.add(ContentBlock.Video(u, c))
                    }
                }
                else -> {
                    if (textBuf.isNotEmpty() && !textBuf.endsWith("\n")) textBuf.append("\n\n")
                    walkInline(node.optArr("content"))
                    if (textBuf.isNotEmpty() && !textBuf.endsWith("\n")) textBuf.append("\n\n")
                }
            }
        }
        flushText()
        return out
    }
}
