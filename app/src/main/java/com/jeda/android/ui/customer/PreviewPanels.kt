package com.jeda.android.ui.customer

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jeda.android.BuildConfig
import com.jeda.android.monitoring.PauseRender
import com.jeda.android.monitoring.intervention.AppPauseCoordinator
import com.jeda.android.monitoring.intervention.PauseKind
import com.jeda.android.ui.intervention.PauseScreen
import com.jeda.android.ui.navigation.Screen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class VisualGuardSheetAction(val label: String, val destination: Screen) {
    Explore("Explore Shield+", Screen.Membership),
    ConfigurePreview("Configure Visual Guard", Screen.Visual)
}

internal fun visualGuardSheetAction(activePreviewMembership: Boolean) =
    if (activePreviewMembership) VisualGuardSheetAction.ConfigurePreview else VisualGuardSheetAction.Explore

@OptIn(ExperimentalMaterial3Api::class)
@Composable internal fun VisualDetailsSheet(dismiss: () -> Unit, action: VisualGuardSheetAction, open: () -> Unit) {
    val c = MaterialTheme.colorScheme
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    fun close(next: () -> Unit) {
        if (closing) return
        closing = true
        scope.launch { sheet.hide(); next() }
    }
    ModalBottomSheet(onDismissRequest = { if (!closing) dismiss() }, sheetState = sheet,
        modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        containerColor = c.secondaryContainer, contentColor = c.onSecondaryContainer) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            MarkBadge(Mark.Eye, c.secondary)
            Text("Protect your personal boundaries.", style = MaterialTheme.typography.headlineSmall)
            Note("Visual Guard is designed to notice potentially adult images in selected apps and browsers.")
            if (action == VisualGuardSheetAction.ConfigurePreview) {
                Note("Shield+ preview is active. Preferences here do not start monitoring or authorize screen sharing.")
            } else Note("Screen sharing is optional. This feature is in testing and unavailable in the customer build.")
            Action(action.label, { close(open) }, primary = true, premium = true, enabled = !closing)
            Action("Maybe later", { close(dismiss) }, enabled = !closing)
        }
    }
}

@Composable internal fun QaPausePreview(modifier: Modifier, extended: Boolean, close: () -> Unit) {
    if (!BuildConfig.DEBUG) return
    val kind = if (extended) PauseKind.EXTENDED else PauseKind.MINDFUL
    val pause = remember(kind) {
        val seconds = if (extended) 60 else 8
        AppPauseCoordinator.Pause(kind, "local-ui-preview", SystemClock.elapsedRealtime() + 1000L * seconds, seconds)
    }
    var remaining by remember(pause) { mutableIntStateOf(pause.seconds) }
    LaunchedEffect(pause) {
        while (remaining > 0) {
            remaining = pause.remaining(SystemClock.elapsedRealtime())
            if (remaining > 0) delay(100)
        }
    }
    if (remaining > 0) Box(modifier) {
        PauseScreen(PauseRender(pause, remaining), close, close, preview = true)
    } else Page("Pause preview", modifier, close) {
        EmptyActivity(Mark.Shield, "Preview complete", "No protection, capture, or activity data changed.")
        Action("Close preview", close, primary = true)
    }
}
