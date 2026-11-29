package com.example.arbeitszeiterfassung.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Die ursprüngliche App hatte ein festes, helles Design. Daher kein Dark Mode und keine Systemfarben.
private val Farbschema = lightColorScheme(
    primary = AppFarben.Akzent,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE1F9),
    onPrimaryContainer = Color(0xFF1B2550),
    secondary = Color(0xFF8A6A2E),
    onSecondary = Color.White,
    secondaryContainer = AppFarben.KopfTitel,
    onSecondaryContainer = AppFarben.Text,
    background = AppFarben.Werktag,
    onBackground = AppFarben.Text,
    surface = Color(0xFFF7F7F9),
    onSurface = AppFarben.Text,
    surfaceVariant = Color(0xFFE3E3E8),
    onSurfaceVariant = AppFarben.GrauDunkel,
    surfaceContainerHigh = AppFarben.Dialog,
    surfaceContainerHighest = Color(0xFFE6E6EC),
    error = AppFarben.Negativ,
)

@Composable
fun ArbeitszeiterfassungTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = Farbschema,
        typography = Typography,
        content = content,
    )
}
