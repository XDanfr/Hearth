package cc.xdan.materialtv.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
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
    val seed = (if (settings.colorFromFocused) artworkSeed else null) ?: Color(settings.seedColorArgb)
    val target = rememberDynamicColorScheme(
        seedColor = seed,
        isDark = dark,
        isAmoled = settings.themeMode == ThemeMode.AMOLED,
        style = style,
    )

    // Aperture-style lightweight transition: animate ONLY the 12 accent roles
    // while keeping surface/background/outline roles static so TV GPUs stay smooth.
    val spec = remember { tween<Color>(durationMillis = 220) }
    val primary by animateColorAsState(target.primary, spec, label = "tPrimary")
    val onPrimary by animateColorAsState(target.onPrimary, spec, label = "tOnPrimary")
    val primaryContainer by animateColorAsState(target.primaryContainer, spec, label = "tPrimaryContainer")
    val onPrimaryContainer by animateColorAsState(target.onPrimaryContainer, spec, label = "tOnPrimaryContainer")
    val secondary by animateColorAsState(target.secondary, spec, label = "tSecondary")
    val onSecondary by animateColorAsState(target.onSecondary, spec, label = "tOnSecondary")
    val secondaryContainer by animateColorAsState(target.secondaryContainer, spec, label = "tSecondaryContainer")
    val onSecondaryContainer by animateColorAsState(target.onSecondaryContainer, spec, label = "tOnSecondaryContainer")
    val tertiary by animateColorAsState(target.tertiary, spec, label = "tTertiary")
    val onTertiary by animateColorAsState(target.onTertiary, spec, label = "tOnTertiary")
    val tertiaryContainer by animateColorAsState(target.tertiaryContainer, spec, label = "tTertiaryContainer")
    val onTertiaryContainer by animateColorAsState(target.onTertiaryContainer, spec, label = "tOnTertiaryContainer")

    val scheme = target.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
    )

    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = if (settings.reduceMotion) MotionScheme.standard() else MotionScheme.expressive(),
        typography = remember { flexTypography() },
        content = content,
    )
}

@Composable
fun ArtworkSeedEffect(colorInt: Int?) {
    val seedState = LocalArtworkSeed.current
    LaunchedEffect(colorInt) {
        delay(180L)
        seedState.value = colorInt?.let { Color(it) }
    }
}
