package com.yiyu.app.ui.liquidglass

object AccentFillColors {
    val hexList: List<Long> = listOf(0xFFE81313L, 0xFF0072E6L, 0xFF7D4DFFL, 0xFF008565L, 0xFFA96500L)

    fun forAccent(accentIndex: Int): Long = hexList[accentIndex.coerceIn(0, hexList.lastIndex)]
}
