package app.recit.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Thème sombre par défaut : fond presque noir, accent ambre. */
private val RecitDark = darkColorScheme(
    primary = Color(0xFFF2A65A),
    onPrimary = Color(0xFF2B1600),
    primaryContainer = Color(0xFF5C3A12),
    onPrimaryContainer = Color(0xFFFFDDB9),
    secondary = Color(0xFFD9C3AE),
    onSecondary = Color(0xFF3B2E22),
    secondaryContainer = Color(0xFF2E2620),
    onSecondaryContainer = Color(0xFFF5DECA),
    background = Color(0xFF121110),
    onBackground = Color(0xFFECE6E1),
    surface = Color(0xFF121110),
    onSurface = Color(0xFFECE6E1),
    surfaceVariant = Color(0xFF2A2724),
    onSurfaceVariant = Color(0xFFCFC5BC),
    surfaceContainerLowest = Color(0xFF0D0C0B),
    surfaceContainerLow = Color(0xFF1A1816),
    surfaceContainer = Color(0xFF1F1C1A),
    surfaceContainerHigh = Color(0xFF292624),
    surfaceContainerHighest = Color(0xFF34302D),
    outline = Color(0xFF8F857C),
    outlineVariant = Color(0xFF4A443F),
)

@Composable
fun RecitTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = RecitDark, content = content)
}
