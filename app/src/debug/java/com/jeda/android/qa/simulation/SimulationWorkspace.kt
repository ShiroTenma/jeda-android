package com.jeda.android.qa.simulation

import android.graphics.drawable.GradientDrawable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.semantics.Role
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.updateTransition
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jeda.android.auth.UserSession
import com.jeda.android.monitoring.*
import com.jeda.android.ui.customer.*
import java.time.Instant
import java.time.ZoneId

internal enum class PreviewIdentity(val label: String) { Guest("Guest preview"), Registered("Registered preview") }
internal fun startingOrResumedIdentity(starting: PreviewIdentity, resumed: PreviewIdentity?) = resumed ?: starting

internal enum class PreviewPreset(val label: String) { Free("Free"), Active("Active Shield+"), Pending("Pending"), Expired("Expired"), Cancelled("Cancelled until expiry") }
private enum class Journey(val title: String) { Plans("Shield+"), Checkout("Mock checkout"), Welcome("Shield+"), Setup("Visual Guard setup"), Manage("Membership") }

internal object PreviewLab {
    var scenario by mutableStateOf(DemoPreset.Typical)
    var identity by mutableStateOf(PreviewIdentity.Guest)
    var initialMembership by mutableStateOf(PreviewPreset.Free)
    var state by mutableStateOf<PreviewCustomer?>(null)
    fun reset() { scenario = DemoPreset.Typical; identity = PreviewIdentity.Guest; initialMembership = PreviewPreset.Free; state = null }
}

internal class PreviewCustomer(private val preset: DemoPreset, registered: Boolean) : CustomerPreview {
    override var onboarding by mutableStateOf(false)
    private var alias by mutableStateOf(registered)
    val identity get() = if (alias) PreviewIdentity.Registered else PreviewIdentity.Guest
    private fun hasScope(guard: Guard): Boolean = apps.any { guard in it.eligible(premium) && guard in selections.selected(it.id, it.installedAt) }
    private fun viableScope() = (scrollOn && hasScope(Guard.SCROLL)) || (premium && visualOn && hasScope(Guard.VISUAL))
    private fun stopIfNoScope() { if (!viableScope()) stop() }
    private val anchor = Instant.now()
    private var history by mutableStateOf(preset != DemoPreset.Off)
    private var events by mutableStateOf(demoEvents(preset, anchor, ZoneId.systemDefault()))
    override val activity get() = PreviewActivityData(history, events, anchor, preset == DemoPreset.Partial)
    override val session get() = UserSession(isLoggedIn = alias, name = if (alias) "Preview customer" else null, isGuest = !alias)
    internal var membership by mutableStateOf(PreviewMembership())
    private var day by mutableLongStateOf(0)
    override val premium get() = membership.hasPreviewAccess
    override val membershipLabel get() = membership.status.label
    override var goals by mutableStateOf(emptySet<String>()); private set
    override var consent by mutableStateOf(true); private set
    override var ready by mutableStateOf(true); private set
    override var running by mutableStateOf(false); private set
    override var scrollOn by mutableStateOf(true); private set
    override var visualOn by mutableStateOf(false); private set
    override val apps = (virtualApps + ("demo.social.d" to "Photo journal")).entries.mapIndexed { i, (id, label) ->
        val colors = listOf(0xFF306B9B, 0xFF5C5285, 0xFF20564E, 0xFF805069)
        val icon = GradientDrawable().apply { cornerRadius = 18f; setColor(colors[i].toInt()); setStroke(2, 0xFF9BAFC2.toInt()) }
        InstalledApp(id, if (preset == DemoPreset.LongNames && i == 1) "Community discussion and creative sharing feed" else label,
            icon, id != "demo.visual.c", 1, fixture = true)
    }
    override var selections by mutableStateOf(AppSelections(virtualApps.keys.take(2).associateWith { AppSelection(1, setOf(Guard.SCROLL)) })); private set
    override fun start() { if (ready && consent && viableScope()) running = true }
    override fun stop() { running = false }
    override fun toggleScroll() { scrollOn = !scrollOn; stopIfNoScope() }
    override fun toggleVisual() { if (premium) { visualOn = !visualOn; stopIfNoScope() } }
    override fun agree() { consent = true }
    override fun mockPermissions() { if (consent) ready = true }
    override fun revoke(): Boolean { stop(); consent = false; ready = false; return true }
    override fun setHistory(enabled: Boolean): Boolean { history = enabled; if (!enabled) events = emptyList(); return true }
    override fun clearHistory(): Boolean { events = emptyList(); return true }
    override fun saveGoals(goals: Set<String>): Boolean { this.goals = goals.toSet(); return true }
    override fun add(ids: Set<String>): Set<String> = apps.filter { a -> a.id in ids && selections.rows[a.id] == null }
        .filter { a -> change(a.id, if (a.social) Guard.SCROLL else Guard.VISUAL, true) }.map { it.id }.toSet()
    override fun change(id: String, guard: Guard, enabled: Boolean): Boolean {
        val app = apps.firstOrNull { it.id == id } ?: return false
        if (guard !in app.eligible(premium)) return false
        val current = selections.selected(id, app.installedAt)
        selections = selections.with(id, app.installedAt, if (enabled) current + guard else current - guard)
        if (!enabled) stopIfNoScope()
        return true
    }
    override fun remove(id: String): Boolean { selections = AppSelections(selections.rows - id); stopIfNoScope(); return true }
    override fun restore(id: String, prior: AppSelection): Boolean {
        val app = apps.firstOrNull { it.id == id && it.installedAt == prior.installedAt } ?: return false
        val valid = app.eligible(premium).intersect(prior.guards)
        if (id in selections.rows || valid.isEmpty()) return false
        selections = selections.with(id, app.installedAt, valid); return true
    }
    override fun registered(value: Boolean) { alias = value }
    fun expire() { day = maxOf(day, membership.endsAt); membership = membership.atTime(day); if (!premium) { visualOn = false; stopIfNoScope() } }

