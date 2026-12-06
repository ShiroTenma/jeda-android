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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.animation.animateColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.foundation.shape.CircleShape
import com.jeda.android.ui.navigation.Screen

private fun <T> tabMotion(): TweenSpec<T> = tween(JedaMotion.Tab, easing = JedaMotion.Emphasized)

internal enum class RootPage { Customer, SignIn, Register, Preview }
internal data class PageMotion(val duration: Int, val travel: Int, val back: Boolean = false)

internal fun rootMotion(from: RootPage, to: RootPage) =
    if (from == RootPage.Preview || to == RootPage.Preview) PageMotion(JedaMotion.Mode, 24, to != RootPage.Preview)
    else PageMotion(JedaMotion.Auth, 44, to.ordinal < from.ordinal)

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
    motion: (T, T) -> PageMotion, content: @Composable (T) -> Unit) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    val ancestorActive = LocalPageActive.current
    val background = MaterialTheme.colorScheme.background
    navigation.AnimatedContent(modifier.fillMaxSize().clipToBounds(), transitionSpec = {
        val move = motion(initialState, targetState)
        val sign = if (rtl == move.back) 1 else -1
        val dx = with(density) { move.travel.dp.roundToPx() } * sign
        // The retained opaque page fills the strip uncovered by the new page.
        (slideInHorizontally(tween(move.duration, easing = JedaMotion.Emphasized)) { dx } togetherWith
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
                })) { content(destination) }
        }
    }
}

@Composable internal fun JedaTabs(screen: Screen, navigation: Transition<Screen>, go: (Screen) -> Unit) {
    val c = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val indicator by navigation.animateFloat(transitionSpec = { tabMotion() }, label = "selected tab") {
        Screen.tabs.indexOf(it).coerceAtLeast(0).toFloat()
    }
    Surface(color = c.surface) {
        BoxWithConstraints(Modifier.fillMaxWidth().navigationBarsPadding().selectableGroup()) {
            val step = maxWidth / Screen.tabs.size
            val pill = minOf(56.dp, step)
            Box(Modifier.absoluteOffset {
                val i = if (rtl) Screen.tabs.lastIndex - indicator else indicator
                androidx.compose.ui.unit.IntOffset((step * i + (step - pill) / 2).roundToPx(), 8.dp.roundToPx())
            }.size(pill, 30.dp).background(c.primaryContainer, RoundedCornerShape(50)))
            Row(Modifier.fillMaxWidth()) {
                Screen.tabs.forEach { tab ->
                    val tint by navigation.animateColor(transitionSpec = { tabMotion() }, label = "tab tint ${tab.name}") {
                        if (it == tab) c.primary else c.onSurfaceVariant
                    }
                    Column(Modifier.weight(1f).clip(CircleShape).selectable(screen == tab, role = Role.Tab) { go(tab) }
                        .heightIn(min = 58.dp).padding(top = 12.dp, bottom = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Glyph(when (tab) { Screen.Home -> Mark.Home; Screen.Apps -> Mark.Apps; else -> Mark.Person }, tint)
                        Text(tab.title, color = tint, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
