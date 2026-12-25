package com.yiyu.app.data.update

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CookieJar
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.InputStream
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.TimeUnit

data class HttpReply(val code: Int, val body: String)

data class UpdateAsset(val name: String, val browserDownloadUrl: String, val size: Long?)

data class RemoteRelease(
    val tag: String,
    val name: String,
    val body: String?,
    val createdAt: String?,
    val apkName: String,
    val apkUrl: String,
    val sizeBytes: Long?,
    val sha256: String?,
)

fun RemoteRelease.apkAsset(): UpdateAsset? {
    if (apkName.isBlank() || apkUrl.isBlank() || !apkName.endsWith(".apk", ignoreCase = true)) return null
    return UpdateAsset(apkName, apkUrl, sizeBytes)
}

sealed interface UpdateCheckResult {
    data object Latest : UpdateCheckResult
    data class MissingApk(val release: RemoteRelease) : UpdateCheckResult
    data class Available(val release: RemoteRelease) : UpdateCheckResult
}

fun isSha256Hex(value: String): Boolean =
    value.length == 64 && value.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

fun compareVersions(candidate: String, current: String): Int {
    fun parts(value: String): Pair<List<Int>, Int?> {
        val normalized = value.trim().substringAfterLast('/').removePrefix("v").removePrefix("V")
        val base = normalized.substringBefore("-beta.").split('.').map { it.toIntOrNull() ?: 0 }
        val beta = normalized.substringAfter("-beta.", "").toIntOrNull()
        return base to beta
    }
    val (left, leftBeta) = parts(candidate)
    val (right, rightBeta) = parts(current)
    for (index in 0 until maxOf(left.size, right.size)) {
        val difference = left.getOrElse(index) { 0 } - right.getOrElse(index) { 0 }
        if (difference != 0) return difference
    }
    if (leftBeta == null && rightBeta != null) return 1
    if (leftBeta != null && rightBeta == null) return -1
    return (leftBeta ?: 0) - (rightBeta ?: 0)
}

fun versionLabelOfTag(tag: String): String =
    tag.trim().substringAfterLast('/').removePrefix("v").removePrefix("V")

fun shouldShowAutoUpdate(tag: String, ignoredVersionName: String, tagPrefix: String = "onefield/"): Boolean {
    val ver = tag.substringAfter(tagPrefix).removePrefix("v")
    return ver != ignoredVersionName
}

fun classifyUpdate(release: RemoteRelease?, currentVersion: String): UpdateCheckResult = when {
    release == null || compareVersions(release.tag, currentVersion) <= 0 -> UpdateCheckResult.Latest
    release.apkAsset() == null -> UpdateCheckResult.MissingApk(release)
    else -> UpdateCheckResult.Available(release)
}

fun sha256HexOf(input: InputStream): String {
    val digest = MessageDigest.getInstance("SHA-256")
    input.use { stream ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = stream.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
    }
    return digest.digest().joinToString("") { byte -> String.format(Locale.ROOT, "%02x", byte.toInt() and 0xFF) }
}

fun formatReleaseNotes(notes: String?): String {
    val text = notes?.trim().orEmpty()
    if (text.isEmpty()) return "本次版本暂无详细更新说明"
    val groups = setOf("新增", "优化", "修复", "其他")
    val inlineSplit = Regex("\\s+[·•]\\s+|\\s+-\\s+")
    val leadBullet = Regex("^(?:[-*•·])\\s*")
    val out = ArrayList<String>()
    for (rawLine in text.replace("\r\n", "\n").replace('\r', '\n').split('\n')) {
        val cleaned = rawLine.replace("**", "").trim()
        if (cleaned.isEmpty()) continue
        for (sub in cleaned.split(inlineSplit)) {
            val s = sub.trim()
            if (s.isEmpty()) continue
            val groupCandidate = s.trimEnd('：', ':').trim()
            val bareGroup = groupCandidate.removePrefix("【").removeSuffix("】")
            if (bareGroup in groups && (groupCandidate == bareGroup || groupCandidate == "【$bareGroup】")) {
                out.add("【$bareGroup】")
            } else {
                val item = s.replaceFirst(leadBullet, "").trim()
                if (item.isNotEmpty()) out.add("· $item")
            }
        }
    }
    return if (out.isEmpty()) "本次版本暂无详细更新说明" else out.joinToString("\n")
}

