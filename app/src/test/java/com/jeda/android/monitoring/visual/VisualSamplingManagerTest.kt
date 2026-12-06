package com.jeda.android.monitoring.visual

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VisualSamplingManagerTest {

    @Test
    fun `visual status only becomes active after startup and cannot be revived by stale callbacks`() {
        val run = VisualCaptureRun()
        val first = run.begin()!!
        assertFalse(run.running.value)
        assertTrue(run.ready(first))
        assertTrue(run.running.value)
        run.stop()
        assertFalse(run.running.value)
        assertFalse(run.ready(first))
        val second = run.begin()!!
        run.stop(first)
        assertTrue(run.ready(second))
    }

    @Test fun `stop invalidates pending startup`() {
        val run = VisualCaptureRun()
        val id = run.begin()!!
        assertTrue(run.stop())
        assertFalse(run.ready(id))
        assertFalse(run.running.value)
    }
}
