package com.yiyu.app.data.parser

import com.yiyu.app.data.ContentBlock
import org.json.JSONObject
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

object HupuHtml {

    private const val DOLLAR_VAR = "window.\$\$data"

    fun extractDollarData(html: String): JSONObject? {
        val varIdx = html.indexOf(DOLLAR_VAR)
        if (varIdx < 0) return null
        val eqIdx = html.indexOf('=', varIdx + DOLLAR_VAR.length)
        if (eqIdx < 0) return null
        val between = html.substring(varIdx + DOLLAR_VAR.length, eqIdx)
        if (between.trim().isNotEmpty()) return null
        val json = extractBalancedJsonFrom(html, eqIdx + 1) ?: return null
        return runCatching { JSONObject(json) }.getOrNull()
    }

    fun extractNextData(html: String): JSONObject? {
        val doc = Jsoup.parse(html)
        val raw = doc.selectFirst("script#__NEXT_DATA__")?.data() ?: return null
        return runCatching { JSONObject(raw) }.getOrNull()
    }

    private fun extractBalancedJsonFrom(html: String, fromIndex: Int): String? {
        val braceStart = html.indexOf('{', fromIndex)
        if (braceStart < 0) return null
        var depth = 0
        var inString = false
        var escaped = false
        for (i in braceStart until html.length) {
            val c = html[i]
            if (escaped) {
                escaped = false
                continue
            }
            when {
                c == '\\' && inString -> escaped = true
                c == '"' -> inString = !inString
                !inString && c == '{' -> depth++
                !inString && c == '}' -> {
                    depth--
                    if (depth == 0) return html.substring(braceStart, i + 1)
                }
            }
        }
        return null
    }

    fun stripHtmlToText(html: String?): String {
        if (html.isNullOrBlank()) return ""
        return Jsoup.parseBodyFragment(html).text().replace(Regex("\\s+"), " ").trim()
    }

    fun plainQuoteSnippet(html: String?): String? {
        val t = stripHtmlToText(html).replace("[图片]", "").trim()
        if (t.isEmpty()) return null
        return if (t.length > 120) t.take(120) + "…" else t
    }

    fun toHttps(url: String?): String? {
        if (url.isNullOrBlank()) return null
        val u = url.trim()
        return when {
            u.startsWith("https://") -> u
            u.startsWith("http://") -> "https://" + u.removePrefix("http://")
            u.startsWith("//") -> "https:$u"
            else -> u
        }
    }

    fun thumbUrl(url: String?): String? {
        val u = toHttps(url) ?: return null
        if (!u.contains("hoopchina.com.cn") && !u.contains("hupu.com")) return u
        val path = u.substringBefore('?')
        return "$path?x-oss-process=image/resize,m_fill,w_320,h_240"
    }

    private fun isInlineEmoji(img: Element, url: String): Boolean {
        val alt = img.attr("alt")
        if (alt.startsWith("[") && alt.endsWith("]")) return true
        if (url.contains("emoji", ignoreCase = true)) return true
        val m = Regex("_w_(\\d+)_h_(\\d+)_").find(url)
        if (m != null) {
            val w = m.groupValues[1].toIntOrNull() ?: 999
            val h = m.groupValues[2].toIntOrNull() ?: 999
            if (w <= 200 && h <= 200) return true
        }
        return false
    }

    fun htmlToBlocks(html: String?): List<ContentBlock> {
        if (html.isNullOrBlank()) return emptyList()
        val body = Jsoup.parseBodyFragment(html).body()
        body.select("script, style, span[style*=display:none], .slate-hide").remove()

        val blocks = ArrayList<ContentBlock>()
        val textBuf = StringBuilder()
        val emojis = ArrayList<String>()

        fun flushText() {
            val cleaned = textBuf.toString()
                .replace(' ', ' ')
                .replace(Regex("[ \\t]+\\n"), "\n")
                .replace(Regex("\\n{3,}"), "\n\n")
                .trim()
            textBuf.clear()
            val hasText = cleaned.isNotBlank()
            if (hasText || emojis.isNotEmpty()) {
                val list = emojis.toList()
                emojis.clear()
                blocks.add(ContentBlock.Text(cleaned, list))
            }
        }

        fun walk(node: Node) {
            when (node) {
                is TextNode -> {
                    val t = node.getWholeText().replace(' ', ' ')
                    if (t.isNotBlank()) textBuf.append(t)
                }
                is Element -> {
                    when (node.tagName().lowercase()) {
                        "br" -> textBuf.append("\n")
                        "img" -> {
                            val rawUrl = node.attr("src").ifBlank { node.attr("data-origin") }
                            val url = toHttps(rawUrl)
                            if (!url.isNullOrBlank() && url.startsWith("http")) {
                                if (isInlineEmoji(node, url)) {
                                    textBuf.append('￼')
                                    emojis.add(url)
                                } else {
                                    flushText()
                                    blocks.add(ContentBlock.Image(thumbDetail(url) ?: url))
                                }
                            }
                        }
                        "p", "div", "li", "blockquote", "h1", "h2", "h3", "section" -> {
                            if (textBuf.isNotEmpty() && !textBuf.endsWith("\n")) textBuf.append("\n\n")
                            for (child in node.childNodes()) walk(child)
                            if (textBuf.isNotEmpty() && !textBuf.endsWith("\n")) textBuf.append("\n\n")
                        }
                        "video", "audio", "iframe" -> Unit
                        else -> for (child in node.childNodes()) walk(child)
                    }
                }
                else -> Unit
            }
        }

        for (child in body.childNodes()) walk(child)
        flushText()
        return blocks
    }

    private fun thumbDetail(url: String): String? {
        val u = toHttps(url) ?: return null
        if (!u.contains("hoopchina.com.cn")) return u
        val path = u.substringBefore('?')
        return "$path?x-oss-process=image/resize,w_800"
    }
}
