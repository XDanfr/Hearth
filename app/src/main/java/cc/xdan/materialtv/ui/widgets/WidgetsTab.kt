package cc.xdan.materialtv.ui.widgets

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.widget.FrameLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import cc.xdan.materialtv.input.TvNav
import cc.xdan.materialtv.model.PinnedAppWidget
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.components.ConnectedPillSegment
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.OrganicIconBadge
import cc.xdan.materialtv.ui.components.TonalBadgePill
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.focusEmphasisShape
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthOrganicShapes
import cc.xdan.materialtv.ui.theme.HearthPalettes
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap
import cc.xdan.materialtv.ui.theme.tabular
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dateLabelFmt = DateTimeFormatter.ofPattern("EEE, MMM d")
private val weekdayFmt = DateTimeFormatter.ofPattern("EEEE")
private val time24Fmt = DateTimeFormatter.ofPattern("HH:mm")
private val time12Fmt = DateTimeFormatter.ofPattern("h:mm a")
private val secondsFmt = DateTimeFormatter.ofPattern(":ss")

sealed interface WidgetAction {
    data object ToggleHomeWidgetsShelf : WidgetAction
    data object ToggleClockFormat : WidgetAction
    data object RefreshAll : WidgetAction
    data class TogglePinWidget(val kind: WidgetKind) : WidgetAction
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

sealed interface WidgetMoveResult {
    data object FocusTopBar : WidgetMoveResult
    data class FocusIndex(val index: Int) : WidgetMoveResult
}

/**
 * Pure D-pad navigation map for the Widgets dashboard:
 * - 0..2: Connected dashboard toolbar (Home Shelf toggle, Clock format toggle, Refresh Live)
 * - 3..5: Primary live widget cards (Time, Weather, Network)
 * - 6..8: System & identity widget cards (Storage, Memory, Profile)
 * - 9..14: Connected Pin-to-Home toggle pills (one per WidgetKind)
 * - 15..18: Connected Quick Actions bar (Settings, Display, Default Home, Add Widget)
 * - 19..: Pinned Android AppWidgets
 */
object WidgetDashboardNav {
    const val TOOLBAR_START = 0
    const val TOOLBAR_END = 2
    const val ROW1_START = 3
    const val ROW1_END = 5
    const val ROW2_START = 6
    const val ROW2_END = 8
    const val PIN_ROW_START = 9
    const val PIN_ROW_END = 14
    const val QUICK_START = 15
    const val QUICK_END = 18
    const val PINNED_APP_WIDGETS_START = 19
    const val INITIAL_FOCUS = ROW1_START

    fun maxIndex(pinnedWidgetCount: Int): Int =
        if (pinnedWidgetCount > 0) PINNED_APP_WIDGETS_START + pinnedWidgetCount - 1 else QUICK_END

    fun widgetKindForCardIndex(index: Int): WidgetKind? = when (index) {
        3 -> WidgetKind.CLOCK
        4 -> WidgetKind.WEATHER
        5 -> WidgetKind.NETWORK
        6 -> WidgetKind.STORAGE
        7 -> WidgetKind.MEMORY
        8 -> WidgetKind.PROFILE
        else -> null
    }

    fun widgetKindForPinIndex(index: Int): WidgetKind? =
        WidgetKind.entries.getOrNull(index - PIN_ROW_START)

