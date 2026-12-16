package app.pitto.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext

/** Kolor akcentu wybierany w Ustawieniach. */
enum class AccentOption(val id: String, val label: String, val color: Color?) {
    DYNAMIC("DYNAMIC", "Dynamiczny (z tapety)", null),
    BLUE("BLUE", "Niebieski", Color(0xFF4A7BF7)),
    PURPLE("PURPLE", "Fioletowy", Color(0xFF8E5CF0)),
    GREEN("GREEN", "Zielony", Color(0xFF3DBE7A)),
    ORANGE("ORANGE", "Pomarańczowy", Color(0xFFF28C38)),
    PINK("PINK", "Różowy", Color(0xFFE65C9A)),
    TEAL("TEAL", "Turkusowy", Color(0xFF1FB5B5));

    val isDynamic: Boolean get() = this == DYNAMIC

    companion object {
        val DEFAULT_ACCENT = Color(0xFF4A7BF7)

        fun fromId(id: String?): AccentOption =
            values().firstOrNull { it.id.equals(id ?: "", ignoreCase = true) } ?: DYNAMIC

        val selectable: List<AccentOption> get() = values().toList()
    }
}

private fun contrastingText(color: Color): Color =
    if (color.luminance() > 0.45f) Color(0xFF10131A) else Color.White

@Composable
fun PittoTheme(
    accent: AccentOption,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when {
        accent.isDynamic && darkTheme -> dynamicDarkColorScheme(context)
        accent.isDynamic -> dynamicLightColorScheme(context)
        darkTheme -> darkScheme(accent.color ?: AccentOption.DEFAULT_ACCENT)
        else -> lightScheme(accent.color ?: AccentOption.DEFAULT_ACCENT)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}

private fun lightScheme(accent: Color): androidx.compose.material3.ColorScheme = lightColorScheme(
    primary = accent,
    onPrimary = contrastingText(accent),
    primaryContainer = lerp(Color.White, accent, 0.20f),
    onPrimaryContainer = lerp(accent, Color.Black, 0.62f),
    inversePrimary = lerp(accent, Color.White, 0.55f),
    secondary = lerp(accent, Color.Black, 0.22f),
    onSecondary = Color.White,
    secondaryContainer = lerp(Color.White, accent, 0.14f),
    onSecondaryContainer = lerp(accent, Color.Black, 0.68f),
    tertiary = lerp(accent, Color(0xFF1FB5B5), 0.45f),
    onTertiary = Color.White,
    tertiaryContainer = lerp(Color.White, lerp(accent, Color(0xFF1FB5B5), 0.45f), 0.18f),
    onTertiaryContainer = lerp(lerp(accent, Color(0xFF1FB5B5), 0.45f), Color.Black, 0.62f),
    background = Color(0xFFF7F8FB),
    onBackground = Color(0xFF14161B),
    surface = Color(0xFFF7F8FB),
    onSurface = Color(0xFF14161B),
    surfaceVariant = Color(0xFFEDEFF5),
    onSurfaceVariant = Color(0xFF44474F),
    surfaceTint = accent,
    inverseSurface = Color(0xFF2C3036),
    inverseOnSurface = Color(0xFFF1F2F5),
    outline = Color(0xFF9299A6),
    outlineVariant = Color(0xFFD8DCE5),
    scrim = Color.Black,
    surfaceBright = Color(0xFFFCFCFF),
    surfaceDim = Color(0xFFE5E7EE),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF1F3F8),
    surfaceContainer = Color(0xFFECEEF5),
    surfaceContainerHigh = Color(0xFFE6E9F1),
    surfaceContainerHighest = Color(0xFFE0E4ED),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B)
)

private fun darkScheme(accent: Color): androidx.compose.material3.ColorScheme = darkColorScheme(
    primary = lerp(accent, Color.White, 0.28f),
    onPrimary = Color(0xFF0A0D14),
    primaryContainer = lerp(accent, Color.Black, 0.58f),
    onPrimaryContainer = lerp(accent, Color.White, 0.78f),
    inversePrimary = lerp(accent, Color.Black, 0.15f),
    secondary = lerp(accent, Color.White, 0.55f),
    onSecondary = Color(0xFF0C1017),
    secondaryContainer = lerp(accent, Color.Black, 0.66f),
    onSecondaryContainer = lerp(accent, Color.White, 0.80f),
    tertiary = lerp(lerp(accent, Color(0xFF1FB5B5), 0.45f), Color.White, 0.35f),
    onTertiary = Color(0xFF06110F),
    tertiaryContainer = lerp(lerp(accent, Color(0xFF1FB5B5), 0.45f), Color.Black, 0.6f),
    onTertiaryContainer = lerp(lerp(accent, Color(0xFF1FB5B5), 0.45f), Color.White, 0.78f),
    background = Color(0xFF0B0D11),
    onBackground = Color(0xFFE7E9EE),
    surface = Color(0xFF0B0D11),
    onSurface = Color(0xFFE7E9EE),
    surfaceVariant = Color(0xFF1A1E25),
    onSurfaceVariant = Color(0xFFB4BAC6),
    surfaceTint = lerp(accent, Color.White, 0.28f),
    inverseSurface = Color(0xFFE7E9EE),
    inverseOnSurface = Color(0xFF1A1D22),
    outline = Color(0xFF565D6A),
    outlineVariant = Color(0xFF2B3038),
    scrim = Color.Black,
    surfaceBright = Color(0xFF2C313A),
    surfaceDim = Color(0xFF0B0D11),
    surfaceContainerLowest = Color(0xFF07080B),
    surfaceContainerLow = Color(0xFF11141A),
    surfaceContainer = Color(0xFF15181F),
    surfaceContainerHigh = Color(0xFF1B1F27),
    surfaceContainerHighest = Color(0xFF222731),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)
