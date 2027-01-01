package com.yiyu.app.data

import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.Jsoup
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object PlayerTeamExtraLogic {

    // region 官方 14 区投篮热图

    val HEAT_PATH_COMMANDS: List<String> = listOf(
        "c,375,80,129",
        "m,265,295;q,90,175,155,0;l,276,0;q,203,117,315,195",
        "m,485,295;q,377,340,264,295;l,315,195;q,367,220,435,195",
        "m,594,0;q,660,180,485,295;l,435,195;q,545,115,472,0",
        "m,690,0;q,697,200,650,251;l,575,208;q,630,110,594,0",
        "m,645,250;q,660,290,490,400;l,465,300;q,540,265,575,205",
        "m,500,390;q,360,430,245,390;l,285,300;q,375,335,460,300",
        "m,250,390;q,160,360,100,255;l,175,205;q,215,272,285,300",
        "m,100,255;q,50,145,65,0;l,155,0;q,120,110,175,205",
        "m,0,0;l,65,0;l,65,113;l,0,113",
        "m,210,610;l,0,610;l,0,113;l,65,113;q,80,320,275,400",
        "m,474,400;l,540,610;l,210,610;l,275,400;q,375,430,475,400",
        "m,750,113;l,750,610;l,540,610;l,474,400;q,665,325,685,113",
        "m,750,0;l,750,113;l,685,113;l,685,0",
    )

    data class HeatCmd(val op: Char, val args: List<Float>)

    data class HeatLabel(val x: Float, val y: Float, val fontPx: Float)

    val HEAT_LABELS: List<HeatLabel> = listOf(
        HeatLabel(380f, 170f, 24f),
        HeatLabel(200f, 90f, 24f),
        HeatLabel(380f, 250f, 24f),
        HeatLabel(560f, 90f, 24f),
        HeatLabel(650f, 90f, 24f),
        HeatLabel(555f, 300f, 24f),
        HeatLabel(375f, 340f, 24f),
        HeatLabel(200f, 300f, 24f),
        HeatLabel(100f, 90f, 24f),
        HeatLabel(35f, 50f, 18f),
        HeatLabel(135f, 500f, 24f),
        HeatLabel(375f, 575f, 24f),
        HeatLabel(660f, 500f, 24f),
        HeatLabel(715f, 50f, 18f),
    )

    /** 叠层绘制后真实可见分区之间的分界线（逻辑坐标 750×616），避免逐块 fill+stroke 被覆盖丢失或画出闭合假斜线。 */
    private val HEAT_ZONE_DIVIDER_SPECS: List<String> = listOf(
        "448.2,186.2;433,195.2;416.1,202.3",
        "363.2,208.5;345.8,205.7;328.3,200.2;312.4,192.8;297,182.7",
        "268.4,152.7;259.2,136.8;252.3,119.7;247.9,101.9;246.1,83.6",
        "273.6,0.2;293.8,-20.2;318.7,-36.1;345.8,-45.7;375.2,-49;403.8,-45.8;431.6,-35.9;455.9,-20.5;476.6,0.5",
        "246.2,281.4;212.1,252.3;184.7,222.1",
        "147.5,22.8;155,0;275.8,0;260.3,29.4;250.9,56.6;247.3,82.8;249.3,107.4;257,130.9;270.5,153.5;289.9,174.9;314.8,194.9;266.8,291.4",
        "465.5,302.4;461.8,303.6",
        "417.5,314.3;391.2,317.1;364,317.2;336.9,314.7;310.2,309.7",
        "265.9,291.2;315,195;342.2,204.4;370.7,207.5;401.7,204.4;434.8,195.1;482.9,290.7",
        "594,0;603.2,29",
        "482.8,290.7;435.2,194.9;459.7,174.4;478.6,152.7;491.8,129.9;499.2,106.3;501,81.6;497.1,55.5;487.5,28.4;472.2,0.3;593.2,0",
        "647.3,249.5;598,221.2",
        "576.5,205.3;588.4,180.8;597.5,156;603.8,131.2;607.4,105.8;608.2,80.2;606.3,53.9;601.5,27.1;594,0.1;689.2,0",
        "645,250;646,253.9",
        "594.4,324.9;562.4,350.1;521.9,378.9",
        "473.1,332.3;465.3,299.9;500.4,280.7;530,258.8;554.7,233.8;575,205;644.3,249.6",
        "500,390;436.8,404.2;405.8,408.1;375.4,409.9;345.8,409.5;316.3,406.8;287.9,402;260.8,395.1",
        "275,322.5;285.2,300.1;307.2,307.6;329.7,313.1;351.9,316.4;373.5,317.5;395.1,316.5;417.2,313.1;438.9,307.6;460,300;499.7,389.3",
        "103.4,252.7;174.7,205.2;197.9,237.3;222.6,262.4;251.8,283.5;284.7,299.9;250.3,389.3",
        "79.5,199.5;70.7,162.9;64.7,124.2",
        "63.8,12.3;65.5,0;155,0.1;147.7,27.1;143.1,53.9;141.4,80.3;142.5,105.9;146.3,131.2;153.2,156.7;162.8,181.3;174.8,204.7;103.3,252.8",
        "0,0;65,0.6;64.6,113;0,112.8;0,0.8",
        "210,610;0,609.6;0,113.5;65,113.1;71.6,163.1;83.8,208.7;101.7,250.6;124.8,288;153.9,322;188.4,351.8;228.7,377.8;274.8,399.9;210.2,609.2",
        "474,400;539.3,610;210.1,609.6;275,400.1;325.6,411.3;375,415;425.3,411.2;474.8,400",
        "750,113;749.4,610;539.9,609.8;474.1,400;519.1,379.1;558.9,353.9;592.9,324.8;622.2,290.9;645.9,252.9;664.3,210.4;677.3,164.2;685.2,113;749.2,113",
        "750,0;749.4,113;685,112.6;685.2,0;749.2,0",
    )

    val HEAT_ZONE_DIVIDERS: List<List<Pair<Float, Float>>> by lazy { parseHeatZoneDividers() }

    fun parseHeatZoneDividers(): List<List<Pair<Float, Float>>> =
        HEAT_ZONE_DIVIDER_SPECS.map { line ->
            line.split(';').mapNotNull { seg ->
                val parts = seg.split(',')
                val x = parts.getOrNull(0)?.trim()?.toFloatOrNull() ?: return@mapNotNull null
                val y = parts.getOrNull(1)?.trim()?.toFloatOrNull() ?: return@mapNotNull null
                Pair(x, y)
            }
        }.filter { it.size >= 2 }

    fun parseHeatCommands(raw: String): List<HeatCmd> {
        if (raw.isBlank()) return emptyList()
        return raw.split(';').mapNotNull { seg ->
            val s = seg.trim()
            if (s.isEmpty()) return@mapNotNull null
            val op = s.first()
            val rest = s.drop(1).trim().removePrefix(",").trim()
            val args = if (rest.isEmpty()) {
                emptyList()
            } else {
                rest.split(',').map { it.trim().toFloatOrNull() ?: return@mapNotNull null }
            }
            HeatCmd(op, args)
        }
    }

    fun parseAllHeatPaths(): List<List<HeatCmd>> = HEAT_PATH_COMMANDS.map { parseHeatCommands(it) }

    fun arcPoints(
        cx: Float,
        cy: Float,
        r: Float,
        fromDeg: Float,
        toDeg: Float,
        steps: Int = 64,
    ): List<Pair<Float, Float>> {
        val n = steps.coerceAtLeast(1)
        val out = ArrayList<Pair<Float, Float>>(n + 1)
        for (i in 0..n) {
            val deg = fromDeg.toDouble() + (toDeg.toDouble() - fromDeg.toDouble()) * (i.toDouble() / n)
            val rad = Math.toRadians(deg)
            out.add(Pair((cx.toDouble() + r.toDouble() * cos(rad)).toFloat(), (cy.toDouble() + r.toDouble() * sin(rad)).toFloat()))
        }
        return out
    }

    /** 逻辑像素 ARGB Long（如 0xFFFF782D），Compose 侧直接 Color(value)。 */
    fun heatLevelColorArgb(level: String, isDark: Boolean, fallbackColor: String = ""): Long {
        return when (level.trim()) {
            "1" -> if (isDark) 0xFFEB6D26L else 0xFFFF782DL
            "2" -> 0xFFFFD600L
            "3" -> if (isDark) 0xFF36A5E3L else 0xFF46B6F5L
            else -> parseHexColorArgb(fallbackColor) ?: 0xFFFFD600L
        }
    }

    private fun parseHexColorArgb(hex: String): Long? {
        val s = hex.trim().removePrefix("#")
        if (s.length != 6 && s.length != 8) return null
        val v = s.toLongOrNull(16) ?: return null
        return if (s.length == 6) 0xFF000000L or v else v
    }

    data class ShootAreaZone(
        val areaId: Int,
        val fgs: String = "",
        val fgm: String = "",
        val fgp: String = "",
        val level: String = "",
        val color: String = "",
    )

    data class ShootHeatmapData(
        val areas: List<ShootAreaZone?>,
        val lastUpdate: String = "",
    ) {
        fun zoneAt(index0: Int): ShootAreaZone? = areas.getOrNull(index0)
    }

    /**
     * 按 areaId.toInt()-1 放入 0..13，越界丢弃。
     * 实测虎扑无比赛阶段会返回 14 条 fgs="0"、level="0" 的占位项，需判为无数据。
     */
    fun parseShootHotMap(json: String): ShootHeatmapData? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val result = root.optJSONObject("result") ?: return null
        val arr = result.optJSONArray("shootAreaDTOList") ?: return null
        val slots = arrayOfNulls<ShootAreaZone>(14)
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val aid = o.optString("areaId").trim().toIntOrNull() ?: continue
            val idx = aid - 1
            if (idx !in 0..13) continue
            slots[idx] = ShootAreaZone(
                areaId = aid,
                fgs = o.optString("fgs", ""),
                fgm = o.optString("fgm", ""),
                fgp = o.optString("fgp", ""),
                level = o.optString("level", ""),
                color = o.optString("color", ""),
            )
        }
        val hasAny = slots.any { z -> z != null && (z.fgs.trim().toIntOrNull() ?: 0) > 0 }
        if (!hasAny) return null
        return ShootHeatmapData(areas = slots.toList(), lastUpdate = result.optString("last_update", "").trim())
    }

    fun formatHeatLastUpdate(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return ""
        return t.replace(Regex("日\\s*"), "日 ")
    }

    // endregion

    // region 虎扑两步 playerId 映射

    data class HupuPlayerLink(
        val enKey: String,
        val cn: String,
        val nbaGdcId: String,
        val href: String,
    )

    private val GDC_ID_REGEX = Regex("-(\\d+)\\.html")
    private val PLAYER_SLUG_REGEX = Regex("/players/([^/?#]+?)-\\d+\\.html")
    private val NEXT_DATA_REGEX = Regex("<script id=\"__NEXT_DATA__\"[^>]*>(.*?)</script>", RegexOption.DOT_MATCHES_ALL)

    fun extractNbaGdcIdFromHref(href: String): String? =
        GDC_ID_REGEX.find(href)?.groupValues?.getOrNull(1)

    fun parseHupuPlayerLinksFromHtml(html: String): List<HupuPlayerLink> {
        val out = ArrayList<HupuPlayerLink>()
        val seen = HashSet<String>()
        val doc = runCatching { Jsoup.parse(html) }.getOrNull() ?: return emptyList()
        for (tr in doc.select("tr")) {
            val a = tr.select("a[href*='/players/']").firstOrNull { it.text().isNotBlank() } ?: continue
            val href = a.attr("href")
            val gdc = extractNbaGdcIdFromHref(href) ?: continue
            if (!seen.add(gdc)) continue
            val cn = PlayerNameDictionary.cleanChineseName(a.text())
            val pText = a.closest("td")?.selectFirst("p")?.text().orEmpty().trim()
                .trim('(', ')', '（', '）').trim()
            val enKey = if (pText.isNotEmpty()) {
                PlayerNameDictionary.normalizePlayerKey(pText)
            } else {
                val slug = PLAYER_SLUG_REGEX.find(href)?.groupValues?.getOrNull(1).orEmpty()
                PlayerNameDictionary.normalizePlayerKey(slug)
            }
            out.add(HupuPlayerLink(enKey = enKey, cn = cn, nbaGdcId = gdc, href = href))
        }
        return out
    }

    private fun jsonScalarToPlainString(v: Any?): String? {
        return when (v) {
            null, JSONObject.NULL -> null
            is Int -> v.toString()
            is Long -> v.toString()
            is Short, is Byte -> v.toString()
            is Double -> if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()
            is Float -> if (v % 1.0f == 0.0f) v.toLong().toString() else v.toString()
            else -> v.toString().trim()
        }
    }

    fun parseHupuInternalPlayerId(playerPageHtml: String, expectedNbaGdcId: String): String? {
        val m = NEXT_DATA_REGEX.find(playerPageHtml) ?: return null
        val root = runCatching { JSONObject(m.groupValues[1]) }.getOrNull() ?: return null
        val player = root.optJSONObject("props")
            ?.optJSONObject("pageProps")
            ?.optJSONObject("headerInfo")
            ?.optJSONObject("player") ?: return null
        val pid = jsonScalarToPlainString(player.opt("playerId")).orEmpty()
        val gdc = jsonScalarToPlainString(player.opt("nbaGdcId")).orEmpty()
        if (pid.isBlank() || pid == "0") return null
        if (gdc != expectedNbaGdcId.trim()) return null
        return pid
    }

    fun matchHupuLinkForPlayer(
        links: List<HupuPlayerLink>,
        playerNameEn: String,
        playerNameCn: String,
    ): HupuPlayerLink? {
        val targetKey = PlayerNameDictionary.normalizePlayerKey(playerNameEn)
        if (targetKey.isNotEmpty()) {
            links.firstOrNull { it.enKey == targetKey }?.let { return it }
        }
        val targetCn = PlayerNameDictionary.cleanChineseName(playerNameCn)
        if (targetCn.isNotEmpty()) {
            links.firstOrNull { it.cn == targetCn }?.let { return it }
        }
        return null
    }

    // endregion

    // region 薪水与合同

    data class PlayerContractItem(
        val year: Int,
        val salary: Long,
        val yearsRemaining: Int? = null,
        val optionType: Int = 0,
    )

    private val CONTRACT_YEAR_REGEX = Regex("/contracts/(\\d+)")

    fun extractContractYearFromUrl(url: String): Int? =
        CONTRACT_YEAR_REGEX.find(url)?.groupValues?.getOrNull(1)?.toIntOrNull()

    fun parsePlayerContract(url: String, json: String): PlayerContractItem? {
        val year = extractContractYearFromUrl(url) ?: return null
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        return parseContractObject(root, year)
    }

    private fun parseContractObject(root: JSONObject, year: Int): PlayerContractItem {
        val salaryObj = root.opt("salary")
        val salary = when (salaryObj) {
            is Number -> salaryObj.toLong()
            is String -> salaryObj.trim().toLongOrNull() ?: 0L
            else -> 0L
        }
        val yrObj = root.opt("yearsRemaining")
        val yearsRemaining = when {
            yrObj == null || yrObj == JSONObject.NULL -> null
            yrObj is Number -> yrObj.toInt()
            else -> yrObj.toString().trim().toIntOrNull()
        }
        val optObj = root.opt("optionType")
        val optionType = when (optObj) {
            is Number -> optObj.toInt()
            is String -> optObj.trim().toIntOrNull() ?: 0
            else -> 0
        }
        return PlayerContractItem(year = year, salary = salary, yearsRemaining = yearsRemaining, optionType = optionType)
    }

    fun parseContractYearsRemainingFromJson(json: String): Int? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        return parseContractObject(root, 0).yearsRemaining
    }

    fun contractSeasonLabel(y: Int): String = "${y - 1}-${(y % 100).toString().padStart(2, '0')}"

    /** 仅当 curYear 起连续 yearsRemaining 个年份全部有记录时返回总额与 optionType，绝不拿单年冒充总额。 */
    fun remainingTotalIfCovered(items: List<PlayerContractItem>, curYear: Int): Pair<Long, Int>? {
        val byYear = items.associateBy { it.year }
        val cur = byYear[curYear] ?: return null
        val n = cur.yearsRemaining ?: return null
        if (n <= 0) return null
        if (!(0 until n).all { byYear.containsKey(curYear + it) }) return null
        val total = (0 until n).sumOf { byYear[curYear + it]!!.salary }
        return Pair(total, cur.optionType)
    }

    fun recentSalaryItems(items: List<PlayerContractItem>, curYear: Int, limit: Int = 5): List<PlayerContractItem> {
        val byYear = LinkedHashMap<Int, PlayerContractItem>()
        items.forEach { byYear.putIfAbsent(it.year, it) }
        val primary = byYear.values.filter { it.year <= curYear }.sortedByDescending { it.year }.take(limit)
        if (primary.size >= limit) return primary.sortedBy { it.year }
        val chosenYears = primary.map { it.year }.toSet()
        val fill = byYear.values.filter { it.year !in chosenYears }
            .sortedWith(compareBy({ abs(it.year - curYear) }, { -it.year }))
            .take(limit - primary.size)
        return (primary + fill).sortedBy { it.year }
    }

    private val HUPU_CONTRACT_YEAR_LINE_RE =
        Regex("""^#\s*(\d{4})\s*-\s*(\d{2,4})\s*赛季\s+([\d.]+)\s*(亿|万)?美元""")

    /**
     * 解析虎扑 playerPage 的 contractDetails 文本（如 "4年1.85亿美元，2026年签约\n#2026-27赛季  4124万美元..."）。
     * 赛季年份按赛季结束年（startYear+1），金额兼容「万美元/亿美元」。curYear 的 yearsRemaining 仅在 curYear 起连续覆盖时给出，便于复用 remainingTotalIfCovered 校验求和。
     */
    fun parseHupuContractDetailsText(details: String, salaryFallback: Long, curYear: Int): List<PlayerContractItem> {
        val byYear = LinkedHashMap<Int, Long>()
        details.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (!line.startsWith("#")) return@forEach
            val m = HUPU_CONTRACT_YEAR_LINE_RE.find(line) ?: return@forEach
            val startY = m.groupValues[1].toIntOrNull() ?: return@forEach
            val endY = startY + 1
            val amt = m.groupValues[3].toDoubleOrNull() ?: return@forEach
            val unit = m.groupValues[4]
            val salary = Math.round(if (unit == "亿") amt * 100_000_000.0 else amt * 10_000.0)
            if (salary > 0L) byYear[endY] = salary
        }
        val hasDetailRows = byYear.isNotEmpty()
        if (!hasDetailRows && salaryFallback > 0L) byYear[curYear] = salaryFallback
        var cont = 0
        while (byYear.containsKey(curYear + cont)) cont++
        return byYear.entries.sortedBy { it.key }.map { (y, s) ->
            PlayerContractItem(
                year = y,
                salary = s,
                yearsRemaining = if (hasDetailRows && y == curYear && cont > 0) cont else null,
                optionType = 0,
            )
        }
    }

    fun parseHupuPlayerContractsFromHtml(html: String, curYear: Int): List<PlayerContractItem> {
        val m = NEXT_DATA_REGEX.find(html) ?: return emptyList()
        val root = runCatching { JSONObject(m.groupValues[1]) }.getOrNull() ?: return emptyList()
        val player = root.optJSONObject("props")
            ?.optJSONObject("pageProps")
            ?.optJSONObject("headerInfo")
            ?.optJSONObject("player") ?: return emptyList()
        val salary = when (val so = player.opt("salary")) {
            is Number -> so.toLong()
            is String -> so.trim().toLongOrNull() ?: 0L
            else -> 0L
        }
        val details = player.optString("contractDetails", "")
        return parseHupuContractDetailsText(details, salary, curYear)
    }

    fun contractsToJson(items: List<PlayerContractItem>): String {
        val arr = JSONArray()
        items.sortedBy { it.year }.forEach { c ->
            val o = JSONObject()
                .put("year", c.year)
                .put("salary", c.salary)
                .put("yearsRemaining", c.yearsRemaining ?: JSONObject.NULL)
                .put("optionType", c.optionType)
            arr.put(o)
        }
        return arr.toString()
    }

    fun contractsFromJson(raw: String): List<PlayerContractItem> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<PlayerContractItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val yrObj = o.opt("yearsRemaining")
            val yr = when {
                yrObj == null || yrObj == JSONObject.NULL -> null
                yrObj is Number -> yrObj.toInt()
                else -> yrObj.toString().toIntOrNull()
            }
            out.add(
                PlayerContractItem(
                    year = o.optInt("year", 0),
                    salary = o.optLong("salary", 0L),
                    yearsRemaining = yr,
                    optionType = o.optInt("optionType", 0),
                ),
            )
        }
        return out.filter { it.year > 0 }.distinctBy { it.year }
    }

    fun formatM(salary: Long): String = String.format(Locale.US, "%.2f", salary / 1_000_000.0)

    // endregion

    // region 荣誉

    data class PlayerAwardSummary(
        val awardId: String,
        val name: String,
        val years: List<Int>,
    )

    val AWARD_CN_BY_AID: Map<String, String> = mapOf(
        "33" to "常规赛 MVP",
        "43" to "总决赛 MVP",
        "44" to "最佳阵容一阵",
        "45" to "最佳阵容二阵",
        "46" to "最佳阵容三阵",
        "53" to "全明星赛 MVP",
        "217" to "西决 MVP",
        "47" to "最佳新秀一阵",
        "297" to "年度最佳关键球员",
        "77" to "年度最佳队友奖",
    )

    val AWARD_CN_BY_EN: Map<String, String> = mapOf(
        "MVP" to "常规赛 MVP",
        "Finals MVP" to "总决赛 MVP",
        "All-NBA 1st Team" to "最佳阵容一阵",
        "All-NBA 2nd Team" to "最佳阵容二阵",
        "All-NBA 3rd Team" to "最佳阵容三阵",
        "All-Star MVP" to "全明星赛 MVP",
        "NBA Western Conference Finals MVP" to "西决 MVP",
        "NBA Eastern Conference Finals MVP" to "东决 MVP",
        "All-Rookie 1st Team" to "最佳新秀一阵",
        "All-Rookie 2nd Team" to "最佳新秀二阵",
        "Defensive Player of the Year" to "年度最佳防守球员",
        "Rookie of the Year" to "年度最佳新秀",
        "Sixth Man of the Year" to "最佳第六人",
        "Most Improved Player" to "最快进步球员",
        "All-Defensive 1st Team" to "最佳防守一阵",
        "All-Defensive 2nd Team" to "最佳防守二阵",
        "Clutch Player of the Year" to "年度最佳关键球员",
        "Twyman-Stokes Teammate of the Year Award" to "年度最佳队友奖",
    )

    private val AWARD_CN_BY_EN_LOWER: Map<String, String> = AWARD_CN_BY_EN.entries.associate { it.key.lowercase(Locale.ROOT) to it.value }

    private val CORE_AWARD_PRIORITY = listOf("33", "43", "44", "45", "46", "53", "217", "47")

    fun awardChineseNameOrNull(aid: String, enName: String? = null): String? {
        AWARD_CN_BY_AID[aid]?.let { return it }
        val en = enName?.trim().orEmpty()
        if (en.isEmpty()) return null
        return AWARD_CN_BY_EN[en] ?: AWARD_CN_BY_EN_LOWER[en.lowercase(Locale.ROOT)]
    }

    fun resolveAwardDisplayName(aid: String, enName: String?): String {
        return awardChineseNameOrNull(aid, enName) ?: enName?.trim().takeUnless { it.isNullOrEmpty() } ?: "奖项 $aid"
    }

    fun parseAwardYearAndAid(ref: String): Pair<Int, String>? {
        val m = Regex("/seasons/(\\d+)/awards/(\\d+)").find(ref) ?: return null
        val y = m.groupValues[1].toIntOrNull() ?: return null
        val aid = m.groupValues[2]
        return Pair(y, aid)
    }

    /** 返回 aid -> 去重降序年份列表。 */
    fun groupAwardYearsFromRefs(refs: List<String>): Map<String, List<Int>> {
        val tmp = LinkedHashMap<String, MutableSet<Int>>()
        for (ref in refs) {
            val (y, aid) = parseAwardYearAndAid(ref) ?: continue
            tmp.getOrPut(aid) { sortedSetOf() }.add(y)
        }
        val out = LinkedHashMap<String, List<Int>>()
        tmp.forEach { (aid, ys) -> out[aid] = ys.sortedDescending() }
        return out
    }

    /** 每个 aid 取一条代表 $ref（转 https）。 */
    fun awardRepresentativeRefs(refs: List<String>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (ref in refs) {
            val (_, aid) = parseAwardYearAndAid(ref) ?: continue
            if (!out.containsKey(aid)) {
                out[aid] = ref.replaceFirst("http://", "https://")
            }
        }
        return out
    }

    fun sortAwardSummaries(list: List<PlayerAwardSummary>): List<PlayerAwardSummary> =
        list.sortedWith(
            compareByDescending<PlayerAwardSummary> { it.years.size }
                .thenBy { val idx = CORE_AWARD_PRIORITY.indexOf(it.awardId); if (idx >= 0) idx else 1000 }
                .thenBy { it.awardId.toIntOrNull() ?: Int.MAX_VALUE },
        )

    fun awardsToJson(list: List<PlayerAwardSummary>): String {
        val arr = JSONArray()
        list.forEach { a ->
            val ys = JSONArray()
            a.years.forEach { ys.put(it) }
            arr.put(JSONObject().put("awardId", a.awardId).put("name", a.name).put("years", ys))
        }
        return arr.toString()
    }

    fun awardsFromJson(raw: String): List<PlayerAwardSummary> {
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<PlayerAwardSummary>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val aid = o.optString("awardId", "")
            if (aid.isBlank()) continue
            val ysArr = o.optJSONArray("years")
            val ys = ArrayList<Int>()
            if (ysArr != null) {
                for (k in 0 until ysArr.length()) {
                    ysArr.optInt(k, -1).takeIf { it > 0 }?.let { ys.add(it) }
                }
            }
            out.add(PlayerAwardSummary(aid, o.optString("name", ""), ys.distinct().sortedDescending()))
        }
        return sortAwardSummaries(out)
    }

    fun formatAwardYearsLine(years: List<Int>, maxShow: Int = 4): String {
        val desc = years.distinct().sortedDescending()
        if (desc.isEmpty()) return ""
        return if (desc.size <= maxShow) {
            desc.joinToString("、")
        } else {
            desc.take(maxShow).joinToString("、") + " 等"
        }
    }

    // endregion

    // region byteam 联盟排名

    /**
     * 顶层 categories 过滤 names 非空项建 name -> names 表（general.names 里 avgRebounds 重复不影响按名 put）。
     * teams[].categories 的 names 自身为空，用 values 按顶层 names 下标对齐；
     * 同名多块为 Own(splitId=0) 与 Opponent(splitId=900)，跳过 splitId=900 且每类只取首个有效块。
     */
    fun parseByteamStatsMaps(json: String): Map<String, Map<String, Double>> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        val catNames = LinkedHashMap<String, List<String>>()
        val topCats = root.optJSONArray("categories")
        if (topCats != null) {
            for (i in 0 until topCats.length()) {
                val c = topCats.optJSONObject(i) ?: continue
                val names = c.optJSONArray("names") ?: continue
                if (names.length() == 0) continue
                val name = c.optString("name", "")
                if (name.isBlank() || catNames.containsKey(name)) continue
                val list = ArrayList<String>(names.length())
                for (k in 0 until names.length()) list.add(names.optString(k, ""))
                catNames[name] = list
            }
        }
        val out = LinkedHashMap<String, Map<String, Double>>()
        val teams = root.optJSONArray("teams") ?: return emptyMap()
        for (i in 0 until teams.length()) {
            val t = teams.optJSONObject(i) ?: continue
            val tid = t.optJSONObject("team")?.optString("id").orEmpty().trim()
            if (tid.isEmpty()) continue
            val map = HashMap<String, Double>()
            val filledCats = HashSet<String>()
            val tCats = t.optJSONArray("categories")
            if (tCats != null) {
                for (j in 0 until tCats.length()) {
                    val tc = tCats.optJSONObject(j) ?: continue
                    val cname = tc.optString("name", "")
                    if (cname.isEmpty() || filledCats.contains(cname)) continue
                    if (tc.optString("splitId", "0") == "900") continue
                    val names = catNames[cname] ?: continue
                    val values = tc.optJSONArray("values") ?: continue
                    if (names.isEmpty() || values.length() != names.size) continue
                    for (k in names.indices) {
                        val key = names[k]
                        if (key.isEmpty()) continue
                        val v = values.optDouble(k, Double.NaN)
                        map[key] = v
                    }
                    filledCats.add(cname)
                }
            }
            out[tid] = map
        }
        return out
    }

    fun byteamStatRank(
        allMaps: Map<String, Map<String, Double>>,
        teamId: String,
        statKey: String,
        lowerIsBetter: Boolean = statKey == "avgTurnovers",
    ): Int? {
        val myMap = allMaps[teamId] ?: return null
        val myGp = myMap["gamesPlayed"] ?: return null
        if (myGp <= 0.0 || myGp.isNaN()) return null
        val myVal = myMap[statKey]?.takeIf { !it.isNaN() } ?: return null
        val vals = ArrayList<Double>()
        for (m in allMaps.values) {
            val gp = m["gamesPlayed"] ?: continue
            if (gp <= 0.0 || gp.isNaN()) continue
            val v = m[statKey] ?: continue
            if (v.isNaN()) continue
            vals.add(v)
        }
        if (vals.size < 5) return null
        val better = vals.count { if (lowerIsBetter) it < myVal else it > myVal }
        return 1 + better
    }

    /**
     * ESPN common/v3 /stats 对从未打过季后赛的球员请求 seasontype=3 会回退成常规赛数据，
     * 根节点 filters 里 name=="seasontype" 的 value 会变为 "2"，据此拒绝误把常规赛当季后赛。
     */
    fun isSeasonTypePayload(json: String, expectedType: Int): Boolean {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return false
        val filters = root.optJSONArray("filters") ?: return true
        for (i in 0 until filters.length()) {
            val f = filters.optJSONObject(i) ?: continue
            if (f.optString("name") == "seasontype") {
                return f.optString("value") == expectedType.toString()
            }
        }
        return true
    }

    fun isByteamRequestedType(json: String, expectedType: Int, expectedYear: Int? = null): Boolean {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return false
        val req = root.optJSONObject("requestedSeason") ?: return true
        if (expectedYear != null) {
            val y = req.optInt("year", -1)
            if (y != -1 && y != expectedYear) return false
        }
        val tObj = req.optJSONObject("type") ?: return true
        val tInt = tObj.optInt("type", -1)
        val tId = tObj.optString("id", "")
        return tInt == expectedType || tId == expectedType.toString()
    }

    fun formatByteamAvg(v: Double?): String =
        if (v == null || v.isNaN()) "—" else String.format(Locale.US, "%.1f", v)

    fun formatByteamPct(v: Double?): String =
        if (v == null || v.isNaN()) "—" else String.format(Locale.US, "%.1f%%", v)

    fun formatSigned1(v: Double?): String =
        if (v == null || v.isNaN()) "—" else String.format(Locale.US, "%+.1f", v)

    fun byteamPointsAgainst(map: Map<String, Double>?): Double? {
        map ?: return null
        val pts = map["avgPoints"]?.takeIf { !it.isNaN() } ?: return null
        val diff = map["avgPointsDifferential"]?.takeIf { !it.isNaN() } ?: return null
        return pts - diff
    }

    val BYTEAM_BOARD_SORT_KEYS: Set<String> = setOf(
        "avgPoints", "pointsAgainst", "avgPointsDifferential", "fieldGoalPct",
        "threePointFieldGoalPct", "freeThrowPct", "avgRebounds", "avgAssists",
        "avgSteals", "avgBlocks", "avgTurnovers", "gamesPlayed",
    )

    fun byteamMetricValue(map: Map<String, Double>, key: String): Double? {
        if (key == "pointsAgainst") return byteamPointsAgainst(map)
        return map[key]?.takeIf { !it.isNaN() }
    }

    fun sortByteamTeamIds(allMaps: Map<String, Map<String, Double>>, sortKey: String, ascending: Boolean): List<String> {
        val nonNull = ArrayList<Pair<String, Double>>()
        val nullIds = ArrayList<String>()
        for ((id, m) in allMaps) {
            val gp = m["gamesPlayed"] ?: continue
            if (gp.isNaN() || gp <= 0.0) continue
            val v = byteamMetricValue(m, sortKey)
            if (v == null || v.isNaN()) nullIds.add(id) else nonNull.add(id to v)
        }
        val valueCmp = if (ascending) {
            compareBy<Pair<String, Double>> { it.second }
        } else {
            compareByDescending<Pair<String, Double>> { it.second }
        }
        val sortedNonNull = nonNull.sortedWith(
            valueCmp
                .thenByDescending { allMaps[it.first]?.get("avgPoints") ?: Double.NEGATIVE_INFINITY }
                .thenBy { it.first },
        ).map { it.first }
        val sortedNull = nullIds.sortedWith(
            compareByDescending<String> { allMaps[it]?.get("avgPoints") ?: Double.NEGATIVE_INFINITY }.thenBy { it },
        )
        return sortedNonNull + sortedNull
    }

    fun formatByteamBoardValue(map: Map<String, Double>, key: String): String {
        val v = byteamMetricValue(map, key) ?: return "—"
        return when {
            key.endsWith("Pct") -> formatByteamPct(v)
            key == "avgPointsDifferential" -> formatSigned1(v)
            key == "gamesPlayed" -> v.toInt().toString()
            else -> formatByteamAvg(v)
        }
    }

    // endregion

    // region 历史赛季战绩与统计

    data class TeamOverallRecord(
        val wins: Int,
        val losses: Int,
        val gamesPlayed: Int,
        val avgPointsFor: Double?,
    )

    private fun statValueMap(stats: JSONArray?): Map<String, Double> {
        if (stats == null) return emptyMap()
        val out = HashMap<String, Double>()
        for (i in 0 until stats.length()) {
            val s = stats.optJSONObject(i) ?: continue
            val name = s.optString("name", "")
            if (name.isEmpty()) continue
            val rawV = s.opt("value")
            val v = when (rawV) {
                is Number -> rawV.toDouble()
                is String -> rawV.trim().toDoubleOrNull() ?: s.optString("displayValue").trim().removePrefix("+").toDoubleOrNull()
                else -> null
            }
            if (v != null && !v.isNaN()) out[name] = v
        }
        return out
    }

    fun parseOverallRecord(json: String): TeamOverallRecord? {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return null
        val items = root.optJSONArray("items") ?: return null
        for (i in 0 until items.length()) {
            val it = items.optJSONObject(i) ?: continue
            if (it.optString("name") != "overall") continue
            val map = statValueMap(it.optJSONArray("stats"))
            val summary = it.optString("summary", "")
            val parts = summary.split('-')
            val sumW = parts.getOrNull(0)?.trim()?.toIntOrNull()
            val sumL = parts.getOrNull(1)?.trim()?.toIntOrNull()
            val w = map["wins"]?.toInt() ?: sumW ?: return null
            val l = map["losses"]?.toInt() ?: sumL ?: return null
            val gp = map["gamesPlayed"]?.toInt() ?: (w + l)
            if (gp <= 0 || w + l <= 0) return null
            return TeamOverallRecord(
                wins = w,
                losses = l,
                gamesPlayed = gp,
                avgPointsFor = map["avgPointsFor"],
            )
        }
        return null
    }

    fun parseTeamStatNameValues(json: String): Map<String, Double> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyMap()
        val cats = root.optJSONObject("splits")?.optJSONArray("categories") ?: root.optJSONArray("categories") ?: return emptyMap()
        val out = HashMap<String, Double>()
        for (i in 0 until cats.length()) {
            val c = cats.optJSONObject(i) ?: continue
            val arr = c.optJSONArray("stats") ?: continue
            out.putAll(statValueMap(arr))
        }
        return out
    }

    data class HistorySeasonRow(
        val year: Int,
        val games: Int,
        val wins: Int,
        val losses: Int,
        val avgPointsFor: Double?,
        val avgRebounds: Double?,
        val totalPoints: Double?,
        val totalRebounds: Double?,
        val usedEstimate: Boolean = false,
    )

    fun buildHistorySeasonRow(year: Int, recordJson: String, statsJson: String?): HistorySeasonRow? {
        val rec = parseOverallRecord(recordJson) ?: return null
        val stats = if (statsJson.isNullOrBlank()) emptyMap() else parseTeamStatNameValues(statsJson)
        val avgReb = stats["avgRebounds"]
        val totPts = stats["points"] ?: stats["totalPoints"]
        val totReb = stats["rebounds"] ?: stats["totalRebounds"]
        val estimated = totPts == null || totReb == null
        return HistorySeasonRow(
            year = year,
            games = rec.gamesPlayed,
            wins = rec.wins,
            losses = rec.losses,
            avgPointsFor = rec.avgPointsFor ?: stats["avgPoints"],
            avgRebounds = avgReb,
            totalPoints = totPts,
            totalRebounds = totReb,
            usedEstimate = estimated,
        )
    }

    fun shortSeasonLabel(year: Int): String {
        val a = ((year - 1) % 100 + 100) % 100
        val b = ((year % 100) + 100) % 100
        return String.format(Locale.US, "%02d-%02d", a, b)
    }

    fun winLossText(wins: Int, losses: Int): String = "${wins}胜${losses}负"

    fun winPctText(wins: Int, losses: Int): String {
        val total = wins + losses
        if (total <= 0) return "0.0%"
        return String.format(Locale.US, "%.1f%%", wins * 100.0 / total)
    }

    fun historyPointsCell(row: HistorySeasonRow, avgMode: Boolean): Pair<String, Boolean> {
        if (avgMode) return Pair(formatByteamAvg(row.avgPointsFor), false)
        val tot = row.totalPoints
        if (tot != null && !tot.isNaN()) return Pair(tot.roundToInt().toString(), false)
        val avg = row.avgPointsFor ?: return Pair("—", false)
        return Pair((avg * row.games).roundToInt().toString(), true)
    }

    fun historyReboundsCell(row: HistorySeasonRow, avgMode: Boolean): Pair<String, Boolean> {
        if (avgMode) return Pair(formatByteamAvg(row.avgRebounds), false)
        val tot = row.totalRebounds
        if (tot != null && !tot.isNaN()) return Pair(tot.roundToInt().toString(), false)
        val avg = row.avgRebounds ?: return Pair("—", false)
        return Pair((avg * row.games).roundToInt().toString(), true)
    }

    // endregion

    // region 球队薪资帽与税线

    const val NBA_CAP_2026_27: Long = 164_961_000L
    const val NBA_TAX_2026_27: Long = 200_428_000L

    fun salaryCapLinesForSeason(year: Int): Pair<Long, Long> = Pair(NBA_CAP_2026_27, NBA_TAX_2026_27)

    fun isOfficialCapSeason(year: Int): Boolean = year == 2027

    fun isOverTax(totalSalary: Long, year: Int): Boolean = totalSalary >= salaryCapLinesForSeason(year).second
    fun isOverCapLine(totalSalary: Long, year: Int): Boolean = totalSalary >= salaryCapLinesForSeason(year).first

    fun salaryCapStatusSummary(totalSalary: Long, year: Int): String {
        val (cap, tax) = salaryCapLinesForSeason(year)
        return when {
            totalSalary >= tax -> "已超奢侈税线 $${formatM(totalSalary - tax)}M，以上按已披露当季合同汇总。"
            totalSalary >= cap -> "超工资帽 $${formatM(totalSalary - cap)}M（未超奢侈税线），以上按已披露当季合同汇总。"
            else -> "低于工资帽 $${formatM(cap - totalSalary)}M（未超奢侈税线），以上按已披露当季合同汇总。"
        }
    }

    data class RosterSalaryEntry(
        val athleteId: String,
        val nameEn: String,
        val jersey: String,
        val positionAbbr: String,
        val salary: Long?,
    )

    fun parseRosterSalaryEntries(json: String, curYear: Int): List<RosterSalaryEntry> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val arr = root.optJSONArray("athletes") ?: return emptyList()
        val raw = ArrayList<RosterSalaryEntry>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id", "").trim()
            if (id.isEmpty()) continue
            val nameEn = o.optString("displayName", "").trim()
            val jerseyObj = o.opt("jersey")
            val jersey = when (jerseyObj) {
                null, JSONObject.NULL -> ""
                else -> jerseyObj.toString().trim()
            }
            val pos = o.optJSONObject("position")?.optString("abbreviation").orEmpty().trim()
            var salary: Long? = null
            val contracts = o.optJSONArray("contracts")
            if (contracts != null) {
                for (k in 0 until contracts.length()) {
                    val c = contracts.optJSONObject(k) ?: continue
                    val yr = c.optJSONObject("season")?.optInt("year", -1) ?: -1
                    if (yr != curYear) continue
                    val sObj = c.opt("salary")
                    val s = when (sObj) {
                        is Number -> sObj.toLong()
                        is String -> sObj.trim().toLongOrNull() ?: 0L
                        else -> 0L
                    }
                    if (s > 0L) {
                        salary = s
                        break
                    }
                }
            }
            raw.add(RosterSalaryEntry(id, nameEn, jersey, pos, salary))
        }
        return raw.distinctBy { it.athleteId }
    }

    data class TeamSalaryRow(
        val rowKey: String = "",
        val athleteId: String = "",
        val nameEn: String = "",
        val jersey: String = "",
        val positionAbbr: String = "",
        val salary: Long = 0L,
        val yearsCovered: Int = 0,
        val optionLabel: String = "",
        val fromSwish: Boolean = false,
    )

    private val TRAILING_JR_SUFFIX_RE = Regex("""(jr|ii|iii|iv)$""")

    private fun suffixlessPlayerKey(raw: String): String =
        PlayerNameDictionary.normalizePlayerKey(raw).replace(TRAILING_JR_SUFFIX_RE, "")

    fun buildTeamSalaryRowsFromSwish(asset: SwTeamAsset, roster: List<RosterSalaryEntry>): List<TeamSalaryRow> {
        val mainMap = roster.associateBy { PlayerNameDictionary.normalizePlayerKey(it.nameEn) }
        val subMap = HashMap<String, RosterSalaryEntry>()
        for ((k, list) in roster.groupBy { suffixlessPlayerKey(it.nameEn) }) {
            if (k.isNotEmpty() && list.map { it.athleteId }.distinct().size == 1) subMap[k] = list.first()
        }
        return asset.players.filter { it.salary > 0L }.sortedByDescending { it.salary }.map { p ->
            val norm = PlayerNameDictionary.normalizePlayerKey(p.firstLastEn)
            val matched = mainMap[norm] ?: subMap[suffixlessPlayerKey(p.firstLastEn)]
            TeamSalaryRow(
                rowKey = matched?.athleteId?.takeIf { a -> a.isNotBlank() } ?: p.id.ifBlank { norm },
                athleteId = matched?.athleteId.orEmpty(),
                nameEn = p.firstLastEn,
                jersey = matched?.jersey.orEmpty(),
                positionAbbr = p.positionAbbr.ifBlank { matched?.positionAbbr.orEmpty() },
                salary = p.salary,
                yearsCovered = p.yearsCovered,
                optionLabel = p.optionLabel,
                fromSwish = true,
            )
        }.distinctBy { it.rowKey }
    }

    fun buildFallbackSalaryRows(roster: List<RosterSalaryEntry>): List<TeamSalaryRow> =
        roster.filter { (it.salary ?: 0L) > 0L }.sortedByDescending { it.salary ?: 0L }.map { entry ->
            TeamSalaryRow(
                rowKey = entry.athleteId.ifBlank { PlayerNameDictionary.normalizePlayerKey(entry.nameEn) },
                athleteId = entry.athleteId,
                nameEn = entry.nameEn,
                jersey = entry.jersey,
                positionAbbr = entry.positionAbbr,
                salary = entry.salary ?: 0L,
                yearsCovered = 0,
                optionLabel = "",
                fromSwish = false,
            )
        }.distinctBy { it.rowKey }

    fun hardCapLabel(level: Int): String = when (level) {
        1 -> "第一土豪线硬帽"
        2 -> "第二土豪线硬帽"
        else -> "未触发硬帽"
    }

    fun apronRoomText(line: Long, payroll: Long): String =
        if (line - payroll >= 0L) "剩 $${formatM(line - payroll)}M" else "超 $${formatM(payroll - line)}M"

    // endregion

    // region 球员赛季基础/进阶、生涯最高/总数、历年生涯表

    data class HupuStatQuota(val name: String, val cnName: String, val quota: String, val rank: Int? = null)

    private fun parseQuotaListArray(arr: JSONArray?): List<HupuStatQuota> {
        if (arr == null) return emptyList()
        val out = ArrayList<HupuStatQuota>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val name = jsonScalarToPlainString(o.opt("name")).orEmpty()
            if (name.isBlank()) continue
            val cn = jsonScalarToPlainString(o.opt("cnName")).orEmpty()
            val quota = jsonScalarToPlainString(o.opt("quota")).orEmpty()
            val rawRank = o.opt("rank")
            val rank = if (rawRank == null || rawRank == JSONObject.NULL) null else rawRank.toString().trim().toIntOrNull()
            out.add(HupuStatQuota(name = name, cnName = cn, quota = quota, rank = rank))
        }
        return out
    }

    fun hasValidHupuQuota(list: List<HupuStatQuota>): Boolean =
        list.any { val q = it.quota.trim(); q.isNotEmpty() && q != "-" && q != "—" }

    fun parseHupuSeasonStageQuotas(json: String, regular: Boolean, advanced: Boolean): List<HupuStatQuota> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val dim = root.optJSONObject("result")
            ?.optJSONObject("dataDimensionMap")
            ?.optJSONObject(if (advanced) "advanced" else "basic") ?: return emptyList()
        val stageMap = dim.optJSONObject("competitionStagePackListMap") ?: return emptyList()
        return parseQuotaListArray(stageMap.optJSONArray(if (regular) "REGULAR" else "PLAYOFF"))
    }

    private fun parseHupuCareerPackQuotas(json: String, regular: Boolean, isMax: Boolean): List<HupuStatQuota> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val map = root.optJSONObject("result")
            ?.optJSONObject("dataDimensionMap")
            ?.optJSONObject(if (isMax) "max" else "basic")
            ?.optJSONObject("competitionStageTypePackListMap") ?: return emptyList()
        return parseQuotaListArray(map.optJSONArray(if (regular) "REGULAR" else "PLAYOFF"))
    }

    fun parseHupuCareerMax(json: String, regular: Boolean): List<HupuStatQuota> =
        parseHupuCareerPackQuotas(json, regular, isMax = true)

    fun parseHupuCareerTotal(json: String, regular: Boolean): List<HupuStatQuota> =
        parseHupuCareerPackQuotas(json, regular, isMax = false)

    fun formatThousands(raw: String): String {
        val s = raw.trim()
        if (s.isEmpty() || !s.all { it.isDigit() }) return raw
        val v = s.toLongOrNull() ?: return raw
        return String.format(Locale.US, "%,d", v)
    }

    fun parseHupuCareerRows(json: String, regular: Boolean): List<NbaPlayerCareerSeason> {
        val root = runCatching { JSONObject(json) }.getOrNull() ?: return emptyList()
        val avg = root.optJSONObject("result")
            ?.optJSONObject("competitionStageMap")
            ?.optJSONObject(if (regular) "REGULAR" else "PLAYOFF")
            ?.optJSONObject("statsClassifyMap")
            ?.optJSONObject("AVG") ?: return emptyList()
        val headersArr = avg.optJSONArray("tableHeaderFieldList") ?: return emptyList()
        val rowsArr = avg.optJSONArray("statsRowList") ?: return emptyList()

        val colIdx = HashMap<String, Int>()
        for (i in 0 until headersArr.length()) {
            val cn = headersArr.optJSONObject(i)?.optString("fieldCnName")?.trim().orEmpty()
            if (cn.isNotEmpty() && !colIdx.containsKey(cn)) colIdx[cn] = i
        }

        fun statsMapOf(ql: JSONArray): Map<String, String> {
            val out = LinkedHashMap<String, String>()
            listOf(
                Pair("avgPoints", "得分"),
                Pair("avgRebounds", "篮板"),
                Pair("avgAssists", "助攻"),
                Pair("fieldGoalPct", "投篮%"),
                Pair("gamesPlayed", "首发/出场"),
                Pair("threePointFieldGoalPct", "三分%"),
                Pair("freeThrowPct", "罚球%"),
            ).forEach { (key, col) ->
                val idx = colIdx[col] ?: return@forEach
                if (idx >= ql.length()) return@forEach
                var v = jsonScalarToPlainString(ql.opt(idx)).orEmpty().trim()
                if (key == "gamesPlayed" && v.contains('/')) v = v.substringAfterLast('/').trim()
                if (v.isNotEmpty() && v != "-") out[key] = v
            }
            return out
        }

        var careerRow: NbaPlayerCareerSeason? = null
        val seasonRows = ArrayList<NbaPlayerCareerSeason>()
        for (i in 0 until rowsArr.length()) {
            val ql = rowsArr.optJSONObject(i)?.optJSONArray("quotaList") ?: continue
            val seasonCol = colIdx["赛季"]
            val label = if (seasonCol != null && seasonCol < ql.length()) {
                jsonScalarToPlainString(ql.opt(seasonCol)).orEmpty().trim()
            } else ""
            val teamCol = colIdx["球队"]
            val team = if (teamCol != null && teamCol < ql.length()) {
                jsonScalarToPlainString(ql.opt(teamCol)).orEmpty().trim()
            } else ""
            if (label == "生涯") {
                careerRow = NbaPlayerCareerSeason(
                    seasonLabel = "生涯",
                    seasonYear = 0,
                    teamNameCn = team,
                    isTotal = true,
                    stats = statsMapOf(ql),
                    isCareer = true,
                )
            } else {
                val yy = label.substringBefore('-').trim().takeLast(2).toIntOrNull() ?: continue
                if (yy !in 0..99) continue
                val startYear = if (yy >= 50) 1900 + yy else 2000 + yy
                seasonRows.add(
                    NbaPlayerCareerSeason(
                        seasonLabel = label,
                        seasonYear = startYear + 1,
                        teamNameCn = team,
                        isTotal = false,
                        stats = statsMapOf(ql),
                        isCareer = false,
                    ),
                )
            }
        }
        return listOfNotNull(careerRow) + seasonRows.sortedByDescending { it.seasonYear }
    }

    // endregion
}
