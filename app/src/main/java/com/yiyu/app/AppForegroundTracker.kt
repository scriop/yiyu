package com.yiyu.app

object AppForegroundTracker {
    @Volatile private var startedCount: Int = 0

    val isForeground: Boolean
        @Synchronized get() = startedCount > 0

    @Synchronized
    fun onActivityStarted() {
        startedCount++
    }

    @Synchronized
    fun onActivityStopped() {
        startedCount = (startedCount - 1).coerceAtLeast(0)
    }

    @Synchronized
    internal fun resetForTest() {
        startedCount = 0
    }
}
