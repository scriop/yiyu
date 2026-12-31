package com.yiyu.app

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Bundle
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.Uri
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.memory.MemoryCache
import com.yiyu.app.data.AppRepository
import com.yiyu.app.data.HttpStringMapper
import com.yiyu.app.data.OkHttpImageFetcher
import com.yiyu.app.data.auth.CookieStore
import com.yiyu.app.data.auth.LocalCookieStore
import java.io.File
import java.util.concurrent.TimeUnit

class HuJrsApp : Application(), SingletonImageLoader.Factory {

    val cookieStore: CookieStore by lazy { LocalCookieStore(this) }
    val repository: AppRepository by lazy { AppRepository(this, cookieStore) }
    private val imageHttpCache: okhttp3.Cache by lazy { okhttp3.Cache(File(cacheDir, "image_http_cache"), 128L * 1024L * 1024L) }

    fun imageDiskCacheBytes(): Long = runCatching { imageHttpCache.size() }.getOrDefault(0L)

    fun clearImageDiskCache() {
        runCatching { imageHttpCache.evictAll() }
    }

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : Application.ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) = AppForegroundTracker.onActivityStarted()
            override fun onActivityStopped(activity: Activity) = AppForegroundTracker.onActivityStopped()
            override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
            override fun onActivityResumed(activity: Activity) = Unit
            override fun onActivityPaused(activity: Activity) = Unit
            override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
            override fun onActivityDestroyed(activity: Activity) = Unit
        })
    }

    override fun newImageLoader(context: Context): ImageLoader {
        val imageClient = okhttp3.OkHttpClient.Builder()
            .cache(imageHttpCache)
            .addNetworkInterceptor { chain ->
                val resp = chain.proceed(chain.request())
                resp.newBuilder()
                    .removeHeader("Pragma")
                    .removeHeader("Expires")
                    .header("Cache-Control", "public, max-age=2592000")
                    .build()
            }
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
        return ImageLoader.Builder(context)
            .memoryCache(MemoryCache.Builder().maxSizePercent(context, 0.25).build())
            .components {
                add(HttpStringMapper(), String::class)
                add(OkHttpImageFetcher.Factory(imageClient), Uri::class)
                if (Build.VERSION.SDK_INT >= 28) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }
}
