package com.jeda.android.monitoring

import com.jeda.android.data.remote.BackendConfig

/** Optional run-scoped inputs and output sink; null uses normal local preferences and history. */
internal interface ProtectionRun {
    val config: BackendConfig
    fun isCurrent(): Boolean
    fun allows(packageName: String, guard: Guard): Boolean
    fun softCount(): Int
    fun event(event: ProtectionEvent)
}

internal enum class EventKind { SCROLL_OBSERVED, REQUEST, RESPONSE, STALE, DISPLAYED, DISPLAY_FAILED, RELEASED, STOPPED }
internal data class ProtectionEvent(
    val kind: EventKind,
    val guard: Guard? = null,
    val score: Double? = null,
    val durationSeconds: Int? = null,
    val latencyMillis: Long? = null,
    val accepted: Boolean? = null,
    val correlation: String? = null,
    val action: String? = null,
    val classifierConfidence: Double? = null,
    val exposureSeconds: Float? = null
)
