package cc.xdan.materialtv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Bumped on remote/keyboard confirm so the focused control plays a press bounce. */
val LocalPressPulse = compositionLocalOf { 0 }

/** Delay before leaving the screen on confirm so the bounce is visible. */
const val PRESS_DELAY_MS = 100L

/**
 * Expressive 60fps D-pad focus emphasis tuned for Android TV & Fire TV GPUs:
 * - `HearthMotion.fastSpatial` spring scale read in `graphicsLayer` (zero recomposition per frame)
 * - `HearthMotion.effects` spring focus-ring color drawn in `drawWithContent` (zero recomposition per frame)
 * - Cached RoundedCornerShape + optical nested inner radius (`outer - padding`)
 * - Constant 3.dp border padding so focus never triggers relayout jitter
 */
@Composable
fun Modifier.focusEmphasis(
    focused: Boolean,
    baseCorner: Dp = HearthShapes.CornerLarge,
    focusedCorner: Dp = 26.dp,
    scale: Float = 1.05f,
    ringColor: Color = MaterialTheme.colorScheme.primary,
): Modifier {
    val reduced = LocalReduceMotion.current
    val scaleState = animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = HearthMotion.fastSpatial(reduced),
        label = "focusScale",
    )
    val outlineState = animateColorAsState(
        targetValue = if (focused) ringColor else Color.Transparent,
        animationSpec = HearthMotion.effects(reduced),
        label = "focusOutline",
    )
    val corner = if (focused) focusedCorner else baseCorner
    val outerShape = remember(corner) { RoundedCornerShape(corner) }
    val innerShape = remember(corner) { RoundedCornerShape(HearthShapes.nestedRadius(corner, 3.dp)) }
    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val c = outlineState.value
            if (c.alpha > 0.005f) {
                val strokePx = 3.dp.toPx()
                drawOutline(
                    outline = outerShape.createOutline(size, layoutDirection, this),
                    color = c,
                    style = Stroke(width = strokePx),
                )
            }
        }
        .padding(3.dp)
        .clip(innerShape)
}

/**
 * Focus emphasis variant that accepts a pre-built [shape] (such as an M3E segmented stack
 * row or animated connected pill segment) without rebuilding RoundedCornerShape per frame.
 */
@Composable
fun Modifier.focusEmphasisShape(
    focused: Boolean,
    shape: Shape,
    scale: Float = 1.02f,
    ringColor: Color = MaterialTheme.colorScheme.primary,
): Modifier {
    val reduced = LocalReduceMotion.current
    val scaleState = animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = HearthMotion.fastSpatial(reduced),
        label = "focusShapeScale",
    )
    val outlineState = animateColorAsState(
        targetValue = if (focused) ringColor else Color.Transparent,
        animationSpec = HearthMotion.effects(reduced),
        label = "focusShapeOutline",
    )
    return this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .drawWithContent {
            drawContent()
            val c = outlineState.value
            if (c.alpha > 0.005f) {
                val strokePx = 2.5.dp.toPx()
                drawOutline(
                    outline = shape.createOutline(size, layoutDirection, this),
                    color = c,
                    style = Stroke(width = strokePx),
                )
            }
        }
        .padding(2.5.dp)
        .clip(shape)
}

/**
 * Quick expressive press squish + spring release.
 */
@Composable
fun Modifier.pressBounce(
    pulse: Int = 0,
    active: Boolean = true,
    depth: Float = HearthMotion.PressedScale,
): Modifier {
    val reduced = LocalReduceMotion.current
    val scale = remember { Animatable(1f) }
    val release = remember(reduced) { HearthMotion.fastSpatial<Float>(reduced) }
    LaunchedEffect(pulse) {
        if (pulse > 0 && active && !reduced) {
            scale.animateTo(depth, tween(50))
            scale.animateTo(1f, release)
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private val agoDateFormat = ThreadLocal.withInitial { SimpleDateFormat("MMM d", Locale.getDefault()) }

fun formatAgo(timestampMs: Long?): String {
    if (timestampMs == null || timestampMs <= 0L) return "Never"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        diffSec < 86_400L * 30L -> "${diffSec / 86_400L}d ago"
        else -> agoDateFormat.get()?.format(Date(timestampMs)).orEmpty()
    }
}
