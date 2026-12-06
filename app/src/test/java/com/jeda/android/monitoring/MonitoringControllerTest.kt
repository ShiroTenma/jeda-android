package com.jeda.android.monitoring

import org.junit.Assert.assertEquals
import org.junit.Test

class MonitoringControllerTest {
    @Test
    fun `non-target apps do not trigger monitoring`() {
        val controller = MonitoringController()
        controller.start()
        assertEquals(MonitoringState.IDLE, controller.state)

        controller.onForegroundPackage("com.whatsapp")
        assertEquals(MonitoringState.IDLE, controller.state)
    }

    @Test
    fun `target apps transition to monitoring state`() {
        val controller = MonitoringController()
        controller.start()
        assertEquals(MonitoringState.IDLE, controller.state)

        val newState = controller.onForegroundPackage("com.instagram.android")
        assertEquals(MonitoringState.MONITORING, newState)
        assertEquals(MonitoringState.MONITORING, controller.state)
    }

    @Test
    fun `stop clears enabled flag and resets state`() {
        val controller = MonitoringController()
        controller.start()
        assertEquals(true, controller.enabled)
        assertEquals(MonitoringState.IDLE, controller.state)

        controller.stop()
        assertEquals(false, controller.enabled)
        assertEquals(MonitoringState.IDLE, controller.state)
    }

    @Test
    fun `disabled monitoring stays idle regardless of package`() {
        val controller = MonitoringController()
        // disabled by default
        assertEquals(false, controller.enabled)
        assertEquals(MonitoringState.IDLE, controller.state)

        controller.onForegroundPackage("com.instagram.android")
        assertEquals(MonitoringState.IDLE, controller.state)
    }

    @Test
    fun `intervention takes priority over cooldown and monitoring`() {
        val controller = MonitoringController()
        controller.start()
        controller.onForegroundPackage("com.instagram.android")

        val state = controller.updateMonitoringState(
            isInterventionActive = true,
            isCooldown = true
        )
        assertEquals(MonitoringState.INTERVENTION, state)
    }

    @Test
    fun `cooldown suppresses monitoring when target app is foreground`() {
        val controller = MonitoringController()
        controller.start()
        controller.onForegroundPackage("com.instagram.android")

        val state = controller.updateMonitoringState(
            isInterventionActive = false,
            isCooldown = true
        )
        assertEquals(MonitoringState.COOLDOWN, state)
    }

    @Test
    fun `browser package transitions controller to monitoring state`() {
        val controller = MonitoringController()
        controller.start()

        val state = controller.onForegroundPackage("com.android.chrome")
        assertEquals(MonitoringState.MONITORING, state)
    }

    @Test
    fun `disabled controller stays idle even when intervention or cooldown flags are set`() {
        val controller = MonitoringController()
        val state = controller.updateMonitoringState(
            isInterventionActive = true,
            isCooldown = true
        )
        assertEquals(MonitoringState.IDLE, state)
    }
}