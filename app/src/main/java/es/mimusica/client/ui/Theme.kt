package es.mimusica.client.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Paleta idéntica a la interfaz web
val Bg = Color(0xFF0E0E14)
val BgSoft = Color(0xFF16161F)
val BgElev = Color(0xFF1C1C28)
val Accent = Color(0xFF8B5CF6)
val Accent2 = Color(0xFFEC4899)
val TextDim = Color(0xFF8F8FA3)
val TextMain = Color(0xFFF2F2F7)
val Line = Color(0x12FFFFFF)

val BrandGradient = Brush.linearGradient(listOf(Accent, Accent2))

private val DarkColors = darkColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = Accent.copy(alpha = 0.28f),
    onPrimaryContainer = Color.White,
    secondary = Accent2,
    onSecondary = Color.White,
    background = Bg,
    onBackground = TextMain,
    surface = BgSoft,
    onSurface = TextMain,
    surfaceVariant = BgElev,
    onSurfaceVariant = TextDim,
    outline = Color(0xFF33334D),
    error = Color(0xFFCF6679),
    onError = Color.White,
)

@Composable
fun MiMusicaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColors,
        typography = Typography(),
        content = content,
    )
}
