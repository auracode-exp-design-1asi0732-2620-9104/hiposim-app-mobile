package com.auracode.hiposim.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.pow

/**
 * WCAG 2.1 AA contrast of the palette (audit H-05): text needs 4.5:1 against the surface it is drawn on.
 *
 * [BrandTurquoise] and [BrandAmber] fail it as text on white (2.66 and 2.04), so they are only used as fills.
 * The pairs below are the text colors the screens really use, each on the surfaces it sits on.
 */
class ColorContrastTest {
    private val scheme = HipoSimLightColorScheme
    private val extra = HipoSimExtraColors()

    @Test
    fun contrastFormula_reproducesTheFiguresOfTheAudit() {
        assertEquals(21.0, contrast(Color.Black, Color.White), TOLERANCE)
        assertEquals(2.66, contrast(BrandTurquoise, Color.White), TOLERANCE)
        assertEquals(2.04, contrast(BrandAmber, Color.White), TOLERANCE)
        assertEquals(3.38, contrast(Color(0xFF2E9E6B), Color.White), TOLERANCE)
        assertEquals(4.38, contrast(Color(0xFFD64545), Color.White), TOLERANCE)
    }

    @Test
    fun brandFills_areNotTextColorsOfTheTheme() {
        val textColors =
            listOf(
                scheme.onSurface,
                scheme.onSurfaceVariant,
                scheme.onBackground,
                scheme.primary,
                scheme.secondary,
                scheme.tertiary,
                scheme.error,
                extra.amount,
                extra.onAccent,
            )

        assertTrue(BrandTurquoise !in textColors)
        assertTrue(BrandAmber !in textColors)
        assertTrue(BrandAmberDark !in textColors)
    }

    @Test
    fun textColors_reachAaOnTheSurfacesTheyAreDrawnOn() {
        val surfaces =
            mapOf(
                "background" to scheme.background,
                "card" to scheme.surfaceContainerLowest,
                "tile" to scheme.surfaceContainerLow,
                "navigation bar" to scheme.surfaceContainer,
            )
        val texts =
            mapOf(
                "onSurface" to scheme.onSurface,
                "onSurfaceVariant" to scheme.onSurfaceVariant,
                "primary" to scheme.primary,
                "secondary" to scheme.secondary,
                "tertiary" to scheme.tertiary,
                "error" to scheme.error,
                "amount" to extra.amount,
            )

        for ((textName, text) in texts) {
            for ((surfaceName, surface) in surfaces) {
                assertAa("$textName on $surfaceName", text, surface)
            }
        }
    }

    @Test
    fun contentColors_reachAaOnTheirContainers() {
        assertAa("onPrimary on primary", scheme.onPrimary, scheme.primary)
        assertAa("onSecondary on secondary", scheme.onSecondary, scheme.secondary)
        assertAa("onError on error", scheme.onError, scheme.error)
        assertAa("onAccent on accent", extra.onAccent, extra.accent)
        assertAa("onPrimaryContainer on primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer)
        assertAa("onSecondaryContainer on secondaryContainer", scheme.onSecondaryContainer, scheme.secondaryContainer)
        assertAa("onTertiaryContainer on tertiaryContainer", scheme.onTertiaryContainer, scheme.tertiaryContainer)
        assertAa("onErrorContainer on errorContainer", scheme.onErrorContainer, scheme.errorContainer)
    }

    private fun assertAa(
        description: String,
        text: Color,
        surface: Color,
    ) {
        val ratio = contrast(text, surface)
        assertTrue("$description has a contrast of $ratio, AA needs $MIN_TEXT_CONTRAST", ratio >= MIN_TEXT_CONTRAST)
    }

    private fun contrast(
        first: Color,
        second: Color,
    ): Double {
        val lighter = maxOf(luminance(first), luminance(second))
        val darker = minOf(luminance(first), luminance(second))
        return (lighter + 0.05) / (darker + 0.05)
    }

    /** Relative luminance of an opaque sRGB color, as WCAG 2.1 defines it. */
    private fun luminance(color: Color): Double {
        fun linear(channel: Float): Double {
            val value = channel.toDouble()
            return if (value <= 0.03928) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(color.red) + 0.7152 * linear(color.green) + 0.0722 * linear(color.blue)
    }

    private companion object {
        const val MIN_TEXT_CONTRAST = 4.5
        const val TOLERANCE = 0.01
    }
}
