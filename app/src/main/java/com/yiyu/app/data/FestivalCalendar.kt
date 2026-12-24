package com.yiyu.app.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

enum class FestivalTheme(val key: String, val label: String) {
    XMAS("xmas", "Merry Christmas"),
    SPRING("spring", "新春贺岁"),
    NY("ny", "元旦快乐"),
    HALLOWEEN("halloween", "万圣节"),
    MID_AUTUMN("midautumn", "中秋佳节"),
}

internal data class LunarDayInfo(
    val lunarYear: Int,
    val month: Int,
    val day: Int,
    val isLeap: Boolean,
)

object FestivalCalendar {

    private const val BJ_TZ = "Asia/Shanghai"
    private val zone: TimeZone by lazy { TimeZone.getTimeZone(BJ_TZ) }

    private class ThemeCacheEntry(val theme: FestivalTheme?)

    private val cache = ConcurrentHashMap<String, ThemeCacheEntry>()
    private val lunarCache = ConcurrentHashMap<Long, LunarDayInfo>()

    fun themeForDay(dayTime: String?): FestivalTheme? {
        val key = dayTime?.trim().orEmpty()
        if (key.isEmpty()) return null
        cache[key]?.let { return it.theme }
        val result = computeThemeForDay(key, ::lunarAtNoonMs)
        if (cache.size > 512) cache.clear()
        cache[key] = ThemeCacheEntry(result)
        return result
    }

    fun beijingDateKey(nowMs: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = zone
        return sdf.format(Date(nowMs))
    }

    fun themeForNow(nowMs: Long = System.currentTimeMillis()): FestivalTheme? = themeForDay(beijingDateKey(nowMs))

    internal fun computeThemeForDay(
        dayTime: String,
        lunarAtNoonMs: (Long) -> LunarDayInfo,
    ): FestivalTheme? {
        val bjCal = parseBjCalendar(dayTime) ?: return null
        val gMonth = bjCal.get(Calendar.MONTH) + 1
        val gDay = bjCal.get(Calendar.DAY_OF_MONTH)

        when {
            gMonth == 12 && gDay in 24..26 -> return FestivalTheme.XMAS
            (gMonth == 12 && gDay == 31) || (gMonth == 1 && gDay in 1..2) -> return FestivalTheme.NY
            (gMonth == 10 && gDay == 31) || (gMonth == 11 && gDay == 1) -> return FestivalTheme.HALLOWEEN
        }

        val noonMs = noonMsOf(bjCal)
        val today = lunarAtNoonMs(noonMs)
        if (!today.isLeap) {
            if (today.month == 8 && today.day == 15) return FestivalTheme.MID_AUTUMN
            if (today.month == 1 && today.day in 1..3) return FestivalTheme.SPRING
            if (today.month == 12) {
                val tomorrowMs = nextDayNoonMs(bjCal)
                val tomorrow = lunarAtNoonMs(tomorrowMs)
                if (!tomorrow.isLeap && tomorrow.month == 1 && tomorrow.day == 1) {
                    return FestivalTheme.SPRING
                }
            }
        }
        return null
    }

    private fun parseBjCalendar(dayTime: String): Calendar? {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA)
        sdf.timeZone = zone
        sdf.isLenient = false
        val date: Date = runCatching { sdf.parse(dayTime) ?: return null }.getOrNull() ?: return null
        val cal = Calendar.getInstance(zone, Locale.CHINA)
        cal.timeInMillis = date.time
        cal.set(Calendar.HOUR_OF_DAY, 12)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    private fun noonMsOf(cal: Calendar): Long = cal.timeInMillis

