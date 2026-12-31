package com.yiyu.app

import com.yiyu.app.data.NbaTeamHistoryFacts
import com.yiyu.app.data.TeamHistoryLiveLogic
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TeamHistoryLiveLogicTest {
    @Test
    fun memberIdsCoverAllThirtyTeamsUniquely() {
        val ids = (1..30).map { it.toString() }
        val mids = ids.map { TeamHistoryLiveLogic.memberIdForEspnTeam(it) }
        assertTrue(mids.all { !it.isNullOrBlank() })
        assertEquals(30, mids.toSet().size)
        assertEquals("1901000000501323", TeamHistoryLiveLogic.memberIdForEspnTeam("13"))
        assertNull(TeamHistoryLiveLogic.memberIdForEspnTeam("999"))
    }

    @Test
    fun shortPlayerNameRulesWork() {
        assertEquals("奥尼尔", TeamHistoryLiveLogic.shortPlayerName("沙奎尔-奥尼尔"))
        assertEquals("贾巴尔", TeamHistoryLiveLogic.shortPlayerName("卡里姆-阿卜杜尔-贾巴尔"))
        assertEquals("魔术师", TeamHistoryLiveLogic.shortPlayerName("魔术师约翰逊"))
        assertEquals("威少", TeamHistoryLiveLogic.shortPlayerName("威斯布鲁克"))
        assertEquals("布莱恩特", TeamHistoryLiveLogic.shortPlayerName("科比-布莱恩特"))
        assertEquals("字母哥", TeamHistoryLiveLogic.shortPlayerName("阿德托昆博"))
        assertEquals("科比", TeamHistoryLiveLogic.shortPlayerName(" 科比 "))
        assertEquals("", TeamHistoryLiveLogic.shortPlayerName("   "))
    }

    private fun sampleHeritage(): TeamHistoryLiveLogic.HupuTeamHeritage {
        val json = """
            {
              "props": {
                "pageProps": {
                  "teamRecords": {
                    "success": true,
                    "regular": [
                      {"itemName":"pts","playerName":"科比","value":"33643"},
                      {"itemName":"reb","playerName":"贝勒","value":"11463"},
                      {"itemName":"ast","playerName":"魔术师约翰逊","value":"10141"},
                      {"itemName":"stl","playerName":"科比","value":"1944"},
                      {"itemName":"blk","playerName":"贾巴尔","value":"2694"},
                      {"itemName":"tpm","playerName":"科比","value":"1827"},
                      {"itemName":"tpa","playerName":"科比","value":"5546"},
                      {"itemName":"","playerName":"空键","value":"10"},
                      {"itemName":"pts","playerName":"无值","value":""}
                    ],
                    "playoff": [
                      {"itemName":"pts","playerName":"科比","value":"5640"},
                      {"itemName":"reb","playerName":"张伯伦","value":"1783"},
                      {"itemName":"ast","playerName":"魔术师约翰逊","value":"2346"},
                      {"itemName":"stl","playerName":"魔术师约翰逊","value":"358"},
                      {"itemName":"blk","playerName":"贾巴尔","value":"437"},
                      {"itemName":"tpm","playerName":"科比","value":"292"}
                    ]
                  },
                  "teamHonor": [
                    {"teamAwardType":"NBA_CHAMPIONSHIP","seasonList":["2019-2020","2009-2010","2019-2020"]},
                    {"teamAwardType":"NBA_DIVISIONCHAMPION","seasonList":["2020-2021"]},
                    {"teamAwardType":"NBA_RANCECHAMPION","seasonList":["2020-2021"]},
                    {"teamAwardType":"NBA_ISI_TEAM_CHAMPION","seasonList":["2023-2024"]}
                  ],
                  "playerRetired": [
                    {"shirt_number":"8","player_name":"科比-布莱恩特","retiredtime":"2017"},
                    {"shirt_number":"24","player_name":"科比-布莱恩特","retiredtime":"2017"},
                    {"shirt_number":16,"player_name":"保罗-加索尔","retiredtime":2023},
                    {"shirt_number":"00","player_name":"测试-零号","retiredtime":null},
                    {"shirt_number":"8","player_name":"科比-布莱恩特","retiredtime":"2017"},
                    {"shirt_number":"120","player_name":"超号","retiredtime":"2010"},
                    {"shirt_number":"5","player_name":"","retiredtime":"2010"}
                  ],
                  "officalRetired": [
                    {"shirt_number":"99","player_name":"解说-员","retiredtime":"2010"}
                  ]
                }
              }
            }
        """.trimIndent()
        return TeamHistoryLiveLogic.parseFromNextData(JSONObject(json))!!
    }

    @Test
    fun kingMetricsHonorAndJerseyParsingWork() {
        val h = sampleHeritage()
        assertEquals(2, h.championships.size)
        assertEquals(listOf(2020, 2010), h.championships)
        assertEquals(listOf(2023), h.cupYears)

        val reg = TeamHistoryLiveLogic.regularKingMetrics(h)
        assertEquals(6, reg.size)
        assertEquals(listOf("得分王", "篮板王", "助攻王", "抢断王", "盖帽王", "三分王"), reg.map { it.first })
        assertEquals(Triple("得分王", "科比", "33,643 分"), reg[0])
        assertEquals("11,463 个", reg[1].third)
        assertEquals("10,141 次", reg[2].third)
        assertEquals("1,827 个", reg[5].third)

        val post = TeamHistoryLiveLogic.playoffKingMetrics(h)
        assertEquals(6, post.size)
        assertEquals("5,640 分", post[0].third)
        assertEquals("292 个", post[5].third)

        val noStl = h.copy(regularKings = h.regularKings.filter { it.itemName != "stl" }.map { if (it.itemName == "blk") it.copy(value = "bad") else it })
        val reg2 = TeamHistoryLiveLogic.regularKingMetrics(noStl)
        assertEquals(6, reg2.size)
        assertEquals("—", reg2[3].second)
        assertEquals("贾巴尔", reg2[4].second)
        assertEquals("—", reg2[4].third)

        assertEquals(4, h.retiredJerseys.size)
        assertTrue(h.retiredJerseys.contains(NbaTeamHistoryFacts.RetiredJersey(8, "布莱恩特", 2017)))
        assertTrue(h.retiredJerseys.contains(NbaTeamHistoryFacts.RetiredJersey(24, "布莱恩特", 2017)))
        assertTrue(h.retiredJerseys.contains(NbaTeamHistoryFacts.RetiredJersey(16, "加索尔", 2023)))
        assertTrue(h.retiredJerseys.contains(NbaTeamHistoryFacts.RetiredJersey(0, "零号", 0)))
        assertFalse(h.retiredJerseys.any { it.number == 99 })
    }

    @Test
    fun badOrEmptyPayloadReturnsNull() {
        assertNull(TeamHistoryLiveLogic.parseFromNextData(null))
        assertNull(TeamHistoryLiveLogic.parseFromNextData(JSONObject("""{"props":{"pageProps":{}}}""")))
        assertNull(TeamHistoryLiveLogic.parseFromNextData(JSONObject("""{"foo":1}""")))
        assertNull(
            TeamHistoryLiveLogic.parseFromNextData(
                JSONObject("""{"props":{"pageProps":{"teamRecords":{"success":false,"regular":[],"playoff":[]},"teamHonor":[],"playerRetired":[],"officalRetired":[{"shirt_number":"99","player_name":"解说","retiredtime":"2010"}]}}}"""),
            ),
        )
    }

    @Test
    fun mergeHeritageFactRulesWork() {
        val live = sampleHeritage()

        val lakersBase = NbaTeamHistoryFacts.factFor("13")
        val lakersMerged = TeamHistoryLiveLogic.mergeHeritageFact(lakersBase, live, "13")
        assertEquals(lakersBase.retiredJerseys, lakersMerged.retiredJerseys)
        assertEquals(14, lakersMerged.retiredJerseys.size)
        assertTrue(lakersMerged.retiredJerseys.any { it.number == 21 && it.year == 2025 })
        assertEquals((lakersBase.championships + listOf(2020, 2010)).distinct().sortedDescending(), lakersMerged.championships)

        val thunderBase = NbaTeamHistoryFacts.factFor("25")
        assertEquals(listOf(2025), thunderBase.championships)
        assertEquals(1, thunderBase.retiredJerseys.size)
        val thunderMerged = TeamHistoryLiveLogic.mergeHeritageFact(thunderBase, live.copy(retiredJerseys = live.retiredJerseys + NbaTeamHistoryFacts.RetiredJersey(1, "西雅图旧将", 1970)), "25")
        assertEquals(thunderBase.retiredJerseys, thunderMerged.retiredJerseys)
        assertEquals(listOf(2025, 2020, 2010), thunderMerged.championships)
        assertEquals(listOf(2023), thunderMerged.cupYears)
        assertEquals(listOf(2025), TeamHistoryLiveLogic.mergeHeritageFact(thunderBase, live.copy(championships = listOf(2025)), "25").championships)

        val sunsBase = NbaTeamHistoryFacts.factFor("21")
        assertTrue(TeamHistoryLiveLogic.mergeHeritageFact(sunsBase, null, "21") === sunsBase)
        val sunsLiveNonEmpty = live.copy(retiredJerseys = listOf(NbaTeamHistoryFacts.RetiredJersey(13, "纳什", 2015)))
        assertEquals(sunsLiveNonEmpty.retiredJerseys, TeamHistoryLiveLogic.mergeHeritageFact(sunsBase, sunsLiveNonEmpty, "21").retiredJerseys)
        val sunsLiveEmptyRj = sunsLiveNonEmpty.copy(retiredJerseys = emptyList())
        val sunsKeepLocalRj = TeamHistoryLiveLogic.mergeHeritageFact(sunsBase, sunsLiveEmptyRj, "21")
        assertEquals(sunsBase.retiredJerseys, sunsKeepLocalRj.retiredJerseys)
        assertTrue(sunsKeepLocalRj.championships.contains(2020))

        val knicksBase = NbaTeamHistoryFacts.factFor("18")
        val knicksMerged = TeamHistoryLiveLogic.mergeHeritageFact(knicksBase, live.copy(championships = listOf(1973, 1999, 2026), cupYears = listOf(2024)), "18")
        assertEquals(listOf(2026, 1999, 1973, 1970), knicksMerged.championships)
        assertEquals(listOf(2025, 2024), knicksMerged.cupYears)

        assertEquals(listOf(2026), NbaTeamHistoryFacts.factFor("2").cupYears)
        assertEquals(listOf(2025), NbaTeamHistoryFacts.factFor("25").championships)
    }

    @Test
    fun pureJvmSourceGuard() {
        val base = java.io.File("src/main/java").takeIf { it.isDirectory } ?: java.io.File("app/src/main/java")
        val src = java.io.File(base, "com/yiyu/app/data/TeamHistoryLiveLogic.kt").readText(Charsets.UTF_8)
        assertFalse(src.contains("import android."))
        assertFalse(src.contains("import androidx."))
        assertFalse(src.contains("java.time"))
    }
}
