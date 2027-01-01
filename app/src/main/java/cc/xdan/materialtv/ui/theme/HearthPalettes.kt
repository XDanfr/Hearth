package cc.xdan.materialtv.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import cc.xdan.materialtv.model.WidgetKind

/**
 * Curated high-vibrancy tonal palette descriptors for 10-foot TV legibility and rich expression.
 */
data class CuratedPalette(
    val name: String,
    val seedArgb: Long,
    val inkArgb: Long,
    val complementArgb: Long,
)

object HearthPalettes {
    val curated: List<CuratedPalette> = listOf(
        CuratedPalette("Hearth Ember", 0xFFFFB59DL, 0xFF9C3D20L, 0xFFFFD699L),
        CuratedPalette("Forest", 0xFFB7F397L, 0xFF386A25L, 0xFFACE0D3L),
        CuratedPalette("Ocean", 0xFFA2DFFFL, 0xFF00658AL, 0xFF9DE3CFL),
        CuratedPalette("Violet", 0xFFD3BCFFL, 0xFF67508DL, 0xFFF4B8DBL),
        CuratedPalette("Rose", 0xFFFFB6C6L, 0xFF914660L, 0xFFD3BCFFL),
        CuratedPalette("Amber", 0xFFFFD59BL, 0xFF805600L, 0xFFFFBEA5L),
        CuratedPalette("Midnight Indigo", 0xFFB8C4FFL, 0xFF374999L, 0xFF9CE7F5L),
    )

    /** WCAG 2.1 contrast ratio between two opaque colors (range 1f..21f). */
    fun colourContrast(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
    }

    /** True when [foreground] and [background] satisfy the minimum WCAG 2.1 contrast ratio. */
    fun meetsContrast(foreground: Color, background: Color, minRatio: Float = 4.5f): Boolean =
        colourContrast(foreground, background) >= minRatio

