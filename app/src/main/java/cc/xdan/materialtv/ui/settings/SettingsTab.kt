package cc.xdan.materialtv.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.model.AccentPresets
import cc.xdan.materialtv.model.WatchNextStatus
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap

data class SettingEntry(
    val section: String,
    val title: String,
    val valueText: String,
    val swatchArgb: Long? = null,
    val onActivate: () -> Unit,
    val onStep: ((Int) -> Unit)? = null,
)

@Composable
fun SettingsTab(
    entries: List<SettingEntry>,
    focusIdx: Int,
    active: Boolean,
    watchNextStatus: WatchNextStatus,
    onSelect: (Int) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(focusIdx) {
        if (focusIdx in entries.indices) {
            listState.animateScrollToItem(focusIdx)
        }
    }
    Column(
        modifier = Modifier.fillMaxSize(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 48.dp, end = 48.dp, top = 2.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            val statusText = when (watchNextStatus) {
                WatchNextStatus.AVAILABLE -> "Watch Next: Live"
                WatchNextStatus.EMPTY -> "Watch Next: Empty"
                WatchNextStatus.PERMISSION_RESTRICTED -> "Watch Next: Restricted"
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Text(
                    text = statusText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 6.dp, bottom = 52.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(entries) { idx, entry ->
                val showHeader = idx == 0 || entries[idx - 1].section != entry.section
                Column {
                    if (showHeader) {
                        Text(
                            text = entry.section,
                            style = MaterialTheme.typography.titleMedium.flex(Axes(wght = 740f, wdth = 102f, rond = 100f)),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 6.dp, top = if (idx == 0) 0.dp else 12.dp, bottom = 6.dp),
                        )
                    }
                    val focused = active && idx == focusIdx
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(LocalPressPulse.current, focused, depth = 0.98f)
                            .focusEmphasis(focused, 18.dp, 22.dp, 1.015f)
                            .seasonalSnowCap(
                                cornerInset = 16.dp,
                                maxHeight = 4.2.dp,
                                shedVersion = if (focused) LocalPressPulse.current else 0,
                                seedBias = entry.title.hashCode(),
                                catchChance = 0.50f,
                            )
                            .clickable { onSelect(idx); entry.onActivate() },
                        shape = RoundedCornerShape(18.dp),
                        color = if (focused) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 22.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium.flex(Axes(wght = if (focused) 740f else 580f, wdth = 100f, rond = 80f)),
                                color = if (focused) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                entry.swatchArgb?.let { argb ->
                                    Box(
                                        Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(Color(argb)),
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = entry.valueText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (focused) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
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

fun accentNameFor(argb: Long): String =
    AccentPresets.firstOrNull { it.second == argb }?.first ?: "Custom"
