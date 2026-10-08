package com.example.monitoreosilo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF245CA6),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE8F1FC),
    onPrimaryContainer = Color(0xFF16365E),

    secondary = Color(0xFF52657B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7EDF5),
    onSecondaryContainer = Color(0xFF25374B),

    tertiary = Color(0xFF795900),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE8B3),
    onTertiaryContainer = Color(0xFF493400),

    background = Color(0xFFF6F8FC),
    onBackground = Color(0xFF182B43),

    surface = Color.White,
    onSurface = Color(0xFF182B43),
    surfaceVariant = Color(0xFFEDF1F7),
    onSurfaceVariant = Color(0xFF58677B),

    outline = Color(0xFF778599),
    outlineVariant = Color(0xFFDCE3EC),

    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFE8E5),
    onErrorContainer = Color(0xFF6B1414)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C8FF),
    onPrimary = Color(0xFF07305F),
    primaryContainer = Color(0xFF203F67),
    onPrimaryContainer = Color(0xFFD9E7FF),

    secondary = Color(0xFFB9C8DC),
    onSecondary = Color(0xFF233347),
    secondaryContainer = Color(0xFF35475D),
    onSecondaryContainer = Color(0xFFDCE7F5),

    tertiary = Color(0xFFEBC46A),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5D4500),
    onTertiaryContainer = Color(0xFFFFE8B3),

    background = Color(0xFF101722),
    onBackground = Color(0xFFE0E8F5),

    surface = Color(0xFF171F2C),
    onSurface = Color(0xFFE0E8F5),
    surfaceVariant = Color(0xFF303D50),
    onSurfaceVariant = Color(0xFFBDC9DA),

    outline = Color(0xFF8997AB),
    outlineVariant = Color(0xFF3F4C60),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun MonitoreoSiloTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) {
            DarkColorScheme
        } else {
            LightColorScheme
        },
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}