    fun move(current: Int, direction: TvNav, pinnedWidgetCount: Int): WidgetMoveResult {
        val maxIdx = maxIndex(pinnedWidgetCount)
        val idx = current.coerceIn(0, maxIdx)
        return when (direction) {
            TvNav.UP -> when (idx) {
                in TOOLBAR_START..TOOLBAR_END -> WidgetMoveResult.FocusTopBar
                in ROW1_START..ROW1_END -> WidgetMoveResult.FocusIndex(idx - ROW1_START)
                in ROW2_START..ROW2_END -> WidgetMoveResult.FocusIndex(idx - 3)
                in PIN_ROW_START..PIN_ROW_END -> {
                    val col = (idx - PIN_ROW_START) / 2
                    WidgetMoveResult.FocusIndex(ROW2_START + col.coerceIn(0, 2))
                }
                in QUICK_START..QUICK_END -> {
                    val mapped = when (idx - QUICK_START) {
                        0 -> PIN_ROW_START
                        1 -> PIN_ROW_START + 2
                        2 -> PIN_ROW_START + 4
                        else -> PIN_ROW_END
                    }
                    WidgetMoveResult.FocusIndex(mapped)
                }
                else -> WidgetMoveResult.FocusIndex(QUICK_START)
            }
            TvNav.DOWN -> when (idx) {
                in TOOLBAR_START..TOOLBAR_END -> WidgetMoveResult.FocusIndex(ROW1_START + idx)
                in ROW1_START..ROW1_END -> WidgetMoveResult.FocusIndex(idx + 3)
                in ROW2_START..ROW2_END -> {
                    val col = idx - ROW2_START
                    WidgetMoveResult.FocusIndex(PIN_ROW_START + col * 2)
                }
                in PIN_ROW_START..PIN_ROW_END -> {
                    val mapped = when (idx - PIN_ROW_START) {
                        0, 1 -> QUICK_START
                        2 -> QUICK_START + 1
                        3, 4 -> QUICK_START + 2
                        else -> QUICK_END
                    }
                    WidgetMoveResult.FocusIndex(mapped)
                }
                in QUICK_START..QUICK_END -> if (pinnedWidgetCount > 0) {
                    WidgetMoveResult.FocusIndex(PINNED_APP_WIDGETS_START)
                } else {
                    WidgetMoveResult.FocusIndex(idx)
                }
                else -> WidgetMoveResult.FocusIndex(idx)
            }
            TvNav.LEFT -> WidgetMoveResult.FocusIndex((idx - 1).coerceAtLeast(0))
            TvNav.RIGHT -> WidgetMoveResult.FocusIndex((idx + 1).coerceAtMost(maxIdx))
            else -> WidgetMoveResult.FocusIndex(idx)
        }
    }
}

/** Pure tabular formatting helpers for the Widgets dashboard & unit tests. */
object WidgetMetricsFormatter {
    fun percent(fraction: Float): String = "${(fraction.coerceIn(0f, 1f) * 100f).toInt()}%"

    fun storageSummary(usedGb: Float, totalGb: Float): String {
        val safeTotal = totalGb.coerceAtLeast(0.1f)
        val safeUsed = usedGb.coerceIn(0f, safeTotal)
        return String.format(Locale.US, "%.1f / %.0f GB", safeUsed, safeTotal)
    }

    fun memorySummary(usedGb: Float, totalGb: Float): String {
        val safeTotal = totalGb.coerceAtLeast(0.1f)
        val safeUsed = usedGb.coerceIn(0f, safeTotal)
        return String.format(Locale.US, "%.1f / %.1f GB", safeUsed, safeTotal)
    }

    fun freeSpaceChip(usedGb: Float, totalGb: Float): String {
        val free = (totalGb - usedGb).coerceAtLeast(0f)
        return String.format(Locale.US, "%.1f GB free", free)
    }

    fun pinnedRatio(pinnedCount: Int, totalCount: Int = WidgetKind.entries.size): String =
        "$pinnedCount/$totalCount"

    fun weatherSubtitle(weather: WeatherState): String =
        if (weather.isLoading) {
            "Updating…"
        } else {
            buildString {
                append(weather.condition)
                weather.windKmh?.let { append(" · $it km/h") }
            }
        }

