package cc.xdan.materialtv.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed as lazyRowItemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.AppSortOrder
import cc.xdan.materialtv.ui.components.ConnectedPillSegment
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.OrganicIconBadge
import cc.xdan.materialtv.ui.components.TonalBadgePill
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.components.rememberAppBanner
import cc.xdan.materialtv.ui.components.rememberAppIcon
import cc.xdan.materialtv.ui.components.tonalBackdropColors
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthOrganicShapes
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap

enum class AppFilter(val label: String) {
    ALL("All"),
    FAVOURITES("Favourites"),
    VIDEO("Streaming"),
    GAMES("Games"),
    MUSIC("Music"),
    OTHER("Utilities"),
    HIDDEN("Hidden"),
}

/**
 * Expressive App Drawer with D-pad navigable Connected Category Pills, Sort toggle,
 * Instant Search shortcut, and crisp 16:9 app cards.
 *
 * Toolbar focus slots when [toolbarFocused] is true:
 * - `0..filters.lastIndex` -> Category pills
 * - `filters.size` -> Sort pill
 * - `filters.size + 1` -> Search pill
 */
@Composable
fun AppsTab(
    appRepo: AppRepository,
    filters: List<AppFilter>,
    filterIdx: Int,
    sortOrder: AppSortOrder,
    apps: List<AppItem>,
    gridIdx: Int,
    toolbarFocused: Boolean,
    toolbarFocusIdx: Int,
    active: Boolean,
    onCols: (Int) -> Unit,
    onFilterClick: (Int) -> Unit,
    onCycleSort: () -> Unit,
    onOpenSearch: () -> Unit,
    onAppClick: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val filterRowState = rememberLazyListState()
    LaunchedEffect(toolbarFocused, toolbarFocusIdx, filterIdx) {
        val target = if (toolbarFocused && toolbarFocusIdx in filters.indices) toolbarFocusIdx else filterIdx
        if (target in filters.indices) {
            filterRowState.animateScrollToItem((target - 1).coerceAtLeast(0))
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, end = 48.dp, top = 4.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Connected M3E Category Pill Group — takes full available width before Sort/Search
            Surface(
                shape = HearthShapes.Pill,
                color = cs.surfaceContainer.copy(alpha = 0.72f),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .padding(end = 12.dp),
            ) {
                LazyRow(
                    state = filterRowState,
                    contentPadding = PaddingValues(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    lazyRowItemsIndexed(
                        items = filters,
                        key = { _, f -> f.name },
                        contentType = { _, _ -> "filterPill" },
                    ) { idx, filter ->
                        val sel = idx == filterIdx
                        val focused = active && toolbarFocused && toolbarFocusIdx == idx
                        ConnectedPillSegment(
                            label = filter.label,
                            index = idx,
                            count = filters.size,
                            selected = sel,
                            focused = focused,
                            countBadge = if (sel) "${apps.size}" else null,
                            onClick = { onFilterClick(idx) },
                            snowBias = idx * 13 + 7,
                        )
                    }
                }
            }

            // Connected Sort + Search Utility Pills
            Surface(
                shape = HearthShapes.Pill,
                color = cs.surfaceContainer.copy(alpha = 0.72f),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConnectedPillSegment(
                        label = sortOrder.label,
                        leadingIcon = Icons.AutoMirrored.Rounded.Sort,
                        index = 0,
                        count = 2,
                        selected = sortOrder != AppSortOrder.ALPHA,
                        focused = active && toolbarFocused && toolbarFocusIdx == filters.size,
                        onClick = onCycleSort,
                        snowBias = 91,
                    )
                    ConnectedPillSegment(
                        label = "Search",
                        leadingIcon = Icons.Rounded.Search,
                        index = 1,
                        count = 2,
                        selected = false,
                        focused = active && toolbarFocused && toolbarFocusIdx == filters.size + 1,
                        onClick = onOpenSearch,
                        snowBias = 97,
                    )
                }
            }
        }

        if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OrganicIconBadge(
                        icon = Icons.Rounded.Apps,
                        shape = HearthOrganicShapes.Clover4Leaf,
                        containerColor = cs.secondaryContainer,
                        iconTint = cs.onSecondaryContainer,
                        size = 64.dp,
                        iconSize = 30.dp,
                    )
                    Text(
                        text = "No apps in ${filters.getOrElse(filterIdx) { AppFilter.ALL }.label}",
                        style = MaterialTheme.typography.headlineSmall.emphasized(180f),
                        color = cs.onSurface,
                    )
                    TonalBadgePill(
                        text = "Switch category or press Search",
                        containerColor = cs.surfaceContainerHigh,
                        contentColor = cs.onSurfaceVariant,
                    )
                }
            }
            return
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cols = (maxWidth / 210.dp).toInt().coerceIn(3, 6)
            LaunchedEffect(cols) { onCols(cols) }
            val state = rememberLazyGridState()
            LaunchedEffect(gridIdx, toolbarFocused) {
                if (!toolbarFocused && gridIdx in apps.indices) {
                    state.animateScrollToItem(gridIdx)
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(cols),
                state = state,
                contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 12.dp, bottom = 52.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                itemsIndexed(
                    items = apps,
                    key = { _, a -> a.packageName },
                    contentType = { _, a -> if (a.hasBanner) "bannerGridApp" else "iconGridApp" },
                ) { i, app ->
                    AppGridCard(
                        appRepo = appRepo,
                        app = app,
                        focused = active && !toolbarFocused && i == gridIdx,
                        onClick = { onAppClick(i) },
                    )
                }
            }
        }
    }
}

@Composable
private fun AppGridCard(
    appRepo: AppRepository,
    app: AppItem,
    focused: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val banner = rememberAppBanner(appRepo, app, load = true)
    val icon = rememberAppIcon(appRepo, app)
    val bgBrush = remember(app.dominantColor, cs.surfaceContainerHigh, cs.primary) {
        Brush.linearGradient(
            tonalBackdropColors(app.dominantColor, cs.surfaceContainerHigh, cs.primary),
        )
    }
    val iconShape = remember { RoundedCornerShape(HearthShapes.nestedRadius(24.dp, 10.dp)) }

    Box(
        modifier = Modifier
            .aspectRatio(16f / 9f)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, baseCorner = HearthShapes.CornerLargeIncreased, focusedCorner = 26.dp, scale = 1.07f)
            .seasonalSnowCap(
                cornerInset = 18.dp,
                maxHeight = 4.4.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = app.packageName.hashCode(),
                catchChance = 0.52f,
            )
            .clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgBrush),
        ) {
            if (banner != null) {
                Image(
                    bitmap = banner,
                    contentDescription = app.displayLabel,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (icon != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = app.displayLabel,
                            modifier = Modifier
                                .size(54.dp)
                                .clip(iconShape),
                            contentScale = ContentScale.Fit,
                        )
                    } else {
                        Text(
                            text = app.displayLabel.take(2).uppercase(),
                            style = MaterialTheme.typography.headlineSmall.emphasized(200f),
                            color = Color.White,
                        )
                    }
                }
                Text(
                    text = app.displayLabel,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.labelLarge.flex(Axes(wght = 700f, wdth = 100f, rond = 90f)),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (app.isFavourite) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp)
                        .size(24.dp)
                        .clip(HearthOrganicShapes.SoftBurst)
                        .background(Color.Black.copy(alpha = 0.50f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = cs.primary,
                    )
                }
            }
        }
    }
}
