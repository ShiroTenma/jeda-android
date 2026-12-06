package com.jeda.android.qa

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jeda.android.*
import com.jeda.android.auth.AuthSessionManager
import com.jeda.android.data.remote.*
import com.jeda.android.monitoring.*
import com.jeda.android.monitoring.behavior.BehavioralSnapshot
import com.jeda.android.monitoring.visual.VisualSamplingManager
import com.jeda.android.ui.customer.*
import com.jeda.android.ui.settings.BackendConnectionCard
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.util.UUID

private enum class QaScreen(val title: String) {
    Index("Developer settings"), Experience("Customer experience"), Protection("Protection testing"),
    Backend("Temporary QA backend"), AccountEndpoint("App backend · saved"), Failure("Failure simulation"), Results("Session diagnostics"),
    Preview("Pause preview")
}
private enum class Fault(val label: String) {
    None("No injected failure"), Offline("Server unavailable"), Timeout("Request timeout"),
    Malformed("Malformed response"), Stale("Slow response invalidated on stop"), Write("Settings write failure"), Expired("Session expired")
}

@Composable internal fun DeveloperEntry(modifier: Modifier, back: () -> Unit, saveAccountEndpoint: (BackendConfig) -> Unit, enter: (CustomerPreview) -> Unit) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var screen by rememberSaveable { mutableStateOf(QaScreen.Index) }
    var backwards by remember { mutableStateOf(false) }
    val active = LocalPageActive.current
    var guard by remember { mutableStateOf(Guard.SCROLL) }
    var method by remember { mutableStateOf(QaMethod.UI_PREVIEW) }
    var fault by remember { mutableStateOf(Fault.None) }
    var faultResult by remember { mutableStateOf("") }
    var failGoal by remember { mutableStateOf(false) }
    var previewGoal by remember { mutableStateOf(15) }
    val faultGeneration = remember { ObservationGeneration() }
    var score by remember { mutableStateOf("40") }
    var exposure by remember { mutableStateOf("10") }
    var scrolls by remember { mutableStateOf("65") }
    var target by remember { mutableStateOf<InstalledApp?>(null) }
    var observed by remember { mutableStateOf<BackendStatus>(BackendStatus.Unknown) }
    var checkedAt by remember { mutableStateOf<Instant?>(null) }

    var connectedTo by remember { mutableStateOf<BackendConfig?>(null) }
    var accountEndpointConfirmation by remember { mutableStateOf<BackendConfig?>(null) }
    var resetAppEndpoint by remember { mutableStateOf(false) }
    var scrollTrace by remember { mutableStateOf(ScrollTrace.enabled) }
    val accountConfig by BackendSettings.configFlow.collectAsState()
    val qaOverride by qaEndpointSession.override.collectAsState()
    val config = qaOverride ?: accountConfig.copy(token = "")
    val accountHealth by BackendRepository.health.collectAsState()
    LaunchedEffect(config) { observed = BackendStatus.Unknown; connectedTo = null; checkedAt = null }
    var pendingProjection by remember { mutableStateOf<LiveQaRun?>(null) }
    var job by remember { mutableStateOf<Job?>(null) }
    var confirm by remember { mutableStateOf(false) }
    var exports by remember { mutableStateOf(false) }
    var reset by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var acceptedDecision by remember { mutableStateOf(true) }
    var permissionsTick by remember { mutableIntStateOf(0) }
    val enabled by MonitoringManager.controller.enabledFlow.collectAsState()
    val capture by VisualSamplingManager.isServiceRunning.collectAsState()
    val evidence by QaEvidence.rows.collectAsState()
    val installed = remember(permissionsTick, screen) { supportedApps(context) }
    val osReady = remember(permissionsTick, enabled) { isAccessibilityServiceEnabled(context) && canDrawOverlays(context) }
    val exportLog = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) {
            val body = "JEDA internal QA evidence — observed events, not a verdict\n" + QaEvidence.rows.value.joinToString("\n")
            message = runCatching {
                checkNotNull(context.contentResolver.openOutputStream(uri)).use { it.write(body.encodeToByteArray()) }
            }.fold({ "Sanitized evidence saved" }, { "Evidence could not be saved" })
        }
    }
    fun stop() {
        job?.cancel(); job = null
        faultGeneration.reset()
        pendingProjection = null
        if (MonitoringManager.scopedRun != null) MonitoringManager.stopMonitoring(context)
    }
    fun open(next: QaScreen, reverse: Boolean = false) { stop(); message = ""; backwards = reverse; screen = next }
    fun up() {
        when (screen) {
            QaScreen.Index -> { stop(); back() }
            QaScreen.Preview -> open(QaScreen.Protection, true)
            QaScreen.AccountEndpoint -> open(QaScreen.Index, true)
            else -> open(QaScreen.Index, true)
        }
    }
    BackHandler(active) { up() }
    if (active) DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) permissionsTick++ }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); stop() }
    }
    val projection = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val expected = pendingProjection
        pendingProjection = null
        val data = result.data
        if (expected != null && expected === MonitoringManager.scopedRun && expected.isCurrent() &&
            result.resultCode == Activity.RESULT_OK && data != null && VisualSamplingManager.eligible()) {
            VisualSamplingManager.startService(context, result.resultCode, data)
            message = "Screen sharing requested. Wait for Android to start it."
        } else if (expected != null && expected === MonitoringManager.scopedRun) { stop(); message = "Screen sharing was not started." }
    }
    fun trustedTransport(cfg: BackendConfig) = cfg.useHttps || (cfg.token.isBlank() && cfg.host in setOf("127.0.0.1", "localhost", "10.0.2.2"))
    fun beginLive(app: InstalledApp) {
        val current = AuthSessionManager.sessionFlow.value
        val authorizedEndpoint = config.useHttps && config.token.isNotBlank()
        if (!trustedTransport(config) || connectedTo != config || observed !is BackendStatus.Online || !osReady ||
            (guard == Guard.VISUAL && (!authorizedEndpoint || !current.isPro || BackendSettings.config.baseUrl != config.baseUrl))) {
            message = "Blocked: check connection, Android permissions and QA authorization."; return
        }
        val selectedGuard = guard
        val run = LiveQaRun(config, app.id, app.installedAt, guard, authorized = {
            val now = AuthSessionManager.sessionFlow.value
            selectedGuard == Guard.SCROLL || (now.isPro && now.token == current.token && BackendSettings.config.baseUrl == config.baseUrl)
        }, stillInstalled = { installIdentity(context, it) })
        QaEvidence.begin(QaMethod.LIVE_QA, guard)
        if (!MonitoringManager.startScoped(context, run)) {
            message = "Blocked: Android Accessibility is not connected or overlay access is missing."; return
        }
        message = "Live QA started. Open ${app.label} manually. Five-minute limit."
        if (guard == Guard.VISUAL) {
            pendingProjection = run
            try { projection.launch(context.getSystemService(MediaProjectionManager::class.java).createScreenCaptureIntent()) }
            catch (_: RuntimeException) { stop(); message = "Android could not open sharing." }
        }
    }
    fun runControlled() {
        if (guard != Guard.SCROLL) { message = "Run the isolated RRS sequence or classifier fixture on the laptop (see academic engine instructions)."; return }
        val n = scrolls.toIntOrNull()?.takeIf { it in 0..10_000 }
        if (n == null || !trustedTransport(config) || connectedTo != config || observed !is BackendStatus.Online) {
            message = "Enter a valid count and verify the QA backend first."; return
        }
        QaEvidence.begin(QaMethod.CONTROLLED_ENGINE, guard)
        val id = UUID.randomUUID().toString()
        job = scope.launch {
            val start = SystemClock.elapsedRealtime()
            QaEvidence.record(ProtectionEvent(EventKind.REQUEST, Guard.SCROLL, correlation = id))
            val value = BackendRepository.analyzeBehavior(BehavioralSnapshot(UUID.randomUUID().toString(), id,
                30, n, 0, 30, 0, null, 0), config).getOrNull()
            val d = PauseDecision.scroll(value)
            QaEvidence.record(ProtectionEvent(EventKind.RESPONSE, Guard.SCROLL, value?.fds, d.pauseSeconds,
                SystemClock.elapsedRealtime() - start, d.valid, id, value?.action))
            message = if (d.valid) "Real backend response recorded. No overlay requested." else "No valid engine response. See backend connection."
        }
    }
    fun test() {
        stop(); message = ""
        when (method) {
            QaMethod.UI_PREVIEW -> { QaEvidence.begin(method, guard); screen = QaScreen.Preview }
            QaMethod.DIRECT_OVERLAY, QaMethod.SCORE_INJECTION -> {
                QaEvidence.begin(method, guard)
                val injected = method == QaMethod.SCORE_INJECTION
                val number = score.toDoubleOrNull() ?: Double.NaN
                val d = if (!injected) PauseDecision(true, if (guard == Guard.SCROLL) 8 else 60)
                else if (guard == Guard.SCROLL) PauseDecision.scroll(BehaviorAnalysisResponse(number, "ELEVATED", if (acceptedDecision) "SOFT_INTERVENTION" else "NONE", 8))
                else PauseDecision.visual(RrsAnalysisResponse(0.0, 0.0, 0.0, 1.0, number, "HIGH", if (acceptedDecision) "HARD_INTERVENTION" else "NONE", 60, 2), exposure.toFloatOrNull() ?: Float.NaN)
                if (injected) QaEvidence.record(ProtectionEvent(EventKind.RESPONSE, guard, number, d.pauseSeconds, accepted = d.valid))
                val seconds = d.pauseSeconds
                message = when {
                    !d.valid -> "Injected response rejected. No overlay."
                    seconds == null -> "No pause at the real Android response boundary."
                    !canDrawOverlays(context) -> "Blocked: Android overlay permission is not granted."
                    else -> {
                        context.startActivity(Intent(context, QaTargetActivity::class.java).putExtra("visual", guard == Guard.VISUAL)
                            .putExtra("injected", injected).putExtra("pause", seconds))
                        "Dedicated target opened. Check actual display acknowledgement in diagnostics."
                    }
                }
            }
            QaMethod.CONTROLLED_ENGINE -> runControlled()
            QaMethod.LIVE_QA -> target?.let(::beginLive) ?: run { message = "Select the approved installed QA target first." }
        }
    }
    val navigation = updateTransition(screen, label = "QA destinations")
    JedaPageMotion(navigation, modifier, motion = { _, _ -> PageMotion(JedaMotion.Navigation, 56, backwards) }) { page ->
    when (page) {
        QaScreen.Preview -> QaPausePreview(Modifier, guard == Guard.VISUAL, ::up)
        QaScreen.Experience -> com.jeda.android.qa.simulation.SimulationWorkspace(Modifier, ::up, enter, !enabled && !capture)
        else -> Page(page.title, Modifier.imePadding(), back = ::up, footer = {
        if (page == QaScreen.Protection) Box(Modifier.padding(bottom = 8.dp)) {
            Action(if (method == QaMethod.LIVE_QA) "Review and arm live QA" else "Run ${method.title.lowercase()}", {
                focus.clearFocus()
                keyboard?.hide()
                if (method == QaMethod.LIVE_QA || method == QaMethod.DIRECT_OVERLAY || method == QaMethod.SCORE_INJECTION) confirm = true
                else test()
            }, primary = true, enabled = !enabled && job?.isActive != true)
        }
    }) {
        SheetSurface(verticalInset = 8) { Note(if (enabled && MonitoringManager.scopedRun != null) "INTERNAL QA · LIVE · ${if (capture) "screen sharing active" else "no screen sharing"}" else "INTERNAL QA · debug ${BuildConfig.VERSION_NAME}", tint = attentionColor()) }
        if (enabled && MonitoringManager.scopedRun != null) Action("Stop and revoke QA consent", { stop(); message = "QA stopped" })
        when (page) {
            QaScreen.Index -> {
                PreferenceGroup("Customer experience") { PrefRow(Mark.Person, "Customer simulation", "Demo activity, onboarding and mock membership", { open(QaScreen.Experience) }) }
                PreferenceGroup("Protection testing") {
                    PrefRow(Mark.Shield, "Protection testing", "Choose one of five separate test methods", { open(QaScreen.Protection) }); DividerLine()
                    PrefRow(Mark.Chart, "Live diagnostics", "Actual requests, decisions and display acknowledgements", { open(QaScreen.Results) })
                }
                PreferenceGroup("System & evidence") {
                    PrefRow(Mark.Account, "App backend", "Saved on device · account and normal protection", { open(QaScreen.AccountEndpoint) }); DividerLine()
                    PrefRow(Mark.Sliders, "Temporary QA backend", "For developer tests only · resets on process restart", { open(QaScreen.Backend) }); DividerLine()
                    PrefRow(Mark.Warning, "Failure simulation", "Local scoped test only", { open(QaScreen.Failure) }); DividerLine()
                    PrefRow(Mark.Info, "Test results & export", "Redacted events; no automatic verdict", { open(QaScreen.Results) }); DividerLine()
                    PrefRow(Mark.Back, "Reset QA", "Clears test state, not customer data", { reset = true })
                }
            }
            QaScreen.Protection -> {
                JedaPicker("Guard", guard, Guard.entries, { if (it == Guard.SCROLL) "Scroll Guard" else "Visual Guard" }) {
                    stop(); guard = it; score = if (it == Guard.SCROLL) "40" else "0.7"; target = null
                }
                JedaPicker("Testing method", method, QaMethod.entries, { it.title }, { stop(); method = it })
                when (method) {
                    QaMethod.SCORE_INJECTION -> Panel {
                        Note("Synthetic typed decision response → real Android validation. This does not calculate a score or exercise server thresholds.")
                        JedaField(score, { score = it }, if (guard == Guard.SCROLL) "Injected FDS (0–100)" else "Injected RRS (0–1)",
                            options = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done))
                        Toggle("Response requests a pause", acceptedDecision) { acceptedDecision = it }
                        if (guard == Guard.VISUAL) JedaField(exposure, { exposure = it }, "Observed exposure seconds (gate ≥10)",
                            options = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done))
                    }
                    QaMethod.CONTROLLED_ENGINE -> Panel {
                        if (guard == Guard.SCROLL) JedaField(scrolls, { scrolls = it }, "Scroll events (30 s sample)",
                            options = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done))
                        else Note("Use the isolated laptop runner for real RRS probability sequences and approved classifier files. The production image API does not accept injected probabilities.")
                    }
                    QaMethod.LIVE_QA -> Panel {
                        Note("Select an approved test installation, not a personal app. Use a dedicated QA backend. Visual requires verified QA Shield+, HTTPS, server token, and separate Android screen-sharing consent.")
                        installed.filter { if (guard == Guard.SCROLL) it.social else TargetAppPolicy.isRrsScope(it.id) }.forEach { item ->
                            PrefRow(Mark.Apps, item.label, if (target?.id == item.id) "Selected QA target" else null, { target = item })
                        }
                        if (installed.none { guard == Guard.VISUAL || it.social }) Note("No eligible app is installed.")
                        Note(if (observed is BackendStatus.Online && connectedTo == config) "QA endpoint responded to health check" else "QA endpoint not verified")
                        Note(if (osReady) "OS settings granted; service binding checked at start" else "Android permissions required")
                    }
                    QaMethod.DIRECT_OVERLAY -> Note("Uses the real app-owned test window and pause coordinator. No engine, capture, account or history access.")
                    QaMethod.UI_PREVIEW -> Note("In-app countdown only. No overlay or monitoring.")
                }
            }
            QaScreen.Backend -> {
                Note("QA settings are kept until JEDA restarts or you reset QA. They do not change the saved app backend or normal protection.")
                BackendConnectionCard(config, observed.takeIf { connectedTo == config || it !is BackendStatus.Online } ?: BackendStatus.Unknown,
                    { next -> qaEndpointSession.save(next) }, {
                    val test = config
                    observed = BackendStatus.Connecting
                    val result = if (trustedTransport(test)) BackendRepository.probeHealth(test)
                        else BackendStatus.Offline("Use HTTPS or debug loopback")
                    if (qaEndpointSession.current(BackendSettings.config) == test) {
                        observed = result
                        checkedAt = Instant.now(); connectedTo = test.takeIf { result is BackendStatus.Online }
                    }
                }, title = "QA connection", requireHttps = false)
                checkedAt?.let { Note("Last check: $it. Health does not verify scoring authorization.") }
                PrefRow(Mark.Phone, "Android Accessibility", if (isAccessibilityServiceEnabled(context)) "Enabled in settings" else "Not enabled", { openAccessibilitySettings(context) })
                PrefRow(Mark.Phone, "Display over other apps", if (canDrawOverlays(context)) "Allowed" else "Not allowed", { openOverlaySettings(context) })
            }
            QaScreen.AccountEndpoint -> {
                Note("Saved on this device. Used for account actions and normal protection. QA has its own settings. Health does not verify scoring authorization.")
                BackendConnectionCard(accountConfig, accountHealth?.takeIf { it.config == accountConfig }?.status ?: BackendStatus.Unknown, { next ->
                    if (!next.baseUrl.equals(accountConfig.baseUrl, ignoreCase = true)) accountEndpointConfirmation = next
                    else if (next != accountConfig) { stop(); saveAccountEndpoint(next) }
                }, { BackendRepository.checkAppHealth(accountConfig) }, title = "App connection", requireHttps = true)
                if (defaultAppEndpoint(accountConfig) != accountConfig) {
                    Action("Reset app backend to default", { resetAppEndpoint = true })
                }
            }
            QaScreen.Failure -> {
                Note("Uses a disposable provider. No real network, customer saves or permissions change.")
                Fault.entries.forEach { value -> PrefRow(Mark.Warning, value.label, if (fault == value) "Selected" else null, { stop(); fault = value; faultResult = ""; failGoal = false }) }
                if (fault == Fault.Write) Note("Temporary goal: $previewGoal minutes")
                Action(if (failGoal) "Retry preview save" else "Run failure scenario", {
                    job?.cancel()
                    if (failGoal) { previewGoal = 25; failGoal = false; faultResult = "Saved 25 minutes to the temporary preview" }
                    else job = scope.launch {
                        faultResult = when (fault) {
                            Fault.None -> "No fault configured"
                            Fault.Offline -> "Simulated endpoint unavailable"
                            Fault.Timeout -> {
                                val value = kotlinx.coroutines.withTimeoutOrNull(500) { delay(900); true }
                                if (value == null) "Simulated request timed out" else "Unexpected fixture response"
                            }
                            Fault.Malformed -> if (!PauseDecision.scroll(null).valid) "Missing response rejected" else "Unexpected validation result"
                            Fault.Stale -> {
                                faultGeneration.reset()
                                faultGeneration.move("preview", SystemClock.elapsedRealtime())
                                val stamp = checkNotNull(faultGeneration.current)
                                faultResult = "Waiting for a disposable response. Stop before it arrives."
                                delay(4500)
                                if (faultGeneration.accepts(stamp)) "Preview response arrived before stop"
                                else "Late preview response discarded; no pause requested"
                            }
                            Fault.Write -> { failGoal = true; "Preview write failed. Nothing saved." }
                            Fault.Expired -> "Simulated authorization expired; no capture or entitlement"
                        }
                    }
                }, primary = true)
                if (fault == Fault.Stale) Action("Stop preview request", {
                    faultGeneration.reset()
                    faultResult = "Preview stopped; watching for late response"
                }, enabled = job?.isActive == true)
                if (faultResult.isNotEmpty()) Note(faultResult)
            }
            QaScreen.Results -> {
                Note("Live Scroll trace logs stage names and HTTP statuses locally until JEDA restarts or you turn it off. It never logs app names, inputs or credentials.")
                Action(if (scrollTrace) "Turn off Scroll trace" else "Turn on Scroll trace", {
                    scrollTrace = !scrollTrace
                    ScrollTrace.reset()
                    ScrollTrace.enabled = scrollTrace
                }, neutral = true)
                Note("Observed events only · no automatic PASS. Missing values were not observed.")
                if (evidence.isEmpty()) EmptyActivity(Mark.Chart, "No QA execution recorded", "Run a test and return here.")
                else Diagnostics(evidence)
                Action("Export sanitized evidence", { exports = true }, enabled = evidence.isNotEmpty(), neutral = true)
            }
            else -> Unit
        }
        if (message.isNotEmpty()) Note(message)
    }
    }
    }
    if (!active) return
    if (resetAppEndpoint) JedaDialog("Reset app backend to default?",
        "Restores the academic HTTPS address and default timeout. Changing addresses signs out the old account and clears the old backend token.",
        "Restore default", { resetAppEndpoint = false }) {
        resetAppEndpoint = false; stop(); saveAccountEndpoint(defaultAppEndpoint(BackendSettings.config))
    }
    accountEndpointConfirmation?.let { next ->
        JedaDialog("Change saved app backend?",
            "This signs out the current account and clears its old backend token. Only a newly entered token is saved for the new address.",
            "Apply endpoint", { accountEndpointConfirmation = null }) { accountEndpointConfirmation = null; stop(); saveAccountEndpoint(next) }
    }
    if (confirm) JedaDialog("Arm ${method.title.lowercase()}?", if (method == QaMethod.LIVE_QA) "I am using an isolated QA backend and the designated test app, with no personal content. Real Visual QA requires a dedicated verified account and a separate Android prompt. Choose only the approved single app; cancel if Android does not offer it. Stop and revoke from Developer settings." else "Only JEDA’s dedicated test screen can show this overlay. You can leave or stop immediately.",
        "Confirm and run", { confirm = false }) { confirm = false; test() }
    if (exports) JedaDialog("Export QA evidence?", "Exports timestamps and observed QA results. Does not include credentials, payloads, app identifiers, screenshots or account data.",
        "Choose file", { exports = false }) { exports = false; exportLog.launch("jeda-qa-evidence.txt") }
    if (reset) JedaDialog("Reset QA environment?", "Stops QA and clears temporary settings, failures and diagnostics. Customer data is unchanged.",
        "Reset QA", { reset = false }, destructive = true) {
        reset = false; stop(); scrollTrace = false; ScrollTrace.enabled = false; ScrollTrace.reset(); QaEvidence.clear(); com.jeda.android.qa.simulation.PreviewLab.reset(); fault = Fault.None; faultResult = ""; failGoal = false; previewGoal = 15; observed = BackendStatus.Unknown; checkedAt = null; connectedTo = null; qaEndpointSession.reset(BackendSettings.config); target = null; message = "QA reset"
    }
}


