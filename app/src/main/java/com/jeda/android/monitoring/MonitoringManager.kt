package com.jeda.android.monitoring

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.app.KeyguardManager
import android.os.PowerManager
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.jeda.android.auth.AuthSessionManager
import com.jeda.android.data.remote.BackendRepository
import com.jeda.android.data.remote.BackendSettings
import com.jeda.android.monitoring.behavior.BehavioralAggregator
import com.jeda.android.monitoring.behavior.BehavioralSnapshot
import com.jeda.android.monitoring.behavior.SystemBehaviorClock
import com.jeda.android.monitoring.intervention.AppPauseCoordinator
import com.jeda.android.monitoring.intervention.InterventionController
import com.jeda.android.monitoring.intervention.PauseKind
import com.jeda.android.monitoring.intervention.PauseEnd
import com.jeda.android.monitoring.intervention.PrefsTimestampStore
import com.jeda.android.monitoring.visual.VisualSamplingManager
import com.jeda.android.ui.intervention.InterventionOverlay
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

internal enum class Scoring { WAITING, AVAILABLE, UNAVAILABLE, DISPLAY_UNAVAILABLE }

object MonitoringManager {
    val controller = MonitoringController()
    internal val aggregator = BehavioralAggregator(clock = object : com.jeda.android.monitoring.behavior.BehaviorClock {
        override fun nowMillis(): Long = SystemClock.elapsedRealtime()
    })
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val pauses = AppPauseCoordinator(onEnded = { kind, reason ->
        ScrollTrace.record { "PAUSE_ENDED kind=$kind reason=$reason" }
    }, now = SystemClock::elapsedRealtime)
    private val behaviorGeneration = ObservationGeneration()
    private val _scrollIntent = MutableStateFlow(true)
    internal val scrollIntent = _scrollIntent.asStateFlow()
    private val _scrollStatus = MutableStateFlow(Scoring.WAITING)
    internal val scrollStatus = _scrollStatus.asStateFlow()
    private val render = MutableStateFlow<PauseRender?>(null)
    private var heartbeat: Job? = null
    private var run: ProtectionRun? = null
    internal val scopedRun get() = run
    private var scoring: Job? = null
    private var behaviorCooldown = 0L
    private var startedNotifications = false
    private lateinit var app: Context
    lateinit var interventions: InterventionController
        private set

