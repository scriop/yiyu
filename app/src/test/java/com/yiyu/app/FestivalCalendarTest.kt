package com.yiyu.app

import com.yiyu.app.data.FestivalCalendar
import com.yiyu.app.data.FestivalTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FestivalCalendarTest {

    @Test
    fun `spring window covers new year eve through third day and excludes fourth and day before eve`() {
        data class Span(val cny: String, val eve: String, val third: String, val fourth: String, val beforeEve: String)

        val spans = listOf(
            Span("2025-01-29", "2025-01-28", "2025-01-31", "2025-02-01", "2025-01-27"),
            Span("2026-02-17", "2026-02-16", "2026-02-19", "2026-02-20", "2026-02-15"),
            Span("2027-02-07", "2027-02-06", "2027-02-09", "2027-02-10", "2027-02-05"),
        )

        for (s in spans) {
            assertEquals("CNY ${s.cny}", FestivalTheme.SPRING, FestivalCalendar.themeForDay(s.cny))
            assertEquals("Eve ${s.eve}", FestivalTheme.SPRING, FestivalCalendar.themeForDay(s.eve))
            assertEquals("3rd ${s.third}", FestivalTheme.SPRING, FestivalCalendar.themeForDay(s.third))
            assertNull("4th ${s.fourth}", FestivalCalendar.themeForDay(s.fourth))
            assertNull("before eve ${s.beforeEve}", FestivalCalendar.themeForDay(s.beforeEve))
        }
        // 用户提示中列出的 2027-02-06（实际为 2027 年腊月三十除夕）同样命中新春窗口
        assertEquals(FestivalTheme.SPRING, FestivalCalendar.themeForDay("2027-02-06"))
    }

    @Test
    fun `midautumn matches only non-leap lunar 8-15 and excludes leap 8-15`() {
        assertEquals(FestivalTheme.MID_AUTUMN, FestivalCalendar.themeForDay("2025-10-06"))
        assertEquals(FestivalTheme.MID_AUTUMN, FestivalCalendar.themeForDay("2026-09-25"))
        assertEquals(FestivalTheme.MID_AUTUMN, FestivalCalendar.themeForDay("1995-09-09"))

        assertNull(FestivalCalendar.themeForDay("2025-10-05"))
        assertNull(FestivalCalendar.themeForDay("2025-10-07"))
        assertNull(FestivalCalendar.themeForDay("2026-09-24"))
        assertNull(FestivalCalendar.themeForDay("2026-09-26"))
        // 1995 闰八月十五（1995-10-09）不算中秋
        assertNull(FestivalCalendar.themeForDay("1995-10-09"))
    }

    @Test
    fun `gregorian fixed windows match exact day boundaries across year boundaries`() {
        for (d in listOf("2026-12-24", "2026-12-25", "2026-12-26")) {
            assertEquals(FestivalTheme.XMAS, FestivalCalendar.themeForDay(d))
        }
        assertNull(FestivalCalendar.themeForDay("2026-12-23"))
        assertNull(FestivalCalendar.themeForDay("2026-12-27"))

        for (d in listOf("2026-12-31", "2027-01-01", "2027-01-02", "2025-12-31", "2026-01-01", "2026-01-02")) {
            assertEquals(FestivalTheme.NY, FestivalCalendar.themeForDay(d))
        }
        assertNull(FestivalCalendar.themeForDay("2026-12-30"))
        assertNull(FestivalCalendar.themeForDay("2027-01-03"))

        for (d in listOf("2025-10-31", "2026-10-31", "2026-11-01")) {
            assertEquals(FestivalTheme.HALLOWEEN, FestivalCalendar.themeForDay(d))
        }
        assertNull(FestivalCalendar.themeForDay("2026-10-30"))
        assertNull(FestivalCalendar.themeForDay("2026-11-02"))

        assertNull(FestivalCalendar.themeForDay("2026-03-15"))
        assertNull(FestivalCalendar.themeForDay("2026-11-20"))
        assertNull(FestivalCalendar.themeForDay(""))
        assertNull(FestivalCalendar.themeForDay(null))
        assertNull(FestivalCalendar.themeForDay("not-a-date"))
    }

    @Test
    fun `injected pure function filters leap months and verifies last day of twelfth month logic`() {
        fun pairDay(today: com.yiyu.app.data.LunarDayInfo, tomorrow: com.yiyu.app.data.LunarDayInfo): FestivalTheme? {
            var call = 0
            return FestivalCalendar.computeThemeForDay("2026-02-10") { if (call++ == 0) today else tomorrow }
        }
        assertEquals(
            FestivalTheme.SPRING,
            pairDay(
                com.yiyu.app.data.LunarDayInfo(2026, 12, 29, false),
                com.yiyu.app.data.LunarDayInfo(2027, 1, 1, false),
            ),
        )
        // 腊月 29 但明天还是腊月 30 → 不是除夕
        assertNull(
            pairDay(
                com.yiyu.app.data.LunarDayInfo(2026, 12, 29, false),
                com.yiyu.app.data.LunarDayInfo(2026, 12, 30, false),
            ),
        )
        // 闰腊月最后一天不算除夕
        assertNull(
            pairDay(
                com.yiyu.app.data.LunarDayInfo(2026, 12, 29, true),
                com.yiyu.app.data.LunarDayInfo(2027, 1, 1, false),
            ),
        )
        // 闰正月初二不算春节
        assertNull(
            pairDay(
                com.yiyu.app.data.LunarDayInfo(2027, 1, 2, true),
                com.yiyu.app.data.LunarDayInfo(2027, 1, 3, true),
            ),
        )
    }

    private fun utcMs(pattern: String, value: String): Long =
        java.text.SimpleDateFormat(pattern, java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("UTC")
        }.parse(value)!!.time

    private fun bjMs(value: String): Long =
        java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).apply {
            timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
        }.parse(value)!!.time

    @Test
    fun `themeForNow and beijingDateKey follow real Beijing clock across timezone and year boundaries`() {
        val xmasMs = bjMs("2026-12-25 12:00")
        assertEquals("2026-12-25", FestivalCalendar.beijingDateKey(xmasMs))
        assertEquals(FestivalTheme.XMAS, FestivalCalendar.themeForNow(xmasMs))

        val plainMs = bjMs("2026-11-20 12:00")
        assertNull(FestivalCalendar.themeForNow(plainMs))

        val utcNy = utcMs("yyyy-MM-dd'T'HH:mm:ss'Z'", "2026-12-31T16:30:00Z")
        assertEquals("2027-01-01", FestivalCalendar.beijingDateKey(utcNy))
        assertEquals(FestivalTheme.NY, FestivalCalendar.themeForNow(utcNy))

        val utcXmasEdge = utcMs("yyyy-MM-dd'T'HH:mm:ss'Z'", "2026-12-25T16:00:00Z")
        assertEquals("2026-12-26", FestivalCalendar.beijingDateKey(utcXmasEdge))
        assertEquals(FestivalTheme.XMAS, FestivalCalendar.themeForNow(utcXmasEdge))

        val utcBeforeNy = utcMs("yyyy-MM-dd'T'HH:mm:ss'Z'", "2026-12-31T15:59:59Z")
        assertEquals("2026-12-31", FestivalCalendar.beijingDateKey(utcBeforeNy))
        assertEquals(FestivalTheme.NY, FestivalCalendar.themeForNow(utcBeforeNy))

        assertEquals(FestivalTheme.SPRING, FestivalCalendar.themeForNow(bjMs("2026-02-16 08:00")))
        assertEquals(FestivalTheme.SPRING, FestivalCalendar.themeForNow(bjMs("2026-02-17 12:00")))
        assertEquals(FestivalTheme.SPRING, FestivalCalendar.themeForNow(bjMs("2026-02-19 23:59")))
        assertNull(FestivalCalendar.themeForNow(bjMs("2026-02-20 00:00")))

        assertEquals(FestivalTheme.SPRING, FestivalCalendar.themeForNow(bjMs("2027-02-06 12:00")))
        assertEquals(FestivalTheme.SPRING, FestivalCalendar.themeForNow(bjMs("2027-02-07 12:00")))

        assertEquals(FestivalTheme.MID_AUTUMN, FestivalCalendar.themeForNow(bjMs("2025-10-06 20:00")))
        assertEquals(FestivalTheme.MID_AUTUMN, FestivalCalendar.themeForNow(bjMs("2026-09-25 12:00")))
    }
}
