package com.yiyu.app

import com.yiyu.app.data.update.AppUpdateRepository
import com.yiyu.app.data.update.HttpReply
import com.yiyu.app.data.update.UpdateCheckResult
import com.yiyu.app.data.update.apkAsset
import com.yiyu.app.data.update.classifyUpdate
import com.yiyu.app.data.update.compareVersions
import com.yiyu.app.data.update.formatReleaseNotes
import com.yiyu.app.data.update.isSha256Hex
import com.yiyu.app.data.update.sha256HexOf
import com.yiyu.app.data.update.shouldShowAutoUpdate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.ByteArrayInputStream

class AppUpdateTest {

    private val validSha = "a".repeat(64)

    private fun manifestJson(
        apkUrl: String = "https://gitee.com/scrip_shr/release/releases/download/onefield/v1.0.8/OneField-1.0.8-release.apk",
        sha: String = validSha,
        apkName: String = "OneField-1.0.8-release.apk",
        schema: Int = 1,
        tag: String = "onefield/v1.0.8",
    ): String = """
        {"schemaVersion":$schema,"apps":{"onefield":{"versionName":"1.0.8","tag":"$tag","apkName":"$apkName","apkUrl":"$apkUrl","sha256":"$sha","sizeBytes":12345,"name":"OneField 1.0.8","notes":"**新增**\n- 新功能","publishedAt":"2026-12-24T10:00:00Z"}}}
    """.trimIndent()

