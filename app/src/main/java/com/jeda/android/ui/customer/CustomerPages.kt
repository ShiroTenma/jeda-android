package com.jeda.android.ui.customer

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.runtime.*

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip

import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import com.jeda.android.monitoring.*

internal data class InstalledApp(val id: String, val label: String, val icon: Drawable, val social: Boolean, val installedAt: Long, val fixture: Boolean = false)

internal fun InstalledApp.eligible(visual: Boolean): Set<Guard> = if (!fixture) TargetAppPolicy.rules.eligible(id, visual) else buildSet {
    if (social) add(Guard.SCROLL)
    if (visual) add(Guard.VISUAL)
}

internal fun supportedApps(context: Context): List<InstalledApp> {
    val pm = context.packageManager
    return (TargetAppPolicy.socialApps + TargetAppPolicy.browserApps).mapNotNull { (id, label) ->
        try { installIdentity(context, id)?.let { InstalledApp(id, label, pm.getApplicationIcon(id), id in TargetAppPolicy.fdsPackages, it) } }
        catch (_: android.content.pm.PackageManager.NameNotFoundException) { null }
    }.sortedBy { it.label.lowercase(java.util.Locale.ROOT) }
}

@Composable internal fun HomePage(modifier: Modifier, started: Boolean, ready: Boolean, scrollOn: Boolean,
    scrollCount: Int, scroll: Scoring, visualRunning: Boolean, visualStarting: Boolean, visual: Scoring,
    start: () -> Unit, stop: () -> Unit, permissions: () -> Unit, apps: () -> Unit,
    toggleScroll: () -> Unit, visualDetails: () -> Unit, activity: () -> Unit, historySetup: () -> Unit, visualHistory: Boolean, screenVisible: Boolean, preview: CustomerPreview? = null, visualCount: Int = 0) {
    val c = MaterialTheme.colorScheme
    val anyRunning = started || visualRunning || visualStarting
    val stage = homeStage(started, ready, scrollOn, scrollCount, scroll, visualRunning, visual)
    val description: (HomeStage) -> String = { state -> when (state) {
        HomeStage.Setup -> "Allow the permissions needed to show Mindful Pauses."
        HomeStage.ChooseApps -> "Select supported apps to get started."
        HomeStage.Off -> "Start when you want a little help staying mindful."
        HomeStage.Waiting -> "Open a selected app to begin."
        HomeStage.Available -> if (visualRunning && visual == Scoring.AVAILABLE && !(scrollOn && scroll == Scoring.AVAILABLE)) "Visual Guard is running." else "Protection applies to your selected apps."
        HomeStage.Limited -> "One guard needs attention."
        HomeStage.Unavailable -> if (scroll == Scoring.DISPLAY_UNAVAILABLE || visual == Scoring.DISPLAY_UNAVAILABLE) "JEDA couldn’t show a pause. Check device permissions." else "JEDA can’t check activity right now. It will retry in your selected apps."
    }
    }
    val operationalBody = when {
        preview != null && started -> "Simulated only. No monitoring or scoring."
        visualStarting -> "Android is starting the authorized QA sharing session."
        stage == HomeStage.Off && !scrollOn -> "Turn on Scroll Guard before starting protection."
        else -> description(stage)
    }
    val amber = attentionColor()
    val tone = when (stage) {
        HomeStage.Setup, HomeStage.ChooseApps, HomeStage.Limited, HomeStage.Unavailable -> amber
        HomeStage.Available -> c.primary
        HomeStage.Off, HomeStage.Waiting -> c.onSurfaceVariant
    }
    val scrollTone = when {
        !scrollOn -> c.onSurfaceVariant
        !ready || scrollCount == 0 || (started && scroll.failed()) -> amber
        started && scroll == Scoring.AVAILABLE -> c.primary
        else -> c.onSurfaceVariant
    }
    Page("jeda.", modifier, compact = true, trailing = { if (preview?.premium == true) AssistChip(visualDetails, { Text("Shield+ preview") }) }) {
        SheetSurface(verticalInset = 10) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AnimatedContent(stage, transitionSpec = {
                    (fadeIn(tween(275, delayMillis = 110)) + scaleIn(tween(JedaMotion.Protection, easing = JedaMotion.Emphasized), initialScale = .92f)) togetherWith fadeOut(tween(105))
                }, label = "protection symbol") { state ->
                    ShieldArt(when (state) { HomeStage.Setup -> Mark.Phone; HomeStage.Off -> Mark.Pause; else -> Mark.Shield },
                        tone, size = 88.dp)
                }
                Column(Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(if (preview != null && started) "Protection preview running" else if (visualStarting) "Starting screen sharing" else statusTitle(stage), style = MaterialTheme.typography.headlineSmall,
                            color = c.onSurface, fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
                        Note(operationalBody, Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                            textAlign = TextAlign.Center)
                }
            }
            when {
                anyRunning -> Action(if (preview == null) "Stop all protection" else "Stop protection preview", stop, neutral = true)
                !ready -> Action("Review permissions", permissions, primary = true, attention = true)
                scrollCount == 0 -> Action("Choose apps", apps, primary = true, attention = true)
                !scrollOn -> Action("Turn on Scroll Guard", toggleScroll, primary = true)
                else -> Action(if (preview == null) "Start protection" else "Start protection preview", start, primary = true)
            }
        }
        ContentSection {
            Title("Your protection")
            SheetSurface(verticalInset = 8) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MarkBadge(Mark.Leaf, scrollTone)
                    Column(Modifier.weight(1f)) {
                        Title("Scroll Guard")
                        Note(when {
                            !scrollOn -> "Off"
                            scrollCount == 0 -> "No apps selected"
                            !ready -> "Setup needed"
                            !started -> "Configured · Not running"
                            scroll.failed() -> "Unavailable"
                            scroll == Scoring.AVAILABLE -> "Active"
                            else -> "Waiting"
                        } + " · $scrollCount selected", tint = scrollTone)
                    }
                    GuardSwitch(scrollOn, "Scroll Guard", { toggleScroll() })
                }

            }
            SheetSurface(Modifier.clip(JedaSize.CardShape).clickable(onClick = visualDetails), premium = true, verticalInset = 8) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MarkBadge(Mark.Eye, c.secondary)
                    Column(Modifier.weight(1f)) { Title("Visual Guard", true); Note(if (preview?.premium == true) when (guardConfiguration(preview.visualOn, visualCount)) {
                            GuardConfiguration.Off -> "Off · App preferences kept"
                            GuardConfiguration.NoApps -> "Enabled · Choose apps"
                            GuardConfiguration.Configured -> "$visualCount configured · Preview only"
                        } else "Content protection") }
                    if (preview?.premium == true) GuardSwitch(preview.visualOn, "Visual Guard preview", { preview.toggleVisual() }, premium = true)
                    else if (!visualRunning) Glyph(Mark.Lock, c.secondary)
                }
                if (visualRunning || visualStarting) Note(when {
                    visualStarting -> "Starting screen sharing"
                    visual.failed() -> "Unavailable · Test mode"
                    visual == Scoring.AVAILABLE -> "Active · Test mode"
                    else -> "Waiting · Test mode"
                }, tint = c.secondary)
            }
        }
        ContentSection {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { Title("Today’s activity") }
                Link("View insights", activity)
            }
            ActivitySummary(ActivityPeriod.Today, historySetup, visualAvailable = visualHistory && screenVisible)
        }
    }
}

private fun statusTitle(stage: HomeStage) = when (stage) {
    HomeStage.Setup -> "Complete your setup"; HomeStage.ChooseApps -> "Choose apps to protect"
    HomeStage.Off -> "Protection is off"; HomeStage.Waiting -> "Waiting for activity"
    HomeStage.Available -> "Protection active"; HomeStage.Limited -> "Protection limited"
    HomeStage.Unavailable -> "Protection unavailable"
}
