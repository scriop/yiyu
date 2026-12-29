package com.yiyu.app

import com.yiyu.app.data.DiskCache
import com.yiyu.app.data.SavedThreadItem
import com.yiyu.app.data.SavedThreadsStore
import com.yiyu.app.data.applySaveToggle
import com.yiyu.app.data.formatVideoMs
import com.yiyu.app.data.parseSavedItemsJson
import com.yiyu.app.data.savedItemsToJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SavedThreadsLogicTest {

    private fun item(tid: String, savedAt: Long = 1000L, title: String = "标题$tid"): SavedThreadItem =
        SavedThreadItem(
            tid = tid,
            title = title,
            authorName = "作者甲",
            boardName = "步行街",
            coverUrl = if (tid == "nocover") null else "https://i1.hoopchina.com.cn/$tid.jpg",
            lights = 42,
            replyCount = 17,
            createdAtText = "12-28 10:00",
            savedAtMs = savedAt,
        )

    private fun awaitTrue(timeoutMs: Long = 5000L, cond: () -> Boolean): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            if (cond()) return true
            Thread.sleep(40L)
        }
        return cond()
    }

    @Test
    fun applySaveToggleInsertsFrontRemovesExistingAndTrimsMax() {
        val a = item("a", 1L)
        val b = item("b", 2L)
        val blank = item(" ", 3L)

        val (l1, add1) = applySaveToggle(listOf(a, b), b)
        assertFalse(add1)
        assertEquals(listOf("a"), l1.map { it.tid })

        val (l2, add2) = applySaveToggle(listOf(a, b), item("c", 4L))
        assertTrue(add2)
        assertEquals(listOf("c", "a", "b"), l2.map { it.tid })

        val (l3, add3) = applySaveToggle(listOf(a, b), blank)
        assertFalse(add3)
        assertEquals(listOf("a", "b"), l3.map { it.tid })

        val existing = (1..200).map { item("t$it", it.toLong()) }
        val (trimmed, addTrim) = applySaveToggle(existing, item("new", 9999L), maxCount = 200)
        assertTrue(addTrim)
        assertEquals(200, trimmed.size)
        assertEquals("new", trimmed.first().tid)
        assertFalse(trimmed.any { it.tid == "t200" })
        assertTrue(trimmed.any { it.tid == "t199" })
    }

    @Test
    fun jsonRoundTripPreservesFieldsAndRejectsDirtyRows() {
        val list = listOf(item("nocover", 2000L), item("c1", 1000L))
        val raw = savedItemsToJson(list)
        val back = parseSavedItemsJson(raw)
        assertEquals(list, back)

        assertTrue(parseSavedItemsJson("not json").isEmpty())
        assertTrue(parseSavedItemsJson("[]").isEmpty())
        assertTrue(parseSavedItemsJson(null).isEmpty())

        val dirty = """[{"tid":""}, {"foo":1}, {"tid":"ok","title":"好","cover":null,"savedAt":50}]"""
        val parsed = parseSavedItemsJson(dirty)
        assertEquals(1, parsed.size)
        assertEquals("ok", parsed[0].tid)
        assertNull(parsed[0].coverUrl)
    }

    @Test
    fun formatVideoMsFormatsSecondsMinutesAndHours() {
        assertEquals("00:00", formatVideoMs(0L))
        assertEquals("00:00", formatVideoMs(-50L))
        assertEquals("01:05", formatVideoMs(65000L))
        assertEquals("59:59", formatVideoMs(3599000L))
        assertEquals("1:01:01", formatVideoMs(3661000L))
        assertEquals("12:00:00", formatVideoMs(43200000L))
    }

    @Test
    fun storePersistsAcrossInstancesRemovesAndEnforces200Cap() {
        val dir = File(System.getProperty("java.io.tmpdir"), "saved_threads_test_${System.nanoTime()}")
        dir.mkdirs()
        try {
            val cache = DiskCache(dir)
            val store = SavedThreadsStore(cache)
            val r1 = store.toggle(item("t1", 1L))
            assertTrue(r1.added)
            assertFalse(r1.trimmedOldest)
            assertEquals(1, store.items.value.size)

            assertTrue(awaitTrue { parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).size == 1 })

            val store2 = SavedThreadsStore(DiskCache(dir))
            store2.ensureLoaded()
            assertTrue(awaitTrue { store2.items.value.size == 1 })
            assertEquals("t1", store2.items.value.first().tid)
            assertEquals("标题t1", store2.items.value.first().title)

            val removeRes = store.toggle(item("t1", 2L))
            assertFalse(removeRes.added)
            assertEquals(0, store.items.value.size)
            assertTrue(awaitTrue { parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).isEmpty() })

            for (i in 1..200) {
                val r = store.toggle(item("k$i", i.toLong()))
                assertTrue(r.added)
                assertFalse("200th insert should not trim: $i", r.trimmedOldest)
            }
            assertEquals(200, store.items.value.size)
            assertEquals("k200", store.items.value.first().tid)

            val r201 = store.toggle(item("k201", 201L))
            assertTrue(r201.added)
            assertTrue(r201.trimmedOldest)
            assertEquals(200, store.items.value.size)
            assertFalse(store.items.value.any { it.tid == "k1" })
            assertTrue(store.items.value.any { it.tid == "k200" })
            assertEquals("k201", store.items.value.first().tid)

            assertTrue(awaitTrue { parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).size == 200 })
            val store3 = SavedThreadsStore(DiskCache(dir))
            store3.ensureLoaded()
            assertTrue(awaitTrue { store3.items.value.size == 200 })
            assertEquals("k201", store3.items.value.first().tid)

            store3.remove(setOf("k201", "k200", "not_exist"))
            assertEquals(198, store3.items.value.size)
            assertTrue(awaitTrue { parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).size == 198 })

            store3.clear()
            assertEquals(0, store3.items.value.size)
            assertTrue(awaitTrue { parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).isEmpty() })

            store.clear()
            store.remove(emptySet())
            assertTrue(store.items.value.isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun preLoadRemoveAndClearDoNotResurrectDiskItems() {
        val dir = File(System.getProperty("java.io.tmpdir"), "saved_threads_preload_${System.nanoTime()}")
        dir.mkdirs()
        try {
            val cache = DiskCache(dir)
            cache.write(SavedThreadsStore.KEY, savedItemsToJson(listOf(item("old1", 10L), item("old2", 20L))))

            val store = SavedThreadsStore(DiskCache(dir))
            store.remove(setOf("old1"))
            store.toggle(item("new1", 30L))
            assertTrue(awaitTrue {
                val mem = store.items.value.map { it.tid }
                mem.contains("new1") && mem.contains("old2") && !mem.contains("old1")
            })
            assertTrue(awaitTrue {
                val d = parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).map { it.tid }
                d.toSet() == setOf("new1", "old2")
            })

            val storeClear = SavedThreadsStore(DiskCache(dir))
            storeClear.clear()
            storeClear.toggle(item("fresh", 99L))
            assertTrue(awaitTrue { storeClear.items.value.map { it.tid } == listOf("fresh") })
            assertTrue(awaitTrue { parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).map { it.tid } == listOf("fresh") })
            Thread.sleep(200L)
            assertEquals(listOf("fresh"), storeClear.items.value.map { it.tid })
            assertEquals(listOf("fresh"), parseSavedItemsJson(cache.readAnyAge(SavedThreadsStore.KEY)).map { it.tid })
        } finally {
            dir.deleteRecursively()
        }
    }
}
