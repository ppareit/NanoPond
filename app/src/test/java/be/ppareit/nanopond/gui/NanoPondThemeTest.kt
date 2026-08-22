package be.ppareit.nanopond.gui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NanoPondThemeTest {
    @Test
    fun artworkAnchorsAreUsedAndSchemesDiffer() {
        assertEquals(Color(0xFF0F4B6B), NanoPondLightColors.primary)
        assertEquals(Color(0xFF0F4B6B), NanoPondDarkColors.primaryContainer)
        assertEquals(Color(0xFFF9FBFB), NanoPondLightColors.surface)
        assertEquals(Color(0xFF07141B), NanoPondDarkColors.background)
        assertNotEquals(NanoPondLightColors, NanoPondDarkColors)
    }

    @Test
    fun usedContentPairsMeetNormalTextContrast() {
        listOf(NanoPondLightColors, NanoPondDarkColors).forEach { colors ->
            assertContrast(colors.onPrimary, colors.primary)
            assertContrast(colors.onPrimaryContainer, colors.primaryContainer)
            assertContrast(colors.onSecondary, colors.secondary)
            assertContrast(colors.onSurface, colors.surface)
            assertContrast(colors.onSurfaceVariant, colors.surfaceVariant)
            assertContrast(colors.onBackground, colors.background)
        }
    }

    @Test
    fun defaultMaterialPurpleDoesNotLeakIntoSchemes() {
        val defaults = setOf(Color(0xFF6750A4), Color(0xFFD0BCFF), Color(0xFF625B71))
        listOf(NanoPondLightColors, NanoPondDarkColors).forEach { colors ->
            assertTrue(colors.usedColors().none(defaults::contains))
        }
    }

    private fun assertContrast(foreground: Color, background: Color) {
        val light = maxOf(foreground.luminance(), background.luminance())
        val dark = minOf(foreground.luminance(), background.luminance())
        assertTrue("contrast was ${(light + 0.05f) / (dark + 0.05f)}", (light + 0.05f) / (dark + 0.05f) >= 4.5f)
    }

    private fun ColorScheme.usedColors() = listOf(
        primary, onPrimary, primaryContainer, onPrimaryContainer,
        secondary, onSecondary, secondaryContainer, onSecondaryContainer,
        tertiary, onTertiary, tertiaryContainer, onTertiaryContainer,
        background, onBackground, surface, onSurface, surfaceVariant, onSurfaceVariant
    )
}
