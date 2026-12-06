package com.jeda.android.ui.customer

import org.junit.Assert.*
import org.junit.Test

class ChartPresentationTest {
    @Test fun unchangedChartDoesNotReplayButPeriodOrDatasetChangesDo() {
        val visits = ChartVisits()
        val week = ChartVisit(Plot.Insights, ActivityPeriod.Week, null, 123L)
        val today = week.copy(period = ActivityPeriod.Today)
        assertTrue(visits.shouldAnimate(week, 42, meaningfulChange = false))
        visits.shown(week, 42)
        assertFalse(visits.shouldAnimate(week, 42, meaningfulChange = false))
        assertTrue(visits.shouldAnimate(week, 43, meaningfulChange = false))
        assertTrue(visits.shouldAnimate(today, 42, meaningfulChange = false))
        assertTrue(visits.shouldAnimate(week, 42, meaningfulChange = true))
    }

    @Test fun newSessionDoesNotInheritVisitsAndEmptyAppPlotIsCompact() {
        val visit = ChartVisit(Plot.App, ActivityPeriod.Week, "demo", 123L)
        val a = ChartVisits()
        a.shown(visit, 3)
        assertTrue(ChartVisits().shouldAnimate(visit, 3, meaningfulChange = false))
        assertEquals(60, plotHeight(Plot.App, true))
        assertEquals(116, plotHeight(Plot.App, false))
        assertEquals(54, plotHeight(Plot.Profile, true))
    }
}
