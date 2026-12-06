package com.jeda.android.qa.simulation

import com.jeda.android.ui.customer.ActivityPeriod
import com.jeda.android.ui.customer.activityData
import java.time.Instant
import java.time.ZoneOffset
import org.junit.Test
import org.junit.Assert.*

class PreviewActivityTest {
    @Test fun oneVirtualDatasetBalancesAndHidesVisualBeforeAggregation() {
        val now = Instant.parse("2026-12-05T00:08:00Z")
        val events = demoEvents(DemoPreset.Mixed, now, ZoneOffset.UTC)
        val hidden = activityData(events, ActivityPeriod.Week, now, ZoneOffset.UTC)
        assertEquals(32, hidden.total)
        assertEquals(hidden.total, hidden.buckets.sumOf { it.count })
        assertEquals(hidden.total, hidden.apps.values.sum())
        assertFalse(hidden.apps.containsKey("demo.visual.c"))
        assertEquals(36, activityData(events, ActivityPeriod.Week, now, ZoneOffset.UTC, reveal = true).total)
    }
}
