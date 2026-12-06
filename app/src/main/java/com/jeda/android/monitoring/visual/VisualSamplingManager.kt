package com.jeda.android.monitoring.visual

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import com.jeda.android.BuildConfig
import com.jeda.android.auth.AuthSessionManager
import com.jeda.android.data.remote.BackendRepository
import com.jeda.android.data.remote.BackendSettings
import com.jeda.android.monitoring.MonitoringManager
import com.jeda.android.monitoring.ObservationGeneration
import com.jeda.android.monitoring.Scoring
import com.jeda.android.monitoring.Guard
import com.jeda.android.monitoring.EventKind
import com.jeda.android.monitoring.PauseDecision
import com.jeda.android.monitoring.ProtectionEvent
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object VisualSamplingManager {
    private val capture = VisualCaptureRun()
    val isServiceRunning = capture.running
    private val _starting = MutableStateFlow(false)
    internal val starting = _starting.asStateFlow()
    private val _status = MutableStateFlow(Scoring.WAITING)
    internal val status = _status.asStateFlow()
    private val generation = ObservationGeneration()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var frameJob: Job? = null
    private var contentVisible = true
    private var closedAt = 0L
    internal var currentIntervalMillis = 3_000L
        private set

    internal fun eligible() = BuildConfig.DEBUG && AuthSessionManager.sessionFlow.value.isPro &&
        MonitoringManager.backendConfig().useHttps && MonitoringManager.backendConfig().token.isNotBlank() &&
        MonitoringManager.controller.enabled && MonitoringManager.deviceReady()

    internal fun canRestrict(packageName: String) = isServiceRunning.value && eligible() && MonitoringManager.selected(packageName, Guard.VISUAL)
    internal fun markDisplayUnavailable() { _status.value = Scoring.DISPLAY_UNAVAILABLE }
    internal fun isCurrent(id: Long) = capture.isCurrent(id)

    internal fun reconcile() {
        val foreground = MonitoringManager.controller.foregroundPackage
        val target = foreground?.takeIf { canRestrict(it) && contentVisible && MonitoringManager.unlocked() &&
            !MonitoringManager.blocksCapture(it) && SystemClock.elapsedRealtime() >= closedAt }
        if (generation.move(target, SystemClock.elapsedRealtime())) {
            frameJob?.cancel(); frameJob = null
            currentIntervalMillis = 3_000L
        }
    }

    internal fun observation(): ObservationGeneration.Stamp? {
        reconcile()
        return generation.current.takeIf { frameJob?.isActive != true }
    }

    internal fun onVisibilityChanged(id: Long, visible: Boolean) {
        if (!isCurrent(id)) return
        contentVisible = visible
        reconcile()
    }

    internal fun onFrameCaptured(id: Long, stamp: ObservationGeneration.Stamp, jpeg: ByteArray) {
        reconcile()
        if (!isCurrent(id) || !generation.accepts(stamp) || frameJob?.isActive == true || jpeg.size !in 1..524288) return
        val config = MonitoringManager.backendConfig()
        val run = MonitoringManager.scopedRun
        val idForEvidence = if (run != null) java.util.UUID.randomUUID().toString() else null
        val exposure = (SystemClock.elapsedRealtime() - stamp.since) / 1000f
        frameJob = scope.launch {
            val start = SystemClock.elapsedRealtime()
            run?.event(ProtectionEvent(EventKind.REQUEST, Guard.VISUAL, correlation = idForEvidence))
            val result = BackendRepository.analyzeFrame(jpeg, stamp.session, exposure,
                MonitoringManager.softCount(), java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY), config)
            if (!isCurrent(id) || !generation.accepts(stamp) || !canRestrict(stamp.packageName) || config != MonitoringManager.backendConfig() || run !== MonitoringManager.scopedRun) {
                run?.event(ProtectionEvent(EventKind.STALE, Guard.VISUAL, correlation = idForEvidence))
                return@launch
            }
            val response = result.getOrNull()
            val decision = PauseDecision.visual(response, exposure)
            run?.event(ProtectionEvent(EventKind.RESPONSE, Guard.VISUAL, response?.rrs, decision.pauseSeconds,
                SystemClock.elapsedRealtime() - start, decision.valid, idForEvidence, response?.action,
                classifierConfidence = response?.visualConfidence, exposureSeconds = exposure))
            if (!decision.valid || response == null) {
                _status.value = Scoring.UNAVAILABLE
                return@launch
            }
            _status.value = Scoring.AVAILABLE
            currentIntervalMillis = if (response.samplingIntervalSeconds == 2) 2_000L else 3_000L
            // Preserve the prototype wire policy; never use time from another target or pretend a minimum exposure.
            if (decision.pauseSeconds != null) {
                closedAt = SystemClock.elapsedRealtime() + decision.pauseSeconds * 1000L + 60_000L
                MonitoringManager.extendedPause(stamp.packageName, decision.pauseSeconds)
            }
        }
    }

    fun startService(context: Context, resultCode: Int, data: Intent) {
        if (!eligible()) return
        val id = capture.begin() ?: return
        _starting.value = true
        _status.value = Scoring.WAITING
        val intent = Intent(context, MediaProjectionService::class.java).apply {
            action = MediaProjectionService.ACTION_START
            putExtra(MediaProjectionService.EXTRA_RUN_ID, id)
            putExtra(MediaProjectionService.EXTRA_RESULT_CODE, resultCode)
            putExtra(MediaProjectionService.EXTRA_RESULT_DATA, data)
        }
        try { context.startForegroundService(intent) }
        catch (_: RuntimeException) { projectionStopped(id); _status.value = Scoring.UNAVAILABLE }
    }

    internal fun projectionStarted(id: Long): Boolean {
        if (!eligible() || !capture.ready(id)) return false
        _starting.value = false
        contentVisible = true
        reconcile()
        return true
    }

    internal fun projectionStopped(id: Long? = null): Boolean {
        if (!capture.stop(id)) return false
        _starting.value = false
        _status.value = Scoring.WAITING
        generation.reset()
        frameJob?.cancel(); frameJob = null
        closedAt = 0L
        currentIntervalMillis = 3_000L
        MonitoringManager.clearVisualPause()
        return true
    }

    fun stopService(context: Context) {
        if (projectionStopped()) context.stopService(Intent(context, MediaProjectionService::class.java))
    }
}
