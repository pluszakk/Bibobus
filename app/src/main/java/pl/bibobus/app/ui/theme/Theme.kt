package pl.bibobus.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Green = Color(0xFF0F6E56)
val GreenLight = Color(0xFF7FB8A6)
val Orange = Color(0xFFE39B4F)
val OrangeText = Color(0xFFA4500E)
val Ink = Color(0xFF16201C)
val Muted = Color(0xFF5A6661)
val Ground = Color(0xFFF5F6F3)
val Line = Color(0xFFD5DAD6)
val Burgundy = Color(0xFF7A1F2B)

private val colors = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    secondary = Burgundy,
    onSecondary = Color.White,
    tertiary = Orange,
    background = Ground,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEDEFEC),
    onSurfaceVariant = Muted,
    outline = Line,
)

@Composable
fun BibobusTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
