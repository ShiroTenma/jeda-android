package com.jeda.android.ui.customer

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.sp

internal object JedaMotion {
    const val Tab = 280
    const val Navigation = 300
    const val Auth = 260
    const val Mode = 240
    const val Step = 260
    const val Expand = 200
    const val Dialog = 240
    const val Chart = 480
    val Emphasized = CubicBezierEasing(.2f, 0f, 0f, 1f)
    const val Protection = 400
    const val Switch = 180
}

internal enum class Mark { Shield, ShieldPlus, Leaf, Eye, Lock, Phone, Person, Apps, Home, Gear, Sliders, Help, Info, Clock, Chart, Check, Arrow, Back, Expand, Account, Pause, Warning }

@Composable internal fun Glyph(mark: Mark, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant, modifier: Modifier = Modifier.size(20.dp)) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier) {
        val unit = size.minDimension / 24f
        scale(if (rtl && mark in setOf(Mark.Arrow, Mark.Back)) -unit else unit, unit, center) {
            val origin = center - Offset(12f, 12f)
            fun at(x: Int, y: Int) = origin + Offset(x.toFloat(), y.toFloat())
            fun line(vararg points: Int) {
                val path = Path().apply {
                    val start = at(points[0], points[1]); moveTo(start.x, start.y)
                    for (i in 2 until points.size step 2) { val p = at(points[i], points[i + 1]); lineTo(p.x, p.y) }
                }
                drawPath(path, tint, style = Stroke(1.7f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            fun circle(x: Int, y: Int, r: Float) = drawCircle(tint, r, at(x, y), style = Stroke(1.65f))
            fun box(x: Int, y: Int, w: Int, h: Int, r: Float) = drawRoundRect(tint, at(x,y), Size(w.toFloat(), h.toFloat()), CornerRadius(r), style = Stroke(1.6f))
            when (mark) {
                Mark.Shield, Mark.ShieldPlus -> {
                    line(12,2, 20,6, 19,14, 16,18, 12,21, 8,18, 5,14, 4,6, 12,2)
                    if (mark == Mark.Shield) line(8,12, 11,15, 16,9)
                    else { line(8,12,16,12); line(12,8,12,16) }
                }
                Mark.Leaf -> { line(5,18,4,12,7,7,13,4,20,4,19,11,16,16,11,19,5,18); line(4,21,14,10) }
                Mark.Eye -> { line(2,12,7,7,12,6,17,7,22,12,17,17,12,18,7,17,2,12); circle(12,12,2.7f) }
                Mark.Lock -> { box(5,10,14,11,2f); line(8,10,8,6,10,3,14,3,16,6,16,10); line(12,14,12,17) }
                Mark.Phone -> { box(6,2,12,20,2f); line(10,18,14,18) }
                Mark.Person -> { circle(12,8,3.3f); line(5,20,5,17,8,14,16,14,19,17,19,20) }
                Mark.Apps -> { box(3,3,7,7,1.2f); box(14,3,7,7,1.2f); box(3,14,7,7,1.2f); box(14,14,7,7,1.2f) }
                Mark.Home -> { line(3,11,12,3,21,11); line(5,10,5,21,10,21,10,15,14,15,14,21,19,21,19,10) }
                Mark.Gear -> { line(12,2,15,5,19,6,19,10,22,12,19,15,18,19,14,19,12,22,9,19,5,18,5,14,2,12,5,9,6,5,10,5,12,2); circle(12,12,3f) }
                Mark.Sliders -> { line(3,6,8,6); line(12,6,21,6); box(8,4,4,4,1f); line(3,17,14,17); line(18,17,21,17); box(14,15,4,4,1f) }
                Mark.Help -> { circle(12,12,9f); line(9,9,10,7,14,7,15,9,12,12,12,13); line(12,16,12,17) }
                Mark.Info -> { circle(12,12,9f); line(12,7,12,8); line(12,11,12,17) }
                Mark.Clock -> { circle(12,12,9f); line(12,6,12,12,16,14) }
                Mark.Chart -> { line(4,5,4,20,21,20); line(8,16,8,12); line(13,16,13,8); line(18,16,18,5) }
                Mark.Check -> line(4,12,10,18,20,6)
                Mark.Arrow -> line(9,6,15,12,9,18)
                Mark.Back -> { line(11,5,4,12,11,19); line(4,12,21,12) }
                Mark.Expand -> line(6,9,12,15,18,9)
                Mark.Account -> { box(3,4,18,16,2f); circle(9,10,2f); line(6,16,9,14,12,16); line(15,10,18,10); line(15,14,18,14) }
                Mark.Pause -> { line(9,5,9,19); line(15,5,15,19) }
                Mark.Warning -> { line(12,3,22,20,2,20,12,3); line(12,9,12,13); line(12,16,12,17) }
            }
        }
    }
}

@Composable internal fun ShieldArt(mark: Mark, tone: Color, size: androidx.compose.ui.unit.Dp = 106.dp) {
    val color by animateColorAsState(tone, tween(JedaMotion.Protection), label = "protection color")
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(color.copy(alpha = .045f))
            drawCircle(color.copy(alpha = .065f), radius = this.size.minDimension * .40f)
            drawCircle(color.copy(alpha = .12f), radius = this.size.minDimension * .29f)
        }
        Glyph(mark, color, Modifier.size(size * .41f))
    }
}

