package com.jeda.android.ui.customer

import androidx.compose.animation.core.*
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jeda.android.BuildConfig
import com.jeda.android.monitoring.GuardHistory
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.delay

@Composable private fun currentInstant(): Instant {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(Instant.now(), lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = Instant.now()
                delay(30_000L - value.toEpochMilli() % 30_000L)
            }
        }
    }
    return now
}

@Composable private fun HistoryOffCard(setup: () -> Unit) {
    SheetSurface {
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(7.dp)) {
            MarkBadge(Mark.Lock, MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Activity history is off", style = MaterialTheme.typography.titleMedium)
            Note("Choose whether to keep pause history on this device.", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            Link("Set up activity history", setup)
        }
    }
}

@Composable private fun privateReveal(available: Boolean): MutableState<Boolean> {
    val reveal = remember(available) { mutableStateOf(false) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) reveal.value = false
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }
    return reveal
}

internal enum class Plot(val height: Int, val interactive: Boolean) { Home(74, false), Profile(88, false), Insights(172, true), App(116, true) }

@Composable internal fun ActivitySummary(period: ActivityPeriod, setup: () -> Unit, app: String? = null,
    visualAvailable: Boolean = false, plot: Plot = if (app != null) Plot.App else if (period == ActivityPeriod.Today) Plot.Home else Plot.Profile) {
    val preview = LocalPreviewActivity.current
    val enabled = preview?.enabled ?: GuardHistory.optIn.collectAsStateWithLifecycle().value
    val entries = preview?.entries ?: GuardHistory.entries.collectAsStateWithLifecycle().value
    val now = preview?.anchor ?: currentInstant()
    var reveal by privateReveal(visualAvailable && enabled)
    val data = remember(entries, period, now, app, reveal, enabled, visualAvailable) {
        activityData(if (enabled) entries else emptyList(), period, now, ZoneId.systemDefault(), reveal && visualAvailable, app)
    }
    val showVisual = enabled && reveal && visualAvailable
    var wasVisible by remember { mutableStateOf(false) }
    val concealed = wasVisible && !showVisual
    SideEffect { wasVisible = showVisual }
    val day = now.atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    key(showVisual) { ActivityCard(enabled, data, period, setup, plot, day, preview?.partial == true, showVisual, app, concealed = concealed) }
    if (visualAvailable && enabled) Link(if (reveal) "Hide visual activity" else "Show visual activity", { reveal = !reveal }, premium = true)
}

@Composable internal fun ActivityCard(enabled: Boolean, data: ActivityData, period: ActivityPeriod, setup: () -> Unit, plot: Plot,
    day: Long, partial: Boolean = false, visualIncluded: Boolean = false, app: String? = null,
    periodChanged: Boolean = false, concealed: Boolean = false) {
    if (!enabled) HistoryOffCard(setup) else SheetSurface {
        val visits = LocalChartVisits.current
        val active = LocalPageActive.current
        val visit = ChartVisit(plot, period, app, day)
        val signature = remember(data) { data.hashCode() }
        // Private values are not added to the visit cache. Concealment snaps to filtered geometry.
        val animate = remember(visits, visit, signature, visualIncluded) {
            !concealed && active && data.total > 0 && (visualIncluded || visits?.shouldAnimate(visit, signature, periodChanged) != false)
        }
        val fill = remember(visit, signature, visualIncluded) { Animatable(if (animate) 0f else 1f) }
        LaunchedEffect(fill, active) {
            if (active) {
                if (!visualIncluded) visits?.shown(visit, signature)
                if (animate) fill.animateTo(1f, tween(JedaMotion.Chart, easing = JedaMotion.Emphasized))
            }
        }
        val summary: @Composable () -> Unit = {
            Note(period.title)
            if (data.visual > 0 && data.scroll > 0 && plot == Plot.Insights) InterventionDonut(data, fill)
            else Text(data.total.toString(), style = MaterialTheme.typography.headlineMedium)
            Note(if (visualIncluded) "Recorded pauses" else "Mindful pauses")
        }
        if (plot == Plot.Home && LocalDensity.current.fontScale <= 1.2f && LocalConfiguration.current.screenWidthDp >= 380) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(.85f)) { summary() }
                Column(Modifier.weight(1.2f)) { ActivityBarChart(data.buckets, period, plot, visualIncluded, fill) }
            }
        } else { summary(); ActivityBarChart(data.buckets, period, plot, visualIncluded, fill) }
        if (data.total == 0) Note("No pauses recorded in this period.")
        Note(if (partial) "Demo history is incomplete." else "History may be incomplete.")
    }
}

