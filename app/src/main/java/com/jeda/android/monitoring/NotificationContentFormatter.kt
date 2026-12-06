package com.jeda.android.monitoring

data class NotificationContent(val title: String, val text: String)

object NotificationContentFormatter {
    @Suppress("UNUSED_PARAMETER")
    fun format(enabled: Boolean, state: MonitoringState, packageName: String?): NotificationContent =
        if (enabled) NotificationContent("JEDA protection is on", "Open JEDA to review protection status.")
        else NotificationContent("JEDA protection is off", "Monitoring stopped.")
}
