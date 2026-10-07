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
    primary = Color(0xFF176B47),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD5F3DF),
    onPrimaryContainer = Color(0xFF103D29),

    secondary = Color(0xFF52634F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCE8D5),
    onSecondaryContainer = Color(0xFF253423),

    tertiary = Color(0xFF775A24),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE5AD),
    onTertiaryContainer = Color(0xFF493300),

    background = Color(0xFFF5F8F3),
    onBackground = Color(0xFF1B211C),

    surface = Color(0xFFFCFDF9),
    onSurface = Color(0xFF1B211C),
    surfaceVariant = Color(0xFFE2EAE0),
    onSurfaceVariant = Color(0xFF435044),

    outline = Color(0xFF738071),

    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF91D5AD),
    onPrimary = Color(0xFF003921),
    primaryContainer = Color(0xFF105235),
    onPrimaryContainer = Color(0xFFD5F3DF),

    secondary = Color(0xFFBFCDB8),
    onSecondary = Color(0xFF293626),
    secondaryContainer = Color(0xFF3F4D3B),
    onSecondaryContainer = Color(0xFFDCE8D5),

    tertiary = Color(0xFFE7C17A),
    onTertiary = Color(0xFF402D00),
    tertiaryContainer = Color(0xFF5C4310),
    onTertiaryContainer = Color(0xFFFFE5AD),

    background = Color(0xFF111813),
    onBackground = Color(0xFFE1E8DE),

    surface = Color(0xFF171F19),
    onSurface = Color(0xFFE1E8DE),
    surfaceVariant = Color(0xFF354137),
    onSurfaceVariant = Color(0xFFC3CEC0),

    outline = Color(0xFF8D9A89),

    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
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