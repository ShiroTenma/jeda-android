package com.jeda.android.ui.customer

import com.jeda.android.monitoring.GuardHistory.Entry
import com.jeda.android.monitoring.intervention.PauseKind
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal enum class ActivityPeriod(val title: String) { Today("Today"), Week("Last 7 days") }
internal data class ActivityBucket(val label: String, val description: String, val count: Int)
internal data class ActivityData(val buckets: List<ActivityBucket>, val apps: Map<String, Int>, val scroll: Int, val visual: Int) {
    val total get() = scroll + visual
}
internal fun activityData(entries: List<Entry>, period: ActivityPeriod, now: Instant, zone: ZoneId,
    reveal: Boolean = false, app: String? = null): ActivityData {
    val today = now.atZone(zone).toLocalDate()
    val first = today.minusDays(if (period == ActivityPeriod.Week) 6 else 0)
    val visible = entries.asSequence().filter { (reveal || it.kind == PauseKind.MINDFUL) && (app == null || app == it.app) }
        .filter { it.at <= now.toEpochMilli() && it.at >= now.minusSeconds(30L * 86_400).toEpochMilli() }
        .distinctBy { it.id }.map { it to Instant.ofEpochMilli(it.at).atZone(zone) }
        .filter { it.second.toLocalDate() in first..today }.toList()
    val buckets = if (period == ActivityPeriod.Today) List(6) { i ->
        val h = (i * 4).toString().padStart(2, '0')
        val end = ((i + 1) * 4).toString().padStart(2, '0')
        ActivityBucket(h, "$h:00–$end:00", visible.count { it.second.hour / 4 == i })
    } else List(7) { i ->
        val date = first.plusDays(i.toLong())
        ActivityBucket(date.format(DateTimeFormatter.ofPattern("EEE")), date.format(DateTimeFormatter.ofPattern("EEEE, MMM d")),
            visible.count { it.second.toLocalDate() == date })
    }
    return ActivityData(buckets, visible.groupingBy { it.first.app }.eachCount(),
        visible.count { it.first.kind == PauseKind.MINDFUL }, visible.count { it.first.kind == PauseKind.EXTENDED })
}
