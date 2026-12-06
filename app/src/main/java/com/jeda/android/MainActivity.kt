package com.jeda.android

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.BroadcastReceiver
import android.content.IntentFilter
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.Job
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jeda.android.auth.AuthSessionManager
import com.jeda.android.data.remote.BackendConfig
import com.jeda.android.data.remote.BackendRepository
import com.jeda.android.data.remote.BackendSettings
import com.jeda.android.monitoring.*
import com.jeda.android.monitoring.visual.VisualSamplingManager
import com.jeda.android.ui.auth.AccountForm
import com.jeda.android.ui.customer.*
import com.jeda.android.ui.navigation.Screen
import com.jeda.android.qa.DeveloperEntry
import com.jeda.android.ui.theme.JEDATheme
import kotlinx.coroutines.launch

private data class RootScene(val page: RootPage, val preview: CustomerPreview?)

class MainActivity : ComponentActivity() {
    private var previewActive = false
    private var refresh: Job? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MonitoringManager.startNotificationSync(applicationContext)
        enableEdgeToEdge()
        setContent {
            JEDATheme {
                val session by AuthSessionManager.sessionFlow.collectAsState()
                var auth by rememberSaveable { mutableStateOf(false) }
                var register by rememberSaveable { mutableStateOf(false) }
                val holder = rememberSaveableStateHolder()
                var preview by remember { mutableStateOf<CustomerPreview?>(null) }
                val scene = RootScene(when {
                    preview != null -> RootPage.Preview
                    auth && register -> RootPage.Register
                    auth -> RootPage.SignIn
                    else -> RootPage.Customer
                }, preview)
                val navigation = updateTransition(scene, label = "JEDA mode and account")
                JedaPageMotion(navigation, motion = { from, to -> rootMotion(from.page, to.page) },
                    keepOutgoing = { from, to -> keepRootContent(from.page, to.page) }) { shown ->
                    val demo = shown.preview
                    when (shown.page) {
                        RootPage.Preview -> if (demo != null) CustomerScreen(account = {}, notify = {}, save = {}, preview = demo, exit = {
                            if (preview === demo) { demo.stop(); preview = null; previewActive = false }
                        })
                        RootPage.SignIn -> AccountForm(false, { auth = false }, { register = true }, { auth = false })
                        RootPage.Register -> AccountForm(true, { register = false }, { register = false }, { auth = false; register = false })
                        RootPage.Customer -> holder.SaveableStateProvider("customer") {
                            CustomerScreen(
                                account = {
                                    if (!session.isLoggedIn || session.isGuest) { register = false; auth = true }
                                    else lifecycleScope.launch {
                                        if (!AuthSessionManager.signOut(applicationContext)) Toast.makeText(this@MainActivity,
                                            "Signed out here. The server did not confirm sign-out.", Toast.LENGTH_LONG).show()
                                    }
                                },
                                notify = ::requestNotificationPermissionIfNeeded,
                                save = { lifecycleScope.launch { saveServer(it) } },
                                enter = { demo ->
                                    if (preview == null && !MonitoringManager.controller.enabled && !VisualSamplingManager.isServiceRunning.value && !VisualSamplingManager.starting.value) {
                                        refresh?.cancel(); previewActive = true; preview = demo
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!previewActive) { refresh?.cancel(); refresh = lifecycleScope.launch { AuthSessionManager.refreshSession(applicationContext) } }
    }

    private suspend fun saveServer(next: BackendConfig) {
        if (!BuildConfig.DEBUG || next == BackendSettings.config) return
        val previous = BackendSettings.config
        val changesServer = !previous.baseUrl.equals(next.baseUrl, ignoreCase = true)
        val previousSession = AuthSessionManager.sessionFlow.value.token
        MonitoringManager.stopMonitoring(applicationContext)
        val saved = (!changesServer || AuthSessionManager.invalidateForEndpointChange(applicationContext)) &&
            BackendSettings.update(applicationContext, next)
        Toast.makeText(this, if (saved) "App backend saved" else "Could not save app backend settings", Toast.LENGTH_SHORT).show()
        if (saved) {
            if (changesServer && previousSession != null) launchOldLogout(previous, previousSession)
            BackendRepository.checkAppHealth(BackendSettings.config)
        }
    }

    private fun launchOldLogout(previous: BackendConfig, token: String) {
        lifecycleScope.launch { BackendRepository.revokeSession(token, previous) }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2001)
        }
    }
}

@Composable
private fun CustomerScreen(account: () -> Unit, notify: () -> Unit, save: (BackendConfig) -> Unit,
    preview: CustomerPreview? = null, exit: () -> Unit = {}, enter: (CustomerPreview) -> Unit = {}) {
    val pageActive = LocalPageActive.current
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val session = preview?.session ?: AuthSessionManager.sessionFlow.collectAsState().value
    val started = preview?.running ?: MonitoringManager.controller.enabledFlow.collectAsState().value
    val scrollOn = preview?.scrollOn ?: MonitoringManager.scrollIntent.collectAsState().value
    val scrollStatus = if (preview != null) Scoring.WAITING else MonitoringManager.scrollStatus.collectAsState().value
    val visualStatus = if (preview != null) Scoring.WAITING else VisualSamplingManager.status.collectAsState().value
    val visualRunning = preview == null && VisualSamplingManager.isServiceRunning.collectAsState().value
    val visualStarting = preview == null && VisualSamplingManager.starting.collectAsState().value
    val rules = TargetAppPolicy.rules
    val selection = preview?.selections ?: rules.selection.collectAsStateWithLifecycle().value
    val consent = preview?.consent ?: GuardPreferences.activityConsent.collectAsState().value
    val config = if (preview == null) BackendSettings.configFlow.collectAsState().value else null
    var realAccess by remember { mutableStateOf(preview == null && isAccessibilityServiceEnabled(context)) }
    var realOverlay by remember { mutableStateOf(preview == null && canDrawOverlays(context)) }
    var realApps by remember { mutableStateOf(if (preview == null) supportedApps(context) else emptyList()) }
    val access = preview?.ready ?: realAccess
    val overlay = preview?.ready ?: realOverlay
    val installed = preview?.apps ?: realApps
    var screen by rememberSaveable { mutableStateOf(if (preview?.onboarding == true) Screen.Onboarding else Screen.Home) }
    var trail by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var showVisualDetails by rememberSaveable { mutableStateOf(false) }
    val activeScreen = screen.takeUnless { it.internalOnly && (!BuildConfig.DEBUG || preview != null) } ?: Screen.About
    var backwards by remember { mutableStateOf(false) }
    var detailId by rememberSaveable { mutableStateOf("") }
    var todayInsights by rememberSaveable { mutableStateOf(false) }
    var editorKey by rememberSaveable { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val feedbackScope = rememberCoroutineScope()
    var feedbackJob by remember { mutableStateOf<Job?>(null) }
    fun feedback(message: String, undo: (() -> Unit)? = null) {
        val tone = when {
            message.startsWith("Couldn’t") -> FeedbackTone.Error
            message.startsWith("No apps") || message.contains("unavailable") || message.contains("not restored") -> FeedbackTone.Neutral
            else -> FeedbackTone.Success
        }
        feedbackJob?.cancel()
        feedbackJob = feedbackScope.launch {
            val answer = snackbar.showSnackbar(JedaFeedback(message, tone, if (undo != null) "Undo" else null))
            if (answer == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }
    fun clearFeedback() { feedbackJob?.cancel(); feedbackJob = null }
    val go: (Screen) -> Unit = { if (screen != it) { clearFeedback(); backwards = false; screen = it; trail = arrayListOf() } }
    val openChild: (Screen) -> Unit = {
        if (it != screen) {
            clearFeedback()
            backwards = false
            if (it == Screen.AddApps || it == Screen.Goals || it == Screen.Insights) editorKey++
            trail = ArrayList(trail + activeScreen.name); screen = it
        }
    }
    val detail: (String) -> Unit = { detailId = it; openChild(Screen.AppDetail) }
    val back: () -> Unit = {
        clearFeedback()
        backwards = true
        screen = trail.lastOrNull()?.let(Screen::valueOf) ?: activeScreen.parent ?: Screen.Home
        trail = ArrayList(trail.dropLast(1))
    }
    val holder = rememberSaveableStateHolder()
    val qaVisual = if (preview != null) preview.premium else BuildConfig.DEBUG && session.isPro
    val canConfigureVisual = preview?.premium ?: (qaVisual && config?.useHttps == true && config.token.isNotBlank())
    fun visualNow() = BuildConfig.DEBUG && AuthSessionManager.sessionFlow.value.isPro &&
        BackendSettings.config.useHttps && BackendSettings.config.token.isNotBlank()
    fun removed(id: String, prior: AppSelection) {
        if (activeScreen == Screen.AppDetail) back()
        val consentAtRemoval = consent
        feedback("${appName(id)} removed") {
            if (preview != null) {
                if (preview.restore(id, prior)) feedback("Preview selection restored") else feedback("Couldn’t restore preview selection")
            } else if (consentAtRemoval && !GuardPreferences.activityConsent.value) feedback("Selection was not restored after consent was withdrawn")
            else if (rules.restore(id, prior, visualNow())) {
                MonitoringManager.selectionChanged(); feedback("${appName(id)} restored")
            } else feedback("Couldn’t restore ${appName(id)}")
        }
    }
    val change: (String, Guard, Boolean) -> Unit = { id, guard, enabled ->
        val prior = if (preview != null) preview.selections.rows[id] else rules.selection.value.rows[id]
        if (preview != null) {
            if (!preview.change(id, guard, enabled)) feedback("Couldn’t save preview selection")
            else if (!enabled && prior != null && preview.selections.rows[id] == null) removed(id, prior)
        } else if (!rules.change(id, guard, enabled, visualNow())) feedback("Couldn’t save app preferences")
        else {
            MonitoringManager.selectionChanged()
            if (!enabled && prior != null && rules.guards(id).isEmpty()) removed(id, prior)
        }
    }
    val ready = consent && access && overlay
    val scrollCount = remember(installed, selection) { installed.count { Guard.SCROLL in selection.selected(it.id, it.installedAt) } }
    val visualCount = remember(installed, selection, canConfigureVisual) {
        installed.count { canConfigureVisual && Guard.VISUAL in it.eligible(true) && Guard.VISUAL in selection.selected(it.id, it.installedAt) }
    }
    val stop: () -> Unit = { if (preview != null) preview.stop() else MonitoringManager.stopMonitoring(context) }
    val stopVisual: () -> Unit = { if (preview == null) VisualSamplingManager.stopService(context) }
    val start: () -> Unit = {
        if (preview != null) preview.start() else {
            MonitoringManager.startMonitoring(context)
            if (MonitoringManager.controller.enabled) notify()
            else Toast.makeText(context, "Android Accessibility is not connected yet. Review device permissions and try again.", Toast.LENGTH_LONG).show()
        }
    }
    BackHandler(pageActive && (preview != null || activeScreen.parent != null || trail.isNotEmpty())) {
        if (preview != null && (activeScreen in Screen.tabs || activeScreen == Screen.Onboarding)) exit() else back()
    }
    if (preview == null && pageActive) DisposableEffect(lifecycle, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                realAccess = isAccessibilityServiceEnabled(context)
                realOverlay = canDrawOverlays(context)
                realApps = supportedApps(context)
                if (!realAccess || !realOverlay) stop()
            }
        }
        val packages = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.data?.schemeSpecificPart in TargetAppPolicy.rrsPackages) {
                    realApps = supportedApps(context)
                    MonitoringManager.selectionChanged()
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(context, packages, filter, ContextCompat.RECEIVER_EXPORTED)
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer); context.unregisterReceiver(packages) }
    }

    val navigation = updateTransition(activeScreen, label = "customer navigation")
    val tabCursor = rememberTabCursor(activeScreen)
    val visits = remember(preview, session.token, session.isGuest, session.isLoggedIn, consent) { ChartVisits() }
    CompositionLocalProvider(LocalPreviewActivity provides preview?.activity, LocalChartVisits provides visits) {
    Scaffold(topBar = {
        if (preview != null) Surface(color = MaterialTheme.colorScheme.surface) {
            Row(Modifier.statusBarsPadding().fillMaxWidth().padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Note("QA customer preview · Demo", Modifier.weight(1f), tint = attentionColor())
                TextButton(exit, Modifier.heightIn(min = JedaSize.Touch)) { Text("Exit preview") }
            }
        }
    }, snackbarHost = { JedaSnackbarHost(snackbar) }, bottomBar = {
        if (activeScreen in Screen.tabs) JedaTabs(activeScreen, tabCursor, go)
    }) { inset ->
        JedaPageMotion(navigation, Modifier.padding(inset).consumeWindowInsets(inset),
            motion = { from, to -> customerMotion(from, to, backwards) },
            identity = { if (it in Screen.tabs) Screen.Home else it }) { destination ->
        val m = Modifier.fillMaxSize()
        val routeActive = LocalPageActive.current
        val key = when (destination) {
            Screen.AddApps, Screen.Goals, Screen.Insights -> "${destination.name}:$editorKey"
            Screen.AppDetail -> "${destination.name}:$detailId"
            else -> destination.name
        }
        val body: @Composable () -> Unit = {
        holder.SaveableStateProvider(key) {
            when (destination) {
                Screen.Home -> HomePage(m, started, ready, scrollOn, scrollCount, scrollStatus, visualRunning, visualStarting, visualStatus,
                    start, stop, { openChild(Screen.Permissions) }, { go(Screen.Apps) }, { if (preview != null) preview.toggleScroll() else if (!MonitoringManager.setScrollEnabled(!scrollOn)) feedback("Couldn’t save Scroll Guard preference") },
                    { showVisualDetails = true }, { todayInsights = true; openChild(Screen.Insights) }, { openChild(Screen.Privacy) },
                    qaVisual, routeActive, preview, visualCount)
                Screen.Apps -> AppsPage(m, installed, selection, canConfigureVisual, change,
                    { openChild(Screen.AddApps) }, detail, { showVisualDetails = true })
                Screen.AddApps -> AddAppsPage(m, installed, selection, canConfigureVisual, back) { ids ->
                    val added = if (preview != null) preview.add(ids) else rules.add(ids, visualNow())
                    when {
                        added == null -> feedback("Couldn’t save apps. Try again.")
                        added.isEmpty() -> feedback("No apps added. Check which apps are available.")
                        else -> {
                            if (preview == null) MonitoringManager.selectionChanged(); back()
                            val summary = if (added.size == 1) "${installed.find { it.id == added.first() }?.label ?: appName(added.first())} added" else "${added.size} apps added"
                            feedback(if (added.size == ids.size) summary else "$summary; ${ids.size - added.size} unavailable")
                        }
                    }
                }
                Screen.AppDetail -> {
                    val id = detailId
                    val app = installed.find { it.id == id }
                    AppDetailPage(m, id, app, selection.selected(id, app?.installedAt), canConfigureVisual,
                        back, { openChild(Screen.Privacy) }, change, routeActive) {
                        val prior = if (preview != null) preview.selections.rows[id] else rules.selection.value.rows[id]
                        if (prior != null && (preview?.remove(id) ?: rules.remove(id))) {
                            if (preview == null) MonitoringManager.selectionChanged()
                            removed(id, prior)
                        }
                        else feedback("Couldn’t remove ${appName(id)}")
                    }
                }
                Screen.Profile -> ProfilePage(m, session, { openChild(Screen.Settings) },
                    { todayInsights = false; openChild(Screen.Insights) }, { openChild(Screen.Privacy) },
                    { openChild(Screen.Membership) }, {
                        if (preview == null) account()
                        else if (session.isGuest) openChild(Screen.PreviewSignIn)
                        else { clearFeedback(); preview.registered(false) }
                    }, preview)
                Screen.Membership -> if (preview != null) preview.Membership(m, back, visualSetup = false) { go(Screen.Home) } else MembershipPage(m, session, back)
                Screen.Onboarding -> preview?.Onboarding(m) { go(Screen.Home) }
                Screen.PreviewSignIn, Screen.PreviewRegister -> if (preview != null) AccountForm(
                    destination == Screen.PreviewRegister, back,
                    { backwards = destination == Screen.PreviewRegister; screen = if (backwards) Screen.PreviewSignIn else Screen.PreviewRegister },
                    back, { preview.registered(true); back() }, modifier = m)
                Screen.Insights -> InsightsPage(m, todayInsights, qaVisual && routeActive, installed,
                    back, { openChild(Screen.Privacy) }, detail)
                Screen.Settings -> SettingsIndex(m, back, openChild)
                Screen.Goals -> GoalsPage(m, back, preview) { if (it) { back(); feedback("Your goals have been updated") } else feedback("Couldn’t save goals. Try again.") }
                Screen.Permissions -> PermissionPage(m, consent, access, overlay, back, { if (preview != null) preview.agree() else GuardPreferences.activityConsent(true) },
                    { if (preview != null) preview.mockPermissions() else openAccessibilitySettings(context) },
                    { if (preview != null) preview.mockPermissions() else openOverlaySettings(context) }, { go(Screen.Apps) }, preview != null)
                Screen.Privacy -> PrivacyPage(m, visualRunning, back, stopVisual, { message -> feedback(message) }, preview) {
                    if (preview != null) preview.revoke() else { stop(); GuardPreferences.activityConsent(false) }
                }
                Screen.Visual -> if (preview?.premium == true) preview.Membership(m, back, visualSetup = true, home = back)
                    else VisualPage(m, back, { openChild(Screen.Membership) }, visualRunning, stopVisual)
                Screen.Help -> Page("Help", m, back) {
                    Panel { Title("Get started"); Note("Add supported apps in Apps, then start protection from Home.") }
                    Panel { Title("Protection"); Note("Scroll Guard checks activity in supported apps you select. Stop all protection ends monitoring and removes any pause.") }
                    Panel { Title("Device permissions"); Note("Review Android Accessibility and display-over-other-apps access in Device permissions."); Link("Review permissions", { openChild(Screen.Permissions) }) }
                    Panel { Title("If protection is unavailable"); Note("Check your connection and permissions. Scroll Guard needs its scoring service; a saved preference does not mean it is running.") }
                }
                Screen.About -> Page("About", m, back) {
                    Panel { Title("JEDA"); Note("Version ${BuildConfig.VERSION_NAME}"); Note("A voluntary tool for digital wellbeing, not a diagnosis or a device lock.") }
                    if (BuildConfig.DEBUG && preview == null) SheetSurface(inset = 0) { PrefRow(Mark.Sliders, "Developer settings", "Internal testing", { openChild(Screen.DeveloperSettings) }) }
                }
                Screen.QaMembership -> if (BuildConfig.DEBUG) MembershipPage(m, session, back, preview = true)
                Screen.QaMindful -> if (BuildConfig.DEBUG) QaPausePreview(m, false, back)
                Screen.QaExtended -> if (BuildConfig.DEBUG) QaPausePreview(m, true, back)
                Screen.DeveloperSettings -> if (BuildConfig.DEBUG && preview == null) DeveloperEntry(m, back, save, enter)
            }
        }
        }
        if (destination in Screen.tabs) TabTravel(destination, tabCursor, routeActive, body) else body()
    }
    }
    if (pageActive && showVisualDetails) {
        val action = visualGuardSheetAction(activePreviewMembership = preview?.premium == true)
        VisualDetailsSheet({ showVisualDetails = false }, action) {
            showVisualDetails = false
            openChild(action.destination)
        }
    }
    }
}

fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    return enabledServices.split(':').any { it.startsWith(context.packageName + "/") }
}

fun openAccessibilitySettings(context: Context) {
    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
}

fun canDrawOverlays(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.M || Settings.canDrawOverlays(context)

fun openOverlaySettings(context: Context) {
    context.startActivity(
        Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            android.net.Uri.parse("package:${context.packageName}")
        )
    )
}
