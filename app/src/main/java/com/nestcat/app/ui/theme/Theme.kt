package com.nestcat.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = MintDeep,
    onPrimary = Color.White,
    primaryContainer = MintGreen,
    onPrimaryContainer = Color(0xFF274434),
    secondary = PeachDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBE3C4),
    onSecondaryContainer = Color(0xFF6B4A21),
    tertiary = Color(0xFF7FA8C9),
    onTertiary = Color.White,
    background = Cream,
    onBackground = InkBrown,
    surface = CardCream,
    onSurface = InkBrown,
    surfaceVariant = Color(0xFFEFE7D5),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFD8C9AC),
    outlineVariant = LineSand,
    error = Color(0xFFB95D4E),
    onError = Color.White,
    errorContainer = Color(0xFFF6D2CB),
    onErrorContainer = Color(0xFF6E2F25)
)

@Composable
fun NestcatTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = NestcatTypography,
        content = content
    )
}