    @Test
    fun manifestPreferredAvoidsRateLimitedApi() = runBlocking {
        var apiCalls = 0
        val repo = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) HttpReply(200, manifestJson())
            else {
                apiCalls++
                HttpReply(403, "403 Forbidden (Rate Limit Exceeded)")
            }
        })
        val release = repo.fetchLatestRelease()
        assertNotNull(release)
        assertEquals("onefield/v1.0.8", release!!.tag)
        assertEquals(validSha, release.sha256)
        assertEquals(12345L, release.apkAsset()?.size)
        assertTrue(release.body!!.contains("新功能"))
        assertEquals(0, apiCalls)
    }

    @Test
    fun manifestOnlyReadsOwnAppKey() = runBlocking {
        val otherOnly = """
            {"schemaVersion":1,"apps":{"mystock":{"versionName":"9.0.0","tag":"mystock/v9.0.0","apkName":"MyStock.apk","apkUrl":"https://gitee.com/a.apk","sha256":"$validSha"}}}
        """.trimIndent()
        val apiBody = """[{"tag_name":"onefield/v1.0.9","assets":[{"name":"OneField-1.0.9-release.apk","browser_download_url":"https://gitee.com/onefield.apk"}]}]"""
        var apiCalls = 0
        val repo = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) HttpReply(200, otherOnly)
            else {
                apiCalls++
                HttpReply(200, apiBody)
            }
        })
        assertEquals("onefield/v1.0.9", repo.fetchLatestRelease()?.tag)
        assertEquals(1, apiCalls)
    }

    @Test
    fun untrustedManifestUrlBadShaBadNameAndSchemaFallBackToApi() = runBlocking {
        val badManifests = listOf(
            manifestJson(apkUrl = "https://evil.example.com/a.apk"),
            manifestJson(sha = "not-a-sha"),
            manifestJson(apkName = "../evil.apk"),
            manifestJson(apkName = "a/b.apk"),
            manifestJson(schema = 2),
        )
        for (badJson in badManifests) {
            var apiCalls = 0
            val repo = AppUpdateRepository(fetchText = { url ->
                if (url.contains("/raw/main/latest.json")) HttpReply(200, badJson)
                else {
                    apiCalls++
                    HttpReply(200, """[{"tag_name":"onefield/v1.0.9","assets":[{"name":"a.apk","browser_download_url":"https://gitee.com/a.apk"}]}]""")
                }
            })
            assertEquals("onefield/v1.0.9", repo.fetchLatestRelease()?.tag)
            assertTrue(apiCalls >= 1)
        }
        var httpFallbackCalls = 0
        val httpRepo = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) HttpReply(404, "404 Not Found")
            else {
                httpFallbackCalls++
                HttpReply(200, """[{"tag_name":"onefield/v1.0.10","assets":[]}]""")
            }
        })
        assertEquals("onefield/v1.0.10", httpRepo.fetchLatestRelease()?.tag)
        assertEquals(1, httpFallbackCalls)
    }

    @Test
    fun apiPrefixFilterDoesNotMixOtherAppsAndPaginates() = runBlocking {
        val requestedPages = mutableListOf<String>()
        val page1 = (1..100).joinToString(",", "[", "]") { """{"tag_name":"mystock/v9.0.$it","assets":[]}""" }
        val page2 = """[
            {"tag_name":"mystock/v99.0.0","assets":[]},
            {"tag_name":"hujrs/v88.0.0","assets":[]},
            {"tag_name":"onefield/v1.2.0","name":"OneField 1.2.0","body":"更新","assets":[{"name":"OneField-1.2.0-release.apk","browser_download_url":"https://gitee.com/scrip_shr/release/releases/download/onefield/v1.2.0/OneField-1.2.0-release.apk","size":999}]}
        ]""".trimIndent()
        val repo = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) {
                HttpReply(404, "404")
            } else {
                requestedPages.add(url)
                if (url.endsWith("&page=1")) HttpReply(200, page1) else HttpReply(200, page2)
            }
        })
        val release = repo.fetchLatestRelease()
        assertEquals("onefield/v1.2.0", release?.tag)
        assertEquals("OneField-1.2.0-release.apk", release?.apkName)
        assertEquals(null, release?.sha256)
        assertEquals(999L, release?.apkAsset()?.size)
        assertTrue(requestedPages.size == 2)
    }

    @Test
    fun apiExcludesPrereleaseAndBetaTags() = runBlocking {
        val body = """[
            {"tag_name":"onefield/v1.2.0","prerelease":false,"assets":[{"name":"a.apk","browser_download_url":"https://gitee.com/a.apk"}]},
            {"tag_name":"onefield/v1.3.0-beta.1","prerelease":false,"assets":[{"name":"b.apk","browser_download_url":"https://gitee.com/b.apk"}]},
            {"tag_name":"onefield/v1.4.0","prerelease":true,"assets":[{"name":"c.apk","browser_download_url":"https://gitee.com/c.apk"}]}
        ]""".trimIndent()
        val repo = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) HttpReply(404, "404")
            else HttpReply(200, body)
        })
        assertEquals("onefield/v1.2.0", repo.fetchLatestRelease()?.tag)
    }

    @Test
    fun emptyStableListReturnsNullTreatedAsLatest() = runBlocking {
        val repo = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) HttpReply(404, "404")
            else HttpReply(200, """[{"tag_name":"mystock/v9.0.0","assets":[]}]""")
        })
        val release = repo.fetchLatestRelease()
        assertNull(release)
        assertTrue(classifyUpdate(release, "1.0.0") is UpdateCheckResult.Latest)
    }

    @Test
    fun compareVersionsPrefixPaddingStableOverBeta() {
        assertTrue(compareVersions("v0.2.0", "0.1.9") > 0)
        assertTrue(compareVersions("0.1.0.1", "0.1.0") > 0)
        assertEquals(0, compareVersions("v0.1.0", "0.1.0"))
        assertEquals(0, compareVersions("onefield/v1.0", "1.0.0"))
        assertTrue(compareVersions("1.0.10", "1.0.5") > 0)
        assertTrue(compareVersions("onefield/v1.0.5", "1.0.5-beta.12") > 0)
        assertTrue(compareVersions("1.0.5-beta.12", "1.0.5") < 0)
        assertTrue(compareVersions("1.0.5-beta.13", "1.0.5-beta.12") > 0)
        assertEquals(0, compareVersions("1.0.5-beta.12", "1.0.5-beta.12"))
        assertTrue(compareVersions("1.0.6", "1.0.5-beta.12") > 0)
    }

    @Test
    fun rateLimitAndInaccessibleRepositoryMessages() = runBlocking {
        for (code in listOf(403, 429)) {
            val repo = AppUpdateRepository(fetchText = { url ->
                if (url.contains("/raw/main/latest.json")) HttpReply(404, "404")
                else HttpReply(code, "Rate Limit Exceeded")
            })
            try {
                repo.fetchLatestRelease()
                fail("expected IllegalStateException for $code")
            } catch (e: IllegalStateException) {
                assertEquals("检查更新繁忙，请稍后再试", e.message)
            }
        }
        val privateRepo = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) HttpReply(404, "404")
            else HttpReply(404, """{"message":"Not Found Project"}""")
        })
        try {
            privateRepo.fetchLatestRelease()
            fail("expected IllegalStateException for 404")
        } catch (e: IllegalStateException) {
            assertTrue(e.message!!.isNotBlank())
        }
        val otherError = AppUpdateRepository(fetchText = { url ->
            if (url.contains("/raw/main/latest.json")) HttpReply(404, "404")
            else HttpReply(500, "server error")
        })
        try {
            otherError.fetchLatestRelease()
            fail("expected IllegalStateException for 500")
        } catch (e: IllegalStateException) {
            assertEquals("检查更新失败（500）", e.message)
        }
    }

    @Test
    fun classifyUpdateAndShouldShowAutoBranches() {
        assertTrue(classifyUpdate(null, "1.0.0") is UpdateCheckResult.Latest)
        assertTrue(classifyUpdate(apiRelease("onefield/v1.0.0"), "1.0.0") is UpdateCheckResult.Latest)
        assertTrue(classifyUpdate(apiRelease("onefield/v0.9.0"), "1.0.0") is UpdateCheckResult.Latest)
        assertTrue(classifyUpdate(apiRelease("onefield/v1.1.0", withApk = false), "1.0.0") is UpdateCheckResult.MissingApk)
        assertTrue(classifyUpdate(apiRelease("onefield/v1.1.0", withApk = true), "1.0.0") is UpdateCheckResult.Available)

        assertFalse(shouldShowAutoUpdate("onefield/v1.2.0", "1.2.0"))
        assertTrue(shouldShowAutoUpdate("onefield/v1.2.0", "1.1.0"))
        assertTrue(shouldShowAutoUpdate("onefield/v1.2.0", ""))
    }

    @Test
    fun formatNotesGroupsAndBulletsAndEmptyFallback() {
        val input = "**新增**\n- 新功能A\n* 新功能B\n\n**优化**\n· 优化A · 优化B\n**修复**\n- 修复A"
        val formatted = formatReleaseNotes(input)
        assertFalse(formatted.contains("**"))
        assertEquals("【新增】\n· 新功能A\n· 新功能B\n【优化】\n· 优化A\n· 优化B\n【修复】\n· 修复A", formatted)
        assertEquals("本次版本暂无详细更新说明", formatReleaseNotes(null))
        assertEquals("本次版本暂无详细更新说明", formatReleaseNotes("   \n "))
    }

    @Test
    fun sha256KnownVectorAndHexCheck() {
        val digest = sha256HexOf(ByteArrayInputStream("abc".toByteArray(Charsets.UTF_8)))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", digest)
        assertTrue(isSha256Hex(validSha))
        assertFalse(isSha256Hex("g".repeat(64)))
        assertFalse(isSha256Hex("abc"))
    }

    private fun apiRelease(tag: String, withApk: Boolean = true) = com.yiyu.app.data.update.RemoteRelease(
        tag = tag,
        name = tag,
        body = null,
        createdAt = null,
        apkName = if (withApk) "OneField-release.apk" else "",
        apkUrl = if (withApk) "https://gitee.com/a.apk" else "",
        sizeBytes = null,
        sha256 = null,
    )
}
