package com.jeda.android.qa

import android.os.SystemClock
import com.jeda.android.BuildConfig
import com.jeda.android.data.remote.BackendConfig
import com.jeda.android.monitoring.*
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.Instant
import java.util.UUID

internal enum class QaMethod(val title: String) {
    UI_PREVIEW("UI preview"), DIRECT_OVERLAY("Direct overlay"), SCORE_INJECTION("Score injection"),
    CONTROLLED_ENGINE("Controlled engine input"), LIVE_QA("Live protection")
}

internal object QaEvidence {
    val rows = MutableStateFlow(emptyList<String>())
        fun begin(method: QaMethod, guard: Guard) {
        val id = UUID.randomUUID().toString()
        rows.value = listOf("${Instant.now()} · $method · $guard · $id · Android ${BuildConfig.VERSION_NAME} debug")
    }
    fun record(event: ProtectionEvent) {
        // Only these known response labels may leave the process. Never serialize payloads, URLs,
        // package names, backend error text, settings, auth, images, or exception stacks.
        val decision = event.action?.takeIf { it in setOf("NONE", "SOFT_INTERVENTION", "HARD_INTERVENTION", "ELEVATED_MONITORING") }
        val details = listOfNotNull(event.guard?.name, event.score?.takeIf { it.isFinite() }?.let { "score=$it" },
            event.durationSeconds?.let { "pause=${it}s" }, event.latencyMillis?.let { "latency=${it}ms" },
            event.accepted?.let { "accepted=$it" }, decision,
            event.classifierConfidence?.takeIf { it.isFinite() && it in 0.0..1.0 }?.let { "classifierRisk=$it" },
            event.exposureSeconds?.takeIf { it.isFinite() && it >= 0f }?.let { "exposure=${it}s" },
            event.correlation?.takeIf { it.matches(Regex("[a-f0-9-]{36}")) })
        val previous = rows.value
        rows.value = (previous.take(1) + (previous.drop(1) + "${Instant.now()} · ${event.kind} ${details.joinToString(" ")}").takeLast(119))
    }
    fun clear() { rows.value = emptyList() }
}

internal class LiveQaRun(override val config: BackendConfig, private val target: String, private val install: Long,
    private val guard: Guard, private val authorized: () -> Boolean, private val stillInstalled: (String) -> Long?) : ProtectionRun {
    private val expires = SystemClock.elapsedRealtime() + 5 * 60_000L
    private var count = 0
    override fun isCurrent() = SystemClock.elapsedRealtime() < expires && authorized() && stillInstalled(target) == install
    override fun allows(packageName: String, guard: Guard) = packageName == target && guard == this.guard &&
        if (guard == Guard.SCROLL) TargetAppPolicy.isFdsScope(packageName) else TargetAppPolicy.isRrsScope(packageName)
    override fun softCount() = count
    override fun event(event: ProtectionEvent) {
        if (event.kind == EventKind.DISPLAYED && event.guard == Guard.SCROLL) count++
        QaEvidence.record(event)
    }
}
