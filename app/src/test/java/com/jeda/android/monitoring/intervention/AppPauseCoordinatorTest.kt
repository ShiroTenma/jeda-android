package com.jeda.android.monitoring.intervention

import org.junit.Assert.*
import org.junit.Test

class AppPauseCoordinatorTest {
    private var now = 1_000L
    private val pauses = AppPauseCoordinator { now }

    @Test fun `mindful pause leaves with the app and is not restored`() {
        assertTrue(pauses.offer(PauseKind.MINDFUL, "a", 8))
        assertNotNull(pauses.visible("a"))
        assertNull(pauses.visible("b"))
        assertNull(pauses.visible("a"))
    }

    @Test fun `extended pause stays app scoped with unchanged deadline`() {
        assertTrue(pauses.offer(PauseKind.EXTENDED, "a", 60))
        now += 1_005
        assertNull(pauses.visible(null))
        assertNull(pauses.visible("launcher"))
        assertFalse(pauses.offer(PauseKind.EXTENDED, "a", 180))
        assertEquals(59, pauses.visible("a")?.remaining(now))
        now = 61_000L
        assertNull(pauses.visible("a"))
    }

    @Test fun `same app visual decision supersedes mindful but invalid and duplicate responses do not`() {
        assertTrue(pauses.offer(PauseKind.MINDFUL, "a", 8))
        assertFalse(pauses.offer(PauseKind.MINDFUL, "a", 30))
        assertFalse(pauses.offer(PauseKind.EXTENDED, "a", 181))
        assertTrue(pauses.offer(PauseKind.EXTENDED, "a", 60))
        assertEquals(PauseKind.EXTENDED, pauses.visible("a")?.kind)
        pauses.clear(PauseKind.EXTENDED)
        assertNull(pauses.visible("a"))
    }
}
