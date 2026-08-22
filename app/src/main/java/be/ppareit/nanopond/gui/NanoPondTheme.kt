package be.ppareit.nanopond.gui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

internal val NanoPondLightColors: ColorScheme = lightColorScheme(
    primary = Color(0xFF0F4B6B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC5E7F8),
    onPrimaryContainer = Color(0xFF002F46),
    inversePrimary = Color(0xFF8DCEEE),
    secondary = Color(0xFF15668C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC9E6F5),
    onSecondaryContainer = Color(0xFF063B54),
    tertiary = Color(0xFF45738C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD1E7F1),
    onTertiaryContainer = Color(0xFF1D465B),
    background = Color(0xFFF9FBFB),
    onBackground = Color(0xFF172126),
    surface = Color(0xFFF9FBFB),
    onSurface = Color(0xFF172126),
    surfaceVariant = Color(0xFFE2EBEF),
    onSurfaceVariant = Color(0xFF3C494F),
    surfaceDim = Color(0xFFD8E2E6),
    surfaceBright = Color(0xFFF9FBFB),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F6F8),
    surfaceContainer = Color(0xFFEBF1F3),
    surfaceContainerHigh = Color(0xFFE5ECEF),
    surfaceContainerHighest = Color(0xFFDFE8EB),
    surfaceTint = Color(0xFF0F4B6B),
    inverseSurface = Color(0xFF253238),
    inverseOnSurface = Color(0xFFEEF4F6),
    outline = Color(0xFF68777E),
    outlineVariant = Color(0xFFB5C0C6),
    scrim = Color(0xFF000000),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

internal val NanoPondDarkColors: ColorScheme = darkColorScheme(
    primary = Color(0xFF8DCEEE),
    onPrimary = Color(0xFF00344D),
    primaryContainer = Color(0xFF0F4B6B),
    onPrimaryContainer = Color(0xFFD2EEFC),
    inversePrimary = Color(0xFF0F4B6B),
    secondary = Color(0xFF80CBEF),
    onSecondary = Color(0xFF00354F),
    secondaryContainer = Color(0xFF124E6A),
    onSecondaryContainer = Color(0xFFC9E6F5),
    tertiary = Color(0xFFA9D0E3),
    onTertiary = Color(0xFF103546),
    tertiaryContainer = Color(0xFF315C72),
    onTertiaryContainer = Color(0xFFD1E7F1),
    background = Color(0xFF07141B),
    onBackground = Color(0xFFE8F1F4),
    surface = Color(0xFF0B1A22),
    onSurface = Color(0xFFE8F1F4),
    surfaceVariant = Color(0xFF20333D),
    onSurfaceVariant = Color(0xFFC3D0D6),
    surfaceDim = Color(0xFF07141B),
    surfaceBright = Color(0xFF293B45),
    surfaceContainerLowest = Color(0xFF041016),
    surfaceContainerLow = Color(0xFF0F2029),
    surfaceContainer = Color(0xFF13242D),
    surfaceContainerHigh = Color(0xFF1D2F38),
    surfaceContainerHighest = Color(0xFF283A43),
    surfaceTint = Color(0xFF8DCEEE),
    inverseSurface = Color(0xFFE8F1F4),
    inverseOnSurface = Color(0xFF253238),
    outline = Color(0xFF89999F),
    outlineVariant = Color(0xFF3C4B52),
    scrim = Color(0xFF000000),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
internal fun NanoPondTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) NanoPondDarkColors else NanoPondLightColors,
        content = content
    )
}
