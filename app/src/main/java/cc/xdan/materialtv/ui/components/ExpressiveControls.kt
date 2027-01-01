package cc.xdan.materialtv.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.flex

/**
 * M3 Expressive connected pill/button group segment:
 * Unselected segments nest tightly together (inner = 6.dp), while the selected or focused
 * segment springs smoothly into a full pill (outer = 28.dp).
 */
@Composable
fun ConnectedPillSegment(
    label: String,
    index: Int,
    count: Int,
    selected: Boolean,
    focused: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    countBadge: String? = null,
    outerCorner: Dp = HearthShapes.CornerExtraLarge,
    innerCorner: Dp = 6.dp,
    snowBias: Int = index * 17 + 3,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val corners = HearthShapes.connectedSegmentCorners(
        index = index,
        count = count,
        selected = selected || focused,
        outer = outerCorner,
        inner = innerCorner,
    )
    val ts by animateDpAsState(corners.topStart, HearthMotion.fastSpatial(reduced), label = "segTS")
    val te by animateDpAsState(corners.topEnd, HearthMotion.fastSpatial(reduced), label = "segTE")
    val be by animateDpAsState(corners.bottomEnd, HearthMotion.fastSpatial(reduced), label = "segBE")
    val bs by animateDpAsState(corners.bottomStart, HearthMotion.fastSpatial(reduced), label = "segBS")
    val shape = RoundedCornerShape(topStart = ts, topEnd = te, bottomEnd = be, bottomStart = bs)

    val containerColor by animateColorAsState(
        targetValue = when {
            focused && selected -> cs.primary
            focused -> cs.primaryContainer
            selected -> cs.secondaryContainer
            else -> cs.surfaceContainerHigh.copy(alpha = 0.82f)
        },
        animationSpec = HearthMotion.effects(reduced),
        label = "segBg",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            focused && selected -> cs.onPrimary
            focused -> cs.onPrimaryContainer
            selected -> cs.onSecondaryContainer
            else -> cs.onSurfaceVariant
        },
        animationSpec = HearthMotion.effects(reduced),
        label = "segFg",
    )

    Row(
        modifier = modifier
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasisShape(focused = focused, shape = shape, scale = 1.05f)
            .clip(shape)
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(17.dp),
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.flex(
                Axes(
                    wght = if (selected || focused) 760f else 520f,
                    wdth = if (selected || focused) 106f else 96f,
                    rond = if (selected || focused) 100f else 50f,
                ),
            ),
            color = contentColor,
            maxLines = 1,
        )
        if (countBadge != null) {
            Text(
                text = countBadge,
                style = HearthEmphasizedType.tabularChip,
                color = contentColor.copy(alpha = 0.78f),
                maxLines = 1,
            )
        }
    }
}

/**
 * Zero-allocation organic M3 Expressive polygon icon medallion (using cached [HearthOrganicShapes]).
 */
@Composable
fun OrganicIconBadge(
    icon: ImageVector,
    shape: Shape,
    containerColor: Color,
    iconTint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    iconSize: Dp = 19.dp,
    contentDescription: String? = null,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(containerColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/** Compact tonal metadata pill (category, status, or tabular count). */
@Composable
fun TonalBadgePill(
    text: String,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tabular: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = HearthShapes.Pill,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (icon != null) {
                Icon(icon, null, tint = contentColor, modifier = Modifier.size(14.dp))
            }
            Text(
                text = text,
                style = if (tabular) HearthEmphasizedType.tabularChip else MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}
