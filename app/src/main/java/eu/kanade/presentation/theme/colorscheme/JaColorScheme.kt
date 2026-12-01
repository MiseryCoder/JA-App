package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Colors for the JA theme: a near-black ground, layered dark surfaces and one soft violet accent.
 *
 * Key colors:
 * Primary #A795FF
 * Tertiary #7DD3C0
 * Neutral #0E0E12
 */
internal object JaColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFFA795FF),
        onPrimary = Color(0xFF120F24),
        primaryContainer = Color(0xFF2A2547),
        onPrimaryContainer = Color(0xFFE2DBFF),
        inversePrimary = Color(0xFF5B47C9),
        secondary = Color(0xFFA795FF), // Unread badge
        onSecondary = Color(0xFF120F24), // Unread badge text
        secondaryContainer = Color(0xFF2A2547), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFFD3CAFF), // Navigation bar selector icon
        tertiary = Color(0xFF7DD3C0), // Downloaded badge
        onTertiary = Color(0xFF00382E), // Downloaded badge text
        tertiaryContainer = Color(0xFF0F4F43),
        onTertiaryContainer = Color(0xFFA8F0DE),
        background = Color(0xFF0E0E12),
        onBackground = Color(0xFFEDEDF2),
        surface = Color(0xFF0E0E12),
        onSurface = Color(0xFFEDEDF2),
        surfaceVariant = Color(0xFF18181F), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFFA3A3B2),
        surfaceTint = Color(0xFFA795FF),
        inverseSurface = Color(0xFFEDEDF2),
        inverseOnSurface = Color(0xFF18181F),
        error = Color(0xFFFF8A80),
        onError = Color(0xFF3A0A07),
        errorContainer = Color(0xFF3A2224),
        onErrorContainer = Color(0xFFFFB3AC),
        outline = Color(0xFF5A5A68),
        outlineVariant = Color(0xFF2C2C37),
        surfaceContainerLowest = Color(0xFF0B0B0E),
        surfaceContainerLow = Color(0xFF15151B),
        surfaceContainer = Color(0xFF18181F), // Navigation bar background
        surfaceContainerHigh = Color(0xFF1E1E26),
        surfaceContainerHighest = Color(0xFF26262F),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF5B47C9),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE6E0FF),
        onPrimaryContainer = Color(0xFF1B1050),
        inversePrimary = Color(0xFFA795FF),
        secondary = Color(0xFF5B47C9), // Unread badge
        onSecondary = Color(0xFFFFFFFF), // Unread badge text
        secondaryContainer = Color(0xFFE6E0FF), // Navigation bar selector pill & progress indicator (remaining)
        onSecondaryContainer = Color(0xFF1B1050), // Navigation bar selector icon
        tertiary = Color(0xFF00695B), // Downloaded badge
        onTertiary = Color(0xFFFFFFFF), // Downloaded badge text
        tertiaryContainer = Color(0xFFA8F0DE),
        onTertiaryContainer = Color(0xFF00201B),
        background = Color(0xFFFBFAFF),
        onBackground = Color(0xFF16161C),
        surface = Color(0xFFFBFAFF),
        onSurface = Color(0xFF16161C),
        surfaceVariant = Color(0xFFEEEDF4), // Navigation bar background (ThemePrefWidget)
        onSurfaceVariant = Color(0xFF4A4A57),
        surfaceTint = Color(0xFF5B47C9),
        inverseSurface = Color(0xFF2C2C34),
        inverseOnSurface = Color(0xFFF2F1F7),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
        outline = Color(0xFF7A7A88),
        outlineVariant = Color(0xFFD6D5E0),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF6F5FB),
        surfaceContainer = Color(0xFFF0EFF6), // Navigation bar background
        surfaceContainerHigh = Color(0xFFEAE9F1),
        surfaceContainerHighest = Color(0xFFE4E3EC),
    )
}
