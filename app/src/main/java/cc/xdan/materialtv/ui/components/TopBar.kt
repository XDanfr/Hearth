package cc.xdan.materialtv.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsEthernet
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.model.ClockStyle
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.ui.LauncherTab
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthOrganicShapes
import cc.xdan.materialtv.ui.theme.HearthShapes
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val clockFmt24 = DateTimeFormatter.ofPattern("HH:mm")
private val clockFmt12 = DateTimeFormatter.ofPattern("h:mm a")

/**
 * Expressive M3E Top Navigation Bar:
 * - Left: Connected pill tab group where the active tab morphs smoothly into a full pill.
 * - Right: Expressive Clock & Status Pill (organic badge, network, Bluetooth audio, weather temp, tabular clock)
 *   plus Profile, Search, and System action buttons.
 */
@Composable
fun TopBar(
    tab: LauncherTab,
    barFocus: Boolean,
    topActionFocus: Int,
    showClock: Boolean,
    clock24Hour: Boolean,
    clockStyle: ClockStyle,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
    onTab: (LauncherTab) -> Unit,
    onProfile: () -> Unit,
    onSearch: () -> Unit,
    onPower: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Connected M3E pill group for top-level navigation tabs
        Surface(
            shape = HearthShapes.Pill,
            color = cs.surfaceContainer.copy(alpha = 0.72f),
        ) {
            Row(
                modifier = Modifier.padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val tabs = LauncherTab.entries
                tabs.forEachIndexed { idx, t ->
                    val sel = t == tab
                    val focused = sel && barFocus && topActionFocus == -1
                    ConnectedPillSegment(
                        label = t.label,
                        index = idx,
                        count = tabs.size,
                        selected = sel,
                        focused = focused,
                        onClick = { onTab(t) },
                        outerCorner = HearthShapes.CornerExtraLarge,
                        innerCorner = 6.dp,
                        snowBias = t.ordinal * 19 + 5,
                    )
                }
            }
        }

        Spacer(Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpressiveStatusClockPill(
                showClock = showClock,
                clock24Hour = clock24Hour,
                clockStyle = clockStyle,
                systemSnapshot = systemSnapshot,
                weather = weather,
            )
            TopIconButton(
                icon = Icons.Rounded.AccountCircle,
                contentDescription = "Profile",
                focused = barFocus && topActionFocus == 0,
                onClick = onProfile,
            )
            TopIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search",
                focused = barFocus && topActionFocus == 1,
                onClick = onSearch,
            )
            TopIconButton(
                icon = Icons.Rounded.PowerSettingsNew,
                contentDescription = "System",
                focused = barFocus && topActionFocus == 2,
                onClick = onPower,
            )
        }
    }
}

/** Leaf composable isolating clock ticks so TopBar & status badges never recompose each minute. */
@Composable
private fun ClockText(clock24Hour: Boolean) {
    val time by produceState(LocalTime.now()) {
        while (true) {
            val nowMs = System.currentTimeMillis()
            val delayMs = (60_000L - (nowMs % 60_000L) + 120L).coerceIn(1_000L, 60_500L)
            delay(delayMs)
            value = LocalTime.now()
        }
    }
    Text(
        text = time.format(if (clock24Hour) clockFmt24 else clockFmt12),
        style = HearthEmphasizedType.clockPill,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

/**
 * Unified tonal status & clock pill featuring live network state, Bluetooth audio indicator,
 * live weather chip, and tabular-numeral (`tnum`) expressive clock with an organic polygon badge.
 */
@Composable
private fun ExpressiveStatusClockPill(
    showClock: Boolean,
    clock24Hour: Boolean,
    clockStyle: ClockStyle,
    systemSnapshot: SystemSnapshot,
    weather: WeatherState,
) {
    val cs = MaterialTheme.colorScheme

    val netIcon = when {
        systemSnapshot.isEthernet -> Icons.Rounded.SettingsEthernet
        systemSnapshot.isConnected -> Icons.Rounded.Wifi
        else -> Icons.Rounded.WifiOff
    }
    val netTint = if (systemSnapshot.isConnected) cs.onSurfaceVariant else cs.error

    if (clockStyle == ClockStyle.MINIMAL) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp),
        ) {
            Icon(netIcon, systemSnapshot.networkLabel, tint = netTint, modifier = Modifier.size(19.dp))
            if (systemSnapshot.bluetoothAudioConnected) {
                Icon(Icons.Rounded.BluetoothAudio, "Bluetooth audio", tint = cs.tertiary, modifier = Modifier.size(19.dp))
            }
            if (showClock) {
                ClockText(clock24Hour = clock24Hour)
            }
        }
        return
    }

    val expressivePill = clockStyle == ClockStyle.EXPRESSIVE
    Surface(
        shape = HearthShapes.Pill,
        color = if (expressivePill) cs.surfaceContainerHigh.copy(alpha = 0.86f) else cs.surfaceContainer.copy(alpha = 0.72f),
    ) {
        Row(
            modifier = Modifier.padding(
                start = if (expressivePill) 10.dp else 12.dp,
                end = if (showClock) 16.dp else 12.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            if (expressivePill) {
                // Organic cached M3E polygon status emblem
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(HearthOrganicShapes.Cookie7Sided)
                        .background(if (systemSnapshot.isConnected) cs.primaryContainer else cs.errorContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = netIcon,
                        contentDescription = systemSnapshot.networkLabel,
                        tint = if (systemSnapshot.isConnected) cs.onPrimaryContainer else cs.onErrorContainer,
                        modifier = Modifier.size(14.dp),
                    )
                }
            } else {
                Icon(netIcon, systemSnapshot.networkLabel, tint = netTint, modifier = Modifier.size(18.dp))
            }

            if (systemSnapshot.bluetoothAudioConnected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(HearthOrganicShapes.SoftBurst)
                        .background(cs.tertiaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BluetoothAudio,
                        contentDescription = systemSnapshot.audioOutputLabel ?: "Bluetooth audio",
                        tint = cs.onTertiaryContainer,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }

            if (expressivePill && weather.temperatureC != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(HearthShapes.Pill)
                        .background(cs.secondaryContainer.copy(alpha = 0.72f))
                        .padding(horizontal = 9.dp, vertical = 3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = weather.condition,
                        tint = cs.onSecondaryContainer,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = "${weather.temperatureC}°",
                        style = HearthEmphasizedType.tabularChip,
                        color = cs.onSecondaryContainer,
                    )
                }
            }

            if (showClock) {
                ClockText(clock24Hour = clock24Hour)
            }
        }
    }
}

@Composable
private fun TopIconButton(
    icon: ImageVector,
    contentDescription: String,
    focused: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(42.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, baseCorner = 21.dp, focusedCorner = 21.dp, scale = 1.1f)
            .clip(CircleShape)
            .background(if (focused) cs.primaryContainer else cs.surfaceContainer.copy(alpha = 0.65f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (focused) cs.onPrimaryContainer else cs.onSurfaceVariant,
            modifier = Modifier.size(21.dp),
        )
    }
}
