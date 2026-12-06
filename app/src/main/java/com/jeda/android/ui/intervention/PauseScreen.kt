package com.jeda.android.ui.intervention

import android.os.SystemClock
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jeda.android.monitoring.PauseRender
import com.jeda.android.monitoring.intervention.PauseKind
import com.jeda.android.ui.customer.Glyph
import com.jeda.android.ui.customer.Mark

@Composable
internal fun PauseScreen(state: PauseRender, leave: () -> Unit, stop: () -> Unit, preview: Boolean = false, qaLabel: String? = null) {
    val extended = state.pause.kind == PauseKind.EXTENDED
    val accent = Color(if (extended) 0xFFBA9EFF else 0xFF34D399)
    val muted = Color(0xFFB1BED0)
    val bg = Color(if (extended) 0xFF131320 else 0xFF0F1419)

    var fill by remember(state.pause) { mutableFloatStateOf(fraction(state)) }
    val motionScale = if (android.animation.ValueAnimator.areAnimatorsEnabled()) 1f else 0f
    LaunchedEffect(state.pause, motionScale) {
        if (motionScale > 0f) {
            while (fill > 0f) withFrameNanos { fill = fraction(state) }
        }
    }
    val drawFill = if (motionScale > 0f) fill else fraction(state)
    Surface(Modifier.fillMaxSize(), color = bg, contentColor = Color(0xFFF1F5F9)) {
        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (qaLabel != null) Text("INTERNAL QA · $qaLabel", color = muted, style = MaterialTheme.typography.labelSmall)
                if (preview) Text("TEST PREVIEW · NO APPS BLOCKED", color = muted, style = MaterialTheme.typography.labelSmall)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Glyph(if (extended) Mark.Shield else Mark.Leaf, accent)
                    Text(if (extended) "Visual Guard" else "Scroll Guard", color = accent)
                }
                Box(contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(145.dp)) {
                        drawCircle(accent.copy(alpha = .065f))
                        val pad = 14.dp.toPx()
                        val bounds = androidx.compose.ui.geometry.Size(size.width - 2 * pad, size.height - 2 * pad)
                        val offset = androidx.compose.ui.geometry.Offset(pad, pad)
                        val stroke = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                        drawArc(accent.copy(alpha = .24f), -90f, 360f, false, offset, bounds, style = stroke)
                        drawArc(accent, -90f, drawFill * 360f, false, offset, bounds, style = stroke)
                    }
                    val t = state.remaining
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(if (t >= 60) "${t / 60}:${(t % 60).toString().padStart(2, '0')}" else "$t s",
                            fontSize = 25.sp, textAlign = TextAlign.Center, style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                            modifier = Modifier.clearAndSetSemantics { })
                        Text("REMAINING", color = muted, style = MaterialTheme.typography.labelSmall, letterSpacing = 0.2.sp)
                    }
                }
                Text(if (extended) "Time to reset." else "A little pause.", Modifier.semantics { heading() },
                    style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(if (extended) "This app is temporarily paused. Other apps are still available."
                    else "You’ve been scrolling for a while. Take a moment to reset your attention.", color = muted, textAlign = TextAlign.Center)
                if (extended) Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp), color = Color(0xFF242039)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("Mindful reflection", color = muted)
                        Text("What would you rather focus on right now?", color = Color(0xFFF1F5F9), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
                Button(onClick = leave, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = bg)) {
                    Text(if (preview) "Exit preview" else if (extended) "Return to Android home" else "Leave this app", fontWeight = FontWeight.Bold)
                }
                if (!preview) TextButton(onClick = stop, modifier = Modifier.heightIn(min = 48.dp)) { Text("Stop all protection", color = muted) }
            }
        }
    }
}

private fun fraction(state: PauseRender): Float = ((state.pause.deadline - SystemClock.elapsedRealtime()) /
    (state.pause.seconds * 1000f)).coerceIn(0f, 1f)
