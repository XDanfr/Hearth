package cc.xdan.materialtv.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Shapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Full 10-step Material 3 Expressive corner radius scale plus optical nested radii,
 * segmented container stacks (outer = 26dp / inner = 6dp), and connected pill groups.
 */
object HearthShapes {
    val CornerNone: Dp = 0.dp
    val CornerExtraSmall: Dp = 4.dp
    val CornerSmall: Dp = 8.dp
    val CornerMedium: Dp = 12.dp
    val CornerLarge: Dp = 16.dp
    val CornerLargeIncreased: Dp = 20.dp
    val CornerExtraLarge: Dp = 28.dp
    val CornerExtraLargeIncreased: Dp = 32.dp
    val CornerExtraExtraLarge: Dp = 48.dp
    val CornerFull: Dp = 100.dp

    val Pill: RoundedCornerShape = RoundedCornerShape(percent = 50)
    val Dialog: RoundedCornerShape = RoundedCornerShape(CornerExtraLargeIncreased)
    val CardDefault: RoundedCornerShape = RoundedCornerShape(CornerLargeIncreased)
    val CardFocused: RoundedCornerShape = RoundedCornerShape(26.dp)
    val CardHero: RoundedCornerShape = RoundedCornerShape(CornerExtraLarge)

    // Pre-cached segmented stack shapes for the standard 26dp / 6dp M3E pair to avoid per-recomposition allocations.
    private val segSingleDefault = RoundedCornerShape(26.dp)
    private val segTopDefault = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    private val segMiddleDefault = RoundedCornerShape(6.dp)
    private val segBottomDefault = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp)

    /** Mandatory optical roundness for nested rounded containers: inner = outer − padding. */
    fun nestedRadius(outer: Dp, padding: Dp): Dp = (outer - padding).coerceAtLeast(CornerSmall)

    /**
     * Corner shape for rows inside a vertically stacked segmented card group.
     * Outer ends get [outer] radius while interior seams tighten to [inner].
     */
    fun segmentedItemShape(
        index: Int,
        count: Int,
        outer: Dp = 26.dp,
        inner: Dp = 6.dp,
    ): RoundedCornerShape {
        if (outer == 26.dp && inner == 6.dp) {
            return when {
                count <= 1 -> segSingleDefault
                index <= 0 -> segTopDefault
                index >= count - 1 -> segBottomDefault
                else -> segMiddleDefault
            }
        }
        return when {
            count <= 1 -> RoundedCornerShape(outer)
            index <= 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
            index >= count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
            else -> RoundedCornerShape(inner)
        }
    }

    /**
     * Target corner radii for an M3 Expressive connected button/pill group segment.
     * Selected or focused segments morph into a full pill ([outer]).
     */
    data class SegmentCorners(
        val topStart: Dp,
        val topEnd: Dp,
        val bottomEnd: Dp,
        val bottomStart: Dp,
    )

    fun connectedSegmentCorners(
        index: Int,
        count: Int,
        selected: Boolean,
        outer: Dp = 28.dp,
        inner: Dp = 6.dp,
    ): SegmentCorners = when {
        selected || count <= 1 -> SegmentCorners(outer, outer, outer, outer)
        index <= 0 -> SegmentCorners(outer, inner, inner, outer)
        index >= count - 1 -> SegmentCorners(inner, outer, outer, inner)
        else -> SegmentCorners(inner, inner, inner, inner)
    }

    fun expressiveShapes(calm: Boolean = false): Shapes = if (!calm) {
        Shapes(
            extraSmall = RoundedCornerShape(CornerSmall),
            small = RoundedCornerShape(CornerMedium),
            medium = RoundedCornerShape(CornerLargeIncreased),
            large = RoundedCornerShape(CornerExtraLarge),
            extraLarge = RoundedCornerShape(CornerExtraLargeIncreased),
        )
    } else {
        Shapes(
            extraSmall = RoundedCornerShape(CornerExtraSmall),
            small = RoundedCornerShape(CornerSmall),
            medium = RoundedCornerShape(CornerMedium),
            large = RoundedCornerShape(CornerLarge),
            extraLarge = RoundedCornerShape(24.dp),
        )
    }
}

/**
 * Cached zero-allocation organic Material 3 Expressive polygon shapes for decorative badges,
 * widget icon medallions, clock status emblems, and empty-state graphics.
 * Never apply organic polygons to text-heavy app cards so TV legibility remains crisp.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object HearthOrganicShapes {
    val SoftBurst: Shape @Composable get() = MaterialShapes.SoftBurst.toShape()
    val Clover4Leaf: Shape @Composable get() = MaterialShapes.Clover4Leaf.toShape()
    val Cookie6Sided: Shape @Composable get() = MaterialShapes.Cookie6Sided.toShape()
    val Cookie7Sided: Shape @Composable get() = MaterialShapes.Cookie7Sided.toShape()
    val Cookie9Sided: Shape @Composable get() = MaterialShapes.Cookie9Sided.toShape()
    val Sunny: Shape @Composable get() = MaterialShapes.Sunny.toShape()
    val Gem: Shape @Composable get() = MaterialShapes.Gem.toShape()
    val Arch: Shape @Composable get() = MaterialShapes.Arch.toShape()
    val Pill: Shape @Composable get() = MaterialShapes.Pill.toShape()
}
