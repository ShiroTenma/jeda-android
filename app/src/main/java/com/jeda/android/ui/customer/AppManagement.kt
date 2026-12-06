package com.jeda.android.ui.customer

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.jeda.android.monitoring.*

@Composable internal fun AppIcon(app: InstalledApp?, size: Dp = JedaSize.AppIcon) {
    if (app == null) Glyph(Mark.Apps, modifier = Modifier.size(size))
    else Canvas(Modifier.size(size)) {
        val px = this.size.width.toInt()
        app.icon.setBounds(0, 0, px, px)
        app.icon.draw(drawContext.canvas.nativeCanvas)
    }
}

@Composable internal fun AppsPage(modifier: Modifier, installed: List<InstalledApp>, selection: AppSelections,
    visual: Boolean, change: (String, Guard, Boolean) -> Unit, add: () -> Unit, detail: (String) -> Unit, explain: () -> Unit) {
    val apps = installed.filter { selection.selected(it.id, it.installedAt).any { guard -> guard == Guard.SCROLL || visual } }
    Page("Apps", modifier, trailing = { TextButton(onClick = add, modifier = Modifier.heightIn(min = JedaSize.Touch), shape = JedaSize.ControlShape, colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer), contentPadding = PaddingValues(horizontal = 12.dp)) { Text("+ Add apps") } }) {
        Note("${apps.size} selected ${if (apps.size == 1) "app" else "apps"}")
        ContentSection {
            Title("Protected apps")
            if (apps.isEmpty()) SheetSurface {
                EmptyActivity(Mark.Apps, "No apps selected", "Add a supported app installed on this device.")
            } else BoxWithConstraints {
                val compact = maxWidth >= 255.dp && LocalDensity.current.fontScale <= 1.25f
                SheetSurface(Modifier.animateContentSize(tween(JedaMotion.Expand)), inset = 0) {
                    if (compact) Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 8.dp)) {
                        val colors = MaterialTheme.colorScheme
                        Text("Application", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
                        Text("Scroll", Modifier.width(52.dp), color = colors.primary, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                        if (visual) Text("Visual", Modifier.width(52.dp), color = colors.secondary, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
                    }
                    apps.forEach { app -> key(app.id) {
                        DividerLine()
                        val guards = selection.selected(app.id, app.installedAt)
                        val controls: @Composable (Boolean) -> Unit = { labels ->
                            GuardControls(app, guards, visual, labels, change)
                        }
                        val name: @Composable (Modifier) -> Unit = { m ->
                            Row(m.clip(JedaSize.ControlShape).clickable { detail(app.id) }.heightIn(min = JedaSize.Row).padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                AppIcon(app); Text(app.label, Modifier.weight(1f)); Glyph(Mark.Arrow, modifier = Modifier.size(16.dp))
                            }
                        }
                        if (compact) Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            name(Modifier.weight(1f)); controls(false)
                        } else Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
                            name(Modifier.fillMaxWidth()); controls(true)
                        }
                    } }
                }
            }
        }
        PreferenceGroup("Visual Guard") {
            PrefRow(Mark.Eye, if (visual) "Visual Guard preferences" else "Content protection", if (visual) "Manage your content protection" else "Explore Shield+ availability", explain, true)
        }

    }
}

@Composable private fun SummaryLine(mark: Mark, name: String, text: String, premium: Boolean = false) {
    val tint = if (premium) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Glyph(mark, tint); Text(name, Modifier.weight(1f)); Note(text, tint = tint)
    }
}

@Composable private fun GuardControls(app: InstalledApp, guards: Set<Guard>, visual: Boolean, labels: Boolean,
    change: (String, Guard, Boolean) -> Unit) {
    val scope = app.eligible(visual)
    for (guard in Guard.entries) {
        if (guard == Guard.VISUAL && !visual) continue
        val name = if (guard == Guard.SCROLL) "Scroll Guard" else "Visual Guard"
        if (guard in scope) {
            val switch: @Composable () -> Unit = { GuardSwitch(guard in guards, "$name for ${app.label}",
                { change(app.id, guard, it) }, premium = guard == Guard.VISUAL) }
            if (labels) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Note(name, Modifier.weight(1f)); switch()
            } else switch()
        } else if (!labels) Box(Modifier.width(52.dp).clearAndSetSemantics {
            contentDescription = if (guard == Guard.SCROLL) "Scroll Guard does not support browsers" else "Visual Guard unavailable"
        }, contentAlignment = Alignment.Center) {
            Note("—")
        }
    }
}

