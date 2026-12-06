package com.jeda.android.monitoring.intervention

internal enum class PauseKind(val durations: IntRange) { MINDFUL(1..30), EXTENDED(60..180) }

internal enum class PauseEnd {
    DEADLINE, TARGET_LEFT, LEAVE_ACTION, STOP, DEVICE_NOT_READY, SCREEN_LOCKED,
    ACCESSIBILITY_DISCONNECTED, ACCESSIBILITY_INTERRUPTED, GUARD_DISABLED, CAPTURE_UNAVAILABLE,
    DISPLAY_FAILED, SUPERSEDED
}

internal class AppPauseCoordinator(
    private val onEnded: (PauseKind, PauseEnd) -> Unit = { _, _ -> },
    private val now: () -> Long
) {
    data class Pause(val kind: PauseKind, val packageName: String, val deadline: Long, val seconds: Int) {
        fun remaining(now: Long) = ((deadline - now + 999) / 1000).coerceAtLeast(0).toInt()
    }
    private var active: Pause? = null
    private var shown = false
    fun offer(kind: PauseKind, packageName: String, seconds: Int): Boolean {
        if (seconds !in kind.durations || packageName.isBlank()) return false
        val previous = current()
        if (previous != null && !(previous.packageName == packageName &&
                previous.kind == PauseKind.MINDFUL && kind == PauseKind.EXTENDED)) return false
        if (previous != null) clear(reason = PauseEnd.SUPERSEDED)
        active = Pause(kind, packageName, now() + seconds * 1000L, seconds)
        shown = false
        return true
    }
    fun current(): Pause? {
        if (active?.let { now() >= it.deadline } == true) clear(reason = PauseEnd.DEADLINE)
        return active
    }
    fun visible(packageName: String?, mismatch: PauseEnd = PauseEnd.TARGET_LEFT): Pause? {
        val pause = current() ?: return null
        if (pause.packageName == packageName) return pause
        if (pause.kind == PauseKind.MINDFUL) clear(reason = mismatch)
        return null
    }
    fun acknowledge(pause: Pause): Boolean {
        if (current() !== pause || shown) return false
        shown = true
        return true
    }
    fun clear(kind: PauseKind? = null, reason: PauseEnd = PauseEnd.STOP) {
        val previous = active ?: return
        if (kind != null && previous.kind != kind) return
        active = null
        shown = false
        onEnded(previous.kind, reason)
    }
}
