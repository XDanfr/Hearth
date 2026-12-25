package cc.xdan.materialtv.ui.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.HomeShelf
import cc.xdan.materialtv.data.SpotlightEntry
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.ShelfCardStyle
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.components.Greetings
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.WatchNextArtworkPlaceholder
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.formatAgo
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.components.rememberAppBanner
import cc.xdan.materialtv.ui.components.rememberAppIcon
import cc.xdan.materialtv.ui.components.tonalBackdropColors
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.reactive
import cc.xdan.materialtv.ui.theme.seasonalSnowCap
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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

    val motion = MaterialTheme.motionScheme
    val isWatchSpotlight = spotlight.isNotEmpty() && spotlight.all { it is SpotlightEntry.Watch }
    val sizeScale = settings.cardSize.scale

    Column(Modifier.fillMaxSize()) {
        // Top Hero Area: featured Continue Watching carousel OR matching ExpandingAppCard row / HeroInfo
        val heroWeight = if (spotlight.isEmpty()) 0.34f else if (isWatchSpotlight) 0.45f else 0.39f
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
                            GreetingLine(settings.userName, Modifier.padding(start = 48.dp, end = 48.dp, top = 2.dp, bottom = 10.dp))
                        }
                        if (isWatchSpotlight) {
                            Box(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 48.dp)) {
                                WatchSpotlightCarousel(
                                    items = spotlight.filterIsInstance<SpotlightEntry.Watch>().map { it.item },
                                    index = spotIdx.coerceIn(0, spotlight.lastIndex),
                                    focused = row == -1 && contentFocus,
                                    onPick = onSpotClick,
                                )
                            }
                        } else {
                            val spotApps = spotlight.filterIsInstance<SpotlightEntry.App>().map { it.item }
                            val spotState = rememberLazyListState()
                            LaunchedEffect(spotIdx, spotApps.size) {
                                if (spotApps.isEmpty()) return@LaunchedEffect
                                val isLast = spotIdx >= spotApps.lastIndex
                                spotState.animateScrollToItem(if (isLast) spotIdx else (spotIdx - 1).coerceAtLeast(0))
                                if (isLast) {
                                    delay(160L)
                                    spotState.animateScrollToItem(spotIdx)
                                }
                            }
                            LazyRow(
                                state = spotState,
                                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                                contentPadding = PaddingValues(horizontal = 48.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                            ) {
                                itemsIndexed(spotApps, key = { _, a -> a.packageName }) { i, app ->
                                    ExpandingAppCard(
                                        appRepo = appRepo,
                                        app = app,
                                        rowActive = row == -1 && contentFocus,
                                        focused = row == -1 && contentFocus && i == spotIdx,
                                        style = settings.shelfCardStyle,
                                        baseHeightDp = 148f * sizeScale,
                                        inactiveHeightDp = 148f * sizeScale,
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
                settings.showGreeting -> GreetingLine(settings.userName, Modifier.padding(start = 48.dp, end = 48.dp, bottom = 18.dp))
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
            itemsIndexed(shelves, key = { _, s -> s.id }) { r, shelf ->
                val active = r == row && contentFocus
                // Avoid per-shelf Modifier.alpha(...) which allocates an offscreen FBO saveLayer per shelf!
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = shelf.title,
                        modifier = Modifier.padding(start = 48.dp, bottom = 8.dp),
                        style = MaterialTheme.typography.titleLarge
                            .flex { copy(wdth = 92f, wght = 440f) }
                            .reactive(active) { copy(wght = 740f, wdth = 106f, rond = 100f) },
                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    val rowState = rememberLazyListState()
                    val col = cols[r] ?: 0
                    val itemCount = when (shelf) {
                        is HomeShelf.ContinueWatching -> shelf.items.size
                        is HomeShelf.Apps -> shelf.apps.size
                        is HomeShelf.Widgets -> shelf.kinds.size
                    }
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
                                itemsIndexed(shelf.items, key = { _, it -> it.id }) { c, item ->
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
                                itemsIndexed(shelf.apps, key = { _, a -> a.packageName }) { c, app ->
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
                                itemsIndexed(shelf.kinds, key = { _, k -> k.name }) { c, kind ->
                                    HomeWidgetCard(
                                        kind = kind,
                                        focused = active && c == col,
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

@Composable
private fun GreetingLine(userName: String, modifier: Modifier = Modifier) {
    val nowSlot by produceState(initialValue = LocalTime.now().hour to (System.currentTimeMillis() / 3_600_000L)) {
        while (true) {
            val next = LocalTime.now().hour to (System.currentTimeMillis() / 3_600_000L)
            if (value != next) value = next
            delay(30_000L)
        }
    }
    val text = Greetings.line(Greetings.forHour(nowSlot.first, nowSlot.second), userName)
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.headlineSmall.emphasized(240f),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Featured Continue Watching carousel at the top of Home.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WatchSpotlightCarousel(
    items: List<WatchNextItem>,
    index: Int,
    focused: Boolean,
    onPick: (Int) -> Unit,
) {
    val pos by animateFloatAsState(
        targetValue = index.toFloat(),
        animationSpec = spring(dampingRatio = 1f, stiffness = 320f),
        label = "watchSpotPos",
    )
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 4.dp, bottom = 10.dp)
            .clipToBounds(),
    ) {
        val wide = (maxHeight * (16f / 9f)).coerceIn(maxWidth * 0.38f, maxWidth * 0.54f)
        val slim = (maxHeight * (10f / 9f)).coerceIn(maxWidth * 0.18f, maxWidth * 0.26f)
        val gap = 14.dp
        fun widthOf(i: Int) = slim + (wide - slim) * (1f - kotlin.math.abs(i - pos)).coerceIn(0f, 1f)
        fun leftOf(i: Int): androidx.compose.ui.unit.Dp {
            var x = 0.dp
            for (j in 0 until i) x += widthOf(j) + gap
            val k = pos.toInt().coerceIn(0, items.lastIndex)
            var base = 0.dp
            for (j in 0 until k) base += widthOf(j) + gap
            return x - (base + (widthOf(k) + gap) * (pos - k))
        }

        for (i in items.indices) {
            val x = leftOf(i)
            val w = widthOf(i)
            val item = items[i]
            val current = i == index
            key(item.id) {
                Box(
                    modifier = Modifier
                        .offset(x = x)
                        .width(w)
                        .fillMaxHeight()
                        .pressBounce(LocalPressPulse.current, current && focused, depth = 0.96f)
                        .seasonalSnowCap(
                            cornerInset = 24.dp,
                            maxHeight = 5.0.dp,
                            shedVersion = if (current && focused) LocalPressPulse.current else 0,
                            seedBias = item.id.hashCode(),
                            catchChance = 0.56f,
                        ),
                ) {
                    val shape = RoundedCornerShape(28.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                            .then(
                                if (current && focused) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
                                else Modifier.border(1.dp, Color.White.copy(alpha = 0.08f), shape),
                            )
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable { onPick(i) },
                    ) {
                        var useFallback by remember(item.id, item.posterUri) { mutableStateOf(false) }
                        val activeArt = if (useFallback) item.fallbackPosterUri else item.posterUri
                        if (!activeArt.isNullOrBlank()) {
                            WatchNextArtworkPlaceholder(item)
                            AsyncImage(
                                model = activeArt,
                                contentDescription = item.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                onError = { state ->
                                    android.util.Log.w(
                                        "WatchNextArt",
                                        "Failed to load '${item.title}' ($activeArt): ${state.result.throwable}",
                                    )
                                    if (!useFallback && !item.fallbackPosterUri.isNullOrBlank()) {
                                        useFallback = true
                                    }
                                },
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .background(Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.84f))),
                            )
                        } else {
                            WatchNextArtworkPlaceholder(item)
                        }
                        AnimatedVisibility(
                            visible = current,
                            modifier = Modifier.fillMaxSize(),
                            enter = fadeIn(),
                            exit = fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (!item.posterUri.isNullOrBlank()) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.headlineMedium.emphasized(240f),
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = listOfNotNull(
                                        item.appName,
                                        item.episodeTitle,
                                        item.remainingMinutes?.let { "${it}m left" },
                                    ).joinToString("  ·  "),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                )
                                if (item.progressFraction > 0f) {
                                    LinearProgressIndicator(
                                        progress = { item.progressFraction },
                                        modifier = Modifier
                                            .width(220.dp)
                                            .height(5.dp)
                                            .clip(CircleShape),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = Color.White.copy(alpha = 0.25f),
                                        strokeCap = StrokeCap.Round,
                                        gapSize = 0.dp,
                                        drawStopIndicator = {},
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

/**
 * Signature Material TV card:
 * Square app icon when unfocused, smoothly expands to a 16:9 banner card when focused.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpandingAppCard(
    appRepo: AppRepository,
    app: AppItem,
    rowActive: Boolean,
    focused: Boolean,
    style: ShelfCardStyle,
    baseHeightDp: Float = 140f,
    inactiveHeightDp: Float = 118f,
    onClick: () -> Unit,
) {
    val motion = MaterialTheme.motionScheme
    val isWide = when (style) {
        ShelfCardStyle.EXPAND_TO_BANNER -> focused
        ShelfCardStyle.ALWAYS_BANNER -> true
        ShelfCardStyle.ALWAYS_SQUARE -> false
    }
    val h = baseHeightDp.dp
    val targetW = if (isWide) h * 16f / 9f else h
    val w by animateDpAsState(
        targetValue = targetW,
        animationSpec = androidx.compose.animation.core.tween(durationMillis = 140),
        label = "cardW",
    )

    val icon = rememberAppIcon(appRepo, app)
    // Preload native banner before focus arrives so expansion never flashes a text fallback.
    val banner = rememberAppBanner(appRepo, app, load = app.hasBanner)
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val primary = MaterialTheme.colorScheme.primary
    val bgBrush = remember(app.dominantColor, surfaceHigh, primary) {
        Brush.linearGradient(tonalBackdropColors(app.dominantColor, surfaceHigh, primary))
    }

    // Single-branch rendering: ZERO offscreen alpha saveLayer FBOs during width expansion.
    Box(
        modifier = Modifier
            .width(w)
            .height(h)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(
                focused = focused,
                baseCorner = 18.dp,
                focusedCorner = 26.dp,
                scale = if (isWide) 1.03f else 1.06f,
            )
            .seasonalSnowCap(
                cornerInset = 18.dp,
                maxHeight = 4.4.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = app.packageName.hashCode(),
                catchChance = 0.52f,
            )
            .background(bgBrush)
            .clickable(onClick = onClick),
    ) {
        if (isWide && banner != null) {
            Image(
                bitmap = banner,
                contentDescription = app.displayLabel,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else if (isWide && !app.hasBanner) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = app.displayLabel,
                        modifier = Modifier
                            .size(h * 0.48f)
                            .clip(RoundedCornerShape(18.dp)),
                        contentScale = ContentScale.Fit,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = app.displayLabel,
                        style = MaterialTheme.typography.titleMedium.flex(Axes(wght = 760f, wdth = 104f, rond = 100f)),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = app.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.8f),
                        maxLines = 1,
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (icon != null) {
                    Image(
                        bitmap = icon,
                        contentDescription = app.displayLabel,
                        modifier = Modifier
                            .size(h * 0.52f)
                            .clip(RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Fit,
                    )
                } else {
                    Text(
                        text = app.displayLabel.take(2).uppercase(),
                        style = MaterialTheme.typography.headlineMedium.emphasized(200f),
                        color = Color.White,
                    )
                }
            }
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WatchNextCard(
    item: WatchNextItem,
    focused: Boolean,
    rowActive: Boolean,
    sizeScale: Float,
    onClick: () -> Unit,
) {
    val h = ((if (rowActive) 148f else 124f) * sizeScale).dp
    val w = h * 16f / 9f
    Box(
        modifier = Modifier
            .width(w)
            .height(h)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, baseCorner = 18.dp, focusedCorner = 26.dp, scale = 1.05f)
            .seasonalSnowCap(
                cornerInset = 18.dp,
                maxHeight = 4.4.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = item.id.hashCode(),
                catchChance = 0.52f,
            )
            .clickable(onClick = onClick),
    ) {
        var useFallback by remember(item.id, item.posterUri) { mutableStateOf(false) }
        val activeArt = if (useFallback) item.fallbackPosterUri else item.posterUri
        if (!activeArt.isNullOrBlank()) {
            WatchNextArtworkPlaceholder(item, Modifier.padding(bottom = if (item.progressFraction > 0f) 6.dp else 0.dp))
            AsyncImage(
                model = activeArt,
                contentDescription = item.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { state ->
                    android.util.Log.w(
                        "WatchNextArt",
                        "Failed to load '${item.title}' ($activeArt): ${state.result.throwable}",
                    )
                    if (!useFallback && !item.fallbackPosterUri.isNullOrBlank()) {
                        useFallback = true
                    }
                },
            )
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))),
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.flex(Axes(wght = 740f, wdth = 102f, rond = 100f)),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                item.episodeTitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            WatchNextArtworkPlaceholder(item, Modifier.padding(bottom = if (item.progressFraction > 0f) 6.dp else 0.dp))
        }
        if (item.progressFraction > 0f) {
            LinearProgressIndicator(
                progress = { item.progressFraction },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(5.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = Color.White.copy(alpha = 0.22f),
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

/**
 * Single-purpose, equal-sized Home widget cards (identical visual weight & hierarchy).
 */
@Composable
private fun HomeWidgetCard(
    kind: WidgetKind,
    focused: Boolean,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
    userName: String,
    onClick: () -> Unit,
) {
    val time by produceState(LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(15_000L)
        }
    }
    val cs = MaterialTheme.colorScheme
    val icon = when (kind) {
        WidgetKind.CLOCK -> Icons.Rounded.Schedule
        WidgetKind.WEATHER -> Icons.Rounded.WbSunny
        WidgetKind.NETWORK -> if (systemSnapshot.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
        WidgetKind.STORAGE -> Icons.Rounded.Storage
        WidgetKind.MEMORY -> Icons.Rounded.Memory
        WidgetKind.PROFILE -> Icons.Rounded.AccountCircle
    }
    val label = when (kind) {
        WidgetKind.CLOCK -> LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        WidgetKind.WEATHER -> weather.city
        WidgetKind.NETWORK -> "Network"
        WidgetKind.STORAGE -> "Storage"
        WidgetKind.MEMORY -> "Memory"
        WidgetKind.PROFILE -> "Profile"
    }
    val value = when (kind) {
        WidgetKind.CLOCK -> time.format(DateTimeFormatter.ofPattern("HH:mm"))
        WidgetKind.WEATHER -> weather.temperatureC?.let { "$it°" } ?: "--°"
        WidgetKind.NETWORK -> systemSnapshot.networkLabel
        WidgetKind.STORAGE -> "${(systemSnapshot.storageFraction * 100).toInt()}%"
        WidgetKind.MEMORY -> "${(systemSnapshot.memoryFraction * 100).toInt()}%"
        WidgetKind.PROFILE -> userName.ifBlank { "Switch" }
    }
    val sub = when (kind) {
        WidgetKind.WEATHER -> weather.condition
        WidgetKind.STORAGE -> "${"%.1f".format(systemSnapshot.storageUsedGb)} / ${"%.0f".format(systemSnapshot.storageTotalGb)} GB"
        WidgetKind.MEMORY -> "${"%.1f".format(systemSnapshot.memoryUsedGb)} / ${"%.1f".format(systemSnapshot.memoryTotalGb)} GB"
        else -> null
    }
    val progress = when (kind) {
        WidgetKind.STORAGE -> systemSnapshot.storageFraction
        WidgetKind.MEMORY -> systemSnapshot.memoryFraction
        else -> null
    }

    val bg = lerp(cs.surfaceContainerHigh, cs.primaryContainer, if (focused) 0.34f else 0.14f)
    Surface(
        modifier = Modifier
            .width(216.dp)
            .height(124.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, baseCorner = 22.dp, focusedCorner = 28.dp, scale = 1.05f)
            .seasonalSnowCap(
                cornerInset = 20.dp,
                maxHeight = 4.4.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = kind.ordinal * 31 + 7,
                catchChance = 0.52f,
            )
            .clickable(onClick = onClick),
        color = bg,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, Modifier.size(18.dp), tint = cs.primary)
                Text(label, style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium.flex(Axes(wght = 720f, wdth = 96f, rond = 85f)),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (progress == null && sub != null) {
                        Text(
                            text = sub,
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 5.dp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(CircleShape),
                        color = cs.primary,
                        trackColor = cs.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun AppHeroInfo(appRepo: AppRepository, app: AppItem) {
    val icon = rememberAppIcon(appRepo, app)

    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.displayLabel,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Fit,
                )
            }
            // Render directly at final bold rounded axes to prevent 1–2 frame thin→thick flicker.
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.displayMedium.flex {
                    copy(wght = 760f, wdth = 104f, rond = 100f, opsz = 96f)
                },
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = listOfNotNull(
                app.category,
                "Favourite".takeIf { app.isFavourite },
                app.lastLaunchedAt?.let { formatAgo(it) },
            ).joinToString("  ·  "),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WatchHeroInfo(item: WatchNextItem) {
    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.displaySmall.emphasized(240f),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = listOfNotNull(
                item.appName,
                item.episodeTitle,
                item.remainingMinutes?.let { "${it}m left" },
            ).joinToString("  ·  "),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (item.progressFraction > 0f) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .width(220.dp)
                        .height(5.dp)
                        .clip(CircleShape),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    strokeCap = StrokeCap.Round,
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
            }
        }
    }
}

@Composable
private fun WidgetHeroInfo(
    kind: WidgetKind,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
) {
    val detail = when (kind) {
        WidgetKind.CLOCK -> LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
        WidgetKind.WEATHER -> "${weather.city}  ·  ${weather.condition}"
        WidgetKind.NETWORK -> systemSnapshot.networkLabel
        WidgetKind.STORAGE -> "${"%.1f".format(systemSnapshot.storageUsedGb)} / ${"%.0f".format(systemSnapshot.storageTotalGb)} GB"
        WidgetKind.MEMORY -> "${"%.1f".format(systemSnapshot.memoryUsedGb)} / ${"%.1f".format(systemSnapshot.memoryTotalGb)} GB"
        WidgetKind.PROFILE -> "Google TV accounts"
    }
    Column(
        modifier = Modifier
            .widthIn(max = 760.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = kind.title,
            style = MaterialTheme.typography.displaySmall.emphasized(240f),
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
