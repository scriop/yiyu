package com.yiyu.app

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

object AppForegroundTracker {
    @Volatile private var startedCount: Int = 0

    private val _foregroundFlow = MutableStateFlow(false)
    val foregroundFlow: StateFlow<Boolean>
        get() = _foregroundFlow

    val isForeground: Boolean
        @Synchronized get() = startedCount > 0

    @Synchronized
    fun onActivityStarted() {
        startedCount++
        _foregroundFlow.value = startedCount > 0
    }

    @Synchronized
    fun onActivityStopped() {
        startedCount = (startedCount - 1).coerceAtLeast(0)
        _foregroundFlow.value = startedCount > 0
    }

    @Synchronized
    internal fun resetForTest() {
        startedCount = 0
        _foregroundFlow.value = false
    }
}
