package uz.ovozchi.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val TealPrimary = Color(0xFF0F766E)
private val TealOnPrimary = Color(0xFFFFFFFF)
private val TealContainer = Color(0xFFCCFBF1)
private val TealOnContainer = Color(0xFF134E4A)

private val TealPrimaryDark = Color(0xFF5EEAD4)
private val TealOnPrimaryDark = Color(0xFF042F2E)
private val TealContainerDark = Color(0xFF115E59)
private val TealOnContainerDark = Color(0xFFCCFBF1)

private val LightColors = lightColorScheme(
    primary = TealPrimary,
    onPrimary = TealOnPrimary,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealOnContainer,
    secondary = Color(0xFF0D9488),
    onSecondary = Color.White,
    background = Color(0xFFF6F9F8),
    onBackground = Color(0xFF102220),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF102220),
    surfaceVariant = Color(0xFFE7F0EE),
    onSurfaceVariant = Color(0xFF3E524F),
)

private val DarkColors = darkColorScheme(
    primary = TealPrimaryDark,
    onPrimary = TealOnPrimaryDark,
    primaryContainer = TealContainerDark,
    onPrimaryContainer = TealOnContainerDark,
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    background = Color(0xFF0C1514),
    onBackground = Color(0xFFE6F4F1),
    surface = Color(0xFF13201E),
    onSurface = Color(0xFFE6F4F1),
    surfaceVariant = Color(0xFF1E322F),
    onSurfaceVariant = Color(0xFFA7C4BF),
)

@Composable
fun OvozchiTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
