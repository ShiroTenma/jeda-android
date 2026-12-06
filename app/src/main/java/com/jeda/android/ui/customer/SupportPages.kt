package com.jeda.android.ui.customer

import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.jeda.android.BuildConfig
import com.jeda.android.monitoring.GuardHistory
import com.jeda.android.monitoring.GuardPreferences

@Composable internal fun PermissionPage(modifier: Modifier, consent: Boolean, access: Boolean, overlay: Boolean,
    back: () -> Unit, accept: () -> Unit, accessibility: () -> Unit, overlays: () -> Unit, apps: () -> Unit, preview: Boolean = false) {
    Page("Device permissions", modifier, back, compact = true) {
        if (consent && access && overlay) SheetSurface {
            Title(if (preview) "Preview permissions configured" else "Required permissions granted")
            Note(if (preview) "Android permissions are unchanged." else "Backend scoring availability is checked separately.")
        }
        Panel {
            Title("How Scroll Guard works")
            Note("While protection is on, JEDA uses Android Accessibility to identify the foreground app and count scrolling in selected social apps. It sends counts, timing and the app identifier to a server for scoring. It does not read screen text or browser scrolling.")
            Note("Display over other apps lets JEDA show a Mindful Pause. You can leave the app or stop protection at any time.")
            if (!consent) Action("Agree to activity detection", accept, true)
        }
        if (consent && preview) {
            Action("Simulate permissions", accessibility, neutral = true)
            Action("Choose apps", apps)
        } else if (consent) {
            PreferenceGroup("Android settings") {
                PrefRow(Mark.Phone, "Accessibility", if (access) "Allowed" else "Not granted", accessibility)
                DividerLine()
                PrefRow(Mark.Shield, "Display over other apps", if (overlay) "Allowed" else "Not granted", overlays)
            }
            Action("Choose apps", apps)
        }
    }
}

