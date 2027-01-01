package cc.xdan.materialtv.ui.home

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.ShelfCardStyle
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.OrganicIconBadge
import cc.xdan.materialtv.ui.components.WatchNextArtworkPlaceholder
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.components.rememberAppBanner
import cc.xdan.materialtv.ui.components.rememberAppIcon
import cc.xdan.materialtv.ui.components.tonalBackdropColors
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthOrganicShapes
import cc.xdan.materialtv.ui.theme.HearthPalettes
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap
import cc.xdan.materialtv.ui.theme.tabular
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val widgetDateFmt = DateTimeFormatter.ofPattern("EEE, MMM d")
private val widgetTime24Fmt = DateTimeFormatter.ofPattern("HH:mm")
private val widgetTime12Fmt = DateTimeFormatter.ofPattern("h:mm a")

/**
 * Signature Hearth app card:
 * Square app icon when unfocused, smoothly springs to a 16:9 banner card when focused.
 */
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
    val reduced = LocalReduceMotion.current
    val isWide = when (style) {
        ShelfCardStyle.EXPAND_TO_BANNER -> focused
        ShelfCardStyle.ALWAYS_BANNER -> true
        ShelfCardStyle.ALWAYS_SQUARE -> false
    }
    val h = baseHeightDp.dp
    val targetW = if (isWide) h * 16f / 9f else h
    val w by animateDpAsState(
        targetValue = targetW,
        animationSpec = HearthMotion.spatial(reduced),
        label = "cardW",
    )

    val icon = rememberAppIcon(appRepo, app)
    val banner = rememberAppBanner(appRepo, app, load = app.hasBanner)
    val surfaceHigh = MaterialTheme.colorScheme.surfaceContainerHigh
    val primary = MaterialTheme.colorScheme.primary
    val bgBrush = remember(app.dominantColor, surfaceHigh, primary) {
        Brush.linearGradient(tonalBackdropColors(app.dominantColor, surfaceHigh, primary))
    }
    val iconShapeWide = remember { RoundedCornerShape(HearthShapes.nestedRadius(26.dp, 12.dp)) }
    val iconShapeSquare = remember { RoundedCornerShape(HearthShapes.nestedRadius(22.dp, 8.dp)) }

    Box(
        modifier = Modifier
            .width(w)
            .height(h)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(
                focused = focused,
                baseCorner = HearthShapes.CornerLargeIncreased,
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
                            .clip(iconShapeWide),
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
                        text = app.displayCategory,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.82f),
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
                            .clip(iconShapeSquare),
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
                    .size(24.dp)
                    .clip(HearthOrganicShapes.SoftBurst)
                    .background(Color.Black.copy(alpha = 0.52f)),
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

@Composable
internal fun WatchNextCard(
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
            .focusEmphasis(focused, baseCorner = HearthShapes.CornerLargeIncreased, focusedCorner = 26.dp, scale = 1.05f)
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
            val context = LocalContext.current
            val imageRequest = remember(context, activeArt) {
                ImageRequest.Builder(context)
                    .data(activeArt)
                    .size(480, 270)
                    .crossfade(false)
                    .allowHardware(true)
                    .build()
            }
            WatchNextArtworkPlaceholder(item, Modifier.padding(bottom = if (item.progressFraction > 0f) 6.dp else 0.dp))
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
            val scrimBrush = remember {
                Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(scrimBrush),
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
                        color = Color.White.copy(alpha = 0.80f),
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

@Composable
private fun WidgetClockValueText(clock24Hour: Boolean, color: Color) {
    val time by produceState(LocalTime.now()) {
        while (true) {
            val nowMs = System.currentTimeMillis()
            val delayMs = (60_000L - (nowMs % 60_000L) + 120L).coerceIn(1_000L, 60_500L)
            delay(delayMs)
            value = LocalTime.now()
        }
    }
    Text(
        text = time.format(if (clock24Hour) widgetTime24Fmt else widgetTime12Fmt),
        style = MaterialTheme.typography.headlineMedium.flex(Axes(wght = 740f, wdth = 96f, rond = 90f)).tabular(),
        color = color,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * Colourful M3 Expressive Home widget cards with harmonized container tones,
 * cached organic polygon icon medallions, and tabular-numeral (`tnum`) metrics.
 */
@Composable
internal fun HomeWidgetCard(
    kind: WidgetKind,
    focused: Boolean,
    clock24Hour: Boolean,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
    userName: String,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val tone = remember(kind, cs) { HearthPalettes.widgetTone(kind, cs) }

    val icon = when (kind) {
        WidgetKind.CLOCK -> Icons.Rounded.Schedule
        WidgetKind.WEATHER -> Icons.Rounded.WbSunny
        WidgetKind.NETWORK -> when {
            systemSnapshot.isEthernet -> Icons.Rounded.SettingsEthernet
            systemSnapshot.isConnected -> Icons.Rounded.Wifi
            else -> Icons.Rounded.WifiOff
        }
        WidgetKind.STORAGE -> Icons.Rounded.Storage
        WidgetKind.MEMORY -> Icons.Rounded.Memory
        WidgetKind.PROFILE -> Icons.Rounded.AccountCircle
    }
    val badgeShape = when (kind) {
        WidgetKind.CLOCK -> HearthOrganicShapes.Cookie9Sided
        WidgetKind.WEATHER -> HearthOrganicShapes.Sunny
        WidgetKind.NETWORK -> HearthOrganicShapes.Clover4Leaf
        WidgetKind.STORAGE -> HearthOrganicShapes.Gem
        WidgetKind.MEMORY -> HearthOrganicShapes.SoftBurst
        WidgetKind.PROFILE -> HearthOrganicShapes.Arch
    }
    val label = when (kind) {
        WidgetKind.CLOCK -> LocalDate.now().format(widgetDateFmt)
        WidgetKind.WEATHER -> weather.city
        WidgetKind.NETWORK -> "Network"
        WidgetKind.STORAGE -> "Storage"
        WidgetKind.MEMORY -> "Memory"
        WidgetKind.PROFILE -> "Profile"
    }
    val value = when (kind) {
        WidgetKind.CLOCK -> ""
        WidgetKind.WEATHER -> weather.temperatureC?.let { "$it°" } ?: "--°"
        WidgetKind.NETWORK -> systemSnapshot.networkLabel
        WidgetKind.STORAGE -> "${(systemSnapshot.storageFraction * 100).toInt()}%"
        WidgetKind.MEMORY -> "${(systemSnapshot.memoryFraction * 100).toInt()}%"
        WidgetKind.PROFILE -> userName.ifBlank { "Switch" }
    }
    val sub = when (kind) {
        WidgetKind.WEATHER -> weather.condition
        WidgetKind.NETWORK -> if (systemSnapshot.bluetoothAudioConnected) "BT Audio" else if (systemSnapshot.isConnected) "Online" else "Offline"
        WidgetKind.STORAGE -> "${"%.1f".format(systemSnapshot.storageUsedGb)} / ${"%.0f".format(systemSnapshot.storageTotalGb)} GB"
        WidgetKind.MEMORY -> "${"%.1f".format(systemSnapshot.memoryUsedGb)} / ${"%.1f".format(systemSnapshot.memoryTotalGb)} GB"
        else -> null
    }
    val progress = when (kind) {
        WidgetKind.STORAGE -> systemSnapshot.storageFraction
        WidgetKind.MEMORY -> systemSnapshot.memoryFraction
        else -> null
    }

    val bg by animateColorAsState(
        targetValue = if (focused) tone.focusedContainer else tone.container,
        animationSpec = HearthMotion.effects(reduced),
        label = "homeWidgetBg",
    )

    Surface(
        modifier = Modifier
            .width(226.dp)
            .height(132.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, baseCorner = 24.dp, focusedCorner = HearthShapes.CornerExtraLarge, scale = 1.05f, ringColor = tone.accent)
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OrganicIconBadge(
                    icon = icon,
                    shape = badgeShape,
                    containerColor = tone.badgeContainer,
                    iconTint = tone.badgeIcon,
                    size = 32.dp,
                    iconSize = 17.dp,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (kind == WidgetKind.CLOCK) {
                        WidgetClockValueText(clock24Hour = clock24Hour, color = cs.onSurface)
                    } else {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.headlineMedium.flex(Axes(wght = 740f, wdth = 96f, rond = 90f)).tabular(),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
                            .height(6.dp)
                            .clip(CircleShape),
                        color = tone.accent,
                        trackColor = cs.surfaceContainerHighest.copy(alpha = 0.72f),
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
            }
        }
    }
}
