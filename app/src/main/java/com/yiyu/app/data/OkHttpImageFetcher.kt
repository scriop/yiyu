package com.yiyu.app.data

import coil3.Uri
import coil3.toUri
import coil3.ImageLoader
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.map.Mapper
import coil3.request.Options
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.io.IOException

class OkHttpImageFetcher(
    private val url: String,
    private val client: OkHttpClient,
) : Fetcher {

    override suspend fun fetch(): FetchResult = withContext(Dispatchers.IO) {
        val host = url.toHttpUrlOrNull()?.host.orEmpty()
        val reqBuilder = Request.Builder()
            .url(url)
            .header("User-Agent", AppRepository.MOBILE_UA)
            .header("Accept", "image/webp,image/*,*/*;q=0.8")
        if (host.endsWith("hoopchina.com.cn") || host.endsWith("hupu.com")) {
            reqBuilder.header("Referer", "https://bbs.hupu.com/")
        }
        client.newCall(reqBuilder.build()).execute().use { resp ->
            if (!resp.isSuccessful) throw IOException("HTTP ${resp.code}")
            val body = resp.body ?: throw IOException("empty image body")
            val bytes = body.bytes()
            val mime = resp.header("Content-Type")?.substringBefore(";")?.trim()?.takeIf { it.isNotBlank() }
            SourceFetchResult(
                ImageSource(okio.Buffer().write(bytes), okio.FileSystem.SYSTEM),
                mime,
                DataSource.NETWORK,
            )
        }
    }

    class Factory(private val client: OkHttpClient) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val scheme = data.scheme?.lowercase()
            if (scheme != "http" && scheme != "https") return null
            return OkHttpImageFetcher(data.toString(), client)
        }
    }
}

class HttpStringMapper : Mapper<String, coil3.Uri> {
    override fun map(data: String, options: Options): coil3.Uri? {
        val t = data.trim()
        return if (t.startsWith("https://") || t.startsWith("http://")) t.toUri() else null
    }
}
