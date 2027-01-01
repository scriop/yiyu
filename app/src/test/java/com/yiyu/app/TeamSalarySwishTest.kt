package com.yiyu.app

import com.yiyu.app.data.PlayerTeamExtraLogic
import com.yiyu.app.data.SalarySwishParser
import com.yiyu.app.data.SwPlayer
import com.yiyu.app.data.SwTeamAsset
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamSalarySwishTest {
    private fun readMain(rel: String): String {
        val candidates = listOf(
            File("app/src/main/java/$rel"),
            File("src/main/java/$rel"),
            File("../app/src/main/java/$rel"),
        )
        return candidates.first { it.exists() }.readText(Charsets.UTF_8)
    }

    private fun nowFixed(): Long = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse("2027-01-01")!!.time

    private fun baseHtml(rowsHtml: String): String = """
        <table><thead><tr>
        <th>Standard Roster (2 - $30,000,000)</th><th>Status</th><th>Acquired</th><th>Age</th><th>Pos</th><th>Terms</th><th>2026-27</th><th>2027-28</th><th>2028-29</th><th>2029-30</th>
        </tr></thead><tbody>$rowsHtml</tbody></table>
        <div>HARD CAPPED : No</div>
        <table><tbody><tr><td>ROSTER CAP HIT</td><td>$30,000,000</td></tr></tbody></table>
    """.trimIndent()

    @Test
    fun playerOptionYearsPositionAndOldJsonDefaults() {
        val html = """
            <tr><td>Tatum, Jayson</td><td>Roster</td><td>Draft</td><td>28</td><td>SF</td><td>Max</td><td>${'$'}20,000,000</td><td>P ${'$'}12,345,678</td><td>-</td><td>${'$'}5,000,000</td></tr>
            <tr><td>Doe, John</td><td>Roster</td><td>Trade</td><td>25</td><td>PG</td><td>Std</td><td>${'$'}9,000,000</td><td>T ${'$'}10,000,000</td><td>UFA</td><td>${'$'}99,000,000</td></tr>
        """.trimIndent()
        val a = SalarySwishParser.parse(baseHtml(html), "2", "celtics", nowFixed())
        assertTrue(a != null)
        val tatum = a!!.players.first { it.firstLastEn == "Jayson Tatum" }
        assertEquals(2, tatum.yearsCovered)
        assertEquals("球员选项", tatum.optionLabel)
        assertEquals("SF", tatum.positionAbbr)
        val john = a.players.first { it.firstLastEn == "John Doe" }
        assertEquals(2, john.yearsCovered)
        assertEquals("球队选项", john.optionLabel)
        assertEquals("PG", john.positionAbbr)

        val legacyJson = """{"id":"sw_celtics_old","firstLastEn":"Old Player","salary":12345678,"originSlug":"celtics"}"""
        val legacy = Json { ignoreUnknownKeys = true }.decodeFromString(SwPlayer.serializer(), legacyJson)
        assertEquals(0, legacy.yearsCovered)
        assertEquals("", legacy.optionLabel)
        assertEquals("", legacy.positionAbbr)
        assertEquals("球员选项", SwPlayer(optionLabel = "球员选项").optionLabel)
    }

    @Test
    fun mapSwishRowsToRosterIdsAndFallbackRows() {
        val asset = SwTeamAsset(
            espnTeamId = "13",
            players = listOf(
                SwPlayer(id = "sw_lal_unknown", firstLastEn = "Unknown Rookie", salary = 20_000_000L, yearsCovered = 2, positionAbbr = "SG"),
                SwPlayer(id = "sw_lal_luka", firstLastEn = "Luka Dončić", salary = 50_000_000L, yearsCovered = 3, optionLabel = "球员选项"),
            ),
        )
        val roster = listOf(
            PlayerTeamExtraLogic.RosterSalaryEntry("id_dj", "Derrick Jones Jr", "5", "SF", 3_000_000L),
            PlayerTeamExtraLogic.RosterSalaryEntry("id_luka", "Luka Dončić", "77", "PG", 40_000_000L),
            PlayerTeamExtraLogic.RosterSalaryEntry("id_unk_roster", "Someone Else", "9", "C", null),
        )
        val rows = PlayerTeamExtraLogic.buildTeamSalaryRowsFromSwish(asset, roster)
        assertEquals(2, rows.size)
        assertEquals(50_000_000L, rows[0].salary)
        assertEquals("id_luka", rows[0].athleteId)
        assertEquals("id_luka", rows[0].rowKey)
        assertEquals("77", rows[0].jersey)
        assertEquals("球员选项", rows[0].optionLabel)
        assertTrue(rows[0].fromSwish)
        assertEquals(20_000_000L, rows[1].salary)
        assertEquals("", rows[1].athleteId)
        assertEquals("sw_lal_unknown", rows[1].rowKey)
        assertEquals("SG", rows[1].positionAbbr)

        val jrRoster = listOf(PlayerTeamExtraLogic.RosterSalaryEntry("id_dj", "Derrick Jones Jr", "5", "SF", null))
        val jrAsset = SwTeamAsset(players = listOf(SwPlayer(id = "sw_dj", firstLastEn = "Derrick Jones", salary = 8_000_000L)))
        assertEquals("id_dj", PlayerTeamExtraLogic.buildTeamSalaryRowsFromSwish(jrAsset, jrRoster).single().athleteId)

        val ambRoster = listOf(
            PlayerTeamExtraLogic.RosterSalaryEntry("id_a", "Test Guy", "1", "G", null),
            PlayerTeamExtraLogic.RosterSalaryEntry("id_b", "Test Guy Jr", "2", "G", null),
        )
        val ambAsset = SwTeamAsset(players = listOf(SwPlayer(id = "sw_tg2", firstLastEn = "Test Guy II", salary = 4_000_000L)))
        assertEquals("", PlayerTeamExtraLogic.buildTeamSalaryRowsFromSwish(ambAsset, ambRoster).single().athleteId)

        val fb = PlayerTeamExtraLogic.buildFallbackSalaryRows(roster)
        assertEquals(listOf("id_luka", "id_dj"), fb.map { it.athleteId })
        assertFalse(fb[0].fromSwish)
        assertEquals(0, fb[0].yearsCovered)
    }

    @Test
    fun hardCapAndApronTextLabels() {
        assertEquals("未触发硬帽", PlayerTeamExtraLogic.hardCapLabel(0))
        assertEquals("第一土豪线硬帽", PlayerTeamExtraLogic.hardCapLabel(1))
        assertEquals("第二土豪线硬帽", PlayerTeamExtraLogic.hardCapLabel(2))
        assertEquals("剩 $10.00M", PlayerTeamExtraLogic.apronRoomText(200_000_000L, 190_000_000L))
        assertEquals("超 $5.50M", PlayerTeamExtraLogic.apronRoomText(190_000_000L, 195_500_000L))
        assertEquals("剩 $0.00M", PlayerTeamExtraLogic.apronRoomText(200_000_000L, 200_000_000L))
    }

    @Test
    fun salaryTabSourceAndComplianceGuards() {
        val vmSrc = readMain("com/yiyu/app/ui/state/PlayerTeamDetailViewModels.kt")
        val startIdx = vmSrc.indexOf("fun ensureTeamSalaryLoaded")
        val endIdx = vmSrc.indexOf("private fun jobDone()", startIdx)
        assertTrue(startIdx > 0 && endIdx > startIdx)
        val body = vmSrc.substring(startIdx, endIdx)
        assertFalse(body.contains("loadHupuPlayerContracts"))
        assertFalse(body.contains("loadContractYearsRemaining"))
        assertTrue(body.contains("fetchSalarySwishTeamAsset") && body.contains("peekSalarySwishTeamAsset"))

        val tabs = readMain("com/yiyu/app/ui/screens/TeamExtraTabs.kt")
        assertFalse(tabs.contains("虎扑补充") && tabs.contains("TeamSalaryPlayersCard"))
        val playerCardSlice = tabs.substring(tabs.indexOf("private fun TeamSalaryPlayersCard"))
        assertFalse(playerCardSlice.contains("虎扑补充"))
        assertFalse(playerCardSlice.contains("tsHupuSalaryIds"))
        assertFalse(playerCardSlice.contains("tsYearsRemaining"))
        val ovStart = tabs.indexOf("private fun TeamSalaryOverviewCard")
        val ovEnd = tabs.indexOf("private fun TeamSalaryPlayersCard", ovStart)
        val ovBody = tabs.substring(ovStart, ovEnd)
        assertFalse(ovBody.contains("工资帽 164.96M"))
        assertFalse(ovBody.contains("奢侈税线 200.43M"))

        val parserSrc = readMain("com/yiyu/app/data/SalarySwishParser.kt")
        assertFalse(parserSrc.contains("import org.json"))
        assertFalse(parserSrc.contains("import android."))
        for (w in listOf("Money" + "line", "material" + "3", "Material" + "Theme", "rec" + "ycle(")) {
            assertFalse(parserSrc.contains(w) || tabs.contains(w) || body.contains(w))
        }
    }
}
