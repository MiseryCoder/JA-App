package eu.kanade.presentation.theme.colorscheme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Colors for the JA Sunset theme: the JA surfaces with a #FFB86B accent.
 */
internal object JaSunsetColorScheme : BaseColorScheme() {

    override val darkScheme = darkColorScheme(
        primary = Color(0xFFFFB86B),
        onPrimary = Color(0xFF261C10),
        primaryContainer = Color(0xFF433326),
        onPrimaryContainer = Color(0xFFFFE3C4),
        inversePrimary = Color(0xFF8C653B),
        secondary = Color(0xFFFFB86B),
        onSecondary = Color(0xFF261C10),
        secondaryContainer = Color(0xFF433326),
        onSecondaryContainer = Color(0xFFFFD8AE),
        tertiary = Color(0xFF7DD3C0),
        onTertiary = Color(0xFF192A26),
        tertiaryContainer = Color(0xFF2A3F3E),
        onTertiaryContainer = Color(0xFFBEE9E0),
        background = Color(0xFF0E0E12),
        onBackground = Color(0xFFEDEDF2),
        surface = Color(0xFF0E0E12),
        onSurface = Color(0xFFEDEDF2),
        surfaceVariant = Color(0xFF18181F),
        onSurfaceVariant = Color(0xFFA3A3B2),
        surfaceTint = Color(0xFFFFB86B),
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
        surfaceContainer = Color(0xFF18181F),
        surfaceContainerHigh = Color(0xFF1E1E26),
        surfaceContainerHighest = Color(0xFF26262F),
    )

    override val lightScheme = lightColorScheme(
        primary = Color(0xFF8C653B),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFEFDE),
        onPrimaryContainer = Color(0xFF332515),
        inversePrimary = Color(0xFFFFB86B),
        secondary = Color(0xFF8C653B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFFFEFDE),
        onSecondaryContainer = Color(0xFF332515),
        tertiary = Color(0xFF3E6A60),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFD8F2EC),
        onTertiaryContainer = Color(0xFF192A26),
        background = Color(0xFFFBFAFF),
        onBackground = Color(0xFF16161C),
        surface = Color(0xFFFBFAFF),
        onSurface = Color(0xFF16161C),
        surfaceVariant = Color(0xFFEEEDF4),
        onSurfaceVariant = Color(0xFF4A4A57),
        surfaceTint = Color(0xFF8C653B),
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
        surfaceContainer = Color(0xFFF0EFF6),
        surfaceContainerHigh = Color(0xFFEAE9F1),
        surfaceContainerHighest = Color(0xFFE4E3EC),
    )
}