    fun init(context: Context) {
        if (::app.isInitialized) return
        app = context.applicationContext
        BackendSettings.init(app)
        AuthSessionManager.init(app)
        _scrollIntent.value = prefs().getBoolean("scroll_enabled", true)
        interventions = InterventionController(SystemBehaviorClock, PrefsTimestampStore(app, "soft_interventions"))
        ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (run != null) stopMonitoring(context, PauseEnd.SCREEN_LOCKED) else foreground(null, PauseEnd.SCREEN_LOCKED)
            }
        }, IntentFilter(Intent.ACTION_SCREEN_OFF), ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch {
            AuthSessionManager.sessionFlow.collect {
                if (!it.isPro) VisualSamplingManager.stopService(app)
            }
        }
    }

    private fun prefs() = app.getSharedPreferences("jeda_protection_rules", Context.MODE_PRIVATE)

    fun startNotificationSync(context: Context) {
        if (startedNotifications) return
        startedNotifications = true
        val notifications = MonitoringNotificationManager(context.applicationContext)
        scope.launch {
            controller.enabledFlow.collect { notifications.show(it, controller.state, null) }
        }
    }

    internal fun deviceReady(): Boolean = ::app.isInitialized && JedaAccessibilityService.instance != null &&
        (run?.isCurrent() ?: GuardPreferences.activityConsent.value) &&
        com.jeda.android.canDrawOverlays(app)

    internal fun unlocked(): Boolean = app.getSystemService(PowerManager::class.java).isInteractive &&
        !app.getSystemService(KeyguardManager::class.java).isKeyguardLocked

    fun startMonitoring(context: Context) { start(context, null) }

    internal fun startScoped(context: Context, session: ProtectionRun): Boolean {
        if (!com.jeda.android.BuildConfig.DEBUG) return false
        return start(context, session)
    }

    private fun start(context: Context, session: ProtectionRun?): Boolean {
        init(context)
        if (controller.enabled) return false
        run = session
        ScrollTrace.reset()
        ScrollTrace.record { "START scope=${if (session == null) "APP" else "QA"} accessibility=${JedaAccessibilityService.instance != null} consent=${session?.isCurrent() ?: GuardPreferences.activityConsent.value} overlay=${com.jeda.android.canDrawOverlays(app)}" }
        if (!deviceReady()) { run = null; return false }
        controller.start()
        reconcile()
        heartbeat = scope.launch {
            while (isActive) {
                delay(250L)
                if (!deviceReady()) {
                    stopMonitoring(app, PauseEnd.DEVICE_NOT_READY)
                    break
                }
                if (controller.foregroundPackage != null && !unlocked()) foreground(null, PauseEnd.SCREEN_LOCKED)
                reconcile()
                val completed = aggregator.consumeCompletedWindow() ?: continue
                ScrollTrace.record { "SNAPSHOT_READY" }
                if (SystemClock.elapsedRealtime() >= behaviorCooldown && scoring?.isActive != true) submit(completed)
                else ScrollTrace.record { "SNAPSHOT_NOT_SCHEDULED cooldown_or_pending" }
            }
        }
        return controller.enabled
    }

    fun stopMonitoring(context: Context) = stopMonitoring(context, PauseEnd.STOP)

    internal fun stopMonitoring(context: Context, reason: PauseEnd) {
        if (controller.enabled) ScrollTrace.record { "STOP reason=$reason" }
        controller.stop()
        heartbeat?.cancel(); heartbeat = null
        clearBehavior()
        behaviorCooldown = 0L
        _scrollStatus.value = Scoring.WAITING
        pauses.clear(reason = reason)
        hideOverlay(reason.name)
        VisualSamplingManager.stopService(context)
        val finished = run
        run = null
        finished?.event(ProtectionEvent(EventKind.STOPPED))
        MonitoringNotificationManager(context.applicationContext).cancel()
    }

    internal fun setScrollEnabled(enabled: Boolean): Boolean {
        if (!prefs().edit().putBoolean("scroll_enabled", enabled).commit()) return false
        _scrollIntent.value = enabled
        if (!enabled) pauses.clear(PauseKind.MINDFUL, PauseEnd.GUARD_DISABLED)
        _scrollStatus.value = Scoring.WAITING
        reconcile()
        return true
    }

    internal fun selectionChanged() {
        _scrollStatus.value = Scoring.WAITING
        if (VisualSamplingManager.isServiceRunning.value && TargetAppPolicy.rrsPackages.none { selected(it, Guard.VISUAL) })
            VisualSamplingManager.stopService(app)
        foreground(controller.foregroundPackage)
    }

    internal fun onWindowStateChanged(packageName: String?, windowId: Int) {
        val owned = packageName == app.packageName
        val overlayId = if (owned && render.value != null) InterventionOverlay.accessibilityWindowId() else null
        if (!controller.updateWindowForeground(packageName, windowId, app.packageName, overlayId, ::selectedForeground)) {
            ScrollTrace.record { "WINDOW_STATE source=OVERLAY ignored=true" }
            return
        }
        if (render.value != null) ScrollTrace.record {
            "WINDOW_STATE source=${if (owned) "JEDA_ACTIVITY" else if (packageName == null) "UNKNOWN" else "APP_TRANSITION"} target_retained=${render.value?.pause?.packageName == controller.foregroundPackage}"
        }
        reconcile()
    }

    private fun selectedForeground(packageName: String?) = packageName?.takeIf { selected(it, Guard.SCROLL) || selected(it, Guard.VISUAL) }

    internal fun foreground(packageName: String?, reason: PauseEnd = PauseEnd.TARGET_LEFT) {
        if (!controller.enabled) return
        controller.onForegroundPackage(selectedForeground(packageName))
        reconcile(reason)
    }

    internal fun scroll(packageName: String) {
        if (behaviorGeneration.current?.packageName == packageName && canObserveScroll(packageName)) {
            aggregator.onScrollEvent(packageName)
            ScrollTrace.once(ScrollTrace.Stage.SCROLL_ACCEPTED)
            run?.event(ProtectionEvent(EventKind.SCROLL_OBSERVED, Guard.SCROLL))
        } else ScrollTrace.once(ScrollTrace.Stage.SCROLL_OUT_OF_SCOPE)
    }

    internal fun selected(id: String, guard: Guard): Boolean =
        run?.allows(id, guard) ?: (guard in TargetAppPolicy.rules.guards(id))

    internal fun backendConfig() = run?.config ?: BackendSettings.config
    internal fun softCount() = run?.softCount() ?: interventions.softCount()
    internal fun event(event: ProtectionEvent) { run?.event(event) }

    private fun canObserveScroll(packageName: String) = controller.enabled && (_scrollIntent.value || run != null) &&
        deviceReady() && unlocked() && controller.foregroundPackage == packageName &&
        selected(packageName, Guard.SCROLL) && pauses.visible(packageName) == null

    internal fun reconcile(reason: PauseEnd = PauseEnd.TARGET_LEFT) {
        syncOverlay(reason)
        val eligible = controller.foregroundPackage?.takeIf(::canObserveScroll)
        val previous = behaviorGeneration.current
        if (behaviorGeneration.move(eligible, SystemClock.elapsedRealtime())) {
            ScrollTrace.record { "OBSERVATION eligible=${eligible != null}" }
            scoring?.cancel(); scoring = null
            if (eligible == null) aggregator.stop()
            else {
                if (previous == null) aggregator.start()
                aggregator.onForegroundPackage(eligible)
            }
        }
        VisualSamplingManager.reconcile()
    }

    private fun clearBehavior() {
        behaviorGeneration.reset()
        scoring?.cancel(); scoring = null
        aggregator.stop()
    }

    private fun submit(snapshot: BehavioralSnapshot) {
        val stamp = behaviorGeneration.current
        if (stamp == null || snapshot.foregroundPackage != stamp.packageName || !canObserveScroll(stamp.packageName)) {
            ScrollTrace.record { "SNAPSHOT_REJECTED stale_or_ineligible" }
            return
        }
        val config = backendConfig()
        val session = run
        val id = snapshot.requestId
        scoring = scope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            session?.event(ProtectionEvent(EventKind.REQUEST, Guard.SCROLL, correlation = id))
            ScrollTrace.record { "REQUEST scope=${if (session == null) "APP" else "QA"} default_origin=${config.baseUrl == com.jeda.android.data.remote.BackendConfig().baseUrl} https=${config.useHttps} credential_present=${config.token.isNotBlank()}" }
            val result = BackendRepository.analyzeBehavior(snapshot.copy(sessionId = stamp.session, softInterventionCount24h = softCount()), config)
            ensureActive()
            if (!behaviorGeneration.accepts(stamp) || !canObserveScroll(stamp.packageName) || config != backendConfig() || run !== session) {
                ScrollTrace.record { "RESPONSE_DISCARDED" }
                session?.event(ProtectionEvent(EventKind.STALE, Guard.SCROLL, correlation = id))
                return@launch
            }
            val response = result.getOrNull()
            val decision = PauseDecision.scroll(response)
            ScrollTrace.record { "RESPONSE ${scrollOutcome(result.exceptionOrNull())} validated=${decision.valid} pause_requested=${decision.pauseSeconds != null}" }
            session?.event(ProtectionEvent(EventKind.RESPONSE, Guard.SCROLL, response?.fds, decision.pauseSeconds,
                SystemClock.elapsedRealtime() - startedAt, decision.valid, id, response?.action))
            _scrollStatus.value = if (decision.valid) Scoring.AVAILABLE else Scoring.UNAVAILABLE
            if (decision.pauseSeconds != null && pauses.offer(PauseKind.MINDFUL, stamp.packageName, decision.pauseSeconds)) {
                behaviorCooldown = SystemClock.elapsedRealtime() + 60_000L
                reconcile()
            }
        }
    }

    internal fun extendedPause(packageName: String, seconds: Int) {
        if (deviceReady() && unlocked() && controller.foregroundPackage == packageName &&
            pauses.offer(PauseKind.EXTENDED, packageName, seconds)) reconcile()
    }

    internal fun blocksCapture(packageName: String): Boolean = pauses.visible(packageName) != null || render.value != null

    internal fun clearVisualPause() {
        pauses.clear(PauseKind.EXTENDED, PauseEnd.CAPTURE_UNAVAILABLE)
        syncOverlay(PauseEnd.CAPTURE_UNAVAILABLE)
    }

    private fun syncOverlay(mismatch: PauseEnd) {
        if (::app.isInitialized && controller.enabled && deviceReady() && unlocked()) {
            val current = pauses.current()
            if (current?.kind == PauseKind.EXTENDED && !VisualSamplingManager.canRestrict(current.packageName))
                pauses.clear(PauseKind.EXTENDED, PauseEnd.CAPTURE_UNAVAILABLE)
            if (current?.kind == PauseKind.MINDFUL && ((run == null && !_scrollIntent.value) || !selected(current.packageName, Guard.SCROLL)))
                pauses.clear(PauseKind.MINDFUL, PauseEnd.GUARD_DISABLED)
            val pause = pauses.visible(controller.foregroundPackage, mismatch)
            if (pause != null) {
                val previous = render.value
                val remaining = pause.remaining(SystemClock.elapsedRealtime())
                render.value = PauseRender(pause, remaining)
                if (previous?.pause !== pause) ScrollTrace.record { "PAUSE_SHOW kind=${pause.kind} seconds=${pause.seconds} remaining=$remaining" }
                else if (previous.remaining != remaining) ScrollTrace.record { "PAUSE_TICK kind=${pause.kind} remaining=$remaining" }
                if (InterventionOverlay.show(app, render,
                        onDrawn = { drawn ->
                            if (pauses.visible(controller.foregroundPackage) === drawn && pauses.acknowledge(drawn)) {
                                ScrollTrace.record { "PAUSE_DISPLAYED kind=${drawn.kind}" }
                                if (drawn.kind == PauseKind.MINDFUL) ScrollTrace.record { "MINDFUL_PAUSE_DISPLAYED" }
                                val active = run
                                if (active == null) {
                                    if (drawn.kind == PauseKind.MINDFUL) interventions.recordSoftIntervention()
                                    GuardHistory.record(drawn.kind, drawn.packageName)
                                } else active.event(ProtectionEvent(EventKind.DISPLAYED,
                                    if (drawn.kind == PauseKind.MINDFUL) Guard.SCROLL else Guard.VISUAL, durationSeconds = drawn.seconds))
                            }
                        },
                        onLeave = { drawn ->
                            if (pauses.visible(controller.foregroundPackage) === drawn) {
                                foreground(null, PauseEnd.LEAVE_ACTION)
                                JedaAccessibilityService.sendHome()
                            }
                        }, onStop = { stopMonitoring(app) }, qaLabel = if (run != null) "Live protection" else null)) return
                if (pause.kind == PauseKind.MINDFUL) {
                    ScrollTrace.record { "MINDFUL_PAUSE_DISPLAY_FAILED" }
                    _scrollStatus.value = Scoring.DISPLAY_UNAVAILABLE
                } else VisualSamplingManager.markDisplayUnavailable()
                event(ProtectionEvent(EventKind.DISPLAY_FAILED, if (pause.kind == PauseKind.MINDFUL) Guard.SCROLL else Guard.VISUAL))
                pauses.clear(reason = PauseEnd.DISPLAY_FAILED)
                hideOverlay(PauseEnd.DISPLAY_FAILED.name)
                return
            }
        }
        // The coordinator logs the exact termination reason; Extended may simply be hidden.
        hideOverlay(if (pauses.current() != null) mismatch.name else "NO_ACTIVE_PAUSE")
    }

    private fun hideOverlay(reason: String) {
        render.value?.let { previous ->
            ScrollTrace.record { "PAUSE_HIDDEN kind=${previous.pause.kind} reason=$reason remaining=${previous.pause.remaining(SystemClock.elapsedRealtime())}" }
            if (previous.pause.kind == PauseKind.MINDFUL) ScrollTrace.record { "MINDFUL_PAUSE_RELEASED" }
            event(ProtectionEvent(EventKind.RELEASED))
        }
        render.value = null
        InterventionOverlay.hide()
    }

    private fun scrollOutcome(error: Throwable?): String = when (error) {
        null -> "DECODED"
        is retrofit2.HttpException -> "HTTP_${error.code()}"
        is javax.net.ssl.SSLException -> "TLS_FAILURE"
        is java.net.UnknownHostException -> "DNS_FAILURE"
        is java.io.InterruptedIOException -> "TIMEOUT"
        is java.net.ConnectException -> "CONNECT_FAILURE"
        is com.google.gson.JsonParseException, is com.google.gson.stream.MalformedJsonException -> "INVALID_JSON"
        is java.io.IOException -> "IO_FAILURE"
        else -> "UNEXPECTED_FAILURE"
    }
}

internal data class PauseRender(val pause: AppPauseCoordinator.Pause, val remaining: Int)
