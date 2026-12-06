package com.jeda.android.ui.customer

import androidx.compose.foundation.layout.*
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

internal object JedaSize {
    val Page = 18.dp
    val Card = 14.dp
    val Section = 22.dp
    val Related = 10.dp
    val Touch = 48.dp
    val Primary = 52.dp
    val Input = 56.dp
    val Row = 60.dp
    val AppIcon = 38.dp
    val ControlShape = RoundedCornerShape(12.dp)
    val CardShape = RoundedCornerShape(16.dp)
}

@Composable internal fun JedaField(value: String, change: (String) -> Unit, label: String,
    modifier: Modifier = Modifier, error: String? = null, enabled: Boolean = true,
    options: KeyboardOptions = KeyboardOptions.Default, keys: KeyboardActions = KeyboardActions.Default,
    transform: VisualTransformation = VisualTransformation.None, trailing: @Composable (() -> Unit)? = null,
    placeholder: String? = null) {
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().animateContentSize(tween(JedaMotion.Expand)), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, Modifier.clearAndSetSemantics { }, style = MaterialTheme.typography.labelLarge, color = colors.onBackground)
        OutlinedTextField(value, change, modifier.fillMaxWidth().heightIn(min = JedaSize.Input).semantics {
            contentDescription = label
            if (error != null) this.error(error)
        }, singleLine = true, isError = error != null, enabled = enabled, shape = JedaSize.ControlShape,
            placeholder = placeholder?.let { hint -> { Text(hint) } },
            visualTransformation = transform, trailingIcon = trailing, keyboardOptions = options, keyboardActions = keys,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = colors.onSurface, unfocusedTextColor = colors.onSurface,
                disabledTextColor = colors.onSurfaceVariant, errorTextColor = colors.onSurface,
                focusedContainerColor = colors.surface, unfocusedContainerColor = colors.surface,
                disabledContainerColor = colors.surface, errorContainerColor = colors.surface,
                focusedPlaceholderColor = colors.onSurfaceVariant, unfocusedPlaceholderColor = colors.onSurfaceVariant,
                errorPlaceholderColor = colors.onSurfaceVariant, disabledPlaceholderColor = colors.onSurfaceVariant,
                focusedBorderColor = colors.primary, unfocusedBorderColor = colors.outline,
                errorBorderColor = colors.error, cursorColor = colors.primary, errorCursorColor = colors.error))
        if (error != null) Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite }, color = colors.error, style = MaterialTheme.typography.bodySmall)
    }
}

@Composable internal fun JedaDialog(title: String, body: String, confirm: String, dismiss: () -> Unit,
    destructive: Boolean = false, action: () -> Unit) {
    val c = MaterialTheme.colorScheme
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val progress by animateFloatAsState(if (shown) 1f else 0f, tween(JedaMotion.Dialog, easing = JedaMotion.Emphasized), label = "dialog entrance")
    AlertDialog(onDismissRequest = dismiss, title = { Title(title) }, text = { Note(body) },
        modifier = Modifier.graphicsLayer { alpha = progress; scaleX = .96f + .04f * progress; scaleY = scaleX },
        containerColor = c.surface, shape = JedaSize.CardShape,
        confirmButton = { TextButton(action, Modifier.heightIn(min = JedaSize.Touch), shape = JedaSize.ControlShape,
            colors = ButtonDefaults.textButtonColors(contentColor = if (destructive) c.error else c.primary)) { Text(confirm) } },
        dismissButton = { TextButton(dismiss, Modifier.heightIn(min = JedaSize.Touch), shape = JedaSize.ControlShape,
            colors = ButtonDefaults.textButtonColors(contentColor = c.onSurfaceVariant)) { Text("Cancel") } })
}

@Composable internal fun <T> JedaPicker(label: String, value: T, options: List<T>, title: (T) -> String, change: (T) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableStateOf(0) }
    val density = LocalDensity.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Box(Modifier.fillMaxWidth().onSizeChanged { width = it.width }) {
            OutlinedButton({ open = true }, Modifier.fillMaxWidth().heightIn(min = JedaSize.Touch), shape = JedaSize.ControlShape) {
                Text(title(value), Modifier.weight(1f)); Glyph(Mark.Arrow)
            }
            DropdownMenu(open && LocalPageActive.current, { open = false }, modifier = Modifier.width(with(density) { width.toDp() })) {
                options.forEach { option -> DropdownMenuItem(text = { Text(title(option)) }, onClick = { open = false; change(option) }) }
            }
        }
    }
}
