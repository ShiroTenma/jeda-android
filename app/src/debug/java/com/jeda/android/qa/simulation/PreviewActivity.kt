package com.jeda.android.qa.simulation

import com.jeda.android.monitoring.GuardHistory.Entry
import com.jeda.android.monitoring.intervention.PauseKind
import java.time.Instant
import java.time.ZoneId

internal enum class DemoPreset(val label: String, val counts: List<Int>) {
    Off("History disabled", emptyList()), Zero("Zero", List(7) { 0 }), Light("Light", listOf(1,0,0,1,0,0,2)),
    Typical("Typical", listOf(4,6,3,5,2,4,8)), Heavy("Heavy", listOf(12,16,10,24,14,20,17)),
    Mixed("Mixed Scroll and Visual", listOf(4,6,3,5,2,4,8)), Partial("Incomplete coverage", listOf(0,0,0,0,2,4,8)),
    LongNames("Long app labels", listOf(4,6,3,5,2,4,8))
}
internal val virtualApps = mapOf("demo.social.a" to "Photo feed", "demo.social.b" to "Community feed", "demo.visual.c" to "Test browser")
internal fun demoEvents(preset: DemoPreset, anchor: Instant, zone: ZoneId): List<Entry> = buildList {
    val date = anchor.atZone(zone).toLocalDate()
    preset.counts.forEachIndexed { index, count ->
        val day = date.minusDays(6L - index)
        val limit = if (day == date) (anchor.epochSecond - date.atStartOfDay(zone).toEpochSecond()).coerceAtLeast(0L) else 75_600L
        fun event(i: Int, kind: PauseKind, app: String) = Entry(day.atStartOfDay(zone).toInstant().plusSeconds((i + 1) * limit / (count + 3)).toEpochMilli(),
            kind, app, "demo-$index-$i")
        repeat(count) { add(event(it, PauseKind.MINDFUL, if (it % 2 == 0) "demo.social.a" else "demo.social.b")) }
        if (preset == DemoPreset.Mixed && index % 2 == 0) add(event(count, PauseKind.EXTENDED, "demo.visual.c"))
    }
}
