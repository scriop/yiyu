package com.yiyu.app.data

import android.content.Context
import com.yiyu.app.data.auth.CookieStore
import com.yiyu.app.data.auth.LocalCookieStore
import com.yiyu.app.data.parser.EspnParser
import com.yiyu.app.data.parser.HupuFeedParser
import com.yiyu.app.data.parser.HupuHtml
import com.yiyu.app.data.parser.HupuLiveParser
import com.yiyu.app.data.parser.HupuScheduleParser
import com.yiyu.app.data.parser.HupuThreadParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class HomeChannel(val id: String, val label: String)

data class MatchEspnOverlay(
    val eventId: String,
    val leaguePath: String,
    val preGameProb: PregameProb? = null,
    val liveHomePct: Double? = null,
    val homeLogo: String? = null,
    val awayLogo: String? = null,
)

data class EspnScoreboardEnrichment(
    val enrichedMatches: Map<String, MatchItem>,
    val baseOverlays: Map<String, MatchEspnOverlay>,
)

enum class MatchSportFilter(val label: String) {
    ALL("全部"), BASKET("篮球"), FOOTBALL("足球"), ESPORT("电竞")
}

private const val ALL_MATCHES_RESULT_TTL_MS: Long = 5 * 60_000L

class AppRepository(
    context: Context,
    private val cookieStore: CookieStore = LocalCookieStore(context),
) {
    private val appContext = context.applicationContext
    @Volatile
    var lastNetSuccessAtMs: Long = 0L
        private set
    val settingsStore = SettingsStore(appContext)
    private val diskCache = DiskCache(java.io.File(appContext.cacheDir, "hujrs_disk_cache_v2"), maxFiles = 300)
    private val matchDataCache = DiskCache(java.io.File(appContext.cacheDir, "match_data_cache"), maxFiles = 600)
    private val playerDataCache = DiskCache(java.io.File(appContext.cacheDir, "player_data_cache"), maxFiles = 800)
    private val preGameProbCache = PreGameProbCache(DiskCache(java.io.File(appContext.cacheDir, "pre_game_prob_v1")))
    val savedThreadsStore: SavedThreadsStore by lazy { SavedThreadsStore(DiskCache(java.io.File(appContext.cacheDir, "saved_threads_cache"))) }
    private val tradeCache = DiskCache(java.io.File(appContext.cacheDir, "trade_hub_cache"))
    private val playerTeamExtCache = DiskCache(java.io.File(appContext.cacheDir, "player_team_ext_cache"), maxFiles = 800)
    private val tradeTranslateCache = DiskCache(java.io.File(appContext.cacheDir, "trade_translate_cache"), maxFiles = 2000)
    private val tradePlayerNameCache = DiskCache(java.io.File(appContext.cacheDir, "trade_player_name_cache"), maxFiles = 2000)
    private val rosterBulkSyncMutex = Mutex()
    private val tradeTranslator = TradeTranslator(tradeTranslateCache) { chunk ->
        httpGet(
            "https://api.mymemory.translated.net/get?langpair=en|zh-CN&q=${URLEncoder.encode(chunk, "UTF-8")}",
            ua = ESPN_UA,
            referer = null,
            isHupu = false,
            connectTimeoutSec = 10,
            readTimeoutSec = 12,
        )
    }
    private val memoryCache = ConcurrentHashMap<String, Any>()
    private val previewExtraMemTtl = 10 * 60_000L

    private fun <T> memoryGet(key: String, ttlMs: Long): T? {
        val entry = memoryCache[key] as? Pair<*, *> ?: return null
        val ts = entry.first as? Long ?: return null
        if (System.currentTimeMillis() - ts >= ttlMs) return null
        @Suppress("UNCHECKED_CAST")
        return entry.second as? T
    }

    private fun <T> memoryPut(key: String, value: T) {
        memoryCache[key] = System.currentTimeMillis() to value
    }

    fun clearDataMemoryCache() {
        memoryCache.clear()
    }

    fun peekCachedNbaPlayerDetail(athleteId: String): NbaPlayerDetail? {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return null
        val key = NBA_PLAYER_DETAIL_CACHE_PREFIX + athleteId
        val fresh = runCatching {
            playerDataCache.readAnyAge(key)?.let { NbaDetailCacheCodec.playerDetailFromJson(it) }
        }.getOrNull()
        if (fresh != null) return fresh
        return runCatching {
            diskCache.readAnyAge(key)?.let { NbaDetailCacheCodec.playerDetailFromJson(it) }
        }.getOrNull()
    }
    private val hupuMutex = Mutex()
    private var lastHupuAt = 0L
    private val espnMutex = Mutex()
    private var lastEspnAt = 0L
    private val playerDictMutex = Mutex()
    val playerNameDictionary = PlayerNameDictionary(DiskCache(java.io.File(appContext.cacheDir, "player_cn_dict_cache")))

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    companion object {
        const val DESKTOP_UA =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
        const val MOBILE_UA =
            "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"

        const val HOME_FOLLOW_CHANNEL_ID = "follow"

        val HOME_CHANNELS = listOf(
            HomeChannel("follow", "关注"),
            HomeChannel("recommend", "推荐"),
            HomeChannel("hot", "热帖"),
            HomeChannel("gambia", "步行街"),
            HomeChannel("basketball", "篮球"),
            HomeChannel("esport", "电竞"),
            HomeChannel("digital", "数码"),
        )

        fun threadPageUrl(tid: String, page: Int): String {
            val cleanTid = tid.filter { it.isDigit() }
            if (cleanTid.isEmpty()) throw IllegalArgumentException("无效帖子 ID")
            val p = page.coerceAtLeast(1)
            return if (p == 1) "https://bbs.hupu.com/$cleanTid.html" else "https://bbs.hupu.com/$cleanTid-$p.html"
        }

        const val ESPN_UA = "okhttp/4.12.0"
        private const val NBA_PLAYER_DETAIL_CACHE_PREFIX = "nba_player_detail_model_v3_"
        private const val SHOT_POINTS_CACHE_TTL_MS = 30L * 24L * 3600L * 1000L

        private val ALLOWED_HOST_SUFFIXES = listOf(".hupu.com", ".hoopchina.com.cn", ".espn.com", ".espncdn.com")
        private val ALLOWED_EXACT_HOSTS = setOf("hupu.com", "hoopchina.com.cn", "espn.com", "api.mymemory.translated.net", "www.salaryswish.com")
        private val SCHEDULE_BUSINESS_IDS = setOf("nba", "epl", "cba", "lol", "lpl")
        private val ESPN_LEAGUES = setOf("basketball/nba", "soccer/eng.1")
        val ALLOWED_ATHLETE_SORTS = setOf(
            "offensive.avgPoints",
            "general.avgRebounds",
            "offensive.avgAssists",
            "defensive.avgSteals",
            "defensive.avgBlocks",
            "offensive.avgThreePointFieldGoalsMade",
            "offensive.fieldGoalPct",
            "offensive.threePointFieldGoalPct",
            "offensive.freeThrowPct",
            "general.avgMinutes",
        )
    }

    private fun isAllowedUrl(url: String): Boolean {
        val lower = url.lowercase()
        if (!lower.startsWith("https://")) return false
        val host = runCatching { url.toHttpUrlOrNull()?.host }.getOrNull() ?: return false
        return host in ALLOWED_EXACT_HOSTS || ALLOWED_HOST_SUFFIXES.any { host.endsWith(it) }
    }

    private suspend fun httpGet(
        url: String,
        ua: String = DESKTOP_UA,
        referer: String? = null,
        isHupu: Boolean = true,
        connectTimeoutSec: Long = 12,
        readTimeoutSec: Long = 15,
        accept: String? = null,
    ): String? = withContext(Dispatchers.IO) {
        if (!isAllowedUrl(url)) return@withContext null
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", ua)
            .header("Accept-Language", "zh-CN,zh;q=0.9")
        if (referer != null) reqBuilder.header("Referer", referer)
        if (accept != null) reqBuilder.header("Accept", accept)
        val host = url.toHttpUrlOrNull()?.host ?: return@withContext null
        cookieStore.cookieHeaderFor(host)?.let { reqBuilder.header("Cookie", it) }

        val mutex = if (isHupu) hupuMutex else espnMutex
        val gapMs = if (isHupu) 120L else 180L

        val callClient = if (connectTimeoutSec != 12L || readTimeoutSec != 15L) {
            client.newBuilder()
                .connectTimeout(connectTimeoutSec, TimeUnit.SECONDS)
                .readTimeout(readTimeoutSec, TimeUnit.SECONDS)
                .build()
        } else client

        for (attempt in 0..1) {
            mutex.withLock {
                val now = System.currentTimeMillis()
                val last = if (isHupu) lastHupuAt else lastEspnAt
                val wait = gapMs - (now - last)
                if (wait > 0) kotlinx.coroutines.delay(wait)
                if (isHupu) lastHupuAt = System.currentTimeMillis() else lastEspnAt = System.currentTimeMillis()
            }

            try {
                val outcome = callClient.newCall(reqBuilder.build()).execute().use { resp ->
                    val code = resp.code
                    val bodyText = if (resp.isSuccessful) resp.body?.string() else null
                    Triple(code, resp.isSuccessful, bodyText)
                }
                if (outcome.second) {
                    lastNetSuccessAtMs = System.currentTimeMillis()
                    return@withContext outcome.third
                }
                if (!isHupu && (outcome.first == 403 || outcome.first == 429) && attempt == 0) {
                    kotlinx.coroutines.delay(600L)
                    continue
                }
                android.util.Log.w("HttpGet", "HTTP ${outcome.first} for $url")
                return@withContext null
            } catch (ce: kotlinx.coroutines.CancellationException) {
                throw ce
            } catch (e: Exception) {
                android.util.Log.w("HttpGet", "GET error attempt=$attempt for $url: ${e.javaClass.simpleName}: ${e.message}")
                if (attempt == 0) {
                    kotlinx.coroutines.delay(300L)
                    continue
                }
            }
        }
        return@withContext null
    }

    private fun cachedFeed(key: String, maxAgeMs: Long): List<FeedItem>? {
        (memoryCache[key] as? Pair<Long, List<FeedItem>>)?.let { (ts, list) ->
            if (System.currentTimeMillis() - ts < maxAgeMs) return list
        }
        val raw = diskCache.read(key, maxAgeMs) ?: return null
        return parseFeedCache(raw)?.also { memoryCache[key] = System.currentTimeMillis() to it }
    }

    private fun parseFeedCache(raw: String): List<FeedItem>? = runCatching {
        val arr = org.json.JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            FeedItem(
                tid = o.optString("tid"),
                title = o.optString("title"),
                excerpt = if (o.isNull("excerpt")) null else o.optString("excerpt"),
                coverUrl = if (o.isNull("cover")) null else o.optString("cover"),
                lights = o.optInt("lights"),
                replies = o.optInt("replies"),
                boardName = o.optString("board"),
                authorName = if (o.isNull("author")) null else o.optString("author"),
                avatarUrl = if (o.isNull("avatar")) null else o.optString("avatar"),
                tag = if (o.isNull("tag")) null else o.optString("tag"),
            )
        }
    }.getOrNull()

    private fun writeFeedCache(key: String, items: List<FeedItem>) {
        memoryCache[key] = System.currentTimeMillis() to items
        val arr = org.json.JSONArray()
        for (it in items.take(80)) {
            arr.put(
                org.json.JSONObject()
                    .put("tid", it.tid).put("title", it.title)
                    .put("excerpt", it.excerpt ?: org.json.JSONObject.NULL)
                    .put("cover", it.coverUrl ?: org.json.JSONObject.NULL)
                    .put("lights", it.lights).put("replies", it.replies)
                    .put("board", it.boardName)
                    .put("author", it.authorName ?: org.json.JSONObject.NULL)
                    .put("avatar", it.avatarUrl ?: org.json.JSONObject.NULL)
                    .put("tag", it.tag ?: org.json.JSONObject.NULL)
            )
        }
        diskCache.write(key, arr.toString())
    }

    suspend fun cachedHomeFeed(channelId: String): List<FeedItem>? = withContext(Dispatchers.IO) {
        cachedFeed("feed_$channelId", 3 * 60_000L) ?: run {
            val raw = diskCache.readAnyAge("feed_$channelId") ?: return@run null
            parseFeedCache(raw)
        }
    }

    suspend fun fetchHomeFeed(channelId: String): Result<List<FeedItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val items: List<FeedItem> = when (channelId) {
                "hot" -> {
                    val json = httpGet(
                        "https://m.hupu.com/api/v2/bbs/walkingStreet/threads?page=1&cursor=",
                        ua = MOBILE_UA,
                        referer = "https://m.hupu.com/gambia",
                    ) ?: error("网络请求失败")
                    HupuFeedParser.parseWalkingStreet(json).items
                }
                else -> {
                    val path = when (channelId) {
                        "recommend" -> "/"
                        "gambia" -> "/all-gambia"
                        "basketball" -> "/all-nba"
                        "esport" -> "/all-lol"
                        "digital" -> "/all-digital"
                        else -> "/"
                    }
                    val html = httpGet(
                        "https://bbs.hupu.com$path",
                        referer = "https://bbs.hupu.com/",
                    ) ?: error("网络请求失败")
                    val parsed = HupuFeedParser.parseBoardThreads(html)
                    if (parsed.isEmpty()) error("暂无帖子数据") else parsed
                }
            }
            if (items.isEmpty()) error("暂无帖子数据")
            writeFeedCache("feed_$channelId", items)
            items
        }
    }

    suspend fun loadTopicFeed(url: String): Result<List<FeedItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val safePath = when {
                url.startsWith("https://bbs.hupu.com/") -> url.removePrefix("https://bbs.hupu.com")
                url.startsWith("/") -> url
                else -> error("非法板块地址")
            }
            val cacheKey = "topic_${safePath.hashCode()}"
            val html = httpGet("https://bbs.hupu.com$safePath", referer = "https://bbs.hupu.com/")
                ?: run {
                    val stale = diskCache.readAnyAge(cacheKey)
                    return@runCatching stale?.let { HupuFeedParser.parseTopicThreads(it).second }
                        ?: error("网络请求失败")
                }
            diskCache.write(cacheKey, html)
            HupuFeedParser.parseTopicThreads(html).second
        }
    }

    suspend fun loadCategories(forceRefresh: Boolean = false): List<BoardCategory> = withContext(Dispatchers.IO) {
        val key = "categories_v1"
        if (!forceRefresh) {
            diskCache.read(key, 30 * 60_000L)?.let { HupuFeedParser.parseCategories(it).takeIf { c -> c.isNotEmpty() }?.let { return@withContext it } }
        }
        val html = httpGet("https://bbs.hupu.com/all-gambia", referer = "https://bbs.hupu.com/")
        if (html != null) {
            val cats = HupuFeedParser.parseCategories(html)
            if (cats.isNotEmpty()) {
                diskCache.write(key, html)
                return@withContext cats
            }
        }
        diskCache.readAnyAge(key)?.let { HupuFeedParser.parseCategories(it) } ?: emptyList()
    }

    suspend fun loadThreadDetail(tid: String, forceRefresh: Boolean = false, page: Int = 1): Result<ThreadDetail> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTid = tid.filter { it.isDigit() }
            if (cleanTid.isEmpty()) error("无效帖子 ID")
            val p = page.coerceAtLeast(1)
            val key = if (p == 1) "thread_$cleanTid" else "thread_${cleanTid}_p$p"
            if (!forceRefresh) {
                diskCache.read(key, 5 * 60_000L)?.let { cachedHtml ->
                    HupuThreadParser.parseThreadDetail(cachedHtml)?.let { return@runCatching it }
                }
            }
            val html = httpGet(
                threadPageUrl(cleanTid, p),
                referer = if (p == 1) "https://bbs.hupu.com/" else threadPageUrl(cleanTid, 1),
            )
            if (html != null) {
                val parsed = HupuThreadParser.parseThreadDetail(html)
                if (parsed != null) {
                    diskCache.write(key, html)
                    return@runCatching parsed
                }
                android.util.Log.w("HttpGet", "parseThreadDetail null for tid=$cleanTid page=$p htmlLen=${html.length}")
            }
            diskCache.readAnyAge(key)?.let { HupuThreadParser.parseThreadDetail(it) }
                ?: error("帖子加载失败，请稍后重试")
        }
    }

    suspend fun loadFloorReplies(tid: String, pid: String, maxpid: String? = null): Result<Pair<List<FloorSubReply>, String?>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanTid = tid.filter { it.isDigit() }
            val cleanPid = pid.filter { it.isDigit() }
            val cleanMaxpid = maxpid?.filter { it.isDigit() }.orEmpty()
            if (cleanTid.isEmpty() || cleanPid.isEmpty()) throw IllegalArgumentException("无效 ID")
            val url = "https://m.hupu.com/api/v2/bbs-reply-detail/$cleanTid-$cleanPid" +
                if (cleanMaxpid.isNotEmpty()) "?maxpid=$cleanMaxpid" else ""
            val raw = httpGet(
                url,
                ua = DESKTOP_UA,
                referer = "https://m.hupu.com/bbs/$cleanTid.html",
                isHupu = true,
                accept = "application/json, text/plain, */*",
            ) ?: error("网络请求失败")
            HupuThreadParser.parseFloorReplies(raw)
        }
    }

    suspend fun searchThreads(query: String): Result<List<FeedItem>> = withContext(Dispatchers.IO) {
        runCatching {
            val q = query.trim()
            if (q.isEmpty()) return@runCatching emptyList()
            val enc = URLEncoder.encode(q, "UTF-8")
            val html = httpGet(
                "https://bbs.hupu.com/search?sortby=general&page=1&q=$enc",
                referer = "https://bbs.hupu.com/",
            ) ?: error("搜索请求失败")
            HupuFeedParser.parseSearch(html)
        }
    }

    private suspend fun loadScheduleRaw(businessId: String, forceRefresh: Boolean): String? {
        val key = "sched_$businessId"
        if (!forceRefresh) {
            matchDataCache.read(key, 120_000L)?.let { return it }
        }
        if (businessId !in SCHEDULE_BUSINESS_IDS) return null
        val url = "https://match-api.hupu.com/1/8.2.10/matchallapi/bff/standard/getScheduleListByTagForH5" +
            "?businessType=common&datasource=navigation&businessId=$businessId"
        val raw = httpGet(url, referer = "https://bbs.hupu.com/")
        if (raw != null && raw.trimStart().startsWith("{")) {
            matchDataCache.write(key, raw)
            return raw
        }
        return matchDataCache.readAnyAge(key)
    }

    suspend fun loadAllMatches(forceRefresh: Boolean = false): Result<List<MatchItem>> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            val cached = memoryGet<List<MatchItem>>("all_matches_parsed_result", ALL_MATCHES_RESULT_TTL_MS)
            if (!cached.isNullOrEmpty()) return@withContext Result.success(cached)
        }
        runCatching {
            val ids = listOf("nba", "epl", "cba", "lol")
            val raws = ids.map { id -> async { loadScheduleRaw(id, forceRefresh) } }.map { it.await() }
            val all = ArrayList<MatchItem>()
            for (r in raws) {
                if (r.isNullOrBlank()) continue
                for ((_, list) in HupuScheduleParser.parseScheduleDays(r)) {
                    all.addAll(list)
                }
            }
            val distinct = all.distinctBy { it.matchId }.sortedBy { it.startTimeMs }
            if (distinct.isEmpty()) {
                error("赛程加载失败")
            } else {
                memoryPut("all_matches_parsed_result", distinct)
                prewarmTeamLogos(distinct)
                distinct
            }
        }
    }

    fun peekAllMatchesMemory(): List<MatchItem> =
        memoryGet<List<MatchItem>>("all_matches_parsed_result", ALL_MATCHES_RESULT_TTL_MS).orEmpty()

    suspend fun loadNbaTransactions(forceRefresh: Boolean = false): Result<List<TradeHubEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val memKey = "trade_tx_raw_v1"
            val diskKey = "tx_json_v1"
            val playerCn: (String) -> String? = { en -> runCatching { playerCnFor(en) }.getOrNull() }
            if (!forceRefresh) {
                memoryGet<String>(memKey, 60_000L)?.let { return@runCatching TradeHubLogic.parseTransactions(it, playerCn) }
                tradeCache.read(diskKey, 120_000L)?.let { return@runCatching TradeHubLogic.parseTransactions(it, playerCn) }
            }
            val baseUrl = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/transactions?limit=100"
            val cal = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("Asia/Shanghai"))
            val curYr = cal.get(java.util.Calendar.YEAR)
            var raw: String? = null
            for (yr in listOf(curYr, curYr - 1)) {
                val url = "$baseUrl&dates=$yr&page=1"
                val rawTry = httpGet(
                    url,
                    ua = ESPN_UA,
                    referer = "https://www.espn.com/",
                    isHupu = false,
                    connectTimeoutSec = 10,
                    readTimeoutSec = 15,
                )
                val hasItems = rawTry != null && runCatching {
                    val arr = org.json.JSONObject(rawTry).optJSONArray("transactions")
                    arr != null && arr.length() > 0
                }.getOrDefault(false)
                if (hasItems) {
                    raw = rawTry
                    break
                }
            }
            val valid = raw != null && raw.trimStart().startsWith("{") &&
                runCatching { org.json.JSONObject(raw).has("transactions") }.getOrDefault(false)
            if (raw != null && valid) {
                memoryPut(memKey, raw)
                tradeCache.write(diskKey, raw)
                return@runCatching TradeHubLogic.parseTransactions(raw, playerCn)
            }
            val staleRaw = tradeCache.readAnyAge(diskKey)
            val staleValid = staleRaw != null && runCatching { org.json.JSONObject(staleRaw).has("transactions") }.getOrDefault(false)
            if (staleRaw != null && staleValid) {
                return@runCatching TradeHubLogic.parseTransactions(staleRaw, playerCn)
            }
            error("交易数据加载失败")
        }
    }

    suspend fun loadShamsShortstops(forceRefresh: Boolean = false): Result<List<TradeHubEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            val memKey = "trade_shams_raw_v1"
            val diskKey = "shams_json_v1"
            if (!forceRefresh) {
                memoryGet<String>(memKey, 60_000L)?.let { return@runCatching TradeHubLogic.parseShams(it) }
                tradeCache.read(diskKey, 120_000L)?.let { return@runCatching TradeHubLogic.parseShams(it) }
            }
            val url = okhttp3.HttpUrl.Builder()
                .scheme("https")
                .host("site.web.api.espn.com")
                .addPathSegments("apis/v2/flex")
                .addQueryParameter("contentorigin", "espn")
                .addQueryParameter("contributor", "shams-charania")
                .addQueryParameter("defaultsort", "")
                .addQueryParameter("enable", "peers")
                .addQueryParameter("lang", "en")
                .addQueryParameter("limit", "30")
                .addQueryParameter("logosize", "")
                .addQueryParameter("pubkey", "contributor-page")
                .addQueryParameter("region", "us")
                .addQueryParameter("content", "shortstop")
                .build()
                .toString()
            val raw = httpGet(
                url,
                ua = ESPN_UA,
                referer = null,
                isHupu = false,
                connectTimeoutSec = 10,
                readTimeoutSec = 12,
            )
            val valid = raw != null && raw.trimStart().startsWith("{") &&
                runCatching { org.json.JSONObject(raw).has("columns") }.getOrDefault(false)
            if (raw != null && valid) {
                memoryPut(memKey, raw)
                tradeCache.write(diskKey, raw)
                TradeHubLogic.parseShams(raw)
            } else {
                error("Shams 数据加载失败")
            }
        }
    }

    suspend fun loadNbaInjuriesHub(forceRefresh: Boolean = false): Result<List<NbaInjuryTeamGroup>> = withContext(Dispatchers.IO) {
        runCatching {
            val memKey = "nba_injuries_hub_v1"
            val diskKey = "nba_injuries_hub_raw_v1"
            val parse: (String) -> List<NbaInjuryTeamGroup> = { raw ->
                parseInjuriesHub(raw) { en -> runCatching { playerCnFor(en) }.getOrNull() }
            }
            if (!forceRefresh) {
                memoryGet<String>(memKey, 60_000L)?.let { return@runCatching parse(it) }
                playerTeamExtCache.read(diskKey, 30 * 60_000L)?.let { return@runCatching parse(it) }
            }
            val url = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/injuries"
            val raw = httpGet(
                url,
                ua = ESPN_UA,
                referer = "https://www.espn.com/",
                isHupu = false,
                connectTimeoutSec = 10,
                readTimeoutSec = 12,
            )
            val valid = raw != null && raw.trimStart().startsWith("{") &&
                runCatching { org.json.JSONObject(raw).has("injuries") }.getOrDefault(false)
            if (raw != null && valid) {
                memoryPut(memKey, raw)
                playerTeamExtCache.write(diskKey, raw)
                parse(raw)
            } else {
                playerTeamExtCache.readAnyAge(diskKey)?.let { old -> return@runCatching parse(old) }
                error("伤病数据加载失败")
            }
        }
    }

    suspend fun loadNbaScoreboardEventsForResultCheck(dateStr: String): List<EspnEvent> = withContext(Dispatchers.IO) {
        if (dateStr.length != 8 || !dateStr.all { it.isDigit() }) return@withContext emptyList()
        val url = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard?dates=$dateStr"
        val raw = try {
            httpGet(
                url,
                ua = ESPN_UA,
                referer = "https://www.espn.com/",
                isHupu = false,
                connectTimeoutSec = 6,
                readTimeoutSec = 8,
            )
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (e: Exception) {
            null
        }
        if (raw != null && raw.trimStart().startsWith("{")) {
            runCatching { EspnParser.parseScoreboard(raw, "basketball/nba") }.getOrDefault(emptyList())
        } else {
            emptyList()
        }
    }

    suspend fun translateTradeText(text: String): String? = withContext(Dispatchers.IO) {
        tradeTranslator.translate(text)
    }

    suspend fun findScheduledMatchForReminder(matchId: String, leaguePath: String?): MatchItem? = withContext(Dispatchers.IO) {
        if (matchId.isBlank()) return@withContext null
        val preferred = when {
            leaguePath == "basketball/nba" -> listOf("nba")
            leaguePath == "soccer/eng.1" -> listOf("epl")
            leaguePath != null && leaguePath.contains("basketball") -> listOf("cba")
            else -> emptyList()
        }
        val businessIds = (preferred + listOf("nba", "epl", "cba", "lol")).distinct()
        for (biz in businessIds) {
            val raw = runCatching { loadScheduleRaw(biz, forceRefresh = true) }.getOrNull() ?: continue
            val hit = HupuScheduleParser.parseScheduleDays(raw)
                .flatMap { it.second }
                .firstOrNull { it.matchId == matchId }
            if (hit != null) return@withContext hit
        }
        null
    }

    private fun prewarmTeamLogos(matches: List<MatchItem>) {
        val entries = ArrayList<Pair<String, String?>>()
        for (m in matches) {
            m.home.logoUrl?.takeIf { it.isNotBlank() }?.let { entries.add(it to m.home.name) }
            m.away.logoUrl?.takeIf { it.isNotBlank() }?.let { entries.add(it to m.away.name) }
        }
        TeamLogoCache.warm(appContext, entries, refreshExisting = false)
    }

    private fun epochToEtDateString(ms: Long): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        sdf.timeZone = TimeZone.getTimeZone("America/New_York")
        return sdf.format(Date(ms))
    }

    suspend fun loadNbaStandingsMap(): Map<String, EspnTeamStanding> = withContext(Dispatchers.IO) {
        val key = "nba_standings_v1"
        matchDataCache.read(key, 6 * 3600_000L)?.let { cached ->
            EspnParser.parseStandings(cached).takeIf { it.isNotEmpty() }?.let { return@withContext it }
        }
        val raw = httpGet(
            "https://site.web.api.espn.com/apis/v2/sports/basketball/nba/standings",
            ua = ESPN_UA,
            isHupu = false,
        ) ?: httpGet(
            "https://site.api.espn.com/apis/site/v2/sports/basketball/nba/standings",
            ua = ESPN_UA,
            isHupu = false,
        )
        if (raw != null) {
            val parsed = EspnParser.parseStandings(raw)
            if (parsed.isNotEmpty()) {
                matchDataCache.write(key, raw)
                return@withContext parsed
            }
        }
        matchDataCache.readAnyAge(key)?.let { EspnParser.parseStandings(it) } ?: emptyMap()
    }

    suspend fun loadEspnScoreboardForNba(
        hupuNbaMatches: List<MatchItem>,
        forceRefresh: Boolean = false,
    ): EspnScoreboardEnrichment = withContext(Dispatchers.IO) {
        val nbaOnly = hupuNbaMatches.filter { MatchFilterLogic.isNbaMatch(it) }
        if (nbaOnly.isEmpty()) return@withContext EspnScoreboardEnrichment(emptyMap(), emptyMap())

        val standingsDeferred = async { runCatching { loadNbaStandingsMap() }.getOrDefault(emptyMap()) }
        val etDates = nbaOnly.map { epochToEtDateString(it.startTimeMs) }.distinct().take(4)

        val boardLists = etDates.chunked(3).flatMap { batch ->
            batch.map { d ->
                async { runCatching { fetchNbaScoreboardByEtDate(d, forceRefresh) }.getOrDefault(emptyList()) }
            }.map { it.await() }
        }
        val allEspn = boardLists.flatten().distinctBy { it.eventId }
        if (allEspn.isEmpty()) return@withContext EspnScoreboardEnrichment(emptyMap(), emptyMap())

        val standings = standingsDeferred.await()
        val enriched = LinkedHashMap<String, MatchItem>()
        val overlays = LinkedHashMap<String, MatchEspnOverlay>()
        for (m in nbaOnly) {
            val ev = MatchMatcher.matchOne(m, allEspn) ?: continue
            enriched[m.matchId] = EspnMatchMapping.applyEspnToMatch(m, ev, standings)
            overlays[m.matchId] = MatchEspnOverlay(
                eventId = ev.eventId,
                leaguePath = "basketball/nba",
                homeLogo = ev.homeLogo ?: m.home.logoUrl,
                awayLogo = ev.awayLogo ?: m.away.logoUrl,
            )
        }
        return@withContext EspnScoreboardEnrichment(enriched, overlays)
    }

    private suspend fun fetchNbaScoreboardByEtDate(dateStr: String, forceRefresh: Boolean): List<EspnEvent> {
        val cacheKey = "espn_sb_v3_basketball/nba_$dateStr"
        val cached = if (!forceRefresh) matchDataCache.read(cacheKey, 45_000L) else null
        if (cached != null) {
            val parsed = EspnParser.parseScoreboard(cached, "basketball/nba")
            if (parsed.isNotEmpty()) return parsed
        }
        val url = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/scoreboard?dates=$dateStr"
        val raw = httpGet(
            url,
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        ) ?: httpGet(
            url.replace("site.web.api.espn.com", "site.api.espn.com"),
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        )
        val parsed = if (raw != null) EspnParser.parseScoreboard(raw, "basketball/nba") else emptyList()
        if (parsed.isNotEmpty()) {
            matchDataCache.write(cacheKey, raw!!)
            return parsed
        }
        val stale = matchDataCache.readAnyAge(cacheKey)
        return if (stale != null) {
            val p2 = EspnParser.parseScoreboard(stale, "basketball/nba")
            if (p2.isNotEmpty()) p2 else emptyList()
        } else {
            emptyList()
        }
    }

    suspend fun loadNbaPlayerDetail(
        athleteId: String,
        forceRefresh: Boolean = false,
    ): NbaPlayerDetail? = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return@withContext null
        val key = NBA_PLAYER_DETAIL_CACHE_PREFIX + athleteId
        val ttl = 2 * 3_600_000L
        if (!forceRefresh) {
            playerDataCache.read(key, ttl)?.let { NbaDetailCacheCodec.playerDetailFromJson(it) }?.let { return@withContext it }
        }
        val old = playerDataCache.readAnyAge(key)?.let { NbaDetailCacheCodec.playerDetailFromJson(it) }
        val baseUrl = "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/$athleteId"

        val (rawBase, rawStats, rawLog) = coroutineScope {
            val d1 = async {
                httpGet(baseUrl, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
                    ?: httpGet(baseUrl.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            }
            val d2 = async {
                val u = "$baseUrl/stats?seasontype=2"
                httpGet(u, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
                    ?: httpGet(u.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            }
            val d3 = async {
                val u = "$baseUrl/gamelog"
                httpGet(u, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
                    ?: httpGet(u.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            }
            Triple(d1.await(), d2.await(), d3.await())
        }

        val fetchedProfile = rawBase?.let { EspnParser.parseNbaPlayerProfile(it) }
        val fetchedAvg = rawStats?.let { EspnParser.parseNbaPlayerSeasonAverages(it) }
        val fetchedLog = rawLog?.let { EspnParser.parseNbaPlayerGameLog(it, limit = 20) }
        val fetchedRanks = rawBase?.let { EspnParser.parseNbaPlayerAveragesRanks(it) }
        val fetchedCareer = rawStats?.let { EspnParser.parseNbaPlayerCareerSeasons(it) }

        val mergedProfile = fetchedProfile ?: old?.profile
        val mergedAvg = if (fetchedAvg != null && fetchedAvg.stats.isNotEmpty()) fetchedAvg else (old?.averages ?: NbaPlayerSeasonAverages())
        val mergedLog = if (!fetchedLog.isNullOrEmpty()) fetchedLog else (old?.recentGames ?: emptyList())
        val coreYear = rawStats?.let { EspnParser.nbaSeasonYearForStats(it) } ?: 0
        val coreRanks = if (coreYear > 0) loadPlayerCoreRanksMap(athleteId, coreYear, forceRefresh) else emptyMap()
        val baseRanks = if (!fetchedRanks.isNullOrEmpty()) fetchedRanks else (old?.averagesRanks ?: emptyMap())
        val mergedRanks = baseRanks + coreRanks
        val mergedCareer = if (!fetchedCareer.isNullOrEmpty()) fetchedCareer else (old?.careerSeasons ?: emptyList())

        val result = NbaPlayerDetail(
            profile = mergedProfile,
            averages = mergedAvg,
            recentGames = mergedLog,
            averagesRanks = mergedRanks,
            careerSeasons = mergedCareer,
        )
        val hasAny = mergedProfile != null || mergedAvg.stats.isNotEmpty() || mergedLog.isNotEmpty() || mergedCareer.isNotEmpty()
        if (!hasAny) return@withContext old
        val hasFresh = fetchedProfile != null || (fetchedAvg != null && fetchedAvg.stats.isNotEmpty()) ||
            !fetchedLog.isNullOrEmpty() || !fetchedRanks.isNullOrEmpty() || !fetchedCareer.isNullOrEmpty()
        if (hasFresh || old == null) {
            playerDataCache.write(key, NbaDetailCacheCodec.playerDetailToJson(result))
        }
        result
    }

    private suspend fun loadPlayerCoreRanksMap(
        athleteId: String,
        seasonYear: Int,
        forceRefresh: Boolean,
    ): Map<String, Int> {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() } || seasonYear <= 0) return emptyMap()
        val key = "nba_player_core_ranks_v1_${athleteId}_$seasonYear"
        if (!forceRefresh) {
            diskCache.read(key, 2 * 3600_000L)?.let { raw ->
                NbaDetailCacheCodec.ranksFromJson(raw).takeIf { it.isNotEmpty() }?.let { return it }
            }
        }
        val url = "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/$seasonYear/types/2/athletes/$athleteId/statistics?lang=en&region=us"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 10, readTimeoutSec = 12)
        val parsed = raw?.let { EspnParser.parseNbaPlayerCoreRanks(it) }.orEmpty()
        if (parsed.isNotEmpty()) {
            diskCache.write(key, NbaDetailCacheCodec.ranksToJson(parsed))
            return parsed
        }
        return diskCache.readAnyAge(key)?.let { NbaDetailCacheCodec.ranksFromJson(it) } ?: emptyMap()
    }

    suspend fun loadPlayerShotPoints(
        athleteId: String,
        eventId: String,
        forceRefresh: Boolean = false,
    ): List<ShotPoint> = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || eventId.isBlank() || !athleteId.all { it.isDigit() } || !eventId.all { it.isDigit() }) {
            return@withContext emptyList()
        }
        val key = "player_shot_pts_v1_${athleteId}_${eventId}"
        if (!forceRefresh) {
            val cachedRaw = diskCache.read(key, SHOT_POINTS_CACHE_TTL_MS)
            if (cachedRaw != null && cachedRaw.trimStart().startsWith("[")) {
                return@withContext NbaDetailCacheCodec.shotPointsFromJson(cachedRaw)
            }
        }
        val summaryUrl = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/summary?event=$eventId"
        val raw = httpGet(summaryUrl, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(summaryUrl.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val parsed = runCatching { EspnParser.parsePlayerShotsFromSummary(raw, athleteId) }.getOrDefault(emptyList())
            diskCache.write(key, NbaDetailCacheCodec.shotPointsToJson(parsed))
            return@withContext parsed
        }
        diskCache.readAnyAge(key)?.takeIf { it.trimStart().startsWith("[") }?.let {
            NbaDetailCacheCodec.shotPointsFromJson(it)
        } ?: emptyList()
    }

    suspend fun loadTeamRosterBundle(
        espnTeamId: String,
        forceRefresh: Boolean = false,
    ): TeamRosterBundle = withContext(Dispatchers.IO) {
        if (espnTeamId.isBlank() || !espnTeamId.all { it.isDigit() }) return@withContext TeamRosterBundle()
        val key = "nba_team_roster_bundle_v1_$espnTeamId"
        if (!forceRefresh) {
            diskCache.read(key, 6 * 3600_000L)?.let { NbaDetailCacheCodec.rosterBundleFromJson(it) }?.let {
                if (it.players.isNotEmpty()) return@withContext it
            }
        }
        val url = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/teams/$espnTeamId/roster"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val parsed = EspnParser.parseNbaTeamRosterBundle(raw)
            if (parsed.players.isNotEmpty()) {
                diskCache.write(key, NbaDetailCacheCodec.rosterBundleToJson(parsed))
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(key)?.let { NbaDetailCacheCodec.rosterBundleFromJson(it) } ?: TeamRosterBundle()
    }

    suspend fun loadNbaTeamRoster(
        espnTeamId: String,
        forceRefresh: Boolean = false,
    ): List<NbaRosterPlayer> = loadTeamRosterBundle(espnTeamId, forceRefresh).players

    suspend fun loadPlayerSeasonAverages(
        athleteId: String,
        forceRefresh: Boolean = false,
    ): NbaPlayerSeasonAverages = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return@withContext NbaPlayerSeasonAverages()
        val key = "nba_player_season_avg_v1_$athleteId"
        if (!forceRefresh) {
            readCachedPlayerSeasonAverages(athleteId)?.let { cached ->
                diskCache.write(key, NbaDetailCacheCodec.averagesToJson(cached))
                return@withContext cached
            }
        }
        val url = "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/$athleteId/stats?seasontype=2"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val parsed = EspnParser.parseNbaPlayerSeasonAverages(raw)
            if (parsed.stats.isNotEmpty()) {
                diskCache.write(key, NbaDetailCacheCodec.averagesToJson(parsed))
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(key)?.let { NbaDetailCacheCodec.averagesFromJson(it) }?.takeIf { it.stats.isNotEmpty() }
            ?: (readCachedPlayerSeasonAverages(athleteId) ?: NbaPlayerSeasonAverages())
    }

    fun readCachedPlayerSeasonAverages(athleteId: String, includeAnyAge: Boolean = false): NbaPlayerSeasonAverages? {
        if (athleteId.isBlank()) return null
        val key = "nba_player_season_avg_v1_$athleteId"
        val raw = if (includeAnyAge) playerDataCache.readAnyAge(key) else playerDataCache.read(key, 2 * 3600_000L)
        val cached = raw?.let { NbaDetailCacheCodec.averagesFromJson(it) }
        if (cached != null && cached.stats.isNotEmpty()) return cached
        val detailKey = NBA_PLAYER_DETAIL_CACHE_PREFIX + athleteId
        val detailRaw = playerDataCache.read(detailKey, 20 * 60_000L)
            ?: if (includeAnyAge) playerDataCache.readAnyAge(detailKey) else null
        val warm = detailRaw?.let { NbaDetailCacheCodec.playerDetailFromJson(it) }?.averages
        return warm?.takeIf { it.stats.isNotEmpty() }
    }

    suspend fun fetchHupuTeamRosterCnMap(teamKey: String): Map<String, String> = withContext(Dispatchers.IO) {
        val slug = TeamDirectory.hupuSlugForNbaKey(teamKey) ?: return@withContext emptyMap()
        val html = httpGet(
            "https://nba.hupu.com/players/$slug",
            ua = DESKTOP_UA,
            referer = "https://nba.hupu.com/",
            isHupu = true,
        ) ?: return@withContext emptyMap()
        runCatching { PlayerNameDictionary.parseTeamRosterPageNames(html) }.getOrDefault(emptyMap())
    }

    suspend fun mergePlayerNameEntries(entries: Map<String, String>) = withContext(Dispatchers.IO) {
        playerNameDictionary.mergeFromEntries(entries)
        playerNameDictionary.flushToDisk()
    }

    fun markTeamRosterNamesSynced(teamKey: String) {
        playerNameDictionary.markRosterSynced(teamKey)
    }

    fun needsTeamRosterNameSync(teamKey: String): Boolean =
        playerNameDictionary.needsRosterSync(teamKey)

    suspend fun syncAllNbaRosterPlayerNames(force: Boolean = false): Int = withContext(Dispatchers.IO) {
        rosterBulkSyncMutex.withLock {
            val allNbaKeys = LocalTeamLogos.localKeys.filter { it.startsWith("nba:") }.sorted()
            val targets = if (force) allNbaKeys else allNbaKeys.filter { needsTeamRosterNameSync(it) }
            if (targets.isEmpty()) return@withContext 0
            val merged = LinkedHashMap<String, String>()
            val syncedKeys = ArrayList<String>()
            for (batch in targets.chunked(4)) {
                val batchRes = coroutineScope {
                    batch.map { k ->
                        async { k to runCatching { fetchHupuTeamRosterCnMap(k) }.getOrDefault(emptyMap()) }
                    }.awaitAll()
                }
                for ((k, m) in batchRes) {
                    if (m.isNotEmpty()) {
                        merged.putAll(m)
                        syncedKeys.add(k)
                    }
                }
            }
            if (merged.isNotEmpty()) mergePlayerNameEntries(merged)
            syncedKeys.forEach { markTeamRosterNamesSynced(it) }
            merged.size
        }
    }

    suspend fun translateTradePlayerNames(enNames: List<String>): Map<String, String> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, String>()
        val todo = ArrayList<String>()
        for (n in enNames.map { it.trim() }.distinct().filter { it.isNotEmpty() }) {
            val key = "player_name_zh_v1_" + TradeHubLogic.sha256Hex(n)
            val hit = tradePlayerNameCache.readAnyAge(key)
            if (!hit.isNullOrBlank()) out[n] = hit else todo.add(n)
        }
        for (name in todo.take(40)) {
            val url = "https://api.mymemory.translated.net/get?langpair=en|zh-CN&q=${URLEncoder.encode(name, "UTF-8")}"
            val raw = runCatching {
                httpGet(url, ua = ESPN_UA, referer = null, isHupu = false, connectTimeoutSec = 8, readTimeoutSec = 10)
            }.getOrNull()
            val clean = TradeHubLogic.cleanPlayerNameTranslation(name, TradeTranslator.parseTranslationJson(raw))
            if (!clean.isNullOrBlank()) {
                tradePlayerNameCache.write("player_name_zh_v1_" + TradeHubLogic.sha256Hex(name), clean)
                out[name] = clean
            }
        }
        out
    }

    suspend fun loadNbaTeamSchedule(
        espnTeamId: String,
        forceRefresh: Boolean = false,
    ): List<EspnEvent> = withContext(Dispatchers.IO) {
        if (espnTeamId.isBlank() || !espnTeamId.all { it.isDigit() }) return@withContext emptyList()
        val key = "nba_team_full_schedule_v1_$espnTeamId"
        if (!forceRefresh) {
            diskCache.read(key, 60 * 60_000L)?.let { raw ->
                val cached = EspnParser.parseTeamScheduleEvents(raw).filter {
                    it.homeTeamId == espnTeamId || it.awayTeamId == espnTeamId
                }
                if (cached.isNotEmpty()) return@withContext cached
            }
        }
        val url = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/teams/$espnTeamId/schedule"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val events = EspnParser.parseTeamScheduleEvents(raw).filter {
                it.homeTeamId == espnTeamId || it.awayTeamId == espnTeamId
            }
            if (events.isNotEmpty()) {
                diskCache.write(key, raw)
                return@withContext events
            }
        }
        diskCache.readAnyAge(key)?.let { staleRaw ->
            EspnParser.parseTeamScheduleEvents(staleRaw).filter {
                it.homeTeamId == espnTeamId || it.awayTeamId == espnTeamId
            }
        } ?: emptyList()
    }

    suspend fun loadPlayerSeasonAveragesMap(
        athleteId: String,
        regularSeason: Boolean,
        forceRefresh: Boolean = false,
    ): Map<Int, NbaPlayerSeasonAverages> = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return@withContext emptyMap()
        val key = "nba_player_avg_map_v2_${if (regularSeason) "reg" else "post"}_$athleteId"
        val ttlMs = 2 * 3600_000L
        if (!forceRefresh) {
            playerDataCache.read(key, ttlMs)?.let { cachedRaw ->
                decodePlayerAvgMap(cachedRaw).takeIf { it.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val expectedSeasonType = if (regularSeason) 2 else 3
        val url = "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/$athleteId/stats?seasontype=$expectedSeasonType"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null && PlayerTeamExtraLogic.isSeasonTypePayload(raw, expectedSeasonType)) {
            val parsed = runCatching { EspnParser.parseNbaPlayerSeasonAveragesMap(raw) }.getOrDefault(emptyMap())
            if (parsed.isNotEmpty()) {
                playerDataCache.write(key, encodePlayerAvgMap(parsed))
                return@withContext parsed
            }
        }
        playerDataCache.readAnyAge(key)?.let { staleRaw -> decodePlayerAvgMap(staleRaw) } ?: emptyMap()
    }

    // region 球员热图 / 合同 / 荣誉 与 球队数据 / 薪资 / 队史扩展（独立缓存目录 player_team_ext_cache）

    data class HupuHeatmapLoadResult(
        val data: PlayerTeamExtraLogic.ShootHeatmapData?,
        val fromCache: Boolean = false,
        val networkFailed: Boolean = false,
        val mappedPlayer: Boolean = true,
    )

    private fun readExtCacheAnyAge(key: String): String? = playerTeamExtCache.readAnyAge(key)

    private data class HupuResolvedIds(val internalPid: String, val nbaGdcId: String)

    private val hupuResolveMutex = Mutex()
    private val hupuTeamLinksMem = ConcurrentHashMap<String, Pair<Long, List<PlayerTeamExtraLogic.HupuPlayerLink>>>()

    private fun writeHupuPidCache(key: String, value: String, nowMs: Long = System.currentTimeMillis()) {
        playerTeamExtCache.write(key, "$nowMs|$value")
    }

    private fun readCachedHupuPidBody(cacheKey: String, forceRefresh: Boolean): String? {
        if (forceRefresh) return null
        val raw = readExtCacheAnyAge(cacheKey) ?: return null
        val idx = raw.indexOf('|')
        if (idx <= 0) return null
        val ts = raw.substring(0, idx).trim().toLongOrNull() ?: return null
        val body = raw.substring(idx + 1).trim()
        val age = System.currentTimeMillis() - ts
        return when {
            body == "NONE" && age in 0 until 2L * 3600_000L -> "NONE"
            body.contains('|') && age in 0 until 30L * 24L * 3600_000L -> body
            else -> null
        }
    }

    private fun parseHupuIdsBody(body: String): HupuResolvedIds? {
        val parts = body.split('|')
        if (parts.size < 2 || parts[0].isBlank() || parts[1].isBlank()) return null
        return HupuResolvedIds(parts[0], parts[1])
    }

    private suspend fun resolveHupuIds(
        athleteId: String,
        playerNameEn: String,
        teamNameCn: String,
        forceRefresh: Boolean,
    ): HupuResolvedIds? {
        val cacheKey = "hupu_pid_v2_$athleteId"
        readCachedHupuPidBody(cacheKey, forceRefresh)?.let { body ->
            return if (body == "NONE") null else parseHupuIdsBody(body)
        }
        return hupuResolveMutex.withLock {
            readCachedHupuPidBody(cacheKey, forceRefresh)?.let { body ->
                return@withLock if (body == "NONE") null else parseHupuIdsBody(body)
            }
            if (playerNameEn.isBlank() && teamNameCn.isBlank()) return@withLock null
            val teamKeyCandidates = listOf(
                TeamDirectory.keyForInLeague("basketball/nba", playerNameEn),
                TeamDirectory.teamKeyFromEspn("basketball/nba", playerNameEn, null, null, playerNameEn),
                TeamDirectory.keyForInLeague("basketball/nba", teamNameCn),
                TeamDirectory.teamKeyFromEspn("basketball/nba", teamNameCn, null, null, teamNameCn),
            )
            val teamKey = teamKeyCandidates.firstOrNull { it?.startsWith("nba:") == true }
            val slug = TeamDirectory.hupuSlugForNbaKey(teamKey)
            if (teamKey == null || slug.isNullOrBlank()) {
                writeHupuPidCache(cacheKey, "NONE")
                return@withLock null
            }
            val now = System.currentTimeMillis()
            val memHit = hupuTeamLinksMem[slug]
            val cachedLinks = memHit?.takeIf { it.first > 0 && now - it.first < 10 * 60_000L && it.second.isNotEmpty() }?.second
            val links = cachedLinks ?: run {
                val teamHtml = httpGet(
                    "https://nba.hupu.com/players/$slug",
                    ua = DESKTOP_UA,
                    referer = "https://nba.hupu.com/",
                    isHupu = true,
                    connectTimeoutSec = 12,
                    readTimeoutSec = 14,
                )
                if (teamHtml == null) return@withLock null
                runCatching { PlayerTeamExtraLogic.parseHupuPlayerLinksFromHtml(teamHtml) }.getOrDefault(emptyList())
            }
            // 页面空链接视为网络/反爬异常：不写负缓存，直接返回失败以便下次重试
            if (links.isEmpty()) return@withLock null
            hupuTeamLinksMem[slug] = Pair(now, links)
            val cnFallback = playerCnFor(playerNameEn).orEmpty()
            val matched = PlayerTeamExtraLogic.matchHupuLinkForPlayer(links, playerNameEn, cnFallback)
            if (matched == null) {
                writeHupuPidCache(cacheKey, "NONE")
                return@withLock null
            }
            val ppUrl = "https://games.mobileapi.hupu.com/1/8.2.10/nba/playerPage?player_id=${matched.nbaGdcId}&night=0&entrance=1"
            val ppHtml = httpGet(
                ppUrl,
                ua = MOBILE_UA,
                referer = "https://nba.hupu.com/",
                isHupu = true,
                connectTimeoutSec = 12,
                readTimeoutSec = 14,
            )
            if (ppHtml == null) return@withLock null
            val pid = PlayerTeamExtraLogic.parseHupuInternalPlayerId(ppHtml, matched.nbaGdcId)
            if (pid == null) return@withLock null
            writeHupuPidCache(cacheKey, "$pid|${matched.nbaGdcId}")
            HupuResolvedIds(pid, matched.nbaGdcId)
        }
    }

    suspend fun loadHupuShotHeatmap(
        athleteId: String,
        playerNameEn: String,
        teamNameCn: String,
        year: Int,
        stage: String,
        forceRefresh: Boolean = false,
    ): HupuHeatmapLoadResult = withContext(Dispatchers.IO) {
        val stageNorm = if (stage.uppercase(Locale.ROOT) == "PLAYOFF") "PLAYOFF" else "REGULAR"
        val season = "${year - 1}-$year"
        val cacheKey = "hupu_heat_${athleteId}_${season}_$stageNorm"
        val memKey = "mem_hupu_heat_${athleteId}_${season}_$stageNorm"
        if (!forceRefresh) {
            memoryGet<PlayerTeamExtraLogic.ShootHeatmapData>(memKey, 10 * 60_000L)?.let {
                return@withContext HupuHeatmapLoadResult(data = it, fromCache = true)
            }
            playerTeamExtCache.read(cacheKey, 30 * 60_000L)?.let { raw ->
                PlayerTeamExtraLogic.parseShootHotMap(raw)?.let { parsed ->
                    memoryPut(memKey, parsed)
                    return@withContext HupuHeatmapLoadResult(data = parsed, fromCache = true)
                }
            }
        }
        val pid = resolveHupuIds(athleteId, playerNameEn, teamNameCn, forceRefresh)?.internalPid
        if (pid.isNullOrBlank()) {
            val stale = readExtCacheAnyAge(cacheKey)?.let { PlayerTeamExtraLogic.parseShootHotMap(it) }
            return@withContext HupuHeatmapLoadResult(data = stale, fromCache = stale != null, mappedPlayer = false)
        }
        val url = "https://games.mobileapi.hupu.com/3/7.5.50/basketballapi/shootHotMap" +
            "?playerId=$pid&competitionType=NBA&competitionLeagueType=NBA&competitionStageType=$stageNorm&season=$season"
        val raw = httpGet(
            url,
            ua = MOBILE_UA,
            referer = "https://nba.hupu.com/",
            isHupu = true,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        )
        if (raw != null) {
            val parsed = PlayerTeamExtraLogic.parseShootHotMap(raw)
            if (parsed != null) {
                playerTeamExtCache.write(cacheKey, raw)
                memoryPut(memKey, parsed)
            }
            return@withContext HupuHeatmapLoadResult(data = parsed)
        }
        val stale = readExtCacheAnyAge(cacheKey)?.let { PlayerTeamExtraLogic.parseShootHotMap(it) }
        if (stale != null) memoryPut(memKey, stale)
        HupuHeatmapLoadResult(data = stale, fromCache = stale != null, networkFailed = true)
    }

    private fun lastKnownHupuInternalPid(athleteId: String): String? {
        val raw = readExtCacheAnyAge("hupu_pid_v2_$athleteId") ?: return null
        val body = raw.substringAfter('|', "").trim()
        if (body.isEmpty() || body == "NONE") return null
        val pid = body.substringBefore('|').trim()
        return pid.takeIf { it.isNotEmpty() && it != "0" }
    }

    private suspend fun loadHupuExtRawJsonCached(
        athleteId: String,
        playerNameEn: String,
        teamNameCn: String,
        forceRefresh: Boolean,
        ttlMs: Long,
        memKey: String,
        cacheKeyForPid: (String) -> String,
        urlForPid: (String) -> String,
        isValid: (String) -> Boolean,
    ): String? {
        val pid = resolveHupuIds(athleteId, playerNameEn, teamNameCn, forceRefresh)?.internalPid
            ?: lastKnownHupuInternalPid(athleteId)
        if (pid.isNullOrBlank()) return null
        val cacheKey = cacheKeyForPid(pid)
        val memTtl = minOf(ttlMs, 10 * 60_000L)
        if (!forceRefresh) {
            memoryGet<String>(memKey, memTtl)?.let { return it }
            playerTeamExtCache.read(cacheKey, ttlMs)?.let { raw ->
                memoryPut(memKey, raw)
                return raw
            }
        }
        val raw = httpGet(
            urlForPid(pid),
            ua = MOBILE_UA,
            referer = "https://nba.hupu.com/",
            isHupu = true,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        )
        if (raw != null && isValid(raw)) {
            playerTeamExtCache.write(cacheKey, raw)
            memoryPut(memKey, raw)
            return raw
        }
        val stale = readExtCacheAnyAge(cacheKey)?.takeIf { isValid(it) }
        if (stale != null) memoryPut(memKey, stale)
        return stale
    }

    suspend fun loadHupuPlayerSeasonStats(
        athleteId: String,
        playerNameEn: String,
        teamNameCn: String,
        year: Int,
        forceRefresh: Boolean = false,
    ): String? {
        val curYear = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())
        val ttl = if (year < curYear) 7L * 24 * 3600_000L else 30L * 60_000L
        return loadHupuExtRawJsonCached(
            athleteId = athleteId,
            playerNameEn = playerNameEn,
            teamNameCn = teamNameCn,
            forceRefresh = forceRefresh,
            ttlMs = ttl,
            memKey = "mem_hupu_pstats_v1_${athleteId}_$year",
            cacheKeyForPid = { pid -> "hupu_pstats_v1_${pid}_$year" },
            urlForPid = { pid ->
                "https://games.mobileapi.hupu.com/3/7.5.50/basketballapi/playerSeasonStats" +
                    "?playerId=$pid&competitionType=NBA&competitionLeagueType=NBA&season=${year - 1}-$year"
            },
            isValid = { raw -> runCatching { org.json.JSONObject(raw).optJSONObject("result") != null }.getOrDefault(false) },
        )
    }

    suspend fun loadHupuPlayerCareerStats(
        athleteId: String,
        playerNameEn: String,
        teamNameCn: String,
        forceRefresh: Boolean = false,
    ): String? = loadHupuExtRawJsonCached(
        athleteId = athleteId,
        playerNameEn = playerNameEn,
        teamNameCn = teamNameCn,
        forceRefresh = forceRefresh,
        ttlMs = 2L * 3600_000L,
        memKey = "mem_hupu_pcareer_stats_v1_$athleteId",
        cacheKeyForPid = { pid -> "hupu_pcareer_stats_v1_$pid" },
        urlForPid = { pid ->
            "https://games.mobileapi.hupu.com/3/7.5.50/basketballapi/playerCareerStats" +
                "?playerId=$pid&competitionType=NBA&competitionLeagueType=NBA"
        },
        isValid = { raw -> runCatching { org.json.JSONObject(raw).optJSONObject("result")?.optJSONObject("dataDimensionMap") != null }.getOrDefault(false) },
    )

    suspend fun loadHupuPlayerAllSeasonStats(
        athleteId: String,
        playerNameEn: String,
        teamNameCn: String,
        forceRefresh: Boolean = false,
    ): String? = loadHupuExtRawJsonCached(
        athleteId = athleteId,
        playerNameEn = playerNameEn,
        teamNameCn = teamNameCn,
        forceRefresh = forceRefresh,
        ttlMs = 2L * 3600_000L,
        memKey = "mem_hupu_pall_season_stats_v1_$athleteId",
        cacheKeyForPid = { pid -> "hupu_pall_season_stats_v1_$pid" },
        urlForPid = { pid ->
            "https://games.mobileapi.hupu.com/3/7.5.50/basketballapi/playerAllSeasonStats" +
                "?playerId=$pid&competitionType=NBA&competitionLeagueType=NBA"
        },
        isValid = { raw -> runCatching { org.json.JSONObject(raw).optJSONObject("result")?.optJSONObject("competitionStageMap") != null }.getOrDefault(false) },
    )

    suspend fun loadHupuPlayerContracts(
        athleteId: String,
        playerNameEn: String,
        teamNameCn: String,
        curYear: Int,
        forceRefresh: Boolean = false,
    ): List<PlayerTeamExtraLogic.PlayerContractItem> = withContext(Dispatchers.IO) {
        val key = "hupu_player_contracts_v1_${athleteId}_$curYear"
        if (!forceRefresh) {
            playerTeamExtCache.read(key, 12 * 3600_000L)?.let {
                PlayerTeamExtraLogic.contractsFromJson(it).takeIf { l -> l.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val ids = resolveHupuIds(athleteId, playerNameEn, teamNameCn, forceRefresh)
        if (ids == null || ids.nbaGdcId.isBlank()) {
            return@withContext readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.contractsFromJson(it) } ?: emptyList()
        }
        val ppUrl = "https://games.mobileapi.hupu.com/1/8.2.10/nba/playerPage?player_id=${ids.nbaGdcId}&night=0&entrance=1"
        val ppHtml = httpGet(
            ppUrl,
            ua = MOBILE_UA,
            referer = "https://nba.hupu.com/",
            isHupu = true,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        )
        val parsed = ppHtml?.let { PlayerTeamExtraLogic.parseHupuPlayerContractsFromHtml(it, curYear) }.orEmpty()
        if (parsed.isNotEmpty()) {
            playerTeamExtCache.write(key, PlayerTeamExtraLogic.contractsToJson(parsed))
            return@withContext parsed
        }
        readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.contractsFromJson(it) } ?: emptyList()
    }

    suspend fun loadPlayerContracts(
        athleteId: String,
        forceRefresh: Boolean = false,
    ): List<PlayerTeamExtraLogic.PlayerContractItem> = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return@withContext emptyList()
        val key = "player_contracts_v1_$athleteId"
        if (!forceRefresh) {
            playerTeamExtCache.read(key, 12 * 3600_000L)?.let {
                PlayerTeamExtraLogic.contractsFromJson(it).takeIf { list -> list.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val url = "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/athletes/$athleteId/contracts?lang=en&region=us&limit=20"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        val refs = ArrayList<String>()
        if (raw != null) {
            runCatching {
                val items = org.json.JSONObject(raw).optJSONArray("items")
                if (items != null) {
                    for (i in 0 until items.length()) {
                        val ref = items.optJSONObject(i)?.optString("\$ref").orEmpty()
                        if (ref.isNotBlank()) refs.add(ref.replaceFirst("http://", "https://"))
                    }
                }
            }
        }
        val items = ArrayList<PlayerTeamExtraLogic.PlayerContractItem>()
        for (batch in refs.chunked(4)) {
            val part = coroutineScope {
                batch.map { u ->
                    async {
                        val body = httpGet(u, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
                        if (body != null) PlayerTeamExtraLogic.parsePlayerContract(u, body) else null
                    }
                }.awaitAll()
            }
            items.addAll(part.filterNotNull())
        }
        val clean = items.distinctBy { it.year }.sortedBy { it.year }
        if (clean.isNotEmpty()) {
            playerTeamExtCache.write(key, PlayerTeamExtraLogic.contractsToJson(clean))
            return@withContext clean
        }
        readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.contractsFromJson(it) } ?: emptyList()
    }

    suspend fun loadPlayerAwardSummaries(
        athleteId: String,
        forceRefresh: Boolean = false,
    ): List<PlayerTeamExtraLogic.PlayerAwardSummary> = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return@withContext emptyList()
        val key = "player_awards_v1_$athleteId"
        if (!forceRefresh) {
            playerTeamExtCache.read(key, 24 * 3600_000L)?.let {
                val parsed = PlayerTeamExtraLogic.awardsFromJson(it)
                if (parsed.isNotEmpty()) return@withContext parsed
            }
        }
        val url = "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/athletes/$athleteId/awards?limit=100&lang=en&region=us"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw == null) {
            return@withContext readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.awardsFromJson(it) } ?: emptyList()
        }
        val refs = ArrayList<String>()
        runCatching {
            val items = org.json.JSONObject(raw).optJSONArray("items")
            if (items != null) {
                for (i in 0 until items.length()) {
                    val ref = items.optJSONObject(i)?.optString("\$ref").orEmpty()
                    if (ref.isNotBlank()) refs.add(ref)
                }
            }
        }
        val groupedYears = PlayerTeamExtraLogic.groupAwardYearsFromRefs(refs)
        if (groupedYears.isEmpty()) {
            return@withContext readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.awardsFromJson(it) } ?: emptyList()
        }
        val repRefs = PlayerTeamExtraLogic.awardRepresentativeRefs(refs)
        val unknownAids = groupedYears.keys.filter { !PlayerTeamExtraLogic.AWARD_CN_BY_AID.containsKey(it) }
        val fetchedEnNames = HashMap<String, String>()
        for (batch in unknownAids.chunked(4)) {
            val part = coroutineScope {
                batch.map { aid ->
                    async {
                        val u = repRefs[aid]
                        val body = if (u != null) httpGet(u, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14) else null
                        val en = body?.let { b -> runCatching { org.json.JSONObject(b).optString("name", "") }.getOrDefault("") }.orEmpty()
                        Pair(aid, en)
                    }
                }.awaitAll()
            }
            part.forEach { (aid, en) -> if (en.isNotBlank()) fetchedEnNames[aid] = en }
        }
        val summaries = groupedYears.map { (aid, years) ->
            val en = fetchedEnNames[aid]
            PlayerTeamExtraLogic.PlayerAwardSummary(
                awardId = aid,
                name = PlayerTeamExtraLogic.resolveAwardDisplayName(aid, en),
                years = years,
            )
        }
        val sorted = PlayerTeamExtraLogic.sortAwardSummaries(summaries)
        playerTeamExtCache.write(key, PlayerTeamExtraLogic.awardsToJson(sorted))
        sorted
    }

    suspend fun loadTeamByteamMaps(
        type: Int,
        year: Int,
        forceRefresh: Boolean = false,
    ): Map<String, Map<String, Double>> = withContext(Dispatchers.IO) {
        val curYear = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())
        val key = "nba_byteam_v1_${type}_${year}"
        val ttl = if (year < curYear) Long.MAX_VALUE / 4 else 2 * 3600_000L
        if (!forceRefresh) {
            playerTeamExtCache.read(key, ttl)?.let {
                PlayerTeamExtraLogic.parseByteamStatsMaps(it).takeIf { m -> m.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val path = "/apis/common/v3/sports/basketball/nba/statistics/byteam?region=us&lang=en&contentorigin=espn&page=1&limit=50&sort=offensive.avgPoints:desc&seasontype=$type&season=$year"
        val raw = httpGet("https://site.web.api.espn.com$path", ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet("https://site.api.espn.com$path", ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null && PlayerTeamExtraLogic.isByteamRequestedType(raw, type, year)) {
            val parsed = PlayerTeamExtraLogic.parseByteamStatsMaps(raw)
            if (parsed.isNotEmpty()) {
                playerTeamExtCache.write(key, raw)
                return@withContext parsed
            }
        }
        readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.parseByteamStatsMaps(it) } ?: emptyMap()
    }

    suspend fun loadTeamHistorySeasonRow(
        espnTeamId: String,
        year: Int,
        type: Int,
        forceRefresh: Boolean = false,
    ): PlayerTeamExtraLogic.HistorySeasonRow? = withContext(Dispatchers.IO) {
        val curYear = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())
        val ttl = if (year < curYear) 365L * 24L * 3600_000L else 30L * 60_000L
        val recKey = "nba_hist_rec_v1_${type}_${year}_$espnTeamId"
        val statKey = "nba_hist_stat_v1_${type}_${year}_$espnTeamId"
        val base = "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/$year/types/$type/teams/$espnTeamId"
        coroutineScope {
            val recDef = async {
                val cached = if (!forceRefresh) playerTeamExtCache.read(recKey, ttl) else null
                if (cached != null) cached else {
                    val net = httpGet("$base/record?lang=en&region=us", ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
                    if (net != null) {
                        playerTeamExtCache.write(recKey, net)
                        net
                    } else {
                        readExtCacheAnyAge(recKey)
                    }
                }
            }
            val statDef = async {
                val cached = if (!forceRefresh) playerTeamExtCache.read(statKey, ttl) else null
                if (cached != null) cached else {
                    val net = httpGet("$base/statistics?lang=en&region=us", ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
                    if (net != null) {
                        playerTeamExtCache.write(statKey, net)
                        net
                    } else {
                        readExtCacheAnyAge(statKey)
                    }
                }
            }
            val recRaw = recDef.await() ?: return@coroutineScope null
            val statRaw = statDef.await()
            PlayerTeamExtraLogic.buildHistorySeasonRow(year, recRaw, statRaw)
        }
    }

    suspend fun loadTeamSalaryRosterEntries(
        espnTeamId: String,
        curYear: Int,
        forceRefresh: Boolean = false,
    ): List<PlayerTeamExtraLogic.RosterSalaryEntry> = withContext(Dispatchers.IO) {
        val key = "team_salary_roster_v1_${espnTeamId}_$curYear"
        if (!forceRefresh) {
            playerTeamExtCache.read(key, 60 * 60_000L)?.let {
                PlayerTeamExtraLogic.parseRosterSalaryEntries(it, curYear).takeIf { l -> l.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val path = "/apis/site/v2/sports/basketball/nba/teams/$espnTeamId/roster"
        val raw = httpGet("https://site.web.api.espn.com$path", ua = ESPN_UA, referer = "https://www.espn.com/", isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet("https://site.api.espn.com$path", ua = ESPN_UA, referer = "https://www.espn.com/", isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val parsed = PlayerTeamExtraLogic.parseRosterSalaryEntries(raw, curYear)
            if (parsed.isNotEmpty()) {
                playerTeamExtCache.write(key, raw)
                return@withContext parsed
            }
        }
        readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.parseRosterSalaryEntries(it, curYear) } ?: emptyList()
    }

    suspend fun loadContractYearsRemaining(
        athleteId: String,
        year: Int,
        forceRefresh: Boolean = false,
    ): Int? = withContext(Dispatchers.IO) {
        if (athleteId.isBlank()) return@withContext null
        val key = "player_contract_years_v1_${athleteId}_$year"
        if (!forceRefresh) {
            playerTeamExtCache.read(key, 12 * 3600_000L)?.let {
                return@withContext PlayerTeamExtraLogic.parseContractYearsRemainingFromJson(it)
            }
        }
        val url = "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/athletes/$athleteId/contracts/$year?lang=en&region=us"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            playerTeamExtCache.write(key, raw)
            return@withContext PlayerTeamExtraLogic.parseContractYearsRemainingFromJson(raw)
        }
        readExtCacheAnyAge(key)?.let { PlayerTeamExtraLogic.parseContractYearsRemainingFromJson(it) }
    }

    // endregion

    private fun encodePlayerAvgMap(map: Map<Int, NbaPlayerSeasonAverages>): String {
        val root = org.json.JSONObject()
        for ((y, av) in map) {
            root.put(y.toString(), NbaDetailCacheCodec.averagesToJson(av))
        }
        return root.toString()
    }

    private fun decodePlayerAvgMap(raw: String): Map<Int, NbaPlayerSeasonAverages> {
        val root = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: return emptyMap()
        val out = LinkedHashMap<Int, NbaPlayerSeasonAverages>()
        val keys = root.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val y = k.toIntOrNull() ?: continue
            val body = root.optString(k, "")
            if (body.isBlank()) continue
            val av = NbaDetailCacheCodec.averagesFromJson(body)
            if (av.stats.isNotEmpty()) out[y] = av
        }
        return out
    }

    suspend fun loadPlayerCareerAverages(
        athleteId: String,
        regularSeason: Boolean,
        forceRefresh: Boolean = false,
    ): NbaPlayerSeasonAverages? = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return@withContext null
        val key = "nba_player_career_avg_v1_${if (regularSeason) "reg" else "post"}_$athleteId"
        val ttlMs = 2 * 3600_000L
        if (!forceRefresh) {
            diskCache.read(key, ttlMs)?.let { cachedRaw ->
                runCatching { NbaDetailCacheCodec.averagesFromJson(cachedRaw) }.getOrNull()
                    ?.takeIf { it.stats.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val url = "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/$athleteId/stats?seasontype=${if (regularSeason) 2 else 3}"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val parsed = runCatching { EspnParser.parseNbaPlayerCareerAverages(raw) }.getOrNull()
            if (parsed != null && parsed.stats.isNotEmpty()) {
                diskCache.write(key, NbaDetailCacheCodec.averagesToJson(parsed))
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(key)?.let { stale ->
            runCatching { NbaDetailCacheCodec.averagesFromJson(stale) }.getOrNull()?.takeIf { it.stats.isNotEmpty() }
        }
    }

    suspend fun loadNbaPlayerSeasonGameLog(
        athleteId: String,
        forceRefresh: Boolean = false,
    ): List<NbaPlayerGameLogItem> =
        loadNbaPlayerGameLogForSeason(athleteId, seasonYear = null, forceRefresh = forceRefresh, seasonBlockKeyword = "Regular Season")

    suspend fun loadNbaPlayerGameLogForSeason(
        athleteId: String,
        seasonYear: Int?,
        forceRefresh: Boolean = false,
        seasonBlockKeyword: String = "Regular Season",
    ): List<NbaPlayerGameLogItem> = withContext(Dispatchers.IO) {
        if (athleteId.isBlank() || !athleteId.all { it.isDigit() }) return@withContext emptyList()
        val key = if (seasonYear == null) {
            "nba_player_gamelog_raw_v2_$athleteId"
        } else {
            "nba_player_gamelog_s${seasonYear}_v2_$athleteId"
        }
        val parseRaw: (String) -> List<NbaPlayerGameLogItem>? = { rawText ->
            runCatching {
                if (!EspnParser.isExpectedGameLogSeason(rawText, seasonYear)) return@runCatching null
                EspnParser.parseNbaPlayerGameLog(rawText, limit = 100, seasonBlockKeyword = seasonBlockKeyword)
            }.getOrNull()
        }
        if (!forceRefresh) {
            diskCache.read(key, 30 * 60_000L)?.let { cachedRaw ->
                parseRaw(cachedRaw)?.let { return@withContext it }
            }
        }
        val url = if (seasonYear == null) {
            "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/$athleteId/gamelog"
        } else {
            "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/athletes/$athleteId/gamelog?season=$seasonYear"
        }
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null && EspnParser.isExpectedGameLogSeason(raw, seasonYear)) {
            parseRaw(raw)?.let { parsed ->
                diskCache.write(key, raw)
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(key)?.let { staleRaw -> parseRaw(staleRaw) } ?: emptyList()
    }

    suspend fun loadMatchTeamShots(
        eventId: String,
        completed: Boolean,
        forceRefresh: Boolean = false,
    ): Pair<List<ShotPoint>, List<ShotPoint>>? = withContext(Dispatchers.IO) {
        if (eventId.isBlank()) return@withContext null
        val key = "match_team_shots_v1_$eventId"
        val ttlMs = if (completed) 7L * 24L * 3600L * 1000L else 30_000L
        if (!forceRefresh) {
            diskCache.read(key, ttlMs)?.let { cachedRaw ->
                decodeMatchTeamShots(cachedRaw)?.let { return@withContext it }
            }
        }
        val url = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/summary?event=$eventId"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val parsed = runCatching { EspnParser.parseMatchTeamShots(raw) }.getOrNull()
            if (parsed != null) {
                diskCache.write(key, encodeMatchTeamShots(parsed))
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(key)?.let { staleRaw -> decodeMatchTeamShots(staleRaw) }
    }

    private fun encodeMatchTeamShots(pair: Pair<List<ShotPoint>, List<ShotPoint>>): String {
        fun arrOf(list: List<ShotPoint>): org.json.JSONArray {
            val a = org.json.JSONArray()
            for (p in list) {
                a.put(org.json.JSONArray().put(p.x.toDouble()).put(p.y.toDouble()).put(if (p.made) 1 else 0).put(if (p.threePoint) 1 else 0))
            }
            return a
        }
        return org.json.JSONObject().put("h", arrOf(pair.first)).put("a", arrOf(pair.second)).toString()
    }

    private fun decodeMatchTeamShots(raw: String): Pair<List<ShotPoint>, List<ShotPoint>>? {
        val root = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: return null
        fun readList(key: String): List<ShotPoint>? {
            val arr = root.optJSONArray(key) ?: return null
            val out = ArrayList<ShotPoint>()
            for (i in 0 until arr.length()) {
                val item = arr.optJSONArray(i) ?: continue
                if (item.length() < 4) continue
                val x = item.optDouble(0, Double.NaN).toFloat()
                val y = item.optDouble(1, Double.NaN).toFloat()
                if (!x.isFinite() || !y.isFinite()) continue
                out.add(ShotPoint(x = x, y = y, made = item.optInt(2, 0) == 1, threePoint = item.optInt(3, 0) == 1))
            }
            return out
        }
        val h = readList("h") ?: return null
        val a = readList("a") ?: return null
        return Pair(h, a)
    }

    fun peekPreGameProbMap(matchIds: Collection<String>): Map<String, PregameProb> {
        val result = HashMap<String, PregameProb>()
        for (id in matchIds) {
            preGameProbCache.readCachedOrStale(id)?.let { result[id] = it }
        }
        return result
    }

    suspend fun loadEspnProbOverlays(
        baseOverlays: Map<String, MatchEspnOverlay>,
        enrichedMatches: Map<String, MatchItem>,
        forceRefresh: Boolean = false,
        maxItems: Int = 24,
        priorityMatchIds: List<String> = emptyList(),
        onBatch: (Map<String, MatchEspnOverlay>) -> Unit = {},
        onBatchWithDone: ((Map<String, MatchEspnOverlay>, Set<String>) -> Unit)? = null,
    ): Map<String, MatchEspnOverlay> = withContext(Dispatchers.IO) {
        val out = HashMap(baseOverlays)
        val allEntries = enrichedMatches.entries.filter {
            it.value.status == MatchStatus.NOT_STARTED || it.value.status == MatchStatus.LIVE
        }
        val prio = priorityMatchIds.toSet()
        val ordered = if (prio.isEmpty()) allEntries else allEntries.sortedBy { if (it.key in prio) 0 else 1 }
        val targets = ordered.take(maxItems)
        for (batch in targets.chunked(3)) {
            val deferred = batch.mapNotNull { (id, m) ->
                val base = out[id] ?: return@mapNotNull null
                async {
                    val summary = runCatching {
                        loadMatchSummary(
                            base.eventId,
                            "basketball/nba",
                            matchCompleted = m.status == MatchStatus.FINISHED,
                            forceRefresh = forceRefresh,
                        )
                    }.getOrNull() ?: return@async null
                    if (summary.modelPrediction != null) {
                        preGameProbCache.write(id, summary.modelPrediction)
                    }
                    val liveHp = if (m.status == MatchStatus.LIVE) {
                        summary.points.lastOrNull()?.homePct ?: base.liveHomePct
                    } else {
                        null
                    }
                    val pre = summary.modelPrediction ?: base.preGameProb
                    id to base.copy(preGameProb = pre, liveHomePct = liveHp)
                }
            }
            val results = deferred.map { it.await() }.filterNotNull()
            for ((id, updated) in results) out[id] = updated
            if (onBatchWithDone != null) {
                onBatchWithDone(out.toMap(), batch.map { it.key }.toSet())
            } else {
                onBatch(out.toMap())
            }
        }
        return@withContext out
    }

    private suspend fun loadNbaDatePageHtml(day: String, forceRefresh: Boolean): String? {
        val key = "nba_date_html_v1_$day"
        if (!forceRefresh) {
            matchDataCache.read(key, 60_000L)?.let { if (HupuLiveParser.parseNbaDateGames(it).isNotEmpty()) return it }
        }
        val html = httpGet(
            "https://nba.hupu.com/games/$day",
            ua = DESKTOP_UA,
            referer = "https://nba.hupu.com/",
            isHupu = true,
        )
        if (html != null && html.contains("<table") && HupuLiveParser.parseNbaDateGames(html).isNotEmpty()) {
            matchDataCache.write(key, html)
            return html
        }
        return matchDataCache.readAnyAge(key)?.takeIf { HupuLiveParser.parseNbaDateGames(it).isNotEmpty() }
    }

    suspend fun loadHupuNbaGameId(
        day: String,
        homeName: String,
        awayName: String,
        forceRefresh: Boolean = false,
    ): String? = withContext(Dispatchers.IO) {
        val html = loadNbaDatePageHtml(day, forceRefresh) ?: return@withContext null
        val games = HupuLiveParser.parseNbaDateGames(html)
        val hk = TeamDirectory.keyFor(homeName)
        val ak = TeamDirectory.keyFor(awayName)
        if (hk != null && ak != null) {
            val keys = setOf(hk, ak)
            games.firstOrNull { g -> setOf(TeamDirectory.keyFor(g.teamAName), TeamDirectory.keyFor(g.teamBName)) == keys }?.let {
                return@withContext it.gameId
            }
        }
        val ha = homeName.trim().take(2)
        val aa = awayName.trim().take(2)
        games.firstOrNull { g ->
            (g.teamAName.contains(ha) && g.teamBName.contains(aa)) ||
                (g.teamAName.contains(aa) && g.teamBName.contains(ha))
        }?.gameId
    }

    suspend fun loadHupuPlayByPlay(
        gameId: String,
        matchCompleted: Boolean,
        forceRefresh: Boolean = false,
    ): Result<HupuPlayByPlay> = withContext(Dispatchers.IO) {
        runCatching {
            val key = "nba_pbp_html_v1_$gameId"
            if (!gameId.all { ch -> ch.isDigit() } || gameId.isEmpty()) error("无效的比赛 ID")
            val ttl = if (matchCompleted) 6 * 3600_000L else 30_000L
            val cached = if (!forceRefresh) diskCache.read(key, ttl) else null
            if (cached != null) {
                HupuLiveParser.parsePlayByPlay(cached)?.let { return@runCatching it }
            }
            val raw = httpGet(
                "https://nba.hupu.com/games/playbyplay/$gameId",
                ua = DESKTOP_UA,
                referer = "https://nba.hupu.com/",
                isHupu = true,
            )
            if (raw != null && raw.contains("<table")) {
                val parsed = HupuLiveParser.parsePlayByPlay(raw)
                if (parsed != null) {
                    diskCache.write(key, raw)
                    return@runCatching parsed
                }
            }
            diskCache.readAnyAge(key)?.let { HupuLiveParser.parsePlayByPlay(it) }
                ?: error("文字直播加载失败，请稍后重试")
        }
    }

    fun peekCachedMatchSummary(eventId: String, leaguePath: String, matchCompleted: Boolean): WinProbSummary? {
        if (leaguePath !in ESPN_LEAGUES || !eventId.all { it.isDigit() }) return null
        return memoryGet("summary_v8_${eventId}_${matchCompleted}", 30 * 60_000L)
    }

    fun peekCachedTeamSeasonLeaders(homeTeamId: String, awayTeamId: String): Pair<TeamSeasonLeaders, TeamSeasonLeaders>? =
        memoryGet("team_season_leaders_pair_v1_${homeTeamId}_${awayTeamId}", previewExtraMemTtl)

    fun peekCachedTeamSeasonProfiles(homeTeamId: String, awayTeamId: String): Pair<TeamSeasonProfileStats, TeamSeasonProfileStats>? =
        memoryGet("team_season_profiles_pair_v1_${homeTeamId}_${awayTeamId}", previewExtraMemTtl)

    fun peekCachedTeamLastGames(teamId: String): List<TeamRecentGame>? =
        memoryGet("team_last5_games_mem_v1_$teamId", previewExtraMemTtl)

    suspend fun loadMatchSummary(
        eventId: String,
        leaguePath: String,
        matchCompleted: Boolean = false,
        forceRefresh: Boolean = false,
    ): WinProbSummary? = withContext(Dispatchers.IO) {
        if (leaguePath !in ESPN_LEAGUES) return@withContext null
        if (!eventId.all { it.isDigit() }) return@withContext null
        val memKey = "summary_v8_${eventId}_${matchCompleted}"
        val diskKey = "summary_disk_v8_${eventId}_${if (matchCompleted) "f" else "n"}"
        if (!forceRefresh) {
            (memoryCache[memKey] as? Pair<Long, WinProbSummary>)?.let { (ts, s) ->
                val ttl = when {
                    s.isCompleted -> 10 * 60_000L
                    s.points.isEmpty() -> 45_000L
                    else -> 15_000L
                }
                if (System.currentTimeMillis() - ts < ttl) return@withContext s
            }
            val ttl = if (matchCompleted) 30 * 60_000L else 20_000L
            matchDataCache.read(diskKey, ttl)?.let { raw ->
                SummaryCacheCodec.fromJson(raw)?.let { s ->
                    memoryCache[memKey] = System.currentTimeMillis() to s
                    return@withContext applyPlayerCnNames(s)
                }
            }
        }
        val raw = httpGet(
            "https://site.web.api.espn.com/apis/site/v2/sports/$leaguePath/summary?event=$eventId",
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 15,
        ) ?: httpGet(
            "https://site.api.espn.com/apis/site/v2/sports/$leaguePath/summary?event=$eventId",
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 15,
        )
        if (raw != null) {
            val parsed = EspnParser.parseSummary(raw, eventId, leaguePath, matchCompleted)
            if (parsed != null && (
                parsed.points.isNotEmpty() || parsed.modelPrediction != null || parsed.playerBoxes.isNotEmpty() || parsed.plays.isNotEmpty() ||
                    parsed.teamStats.isNotEmpty() || parsed.injuries.isNotEmpty() || parsed.seasonSeriesSummary.isNotBlank() || parsed.seasonSeriesItems.isNotEmpty() ||
                    parsed.gameInfo != null || parsed.homeLeaders != null || parsed.awayLeaders != null
            )) {
                val named = applyPlayerCnNames(parsed)
                memoryCache[memKey] = System.currentTimeMillis() to named
                matchDataCache.write(diskKey, SummaryCacheCodec.toJson(named))
                return@withContext named
            }
        }
        matchDataCache.readAnyAge(diskKey)?.let { SummaryCacheCodec.fromJson(it) }
            ?.let { applyPlayerCnNames(it) }
    }

    suspend fun loadLeagueStandingsList(
        leaguePath: String,
        forceRefresh: Boolean = false,
    ): List<LeagueStandingRow> = withContext(Dispatchers.IO) {
        if (leaguePath !in setOf("basketball/nba", "soccer/eng.1", "soccer/esp.1", "soccer/ger.1", "soccer/ita.1", "soccer/uefa.champions")) return@withContext emptyList()
        val key = "league_standings_list_v1_$leaguePath"
        if (!forceRefresh) {
            matchDataCache.read(key, 15 * 60_000L)?.let { cached ->
                EspnParser.parseLeagueStandings(cached, leaguePath).takeIf { it.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val raw = httpGet(
            "https://site.web.api.espn.com/apis/v2/sports/$leaguePath/standings",
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        ) ?: httpGet(
            "https://site.api.espn.com/apis/v2/sports/$leaguePath/standings",
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        )
        if (raw != null) {
            val parsed = EspnParser.parseLeagueStandings(raw, leaguePath)
            if (parsed.isNotEmpty()) {
                matchDataCache.write(key, raw)
                return@withContext parsed
            }
        }
        matchDataCache.readAnyAge(key)?.let { EspnParser.parseLeagueStandings(it, leaguePath) } ?: emptyList()
    }

    suspend fun loadNbaStandingsBySeason(
        seasonEndYear: Int,
        forceRefresh: Boolean = false,
    ): List<LeagueStandingRow> = withContext(Dispatchers.IO) {
        if (seasonEndYear !in 1990..2100) return@withContext emptyList()
        val key = "nba_standings_lvl3_v1_$seasonEndYear"
        if (!forceRefresh) {
            matchDataCache.read(key, 15 * 60_000L)?.let { cached ->
                NbaStandingsDetailLogic.parseLevel3(cached).takeIf { it.size >= 30 }?.let { return@withContext it }
            }
        }
        val query = "?region=us&lang=en&contentorigin=espn&season=$seasonEndYear&seasontype=2&level=3"
        val raw = httpGet(
            "https://site.web.api.espn.com/apis/v2/sports/basketball/nba/standings$query",
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        ) ?: httpGet(
            "https://site.api.espn.com/apis/v2/sports/basketball/nba/standings$query",
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 14,
        )
        if (raw != null) {
            val parsed = NbaStandingsDetailLogic.parseLevel3(raw)
            if (parsed.size >= 30) {
                matchDataCache.write(key, raw)
                return@withContext parsed
            }
        }
        matchDataCache.readAnyAge(key)?.let { NbaStandingsDetailLogic.parseLevel3(it) } ?: emptyList()
    }

    suspend fun loadTeamNewsPage(
        keyword: String,
        sort: String,
        page: Int,
        forceRefresh: Boolean = false,
    ): Pair<List<FeedItem>, Boolean>? = withContext(Dispatchers.IO) {
        val url = TeamNewsLogic.buildTeamNewsUrl(keyword, sort, page)
        val diskKey = "team_news_v1_${if (sort == "general") "g" else "c"}_p${page.coerceAtLeast(1)}_$keyword"
        if (!forceRefresh) {
            diskCache.read(diskKey, 5 * 60_000L)?.let { cached ->
                val parsed = HupuFeedParser.parseTeamNews(cached, System.currentTimeMillis())
                if (parsed.first.isNotEmpty()) return@withContext parsed
            }
        }
        val raw = httpGet(url, referer = "https://bbs.hupu.com/", isHupu = true)
        if (raw != null && raw.contains("\"searchRes\"")) {
            val parsed = HupuFeedParser.parseTeamNews(raw, System.currentTimeMillis())
            diskCache.write(diskKey, raw)
            return@withContext parsed
        }
        diskCache.readAnyAge(diskKey)?.let { old ->
            return@withContext HupuFeedParser.parseTeamNews(old, System.currentTimeMillis())
        }
        null
    }

    suspend fun loadHupuTeamHeritage(
        espnTeamId: String,
        forceRefresh: Boolean = false,
    ): TeamHistoryLiveLogic.HupuTeamHeritage? = withContext(Dispatchers.IO) {
        val memberId = TeamHistoryLiveLogic.memberIdForEspnTeam(espnTeamId) ?: return@withContext null
        val diskKey = "team_heritage_hupu_v1_$espnTeamId"
        val ttl = 12 * 60 * 60_000L
        if (!forceRefresh) {
            diskCache.read(diskKey, ttl)?.let { cached ->
                TeamHistoryLiveLogic.parseFromNextData(HupuHtml.extractNextData(cached))?.let { return@withContext it }
            }
        }
        val raw = httpGet("https://m.hupu.com/nba/team/info/$memberId", ua = MOBILE_UA, referer = "https://m.hupu.com/", isHupu = true)
        if (!raw.isNullOrBlank()) {
            val parsed = TeamHistoryLiveLogic.parseFromNextData(HupuHtml.extractNextData(raw))
            if (parsed != null) {
                diskCache.write(diskKey, raw)
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(diskKey)?.let { old ->
            TeamHistoryLiveLogic.parseFromNextData(HupuHtml.extractNextData(old))?.let { return@withContext it }
        }
        null
    }

    private val swAssetMemCache = java.util.concurrent.ConcurrentHashMap<String, SwTeamAsset>()

    fun peekSalarySwishTeamAsset(espnTeamId: String): SwTeamAsset? {
        swAssetMemCache[espnTeamId]?.let { return it }
        val raw = runCatching { playerTeamExtCache.readAnyAge("sw_team_asset_v1_$espnTeamId") }.getOrNull() ?: return null
        return try {
            val obj = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            val asset = obj.decodeFromString(SwTeamAsset.serializer(), raw)
            swAssetMemCache[espnTeamId] = asset
            asset
        } catch (_: Exception) {
            null
        }
    }

    suspend fun fetchSalarySwishTeamAsset(espnTeamId: String, teamKey: String?, forceRefresh: Boolean = false): SwTeamAsset? {
        val now = System.currentTimeMillis()
        val old = peekSalarySwishTeamAsset(espnTeamId)
        val hours = settingsStore.settings.value.tradeAssetRefreshHours
        if (!SalarySwishParser.shouldFetchNetwork(now, old?.fetchedAtMs ?: 0L, hours, forceRefresh) && old != null) {
            return old
        }
        val slug = SalarySwishParser.slugFor(teamKey, espnTeamId) ?: return old
        return try {
            val html = httpGet(
                "https://www.salaryswish.com/teams/$slug",
                ua = ESPN_UA,
                referer = "https://www.salaryswish.com/",
                isHupu = false,
                connectTimeoutSec = 10L,
                readTimeoutSec = 14L,
            )
            val parsed = if (!html.isNullOrBlank()) SalarySwishParser.parse(html, espnTeamId, slug, System.currentTimeMillis()) else null
            if (parsed != null) {
                val ser = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
                runCatching { playerTeamExtCache.write("sw_team_asset_v1_$espnTeamId", ser.encodeToString(SwTeamAsset.serializer(), parsed)) }
                swAssetMemCache[espnTeamId] = parsed
                parsed
            } else {
                old
            }
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (_: Exception) {
            old
        }
    }

    fun playerCnFor(englishName: String): String? = playerNameDictionary.cnNameFor(englishName)

    fun applyPlayerCnNames(summary: WinProbSummary): WinProbSummary {
        var changed = false
        val boxes = summary.playerBoxes.map { box ->
            val players = box.players.map { p ->
                val cn = playerNameDictionary.cnNameFor(p.name) ?: p.nameCn
                if (cn != p.nameCn) {
                    changed = true
                    p.copy(nameCn = cn)
                } else p
            }
            if (players != box.players) box.copy(players = players) else box
        }
        val boxCnById = HashMap<String, String>()
        for (b in boxes) {
            for (p in b.players) {
                val cn = p.nameCn?.takeIf { it.isNotBlank() } ?: playerCnFor(p.name)
                if (!cn.isNullOrBlank() && p.athleteId.isNotBlank()) boxCnById[p.athleteId] = cn
            }
        }
        val injuries = summary.injuries.map { ti ->
            val items = ti.items.map { item ->
                val resolved = EspnMatchMapping.resolveInjuryPlayerName(
                    enName = item.athleteName,
                    athleteId = item.athleteId,
                    dictCn = playerCnFor(item.athleteName),
                    boxCnById = boxCnById,
                )
                val detailCn = EspnMatchMapping.injuryDetailTextCn(item.detailText)
                if (resolved != item.athleteName || detailCn != item.detailText) {
                    changed = true
                    item.copy(athleteName = resolved, detailText = detailCn)
                } else item
            }
            if (items != ti.items) {
                changed = true
                ti.copy(items = items)
            } else ti
        }
        fun mapGameItem(it: GameLeaderItem?): GameLeaderItem? {
            if (it == null) return null
            val cn = playerCnFor(it.nameEn)?.takeIf { s -> s.isNotBlank() } ?: it.nameCn.ifBlank { it.nameEn }
            return if (cn != it.nameCn) {
                changed = true
                it.copy(nameCn = cn)
            } else it
        }
        fun mapLeaders(tl: TeamLeaders?): TeamLeaders? {
            if (tl == null) return null
            val p = mapGameItem(tl.points)
            val r = mapGameItem(tl.rebounds)
            val a = mapGameItem(tl.assists)
            return if (p != tl.points || r != tl.rebounds || a != tl.assists) {
                tl.copy(points = p, rebounds = r, assists = a)
            } else tl
        }
        val homeLeaders = mapLeaders(summary.homeLeaders)
        val awayLeaders = mapLeaders(summary.awayLeaders)
        return if (changed) {
            summary.copy(
                playerBoxes = boxes,
                injuries = injuries,
                homeLeaders = homeLeaders,
                awayLeaders = awayLeaders,
            )
        } else summary
    }

    suspend fun syncNbaPlayerNamesFromHupuStats(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        playerDictMutex.withLock {
            if (!force && !playerNameDictionary.needsHupuStatsSync()) return@withContext false
            val merged = LinkedHashMap<String, String>()
            var anyOk = false
            for (metric in PlayerNameDictionary.HUPU_STATS_METRICS) {
                val html = httpGet(
                    "https://nba.hupu.com/stats/players/$metric",
                    ua = DESKTOP_UA,
                    referer = "https://nba.hupu.com/",
                    isHupu = true,
                    connectTimeoutSec = 8,
                    readTimeoutSec = 10,
                    accept = "text/html,application/xhtml+xml",
                )
                if (html != null) {
                    val parsed = PlayerNameDictionary.parseStatsPagePlayerNames(html)
                    if (parsed.isNotEmpty()) {
                        anyOk = true
                        merged.putAll(parsed)
                    }
                }
            }
            if (merged.isNotEmpty()) {
                playerNameDictionary.mergeFromEntries(merged)
                playerNameDictionary.flushToDisk()
            }
            if (anyOk) playerNameDictionary.markHupuStatsSynced()
            anyOk
        }
    }

    suspend fun mergeNbaPlayerNamesFromBoxScore(gameId: String): Boolean = withContext(Dispatchers.IO) {
        if (gameId.isEmpty() || !gameId.all { it.isDigit() }) return@withContext false
        val html = httpGet(
            "https://nba.hupu.com/games/boxscore/$gameId",
            ua = DESKTOP_UA,
            referer = "https://nba.hupu.com/",
            isHupu = true,
            connectTimeoutSec = 8,
            readTimeoutSec = 10,
            accept = "text/html,application/xhtml+xml",
        ) ?: return@withContext false
        val parsed = PlayerNameDictionary.parseBoxScorePlayerNames(html)
        if (parsed.isEmpty()) return@withContext false
        playerNameDictionary.mergeFromEntries(parsed)
        playerNameDictionary.flushToDisk()
        true
    }

    suspend fun loadNbaAthleteStats(
        sortKey: String,
        forceRefresh: Boolean = false,
    ): List<AthleteSeasonStat> = withContext(Dispatchers.IO) {
        if (sortKey !in ALLOWED_ATHLETE_SORTS) return@withContext emptyList()
        val key = "nba_athlete_season_stats_v1_$sortKey"
        if (!forceRefresh) {
            diskCache.read(key, 2 * 3600_000L)?.let { cached ->
                EspnParser.parseAthleteSeasonStats(cached).takeIf { it.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val url = "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/statistics/byathlete" +
            "?region=us&lang=en&contentorigin=espn&isqualified=true&page=1&limit=25&sort=$sortKey%3Adesc"
        val raw = httpGet(
            url,
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 15,
        ) ?: httpGet(
            url.replace("site.web.api.espn.com", "site.api.espn.com"),
            ua = ESPN_UA,
            isHupu = false,
            connectTimeoutSec = 12,
            readTimeoutSec = 15,
        )
        if (raw != null) {
            val parsed = EspnParser.parseAthleteSeasonStats(raw)
            if (parsed.isNotEmpty()) {
                diskCache.write(key, raw)
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(key)?.let { EspnParser.parseAthleteSeasonStats(it) } ?: emptyList()
    }


    // 赛季数据王候选池：不设 isqualified 门槛（伤员也能入榜），limit=100 覆盖全部 30 队榜首
    suspend fun loadNbaAthleteStatPool(
        sortKey: String,
        limit: Int = 100,
        forceRefresh: Boolean = false,
    ): List<AthleteSeasonStat> = withContext(Dispatchers.IO) {
        if (sortKey !in ALLOWED_ATHLETE_SORTS) return@withContext emptyList()
        val key = "nba_athlete_stat_pool_v1_${limit}_$sortKey"
        val ttl = 2 * 3600_000L
        if (!forceRefresh) {
            diskCache.read(key, ttl)?.let { cached ->
                EspnParser.parseAthleteSeasonStats(cached).takeIf { it.isNotEmpty() }?.let { return@withContext it }
            }
        }
        val url = "https://site.web.api.espn.com/apis/common/v3/sports/basketball/nba/statistics/byathlete" +
            "?region=us&lang=en&contentorigin=espn&isqualified=false&page=1&limit=$limit&sort=$sortKey%3Adesc"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 15)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 15)
        if (raw != null) {
            val parsed = EspnParser.parseAthleteSeasonStats(raw)
            if (parsed.isNotEmpty()) {
                diskCache.write(key, raw)
                return@withContext parsed
            }
        }
        diskCache.readAnyAge(key)?.let { EspnParser.parseAthleteSeasonStats(it) } ?: emptyList()
    }

    fun localizeSeasonLeaders(tl: TeamSeasonLeaders): TeamSeasonLeaders {
        fun loc(it: SeasonLeaderItem?): SeasonLeaderItem? {
            if (it == null) return null
            val cn = playerCnFor(it.nameEn).orEmpty()
            return if (cn != it.nameCn) it.copy(nameCn = cn) else it
        }
        return tl.copy(points = loc(tl.points), rebounds = loc(tl.rebounds), assists = loc(tl.assists))
    }

    suspend fun loadTeamSeasonLeaders(
        homeTeamId: String,
        awayTeamId: String,
        forceRefresh: Boolean = false,
    ): Pair<TeamSeasonLeaders, TeamSeasonLeaders> = withContext(Dispatchers.IO) {
        val memKey = "team_season_leaders_pair_v1_${homeTeamId}_${awayTeamId}"
        if (!forceRefresh) memoryGet<Pair<TeamSeasonLeaders, TeamSeasonLeaders>>(memKey, previewExtraMemTtl)?.let { return@withContext it }
        val (pools, rosters) = coroutineScope {
            val p1 = async { runCatching { loadNbaAthleteStatPool("offensive.avgPoints", 100, forceRefresh) }.getOrDefault(emptyList()) }
            val p2 = async { runCatching { loadNbaAthleteStatPool("general.avgRebounds", 100, forceRefresh) }.getOrDefault(emptyList()) }
            val p3 = async { runCatching { loadNbaAthleteStatPool("offensive.avgAssists", 100, forceRefresh) }.getOrDefault(emptyList()) }
            val r1 = async { runCatching { loadNbaTeamRoster(homeTeamId, forceRefresh) }.getOrDefault(emptyList()) }
            val r2 = async { runCatching { loadNbaTeamRoster(awayTeamId, forceRefresh) }.getOrDefault(emptyList()) }
            Pair(Triple(p1.await(), p2.await(), p3.await()), Pair(r1.await(), r2.await()))
        }
        runCatching {
            if (playerNameDictionary.needsHupuStatsSync()) syncNbaPlayerNamesFromHupuStats(force = false)
        }
        val (ptsPool, rebPool, astPool) = pools
        val (homeRoster, awayRoster) = rosters
        val homeJerseys = homeRoster.associate { it.athleteId to it.jersey }
        val awayJerseys = awayRoster.associate { it.athleteId to it.jersey }
        val h = EspnParser.buildTeamSeasonLeaders(homeTeamId, ptsPool, rebPool, astPool, homeJerseys)
        val a = EspnParser.buildTeamSeasonLeaders(awayTeamId, ptsPool, rebPool, astPool, awayJerseys)
        val pairResult = Pair(localizeSeasonLeaders(h), localizeSeasonLeaders(a))
        if (!pairResult.first.isEmpty || !pairResult.second.isEmpty) memoryPut(memKey, pairResult)
        pairResult
    }

    private suspend fun loadOneTeamCoreStats(teamId: String, forceRefresh: Boolean): TeamSeasonProfileStats {
        val seasonYear = EspnParser.nbaSeasonYearFor(System.currentTimeMillis())
        val key = "nba_team_core_stats_v1_${seasonYear}_$teamId"
        if (!forceRefresh) {
            diskCache.read(key, 2 * 3600_000L)?.let { cached ->
                val p = EspnParser.parseTeamCoreStats(cached, teamId)
                if (p.avgPoints != null) return p
            }
        }
        for (yr in listOf(seasonYear, seasonYear - 1).distinct()) {
            val url = "https://sports.core.api.espn.com/v2/sports/basketball/leagues/nba/seasons/$yr/types/2/teams/$teamId/statistics?lang=en&region=us"
            val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            if (raw != null) {
                val p = EspnParser.parseTeamCoreStats(raw, teamId)
                if (p.avgPoints != null) {
                    diskCache.write(key, raw)
                    return p
                }
            }
            diskCache.readAnyAge(key)?.let { cached ->
                val p = EspnParser.parseTeamCoreStats(cached, teamId)
                if (p.avgPoints != null) return p
            }
        }
        return TeamSeasonProfileStats(teamEspnId = teamId)
    }

    suspend fun loadTeamSeasonProfiles(
        homeTeamId: String,
        awayTeamId: String,
        forceRefresh: Boolean = false,
    ): Pair<TeamSeasonProfileStats, TeamSeasonProfileStats> = withContext(Dispatchers.IO) {
        val memKey = "team_season_profiles_pair_v1_${homeTeamId}_${awayTeamId}"
        if (!forceRefresh) memoryGet<Pair<TeamSeasonProfileStats, TeamSeasonProfileStats>>(memKey, previewExtraMemTtl)?.let { return@withContext it }
        val (p1, p2, standings) = coroutineScope {
            val d1 = async { runCatching { loadOneTeamCoreStats(homeTeamId, forceRefresh) }.getOrDefault(TeamSeasonProfileStats(homeTeamId)) }
            val d2 = async { runCatching { loadOneTeamCoreStats(awayTeamId, forceRefresh) }.getOrDefault(TeamSeasonProfileStats(awayTeamId)) }
            val st = async { runCatching { loadLeagueStandingsList("basketball/nba", false) }.getOrDefault(emptyList()) }
            Triple(d1.await(), d2.await(), st.await())
        }
        fun merge(tid: String, p: TeamSeasonProfileStats): TeamSeasonProfileStats {
            val row = standings.firstOrNull { it.espnTeamId == tid }
            return p.copy(
                avgPoints = p.avgPoints ?: row?.avgPointsForText?.toDoubleOrNull(),
                avgPointsAgainst = row?.avgPointsAgainstText?.toDoubleOrNull(),
            )
        }
        val pairResult = Pair(merge(homeTeamId, p1), merge(awayTeamId, p2))
        if (pairResult.first.hasAny || pairResult.second.hasAny) memoryPut(memKey, pairResult)
        pairResult
    }

    suspend fun loadSingleTeamSeasonLeaders(
        teamId: String,
        forceRefresh: Boolean = false,
    ): TeamSeasonLeaders = withContext(Dispatchers.IO) {
        if (teamId.isBlank()) return@withContext TeamSeasonLeaders(teamEspnId = teamId)
        val (pools, roster) = coroutineScope {
            val p1 = async { runCatching { loadNbaAthleteStatPool("offensive.avgPoints", 100, forceRefresh) }.getOrDefault(emptyList()) }
            val p2 = async { runCatching { loadNbaAthleteStatPool("general.avgRebounds", 100, forceRefresh) }.getOrDefault(emptyList()) }
            val p3 = async { runCatching { loadNbaAthleteStatPool("offensive.avgAssists", 100, forceRefresh) }.getOrDefault(emptyList()) }
            val r = async { runCatching { loadNbaTeamRoster(teamId, forceRefresh) }.getOrDefault(emptyList()) }
            Pair(Triple(p1.await(), p2.await(), p3.await()), r.await())
        }
        val (ptsPool, rebPool, astPool) = pools
        val jerseys = roster.associate { it.athleteId to it.jersey }
        val built = EspnParser.buildTeamSeasonLeaders(teamId, ptsPool, rebPool, astPool, jerseys)
        localizeSeasonLeaders(built)
    }

    suspend fun loadSingleTeamSeasonProfile(
        teamId: String,
        forceRefresh: Boolean = false,
    ): TeamSeasonProfileStats = withContext(Dispatchers.IO) {
        if (teamId.isBlank()) return@withContext TeamSeasonProfileStats(teamEspnId = teamId)
        val (p, standings) = coroutineScope {
            val d1 = async { runCatching { loadOneTeamCoreStats(teamId, forceRefresh) }.getOrDefault(TeamSeasonProfileStats(teamId)) }
            val st = async { runCatching { loadLeagueStandingsList("basketball/nba", false) }.getOrDefault(emptyList()) }
            Pair(d1.await(), st.await())
        }
        val row = standings.firstOrNull { it.espnTeamId == teamId }
        p.copy(
            avgPoints = p.avgPoints ?: row?.avgPointsForText?.toDoubleOrNull(),
            avgPointsAgainst = p.avgPointsAgainst ?: row?.avgPointsAgainstText?.toDoubleOrNull(),
        )
    }

    suspend fun loadTeamLastGames(
        teamId: String,
        forceRefresh: Boolean = false,
    ): List<TeamRecentGame> = withContext(Dispatchers.IO) {
        if (teamId.isBlank() || !teamId.all { it.isDigit() }) return@withContext emptyList()
        val key = "nba_team_full_schedule_v1_$teamId"
        val memKey = "team_last5_games_mem_v1_$teamId"
        if (!forceRefresh) {
            memoryGet<List<TeamRecentGame>>(memKey, previewExtraMemTtl)?.let { return@withContext it }
            diskCache.read(key, 60 * 60_000L)?.let { raw ->
                EspnParser.parseTeamLastGames(raw, teamId, 5).takeIf { it.isNotEmpty() }?.let {
                    memoryPut(memKey, it)
                    return@withContext it
                }
            }
        }
        val url = "https://site.web.api.espn.com/apis/site/v2/sports/basketball/nba/teams/$teamId/schedule"
        val raw = httpGet(url, ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
            ?: httpGet(url.replace("site.web.api.espn.com", "site.api.espn.com"), ua = ESPN_UA, isHupu = false, connectTimeoutSec = 12, readTimeoutSec = 14)
        if (raw != null) {
            val games = EspnParser.parseTeamLastGames(raw, teamId, 5)
            if (games.isNotEmpty()) {
                diskCache.write(key, raw)
                memoryPut(memKey, games)
                return@withContext games
            }
        }
        diskCache.readAnyAge(key)?.let { EspnParser.parseTeamLastGames(it, teamId, 5) } ?: emptyList()
    }

    suspend fun loadTrendingKeywords(): List<String> = withContext(Dispatchers.IO) {
        val cachedHtml = diskCache.read("trending_src", 30 * 60_000L)
            ?: run {
                val html = httpGet("https://bbs.hupu.com/all-gambia", referer = "https://bbs.hupu.com/")
                if (html != null) diskCache.write("trending_src", html)
                html
            }
            ?: diskCache.readAnyAge("trending_src")
        cachedHtml?.let { HupuFeedParser.parseTrending(it) } ?: emptyList()
    }

    fun formatClock(ms: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.CHINA)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
        return sdf.format(Date(ms))
    }

    fun formatFullDate(ms: Long): String {
        val sdf = SimpleDateFormat("M月d日 HH:mm", Locale.CHINA)
        sdf.timeZone = TimeZone.getTimeZone("Asia/Shanghai")
        return sdf.format(Date(ms))
    }

    fun toThumb(url: String?): String? = HupuHtml.thumbUrl(url)
}
