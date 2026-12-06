package com.jeda.android.ui.customer

import com.jeda.android.monitoring.GuardHistory.Entry
import com.jeda.android.monitoring.intervention.PauseKind
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class ActivityDataTest {
    private val now = Instant.parse("2026-12-05T02:00:00Z")
    private val zone = ZoneId.of("America/New_York")
    private val a = Entry(now.minusSeconds(600).toEpochMilli(), PauseKind.MINDFUL, "a")
    private val b = Entry(now.minusSeconds(605).toEpochMilli(), PauseKind.EXTENDED, "b")
    @Test fun hiddenVisualDoesNotAffectAnyAggregate() {
        assertEquals(activityData(listOf(a), ActivityPeriod.Today, now, zone),
            activityData(listOf(a, b), ActivityPeriod.Today, now, zone))
        assertEquals(2, activityData(listOf(a, b), ActivityPeriod.Today, now, zone, reveal = true).total)
    }
    @Test fun localHourAndPackageAreExactAndDuplicatesDoNotCount() {
        val early = Entry(now.minusSeconds(23 * 3600L).toEpochMilli(), PauseKind.MINDFUL, "a")
        val result = activityData(listOf(a, a, b, early), ActivityPeriod.Today, now, zone, app = "a")
        assertEquals(listOf(0, 0, 0, 0, 0, 1), result.buckets.map { it.count })
        assertEquals(2, activityData(listOf(a, early), ActivityPeriod.Week, now, zone).total)
    }
}