@Composable internal fun PrivacyPage(modifier: Modifier, visualRunning: Boolean, back: () -> Unit,
    stop: () -> Unit, feedback: (String) -> Unit, preview: CustomerPreview? = null, revoke: () -> Boolean) {
    val visits = LocalChartVisits.current
    val consent = preview?.consent ?: GuardPreferences.activityConsent.collectAsState().value
    val history = preview?.activity?.enabled ?: GuardHistory.optIn.collectAsState().value
    var dialog by remember { mutableStateOf("") }
    var storage by rememberSaveable { mutableStateOf(false) }
    var scroll by rememberSaveable { mutableStateOf(false) }
    var visual by rememberSaveable { mutableStateOf(false) }
    Page("Privacy & data", modifier, back) {
        Note(if (preview != null) "Preview changes affect demo data only." else "Choose what JEDA collects and keeps.")
        ContentSection {
            Title("Activity history")
            Panel {
                Toggle("Keep activity history", history) {
                    if (it) dialog = "enable" else dialog = "disable"
                }
                Note("Stores shown pauses on this device only.")
                Title("History retention")
                Note("Up to 30 days · Maximum 500 entries")
                Link(if (storage) "Hide storage details" else "What information is stored?", { storage = !storage })
                if (storage) Note("JEDA keeps pause type, app and timestamp. It does not keep images, URLs or scores in history or sync it to your account. A separate rolling counter is used for pause escalation.")
                TextButton(onClick = { dialog = "delete" }, modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete local activity data") }
            }
        }
        PreferenceGroup("Protection permissions") {
            PrefRow(Mark.Leaf, "Scroll Guard", "Activity counts and timing", { scroll = !scroll })
            if (scroll) Column(Modifier.padding(16.dp)) {
                Note("Sends activity counts, timing and selected social app identifiers to the analysis server, not screen text or URLs.")
                if (consent) Link("Withdraw activity consent", { dialog = "revoke" }) else Note("Activity consent is off.")
            }
            DividerLine()
            PrefRow(Mark.Eye, "Screen sharing", if (visualRunning) "QA screen sharing is on" else "Currently off", { visual = !visual }, premium = true)
            if (visual) Column(Modifier.padding(16.dp)) {
                Note("Customer builds do not capture screens. Controlled debug tests require separate consent and send samples to the configured server. A shared display can include private content; server and infrastructure retention have not been verified.")
                if (visualRunning) Link("Stop screen sharing", stop, premium = true)
            }
        }
        if (LocalPageActive.current && dialog.isNotEmpty()) {
            val (title, body, confirm) = when (dialog) {
                "enable" -> Triple("Keep activity history?", "Store pause type, app and time on this device for up to 30 days (500 entries). No images, URLs, scores or account sync. You can turn this off and delete the entries anytime.", "Enable history")
                "disable" -> Triple("Turn off activity history?", "This deletes recorded pause history from this device. The separate escalation counter stays.", "Turn off")
                "revoke" -> Triple("Withdraw monitoring consent?", "Protection and screen sharing stop immediately. Your existing activity history is not erased.", "Withdraw")
                else -> Triple("Delete local activity data?", "This clears local pause history and the rolling pause counter. It does not delete server data.", "Delete")
            }
            JedaDialog(title, if (preview != null) "Affects demo state only. $body" else body, confirm, { dialog = "" }, dialog != "enable") {
                    when (dialog) {
                        "enable" -> feedback(if ((preview?.setHistory(true) ?: GuardHistory.setEnabled(true))) "Activity history enabled" else "Couldn’t save activity history preference")
                        "disable" -> {
                            val saved = preview?.setHistory(false) ?: GuardHistory.setEnabled(false)
                            if (saved) visits?.clear()
                            feedback(if (saved) "Activity history turned off" else "Couldn’t turn off activity history")
                        }
                        "revoke" -> feedback(if (revoke()) "Monitoring consent withdrawn" else "Protection stopped; consent change couldn’t be saved")
                        else -> if (preview?.clearHistory() ?: GuardHistory.clear()) {
                            visits?.clear()
                            if (preview == null) com.jeda.android.monitoring.MonitoringManager.interventions.reset()
                            feedback("Local activity history deleted")
                        } else feedback("Couldn’t delete local activity history")
                    }
                    dialog = ""
            }
        }
    }
}

@Composable internal fun GoalsPage(modifier: Modifier, back: () -> Unit, preview: CustomerPreview? = null, result: (Boolean) -> Unit) {
    val goals = preview?.goals ?: GuardPreferences.goals.collectAsState().value
    var draft by rememberSaveable { mutableStateOf(ArrayList(goals)) }
    Page("Personal goals", modifier, back, footer = {
        Box(Modifier.padding(bottom = 8.dp)) {
            Action("Save goals", { result(preview?.saveGoals(draft.toSet()) ?: GuardPreferences.saveGoals(draft.toSet())) }, primary = true, enabled = draft.toSet() != goals)
        }
    }) {
        Note("Choose what you want to focus on. Goals stay on this device and don’t change protection.")
        SheetSurface(inset = 0) { listOf("Reduce mindless scrolling", "Avoid adult content", "Improve study or work focus", "Build better nighttime habits").forEach { goal ->
                Row(Modifier.fillMaxWidth().toggleable(goal in draft, role = Role.Checkbox) {
                    draft = ArrayList(if (it) draft + goal else draft - goal)
                }.heightIn(min = 52.dp).padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(goal, Modifier.weight(1f)); Checkbox(goal in draft, onCheckedChange = null)
                }
            DividerLine()
        } }
    }
}

@Composable internal fun VisualPage(modifier: Modifier, back: () -> Unit, membership: () -> Unit, running: Boolean, stop: () -> Unit) {
    Page("Visual Guard", modifier, back) {
        Panel { Title("Content protection", true); Note("Designed to look for potentially adult imagery in selected social apps and browsers. It can miss content and flag safe material. Accuracy for real-life imagery, illustration and 3D renders has not been established.") }
        Panel { Title("Screen sharing and processing"); Note("Visual Guard is not available in the customer build. In controlled tests, Visual Guard uses separate Android screen-sharing consent and sends samples to a server.");
            if (running) Action("Stop screen sharing", stop) }
        Link("Explore Shield+", membership, premium = true)
    }
}