@Composable internal fun Page(title: String, modifier: Modifier = Modifier, back: (() -> Unit)? = null,
    settings: (() -> Unit)? = null, compact: Boolean = false,
    trailing: @Composable (() -> Unit)? = null, footer: @Composable (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxSize().padding(horizontal = JedaSize.Page)) {
        Row(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 12.dp).heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically) {
            if (back != null) IconButton(onClick = back, modifier = Modifier.semantics { contentDescription = "Back" }) { Glyph(Mark.Back) }
            Text(title, Modifier.weight(1f).semantics { heading() }, style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onBackground)
            if (settings != null) IconButton(onClick = settings, modifier = Modifier.semantics { contentDescription = "Settings" }) { Glyph(Mark.Gear) }
            trailing?.invoke()
        }
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 12.dp else JedaSize.Section), content = content)
        footer?.invoke()
    }
}

@Composable internal fun SheetSurface(modifier: Modifier = Modifier, premium: Boolean = false, inset: Int = 14,
    verticalInset: Int = inset, content: @Composable ColumnScope.() -> Unit) {
    val c = MaterialTheme.colorScheme
    Surface(modifier.fillMaxWidth(), JedaSize.CardShape,
        color = if (premium) c.secondaryContainer else c.surface,
        border = BorderStroke(1.dp, if (premium) c.secondary.copy(alpha = .20f) else c.outlineVariant)) {
        Column(Modifier.padding(horizontal = inset.dp, vertical = verticalInset.dp), verticalArrangement = Arrangement.spacedBy(if (inset == 0) 0.dp else 8.dp), content = content)
    }
}

@Composable internal fun Panel(content: @Composable ColumnScope.() -> Unit) = SheetSurface(content = content)

@Composable internal fun Title(text: String, visual: Boolean = false) = Text(text, Modifier.semantics { heading() },
    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
    color = if (visual) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)

@Composable internal fun Note(text: String, modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign: TextAlign = TextAlign.Unspecified) =
    Text(text, modifier, color = tint, style = MaterialTheme.typography.bodyMedium, textAlign = textAlign)

@Composable internal fun ContentSection(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 2.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
}

@Composable internal fun Caption(text: String) = Text(text, Modifier.semantics { heading() },
    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelMedium, letterSpacing = 0.2.sp, fontWeight = FontWeight.Medium)

