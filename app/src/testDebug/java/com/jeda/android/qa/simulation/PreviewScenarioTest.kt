package com.jeda.android.qa.simulation

import com.jeda.android.ui.customer.ActivityPeriod
import com.jeda.android.ui.customer.activityData
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class PreviewScenarioTest {
    @Test fun registeredPresetStartsRegisteredButResumesExplicitGuest() {
        val preset = PreviewIdentity.Registered
        assertEquals(PreviewIdentity.Registered, startingOrResumedIdentity(preset, null))
        assertEquals(PreviewIdentity.Guest, startingOrResumedIdentity(preset, PreviewIdentity.Guest))
        assertEquals(PreviewIdentity.Guest, startingOrResumedIdentity(PreviewIdentity.Guest, null))
    }

    @Test fun heavyFixtureTotalsReconcileAcrossDailyWeeklyAndAppViews() {
        val date = Instant.parse("2026-12-06T16:30:00Z")
        val zone = ZoneId.of("UTC")
        val events = demoEvents(DemoPreset.Heavy, date, zone)
        val day = activityData(events, ActivityPeriod.Today, date, zone)
        val week = activityData(events, ActivityPeriod.Week, date, zone)
        assertEquals(listOf(9, 8), day.apps.values.toList())
        assertEquals(listOf(57, 56), week.apps.values.toList())
        assertEquals(17, day.total)
        assertEquals(113, week.total)
        assertEquals(week.total, week.buckets.sumOf { it.count })
        week.apps.forEach { (app, count) -> assertEquals(count, activityData(events, ActivityPeriod.Week, date, zone, app = app).total) }
    }
}
