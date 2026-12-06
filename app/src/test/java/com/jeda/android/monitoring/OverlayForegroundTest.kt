package com.jeda.android.monitoring

import com.jeda.android.monitoring.intervention.AppPauseCoordinator
import com.jeda.android.monitoring.intervention.PauseKind
import org.junit.Assert.*
import org.junit.Test

class OverlayForegroundTest {
    @Test fun overlayWindowDoesNotReplaceTargetOrRestartMindfulDeadline() {
        val controller = MonitoringController().apply { start(); onForegroundPackage("selected.test") }
        var now = 1000L
        val pauses = AppPauseCoordinator { now }
        assertTrue(pauses.offer(PauseKind.MINDFUL, "selected.test", 8))
        val pause = checkNotNull(pauses.visible(controller.foregroundPackage))
        now += 2100
        assertFalse(controller.updateWindowForeground("jeda.test", 55, "jeda.test", 55) { it })
        assertSame(pause, pauses.visible(controller.foregroundPackage))
        assertEquals(6, pause.remaining(now))
        assertTrue(pauses.acknowledge(pause))
        assertFalse(pauses.acknowledge(pause))
        now = pause.deadline
        assertNull(pauses.visible(controller.foregroundPackage))
    }

    @Test fun realJedaActivityWindowAndOtherAppsAreNeverIgnored() {
        val c = MonitoringController().apply { start(); onForegroundPackage("selected.test") }
        assertTrue(c.updateWindowForeground("jeda.test", 54, "jeda.test", 55) { if (it == "selected.test") it else null })
        assertNull(c.foregroundPackage)
        c.onForegroundPackage("selected.test")
        assertTrue(c.updateWindowForeground("other.test", 55, "jeda.test", 55) { if (it == "selected.test") it else null })
        assertNull(c.foregroundPackage)
    }

    @Test fun missingOrInvalidWindowIdentityIsNotAnOverlayMatch() {
        val c = MonitoringController().apply { start() }
        assertTrue(c.updateWindowForeground("jeda.test", 55, "jeda.test", null) { it })
        assertTrue(c.updateWindowForeground("jeda.test", -1, "jeda.test", -1) { it })
        assertTrue(c.updateWindowForeground("jeda.test", Int.MAX_VALUE, "jeda.test", Int.MAX_VALUE) { it })
    }

    @Test fun extendedPauseResumesOnlyOnItsOwnAppWithoutRestartOrDuplicateAcknowledgement() {
        val c = MonitoringController().apply { start(); onForegroundPackage("selected.test") }
        var now = 1000L
        val pauses = AppPauseCoordinator { now }
        assertTrue(pauses.offer(PauseKind.EXTENDED, "selected.test", 60))
        val pause = checkNotNull(pauses.visible(c.foregroundPackage))
        assertTrue(pauses.acknowledge(pause))
        assertFalse(c.updateWindowForeground("jeda.test", 55, "jeda.test", 55) { it })
        assertTrue(c.updateWindowForeground("launcher.test", 56, "jeda.test", 55) { it })
        assertNull(pauses.visible(c.foregroundPackage))
        now += 3000
        assertTrue(c.updateWindowForeground("selected.test", 57, "jeda.test", null) { it })
        assertSame(pause, pauses.visible(c.foregroundPackage))
        assertEquals(57, pause.remaining(now))
        assertFalse(pauses.acknowledge(pause))
        pauses.clear()
        assertNull(pauses.visible(c.foregroundPackage))
    }
}
