package com.yiyu.app.ui.liquidglass

object AppHapticLogic {
    const val SELECTION_TICK: Int = 4
    const val TOGGLE_TICK: Int = 3
    const val EMPHASIS_TICK: Int = 6

    fun constantForSelection(): Int = SELECTION_TICK
    fun constantForToggle(): Int = TOGGLE_TICK
    fun constantForEmphasis(): Int = EMPHASIS_TICK

    fun shouldPlay(enabled: Boolean, valueChanged: Boolean): Boolean = enabled && valueChanged
}
