package com.jeda.android.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF052E22),
    primaryContainer = Color(0xFF193D34),
    onPrimaryContainer = Color.White,
    secondary = Color(0xFFC4B5FD),
    onSecondary = Color(0xFF17112D),
    secondaryContainer = Color(0xFF242039),
    onSecondaryContainer = Color(0xFFF1EAFF),
    background = Color(0xFF0F1419),
    onBackground = Slate50,
    surface = Color(0xFF19232D),
    onSurface = Slate50,
    surfaceVariant = Color(0xFF202C38),
    outline = Color(0xFF6F8297),
    outlineVariant = Color(0xFF2B3745),
    onSurfaceVariant = Color(0xFF94A3B8),
    error = Color(0xFFFDA4AF),
    onError = Color(0xFF4C0519)
)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldDark,
    onPrimary = Color.White,
    secondary = Color(0xFF6244AD),
    secondaryContainer = Color(0xFFECE4FF),
    onSecondaryContainer = Color(0xFF26194A),
    outlineVariant = Color(0xFFDCE3EC),
    onSecondary = Color.White,
    background = Slate50,
    onBackground = Slate950,
    surface = Color.White,
    onSurface = Slate950,
    surfaceVariant = Slate200,
    onSurfaceVariant = Slate600,
    error = Color(0xFFB91C3D),
    onError = Color.White
)

@Composable
fun JEDATheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
