package com.jeda.android.ui.customer

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.Canvas
import com.jeda.android.ui.navigation.Screen

private fun <T> tabMotion(): TweenSpec<T> = tween(JedaMotion.Tab, easing = JedaMotion.Emphasized)

internal enum class RootPage { Customer, SignIn, Register, Preview }
internal data class PageMotion(val duration: Int, val travel: Int, val back: Boolean = false)

internal fun keepRootContent(from: RootPage, to: RootPage) =
    (from == RootPage.Preview) == (to == RootPage.Preview)

internal fun rootMotion(from: RootPage, to: RootPage) =
    if (!keepRootContent(from, to)) PageMotion(JedaMotion.Mode, 76, to != RootPage.Preview)
    else PageMotion(JedaMotion.Auth, 44, to.ordinal < from.ordinal)

internal fun tabDisplacement(screen: Screen, cursor: Float): Float =
    (Screen.tabs.indexOf(screen) - cursor).coerceIn(-2f, 2f) * 28f

@Composable internal fun rememberTabCursor(screen: Screen): State<Float> {
    var index by remember { mutableIntStateOf(Screen.tabs.indexOf(screen).coerceAtLeast(0)) }
    val tab = Screen.tabs.indexOf(screen)
    SideEffect { if (tab >= 0) index = tab }
    return animateFloatAsState(if (tab >= 0) tab.toFloat() else index.toFloat(), tabMotion(), label = "tab cursor")
}

@Composable internal fun TabTravel(screen: Screen, cursor: State<Float>, active: Boolean, content: @Composable () -> Unit) {
    val c = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(Modifier.fillMaxSize().background(c.background)) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            translationX = if (active) tabDisplacement(screen, cursor.value).dp.toPx() * if (rtl) -1 else 1 else 0f
        }.background(c.background)) { content() }
    }
}

internal fun customerMotion(from: Screen, to: Screen, back: Boolean): PageMotion {
    val a = Screen.tabs.indexOf(from)
    val b = Screen.tabs.indexOf(to)
    return when {
        a >= 0 && b >= 0 -> PageMotion(JedaMotion.Tab, 28 * kotlin.math.abs(b - a), b < a)
        from in authScreens || to in authScreens -> PageMotion(JedaMotion.Auth, 44, back)
        else -> PageMotion(JedaMotion.Navigation, 56, back)
    }
}

private val authScreens = setOf(Screen.PreviewSignIn, Screen.PreviewRegister)
internal val LocalPageActive = compositionLocalOf { true }

@Composable internal fun <T> JedaPageMotion(navigation: Transition<T>, modifier: Modifier = Modifier,
    motion: (T, T) -> PageMotion, identity: (T) -> Any? = { it },
    keepOutgoing: (T, T) -> Boolean = { _, _ -> true }, content: @Composable (T) -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val ancestorActive = LocalPageActive.current
    val background = MaterialTheme.colorScheme.background
    navigation.AnimatedContent(modifier.fillMaxSize().clipToBounds(), contentKey = identity, transitionSpec = {
        val move = motion(initialState, targetState)
        val sign = if (rtl == move.back) 1 else -1
        val dx = with(density) { move.travel.dp.roundToPx() } * sign
        // The retained opaque page fills the strip uncovered by the new page.
        val easing = if (move.duration == JedaMotion.Mode) FastOutSlowInEasing else JedaMotion.Emphasized
        (slideInHorizontally(tween(move.duration, easing = easing)) { dx } togetherWith
            ExitTransition.KeepUntilTransitionsFinished).apply { targetContentZIndex = 1f }.using(null)
    }) { destination ->
        val active = ancestorActive && destination == navigation.targetState
        CompositionLocalProvider(LocalPageActive provides active) {
            Box(Modifier.fillMaxSize().background(background).then(if (active) Modifier else Modifier
                .clearAndSetSemantics { invisibleToUser() }
                .pointerInput(Unit) {
                    awaitPointerEventScope {
                        while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
                    }
                })) {
                if (active || keepOutgoing(destination, navigation.targetState)) content(destination)
                else Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
            }
        }
    }
}

@Composable internal fun JedaTabs(screen: Screen, cursor: State<Float>, go: (Screen) -> Unit) {
    val c = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Surface(color = c.surface) {
        BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup()) {
            val step = maxWidth / Screen.tabs.size
            val pill = minOf(56.dp, step)
            Box(Modifier.absoluteOffset {
                val i = if (rtl) Screen.tabs.lastIndex - cursor.value else cursor.value
                androidx.compose.ui.unit.IntOffset((step * i + (step - pill) / 2).roundToPx(), 8.dp.roundToPx())
            }.size(pill, 30.dp).background(c.primaryContainer, RoundedCornerShape(50)))
            Row(Modifier.fillMaxWidth()) {
                Screen.tabs.forEach { tab ->
                    val selected = screen == tab
                    val tint = if (selected) c.primary else c.onSurfaceVariant
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val emphasis = animateFloatAsState(if (pressed) .18f else 0f, tween(110), label = "tab press")
                    Column(Modifier.weight(1f).selectable(selected, interactionSource = interaction, indication = null, role = Role.Tab) { go(tab) }
                        .heightIn(min = 58.dp).padding(top = 8.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Box(Modifier.size(pill, 30.dp), contentAlignment = Alignment.Center) {
                            Canvas(Modifier.matchParentSize()) {
                                val opacity = emphasis.value
                                if (opacity > 0f) drawRoundRect(tint, alpha = opacity,
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2))
                            }
                            Glyph(when (tab) { Screen.Home -> Mark.Home; Screen.Apps -> Mark.Apps; else -> Mark.Person }, tint)
                        }
                        Text(tab.title, color = tint, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
