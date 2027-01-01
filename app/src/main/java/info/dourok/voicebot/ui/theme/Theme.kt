package info.dourok.voicebot.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableStateFlow

object AppThemeState {
    val isDarkFlow = MutableStateFlow(false)
}

private val DarkColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = NightBg,
    secondary = GoldSoft,
    tertiary = SakuraSoft,
    background = NightBg,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = Color(0xFF2C2833),
    onSurfaceVariant = NightInkSoft,
    outline = Color(0xFF3A3644)
)

private val LightColorScheme = lightColorScheme(
    primary = Sakura,
    onPrimary = Color.White,
    secondary = Mint,
    onSecondary = Ink,
    tertiary = SakuraSoft,
    background = CreamBg,
    onBackground = Ink,
    surface = CreamSurface,
    onSurface = Ink,
    surfaceVariant = Color(0xFFFFEFF3),
    onSurfaceVariant = InkSoft,
    outline = Color(0xFFF0DCE2)
)

// 大圆角毛玻璃感
private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun VoicebotclientandroidTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}