class AppUpdateRepository(
    private val fetchText: (suspend (url: String) -> HttpReply)? = null,
    private val appKey: String = "onefield",
    private val tagPrefix: String = "onefield/",
    private val manifestUrl: String = "https://gitee.com/scrip_shr/release/raw/main/latest.json",
    private val apiUrl: String = "https://gitee.com/api/v5/repos/scrip_shr/release/releases",
) {
    private val client by lazy {
        OkHttpClient.Builder()
            .cookieJar(CookieJar.NO_COOKIES)
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    private suspend fun get(url: String): HttpReply {
        val custom = fetchText
        if (custom != null) return custom(url)
        return withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "okhttp/4.12.0")
                .header("Accept", "application/json")
                .build()
            client.newCall(request).execute().use { response ->
                HttpReply(response.code, response.body?.string().orEmpty())
            }
        }
    }

    suspend fun fetchLatestRelease(): RemoteRelease? {
        runCatching { fetchFromManifest() }.getOrNull()?.let { return it }
        val releases = ArrayList<RemoteRelease>()
        var page = 1
        while (page <= 10) {
            val url = "$apiUrl?per_page=100&page=$page"
            val reply = get(url)
            if (reply.code == 404) {
                throw IllegalStateException("无法访问版本仓库，请确认 release 仓库可公开访问")
            }
            if (reply.code == 403 || reply.code == 429) {
                throw IllegalStateException("检查更新繁忙，请稍后再试")
            }
            if (reply.code != 200) throw IllegalStateException("检查更新失败（${reply.code}）")
            val array = JSONArray(reply.body)
            val count = array.length()
            for (i in 0 until count) {
                val o = array.optJSONObject(i) ?: continue
                val tag = o.optCleanText("tag_name").orEmpty()
                if (!tag.startsWith(tagPrefix) || o.optBoolean("prerelease", false) || tag.contains("-beta")) continue
                var asset: UpdateAsset? = null
                val assetsArr = o.optJSONArray("assets")
                if (assetsArr != null) {
                    for (j in 0 until assetsArr.length()) {
                        val a = assetsArr.optJSONObject(j) ?: continue
                        val aName = a.optCleanText("name").orEmpty()
                        val aUrl = a.optCleanText("browser_download_url").orEmpty()
                        if (aName.endsWith(".apk", ignoreCase = true) && aUrl.isNotBlank()) {
                            asset = UpdateAsset(aName, aUrl, a.optLongOrNull("size"))
                            break
                        }
                    }
                }
                val bodyText = o.optCleanText("body")?.takeIf { it.isNotBlank() }
                releases.add(
                    RemoteRelease(
                        tag = tag,
                        name = o.optCleanText("name")?.takeIf { it.isNotBlank() } ?: tag,
                        body = bodyText,
                        createdAt = o.optCleanText("created_at"),
                        apkName = asset?.name.orEmpty(),
                        apkUrl = asset?.browserDownloadUrl.orEmpty(),
                        sizeBytes = asset?.size,
                        sha256 = null,
                    ),
                )
            }
            if (count < 100) break
            page++
        }
        return releases.maxWithOrNull { left, right -> compareVersions(left.tag, right.tag) }
    }

    private suspend fun fetchFromManifest(): RemoteRelease? {
        val reply = get(manifestUrl)
        if (reply.code != 200) return null
        return runCatching { parseManifestBody(reply.body) }.getOrNull()
    }

    internal fun parseManifestBody(raw: String): RemoteRelease? {
        val root = JSONObject(raw)
        if (root.optInt("schemaVersion", -1) != 1) return null
        val apps = root.optJSONObject("apps") ?: return null
        val entry = apps.optJSONObject(appKey) ?: return null
        val sha = entry.optCleanText("sha256").orEmpty()
        val versionName = entry.optCleanText("versionName").orEmpty()
        val tag = entry.optCleanText("tag").orEmpty()
        if (!isSha256Hex(sha) || versionName.isBlank() || !tag.startsWith(tagPrefix)) return null
        val apkUrl = entry.optCleanText("apkUrl").orEmpty()
        val apkName = entry.optCleanText("apkName").orEmpty()
        if (!apkUrl.startsWith("https://gitee.com/") || apkName.isBlank() || '/' in apkName || '\\' in apkName || !apkName.endsWith(".apk")) {
            return null
        }
        return RemoteRelease(
            tag = tag,
            name = entry.optCleanText("name")?.takeIf { it.isNotBlank() } ?: tag,
            body = entry.optCleanText("notes")?.takeIf { it.isNotBlank() },
            createdAt = entry.optCleanText("publishedAt"),
            apkName = apkName,
            apkUrl = apkUrl,
            sizeBytes = entry.optLongOrNull("sizeBytes"),
            sha256 = sha.lowercase(Locale.ROOT),
        )
    }
}

private fun JSONObject.optCleanText(key: String): String? {
    if (!has(key) || isNull(key)) return null
    return optString(key, null)
}

private fun JSONObject.optLongOrNull(key: String): Long? {
    if (!has(key) || isNull(key)) return null
    return optLong(key)
}
