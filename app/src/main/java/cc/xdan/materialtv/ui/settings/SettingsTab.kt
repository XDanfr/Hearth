package cc.xdan.materialtv.ui.settings

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.model.AccentPresets
import cc.xdan.materialtv.model.WatchNextStatus
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.focusEmphasisShape
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthOrganicShapes
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap

data class SettingEntry(
    val section: String,
    val title: String,
    val valueText: String,
    val subtitle: String? = null,
    val swatchArgb: Long? = null,
    val onActivate: () -> Unit,
    val onStep: ((Int) -> Unit)? = null,
)

private data class SectionBounds(val indexInSection: Int, val sectionCount: Int)

/**
 * M3 Expressive Segmented Settings Screen:
 * Each settings section forms a cohesive segmented card stack (`outer = 26dp / inner = 6dp`)
 * with uppercase eyebrow headers, animated focus colors, and pill value indicators.
 */
@Composable
fun SettingsTab(
    entries: List<SettingEntry>,
    focusIdx: Int,
    active: Boolean,
    watchNextStatus: WatchNextStatus,
    onSelect: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val listState = rememberLazyListState()
    LaunchedEffect(focusIdx) {
        if (focusIdx in entries.indices) {
            listState.animateScrollToItem(focusIdx)
        }
    }

    val boundsByIndex = remember(entries) {
        val out = arrayOfNulls<SectionBounds>(entries.size)
        var start = 0
        while (start < entries.size) {
            val sec = entries[start].section
            var end = start
            while (end + 1 < entries.size && entries[end + 1].section == sec) end++
            val count = end - start + 1
            for (i in start..end) {
                out[i] = SectionBounds(i - start, count)
            }
            start = end + 1
        }
        out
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
            val dotColor = when (watchNextStatus) {
                WatchNextStatus.AVAILABLE -> cs.primary
                WatchNextStatus.EMPTY -> cs.tertiary
                WatchNextStatus.PERMISSION_RESTRICTED -> cs.error
            }
            Surface(
                shape = HearthShapes.Pill,
                color = cs.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(HearthOrganicShapes.SoftBurst)
                            .background(dotColor),
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.onSurfaceVariant,
                    )
                }
            }
        }

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 48.dp, end = 48.dp, top = 4.dp, bottom = 52.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            itemsIndexed(
                items = entries,
                key = { _, e -> "${e.section}:${e.title}" },
                contentType = { _, _ -> "settingRow" },
            ) { idx, entry ->
                val bounds = boundsByIndex[idx] ?: SectionBounds(0, 1)
                val showHeader = bounds.indexInSection == 0
                val shape = HearthShapes.segmentedItemShape(
                    index = bounds.indexInSection,
                    count = bounds.sectionCount,
                    outer = 26.dp,
                    inner = 6.dp,
                )
                val focused = active && idx == focusIdx
                val rowBg by animateColorAsState(
                    targetValue = if (focused) cs.secondaryContainer else cs.surfaceContainerHigh,
                    animationSpec = HearthMotion.effects(reduced),
                    label = "settingRowBg",
                )

                Column {
                    if (showHeader) {
                        Text(
                            text = entry.section.uppercase(),
                            style = HearthEmphasizedType.eyebrow,
                            color = cs.primary,
                            modifier = Modifier.padding(
                                start = 14.dp,
                                top = if (idx == 0) 0.dp else 18.dp,
                                bottom = 8.dp,
                            ),
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(LocalPressPulse.current, focused, depth = 0.985f)
                            .focusEmphasisShape(focused = focused, shape = shape, scale = 1.012f)
                            .seasonalSnowCap(
                                cornerInset = 18.dp,
                                maxHeight = 4.0.dp,
                                shedVersion = if (focused) LocalPressPulse.current else 0,
                                seedBias = entry.title.hashCode(),
                                catchChance = if (bounds.indexInSection == 0) 0.50f else 0f,
                            )
                            .clickable { onSelect(idx); entry.onActivate() },
                        shape = shape,
                        color = rowBg,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = entry.title,
                                    style = MaterialTheme.typography.titleMedium.flex(
                                        Axes(
                                            wght = if (focused) 760f else 580f,
                                            wdth = if (focused) 103f else 100f,
                                            rond = 90f,
                                        ),
                                    ),
                                    color = if (focused) cs.onSecondaryContainer else cs.onSurface,
                                )
                                entry.subtitle?.let { sub ->
                                    Text(
                                        text = sub,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (focused) {
                                            cs.onSecondaryContainer.copy(alpha = 0.78f)
                                        } else {
                                            cs.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                entry.swatchArgb?.let { argb ->
                                    Box(
                                        Modifier
                                            .size(20.dp)
                                            .clip(HearthOrganicShapes.Cookie7Sided)
                                            .background(Color(argb)),
                                    )
                                }
                                Surface(
                                    shape = HearthShapes.Pill,
                                    color = if (focused) cs.primary else cs.surfaceContainerHighest,
                                ) {
                                    Text(
                                        text = entry.valueText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (focused) cs.onPrimary else cs.onSurface,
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
