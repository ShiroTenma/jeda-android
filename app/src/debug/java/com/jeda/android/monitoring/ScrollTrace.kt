package com.jeda.android.monitoring

import android.util.Log

/** Off by default, process-local, and never logs app identifiers or request/response contents. */
internal object ScrollTrace {
    var enabled = false
    private val first = mutableSetOf<Stage>()

    enum class Stage { SCROLL_RECEIVED, SCROLL_WITHOUT_PACKAGE, SCROLL_ACCEPTED, SCROLL_OUT_OF_SCOPE }

    fun reset() { first.clear() }
    fun once(stage: Stage) { if (enabled && first.add(stage)) record { stage.name } }
    inline fun record(message: () -> String) { if (enabled) Log.i("JedaScrollTrace", message()) }
}
