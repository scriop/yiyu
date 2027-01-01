package com.yiyu.app

import com.yiyu.app.data.BoardCategory
import com.yiyu.app.data.NbaInjuryPlayerItem
import com.yiyu.app.data.NbaInjuryTeamGroup
import com.yiyu.app.data.filterAndSortInjuryGroups
import com.yiyu.app.data.parseInjuriesHub
import com.yiyu.app.data.summarizeInjuryCounts
import com.yiyu.app.data.sortZoneCategoriesNbaFirst
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InjuriesHubLogicTest {

    private fun sampleJson(): String {
        val atlAthlete1 = JSONObject()
            .put("displayName", "Trae Young")
            .put("firstName", "Trae").put("lastName", "Young")
            .put("position", JSONObject().put("abbreviation", "G"))
            .put("headshot", JSONObject().put("href", "https://a.espncdn.com/i/headshots/nba/players/full/99999.png"))
            .put("links", JSONArray().put(JSONObject().put("href", "https://www.espn.com/nba/player/_/id/12345/trae-young")))
            .put("team", JSONObject().put("id", "1").put("abbreviation", "ATL").put("displayName", "Atlanta Hawks")
                .put("logos", JSONArray().put(JSONObject().put("href", "https://a.espncdn.com/i/teamlogos/nba/500/atl.png"))))

        val atlInj1 = JSONObject()
            .put("status", "Out")
            .put("date", "2026-12-29T00:00Z")
            .put("athlete", atlAthlete1)
            .put("details", JSONObject().put("type", "Knee").put("detail", "Sprain").put("returnDate", "2027-01-05"))

        val atlAthlete2 = JSONObject()
            .put("displayName", "John Doe")
            .put("position", JSONObject().put("abbreviation", "F"))
            .put("headshot", JSONObject().put("href", "https://a.espncdn.com/i/headshots/nba/players/full/67890.png"))
            .put("links", JSONArray())
            .put("team", JSONObject().put("id", "1").put("abbreviation", "ATL"))

        val atlInj2 = JSONObject()
            .put("status", "Day-To-Day")
            .put("athlete", atlAthlete2)
            .put("details", JSONObject().put("type", "Achilles").put("returnDate", JSONObject.NULL))

        val bosTeam = JSONObject().put("id", "2").put("abbreviation", "BOS").put("displayName", "Boston Celtics")
        val bosInj1 = JSONObject()
            .put("status", "Questionable")
            .put("athlete", JSONObject().put("displayName", "Player Three").put("team", bosTeam))
            .put("details", JSONObject().put("type", "Not Injury Related"))
        val bosInj2 = JSONObject()
            .put("status", "Probable")
            .put("athlete", JSONObject().put("displayName", "Player Four").put("team", bosTeam))
            .put("details", JSONObject())
        val bosInj3 = JSONObject()
            .put("status", "Injured Reserve")
            .put("athlete", JSONObject().put("displayName", "Player Five").put("team", bosTeam))

        val arr = JSONArray()
            .put(JSONObject().put("id", "1").put("displayName", "Atlanta Hawks")
                .put("injuries", JSONArray().put(atlInj1).put(atlInj2)))
            .put(JSONObject().put("id", "2").put("displayName", "Boston Celtics")
                .put("injuries", JSONArray().put(bosInj1).put(bosInj2).put(bosInj3)))
            .put(JSONObject().put("id", "5").put("displayName", "Cleveland Cavaliers")
                .put("injuries", JSONArray()))

        return JSONObject().put("injuries", arr).toString()
    }

    private val testCn: (String) -> String? = { en ->
        if (en == "Trae Young") "特雷·杨" else null
    }

    @Test
    fun parseInjuriesMapsStatusesPartsIdsAndSkipsEmptyGroups() {
        val groups = parseInjuriesHub(sampleJson(), testCn)
        assertEquals(2, groups.size)

        val atl = groups[0]
        assertEquals("nba:ATL", atl.teamKey)
        assertEquals("1", atl.espnTeamId)
        assertEquals("老鹰", atl.teamNameCn)
        assertEquals("https://a.espncdn.com/i/teamlogos/nba/500/atl.png", atl.logoUrl)
        assertEquals(2, atl.players.size)

        val p1 = atl.players[0]
        assertEquals("12345", p1.athleteId)
        assertEquals("Trae Young", p1.nameEn)
        assertEquals("特雷·杨", p1.nameCn)
        assertEquals("G", p1.posAbbr)
        assertEquals("out", p1.groupKey)
        assertEquals("缺阵", p1.statusLabel)
        assertEquals("膝部 · 预计 1月5日", p1.detailLine)

        val p2 = atl.players[1]
        assertEquals("67890", p2.athleteId)
        assertEquals("John Doe", p2.nameCn)
        assertEquals("watch", p2.groupKey)
        assertEquals("每日观察", p2.statusLabel)
        assertEquals("跟腱", p2.detailLine)
        assertFalse(p2.detailLine.contains("预计"))

        val bos = groups[1]
        assertEquals("nba:BOS", bos.teamKey)
        assertEquals("凯尔特人", bos.teamNameCn)
        assertEquals(3, bos.players.size)
        assertEquals(listOf("watch", "watch", "watch"), bos.players.map { it.groupKey })
        assertEquals(listOf("出战成疑", "大概率出战", "伤病名单"), bos.players.map { it.statusLabel })
        assertEquals("非伤病原因", bos.players[0].detailLine)
        assertEquals("伤情未披露", bos.players[1].detailLine)

        val allPlayers = groups.flatMap { it.players }
        assertTrue(allPlayers.all { it.groupKey == "out" || it.groupKey == "watch" })
        val (all, out, watch) = summarizeInjuryCounts(groups)
        assertEquals(5, all)
        assertEquals(1, out)
        assertEquals(4, watch)
        assertEquals(all, out + watch)
    }

    @Test
    fun filterAndSortInjuryGroupsHandlesStatusFollowAndOrder() {
        val groups = parseInjuriesHub(sampleJson(), testCn)

        val (allG, allN) = filterAndSortInjuryGroups(groups, 0, false, setOf("nba:BOS"))
        assertEquals(listOf("nba:BOS", "nba:ATL"), allG.map { it.teamKey })
        assertEquals(5, allN)

        val (outG, outN) = filterAndSortInjuryGroups(groups, 1, false, emptySet())
        assertEquals(1, outN)
        assertEquals(1, outG.size)
        assertEquals("nba:ATL", outG[0].teamKey)
        assertTrue(outG[0].players.all { it.groupKey == "out" })

        val (watchG, watchN) = filterAndSortInjuryGroups(groups, 2, false, emptySet())
        assertEquals(4, watchN)
        assertEquals(2, watchG.size)
        assertTrue(watchG.flatMap { it.players }.all { it.groupKey == "watch" })

        val (followG, followN) = filterAndSortInjuryGroups(groups, 0, true, setOf("nba:BOS"))
        assertEquals(listOf("nba:BOS"), followG.map { it.teamKey })
        assertEquals(3, followN)
        assertEquals(0, filterAndSortInjuryGroups(groups, 1, true, setOf("nba:BOS")).second)
        assertTrue(filterAndSortInjuryGroups(groups, 0, true, emptySet()).first.isEmpty())

        fun mkGroup(key: String) = NbaInjuryTeamGroup(
            teamKey = key, espnTeamId = "1", teamNameCn = key, logoUrl = "",
            players = listOf(
                NbaInjuryPlayerItem("1", "En", "中", "G", "", "缺阵", "out", "膝部"),
                NbaInjuryPlayerItem("2", "En2", "中2", "F", "", "每日观察", "watch", "背部"),
            ),
        )
        val custom = listOf(mkGroup("nba:CLE"), mkGroup("nba:ATL"), mkGroup("nba:BOS"))
        val sorted = filterAndSortInjuryGroups(custom, 0, false, setOf("nba:BOS")).first
        assertEquals(listOf("nba:BOS", "nba:CLE", "nba:ATL"), sorted.map { it.teamKey })
    }

    @Test
    fun sortZoneCategoriesNbaFirstStableAndIdempotent() {
        val c1 = BoardCategory("国际篮球", emptyList())
        val nba = BoardCategory("NBA", emptyList())
        val cba = BoardCategory("CBA", emptyList())
        val input = listOf(c1, nba, cba)
        val sorted = sortZoneCategoriesNbaFirst(input)
        assertEquals(listOf("NBA", "国际篮球", "CBA"), sorted.map { it.name })
        assertEquals(sorted, sortZoneCategoriesNbaFirst(sorted))

        val padded = sortZoneCategoriesNbaFirst(listOf(cba, BoardCategory(" NBA ", emptyList()), c1))
        assertEquals(" NBA ", padded.first().name)
        assertEquals(listOf("CBA", "国际篮球"), padded.drop(1).map { it.name })
    }

    @Test
    fun sourceGuardsForRoutesRepositoryAndPureFiles() {
        val base = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }
        val rootSrc = File(base, "com/yiyu/app/AppRoot.kt").readText(Charsets.UTF_8)
        assertTrue(rootSrc.contains("entry<InjuriesHubRoute> {"))
        val start = rootSrc.indexOf("entry<InjuriesHubRoute> {")
        val next = rootSrc.indexOf("entry<", start + 10)
        val block = rootSrc.substring(start, if (next > start) next else rootSrc.length)
        assertFalse(block.contains("detailExpansion"))
        assertEquals(
            16,
            rootSrc.split("transition = if (reduceMotion) NavTransitions.None else detailExpansion").size - 1,
        )

        val repo = File(base, "com/yiyu/app/data/AppRepository.kt").readText(Charsets.UTF_8)
        assertTrue(repo.contains("suspend fun loadNbaInjuriesHub"))
        assertTrue(repo.contains("https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/injuries"))
        assertTrue(repo.indexOf("suspend fun loadShamsShortstops") < repo.indexOf("suspend fun loadNbaInjuriesHub"))
        assertTrue(repo.indexOf("suspend fun loadNbaInjuriesHub") < repo.indexOf("suspend fun translateTradeText"))
        assertTrue(repo.contains("transactions?limit=100"))
        assertTrue(repo.contains(".addQueryParameter(\"limit\", \"30\")"))

        val logic = File(base, "com/yiyu/app/data/InjuriesHubLogic.kt").readText(Charsets.UTF_8)
        assertFalse(logic.contains("java.time"))
        assertFalse(logic.lineSequence().any { it.trim().startsWith("import android") })
        assertFalse(logic.contains("mymemory"))

        val banned = listOf("评" + "分", "打" + "分", "赔" + "率", "盘" + "口", "Money" + "line", "material" + "3", "Material" + "Theme", "recycle" + "(")
        for (rel in listOf(
            "com/yiyu/app/data/InjuriesHubLogic.kt",
            "com/yiyu/app/ui/state/InjuriesHubViewModel.kt",
            "com/yiyu/app/ui/screens/InjuriesHubScreen.kt",
        )) {
            val s = File(base, rel).readText(Charsets.UTF_8)
            for (b in banned) assertFalse("$b in $rel", s.contains(b))
        }
    }

    @Test
    fun nbaZoneEntriesAndPlayerCompareIconAlignmentGuards() {
        val base = listOf(File("app/src/main/java"), File("src/main/java")).first { it.isDirectory }
        val zone = File(base, "com/yiyu/app/ui/screens/ZoneScreen.kt").readText(Charsets.UTF_8)
        val zStart = zone.indexOf("if (cat.name == \"NBA\" && state.query.isBlank())")
        val zEnd = zone.indexOf("shownTopics.forEachIndexed", zStart)
        assertTrue(zStart >= 0 && zEnd > zStart)
        val zBlock = zone.substring(zStart, zEnd)
        assertTrue(zBlock.contains("onOpenTradeHub"))
        assertTrue(zBlock.contains("onOpenInjuriesHub"))
        assertTrue(zBlock.contains("size(36.dp)"))
        assertTrue(zBlock.contains(".padding(horizontal = 16.dp, vertical = 9.dp)"))
        assertTrue(zBlock.contains("HairlineSeparator(startInset = 68.dp)"))
        assertFalse(zBlock.contains("padding(horizontal = 12.dp, vertical = 11.dp)"))
        assertFalse(zBlock.contains("size(38.dp)"))
        assertFalse(zBlock.contains("spacedBy(8.dp)"))

        val pd = File(base, "com/yiyu/app/ui/screens/PlayerDetailScreen.kt").readText(Charsets.UTF_8)
        val cStart = pd.indexOf("item(key = \"pd_player_compare_entry\")")
        val cEnd = pd.indexOf("item(key = \"pd_data_basic\")", cStart)
        assertTrue(cStart >= 0 && cEnd > cStart)
        val cBlock = pd.substring(cStart, cEnd)
        assertTrue(cBlock.contains("BasicText(\"VS\""))
        assertFalse(cBlock.contains("AppIcons.Swap"))
        assertTrue(pd.indexOf("item(key = \"pd_data_filter\")") < cStart && cStart < cEnd)
    }
}
