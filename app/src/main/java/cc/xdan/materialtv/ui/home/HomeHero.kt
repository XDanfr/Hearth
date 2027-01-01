package cc.xdan.materialtv.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.components.Greetings
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.TonalBadgePill
import cc.xdan.materialtv.ui.components.WatchNextArtworkPlaceholder
import cc.xdan.materialtv.ui.components.formatAgo
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.components.rememberAppIcon
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val fullDateFmt = DateTimeFormatter.ofPattern("EEEE, MMMM d")

@Composable
internal fun GreetingLine(userName: String, modifier: Modifier = Modifier) {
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
        style = MaterialTheme.typography.headlineMedium.emphasized(240f),
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Featured Continue Watching carousel at the top of Home with expressive slow-spatial gliding.
 */
@Composable
internal fun WatchSpotlightCarousel(
    items: List<WatchNextItem>,
    index: Int,
    focused: Boolean,
    onPick: (Int) -> Unit,
) {
    val reduced = LocalReduceMotion.current
    val pos by animateFloatAsState(
        targetValue = index.toFloat(),
        animationSpec = HearthMotion.spatial(reduced),
        label = "watchSpotPos",
    )
    val shape = HearthShapes.CardHero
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
        fun leftOf(i: Int): Dp {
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
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(shape)
                            .then(
                                if (current && focused) Modifier.border(3.dp, MaterialTheme.colorScheme.primary, shape)
                                else Modifier.border(1.dp, Color.White.copy(alpha = 0.10f), shape),
                            )
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                            .clickable { onPick(i) },
                    ) {
                        var useFallback by remember(item.id, item.posterUri) { mutableStateOf(false) }
                        val activeArt = if (useFallback) item.fallbackPosterUri else item.posterUri
                        if (!activeArt.isNullOrBlank()) {
                            val context = LocalContext.current
                            val imageRequest = remember(context, activeArt) {
                                ImageRequest.Builder(context)
                                    .data(activeArt)
                                    .size(960, 540)
                                    .crossfade(false)
                                    .allowHardware(true)
                                    .build()
                            }
                            val scrimBrush = remember {
                                Brush.verticalGradient(0.35f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.84f))
                            }
                            WatchNextArtworkPlaceholder(item)
                            AsyncImage(
                                model = imageRequest,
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
                                    .background(scrimBrush),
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
                                verticalArrangement = Arrangement.spacedBy(7.dp),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TonalBadgePill(
                                        text = item.appName,
                                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f),
                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    val meta = listOfNotNull(
                                        item.episodeTitle,
                                        item.remainingMinutes?.let { "${it}m left" },
                                    ).joinToString("  ·  ")
                                    if (meta.isNotBlank()) {
                                        Text(
                                            text = meta,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = Color.White.copy(alpha = 0.90f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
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

@Composable
internal fun AppHeroInfo(appRepo: AppRepository, app: AppItem) {
    val cs = MaterialTheme.colorScheme
    val icon = rememberAppIcon(appRepo, app)
    val iconShape = remember { RoundedCornerShape(HearthShapes.nestedRadius(22.dp, 6.dp)) }

    Column(
        modifier = Modifier
            .widthIn(max = 780.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            if (icon != null) {
                Image(
                    bitmap = icon,
                    contentDescription = app.displayLabel,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(iconShape),
                    contentScale = ContentScale.Fit,
                )
            }
            Text(
                text = app.displayLabel,
                style = MaterialTheme.typography.displayMedium.flex {
                    copy(wght = 760f, wdth = 104f, rond = 100f, opsz = 96f)
                },
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TonalBadgePill(
                text = app.displayCategory,
                containerColor = cs.secondaryContainer,
                contentColor = cs.onSecondaryContainer,
            )
            if (app.isFavourite) {
                TonalBadgePill(
                    text = "Favourite",
                    icon = Icons.Rounded.Favorite,
                    containerColor = cs.primaryContainer,
                    contentColor = cs.onPrimaryContainer,
                )
            }
            app.lastLaunchedAt?.let { ts ->
                Text(
                    text = "Opened ${formatAgo(ts)}",
                    style = HearthEmphasizedType.tabularChip,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
internal fun WatchHeroInfo(item: WatchNextItem) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .widthIn(max = 780.dp)
            .padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = item.title,
            style = MaterialTheme.typography.displaySmall.emphasized(240f),
            color = cs.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TonalBadgePill(
                text = item.appName,
                containerColor = cs.primaryContainer,
                contentColor = cs.onPrimaryContainer,
            )
            val details = listOfNotNull(
                item.episodeTitle,
                item.remainingMinutes?.let { "${it}m left" },
            ).joinToString("  ·  ")
            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (item.progressFraction > 0f) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.PlayArrow, null, tint = cs.primary, modifier = Modifier.size(18.dp))
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .width(220.dp)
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

@Composable
internal fun WidgetHeroInfo(
    kind: WidgetKind,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
) {
    val cs = MaterialTheme.colorScheme
    val detail = when (kind) {
        WidgetKind.CLOCK -> LocalDate.now().format(fullDateFmt)
        WidgetKind.WEATHER -> "${weather.city}  ·  ${weather.condition}"
        WidgetKind.NETWORK -> buildString {
            append(systemSnapshot.networkLabel)
            if (systemSnapshot.bluetoothAudioConnected) {
                append("  ·  ")
                append(systemSnapshot.audioOutputLabel ?: "Bluetooth Audio")
            }
        }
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
            color = cs.onSurface,
        )
        Text(
            text = detail,
            style = MaterialTheme.typography.titleMedium,
            color = cs.onSurfaceVariant,
        )
    }
}
