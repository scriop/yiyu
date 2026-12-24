package com.yiyu.app.data.auth

import android.content.Context
import android.content.SharedPreferences

interface CookieStore {
    fun cookieHeaderFor(host: String): String?
    fun saveCookieForHupu(cookie: String)
    fun clear()
    fun hasCookie(): Boolean
}

class LocalCookieStore(context: Context) : CookieStore {
    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences("hujrs_auth_local", Context.MODE_PRIVATE)

    override fun cookieHeaderFor(host: String): String? {
        if (host != "hupu.com" && !host.endsWith(".hupu.com")) return null
        val c = prefs.getString(KEY_COOKIE, null)?.trim()
        return if (c.isNullOrEmpty()) null else c
    }

    override fun saveCookieForHupu(cookie: String) {
        prefs.edit().putString(KEY_COOKIE, cookie.trim()).apply()
    }

    override fun clear() {
        prefs.edit().remove(KEY_COOKIE).apply()
    }

    override fun hasCookie(): Boolean = !prefs.getString(KEY_COOKIE, null).isNullOrBlank()

    private companion object {
        const val KEY_COOKIE = "hupu_cookie_local_only"
    }
}
