package com.yiyu.app

import com.yiyu.app.data.LeagueStandingRow
import com.yiyu.app.data.NBA_STANDING_COLUMNS
import com.yiyu.app.data.NBA_STANDING_COLUMNS_EXTENDED
import com.yiyu.app.data.NbaStandingsDetailLogic
import com.yiyu.app.data.PlayerAvatarLogic
import com.yiyu.app.data.nbaStandingExtendedColumnValues
import com.yiyu.app.data.parser.EspnParser
import java.io.File
import java.util.Locale
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NbaStandingsAndAvatarTest {

    private fun readMain(rel: String): String {
        val base = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        return File(base, rel).readText(Charsets.UTF_8)
    }

    private fun readRes(rel: String): File {
        val candidates = listOf(File("src/main", rel), File("app/src/main", rel))
        return candidates.first { it.isFile }
    }

    @Test
    fun playerAvatarResolveCoversFallbackAndHttpsNormalization() {
        val expectedDiop = "https://a.espncdn.com/i/headshots/nba/players/full/4997530.png"
        assertEquals(expectedDiop, PlayerAvatarLogic.resolve(null, "4997530"))
        assertEquals(expectedDiop, PlayerAvatarLogic.resolve("", "4997530"))
        assertEquals(expectedDiop, PlayerAvatarLogic.resolve("   ", " 4997530 "))
        assertEquals(expectedDiop, PlayerAvatarLogic.resolve("null", "4997530"))
        assertEquals(expectedDiop, PlayerAvatarLogic.resolve("NULL", "4997530"))
        assertEquals(expectedDiop, PlayerAvatarLogic.resolve("https://a.espncdn.com/null.png", "4997530"))

        assertEquals(
            "https://a.espncdn.com/i/headshots/nba/players/full/3036.png",
            PlayerAvatarLogic.resolve("http://a.espncdn.com/i/headshots/nba/players/full/3036.png", "3036"),
        )
        assertEquals(
            "https://example.com/avatar.png",
            PlayerAvatarLogic.resolve("  https://example.com/avatar.png  ", "10"),
        )

        assertNull(PlayerAvatarLogic.resolve(null, "abc"))
        assertNull(PlayerAvatarLogic.resolve("", ""))
        assertNull(PlayerAvatarLogic.resolve(null, null))
        assertNull(PlayerAvatarLogic.resolve("null", "-1"))
    }

    @Test
    fun espnParserRosterAndProfileApplyAvatarResolve() {
        val rosterJson = """
            {"athletes":[
              {"id":"4997530","displayName":"Khalifa Diop","abbreviation":"CLE"},
              {"id":"3036","displayName":"Sample Player","headshot":{"href":"http://a.espncdn.com/i/headshots/nba/players/full/3036.png"}}
            ]}
        """.trimIndent()
        val roster = EspnParser.parseNbaTeamRoster(rosterJson)
        assertEquals(2, roster.size)
        assertEquals("https://a.espncdn.com/i/headshots/nba/players/full/4997530.png", roster[0].headshotUrl)
        assertEquals("https://a.espncdn.com/i/headshots/nba/players/full/3036.png", roster[1].headshotUrl)

        val profileJson = """
            {"athlete":{"id":"4997530","displayName":"Khalifa Diop","headshot":{"href":"http://a.espncdn.com/x.png"}}}
        """.trimIndent()
        val profile = EspnParser.parseNbaPlayerProfile(profileJson)
        assertNotNull(profile)
        assertEquals("https://a.espncdn.com/x.png", profile!!.headshotUrl)
    }

    private fun stat(name: String, display: String, value: Double? = null, abbr: String? = null): String {
        val sb = StringBuilder("{\"name\":\"$name\",\"displayValue\":\"$display\"")
        if (value != null) sb.append(",\"value\":$value")
        if (abbr != null) sb.append(",\"abbreviation\":\"$abbr\"")
        return sb.append("}").toString()
    }

    private fun entry(
        id: String,
        name: String,
        abbr: String,
        w: Int,
        l: Int,
        winPct: Double,
        logoHttp: Boolean = true,
        divByAbbrOnly: Boolean = false,
    ): String {
        val logos = if (logoHttp) {
            "\"logos\":[{\"href\":\"http://a.espncdn.com/i/teamlogos/basketball/500/${abbr.lowercase()}.png\"}],"
        } else {
            ""
        }
        val divStat = if (divByAbbrOnly) {
            stat("divisionRecordRaw", "3-1", abbr = "DIV")
        } else {
            stat("vs. Div.", "3-1")
        }
        val confStat = if (divByAbbrOnly) {
            stat("confRaw", "12-4", abbr = "CONF")
        } else {
            stat("vs. Conf.", "12-4")
        }
        return """
            {
              "team":{"id":"$id","displayName":"$name","shortDisplayName":"$name","abbreviation":"$abbr","location":"$name","name":"$name",$logos "color":"000000"},
              "gamesBehind":"99.5",
              "playoffSeed":{"value":99},
              "stats":[
                ${stat("wins", w.toString(), w.toDouble())},
                ${stat("losses", l.toString(), l.toDouble())},
                ${stat("winPercent", String.format(Locale.US, "%.3f", winPct), winPct)},
                ${stat("gamesBehind", "99.5", 99.5)},
                ${stat("playoffSeed", "99", 99.0)},
                ${stat("Home", "15-2")},
                ${stat("Road", "10-6")},
                ${divStat},
                ${confStat},
                ${stat("avgPointsFor", "118.4", 118.4)},
                ${stat("avgPointsAgainst", "110.2", 110.2)},
                ${stat("pointDifferential", "+271", 271.0)},
                ${stat("streak", "W3")},
                ${stat("Last Ten Games", "8-2")}
              ]
            }
        """.trimIndent()
    }

    private fun level3SampleJson(): String {
        val atlanticScrambled = listOf(
            entry("1610612761", "Toronto Raptors", "TOR", 10, 23, 10.0 / 33.0),
            entry("1610612751", "Brooklyn Nets", "BKN", 15, 18, 15.0 / 33.0),
            entry("1610612755", "Philadelphia 76ers", "PHI", 20, 13, 20.0 / 33.0, divByAbbrOnly = true),
            entry("1610612752", "New York Knicks", "NYK", 25, 8, 0.758, logoHttp = false),
            entry("1610612738", "Boston Celtics", "BOS", 26, 12, 0.684),
            """{"team":{"id":"non-numeric","displayName":"Ghost","abbreviation":"GST"},"stats":[${stat("wins", "40", 40.0)}]}""",
        ).joinToString(",")
        val centralScrambled = listOf(
            entry("1610612741", "Chicago Bulls", "CHI", 14, 18, 14.0 / 32.0),
            entry("1610612754", "Indiana Pacers", "IND", 18, 14, 18.0 / 32.0),
            entry("1610612739", "Cleveland Cavaliers", "CLE", 22, 10, 22.0 / 32.0),
            entry("1610612749", "Milwaukee Bucks", "MIL", 24, 10, 24.0 / 34.0),
            entry("1610612765", "Detroit Pistons", "DET", 28, 6, 28.0 / 34.0),
        ).joinToString(",")
        return """
            {
              "children": [
                {
                  "name": "Eastern Conference",
                  "abbreviation": "East",
                  "standings": {"entries": []},
                  "children": [
                    {"name": "Atlantic", "abbreviation": "AT", "standings": {"entries": [$atlanticScrambled]}},
                    {"name": "Central Division", "abbreviation": "CE", "standings": {"entries": [$centralScrambled]}}
                  ]
                }
              ]
            }
        """.trimIndent()
    }

    @Test
    fun level3ParserSortsLocallyAndComputesGbAndFields() {
        val rows = NbaStandingsDetailLogic.parseLevel3(level3SampleJson())
        assertEquals(10, rows.size)

        val atl = rows.filter { it.divisionGroup == "大西洋赛区" }
        assertEquals(5, atl.size)
        assertEquals(listOf(1, 2, 3, 4, 5), atl.map { it.rank })
        assertEquals(listOf("尼克斯", "凯尔特人", "76人", "篮网", "猛龙"), atl.map { it.nameCn })

        val leader = atl[0]
        assertEquals("1610612752", leader.espnTeamId)
        assertEquals(25, leader.wins)
        assertEquals(8, leader.losses)
        assertEquals(33, leader.played)
        assertEquals(75.8, leader.winPct!!, 0.0001)
        assertEquals("-", leader.gamesBack)
        assertEquals("东部", leader.groupLabel)
        assertEquals("大西洋赛区", leader.divisionGroup)
        assertEquals("15-2", leader.homeRecord)
        assertEquals("10-6", leader.awayRecord)
        assertEquals("118.4", leader.avgPointsForText)
        assertEquals("110.2", leader.avgPointsAgainstText)
        assertEquals(271, leader.goalDiff)
        assertEquals("W3", leader.streak)
        assertEquals("8-2", leader.lastTenRecord)
        assertEquals("https://a.espncdn.com/i/teamlogos/basketball/500/nyk.png", leader.logoUrl)

        val bos = atl[1]
        assertEquals(26, bos.wins)
        assertEquals("1.5", bos.gamesBack)
        assertEquals("https://a.espncdn.com/i/teamlogos/basketball/500/bos.png", bos.logoUrl)
        assertTrue(bos.logoUrl!!.startsWith("https://"))

        val phi = atl[2]
        assertEquals("3-1", phi.divisionRecord)
        assertEquals("12-4", phi.conferenceRecord)
        assertEquals("5", phi.gamesBack)
        assertEquals("15", atl[4].gamesBack)

        val central = rows.filter { it.divisionGroup == "中部赛区" }
        assertEquals(5, central.size)
        assertEquals("1610612765", central[0].espnTeamId)
        assertEquals(1, central[0].rank)
        assertEquals("-", central[0].gamesBack)

        assertEquals(emptyList<LeagueStandingRow>(), NbaStandingsDetailLogic.parseLevel3("not json"))
    }

    @Test
    fun leagueAndConferenceViewsRecomputeRankAndGb() {
        val parsed = NbaStandingsDetailLogic.parseLevel3(level3SampleJson())
        val league = NbaStandingsDetailLogic.leagueStandingsView(parsed)
        assertEquals(10, league.size)
        assertEquals("1610612765", league[0].espnTeamId)
        assertEquals(1, league[0].rank)
        assertEquals("-", league[0].gamesBack)
        assertEquals("1610612752", league[1].espnTeamId)
        assertEquals(2, league[1].rank)
        // ((28 - 25) + (8 - 6)) / 2 = 2.5
        assertEquals("2.5", league[1].gamesBack)
        assertEquals(league.map { it.rank }.sorted(), league.map { it.rank })
        val leagueWinRates = league.map { it.wins.toDouble() / it.played }
        assertEquals(leagueWinRates.sortedDescending(), leagueWinRates)

        val (east, west) = NbaStandingsDetailLogic.conferenceStandingsView(parsed)
        assertEquals(10, east.size)
        assertEquals(0, west.size)
        assertEquals("1610612765", east[0].espnTeamId)
        assertEquals("1610612752", east[1].espnTeamId)
        assertEquals("2.5", east[1].gamesBack)
    }

    @Test
    fun extendedColumnsAre13AndLegacyStays10() {
        assertEquals(13, NBA_STANDING_COLUMNS_EXTENDED.size)
        assertEquals(
            listOf("win", "loss", "pct", "gb", "home", "road", "div", "conf", "pts", "opp", "diff", "strk", "l10"),
            NBA_STANDING_COLUMNS_EXTENDED.map { it.key },
        )
        assertEquals(10, NBA_STANDING_COLUMNS.size)

        val row = LeagueStandingRow(
            teamKey = null,
            espnTeamId = "1610612752",
            nameCn = "纽约尼克斯",
            nameEn = "New York Knicks",
            abbr = "NYK",
            logoUrl = null,
            groupLabel = "东部",
            rank = 1,
            wins = 25,
            losses = 8,
            draws = 0,
            played = 33,
            winPct = 75.8,
            gamesBack = "-",
            points = null,
            goalDiff = 271,
            streak = "W13",
            lastTenRecord = "8-2",
            homeRecord = "15-2",
            awayRecord = "10-6",
            avgPointsForText = "118.4",
            avgPointsAgainstText = "110.2",
            divisionRecord = "4-2",
            conferenceRecord = "18-6",
            divisionGroup = "大西洋赛区",
        )
        val vals = nbaStandingExtendedColumnValues(row)
        assertEquals(13, vals.size)
        assertEquals("4-2", vals[6])
        assertEquals("18-6", vals[7])
        assertEquals("W13", vals[11])
        assertEquals("75.8%", vals[2])
    }

    @Test
    fun sourceGuardsForDropdownsAndDefaultAvatar() {
        val ext = readMain("com/yiyu/app/ui/screens/PlayerExtraCards.kt")
        val extStart = ext.indexOf("fun ExtSeasonDropdown(")
        assertTrue(extStart >= 0)
        val extEnd = ext.indexOf("\n@Composable", extStart + 30).let { if (it > extStart) it else ext.length }
        val extBody = ext.substring(extStart, extEnd)
        assertTrue(extBody.contains("width(116.dp)"))
        assertTrue(extBody.contains("Alignment.TopEnd"))
        assertFalse(extBody.contains("width(196.dp)"))
        assertTrue(extBody.contains("shortSeasonLabel"))
        assertFalse(extBody.contains("background(if (selected)"))

        val teamExtra = readMain("com/yiyu/app/ui/screens/TeamExtraTabs.kt")
        val stStart = teamExtra.indexOf("fun StageLabelDropdown(")
        assertTrue(stStart >= 0)
        val stEnd = teamExtra.indexOf("\n@Composable", stStart + 30).let { if (it > stStart) it else teamExtra.length }
        val stBody = teamExtra.substring(stStart, stEnd)
        assertTrue(stBody.contains("width(108.dp)"))
        assertFalse(stBody.contains("width(160.dp)"))
        assertFalse(stBody.contains("background(if (sel)"))

        val player = readMain("com/yiyu/app/ui/screens/PlayerDetailScreen.kt")
        assertFalse(player.contains("width(216.dp)"))
        assertTrue(player.contains("width(124.dp)"))
        assertTrue(player.contains("\"暂无赛季\""))
        assertFalse(player.contains("暂无赛季列表"))

        assertTrue(readRes("res/drawable/ic_default_player_avatar.xml").isFile)

        val common = readMain("com/yiyu/app/ui/components/CommonUi.kt")
        val phStart = common.indexOf("fun PlayerHeadshotImage(")
        assertTrue(phStart >= 0)
        val phEnd = common.indexOf("\n}\n", phStart).let { if (it > phStart) it + 3 else common.length }
        val phBody = common.substring(phStart, phEnd)
        assertTrue(phBody.contains("placeholder"))
        assertTrue(phBody.contains("error"))
        assertTrue(phBody.contains("fallback"))
        assertTrue(phBody.contains("ic_default_player_avatar"))

        val avatarLogic = readMain("com/yiyu/app/data/PlayerAvatarLogic.kt")
        assertFalse(avatarLogic.contains("import android"))
        assertFalse(avatarLogic.contains("import androidx"))
        assertFalse(avatarLogic.contains("java.time"))

        val detailLogic = readMain("com/yiyu/app/data/NbaStandingsDetailLogic.kt")
        assertFalse(detailLogic.contains("import android"))
        assertFalse(detailLogic.contains("import androidx"))
        assertFalse(detailLogic.contains("java.time"))
        assertEquals(listOf("import org.json.JSONObject", "import java.util.Locale"), detailLogic.lines().filter { it.startsWith("import ") })
    }
}
