package com.yiyu.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object OfflineBannerLogic {
    fun offlineBannerMessage(online: Boolean, hasCachedContent: Boolean, lastSuccessMs: Long): String {
        if (online || !hasCachedContent) return ""
        return if (lastSuccessMs > 0L) {
            val fmt = SimpleDateFormat("HH:mm", Locale.CHINA).apply {
                timeZone = TimeZone.getTimeZone("Asia/Shanghai")
            }
            "离线模式 · 缓存更新于 " + fmt.format(Date(lastSuccessMs))
        } else {
            "离线模式 · 展示本地缓存"
        }
    }
}
