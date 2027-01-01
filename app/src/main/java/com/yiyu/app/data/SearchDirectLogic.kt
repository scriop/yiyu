package com.yiyu.app.data

import java.text.Normalizer
import java.util.Locale

data class PlayerSearchCandidate(
    val athleteId: String,
    val nameEn: String,
    val nameCn: String,
    val teamName: String,
    val ptsText: String,
    val headshotUrl: String?,
    val matchedNickname: String = "",
)

object SearchDirectLogic {

    fun buildPlayerSearchPool(stats: List<AthleteSeasonStat>, cnResolver: (String) -> String?): List<PlayerSearchCandidate> {
        val out = ArrayList<PlayerSearchCandidate>(stats.size)
        val seen = HashSet<String>()
        for (s in stats) {
            val id = s.athleteId.trim()
            if (id.isEmpty() || !seen.add(id)) continue
            val cn = s.nameCn?.takeIf { it.isNotBlank() } ?: cnResolver(s.name).orEmpty()
            out.add(
                PlayerSearchCandidate(
                    athleteId = id,
                    nameEn = s.name.trim(),
                    nameCn = cn.trim(),
                    teamName = s.teamNameCn.trim(),
                    ptsText = s.stats["avgPoints"]?.trim().orEmpty(),
                    headshotUrl = s.headshotUrl,
                ),
            )
        }
        return out
    }

    fun searchTeams(query: String, standings: List<LeagueStandingRow>, maxCount: Int): List<LeagueStandingRow> {
        val q = query.trim()
        if (q.isEmpty() || maxCount <= 0) return emptyList()
        val aliasKey = TeamDirectory.keyForInLeague("basketball/nba", q)
        return standings.withIndex()
            .mapNotNull { (idx, st) ->
                val aliasHit = aliasKey != null && st.teamKey == aliasKey
                val exact = st.nameCn.equals(q, ignoreCase = true) || aliasHit
                val hit = exact || st.nameEn.contains(q, ignoreCase = true) ||
                    (st.abbr.isNotBlank() && st.abbr.contains(q, ignoreCase = true))
                if (!hit) null else Triple(exact, idx, st)
            }
            .sortedWith(compareByDescending<Triple<Boolean, Int, LeagueStandingRow>> { it.first }.thenBy { it.second })
            .map { it.third }
            .distinctBy { it.espnTeamId }
            .take(maxCount)
    }

    fun searchPlayers(query: String, pool: List<PlayerSearchCandidate>, maxCount: Int): List<PlayerSearchCandidate> {
        val q = query.trim()
        if (q.isEmpty() || maxCount <= 0) return emptyList()
        val qCn = cnKey(q)
        val qEn = enKey(q)
        if (qCn.isEmpty() && qEn.isEmpty()) return emptyList()
        val nameHits = pool.asSequence()
            .filter { p ->
                val cnHit = qCn.isNotEmpty() && cnKey(p.nameCn).let { it.isNotEmpty() && it.contains(qCn) }
                val enHit = qEn.isNotEmpty() && enKey(p.nameEn).contains(qEn)
                cnHit || enHit
            }
            .distinctBy { it.athleteId }
            .map { it.copy(matchedNickname = "") }
            .toList()
        val triggered = PlayerNicknameLogic.triggeredRules(q)
        val nickHits = pool.mapNotNull { p ->
            val rule = triggered.firstOrNull { r -> PlayerNicknameLogic.matchesPlayer(r, p.nameEn, p.nameCn) }
            rule?.let { p.copy(matchedNickname = PlayerNicknameLogic.matchLabel(it, q)) }
        }
        val exactAlias = triggered.any { r -> r.aliases.any { it.equals(q, ignoreCase = true) } }
        return (if (exactAlias) nickHits + nameHits else nameHits + nickHits)
            .distinctBy { it.athleteId }
            .take(maxCount)
    }

    private fun cnKey(s: String): String =
        s.filter { it != '·' && it != '-' && !it.isWhitespace() }.lowercase(Locale.ROOT)

    private fun enKey(s: String): String {
        val nfd = Normalizer.normalize(s, Normalizer.Form.NFD)
        val sb = StringBuilder(nfd.length)
        for (ch in nfd) {
            if (Character.getType(ch) == Character.NON_SPACING_MARK.toInt()) continue
            if (ch.isLetterOrDigit()) sb.append(ch.lowercaseChar())
        }
        return sb.toString()
    }
}