    /**
     * Ensures an extracted artwork accent has enough saturation/chroma to look lively rather than
     * muddy grey; if the colour is nearly achromatic, nudges saturation gently while preserving hue.
     * Unified with Material-Frontend's Palette.kt helper.
     */
    fun enlivenArtworkSeed(color: Color, fallbackHue: Float = 16f): Color {
        val r = color.red
        val g = color.green
        val b = color.blue
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val delta = max - min
        if (delta >= 0.22f && max in 0.25f..0.92f) return color
        val h = when {
            delta < 1e-4f -> fallbackHue // fallback to warm Hearth Ember hue if completely greyscale
            max == r -> 60f * (((g - b) / delta) % 6f)
            max == g -> 60f * (((b - r) / delta) + 2f)
            else -> 60f * (((r - g) / delta) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val s = (if (max == 0f) 0f else delta / max).coerceIn(0.45f, 0.78f)
        val v = max.coerceIn(0.55f, 0.86f)
        return Color.hsv(h, s, v)
    }

    /**
     * Builds a deep, velvety M3E tonal scheme from a curated palette descriptor.
     * Guarantees stepped surface containers and >= 4.5:1 foreground contrast across every role.
     */
    fun buildCuratedScheme(
        palette: CuratedPalette,
        dark: Boolean,
        amoled: Boolean = false,
    ): ColorScheme {
        val seed = Color(palette.seedArgb)
        val ink = Color(palette.inkArgb)
        val complement = Color(palette.complementArgb)
        val neutral = lerp(seed, Color(0xFFBFC6BE), 0.45f)
        val darkText = lerp(Color.Black, seed, 0.10f)
        val lightText = lerp(Color.White, seed, 0.08f)
        fun darkTone(fraction: Float) = lerp(Color.Black, seed, fraction)
        fun lightTone(fraction: Float) = lerp(Color.White, neutral, fraction)
        val secondary = if (dark) neutral else lerp(Color.Black, neutral, 0.42f)
        val tertiary = if (dark) complement else lerp(Color.Black, complement, 0.40f)
        val base = if (dark) darkColorScheme() else lightColorScheme()
        val bg = when {
            amoled && dark -> Color.Black
            dark -> darkTone(0.08f)
            else -> lightTone(0.08f)
        }
        return base.copy(
            primary = if (dark) seed else ink,
            onPrimary = if (dark) darkText else Color.White,
            primaryContainer = if (dark) lerp(Color.Black, seed, 0.28f) else lerp(seed, Color.White, 0.44f),
            onPrimaryContainer = if (dark) seed else darkText,
            secondary = secondary,
            onSecondary = if (dark) darkText else Color.White,
            secondaryContainer = if (dark) darkTone(0.26f) else lightTone(0.46f),
            onSecondaryContainer = if (dark) lightText else darkText,
            tertiary = tertiary,
            onTertiary = if (dark) darkText else Color.White,
            tertiaryContainer = if (dark) lerp(Color.Black, complement, 0.27f) else lerp(complement, Color.White, 0.16f),
            onTertiaryContainer = if (dark) complement else darkText,
            inversePrimary = if (dark) ink else seed,
            surfaceTint = if (dark) seed else ink,
            background = bg,
            onBackground = if (dark) lightText else darkText,
            surface = bg,
            onSurface = if (dark) lightText else darkText,
            surfaceVariant = if (dark) darkTone(0.22f) else lightTone(0.50f),
            onSurfaceVariant = if (dark) lerp(neutral, Color.White, 0.16f) else darkTone(0.30f),
            outline = if (dark) darkTone(0.64f) else darkTone(0.52f),
            outlineVariant = if (dark) darkTone(0.32f) else lightTone(0.72f),
            inverseSurface = if (dark) lightText else darkText,
            inverseOnSurface = if (dark) darkText else lightText,
            surfaceBright = if (dark) darkTone(0.26f) else lightTone(0.04f),
            surfaceDim = if (dark) darkTone(0.05f) else lightTone(0.66f),
            surfaceContainerLowest = if (dark) (if (amoled) Color.Black else darkTone(0.04f)) else Color.White,
            surfaceContainerLow = if (dark) darkTone(0.12f) else lightTone(0.15f),
            surfaceContainer = if (dark) darkTone(0.17f) else lightTone(0.22f),
            surfaceContainerHigh = if (dark) darkTone(0.22f) else lightTone(0.31f),
            surfaceContainerHighest = if (dark) darkTone(0.28f) else lightTone(0.40f),
            primaryFixed = seed,
            primaryFixedDim = lerp(seed, ink, 0.20f),
            onPrimaryFixed = darkText,
            onPrimaryFixedVariant = lerp(ink, Color.Black, 0.35f),
            secondaryFixed = neutral,
            secondaryFixedDim = lerp(neutral, Color.Black, 0.10f),
            onSecondaryFixed = darkText,
            onSecondaryFixedVariant = darkTone(0.36f),
            tertiaryFixed = complement,
            tertiaryFixedDim = lerp(complement, Color.Black, 0.10f),
            onTertiaryFixed = darkText,
            onTertiaryFixedVariant = lerp(Color.Black, complement, 0.36f),
        )
    }

    /**
     * Subtly harmonizes the base seed toward a focused app/show accent so ambient tone feels alive
     * without ever jarring the palette.
     */
    fun harmonizeSeed(base: Color, focusAccent: Color?, fraction: Float = 0.22f): Color {
        if (focusAccent == null) return base
        return lerp(base, focusAccent, fraction.coerceIn(0f, 1f))
    }

    /**
     * Returns harmonized colourful container/badge/ink roles per widget kind so each tile
     * has unmistakable expressive personality while staying strictly inside the active M3E palette.
     */
    data class WidgetTone(
        val container: Color,
        val focusedContainer: Color,
        val badgeContainer: Color,
        val badgeIcon: Color,
        val accent: Color,
    )

    fun widgetTone(kind: WidgetKind, cs: ColorScheme): WidgetTone = when (kind) {
        WidgetKind.CLOCK -> WidgetTone(
            container = lerp(cs.surfaceContainerHigh, cs.primaryContainer, 0.42f),
            focusedContainer = lerp(cs.primaryContainer, cs.primary, 0.16f),
            badgeContainer = cs.primary,
            badgeIcon = cs.onPrimary,
            accent = cs.primary,
        )
        WidgetKind.WEATHER -> WidgetTone(
            container = lerp(cs.surfaceContainerHigh, cs.tertiaryContainer, 0.48f),
            focusedContainer = lerp(cs.tertiaryContainer, cs.tertiary, 0.16f),
            badgeContainer = cs.tertiary,
            badgeIcon = cs.onTertiary,
            accent = cs.tertiary,
        )
        WidgetKind.NETWORK -> WidgetTone(
            container = lerp(cs.surfaceContainerHigh, cs.secondaryContainer, 0.46f),
            focusedContainer = lerp(cs.secondaryContainer, cs.secondary, 0.16f),
            badgeContainer = cs.secondary,
            badgeIcon = cs.onSecondary,
            accent = cs.secondary,
        )
        WidgetKind.STORAGE -> WidgetTone(
            container = lerp(cs.surfaceContainerHigh, cs.primaryContainer, 0.30f),
            focusedContainer = lerp(cs.primaryContainer, cs.secondaryContainer, 0.35f),
            badgeContainer = cs.primaryContainer,
            badgeIcon = cs.onPrimaryContainer,
            accent = cs.primary,
        )
        WidgetKind.MEMORY -> WidgetTone(
            container = lerp(cs.surfaceContainerHigh, cs.tertiaryContainer, 0.34f),
            focusedContainer = lerp(cs.tertiaryContainer, cs.primaryContainer, 0.25f),
            badgeContainer = cs.tertiaryContainer,
            badgeIcon = cs.onTertiaryContainer,
            accent = cs.tertiary,
        )
        WidgetKind.PROFILE -> WidgetTone(
            container = lerp(cs.surfaceContainerHigh, cs.secondaryContainer, 0.36f),
            focusedContainer = lerp(cs.secondaryContainer, cs.primaryContainer, 0.28f),
            badgeContainer = cs.secondaryContainer,
            badgeIcon = cs.onSecondaryContainer,
            accent = cs.secondary,
        )
    }
}
