package cc.xdan.materialtv.ui.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.IntOffset

val LocalReduceMotion = compositionLocalOf { false }
val LocalIsDarkTheme = compositionLocalOf { true }

/**
 * Tempo-grade Material 3 Expressive motion spring vocabulary tuned for 10-foot TV UI.
 * Compose automatically scales spring durations by the system animator duration scale,
 * and [reduced] clamps bounce/overshoot for users with Reduce Motion enabled.
 */
object HearthMotion {
    /** Quick tactile springs: D-pad focus scale, connected pill morphs, chips, badges. */
    fun <T> fastSpatial(reduced: Boolean = false): FiniteAnimationSpec<T> = if (reduced) {
        spring(dampingRatio = 1f, stiffness = 2000f)
    } else {
        spring(dampingRatio = 0.6f, stiffness = 800f)
    }

    /** Default spatial springs: expanding app cards, shelf item shifts, sheets. */
    fun <T> spatial(reduced: Boolean = false): FiniteAnimationSpec<T> = if (reduced) {
        spring(dampingRatio = 1f, stiffness = 1400f)
    } else {
        spring(dampingRatio = 0.8f, stiffness = 380f)
    }

    /** Large spatial sweeps: Spotlight carousel, tab transitions, hero layout shifts. */
    fun <T> slowSpatial(reduced: Boolean = false): FiniteAnimationSpec<T> = if (reduced) {
        spring(dampingRatio = 1f, stiffness = 900f)
    } else {
        spring(dampingRatio = 0.8f, stiffness = 200f)
    }

    /** Colour, glow, and opacity transitions — critically damped (1.0) so colour never overshoots. */
    fun <T> effects(reduced: Boolean = false): FiniteAnimationSpec<T> = if (reduced) {
        snap()
    } else {
        spring(dampingRatio = 1f, stiffness = 1600f)
    }

    /** Short exit fades so incoming TV destinations appear crisply with no empty gap. */
    fun <T> exit(): FiniteAnimationSpec<T> = tween(durationMillis = 120)

    /** Slide spring for horizontal/vertical AnimatedContent transitions. */
    fun slide(reduced: Boolean = false): FiniteAnimationSpec<IntOffset> = spatial(reduced)

    const val PressedScale = 0.94f
}
