package com.jeda.android.monitoring

internal object ScrollTrace {
    enum class Stage { SCROLL_RECEIVED, SCROLL_WITHOUT_PACKAGE, SCROLL_ACCEPTED, SCROLL_OUT_OF_SCOPE }

    fun reset() = Unit
    fun once(stage: Stage) = Unit
    inline fun record(message: () -> String) = Unit
}
