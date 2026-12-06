package com.jeda.android.ui.customer

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Material's host keeps timeout, live-region semantics and single-message replacement.
internal enum class FeedbackTone { Success, Neutral, Error }
internal data class JedaFeedback(val text: String, val tone: FeedbackTone, val action: String?) : SnackbarVisuals {
    override val message = text
    override val actionLabel = action
    override val withDismissAction = false
    override val duration = if (action == null) SnackbarDuration.Short else SnackbarDuration.Long
}

@Composable internal fun JedaSnackbarHost(state: SnackbarHostState) {
    SnackbarHost(state, Modifier.imePadding()) { data ->
        val tone = (data.visuals as? JedaFeedback)?.tone ?: FeedbackTone.Neutral
        val accent = when (tone) { FeedbackTone.Success -> Color(0xFF6EE7B7); FeedbackTone.Error -> Color(0xFFFDA4AF); else -> Color(0xFFCBD5E1) }
        Snackbar(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), shape = RoundedCornerShape(18.dp),
            containerColor = when(tone) { FeedbackTone.Success -> Color(0xFF23372F); FeedbackTone.Error -> Color(0xFF38292F); else -> Color(0xFF26313B) },
            contentColor = Color(0xFFF1F5F9), actionContentColor = accent,
            action = data.visuals.actionLabel?.let { label ->
                { TextButton(onClick = data::performAction, modifier = Modifier.heightIn(min = 48.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = accent)) { Text(label) } }
            }, actionOnNewLine = androidx.compose.ui.platform.LocalDensity.current.fontScale >= 1.4f) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Glyph(when (tone) { FeedbackTone.Success -> Mark.Check; FeedbackTone.Error -> Mark.Warning; else -> Mark.Info }, accent)
                Text(data.visuals.message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
