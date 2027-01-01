package com.yiyu.app

import com.yiyu.app.data.BUILT_IN_VERSION_LOGS
import com.yiyu.app.data.compareReleaseVersion
import com.yiyu.app.data.update.ReleaseImportance
import com.yiyu.app.data.update.formatReleaseNotes
import com.yiyu.app.data.update.importanceFromId
import com.yiyu.app.data.update.parseReleaseNotes
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseImportanceTest {

    private fun readMain(rel: String): String {
        val candidates = listOf(
            File("app/src/main/java/$rel"),
            File("src/main/java/$rel"),
            File("../app/src/main/java/$rel"),
        )
        return candidates.first { it.exists() }.readText(Charsets.UTF_8)
    }

    @Test
    fun threeTagsParseBadgeHeadlineAndCleanNotes() {
        val cases = listOf(
            Triple("【重大更新 · 强烈建议升级】", ReleaseImportance.MAJOR, "重大更新 · 强烈建议升级"),
            Triple("【推荐更新 · 建议升级】", ReleaseImportance.RECOMMENDED, "建议更新"),
            Triple("【常规维护 · 按需更新】", ReleaseImportance.MINOR, "常规维护 · 按需更新"),
        )
        for ((tag, expectedImp, badge) in cases) {
            assertEquals(badge, expectedImp.badgeLabel)
            val raw = "$tag\n亮点：一句话核心亮点\n\n**新增**\n- 功能 A\n【优化】\n- 优化 B"
            val p = parseReleaseNotes(raw)
            assertEquals(expectedImp, p.importance)
            assertEquals("一句话核心亮点", p.headline)
            assertFalse(p.cleanNotes.contains(tag))
            assertFalse(p.cleanNotes.contains("亮点"))
            val formatted = formatReleaseNotes(p.cleanNotes)
            assertFalse(formatted.contains("【重大更新"))
            assertFalse(formatted.contains("【推荐更新"))
            assertFalse(formatted.contains("【常规维护"))
            assertFalse(formatted.contains("亮点"))
            assertTrue(formatted.contains("【新增】"))
            assertTrue(formatted.contains("【优化】"))
            assertTrue(formatted.contains("· 功能 A"))
        }

        // 亮点: 英文冒号兼容与中间空行
        val colonAscii = parseReleaseNotes("【推荐更新 · 建议升级】\r\n\r\n亮点: 英冒号亮点\r\n正文行")
        assertEquals(ReleaseImportance.RECOMMENDED, colonAscii.importance)
        assertEquals("英冒号亮点", colonAscii.headline)
        assertEquals("正文行", colonAscii.cleanNotes)
    }

    @Test
    fun nonWhitelistFirstLineNeverStrippedAndFallbackRecommended() {
        val rawBracket = "【重要】\n亮点：不该被剥离的正文\n**新增**\n- 项目"
        val p1 = parseReleaseNotes(rawBracket)
        assertEquals(ReleaseImportance.RECOMMENDED, p1.importance)
        assertEquals("", p1.headline)
        assertEquals(rawBracket, p1.cleanNotes)

        val rawPlain = "这是一段普通说明\n第二行"
        val p2 = parseReleaseNotes(rawPlain)
        assertEquals(ReleaseImportance.RECOMMENDED, p2.importance)
        assertEquals("", p2.headline)
        assertEquals(rawPlain, p2.cleanNotes)

        val empty = parseReleaseNotes(null)
        assertEquals(ReleaseImportance.RECOMMENDED, empty.importance)
        assertEquals("", empty.cleanNotes)
    }

    @Test
    fun headlineTruncatesAt60AndCrNormalized() {
        val longH = "亮".repeat(80)
        val raw = "【重大更新 · 强烈建议升级】\r亮点：" + longH + "\r\n**新增**"
        val p = parseReleaseNotes(raw)
        assertEquals(ReleaseImportance.MAJOR, p.importance)
        assertEquals(60, p.headline.length)
        assertEquals("**新增**", p.cleanNotes)
    }

    @Test
    fun importanceFromIdAndBuiltinLogsKeepContracts() {
        assertEquals(ReleaseImportance.MAJOR, importanceFromId("major"))
        assertEquals(ReleaseImportance.RECOMMENDED, importanceFromId("recommended"))
        assertEquals(ReleaseImportance.MINOR, importanceFromId("minor"))
        assertEquals(ReleaseImportance.RECOMMENDED, importanceFromId("bad"))
        assertEquals(ReleaseImportance.RECOMMENDED, importanceFromId(null))

        assertEquals(10, BUILT_IN_VERSION_LOGS.size)
        val validLevels = setOf("major", "recommended", "minor")
        for (e in BUILT_IN_VERSION_LOGS) {
            assertTrue(e.level in validLevels)
            assertTrue(e.headline.isNotBlank())
            assertTrue(e.groups.map { it.first }.all { it in listOf("新增", "优化", "修复") })
        }
        for (i in 0 until BUILT_IN_VERSION_LOGS.lastIndex) {
            assertTrue(compareReleaseVersion(BUILT_IN_VERSION_LOGS[i].version, BUILT_IN_VERSION_LOGS[i + 1].version) > 0)
        }
    }

    @Test
    fun updateDialogAndVersionLogSourceGuardsPass() {
        val ud = readMain("com/yiyu/app/ui/components/UpdateDialog.kt")
        assertFalse(ud.contains("backgroundColor = colors.accent,"))
        assertEquals(4, ud.split("backgroundColor = colors.accentFill,").size - 1)
        assertEquals(4, ud.split("textColor = colors.text1,").size - 1)
        assertTrue(ud.contains("parseReleaseNotes("))
        assertTrue(ud.contains("color = colors.accentText,"))
        assertTrue(ud.contains(".updateNotesFade("))
        assertTrue(ud.contains("heightIn(max = 280.dp)"))

        val vl = readMain("com/yiyu/app/data/VersionLogLogic.kt")
        assertFalse(vl.contains("1.2.0"))

        val src = readMain("com/yiyu/app/data/update/ReleaseImportance.kt")
        val badPrefixes = listOf("import and" + "roid.", "import and" + "roidx.", "import java." + "time", "import " + "org." + "json")
        for (bp in badPrefixes) assertFalse(src.contains(bp))
        for (w in listOf("Money" + "line", "material" + "3", "Material" + "Theme", "rec" + "ycle(")) assertFalse(src.contains(w))
    }
}
