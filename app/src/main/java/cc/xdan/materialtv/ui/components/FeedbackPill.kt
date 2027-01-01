package cc.xdan.materialtv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthOrganicShapes
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.flex
import kotlinx.coroutines.delay

const val DEFAULT_FEEDBACK_DURATION_MS = 2200L

enum class FeedbackTone {
    PRIMARY,
    SECONDARY,
    TERTIARY,
    WARNING,
}

enum class FeedbackIcon {
    FAVOURITE,
    UNFAVOURITE,
    PIN,
    UNPIN,
    HIDE,
    UNHIDE,
    MOVE,
    CATEGORY,
    PALETTE,
    WIDGET,
    REFRESH,
    CHECK,
}

@Immutable
data class FeedbackMessage(
    val id: Long,
    val title: String,
    val detail: String? = null,
    val icon: FeedbackIcon = FeedbackIcon.CHECK,
    val tone: FeedbackTone = FeedbackTone.PRIMARY,
    val durationMs: Long = DEFAULT_FEEDBACK_DURATION_MS,
)

/**
 * Pure message builders for Hearth's expressive feedback pill so copy, icon, and tone stay
 * consistent across Home, Apps, Widgets, and Settings.
 */
object FeedbackMessages {
    fun favouriteToggled(appLabel: String, nowFavourite: Boolean, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = if (nowFavourite) "Pinned to Favourites" else "Removed from Favourites",
            detail = appLabel,
            icon = if (nowFavourite) FeedbackIcon.FAVOURITE else FeedbackIcon.UNFAVOURITE,
            tone = if (nowFavourite) FeedbackTone.PRIMARY else FeedbackTone.SECONDARY,
        )

    fun spotlightToggled(appLabel: String, nowPinned: Boolean, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = if (nowPinned) "Pinned to Spotlight" else "Unpinned from Spotlight",
            detail = appLabel,
            icon = if (nowPinned) FeedbackIcon.PIN else FeedbackIcon.UNPIN,
            tone = if (nowPinned) FeedbackTone.PRIMARY else FeedbackTone.SECONDARY,
        )

    fun hiddenToggled(appLabel: String, nowHidden: Boolean, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = if (nowHidden) "App hidden" else "App restored",
            detail = appLabel,
            icon = if (nowHidden) FeedbackIcon.HIDE else FeedbackIcon.UNHIDE,
            tone = if (nowHidden) FeedbackTone.WARNING else FeedbackTone.PRIMARY,
        )

    fun appMoved(appLabel: String, movedLeft: Boolean, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = if (movedLeft) "Moved left" else "Moved right",
            detail = appLabel,
            icon = FeedbackIcon.MOVE,
            tone = FeedbackTone.SECONDARY,
        )

    fun categoryChanged(appLabel: String, categoryLabel: String, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = "Category · $categoryLabel",
            detail = appLabel,
            icon = FeedbackIcon.CATEGORY,
            tone = FeedbackTone.TERTIARY,
        )

    fun paletteChanged(paletteName: String, isDynamic: Boolean, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = "Palette · $paletteName",
            detail = if (isDynamic) "Adapts to focus" else "Applied",
            icon = FeedbackIcon.PALETTE,
            tone = FeedbackTone.PRIMARY,
        )

    fun widgetPinToggled(widgetTitle: String, nowPinned: Boolean, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = if (nowPinned) "Pinned to Home" else "Unpinned from Home",
            detail = widgetTitle,
            icon = FeedbackIcon.WIDGET,
            tone = if (nowPinned) FeedbackTone.PRIMARY else FeedbackTone.SECONDARY,
        )

    fun homeWidgetsShelfToggled(visible: Boolean, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = if (visible) "Widgets shelf shown" else "Widgets shelf hidden",
            detail = "Home",
            icon = FeedbackIcon.WIDGET,
            tone = if (visible) FeedbackTone.PRIMARY else FeedbackTone.SECONDARY,
        )

    fun refreshed(label: String, id: Long = nextId()): FeedbackMessage =
        FeedbackMessage(
            id = id,
            title = "Refreshed",
            detail = label,
            icon = FeedbackIcon.REFRESH,
            tone = FeedbackTone.TERTIARY,
        )

    private var counter = 0L
    private fun nextId(): Long = ++counter
}

/**
 * Sleek M3 Expressive bottom-center floating status pill:
 * - Fast spatial spring slide-in + organic `MaterialShapes` icon badge
 * - Auto-dismisses after [FeedbackMessage.durationMs] (default 2.2s)
 * - Reduced-motion safe (replaces spring slide/scale with instant fade)
 */