@Composable private fun InterventionDonut(data: ActivityData, fill: Animatable<Float, AnimationVector1D>) {
    val c = MaterialTheme.colorScheme
    val share = data.visual.toFloat() / data.total
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(78.dp).padding(5.dp)) {
                val stroke = Stroke(7.dp.toPx())
                val visual = 360f * share * fill.value
                drawArc(c.primary, -90f + visual, 360f - visual, false, style = stroke)
                drawArc(c.secondary, -90f, visual, false, style = stroke)
            }
            Text(data.total.toString(), style = MaterialTheme.typography.titleLarge)
        }
        Column(Modifier.weight(1f)) {
            Note("${data.scroll} Scroll Guard", tint = c.primary)
            Note("${data.visual} Visual Guard", tint = c.secondary)
        }
    }
}

@Composable private fun ActivityBarChart(buckets: List<ActivityBucket>, period: ActivityPeriod, plot: Plot, visualIncluded: Boolean, fill: Animatable<Float, AnimationVector1D>) {
    val c = MaterialTheme.colorScheme
    var selectedIndex by rememberSaveable(period) { mutableIntStateOf(-1) }
    val font = LocalDensity.current.fontScale
    val allZero = buckets.all { it.count == 0 }
    val chartHeight = maxOf(plotHeight(plot, allZero).dp, (44 * font).dp)
    val pauseLabel = if (visualIncluded) "recorded pauses" else "Mindful pauses"
    val width = LocalConfiguration.current.screenWidthDp
    val sparseAxis = font > 1.25f || (period == ActivityPeriod.Week && width < 360)
    val axisStyle = if (plot == Plot.Home && font <= 1.2f) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall
    val max = (buckets.maxOfOrNull { it.count } ?: 0).coerceAtLeast(2).let { it + it % 2 }
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Column(Modifier.height(chartHeight).clearAndSetSemantics { contentDescription = if (allZero) "Zero $pauseLabel" else "Scale: 0 to $max $pauseLabel" },
            verticalArrangement = Arrangement.SpaceBetween) {
            if (allZero) { Spacer(Modifier.weight(1f)); Text("0", style = axisStyle, color = c.onSurfaceVariant) }
            else for (n in if (sparseAxis) listOf(max, 0) else listOf(max, max / 2, 0)) Text(n.toString(), style = axisStyle, color = c.onSurfaceVariant)
        }
        Box(Modifier.weight(1f)) {
            Canvas(Modifier.fillMaxWidth().height(chartHeight)) {
                val stroke = 1.dp.toPx()
                drawLine(c.outlineVariant, Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), stroke)
                if (!allZero) {
                    drawLine(c.outlineVariant, Offset(0f, 1f), Offset(size.width, 1f), stroke)
                    if (!sparseAxis) drawLine(c.outlineVariant, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), stroke)
                }
            }
            Row(Modifier.fillMaxWidth()) {
                buckets.forEachIndexed { i, bucket ->
                    val ratio = bucket.count.toFloat() / max
                    val selectBar = plot.interactive && !allZero && width >= 420 && font <= 1.25f
                    Column(Modifier.weight(1f).then(if (selectBar) Modifier.selectable(selectedIndex == i, onClick = { selectedIndex = i }, role = Role.Button) else Modifier)
                        .semantics { contentDescription = "${bucket.description}: ${bucket.count} $pauseLabel" },
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(Modifier.width(20.dp).height(chartHeight)) {
                            val h = size.height * ratio * fill.value
                            if (h > 0) drawRoundRect(if (selectedIndex == i) c.primary else c.primary.copy(alpha = .8f),
                                Offset(0f, size.height - h), Size(size.width, h), CornerRadius(4.dp.toPx()))
                        }
                        if (!sparseAxis || i == 0 || i == buckets.lastIndex || i == buckets.size / 2) Text(bucket.label, Modifier.clearAndSetSemantics { }.padding(top = 5.dp), style = axisStyle, maxLines = 1, color = c.onSurfaceVariant)
                    }
                }
            }
        }
    }
    if (plot.interactive && !allZero) {
        val chosen = buckets.getOrNull(selectedIndex)
        var showValues by remember(period) { mutableStateOf(false) }
        if (chosen != null) Note("${chosen.description} · ${chosen.count} $pauseLabel", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
        Link(if (showValues) "Hide period values" else "View period values", { showValues = !showValues })
        Column(Modifier.animateContentSize(tween(JedaMotion.Expand))) {
            if (showValues) buckets.forEachIndexed { index, bucket ->
                TextButton({ selectedIndex = index }, Modifier.fillMaxWidth().heightIn(min = JedaSize.Touch).semantics { this.selected = index == selectedIndex },
                    shape = JedaSize.ControlShape) { Note("${bucket.description}: ${bucket.count} $pauseLabel") }
            }
        }
    }
}