    fun displayTitle(kind: WidgetKind): String = when (kind) {
        WidgetKind.CLOCK -> "Time"
        WidgetKind.WEATHER -> "Weather"
        WidgetKind.NETWORK -> "Network"
        WidgetKind.STORAGE -> "Storage"
        WidgetKind.MEMORY -> "Memory"
        WidgetKind.PROFILE -> "Profile"
    }
}

/**
 * Colourful M3 Expressive live widget dashboard:
 * - Connected dashboard toolbar (Home Shelf toggle, Clock format toggle, Refresh Live)
 * - 3×2 vibrant preview cards with live data & crisp tabular numbers (`tnum`)
 * - Connected Pin-to-Home toggle pill strip
 * - Connected Quick Actions bar + Pinned Android AppWidgets
 */
@Composable
fun WidgetsTab(
    focusIndex: Int,
    active: Boolean,
    clock24Hour: Boolean,
    showHomeWidgets: Boolean,
    pinnedHomeWidgets: Set<WidgetKind>,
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
            delay(1_000L)
        }
    }
    val listState = rememberLazyListState()
    LaunchedEffect(focusIndex) {
        val targetItem = when (focusIndex) {
            in WidgetDashboardNav.TOOLBAR_START..WidgetDashboardNav.ROW1_END -> 0
            in WidgetDashboardNav.ROW2_START..WidgetDashboardNav.ROW2_END -> 1
            in WidgetDashboardNav.PIN_ROW_START..WidgetDashboardNav.PIN_ROW_END -> 2
            in WidgetDashboardNav.QUICK_START..WidgetDashboardNav.QUICK_END -> 3
            else -> 4
        }
        listState.animateScrollToItem(targetItem)
    }

    val pinnedCount = pinnedHomeWidgets.size
    val pinnedRatio = WidgetMetricsFormatter.pinnedRatio(pinnedCount)

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 4.dp, bottom = 56.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Row 0: Connected Dashboard Header Bar (indices 0, 1, 2)
        item(key = "toolbar", contentType = "dashboardToolbar") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConnectedPillSegment(
                        label = if (showHomeWidgets) "Home Shelf" else "Home Off",
                        index = 0,
                        count = 3,
                        selected = showHomeWidgets,
                        focused = active && focusIndex == 0,
                        leadingIcon = Icons.Rounded.PushPin,
                        countBadge = if (showHomeWidgets) pinnedRatio else "Off",
                        onClick = { onFocusIndex(0); onAction(WidgetAction.ToggleHomeWidgetsShelf) },
                    )
                    ConnectedPillSegment(
                        label = if (clock24Hour) "24-hour" else "12-hour",
                        index = 1,
                        count = 3,
                        selected = clock24Hour,
                        focused = active && focusIndex == 1,
                        leadingIcon = Icons.Rounded.Schedule,
                        onClick = { onFocusIndex(1); onAction(WidgetAction.ToggleClockFormat) },
                    )
                    ConnectedPillSegment(
                        label = "Refresh Live",
                        index = 2,
                        count = 3,
                        selected = false,
                        focused = active && focusIndex == 2,
                        leadingIcon = Icons.Rounded.Refresh,
                        onClick = { onFocusIndex(2); onAction(WidgetAction.RefreshAll) },
                    )
                }

                TonalBadgePill(
                    text = "Hold OK on card to pin",
                    containerColor = cs.surfaceContainerHigh,
                    contentColor = cs.onSurfaceVariant,
                )
            }
        }

        // Row 1: Time, Weather, Network (indices 3, 4, 5)
        item(key = "row1", contentType = "widgetRow") {
            val today = LocalDate.now()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DashboardWidgetCard(
                    modifier = Modifier.weight(1f),
                    kind = WidgetKind.CLOCK,
                    icon = Icons.Rounded.Schedule,
                    badgeShape = HearthOrganicShapes.Cookie9Sided,
                    label = today.format(dateLabelFmt),
                    value = time.format(if (clock24Hour) time24Fmt else time12Fmt),
                    valueSuffix = if (clock24Hour) time.format(secondsFmt) else null,
                    subtitle = "${today.format(weekdayFmt)} · ${if (clock24Hour) "24h" else "12h"}",
                    pinnedToHome = showHomeWidgets && WidgetKind.CLOCK in pinnedHomeWidgets,
                    focused = active && focusIndex == 3,
                ) { onFocusIndex(3); onAction(WidgetAction.ToggleClockFormat) }

                DashboardWidgetCard(
                    modifier = Modifier.weight(1f),
                    kind = WidgetKind.WEATHER,
                    icon = Icons.Rounded.WbSunny,
                    badgeShape = HearthOrganicShapes.Sunny,
                    label = weather.city,
                    value = weather.temperatureC?.let { "$it°" } ?: "--°",
                    valueSuffix = if (weather.temperatureC != null) "C" else null,
                    subtitle = WidgetMetricsFormatter.weatherSubtitle(weather),
                    pinnedToHome = showHomeWidgets && WidgetKind.WEATHER in pinnedHomeWidgets,
                    focused = active && focusIndex == 4,
                ) { onFocusIndex(4); onAction(WidgetAction.RefreshWeather) }

                DashboardWidgetCard(
                    modifier = Modifier.weight(1f),
                    kind = WidgetKind.NETWORK,
                    icon = when {
                        systemSnapshot.isEthernet -> Icons.Rounded.SettingsEthernet
                        systemSnapshot.isConnected -> Icons.Rounded.Wifi
                        else -> Icons.Rounded.WifiOff
                    },
                    badgeShape = HearthOrganicShapes.Clover4Leaf,
                    label = "Network & Audio",
                    value = systemSnapshot.networkLabel,
                    subtitle = when {
                        systemSnapshot.bluetoothAudioConnected -> systemSnapshot.audioOutputLabel ?: "Bluetooth audio"
                        systemSnapshot.isConnected -> "Online · Ready"
                        else -> "Offline"
                    },
                    metaChip = if (systemSnapshot.bluetoothAudioConnected) "BT Audio" else null,
                    metaIcon = if (systemSnapshot.bluetoothAudioConnected) Icons.Rounded.BluetoothAudio else null,
                    pinnedToHome = showHomeWidgets && WidgetKind.NETWORK in pinnedHomeWidgets,
                    focused = active && focusIndex == 5,
                ) { onFocusIndex(5); onAction(WidgetAction.OpenNetwork) }
            }
        }

        // Row 2: Storage, Memory, Profile (indices 6, 7, 8)
        item(key = "row2", contentType = "widgetRow") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DashboardWidgetCard(
                    modifier = Modifier.weight(1f),
                    kind = WidgetKind.STORAGE,
                    icon = Icons.Rounded.Storage,
                    badgeShape = HearthOrganicShapes.Gem,
                    label = "Storage",
                    value = WidgetMetricsFormatter.percent(systemSnapshot.storageFraction),
                    subtitle = WidgetMetricsFormatter.storageSummary(systemSnapshot.storageUsedGb, systemSnapshot.storageTotalGb),
                    metaChip = WidgetMetricsFormatter.freeSpaceChip(systemSnapshot.storageUsedGb, systemSnapshot.storageTotalGb),
                    progress = systemSnapshot.storageFraction,
                    pinnedToHome = showHomeWidgets && WidgetKind.STORAGE in pinnedHomeWidgets,
                    focused = active && focusIndex == 6,
                ) { onFocusIndex(6); onAction(WidgetAction.RefreshSystem) }

                DashboardWidgetCard(
                    modifier = Modifier.weight(1f),
                    kind = WidgetKind.MEMORY,
                    icon = Icons.Rounded.Memory,
                    badgeShape = HearthOrganicShapes.SoftBurst,
                    label = "Memory",
                    value = WidgetMetricsFormatter.percent(systemSnapshot.memoryFraction),
                    subtitle = WidgetMetricsFormatter.memorySummary(systemSnapshot.memoryUsedGb, systemSnapshot.memoryTotalGb),
                    metaChip = WidgetMetricsFormatter.freeSpaceChip(systemSnapshot.memoryUsedGb, systemSnapshot.memoryTotalGb),
                    progress = systemSnapshot.memoryFraction,
                    pinnedToHome = showHomeWidgets && WidgetKind.MEMORY in pinnedHomeWidgets,
                    focused = active && focusIndex == 7,
                ) { onFocusIndex(7); onAction(WidgetAction.RefreshSystem) }

                DashboardWidgetCard(
                    modifier = Modifier.weight(1f),
                    kind = WidgetKind.PROFILE,
                    icon = Icons.Rounded.AccountCircle,
                    badgeShape = HearthOrganicShapes.Arch,
                    label = "Profile",
                    value = userName.ifBlank { "Switch" },
                    subtitle = if (userName.isBlank()) "Select TV account" else "Active TV profile",
                    metaChip = "Accounts",
                    pinnedToHome = showHomeWidgets && WidgetKind.PROFILE in pinnedHomeWidgets,
                    focused = active && focusIndex == 8,
                ) { onFocusIndex(8); onAction(WidgetAction.SwitchProfile) }
            }
        }

        // Row 3: Connected Pin-to-Home Toggle Pills (indices 9..14)
        item(key = "pinRow", contentType = "pinToHomeRow") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "PIN TO HOME SHELF",
                        style = HearthEmphasizedType.eyebrow,
                        color = cs.primary,
                    )
                    Text(
                        text = if (showHomeWidgets) "$pinnedRatio pinned" else "Home shelf hidden",
                        style = HearthEmphasizedType.tabularChip,
                        color = cs.onSurfaceVariant,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val kinds = WidgetKind.entries
                    kinds.forEachIndexed { i, kind ->
                        val itemIdx = WidgetDashboardNav.PIN_ROW_START + i
                        val isPinned = kind in pinnedHomeWidgets
                        ConnectedPillSegment(
                            label = WidgetMetricsFormatter.displayTitle(kind),
                            index = i,
                            count = kinds.size,
                            selected = isPinned,
                            focused = active && focusIndex == itemIdx,
                            leadingIcon = if (isPinned) Icons.Rounded.Check else Icons.Rounded.PushPin,
                            modifier = Modifier.weight(1f),
                            onClick = { onFocusIndex(itemIdx); onAction(WidgetAction.TogglePinWidget(kind)) },
                        )
                    }
                }
            }
        }

        // Row 4: Connected M3E Quick Actions (indices 15, 16, 17, 18)
        item(key = "shortcuts", contentType = "shortcutRow") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "QUICK ACTIONS",
                    style = HearthEmphasizedType.eyebrow,
                    color = cs.primary,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    ShortcutTile("Settings", Icons.Rounded.Settings, index = 0, count = 4, active && focusIndex == 15, Modifier.weight(1f)) {
                        onFocusIndex(15); onAction(WidgetAction.OpenSettings)
                    }
                    ShortcutTile("Display", Icons.Rounded.DisplaySettings, index = 1, count = 4, active && focusIndex == 16, Modifier.weight(1f)) {
                        onFocusIndex(16); onAction(WidgetAction.OpenDisplay)
                    }
                    ShortcutTile("Default Home", Icons.Rounded.Home, index = 2, count = 4, active && focusIndex == 17, Modifier.weight(1f)) {
                        onFocusIndex(17); onAction(WidgetAction.SetDefaultHome)
                    }
                    ShortcutTile("Add Widget", Icons.Rounded.Add, index = 3, count = 4, active && focusIndex == 18, Modifier.weight(1f), accent = true) {
                        onFocusIndex(18); onAction(WidgetAction.AddAppWidget)
                    }
                }
            }
        }

        // Row 5: Pinned Android AppWidgets (if any)
        if (pinnedWidgets.isNotEmpty()) {
            item(key = "pinned", contentType = "pinnedWidgets") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PINNED ANDROID WIDGETS",
                        style = HearthEmphasizedType.eyebrow,
                        color = cs.primary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        pinnedWidgets.forEachIndexed { idx, widget ->
                            val itemIndex = WidgetDashboardNav.PINNED_APP_WIDGETS_START + idx
                            Surface(
                                modifier = Modifier
                                    .width(320.dp)
                                    .height(168.dp)
                                    .focusEmphasis(active && focusIndex == itemIndex, 24.dp, HearthShapes.CornerExtraLarge, 1.04f)
                                    .clickable { onFocusIndex(itemIndex); onAction(WidgetAction.RemoveAppWidget(widget.appWidgetId)) },
                                shape = RoundedCornerShape(24.dp),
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
}

@Composable
private fun DashboardWidgetCard(
    kind: WidgetKind,
    icon: ImageVector,
    badgeShape: Shape,
    label: String,
    value: String,
    subtitle: String,
    pinnedToHome: Boolean,
    focused: Boolean,
    modifier: Modifier = Modifier,
    valueSuffix: String? = null,
    metaChip: String? = null,
    metaIcon: ImageVector? = null,
    progress: Float? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val tone = HearthPalettes.widgetTone(kind, cs)
    val bg by animateColorAsState(
        targetValue = if (focused) tone.focusedContainer else tone.container,
        animationSpec = HearthMotion.effects(reduced),
        label = "widgetBg",
    )
    val cardBrush = remember(bg, tone.accent, focused) {
        Brush.linearGradient(
            listOf(
                lerp(bg, tone.accent, if (focused) 0.16f else 0.08f),
                bg,
            ),
        )
    }

    Box(
        modifier = modifier
            .height(164.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(
                focused = focused,
                baseCorner = 24.dp,
                focusedCorner = HearthShapes.CornerExtraLarge,
                scale = 1.04f,
                ringColor = tone.accent,
            )
            .seasonalSnowCap(
                cornerInset = 22.dp,
                maxHeight = 4.6.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = label.hashCode(),
                catchChance = 0.54f,
            )
            .background(cardBrush)
            .clickable(onClick = onClick),
    ) {
        // Subtle expressive organic watermark shape in top-right corner
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 20.dp, y = (-16).dp)
                .size(92.dp)
                .clip(badgeShape)
                .background(tone.accent.copy(alpha = if (focused) 0.16f else 0.09f)),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top header: organic badge + label + pin status indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OrganicIconBadge(
                        icon = icon,
                        shape = badgeShape,
                        containerColor = tone.badgeContainer,
                        iconTint = tone.badgeIcon,
                        size = 34.dp,
                        iconSize = 18.dp,
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall.flex(Axes(wght = 660f, rond = 80f)),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = HearthShapes.Pill,
                    color = if (pinnedToHome) tone.badgeContainer.copy(alpha = 0.90f) else cs.surfaceContainerHighest.copy(alpha = 0.72f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            tint = if (pinnedToHome) tone.badgeIcon else cs.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = if (pinnedToHome) "Home" else "Hidden",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pinnedToHome) tone.badgeIcon else cs.onSurfaceVariant.copy(alpha = 0.75f),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Bottom live metric block with crisp tabular numerals (`tnum`)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.displaySmall.flex(
                            Axes(wght = 760f, wdth = 96f, rond = 94f),
                        ).tabular(),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (valueSuffix != null) {
                        Text(
                            text = valueSuffix,
                            style = MaterialTheme.typography.titleMedium.flex(
                                Axes(wght = 680f, wdth = 94f, rond = 90f),
                            ).tabular(),
                            color = tone.accent,
                            modifier = Modifier.padding(bottom = 5.dp),
                            maxLines = 1,
                        )
                    }
                }
                if (progress != null) {
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(CircleShape),
                        color = tone.accent,
                        trackColor = cs.surfaceContainerHighest.copy(alpha = 0.75f),
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {},
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = cs.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (metaChip != null) {
                        TonalBadgePill(
                            text = metaChip,
                            containerColor = cs.surfaceContainerHighest.copy(alpha = 0.76f),
                            contentColor = cs.onSurface,
                            icon = metaIcon,
                            tabular = true,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShortcutTile(
    title: String,
    icon: ImageVector,
    index: Int,
    count: Int,
    focused: Boolean,
    modifier: Modifier = Modifier,
    accent: Boolean = false,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val corners = HearthShapes.connectedSegmentCorners(index, count, selected = focused, outer = 26.dp, inner = 8.dp)
    val ts by animateDpAsState(corners.topStart, HearthMotion.fastSpatial(reduced), label = "qaTS")
    val te by animateDpAsState(corners.topEnd, HearthMotion.fastSpatial(reduced), label = "qaTE")
    val be by animateDpAsState(corners.bottomEnd, HearthMotion.fastSpatial(reduced), label = "qaBE")
    val bs by animateDpAsState(corners.bottomStart, HearthMotion.fastSpatial(reduced), label = "qaBS")
    val shape = RoundedCornerShape(topStart = ts, topEnd = te, bottomEnd = be, bottomStart = bs)

    val containerColor by animateColorAsState(
        targetValue = when {
            focused && accent -> cs.primary
            focused -> cs.secondaryContainer
            accent -> cs.primaryContainer.copy(alpha = 0.85f)
            else -> cs.surfaceContainerHigh
        },
        animationSpec = HearthMotion.effects(reduced),
        label = "qaBg",
    )

    Surface(
        modifier = modifier
            .height(64.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasisShape(focused, shape, scale = 1.03f)
            .seasonalSnowCap(
                cornerInset = 16.dp,
                maxHeight = 4.0.dp,
                shedVersion = if (focused) LocalPressPulse.current else 0,
                seedBias = title.hashCode(),
                catchChance = 0.52f,
            )
            .clickable(onClick = onClick),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    focused && accent -> cs.onPrimary
                    focused -> cs.onSecondaryContainer
                    accent -> cs.onPrimaryContainer
                    else -> cs.primary
                },
                modifier = Modifier.size(21.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.flex(Axes(wght = 720f, wdth = 100f, rond = 90f)),
                color = when {
                    focused && accent -> cs.onPrimary
                    focused -> cs.onSecondaryContainer
                    accent -> cs.onPrimaryContainer
                    else -> cs.onSurface
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
