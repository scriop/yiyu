package com.yiyu.app

import com.yiyu.app.data.ScoreGrayParts
import com.yiyu.app.data.splitLoserScore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class ScoreGrayLogicTest {

    @Test
    fun scorePartsAndLoserDetection() {
        assertEquals(ScoreGrayParts("118", ":", "105", 2), splitLoserScore("118:105"))
        assertEquals(ScoreGrayParts("102", ":", "118", 1), splitLoserScore("102:118"))
        assertEquals(ScoreGrayParts("102", " : ", "118", 1), splitLoserScore("102 : 118"))
        assertEquals(ScoreGrayParts("118", " : ", "102", 2), splitLoserScore("118 : 102"))
        assertEquals(ScoreGrayParts("110", ":", "110", 0), splitLoserScore("110:110"))
        assertEquals(ScoreGrayParts("110", "：", "109", 2), splitLoserScore("110：109"))
    }

    @Test
    fun nonScoreStringsReturnNullAndTimeStringsAreParsedPurely() {
        assertNull(splitLoserScore("VS"))
        assertNull(splitLoserScore(""))
        assertNull(splitLoserScore("—"))
        assertNull(splitLoserScore("12:05:30"))
        assertNull(splitLoserScore("第3节"))
        assertEquals(ScoreGrayParts("09", ":", "30", 1), splitLoserScore("09:30"))
        assertEquals(ScoreGrayParts("12", ":", "5", 2), splitLoserScore("12:5"))
    }

    @Test
    fun scoreGrayLogicIsPureJvm() {
        val baseDir = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }
        val src = File(baseDir, "com/yiyu/app/data/ScoreGrayLogic.kt").readText(Charsets.UTF_8)
        assertFalse(src.contains("import android."))
        assertFalse(src.contains("import androidx."))
    }
}