@Composable internal fun InsightsPage(modifier: Modifier, today: Boolean, visualAvailable: Boolean, installed: List<InstalledApp>,
    back: () -> Unit, privacy: () -> Unit, detail: (String) -> Unit) {
    var period by rememberSaveable { mutableStateOf(if (today) ActivityPeriod.Today else ActivityPeriod.Week) }
    var lastPeriod by remember { mutableStateOf(period) }
    val periodChanged = period != lastPeriod
    SideEffect { lastPeriod = period }
    val preview = LocalPreviewActivity.current
    val enabled = preview?.enabled ?: GuardHistory.optIn.collectAsStateWithLifecycle().value
    var reveal by privateReveal(visualAvailable && enabled)
    val entries = preview?.entries ?: GuardHistory.entries.collectAsStateWithLifecycle().value
    val now = preview?.anchor ?: currentInstant()
    val data = remember(entries, now, period, reveal, visualAvailable, enabled) {
        activityData(if (enabled) entries else emptyList(), period, now, ZoneId.systemDefault(), reveal && visualAvailable)
    }
    Page("Insights", modifier, back) {
        SheetSurface(inset = 0) {
            Row(Modifier.fillMaxWidth().selectableGroup()) {
                ActivityPeriod.entries.forEach { p ->
                    val c = MaterialTheme.colorScheme
                    Box(Modifier.weight(1f).padding(4.dp).clip(JedaSize.ControlShape).background(if (period == p) c.primaryContainer else c.surface, RoundedCornerShape(12.dp))
                        .selectable(period == p, role = Role.Tab) { period = p }.heightIn(min = 48.dp).padding(5.dp), contentAlignment = Alignment.Center) {
                        Text(p.title, style = MaterialTheme.typography.labelLarge, color = if (period == p) c.onPrimaryContainer else c.onSurface)
                    }
                }
            }
        }
        val showVisual = enabled && reveal && visualAvailable
        var wasVisible by remember { mutableStateOf(false) }
        val concealed = wasVisible && !showVisual
        SideEffect { wasVisible = showVisual }
        val day = now.atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
        // Never tween from a private total, scale, bar or selection into a hidden one.
        key(showVisual) {
            ActivityCard(enabled, data, period, privacy, Plot.Insights, day, preview?.partial == true, showVisual,
                periodChanged = periodChanged, concealed = concealed)
            if (enabled && data.apps.isNotEmpty()) ContentSection {
                Title("Activity by app")
                val sorted = remember(data.apps) { data.apps.entries.sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { appName(it.key) }) }
                val max = sorted.first().value
                SheetSurface(inset = 0) {
                    sorted.forEach { (id, count) ->
                        AppActivityBar(installed.find { it.id == id }, installed.find { it.id == id }?.label ?: appName(id), count, max, showVisual) { detail(id) }
                        DividerLine()
                    }
                }
            }
        }
        SheetSurface(premium = true) {
            Title("Visual Guard activity", true)
            Note(if (!BuildConfig.DEBUG || !visualAvailable) "Currently unavailable" else if (reveal && enabled) "Included in the charts above until you leave this page." else "Hidden for privacy.")
            if (enabled && visualAvailable) Link(if (reveal) "Hide visual activity" else "Show visual activity", { reveal = !reveal }, premium = true)
        }
    }
}

@Composable private fun AppActivityBar(app: InstalledApp?, name: String, count: Int, max: Int, visualIncluded: Boolean, open: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(JedaSize.ControlShape).clickable(onClick = open).heightIn(min = 56.dp).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AppIcon(app)
        Column(Modifier.weight(1f)) {
            Text(name); Note("$count ${if (visualIncluded) "recorded pauses" else "Mindful pauses"}")
            Box(Modifier.fillMaxWidth().height(4.dp).background(c.outlineVariant, RoundedCornerShape(3.dp))) {
                Box(Modifier.fillMaxWidth(count.toFloat() / max).fillMaxHeight().background(c.primary, RoundedCornerShape(3.dp)))
            }
        }
        Glyph(Mark.Arrow)
    }
}