    private fun nextDayNoonMs(cal: Calendar): Long {
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_MONTH, 1)
        c.set(Calendar.HOUR_OF_DAY, 12)
        c.set(Calendar.MINUTE, 0)
        c.set(Calendar.SECOND, 0)
        c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis
    }

    private val icuAvailable: Boolean by lazy {
        try {
            val c = android.icu.util.ChineseCalendar(
                android.icu.util.TimeZone.getTimeZone(BJ_TZ),
                Locale.CHINA,
            )
            c.setTimeInMillis(1704067200000L)
            c.get(android.icu.util.ChineseCalendar.MONTH) in 0..12
        } catch (_: Throwable) {
            false
        }
    }

    private val icuLock = Any()
    private val icuCalendar by lazy {
        android.icu.util.ChineseCalendar(
            android.icu.util.TimeZone.getTimeZone(BJ_TZ),
            Locale.CHINA,
        )
    }

    private fun lunarAtNoonMs(noonMs: Long): LunarDayInfo {
        lunarCache[noonMs]?.let { return it }
        val result = if (icuAvailable) {
            synchronized(icuLock) {
                icuCalendar.setTimeInMillis(noonMs)
                LunarDayInfo(
                    lunarYear = icuCalendar.get(android.icu.util.ChineseCalendar.EXTENDED_YEAR),
                    month = icuCalendar.get(android.icu.util.ChineseCalendar.MONTH) + 1,
                    day = icuCalendar.get(android.icu.util.ChineseCalendar.DAY_OF_MONTH),
                    isLeap = icuCalendar.get(android.icu.util.ChineseCalendar.IS_LEAP_MONTH) != 0,
                )
            }
        } else {
            decodeFromTable(noonMsToBjEpochDay(noonMs))
        }
        if (lunarCache.size > 4096) lunarCache.clear()
        lunarCache[noonMs] = result
        return result
    }

    private fun noonMsToBjEpochDay(noonMs: Long): Int {
        val c = Calendar.getInstance(zone, Locale.CHINA)
        c.timeInMillis = noonMs
        return daysFromCivil(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH))
    }

    private fun daysFromCivil(year: Int, month: Int, day: Int): Int {
        var y = year
        y -= if (month <= 2) 1 else 0
        val era = if (y >= 0) y / 400 else (y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (month + if (month > 2) -3 else 9) + 2) / 5 + day - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    internal fun decodeFromTable(epochDay: Int): LunarDayInfo {
        var lo = 0
        var hi = LUNAR_START_EPOCH.size - 1
        while (lo < hi) {
            val mid = (lo + hi + 1) ushr 1
            if (LUNAR_START_EPOCH[mid] <= epochDay) lo = mid else hi = mid - 1
        }
        val info = LUNAR_INFO[lo]
        val lunarYear = 1900 + lo
        var daysLeft = epochDay - LUNAR_START_EPOCH[lo]
        val leapMonth = info and 0xF
        var m = 1
        while (m <= 12) {
            val len = if ((info and (0x8000 shr (m - 1))) != 0) 30 else 29
            if (daysLeft < len) return LunarDayInfo(lunarYear, m, daysLeft + 1, false)
            daysLeft -= len
            if (m == leapMonth) {
                val llen = if ((info and 0x10000) != 0) 30 else 29
                if (daysLeft < llen) return LunarDayInfo(lunarYear, m, daysLeft + 1, true)
                daysLeft -= llen
            }
            m++
        }
        return LunarDayInfo(lunarYear, 12, 30, false)
    }

    private val LUNAR_INFO = intArrayOf(
        19416, 19168, 42352, 21717, 53856, 55632, 91476, 22176, 39632, 21970, 19168, 42422,
        42192, 53840, 119381, 46400, 54944, 101795, 38320, 84343, 18800, 42160, 110774, 27216,
        27968, 109396, 11104, 38256, 21234, 18800, 25958, 54432, 59984, 92821, 23248, 11104,
        100067, 37600, 116951, 51536, 54432, 120998, 46416, 22176, 107956, 9680, 37584, 53938,
        43344, 46423, 27808, 46416, 86869, 19888, 9648, 99699, 21168, 43432, 59728, 27296,
        44710, 43856, 19296, 43748, 42352, 21088, 62051, 55632, 23383, 22176, 38608, 19925,
        19152, 42192, 54484, 53840, 54616, 46400, 46752, 103846, 38320, 18864, 43380, 42160,
        45690, 27216, 27968, 109895, 43872, 38256, 19189, 18800, 25776, 29859, 59984, 27480,
        23232, 43872, 38629, 37600, 51552, 55636, 54432, 55888, 30034, 22176, 43959, 9680,
        37584, 51893, 43344, 46240, 48292, 44368, 21977, 19360, 42416, 86390, 21104, 43312,
        31060, 27296, 44368, 23378, 19296, 42726, 42224, 21088, 60005, 54560, 55968, 30371,
        38608, 19195, 19152, 42192, 118966, 53840, 54560, 56645, 46496, 22224, 21938, 18864,
        42359, 42160, 43600, 111189, 27936, 44448, 84835, 37744, 18936, 18800, 25776, 92326,
        59984, 27424, 108228, 43744, 37600, 53987, 51552, 54615, 54432, 55888, 23893, 22176,
        42704, 21972, 37584, 43448, 43344, 46240, 46758, 44368, 21920, 43940, 42416, 21168,
        45683, 26928, 29495, 27296, 44368, 84821, 19296, 42352, 21732, 53600, 59752, 54560,
        55968, 92838, 22224, 19168, 43476, 41680, 53584, 62034, 54560
    )

    private val LUNAR_START_EPOCH = intArrayOf(
        -25537, -25153, -24799, -24444, -24061, -23707, -23352, -22968, -22614, -22259, -21875, -21521,
        -21137, -20783, -20429, -20045, -19691, -19336, -18952, -18597, -18213, -17859, -17505, -17121,
        -16767, -16413, -16028, -15674, -15319, -14935, -14581, -14198, -13844, -13489, -13105, -12750,
        -12396, -12012, -11658, -11274, -10920, -10566, -10182, -9827, -9473, -9088, -8734, -8380,
        -7996, -7642, -7258, -6904, -6549, -6165, -5810, -5456, -5072, -4718, -4335, -3980,
        -3626, -3242, -2887, -2533, -2149, -1794, -1441, -1057, -702, -318, 36, 391,
        775, 1129, 1483, 1867, 2221, 2605, 2959, 3314, 3698, 4053, 4407, 4791,
        5145, 5529, 5883, 6237, 6621, 6976, 7331, 7715, 8069, 8423, 8806, 9161,
        9545, 9899, 10254, 10638, 10992, 11346, 11730, 12084, 12439, 12823, 13177, 13562,
        13916, 14270, 14654, 15008, 15362, 15746, 16101, 16485, 16839, 17194, 17578, 17932,
        18286, 18670, 19024, 19379, 19763, 20117, 20501, 20856, 21209, 21593, 21947, 22302,
        22686, 23041, 23425, 23779, 24133, 24517, 24871, 25225, 25609, 25964, 26319, 26703,
        27057, 27441, 27795, 28149, 28533, 28887, 29242, 29626, 29981, 30365, 30719, 31073,
        31456, 31811, 32165, 32549, 32904, 33258, 33642, 33996, 34380, 34734, 35089, 35473,
        35827, 36182, 36566, 36920, 37304, 37658, 38012, 38396, 38751, 39105, 39489, 39844,
        40198, 40582, 40936, 41320, 41674, 42029, 42413, 42767, 43122, 43505, 43859, 44243,
        44597, 44952, 45336, 45691, 46045, 46429, 46783, 47137, 47521
    )
}
