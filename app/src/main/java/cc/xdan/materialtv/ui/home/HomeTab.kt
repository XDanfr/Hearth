package cc.xdan.materialtv.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.HomeShelf
import cc.xdan.materialtv.data.SpotlightEntry
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.reactive
import kotlinx.coroutines.delay

@Composable
fun HomeTab(
    appRepo: AppRepository,
    shelves: List<HomeShelf>,
    spotlight: List<SpotlightEntry>,
    row: Int,
    cols: Map<Int, Int>,
    spotIdx: Int,
    contentFocus: Boolean,
    settings: LauncherSettings,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
    onSpotClick: (Int) -> Unit,
    onShelfItemClick: (Int, Int) -> Unit,
) {
    val focusedApp: AppItem? = when (val shelf = shelves.getOrNull(row)) {
        is HomeShelf.Apps -> shelf.apps.getOrNull((cols[row] ?: 0).coerceIn(0, (shelf.apps.size - 1).coerceAtLeast(0)))
        else -> null
    }
    val focusedWatch: WatchNextItem? = when (val shelf = shelves.getOrNull(row)) {
        is HomeShelf.ContinueWatching -> shelf.items.getOrNull((cols[row] ?: 0).coerceIn(0, (shelf.items.size - 1).coerceAtLeast(0)))
        else -> null
    }
    val focusedWidget: WidgetKind? = when (val shelf = shelves.getOrNull(row)) {
        is HomeShelf.Widgets -> shelf.kinds.getOrNull((cols[row] ?: 0).coerceIn(0, (shelf.kinds.size - 1).coerceAtLeast(0)))
        else -> null
    }

    val isWatchSpotlight = remember(spotlight) {
        spotlight.isNotEmpty() && spotlight.all { it is SpotlightEntry.Watch }
    }
    val watchSpotlightItems = remember(spotlight) {
        spotlight.filterIsInstance<SpotlightEntry.Watch>().map { it.item }
    }
    val appSpotlightItems = remember(spotlight) {
        spotlight.filterIsInstance<SpotlightEntry.App>().map { it.item }
    }
    val sizeScale = settings.cardSize.scale

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val compactHeight = maxHeight < 460.dp
        val spotCardHeight = if (compactHeight) {
            (148f * sizeScale).coerceAtMost((maxHeight.value * 0.30f).coerceAtLeast(88f))
        } else {
            148f * sizeScale
        }
        val heroWeight = when {
            spotlight.isEmpty() -> if (compactHeight) 0.32f else 0.34f
            isWatchSpotlight -> if (compactHeight) 0.50f else 0.45f
            else -> if (compactHeight) 0.52f else 0.39f
        }
        Column(Modifier.fillMaxSize()) {
            // Top Hero Area: featured Continue Watching carousel OR Spotlight app row / HeroInfo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(heroWeight),
                contentAlignment = Alignment.BottomStart,
            ) {
                when {
                    spotlight.isNotEmpty() && (row == -1 || !contentFocus) -> {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Bottom) {
                            if (settings.showGreeting) {
                                GreetingLine(
                                    settings.userName,
                                    Modifier.padding(
                                        start = 48.dp,
                                        end = 48.dp,
                                        top = 2.dp,
                                        bottom = if (compactHeight) 4.dp else 10.dp,
                                    ),
                                )
                            }
                            if (isWatchSpotlight) {
                                Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 48.dp)) {
                                    WatchSpotlightCarousel(
                                        items = watchSpotlightItems,
                                        index = spotIdx.coerceIn(0, watchSpotlightItems.lastIndex.coerceAtLeast(0)),
                                        focused = row == -1 && contentFocus,
                                        onPick = onSpotClick,
                                    )
                                }
                            } else {
                                val spotState = rememberLazyListState()
                                LaunchedEffect(spotIdx, appSpotlightItems.size) {
                                    if (appSpotlightItems.isEmpty()) return@LaunchedEffect
                                    val isLast = spotIdx >= appSpotlightItems.lastIndex
                                    spotState.animateScrollToItem(if (isLast) spotIdx else (spotIdx - 1).coerceAtLeast(0))
                                    if (isLast) {
                                        delay(160L)
                                        spotState.animateScrollToItem(spotIdx)
                                    }
                                }
                                LazyRow(
                                    state = spotState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = (spotCardHeight + 16f).dp)
                                        .padding(bottom = if (compactHeight) 4.dp else 10.dp),
                                    contentPadding = PaddingValues(
                                        horizontal = 48.dp,
                                        vertical = if (compactHeight) 6.dp else 10.dp,
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                                ) {
                                    itemsIndexed(
                                        items = appSpotlightItems,
                                        key = { _, a -> a.packageName },
                                        contentType = { _, _ -> "spotlightApp" },
                                    ) { i, app ->
                                        ExpandingAppCard(
                                            appRepo = appRepo,
                                            app = app,
                                            rowActive = row == -1 && contentFocus,
                                            focused = row == -1 && contentFocus && i == spotIdx,
                                            style = settings.shelfCardStyle,
                                            baseHeightDp = spotCardHeight,
                                            inactiveHeightDp = spotCardHeight,
                                            onClick = { onSpotClick(i) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    focusedWatch != null -> Box(Modifier.padding(horizontal = 48.dp)) { WatchHeroInfo(focusedWatch) }
                    focusedApp != null -> Box(Modifier.padding(horizontal = 48.dp)) { AppHeroInfo(appRepo, focusedApp) }
                    focusedWidget != null -> Box(Modifier.padding(horizontal = 48.dp)) { WidgetHeroInfo(focusedWidget, systemSnapshot, weather) }
                    settings.showGreeting -> GreetingLine(
                        settings.userName,
                        Modifier.padding(start = 48.dp, end = 48.dp, bottom = 18.dp),
                    )
                }
            }

        // Bottom Shelves
        val listState = rememberLazyListState()
        LaunchedEffect(row) {
            listState.animateScrollToItem(row.coerceAtLeast(0))
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f - heroWeight),
            state = listState,
            contentPadding = PaddingValues(top = 4.dp, bottom = 52.dp),
        ) {
            itemsIndexed(
                items = shelves,
                key = { _, s -> s.id },
                contentType = { _, s ->
                    when (s) {
                        is HomeShelf.ContinueWatching -> "shelfWatch"
                        is HomeShelf.Apps -> "shelfApps"
                        is HomeShelf.Widgets -> "shelfWidgets"
                    }
                },
            ) { r, shelf ->
                val active = r == row && contentFocus
                val itemCount = when (shelf) {
                    is HomeShelf.ContinueWatching -> shelf.items.size
                    is HomeShelf.Apps -> shelf.apps.size
                    is HomeShelf.Widgets -> shelf.kinds.size
                }
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.padding(start = 48.dp, end = 48.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = shelf.title,
                            style = MaterialTheme.typography.titleLarge
                                .flex { copy(wdth = 92f, wght = 480f) }
                                .reactive(active) { copy(wght = 760f, wdth = 106f, rond = 100f) },
                            color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (active) {
                            Text(
                                text = "$itemCount",
                                style = HearthEmphasizedType.tabularChip,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }

                    val rowState = rememberLazyListState()
                    val col = cols[r] ?: 0
                    LaunchedEffect(col, itemCount) {
                        if (itemCount == 0) return@LaunchedEffect
                        val isLast = col >= itemCount - 1
                        rowState.animateScrollToItem(if (isLast) col else (col - 1).coerceAtLeast(0))
                        if (isLast) {
                            delay(160L)
                            rowState.animateScrollToItem(col)
                        }
                    }

                    when (shelf) {
                        is HomeShelf.ContinueWatching -> {
                            LazyRow(
                                state = rowState,
                                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                itemsIndexed(
                                    items = shelf.items,
                                    key = { _, it -> it.id },
                                    contentType = { _, _ -> "watchCard" },
                                ) { c, item ->
                                    WatchNextCard(
                                        item = item,
                                        focused = active && c == col,
                                        rowActive = active,
                                        sizeScale = sizeScale,
                                        onClick = { onShelfItemClick(r, c) },
                                    )
                                }
                            }
                        }
                        is HomeShelf.Apps -> {
                            LazyRow(
                                state = rowState,
                                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                itemsIndexed(
                                    items = shelf.apps,
                                    key = { _, a -> a.packageName },
                                    contentType = { _, _ -> "appCard" },
                                ) { c, app ->
                                    ExpandingAppCard(
                                        appRepo = appRepo,
                                        app = app,
                                        rowActive = active,
                                        focused = active && c == col,
                                        style = settings.shelfCardStyle,
                                        baseHeightDp = 136f * sizeScale,
                                        inactiveHeightDp = 136f * sizeScale,
                                        onClick = { onShelfItemClick(r, c) },
                                    )
                                }
                            }
                        }
                        is HomeShelf.Widgets -> {
                            LazyRow(
                                state = rowState,
                                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                itemsIndexed(
                                    items = shelf.kinds,
                                    key = { _, k -> k.name },
                                    contentType = { _, _ -> "widgetCard" },
                                ) { c, kind ->
                                    HomeWidgetCard(
                                        kind = kind,
                                        focused = active && c == col,
                                        clock24Hour = settings.clock24Hour,
                                        systemSnapshot = systemSnapshot,
                                        weather = weather,
                                        userName = settings.userName,
                                        onClick = { onShelfItemClick(r, c) },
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