@Composable private fun Diagnostics(rows: List<String>) {
    val parts = rows.first().split(" · ")
    val timeline = rows.drop(1)
    val response = timeline.lastOrNull { " · RESPONSE " in it }.orEmpty()
    val score = Regex("(?:^| )score=([^ ]+)").find(response)?.groupValues?.get(1)
    val duration = Regex("(?:^| )pause=([^ ]+)").find(response)?.groupValues?.get(1)
    fun label(event: String) = event.substringAfter(" · ", "").substringBefore(' ').replace('_', ' ').lowercase().replaceFirstChar { it.uppercase() }
    var raw by remember { mutableStateOf(false) }
    SheetSurface {
        Title(when (parts.getOrNull(2)) { "SCROLL" -> "Scroll Guard"; "VISUAL" -> "Visual Guard"; else -> "Guard unavailable" })
        Note("Mode: " + (parts.getOrNull(1)?.replace('_', ' ')?.lowercase() ?: "Unavailable"))
        Note("Observed score: ${score ?: "Unavailable"}")
        Note("Requested pause from response: ${duration ?: "Unavailable"}")
        Note("Last event: ${timeline.lastOrNull()?.let(::label) ?: "No events observed"}")
    }
    ContentSection {
        Title("Execution events")
        SheetSurface { timeline.takeLast(12).forEach { row ->
            Text(label(row), style = MaterialTheme.typography.labelLarge)
            Note(row.substringBefore(" · "))
        } }
    }
    Link(if (raw) "Hide raw sanitized events" else "Show raw sanitized events", { raw = !raw })
    Column(Modifier.animateContentSize(tween(JedaMotion.Expand))) {
        if (raw) rows.takeLast(40).forEach { Note(it) }
    }
}
