package cc.xdan.materialtv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntSize
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.BackdropIntensity
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.LocalReduceMotion

/**
 * Multi-layer tonal Ambient Focus Colour Glow & Hero Backdrop.
 * Harmonizes the top hero area with the focused app/show's extracted dominant palette colour
 * using critically-damped `HearthMotion.effects` springs in a single GPU-friendly `drawBehind` pass
 * (zero offscreen saveLayer FBOs on Android TV / Fire TV SoCs).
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

    val focusedSeed = (watch?.dominantColor ?: app?.dominantColor)?.let { Color(it) }
    val primaryTarget = when {
        ambientFocusGlow && focusedSeed != null -> focusedSeed
        else -> cs.primary
    }
    val secondaryTarget = when {
        ambientFocusGlow && focusedSeed != null -> cs.tertiary
        else -> cs.secondary
    }

    val primaryGlow by animateColorAsState(
        targetValue = primaryTarget,
        animationSpec = HearthMotion.effects(reduced),
        label = "ambientPrimaryGlow",
    )
    val secondaryGlow by animateColorAsState(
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
                if (primaryAlpha > 0f) {
                    // Primary ambient focus bloom over the hero/top region
                    drawRect(
                        brush = Brush.radialGradient(
                            0f to primaryGlow.copy(alpha = primaryAlpha),
                            0.55f to primaryGlow.copy(alpha = primaryAlpha * 0.38f),
                            1f to Color.Transparent,
                            center = Offset(size.width * 0.26f, size.height * 0.14f),
                            radius = size.maxDimension * 0.72f,
                        ),
                    )
                }
                if (secondaryAlpha > 0f) {
                    // Complementary warm/cool secondary bloom toward the top-right status area
                    drawRect(
                        brush = Brush.radialGradient(
                            0f to secondaryGlow.copy(alpha = secondaryAlpha),
                            0.65f to secondaryGlow.copy(alpha = secondaryAlpha * 0.25f),
                            1f to Color.Transparent,
                            center = Offset(size.width * 0.84f, size.height * 0.12f),
                            radius = size.maxDimension * 0.56f,
                        ),
                    )
                }
                // Subtle bottom readability gradient so lower shelves stay razor sharp
                drawRect(
                    brush = Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.68f to Color.Transparent,
                        1f to surface.copy(alpha = 0.65f),
                    ),
                )
            },
    )
}
