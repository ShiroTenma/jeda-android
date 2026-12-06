package com.jeda.android.monitoring.visual

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

internal class VisualCaptureRun {
    private var counter = 0L
    private var current: Long? = null
    private val state = MutableStateFlow(false)
    val running = state.asStateFlow()

    @Synchronized fun begin(): Long? {
        if (current != null) return null
        return (++counter).also { current = it }
    }

    @Synchronized fun isCurrent(id: Long): Boolean = current == id

    @Synchronized fun ready(id: Long): Boolean {
        if (current != id) return false
        state.value = true
        return true
    }

    @Synchronized fun stop(id: Long? = null): Boolean {
        if (current == null || (id != null && current != id)) return false
        current = null
        state.value = false
        return true
    }
}
