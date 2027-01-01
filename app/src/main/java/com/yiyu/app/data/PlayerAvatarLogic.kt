package com.yiyu.app.data

object PlayerAvatarLogic {
    fun resolve(rawUrl: String?, athleteId: String?): String? {
        val s = rawUrl?.trim()
        if (!s.isNullOrEmpty() && !s.equals("null", ignoreCase = true) && !s.contains("null", ignoreCase = true)) {
            if (s.startsWith("http://")) return "https://" + s.substring(7)
            if (s.startsWith("https://")) return s
        }
        val id = athleteId?.trim()
        if (!id.isNullOrEmpty() && id.all { it.isDigit() }) {
            return "https://a.espncdn.com/i/headshots/nba/players/full/$id.png"
        }
        return null
    }
}
