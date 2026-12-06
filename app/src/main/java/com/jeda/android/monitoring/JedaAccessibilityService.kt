package com.jeda.android.monitoring

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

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
                MonitoringManager.stopMonitoring(applicationContext)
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
                MonitoringManager.foreground(packageName)
            }
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                ScrollTrace.once(ScrollTrace.Stage.SCROLL_RECEIVED)
                if (packageName == null) ScrollTrace.once(ScrollTrace.Stage.SCROLL_WITHOUT_PACKAGE)
                else MonitoringManager.scroll(packageName)
            }
        }
    }

    /**
     * Deliberately empty. UC-08 is the only sanctioned stop path, and the system
     * calls this whenever another accessibility service takes priority — wiring it
     * to stop would let an unrelated service silently end a monitoring session.
     */
    override fun onInterrupt() { MonitoringManager.foreground(null) }

    companion object {
        var instance: JedaAccessibilityService? = null
            private set

        fun sendHome(): Boolean {
            return instance?.performGlobalAction(GLOBAL_ACTION_HOME) ?: false
        }
    }
}
