package com.jeda.android.monitoring

import org.junit.Assert.*
import org.junit.Test

class AppSelectionTest {
    private val a = "com.instagram.android"
    private val b = "com.android.chrome"
    @Test fun installedIdentityBindsSelection() {
        val rows = AppSelections(mapOf(a to AppSelection(10L, setOf(Guard.SCROLL))))
        assertEquals(setOf(Guard.SCROLL), rows.selected(a, 10L))
        assertTrue(rows.selected(a, 11L).isEmpty())
        assertTrue(rows.selected(a, null).isEmpty())
    }
    @Test fun batchRejectsUnsupportedOrMissingAppsAndDefaultsToScroll() {
        val updated = AppSelections().add(setOf(a, b, "private"), mapOf(a to 10L, b to 11L, "private" to 12L), false)
        assertEquals(setOf(a), updated.rows.keys)
        assertEquals(setOf(Guard.SCROLL), updated.selected(a, 10L))
        assertEquals(setOf(Guard.VISUAL), updated.add(setOf(b), mapOf(b to 11L), true).selected(b, 11L))
    }
}
