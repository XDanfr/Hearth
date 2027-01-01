package cc.xdan.materialtv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.BackdropIntensity
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthPalettes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion

private class BackdropBrushCache {
    var lastSize: Size = Size.Unspecified
    var lastSurface: Color = Color.Unspecified
    var bottomBrush: Brush? = null

    var lastPrimaryColor: Color = Color.Unspecified
    var lastPrimaryAlpha: Float = -1f
    var primaryBrush: Brush? = null

    var lastSecondaryColor: Color = Color.Unspecified
    var lastSecondaryAlpha: Float = -1f
    var secondaryBrush: Brush? = null
}

/**
 * Multi-layer tonal Ambient Focus Colour Glow & Hero Backdrop.
 * Reads animated colour States inside `drawBehind` so D-pad focus shifts run purely in the
 * draw phase (zero recompositions, zero offscreen saveLayer FBOs, cached gradient Brushes).
 */
@Composable
fun LauncherBackdrop(
    appRepo: AppRepository,
    app: AppItem?,
    watch: WatchNextItem?,
    ambientFocusGlow: Boolean,
    intensity: BackdropIntensity,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val surface = cs.surface

    val focusedSeedInt = watch?.dominantColor ?: app?.dominantColor
    val focusedSeed = remember(focusedSeedInt) {
        focusedSeedInt?.let { HearthPalettes.enlivenArtworkSeed(Color(it)) }
    }
    val primaryTarget = if (ambientFocusGlow && focusedSeed != null) focusedSeed else cs.primary
    val secondaryTarget = if (ambientFocusGlow && focusedSeed != null) cs.tertiary else cs.secondary

    // Keep as State<Color> and read .value strictly inside drawBehind to avoid per-frame recomposition.
    val primaryGlowState = animateColorAsState(
        targetValue = primaryTarget,
        animationSpec = HearthMotion.effects(reduced),
        label = "ambientPrimaryGlow",
    )
    val secondaryGlowState = animateColorAsState(
        targetValue = secondaryTarget,
        animationSpec = HearthMotion.effects(reduced),
        label = "ambientSecondaryGlow",
    )

    val vivid = intensity == BackdropIntensity.VIVID
    val showBannerBackdrop = intensity != BackdropIntensity.OFF && vivid && app != null && app.hasBanner
    val backdrop = if (showBannerBackdrop) rememberAppBackdrop(appRepo, app) else null

    val primaryAlpha = when {
        intensity == BackdropIntensity.OFF && !ambientFocusGlow -> 0f
        vivid && ambientFocusGlow -> 0.34f
        vivid -> 0.28f
        ambientFocusGlow -> 0.24f
        else -> 0.14f
    }
    val secondaryAlpha = when {
        intensity == BackdropIntensity.OFF && !ambientFocusGlow -> 0f
        vivid -> 0.20f
        ambientFocusGlow -> 0.14f
        else -> 0.08f
    }

    val cache = remember { BackdropBrushCache() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(surface)
                if (backdrop != null) {
                    drawImage(
                        image = backdrop,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                        alpha = 0.20f,
                        filterQuality = FilterQuality.Low,
                    )
                }
                val sizeChanged = size != cache.lastSize
                if (sizeChanged) {
                    cache.lastSize = size
                    cache.primaryBrush = null
                    cache.secondaryBrush = null
                    cache.bottomBrush = null
                }

                if (primaryAlpha > 0.001f) {
                    val primaryGlow = primaryGlowState.value
                    val pBrush = if (
                        cache.primaryBrush != null &&
                        cache.lastPrimaryColor == primaryGlow &&
                        cache.lastPrimaryAlpha == primaryAlpha
                    ) {
                        cache.primaryBrush!!
                    } else {
                        Brush.radialGradient(
                            0f to primaryGlow.copy(alpha = primaryAlpha),
                            0.55f to primaryGlow.copy(alpha = primaryAlpha * 0.38f),
                            1f to Color.Transparent,
                            center = Offset(size.width * 0.26f, size.height * 0.14f),
                            radius = size.maxDimension * 0.72f,
                        ).also {
                            cache.primaryBrush = it
                            cache.lastPrimaryColor = primaryGlow
                            cache.lastPrimaryAlpha = primaryAlpha
                        }
                    }
                    drawRect(brush = pBrush)
                }

                if (secondaryAlpha > 0.001f) {
                    val secondaryGlow = secondaryGlowState.value
                    val sBrush = if (
                        cache.secondaryBrush != null &&
                        cache.lastSecondaryColor == secondaryGlow &&
                        cache.lastSecondaryAlpha == secondaryAlpha
                    ) {
                        cache.secondaryBrush!!
                    } else {
                        Brush.radialGradient(
                            0f to secondaryGlow.copy(alpha = secondaryAlpha),
                            0.65f to secondaryGlow.copy(alpha = secondaryAlpha * 0.25f),
                            1f to Color.Transparent,
                            center = Offset(size.width * 0.84f, size.height * 0.12f),
                            radius = size.maxDimension * 0.56f,
                        ).also {
                            cache.secondaryBrush = it
                            cache.lastSecondaryColor = secondaryGlow
                            cache.lastSecondaryAlpha = secondaryAlpha
                        }
                    }
                    drawRect(brush = sBrush)
                }

                // Subtle bottom readability gradient so lower shelves stay razor sharp
                val bottomBrush = if (cache.bottomBrush != null && cache.lastSurface == surface) {
                    cache.bottomBrush!!
                } else {
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to surface.copy(alpha = 0.65f),
                    ).also {
                        cache.bottomBrush = it
                        cache.lastSurface = surface
                    }
                }
                drawRect(brush = bottomBrush)
            },
    )
}
