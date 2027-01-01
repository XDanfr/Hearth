package cc.xdan.materialtv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap

enum class AppActionId {
    TOGGLE_FAVOURITE,
    TOGGLE_SPOTLIGHT,
    MOVE_LEFT,
    MOVE_RIGHT,
    CHANGE_CATEGORY,
    RENAME,
    TOGGLE_HIDDEN,
    APP_INFO,
    UNINSTALL,
}

data class AppActionItem(
    val id: AppActionId,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val destructive: Boolean = false,
)

fun buildAppActions(app: AppItem, inFavouritesShelf: Boolean): List<AppActionItem> = buildList {
    add(
        AppActionItem(
            id = AppActionId.TOGGLE_FAVOURITE,
            label = if (app.isFavourite) "Remove from Favourites" else "Pin to Favourites",
            icon = if (app.isFavourite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
        ),
    )
    add(
        AppActionItem(
            id = AppActionId.TOGGLE_SPOTLIGHT,
            label = if (app.isSpotlightPinned) "Unpin from Spotlight" else "Pin to Spotlight",
            icon = Icons.Rounded.PushPin,
        ),
    )
    if (inFavouritesShelf && app.isFavourite) {
        add(AppActionItem(AppActionId.MOVE_LEFT, "Move Left", Icons.AutoMirrored.Rounded.ArrowBack))
        add(AppActionItem(AppActionId.MOVE_RIGHT, "Move Right", Icons.AutoMirrored.Rounded.ArrowForward))
    }
    add(
        AppActionItem(
            id = AppActionId.CHANGE_CATEGORY,
            label = "Change Category",
            icon = Icons.Rounded.Category,
            badge = app.displayCategory,
        ),
    )
    add(AppActionItem(AppActionId.RENAME, "Rename", Icons.Rounded.Edit))
    add(
        AppActionItem(
            id = AppActionId.TOGGLE_HIDDEN,
            label = if (app.isHidden) "Unhide" else "Hide",
            icon = if (app.isHidden) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
        ),
    )
    add(AppActionItem(AppActionId.APP_INFO, "App Info", Icons.Rounded.Info))
    add(AppActionItem(AppActionId.UNINSTALL, "Uninstall", Icons.Rounded.DeleteOutline, destructive = true))
}

/**
 * Expressive M3E Segmented App Quick-Actions Sheet:
 * App header with optical nested icon badge + dominant-color tonal accent, followed by a
 * segmented card stack (outer = 26dp / inner = 6dp) with crisp icons and destructive styling.
 */
@Composable
fun AppActionsOverlay(
    appRepo: AppRepository,
    app: AppItem,
    actions: List<AppActionItem>,
    focusIdx: Int,
    onPick: (AppActionItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val icon = rememberAppIcon(appRepo, app)
    val accent = remember(app.dominantColor, cs.primary) {
        app.dominantColor?.let { Color(it) } ?: cs.primary
    }
    val headerBrush = remember(accent, cs.surfaceContainerHigh) {
        Brush.horizontalGradient(
            listOf(
                lerp(cs.surfaceContainerHigh, accent, 0.28f),
                cs.surfaceContainerHigh,
            ),
        )
    }

    AnimatedVisibility(true, enter = fadeIn() + scaleIn(initialScale = 0.95f), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 430.dp, max = 560.dp)
                    .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 53, catchChance = 0.56f)
                    .clickable(enabled = false) {},
                shape = HearthShapes.Dialog,
                color = cs.surfaceContainer,
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // App identity header with optical nested icon container
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .background(headerBrush)
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val iconRadius = remember { HearthShapes.nestedRadius(22.dp, 8.dp) }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(iconRadius))
                                .background(cs.surfaceContainerHighest),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (icon != null) {
                                Image(
                                    bitmap = icon,
                                    contentDescription = app.displayLabel,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                )
                            } else {
                                Text(
                                    text = app.displayLabel.take(2).uppercase(),
                                    style = MaterialTheme.typography.titleLarge.emphasized(200f),
                                    color = cs.primary,
                                )
                            }
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = app.displayLabel,
                                style = MaterialTheme.typography.headlineSmall.emphasized(220f),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TonalBadgePill(
                                    text = app.displayCategory,
                                    containerColor = cs.secondaryContainer,
                                    contentColor = cs.onSecondaryContainer,
                                )
                                if (app.launchCount > 0) {
                                    Text(
                                        text = "${app.launchCount}× · ${formatAgo(app.lastLaunchedAt)}",
                                        style = HearthEmphasizedType.tabularChip,
                                        color = cs.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // Segmented M3E action stack (outer = 26dp / inner = 6dp)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        actions.forEachIndexed { idx, action ->
                            val focused = idx == focusIdx
                            val shape = HearthShapes.segmentedItemShape(idx, actions.size, outer = 24.dp, inner = 6.dp)
                            val bg = when {
                                focused && action.destructive -> cs.errorContainer
                                focused -> cs.primaryContainer
                                else -> cs.surfaceContainerHigh
                            }
                            val fg = when {
                                focused && action.destructive -> cs.onErrorContainer
                                action.destructive -> cs.error
                                focused -> cs.onPrimaryContainer
                                else -> cs.onSurface
                            }
                            val ringColor = if (action.destructive) cs.error else cs.primary

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressBounce(LocalPressPulse.current, focused, depth = 0.97f)
                                    .focusEmphasisShape(focused = focused, shape = shape, scale = 1.02f, ringColor = ringColor)
                                    .clickable { onPick(action) },
                                shape = shape,
                                color = bg,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = null,
                                            tint = if (focused) fg else if (action.destructive) cs.error else cs.primary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Text(
                                            text = action.label,
                                            style = MaterialTheme.typography.titleSmall.flex(
                                                Axes(
                                                    wght = if (focused) 760f else 560f,
                                                    wdth = if (focused) 104f else 98f,
                                                    rond = 100f,
                                                ),
                                            ),
                                            color = fg,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    action.badge?.let { badgeText ->
                                        TonalBadgePill(
                                            text = badgeText,
                                            containerColor = if (focused) cs.primary else cs.surfaceContainerHighest,
                                            contentColor = if (focused) cs.onPrimary else cs.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