    @Composable override fun Membership(modifier: Modifier, back: () -> Unit, visualSetup: Boolean, home: () -> Unit) {
        var stage by remember(visualSetup) {
            mutableStateOf(when {
                visualSetup && premium -> Journey.Setup
                membership.status == PreviewStatus.Free -> Journey.Plans
                else -> Journey.Manage
            })
        }
        var plan by remember { mutableStateOf(PreviewPlan.Yearly) }
        var outcome by remember { mutableStateOf(PreviewOutcome.Success) }
        var notice by remember { mutableStateOf("") }
        var setupFromWelcome by remember { mutableStateOf(false) }
        val c = MaterialTheme.colorScheme
        var backwards by remember { mutableStateOf(false) }
        fun show(next: Journey, back: Boolean = false) { backwards = back; stage = next }
        fun up() {
            when (stage) {
                Journey.Checkout -> { membership = membership.complete(PreviewOutcome.Cancel, day); show(Journey.Manage, true) }
                Journey.Setup -> if (visualSetup) back() else { show(Journey.Manage, true) }
                Journey.Welcome -> show(Journey.Manage, true)
                else -> back()
            }
        }
        BackHandler(LocalPageActive.current) { up() }
        val navigation = updateTransition(stage, label = "Shield+ journey")
        JedaPageMotion(navigation, modifier, motion = { _, _ -> PageMotion(JedaMotion.Navigation, 56, backwards) }) { page ->
        Page(page.title, back = ::up, footer = {
            Column(Modifier.padding(bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                when (page) {
                    Journey.Plans -> Action("Continue", { membership = membership.begin(plan); show(Journey.Checkout) }, primary = true, premium = true)
                    Journey.Checkout -> Action("Run simulated checkout", {
                        membership = membership.complete(outcome, day)
                        show(if (outcome == PreviewOutcome.Success && premium) Journey.Welcome else Journey.Manage)
                    }, primary = true, premium = true)
                    Journey.Welcome -> {
                        Action("Set up Visual Guard", { setupFromWelcome = true; show(Journey.Setup) }, primary = true, premium = true)
                        Action("Maybe later", home, neutral = true)
                    }
                    Journey.Setup -> Unit
                    Journey.Manage -> Unit
                }
            }
        }) {
            when (page) {
                Journey.Plans -> {
                    PreviewIntro(Mark.ShieldPlus, "Personal protection.", "Explore Visual Guard in the simulated customer experience.")
                    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PreviewPlan.entries.forEach { option ->
                            val selected = plan == option
                            Surface(shape = JedaSize.CardShape, color = if (selected) c.secondaryContainer else c.surface,
                                border = BorderStroke(1.dp, if (selected) c.secondary else c.outlineVariant)) {
                                Row(Modifier.fillMaxWidth().selectable(selected, role = Role.RadioButton) { plan = option }
                                    .heightIn(min = JedaSize.Row).padding(JedaSize.Card), verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) { Title(option.label, selected); Note("${option.label} preview plan") }
                                    RadioButton(selected, null, colors = RadioButtonDefaults.colors(selectedColor = c.secondary))
                                }
                            }
                        }
                    }
                    Note("Preview plans only. No price or real payment.")
                }
                Journey.Checkout -> {
                    Note("Simulation only · No payment", tint = attentionColor())
                    Panel { Title("Shield+ ${membership.plan?.label ?: plan.label}"); Note("Select a test outcome.") }
                    JedaPicker("Checkout outcome", outcome, PreviewOutcome.entries, { it.label }, { outcome = it })
                }
                Journey.Welcome -> {
                    PreviewIntro(Mark.ShieldPlus, "Welcome to Shield+", "Your simulated membership is active. Configure your preview preferences.")
                    SheetSurface { Note("No real entitlement or screen capture authorization.", tint = attentionColor()) }
                }
                Journey.Setup -> {
                    PreviewIntro(Mark.Eye, "Content protection", "Choose when Visual Guard is on and which apps it can cover in the preview.")
                    PreferenceGroup("Master preference") {
                        Toggle("Visual Guard preview", visualOn, premium = true) { toggleVisual() }
                        Note(when {
                            !visualOn -> "Off. Your app choices are kept."
                            !hasScope(Guard.VISUAL) -> "Enabled in preview. Choose at least one app below to configure protection."
                            else -> "Enabled for selected apps in preview only. This doesn’t start capture."
                        }, Modifier.padding(start = 15.dp, end = 14.dp, bottom = 12.dp))
                    }
                    PreferenceGroup("Application selection") {
                        val available = apps.filter { selections.selected(it.id, it.installedAt).isNotEmpty() && Guard.VISUAL in it.eligible(premium) }
                        if (available.isEmpty()) Note("No apps added. Go back or use the Apps tab to add a supported app, then return here.", Modifier.padding(14.dp))
                        available.forEachIndexed { index, app ->
                            if (index > 0) DividerLine()
                            Toggle(app.label, Guard.VISUAL in selections.selected(app.id, app.installedAt),
                                "Visual Guard for ${app.label}", premium = true) { change(app.id, Guard.VISUAL, it) }
                        }
                    }
                    SheetSurface(premium = true) { Note("Preview preferences apply immediately. Real tests require verified QA access, separate consent and Android screen sharing. None is granted here.") }
                    if (setupFromWelcome) Action("Done", { membership = membership.copy(setup = true); home() }, neutral = true)
                }
                Journey.Manage -> {
                    SheetSurface(premium = premium) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            MarkBadge(Mark.ShieldPlus, c.secondary, Modifier.size(48.dp))
                            Column(Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite }) {
                                Text(membershipLabel, style = MaterialTheme.typography.titleLarge, color = if (premium) c.secondary else c.onSurface)
                                Note(membership.plan?.let { "${it.label} · Preview plan" } ?: "No preview plan")
                            }
                        }
                    }
                    PreferenceGroup("Manage membership") {
                        if (premium) {
                            PrefRow(Mark.Eye, "Configure Visual Guard", "Manage your content protection", { setupFromWelcome = false; show(Journey.Setup) }, true); DividerLine()
                            if (membership.status == PreviewStatus.Active) PrefRow(Mark.Clock, "Cancel preview plan", "Access lasts until the preview term ends", { membership = membership.cancel() })
                        } else PrefRow(Mark.ShieldPlus, if (membership.status == PreviewStatus.Pending) "Review pending checkout" else "View preview plans", null,
                            { show(if (membership.status == PreviewStatus.Pending) Journey.Checkout else Journey.Plans) }, true)
                        DividerLine(); PrefRow(Mark.Account, "Restore membership", "Simulated only", {
                            membership = membership.restore(premium, day)
                            notice = if (premium) "Preview membership confirmed" else "No active preview to restore"
                        })
                    }
                    if (notice.isNotEmpty()) Note(notice)
                    Note("Preview time and scenario controls are in Developer settings.")
                }
            }
        }
        }
    }

    @Composable override fun Onboarding(modifier: Modifier, done: () -> Unit) {
        var step by remember { mutableIntStateOf(0) }
        fun finish() { onboarding = false; done() }
        fun up() { if (step > 0) step-- else finish() }
        BackHandler(LocalPageActive.current) { up() }
        val navigation = updateTransition(step, label = "onboarding steps")
        JedaPageMotion(navigation, modifier, motion = { from, to -> PageMotion(JedaMotion.Step, 44, to < from) }) { page ->
        Page("jeda.", back = ::up, footer = {
            Column(Modifier.padding(bottom = 8.dp)) {
                Action(if (page == 3) "Finish preview setup" else "Continue", { if (step < 3) step++ else finish() }, primary = true)
                Link("Skip preview setup", ::finish)
            }
        }) {
            Note("Step ${page + 1} of 4")
            LinearProgressIndicator(progress = { (page + 1) / 4f }, modifier = Modifier.fillMaxWidth())
            when (page) {
                0 -> PreviewIntro(Mark.Leaf, "A little more intention.", "Interrupt mindless scrolling and choose your own digital boundaries.", false)
                1 -> Panel { Title("Choose your protection"); Toggle("Scroll Guard preview", scrollOn) { toggleScroll() }; Note("Visual Guard needs separate consent and cannot run in preview.") }
                2 -> PreferenceGroup("Choose preview apps") {
                    apps.filter { it.social }.forEach { app -> Toggle(app.label, Guard.SCROLL in selections.selected(app.id, app.installedAt)) { change(app.id, Guard.SCROLL, it) }; DividerLine() }
                }
                else -> Panel { Title("Review device permissions"); Note("Accessibility detects scrolling; overlay access lets JEDA show a pause. These preview switches do not grant Android permissions."); Toggle("Simulate permissions granted", ready) { ready = it; consent = it } }
            }
        }
        }
    }
}

