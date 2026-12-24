package com.yiyu.app.data.parser

import com.yiyu.app.data.HupuLivePlay
import com.yiyu.app.data.HupuNbaDateGame
import com.yiyu.app.data.HupuPlayByPlay
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

object HupuLiveParser {

    private val cnNum = mapOf(
        '一' to 1, '二' to 2, '三' to 3, '四' to 4, '五' to 5,
        '六' to 6, '七' to 7, '八' to 8, '九' to 9, '十' to 10,
    )

    fun parseNbaDateGames(html: String): List<HupuNbaDateGame> {
        val doc = runCatching { Jsoup.parse(html) }.getOrNull() ?: return emptyList()
        val out = ArrayList<HupuNbaDateGame>()
        for (block in doc.select("div.border_a")) {
            val boxHref = block.selectFirst("a[href*='/games/boxscore/']")?.attr("href") ?: continue
            val gameId = boxHref.substringAfterLast('/').takeWhile { it.isDigit() }
            if (gameId.isEmpty()) continue
            val aName = block.selectFirst(".team_vs_a_1 .txt a")?.text()?.trim()
                ?: block.selectFirst(".team_vs_a_1 a[href*='/teams/']")?.text()?.trim().orEmpty()
            val bName = block.selectFirst(".team_vs_a_2 .txt a")?.text()?.trim()
                ?: block.selectFirst(".team_vs_a_2 a[href*='/teams/']")?.text()?.trim().orEmpty()
            if (aName.isBlank() || bName.isBlank()) continue
            val aScore = block.selectFirst(".team_vs_a_1 .num")?.text()?.trim()?.toIntOrNull()
            val bScore = block.selectFirst(".team_vs_a_2 .num")?.text()?.trim()?.toIntOrNull()
            val statusText = block.selectFirst(".team_vs_b .b")?.text()?.trim().orEmpty()
            out.add(
                HupuNbaDateGame(
                    gameId = gameId,
                    teamAName = aName,
                    teamBName = bName,
                    teamAScore = aScore,
                    teamBScore = bScore,
                    statusText = statusText,
                )
            )
        }
        return out
    }

    private data class QuarterRow(val name: String, val quarters: List<Int>, val total: Int?)

    private fun quarterRow(docRoot: Element, css: String): QuarterRow? {
        val row: Element = docRoot.selectFirst(css) ?: return null
        val cells = row.select("td").map { it.text().trim() }.ifEmpty {
            row.select("th, td").map { it.text().trim() }
        }
        if (cells.size < 2) return null
        val quarters = cells.subList(1, cells.lastIndex).map { it.toDoubleOrNull()?.toInt() ?: 0 }
        return QuarterRow(cells.first(), quarters, cells.last().toDoubleOrNull()?.toInt())
    }

    private fun quarterStartOf(text: String): Int? {
        if (!text.contains("开始")) return null
        val m = Regex("第([一二三四五六七八九十]|\\d{1,2})节").find(text) ?: return null
        val token = m.groupValues[1]
        if (token.isEmpty()) return null
        return cnNum[token.first()] ?: token.toIntOrNull()
    }

    private fun isBoldCell(el: Element): Boolean =
        el.selectFirst("b, strong") != null ||
            el.attr("style").contains("bold", ignoreCase = true) ||
            el.className().contains("bold", ignoreCase = true)

    fun parsePlayByPlay(html: String): HupuPlayByPlay? {
        val doc = runCatching { Jsoup.parse(html) }.getOrNull() ?: return null
        val away = quarterRow(doc, "tr.away_score")
        val home = quarterRow(doc, "tr.home_score")

        val container = doc.selectFirst("div.playbyplay_td.table_overflow") ?: doc
        val rows = container.select("tr[id]")
        data class RowRef(val rawId: Long?, val order: Int, val el: Element)
        val ordered = rows.mapIndexed { i, el -> RowRef(el.id().toLongOrNull(), i, el) }
            .sortedWith(compareBy({ it.rawId ?: Long.MAX_VALUE }, { it.order }))

        val items = ArrayList<HupuLivePlay>()
        val usedIds = HashSet<Long>()
        var synthId = -1L
        var quarter = 1

        fun uniqueId(raw: Long?): Long {
            var v = raw ?: synthId--
            while (!usedIds.add(v)) v = synthId--
            return v
        }

        for (ref in ordered) {
            val cells = ref.el.select("td")
            if (cells.isEmpty()) continue
            val id = uniqueId(ref.rawId)
            if (cells.size == 1) {
                val text = cells[0].text().trim()
                if (text.isEmpty()) continue
                quarterStartOf(text)?.let { quarter = it }
                items.add(
                    HupuLivePlay(
                        id = id, quarter = quarter, clock = "", team = "",
                        text = text, score = "", important = isBoldCell(cells[0]), note = true,
                    )
                )
            } else if (cells.size == 3) {
                val clock = cells[0].text().trim()
                val text = cells[1].text().trim()
                val score = cells[2].text().trim()
                if (text.isEmpty()) continue
                quarterStartOf(text)?.let { quarter = it }
                items.add(
                    HupuLivePlay(
                        id = id, quarter = quarter, clock = clock, team = "",
                        text = text, score = score, important = isBoldCell(cells[1]), note = false,
                    )
                )
            } else {
                val clock = cells[0].text().trim()
                val team = cells[1].text().trim()
                val text = cells[2].text().trim()
                val score = cells[cells.size - 1].text().trim()
                if (text.isEmpty()) continue
                quarterStartOf(text)?.let { quarter = it }
                items.add(
                    HupuLivePlay(
                        id = id, quarter = quarter, clock = clock, team = team,
                        text = text, score = score, important = isBoldCell(cells[2]), note = false,
                    )
                )
            }
        }

        if (items.isEmpty() && away == null && home == null) return null
        return HupuPlayByPlay(
            awayName = away?.name.orEmpty(),
            homeName = home?.name.orEmpty(),
            awayQuarters = away?.quarters.orEmpty(),
            homeQuarters = home?.quarters.orEmpty(),
            awayTotal = away?.total,
            homeTotal = home?.total,
            plays = items,
        )
    }
}