@Composable
fun ExpressiveFeedbackPill(
    message: FeedbackMessage?,
    onDismiss: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current

    // Keep last non-null content during exit animation so pill text never snaps blank mid-fade.
    var rendered by remember { mutableStateOf(message) }
    if (message != null) {
        rendered = message
    }

    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        delay(current.durationMs)
        onDismiss(current.id)
    }

    val enter = if (reduced) {
        fadeIn(HearthMotion.effects(reduced = true))
    } else {
        fadeIn(HearthMotion.effects(reduced = false)) +
            slideInVertically(HearthMotion.fastSpatial(reduced = false)) { it } +
            scaleIn(HearthMotion.fastSpatial(reduced = false), initialScale = 0.92f)
    }
    val exit = if (reduced) {
        fadeOut(HearthMotion.effects(reduced = true))
    } else {
        fadeOut(HearthMotion.exit()) +
            slideOutVertically(HearthMotion.exit()) { it / 2 }
    }

    AnimatedVisibility(
        visible = message != null,
        modifier = modifier,
        enter = enter,
        exit = exit,
    ) {
        val active = rendered ?: return@AnimatedVisibility
        val (badgeBg, badgeFg, accent) = when (active.tone) {
            FeedbackTone.PRIMARY -> Triple(cs.primary, cs.onPrimary, cs.primary)
            FeedbackTone.SECONDARY -> Triple(cs.secondaryContainer, cs.onSecondaryContainer, cs.secondary)
            FeedbackTone.TERTIARY -> Triple(cs.tertiary, cs.onTertiary, cs.tertiary)
            FeedbackTone.WARNING -> Triple(cs.errorContainer, cs.onErrorContainer, cs.error)
        }
        val pillBg = lerp(cs.surfaceContainerHighest, accent, 0.16f)

        Surface(
            modifier = Modifier
                .widthIn(min = 240.dp, max = 560.dp)
                .border(1.5.dp, accent.copy(alpha = 0.42f), HearthShapes.Pill),
            shape = HearthShapes.Pill,
            color = pillBg,
            tonalElevation = 10.dp,
            shadowElevation = 12.dp,
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 20.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OrganicIconBadge(
                    icon = iconVectorFor(active.icon),
                    shape = organicBadgeShapeFor(active.icon),
                    containerColor = badgeBg,
                    iconTint = badgeFg,
                    size = 34.dp,
                    iconSize = 18.dp,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = active.title,
                        style = MaterialTheme.typography.titleSmall.flex(
                            Axes(wght = 740f, wdth = 102f, rond = 100f),
                        ),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    active.detail?.takeIf { it.isNotBlank() }?.let { detail ->
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.titleSmall,
                            color = cs.onSurfaceVariant.copy(alpha = 0.65f),
                        )
                        Text(
                            text = detail,
                            style = MaterialTheme.typography.bodyMedium.flex(Axes(wght = 540f, rond = 80f)),
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun iconVectorFor(icon: FeedbackIcon): ImageVector = when (icon) {
    FeedbackIcon.FAVOURITE -> Icons.Rounded.Favorite
    FeedbackIcon.UNFAVOURITE -> Icons.Rounded.FavoriteBorder
    FeedbackIcon.PIN -> Icons.Rounded.PushPin
    FeedbackIcon.UNPIN -> Icons.Rounded.PushPin
    FeedbackIcon.HIDE -> Icons.Rounded.VisibilityOff
    FeedbackIcon.UNHIDE -> Icons.Rounded.Visibility
    FeedbackIcon.MOVE -> Icons.AutoMirrored.Rounded.CompareArrows
    FeedbackIcon.CATEGORY -> Icons.Rounded.Category
    FeedbackIcon.PALETTE -> Icons.Rounded.Palette
    FeedbackIcon.WIDGET -> Icons.Rounded.Widgets
    FeedbackIcon.REFRESH -> Icons.Rounded.Refresh
    FeedbackIcon.CHECK -> Icons.Rounded.Check
}

@Composable
private fun organicBadgeShapeFor(icon: FeedbackIcon): Shape = when (icon) {
    FeedbackIcon.FAVOURITE, FeedbackIcon.UNFAVOURITE -> HearthOrganicShapes.SoftBurst
    FeedbackIcon.PALETTE -> HearthOrganicShapes.Sunny
    FeedbackIcon.CATEGORY -> HearthOrganicShapes.Clover4Leaf
    FeedbackIcon.WIDGET -> HearthOrganicShapes.Cookie9Sided
    FeedbackIcon.MOVE -> HearthOrganicShapes.Gem
    FeedbackIcon.HIDE, FeedbackIcon.UNHIDE -> HearthOrganicShapes.Cookie6Sided
    else -> HearthOrganicShapes.Cookie7Sided
}