@Composable private fun PreviewIntro(mark: Mark, title: String, body: String, premium: Boolean = true) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ShieldArt(mark, if (premium) c.secondary else c.primary, 78.dp)
        Text(title, style = MaterialTheme.typography.headlineSmall, color = if (premium) c.secondary else c.onSurface, textAlign = TextAlign.Center)
        Note(body, textAlign = TextAlign.Center)
    }
}

@Composable internal fun SimulationWorkspace(modifier: Modifier, back: () -> Unit, enter: (CustomerPreview) -> Unit, safe: Boolean) {
    fun start(onboarding: Boolean) {
        if (!safe) return
        val model = PreviewLab.state ?: PreviewCustomer(PreviewLab.scenario, PreviewLab.identity == PreviewIdentity.Registered).also { m ->
            val draft = PreviewMembership().begin(PreviewPlan.Yearly)
            val active = draft.complete(PreviewOutcome.Success, 0)
            m.membership = when (PreviewLab.initialMembership) {
                PreviewPreset.Free -> PreviewMembership(); PreviewPreset.Pending -> draft.complete(PreviewOutcome.Pending, 0)
                PreviewPreset.Active -> active; PreviewPreset.Expired -> active.atTime(active.endsAt); PreviewPreset.Cancelled -> active.cancel()
            }
            PreviewLab.state = m
        }
        model.onboarding = onboarding; enter(model)
    }
    Page("Customer simulation", modifier, back) {
        SheetSurface { Note("Isolated preview. No real account, data, permissions, payment or capture.", tint = attentionColor()) }
        if (!safe) Note("Stop actual protection and screen sharing before entering preview.", tint = attentionColor())
        PreferenceGroup("Starting scenario") {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                JedaPicker("Starting identity", PreviewLab.identity, PreviewIdentity.entries, { it.label }) {
                    if (it != PreviewLab.identity) { PreviewLab.identity = it; PreviewLab.state = null }
                }
                JedaPicker("Demo activity", PreviewLab.scenario, DemoPreset.entries, { it.label }) {
                    if (it != PreviewLab.scenario) { PreviewLab.scenario = it; PreviewLab.state = null }
                }
                JedaPicker("Starting membership", PreviewLab.initialMembership, PreviewPreset.entries, { it.label }) {
                    if (it != PreviewLab.initialMembership) { PreviewLab.initialMembership = it; PreviewLab.state = null }
                }
                Note("Changing a preset starts a fresh preview next time.")
            }
        }
        val existing = PreviewLab.state
        val identity = startingOrResumedIdentity(PreviewLab.identity, existing?.identity)
        Note(if (existing != null) "Current session: ${identity.label} · ${existing.membershipLabel}" else "Starts as: ${identity.label}")
        Action(if (existing == null) "Enter customer preview" else "Resume customer preview", { start(false) }, primary = true, enabled = safe)
        Action("Replay onboarding", { start(true) }, neutral = true, enabled = safe)
        existing?.let { live -> PreferenceGroup("Preview lifecycle") {
            PrefRow(Mark.Clock, "Advance to preview expiry", live.membershipLabel, live::expire)
        } }
        Action("Reset preview", PreviewLab::reset, neutral = true)
    }
}