@Composable internal fun Action(text: String, action: () -> Unit, primary: Boolean = false, enabled: Boolean = true, premium: Boolean = false, attention: Boolean = false, neutral: Boolean = false, busy: Boolean = false) {
    val shape = JedaSize.ControlShape
    val m = Modifier.fillMaxWidth().heightIn(min = if (primary) JedaSize.Primary else JedaSize.Touch)
    val c = MaterialTheme.colorScheme
    if (primary) Button(action, m, enabled = enabled && !busy, shape = shape,
        colors = when {
            busy || !enabled -> ButtonDefaults.buttonColors(disabledContainerColor = c.surfaceVariant, disabledContentColor = c.onSurfaceVariant)
            attention -> ButtonDefaults.buttonColors(containerColor = attentionColor(),
                contentColor = if (c.background.red < .3f) Color(0xFF2B1A00) else Color.White)
            premium -> ButtonDefaults.buttonColors(containerColor = c.secondary, contentColor = c.onSecondary)
            else -> ButtonDefaults.buttonColors()
        }) {
        if (busy) { CircularProgressIndicator(Modifier.size(16.dp), color = c.onSurfaceVariant, strokeWidth = 2.dp); Spacer(Modifier.width(8.dp)) }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    } else if (neutral) OutlinedButton(action, m, enabled = enabled, shape = shape, colors = ButtonDefaults.outlinedButtonColors(contentColor = c.onSurface)) { Text(text) }
    else TextButton(action, m, enabled = enabled, shape = shape) { Text(text, fontWeight = FontWeight.SemiBold) }
}

@Composable internal fun attentionColor() =
    if (MaterialTheme.colorScheme.background.red < .3f) Color(0xFFF6C668) else Color(0xFF895800)

@Composable internal fun Link(text: String, click: () -> Unit, premium: Boolean = false) {
    val tint = if (premium) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    TextButton(onClick = click, modifier = Modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.textButtonColors(contentColor = tint),
        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)) {
        Text(text, Modifier.weight(1f, fill = false), style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(2.dp))
        Glyph(Mark.Arrow, tint, Modifier.size(16.dp))
    }
}

@Composable internal fun PrefRow(icon: Mark, title: String, summary: String? = null, click: () -> Unit,
    premium: Boolean = false) {
    val c = MaterialTheme.colorScheme
    val iconTint = if (premium) c.secondary else c.onSurfaceVariant
    Surface(onClick = click, color = Color.Transparent, shape = JedaSize.ControlShape, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = JedaSize.Row).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Glyph(icon, iconTint)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                if (summary != null) Note(summary)
            }
            Glyph(Mark.Arrow, iconTint, Modifier.size(17.dp))
        }
    }
}

@Composable internal fun DividerLine(inset: Int = 16) =
    HorizontalDivider(Modifier.padding(horizontal = inset.dp), color = MaterialTheme.colorScheme.outlineVariant)

@Composable internal fun PreferenceGroup(label: String, content: @Composable ColumnScope.() -> Unit) {
    ContentSection {
        Caption(label)
        SheetSurface(inset = 0, content = content)
    }
}

@Composable internal fun GuardSwitch(checked: Boolean, description: String, onChange: (Boolean) -> Unit,
    premium: Boolean = false, enabled: Boolean = true) {
    val c = MaterialTheme.colorScheme
    val on = if (premium) c.secondary else c.primary
    val position by animateFloatAsState(if (checked) 1f else 0f, tween(JedaMotion.Switch), label = "switch position")
    val track by animateColorAsState(if (checked) on else c.surfaceVariant, tween(JedaMotion.Switch), label = "switch color")
    Box(Modifier.size(52.dp, 48.dp).clip(CircleShape).toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
        .semantics { contentDescription = description }, contentAlignment = Alignment.Center) {
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        val thumb = if (premium) c.onSecondary else c.onPrimary
        Canvas(Modifier.size(40.dp, 23.dp)) {
            val rad = size.height / 2f
            drawRoundRect(track.copy(alpha = if (enabled) 1f else .45f), cornerRadius = CornerRadius(rad))
            if (!checked) drawRoundRect(c.outline, cornerRadius = CornerRadius(rad), style = Stroke(1.dp.toPx()))
            val progress = if (rtl) 1f - position else position
            val x = rad + (size.width - size.height) * progress
            drawCircle(if (checked) thumb else c.onSurfaceVariant, radius = 7.dp.toPx(), center = Offset(x, rad))
        }
    }
}

@Composable internal fun Toggle(text: String, checked: Boolean, description: String = text, premium: Boolean = false, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = 15.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        GuardSwitch(checked, description, onChange, premium = premium)
    }
}

@Composable internal fun MarkBadge(mark: Mark, tint: Color, modifier: Modifier = Modifier.size(36.dp)) {
    Box(modifier.background(tint.copy(alpha = .14f), CircleShape), contentAlignment = Alignment.Center) { Glyph(mark, tint) }
}
