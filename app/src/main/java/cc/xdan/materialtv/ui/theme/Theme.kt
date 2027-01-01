package cc.xdan.materialtv.ui.theme

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.PalettePreset
import cc.xdan.materialtv.model.ThemeMode
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import kotlinx.coroutines.delay

/** Seed color extracted from the currently focused app or Continue Watching item. */
val LocalArtworkSeed = compositionLocalOf<MutableState<Color?>> { error("No artwork seed state") }

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MaterialTvTheme(
    settings: LauncherSettings,
    artworkSeed: Color?,
    content: @Composable () -> Unit,
) {
    val dark = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK, ThemeMode.AMOLED -> true
    }
    val style = when (settings.palettePreset) {
        PalettePreset.TONAL_SPOT -> PaletteStyle.TonalSpot
        PalettePreset.VIBRANT -> PaletteStyle.Vibrant
        PalettePreset.EXPRESSIVE -> PaletteStyle.Expressive
        PalettePreset.NEUTRAL -> PaletteStyle.Neutral
        PalettePreset.FIDELITY -> PaletteStyle.Fidelity
        PalettePreset.MONOCHROME -> PaletteStyle.Monochrome
    }
    val baseSeed = remember(settings.seedColorArgb) { Color(settings.seedColorArgb) }
    // When colorFromFocused is off, keep the global ColorScheme seed fixed so D-pad moves
    // never trigger a 44-role ColorScheme transition & full-tree recomposition.
    // The ambient dual-bloom glow in LauncherBackdrop renders focus colour in the draw phase at 60 FPS.
    val seed = if (settings.colorFromFocused && artworkSeed != null) {
        remember(artworkSeed) { HearthPalettes.enlivenArtworkSeed(artworkSeed) }
    } else {
        baseSeed
    }

    val target = rememberDynamicColorScheme(
        seedColor = seed,
        isDark = dark,
        isAmoled = settings.themeMode == ThemeMode.AMOLED,
        style = style,
    )

    val animatedScheme = if (settings.reduceMotion) {
        target
    } else {
        animateHearthColorScheme(
            target = target,
            reduced = false,
        )
    }
    val typography = remember { flexTypography() }
    val shapes = remember(settings.reduceMotion) { HearthShapes.expressiveShapes(calm = settings.reduceMotion) }

    CompositionLocalProvider(
        LocalReduceMotion provides settings.reduceMotion,
        LocalIsDarkTheme provides dark,
    ) {
        MaterialExpressiveTheme(
            colorScheme = animatedScheme,
            motionScheme = if (settings.reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
            typography = typography,
            shapes = shapes,
            content = content,
        )
    }
}

/**
 * Smooth Tempo-grade spring transition across the full ColorScheme (`effects` spring: damping 1.0,
 * stiffness 1600) so palette changes, dark/light switches, and ambient focus-tint shifts glide seamlessly.
 */
@Composable
private fun animateHearthColorScheme(
    target: ColorScheme,
    reduced: Boolean,
): ColorScheme {
    if (reduced) return target
    val transition = updateTransition(targetState = target, label = "HearthTheme")
    val spec = remember { HearthMotion.effects<Color>(reduced = false) }
    @Composable
    fun c(label: String, selector: @Composable (ColorScheme) -> Color): Color =
        transition.animateColor(
            transitionSpec = { spec },
            label = label,
            targetValueByState = selector,
        ).value

    return target.copy(
        primary = c("primary") { it.primary },
        onPrimary = c("onPrimary") { it.onPrimary },
        primaryContainer = c("primaryContainer") { it.primaryContainer },
        onPrimaryContainer = c("onPrimaryContainer") { it.onPrimaryContainer },
        inversePrimary = c("inversePrimary") { it.inversePrimary },
        secondary = c("secondary") { it.secondary },
        onSecondary = c("onSecondary") { it.onSecondary },
        secondaryContainer = c("secondaryContainer") { it.secondaryContainer },
        onSecondaryContainer = c("onSecondaryContainer") { it.onSecondaryContainer },
        tertiary = c("tertiary") { it.tertiary },
        onTertiary = c("onTertiary") { it.onTertiary },
        tertiaryContainer = c("tertiaryContainer") { it.tertiaryContainer },
        onTertiaryContainer = c("onTertiaryContainer") { it.onTertiaryContainer },
        background = c("background") { it.background },
        onBackground = c("onBackground") { it.onBackground },
        surface = c("surface") { it.surface },
        onSurface = c("onSurface") { it.onSurface },
        surfaceVariant = c("surfaceVariant") { it.surfaceVariant },
        onSurfaceVariant = c("onSurfaceVariant") { it.onSurfaceVariant },
        surfaceTint = c("surfaceTint") { it.surfaceTint },
        inverseSurface = c("inverseSurface") { it.inverseSurface },
        inverseOnSurface = c("inverseOnSurface") { it.inverseOnSurface },
        outline = c("outline") { it.outline },
        outlineVariant = c("outlineVariant") { it.outlineVariant },
        surfaceBright = c("surfaceBright") { it.surfaceBright },
        surfaceDim = c("surfaceDim") { it.surfaceDim },
        surfaceContainerLowest = c("surfaceContainerLowest") { it.surfaceContainerLowest },
        surfaceContainerLow = c("surfaceContainerLow") { it.surfaceContainerLow },
        surfaceContainer = c("surfaceContainer") { it.surfaceContainer },
        surfaceContainerHigh = c("surfaceContainerHigh") { it.surfaceContainerHigh },
        surfaceContainerHighest = c("surfaceContainerHighest") { it.surfaceContainerHighest },
        primaryFixed = c("primaryFixed") { it.primaryFixed },
        primaryFixedDim = c("primaryFixedDim") { it.primaryFixedDim },
        onPrimaryFixed = c("onPrimaryFixed") { it.onPrimaryFixed },
        onPrimaryFixedVariant = c("onPrimaryFixedVariant") { it.onPrimaryFixedVariant },
        secondaryFixed = c("secondaryFixed") { it.secondaryFixed },
        secondaryFixedDim = c("secondaryFixedDim") { it.secondaryFixedDim },
        onSecondaryFixed = c("onSecondaryFixed") { it.onSecondaryFixed },
        onSecondaryFixedVariant = c("onSecondaryFixedVariant") { it.onSecondaryFixedVariant },
        tertiaryFixed = c("tertiaryFixed") { it.tertiaryFixed },
        tertiaryFixedDim = c("tertiaryFixedDim") { it.tertiaryFixedDim },
        onTertiaryFixed = c("onTertiaryFixed") { it.onTertiaryFixed },
        onTertiaryFixedVariant = c("onTertiaryFixedVariant") { it.onTertiaryFixedVariant },
    )
}

@Composable
fun ArtworkSeedEffect(colorInt: Int?) {
    val seedState = LocalArtworkSeed.current
    LaunchedEffect(colorInt) {
        delay(160L)
        seedState.value = colorInt?.let { Color(it) }
    }
}
