
package id.dhilzz.vyra.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val VyraDarkColorScheme = darkColorScheme(
    primary = Violet,
    onPrimary = Obsidian,
    secondary = Lavender,
    onSecondary = Obsidian,
    background = Obsidian,
    onBackground = TextPrimary,
    surface = Graphite,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceDark,
    onSurfaceVariant = TextSecondary,
    outline = BorderDark,
    error = DangerRed
)

@Composable
fun VyraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = VyraDarkColorScheme,
        content = content
    )
}
