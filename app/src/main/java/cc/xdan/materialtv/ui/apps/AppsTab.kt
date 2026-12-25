package cc.xdan.materialtv.ui.apps

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.components.rememberAppBanner
import cc.xdan.materialtv.ui.components.rememberAppIcon
import cc.xdan.materialtv.ui.components.tonalBackdropColors
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap

enum class AppFilter(val label: String) {
    ALL("All"),
    FAVOURITES("Favourites"),
    VIDEO("Video"),
    GAMES("Games"),
    MUSIC("Music"),
    OTHER("Other"),
    HIDDEN("Hidden"),
}

@Composable
fun AppsTab(
    appRepo: AppRepository,
    filters: List<AppFilter>,
    filterIdx: Int,
    filterRowFocus: Boolean,
    filterFocusIdx: Int,
    apps: List<AppItem>,
    gridIdx: Int,
    active: Boolean,
    onCols: (Int) -> Unit,
    onFilterClick: (Int) -> Unit,
    onAppClick: (Int) -> Unit,
) {
    val filterListState = rememberLazyListState()
    LaunchedEffect(filterRowFocus, filterFocusIdx, filters.size) {
        if (filterRowFocus && filterFocusIdx in filters.indices) {
            filterListState.animateScrollToItem(filterFocusIdx)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyRow(
            state = filterListState,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 14.dp),
            contentPadding = PaddingValues(horizontal = 48.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            lazyRowItemsIndexed(filters, key = { _, f -> f.name }) { idx, filter ->
                val sel = idx == filterIdx
                val focused = active && filterRowFocus && idx == filterFocusIdx
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        sel -> MaterialTheme.colorScheme.secondaryContainer
                        focused -> MaterialTheme.colorScheme.surfaceContainerHighest
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
                    },
                    modifier = Modifier
                        .pressBounce(LocalPressPulse.current, focused)
                        .focusEmphasis(focused, baseCorner = 50.dp, focusedCorner = 50.dp, scale = 1.07f)
                        .seasonalSnowCap(
                            cornerInset = 14.dp,
                            maxHeight = 3.8.dp,
                            shedVersion = if (focused) LocalPressPulse.current else 0,
                            seedBias = filter.ordinal * 23 + 11,
                            catchChance = 0.50f,
                        )
                        .clickable { onFilterClick(idx) },
                ) {
                    Text(
                        text = filter.label,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.titleSmall.flex(
                            Axes(
                                wght = if (sel || focused) 740f else 500f,
                                wdth = if (sel || focused) 104f else 94f,
                                rond = if (sel || focused) 100f else 40f,
                            ),
                        ),
                        color = if (sel) MaterialTheme.colorScheme.onSecondaryContainer else if (focused) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item(key = "appCount") {
                Text(
                    text = "${apps.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }

        if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No apps",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return
        }

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val cols = (maxWidth / 210.dp).toInt().coerceIn(3, 6)
            LaunchedEffect(cols) { onCols(cols) }
            val state = rememberLazyGridState()
            LaunchedEffect(gridIdx, filterRowFocus) {
                if (!filterRowFocus && gridIdx in apps.indices) {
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
                itemsIndexed(apps, key = { _, a -> a.packageName }) { i, app ->
                    AppGridCard(
                        appRepo = appRepo,
                        app = app,
                        focused = active && !filterRowFocus && i == gridIdx,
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
    val banner = rememberAppBanner(appRepo, app, load = true)
    val icon = rememberAppIcon(appRepo, app)
    val bgColors = tonalBackdropColors(
        app.dominantColor,
        MaterialTheme.colorScheme.surfaceContainerHigh,
        MaterialTheme.colorScheme.primary,
    )
    Box(
        modifier = Modifier
            .aspectRatio(16f / 9f)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, baseCorner = 18.dp, focusedCorner = 26.dp, scale = 1.07f)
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
                .background(Brush.linearGradient(bgColors)),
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
                                .clip(RoundedCornerShape(14.dp)),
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
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        modifier = Modifier.size(13.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
