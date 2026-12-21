package cc.xdan.materialtv.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Bumped on remote/keyboard confirm so the focused control plays a press bounce. */
val LocalPressPulse = compositionLocalOf { 0 }

/** Delay before leaving the screen on confirm so the bounce is visible. */
const val PRESS_DELAY_MS = 100L

/**
 * Lightweight 60fps focus emphasis tuned for Mali-G31 Google TV GPUs:
 * - Static remembered RoundedCornerShape (no per-frame stencil mask regeneration)
 * - Constant 3.dp padding (no per-frame measure/layout passes)
 * - Direct GPU transform scale via graphicsLayer
 */
@Composable
fun Modifier.focusEmphasis(
    focused: Boolean,
    baseCorner: Dp = 16.dp,
    focusedCorner: Dp = 26.dp,
    scale: Float = 1.05f,
): Modifier {
    val s by animateFloatAsState(
        targetValue = if (focused) scale else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "focusScale",
    )
    val outerShape = remember(focusedCorner) { RoundedCornerShape(focusedCorner) }
    val innerShape = remember(focusedCorner) { RoundedCornerShape((focusedCorner - 3.dp).coerceAtLeast(0.dp)) }
    val outline = if (focused) MaterialTheme.colorScheme.primary else Color.Transparent
    return this
        .graphicsLayer {
            scaleX = s
            scaleY = s
        }
        .border(3.dp, outline, outerShape)
        .padding(3.dp)
        .clip(innerShape)
}

/**
 * Quick press squish + crisp release.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun Modifier.pressBounce(
    pulse: Int = 0,
    active: Boolean = true,
    depth: Float = 0.92f,
): Modifier {
    val scale = remember { Animatable(1f) }
    val release = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(pulse) {
        if (pulse > 0 && active) {
            scale.animateTo(depth, tween(55))
            scale.animateTo(1f, release)
        }
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

fun formatAgo(timestampMs: Long?): String {
    if (timestampMs == null || timestampMs <= 0L) return "Never"
    val diffSec = ((System.currentTimeMillis() - timestampMs) / 1000L).coerceAtLeast(0L)
    return when {
        diffSec < 60L -> "Just now"
        diffSec < 3600L -> "${diffSec / 60L}m ago"
        diffSec < 86_400L -> "${diffSec / 3600L}h ago"
        diffSec < 86_400L * 30L -> "${diffSec / 86_400L}d ago"
        else -> java.text.SimpleDateFormat("MMM d", java.util.Locale.getDefault()).format(java.util.Date(timestampMs))
    }
}
