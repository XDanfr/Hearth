package cc.xdan.materialtv.ui.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.widget.FrameLayout
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import cc.xdan.materialtv.model.PinnedAppWidget
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

sealed interface WidgetAction {
    data object RefreshWeather : WidgetAction
    data object RefreshSystem : WidgetAction
    data object OpenNetwork : WidgetAction
    data object OpenSettings : WidgetAction
    data object OpenDisplay : WidgetAction
    data object SetDefaultHome : WidgetAction
    data object SwitchProfile : WidgetAction
    data object AddAppWidget : WidgetAction
    data class RemoveAppWidget(val id: Int) : WidgetAction
}

/**
 * Equal-weight, single-purpose 3×2 widget grid + compact actions row + pinned Android AppWidgets.
 */
@Composable
fun WidgetsTab(
    focusIndex: Int,
    active: Boolean,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
    userName: String,
    pinnedWidgets: List<PinnedAppWidget>,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onFocusIndex: (Int) -> Unit,
    onAction: (WidgetAction) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val time by produceState(LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(10_000L)
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(focusIndex) {
        val targetItem = when (focusIndex) {
            in 0..2 -> 0
            in 3..5 -> 1
            in 6..9 -> 2
            else -> 3
        }
        listState.animateScrollToItem(targetItem)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 8.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        // Row 1: Clock, Weather, Network (indices 0, 1, 2)
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                EqualWidgetCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Schedule,
                    label = LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                    value = time.format(DateTimeFormatter.ofPattern("HH:mm")),
                    subtitle = "Local time",
                    focused = active && focusIndex == 0,
                ) { onFocusIndex(0); onAction(WidgetAction.RefreshSystem) }

                EqualWidgetCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.WbSunny,
                    label = weather.city,
                    value = weather.temperatureC?.let { "$it°" } ?: "--°",
                    subtitle = if (weather.isLoading) "Updating…" else weather.condition,
                    focused = active && focusIndex == 1,
                ) { onFocusIndex(1); onAction(WidgetAction.RefreshWeather) }

                EqualWidgetCard(
                    modifier = Modifier.weight(1f),
                    icon = if (systemSnapshot.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    label = "Network",
                    value = systemSnapshot.networkLabel,
                    subtitle = if (systemSnapshot.isConnected) "Connected" else "Offline",
                    focused = active && focusIndex == 2,
                ) { onFocusIndex(2); onAction(WidgetAction.OpenNetwork) }
            }
        }

        // Row 2: Storage, Memory, Profile (indices 3, 4, 5)
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                EqualWidgetCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Storage,
                    label = "Storage",
                    value = "${(systemSnapshot.storageFraction * 100).toInt()}%",
                    subtitle = "${"%.1f".format(systemSnapshot.storageUsedGb)} / ${"%.0f".format(systemSnapshot.storageTotalGb)} GB",
                    progress = systemSnapshot.storageFraction,
                    focused = active && focusIndex == 3,
                ) { onFocusIndex(3); onAction(WidgetAction.RefreshSystem) }

                EqualWidgetCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.Memory,
                    label = "Memory",
                    value = "${(systemSnapshot.memoryFraction * 100).toInt()}%",
                    subtitle = "${"%.1f".format(systemSnapshot.memoryUsedGb)} / ${"%.1f".format(systemSnapshot.memoryTotalGb)} GB",
                    progress = systemSnapshot.memoryFraction,
                    focused = active && focusIndex == 4,
                ) { onFocusIndex(4); onAction(WidgetAction.RefreshSystem) }

                EqualWidgetCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.AccountCircle,
                    label = "Profile",
                    value = userName.ifBlank { "Switch" },
                    subtitle = "Accounts",
                    focused = active && focusIndex == 5,
                ) { onFocusIndex(5); onAction(WidgetAction.SwitchProfile) }
            }
        }

        // Row 3: Quick Actions (indices 6, 7, 8, 9)
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                ShortcutTile("Settings", Icons.Rounded.Settings, active && focusIndex == 6, Modifier.weight(1f)) {
                    onFocusIndex(6); onAction(WidgetAction.OpenSettings)
                }
                ShortcutTile("Display", Icons.Rounded.DisplaySettings, active && focusIndex == 7, Modifier.weight(1f)) {
                    onFocusIndex(7); onAction(WidgetAction.OpenDisplay)
                }
                ShortcutTile("Default Home", Icons.Rounded.Home, active && focusIndex == 8, Modifier.weight(1f)) {
                    onFocusIndex(8); onAction(WidgetAction.SetDefaultHome)
                }
                ShortcutTile("Add Widget", Icons.Rounded.Add, active && focusIndex == 9, Modifier.weight(1f), accent = true) {
                    onFocusIndex(9); onAction(WidgetAction.AddAppWidget)
                }
            }
        }

        // Row 4: Pinned Android AppWidgets (if any)
        if (pinnedWidgets.isNotEmpty()) {
            item {
                Text(
                    text = "Pinned widgets",
                    style = MaterialTheme.typography.titleMedium.emphasized(180f),
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    pinnedWidgets.forEachIndexed { idx, widget ->
                        val itemIndex = 10 + idx
                        Surface(
                            modifier = Modifier
                                .width(320.dp)
                                .height(168.dp)
                                .focusEmphasis(active && focusIndex == itemIndex, 22.dp, 26.dp, 1.04f)
                                .clickable { onFocusIndex(itemIndex); onAction(WidgetAction.RemoveAppWidget(widget.appWidgetId)) },
                            shape = RoundedCornerShape(22.dp),
                            color = cs.surfaceContainerHigh,
                        ) {
                            val info = appWidgetManager?.getAppWidgetInfo(widget.appWidgetId)
                            if (appWidgetHost != null && info != null) {
                                AndroidView(
                                    factory = { ctx ->
                                        val container = FrameLayout(ctx)
                                        val view = appWidgetHost.createView(ctx, widget.appWidgetId, info)
                                        view.setAppWidget(widget.appWidgetId, info)
                                        container.addView(view)
                                        container
                                    },
                                    modifier = Modifier.fillMaxSize().padding(8.dp),
                                )
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize().padding(18.dp),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(widget.label, style = MaterialTheme.typography.titleMedium)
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
private fun EqualWidgetCard(
    icon: ImageVector,
    label: String,
    value: String,
    subtitle: String,
    focused: Boolean,
    modifier: Modifier = Modifier,
    progress: Float? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(152.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, 24.dp, 28.dp, 1.04f)
            .seasonalSnowCap(
                cornerInset = 22.dp,
                maxHeight = 4.6.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = label.hashCode(),
                catchChance = 0.54f,
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = lerp(cs.surfaceContainerHigh, cs.primaryContainer, if (focused) 0.36f else 0.14f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, Modifier.size(20.dp), tint = cs.primary)
                Text(label, style = MaterialTheme.typography.titleSmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.displaySmall.flex(Axes(wght = 730f, wdth = 96f, rond = 88f)),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = cs.primary,
                        trackColor = cs.surfaceContainerHighest,
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    title: String,
    icon: ImageVector,
    focused: Boolean,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .height(68.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, 20.dp, 24.dp, 1.04f)
            .seasonalSnowCap(
                cornerInset = 16.dp,
                maxHeight = 4.0.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = title.hashCode(),
                catchChance = 0.52f,
            )
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = when {
            focused -> cs.secondaryContainer
            accent -> cs.primaryContainer.copy(alpha = 0.72f)
            else -> cs.surfaceContainerHigh
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, null, tint = if (focused) cs.onSecondaryContainer else cs.primary, modifier = Modifier.size(22.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.flex(Axes(wght = 700f, wdth = 100f, rond = 80f)),
                color = if (focused) cs.onSecondaryContainer else cs.onSurface,
                maxLines = 1,
            )
        }
    }
}
