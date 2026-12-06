package com.jeda.android.monitoring

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.jeda.android.monitoring.intervention.PauseEnd

class JedaAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        ScrollTrace.record { "ACCESSIBILITY_CONNECTED" }
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
            ScrollTrace.record { "ACCESSIBILITY_DISCONNECTED" }
            if (MonitoringManager.controller.enabledFlow.value) {
                MonitoringManager.stopMonitoring(applicationContext, PauseEnd.ACCESSIBILITY_DISCONNECTED)
            }
        }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!MonitoringManager.controller.enabled) return
        event ?: return
        val packageName = event.packageName?.toString()
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                MonitoringManager.onWindowStateChanged(packageName, event.windowId)
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                ScrollTrace.once(ScrollTrace.Stage.SCROLL_RECEIVED)
                if (packageName == null) ScrollTrace.once(ScrollTrace.Stage.SCROLL_WITHOUT_PACKAGE)
                else MonitoringManager.scroll(packageName)
            }
        }
    }

    // Treat the foreground as ambiguous until another window event arrives.
    override fun onInterrupt() { MonitoringManager.foreground(null, PauseEnd.ACCESSIBILITY_INTERRUPTED) }

    companion object {
        var instance: JedaAccessibilityService? = null
            private set

        fun sendHome(): Boolean {
            return instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false
        }
    }
}
