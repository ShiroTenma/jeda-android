package com.jeda.android.monitoring

import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationContentFormatterTest {
    @Test
    fun `target foreground status does not reveal the monitored app`() {
        val content = NotificationContentFormatter.format(
            enabled = true,
            state = MonitoringState.MONITORING,
            packageName = "com.instagram.android"
        )

        assertEquals("JEDA protection is on", content.title)
        assertEquals("Open JEDA to review protection status.", content.text)
    }

    @Test
    fun `non target foreground status is neutral`() {
        val content = NotificationContentFormatter.format(
            enabled = true,
            state = MonitoringState.IDLE,
            packageName = "com.whatsapp"
        )

        assertEquals("JEDA protection is on", content.title)
        assertEquals("Open JEDA to review protection status.", content.text)
    }

    @Test
    fun `disabled monitoring has stopped status`() {
        val content = NotificationContentFormatter.format(
            enabled = false,
            state = MonitoringState.IDLE,
            packageName = null
        )

        assertEquals("JEDA protection is off", content.title)
        assertEquals("Monitoring stopped.", content.text)
    }
}
