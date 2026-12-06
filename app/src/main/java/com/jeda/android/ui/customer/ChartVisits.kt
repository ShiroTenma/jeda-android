package com.jeda.android.ui.customer

import androidx.compose.runtime.staticCompositionLocalOf

internal data class ChartVisit(val plot: Plot, val period: ActivityPeriod, val app: String?, val day: Long)

/** In-memory presentation markers for one customer session, never for revealed data. */
internal class ChartVisits {
    private val signatures = LinkedHashMap<ChartVisit, Int>(16, .75f, true)
    fun shouldAnimate(visit: ChartVisit, signature: Int, meaningfulChange: Boolean) =
        meaningfulChange || signatures[visit] != signature

    fun shown(visit: ChartVisit, signature: Int) {
        signatures[visit] = signature
        if (signatures.size > 32) signatures.remove(signatures.keys.first())
    }

    fun clear() = signatures.clear()
}

internal val LocalChartVisits = staticCompositionLocalOf<ChartVisits?> { null }

internal fun plotHeight(plot: Plot, empty: Boolean) = if (!empty) plot.height else when (plot) {
    Plot.Profile -> 54
    Plot.App -> 60
    else -> plot.height
}