@Composable internal fun AddAppsPage(modifier: Modifier, installed: List<InstalledApp>, selection: AppSelections,
    visual: Boolean, back: () -> Unit, commit: (Set<String>) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    var draft by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val canAdd = installed.filter { it.eligible(visual).isNotEmpty() }
    fun added(app: InstalledApp) = selection.selected(app.id, app.installedAt).any { it == Guard.SCROLL || visual }
    val allAdded = canAdd.isNotEmpty() && canAdd.all(::added)
    val picked = canAdd.filter { !added(it) && it.id in draft }.map { it.id }.toSet()
    val rows = if (allAdded) canAdd else canAdd.filter { it.label.contains(search.trim(), ignoreCase = true) }
    Page("Add apps", modifier.imePadding(), back, footer = {
        Box(Modifier.padding(bottom = 8.dp)) {
            if (!allAdded && canAdd.isNotEmpty()) Action(when (picked.size) { 0 -> "Select apps to add"; 1 -> "Add 1 app"; else -> "Add ${picked.size} apps" }, {
                focus.clearFocus(); commit(picked)
            }, primary = true, enabled = picked.isNotEmpty())
        }
    }) {
        if (allAdded) Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            MarkBadge(Mark.Check, MaterialTheme.colorScheme.primary, Modifier.size(64.dp))
            Title("You’re all set.")
            Note("All supported apps have been added.", textAlign = TextAlign.Center)
        } else if (canAdd.isNotEmpty()) {
            Note("Select supported apps installed on this device.")
            JedaField(search, { search = it }, "Search installed apps")
        }
        ContentSection {
            Caption(if (allAdded) "Already added · ${rows.size}" else "Available apps")
            if (rows.isEmpty()) EmptyActivity(Mark.Apps, if (search.isBlank()) "No eligible apps installed" else "No matching apps",
                if (search.isBlank()) "JEDA lists only installed apps supported by an available guard." else "Try a different app name.")
            if (rows.isNotEmpty()) SheetSurface(inset = 0) { rows.forEach { app -> key(app.id) {
                val added = added(app)
                val checked = added || app.id in draft
                Row(Modifier.fillMaxWidth().clip(JedaSize.ControlShape).toggleable(checked, enabled = !added, role = Role.Checkbox) {
                    draft = ArrayList(if (it) draft + app.id else draft - app.id)
                }.heightIn(min = 56.dp).padding(6.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppIcon(app)
                    Column(Modifier.weight(1f)) { Text(app.label); Note(if (added) "Already added" else if (app.social) "Scroll Guard" else "Visual Guard") }
                    if (allAdded) Glyph(Mark.Check, MaterialTheme.colorScheme.primary) else Checkbox(checked, onCheckedChange = null, enabled = !added)
                }
                DividerLine()
            } } }
        }
        if (allAdded || canAdd.isEmpty()) Action("Back to apps", back, neutral = true)
        if (!allAdded && !visual) Note("Browsers require available Visual Guard access.")
    }
}

@Composable internal fun AppDetailPage(modifier: Modifier, id: String, app: InstalledApp?, guards: Set<Guard>,
    visual: Boolean, back: () -> Unit, privacy: () -> Unit, change: (String, Guard, Boolean) -> Unit, screenVisible: Boolean = true, remove: () -> Unit) {
    Page("App details", modifier, back) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AppIcon(app, 48.dp)
            Column(Modifier.weight(1f)) { Text(app?.label ?: appName(id), style = MaterialTheme.typography.headlineSmall); Note(if (app == null) "Not installed" else if (guards.any { it == Guard.SCROLL || visual }) "Protection configured" else "Not selected") }
        }
        Title("Recorded activity")
        ActivitySummary(ActivityPeriod.Week, privacy, id, visualAvailable = visual && screenVisible)
        if (app != null && app.eligible(visual).isNotEmpty()) ContentSection {
            Title("Protection preferences")
            SheetSurface(verticalInset = 6) { GuardControls(app, guards, visual, true, change) }
        }
        if (app != null && guards.isNotEmpty()) ContentSection {
            DividerLine(0)
            TextButton(onClick = remove, modifier = Modifier.heightIn(min = JedaSize.Touch), shape = JedaSize.ControlShape,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Remove from your apps") }
        }
    }
}

internal fun appName(id: String) = TargetAppPolicy.socialApps[id] ?: TargetAppPolicy.browserApps[id] ?: "Unavailable app"
