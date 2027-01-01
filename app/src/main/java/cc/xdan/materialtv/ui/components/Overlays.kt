package cc.xdan.materialtv.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import java.time.LocalTime
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.ReleaseInfo
import cc.xdan.materialtv.data.TvPlatformHelper
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.ShelfIds
import cc.xdan.materialtv.model.SpotlightMode
import cc.xdan.materialtv.model.ThemeMode
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.reactive
import cc.xdan.materialtv.ui.theme.seasonalSnowCap

/** Simple expressive modal menu used for Hold Quick Actions and System menu. */
@Composable
fun MenuOverlay(
    title: String,
    subtitle: String? = null,
    items: List<String>,
    focusIdx: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    AnimatedVisibility(true, enter = fadeIn() + scaleIn(initialScale = 0.96f), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 380.dp, max = 520.dp)
                    .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 53, catchChance = 0.56f)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(32.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.emphasized(220f),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    subtitle?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 4.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        items.forEachIndexed { idx, label ->
                            val focused = idx == focusIdx
                            val shape = HearthShapes.segmentedItemShape(idx, items.size, outer = 24.dp, inner = 6.dp)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressBounce(LocalPressPulse.current, focused, depth = 0.96f)
                                    .focusEmphasisShape(focused, shape, 1.02f)
                                    .clickable { onPick(idx) },
                                shape = shape,
                                color = if (focused) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                                    style = MaterialTheme.typography.titleMedium.flex(
                                        Axes(wght = if (focused) 760f else 520f, wdth = if (focused) 104f else 98f, rond = 100f),
                                    ),
                                    color = if (focused) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Option entry for [OptionPickerOverlay]. */
data class PickerOption(
    val label: String,
    val swatchArgb: Long? = null,
    val selected: Boolean = false,
)

/** Expressive 10-foot picker modal used by multi-choice settings. */
@Composable
fun OptionPickerOverlay(
    title: String,
    options: List<PickerOption>,
    focusIdx: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    LaunchedEffect(focusIdx) {
        if (focusIdx in options.indices) {
            listState.animateScrollToItem(focusIdx)
        }
    }
    AnimatedVisibility(true, enter = fadeIn() + scaleIn(initialScale = 0.96f), exit = fadeOut()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.64f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 400.dp, max = 520.dp)
                    .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 57, catchChance = 0.56f)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(32.dp),
                color = cs.surfaceContainer,
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall.emphasized(220f),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.heightIn(max = 460.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        itemsIndexed(options) { idx, option ->
                            val focused = idx == focusIdx
                            val shape = HearthShapes.segmentedItemShape(idx, options.size, outer = 24.dp, inner = 6.dp)
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pressBounce(LocalPressPulse.current, focused, depth = 0.96f)
                                    .focusEmphasisShape(focused, shape, 1.02f)
                                    .clickable { onPick(idx) },
                                shape = shape,
                                color = if (focused) cs.primaryContainer else cs.surfaceContainerHigh,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        option.swatchArgb?.let { argb ->
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(argb)),
                                            )
                                        }
                                        Text(
                                            text = option.label,
                                            style = MaterialTheme.typography.titleMedium.flex(
                                                Axes(
                                                    wght = when {
                                                        focused -> 760f
                                                        option.selected -> 680f
                                                        else -> 520f
                                                    },
                                                    wdth = if (focused) 104f else 98f,
                                                    rond = 100f,
                                                ),
                                            ),
                                            color = if (focused) cs.onPrimaryContainer else cs.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (option.selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (focused) cs.onPrimaryContainer else cs.primary,
                                            modifier = Modifier.size(20.dp),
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

/**
 * Interactive shelf ordering & visibility overlay.
 * Up/Down selects shelf, Left/Right moves up/down in order, OK toggles visibility.
 */
@Composable
fun ShelfOrderOverlay(
    shelfOrder: List<String>,
    hiddenShelves: Set<String>,
    focusIdx: Int,
    onToggle: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 460.dp, max = 560.dp)
                .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 61, catchChance = 0.56f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(32.dp),
            color = cs.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Shelf order",
                    style = MaterialTheme.typography.headlineSmall.emphasized(220f),
                    color = cs.onSurface,
                )
                Text(
                    text = "Left / Right to reorder · OK to toggle",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    shelfOrder.forEachIndexed { idx, id ->
                        val focused = idx == focusIdx
                        val hidden = id in hiddenShelves
                        val shape = HearthShapes.segmentedItemShape(idx, shelfOrder.size, outer = 24.dp, inner = 6.dp)
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusEmphasisShape(focused, shape, 1.02f)
                                .clickable { onToggle(id) },
                            shape = shape,
                            color = if (focused) cs.primaryContainer else cs.surfaceContainerHigh,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "${idx + 1}.  ${ShelfIds.labelFor(id)}",
                                    style = MaterialTheme.typography.titleMedium.flex(
                                        Axes(wght = if (focused) 740f else 540f, rond = 90f),
                                    ),
                                    color = if (hidden) cs.onSurfaceVariant.copy(alpha = 0.55f)
                                    else if (focused) cs.onPrimaryContainer else cs.onSurface,
                                )
                                Icon(
                                    imageVector = if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = if (hidden) cs.onSurfaceVariant.copy(alpha = 0.55f) else cs.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

internal const val ONBOARDING_STEP_COUNT = 5

internal fun onboardingActionCount(step: Int): Int = when (step) {
    0 -> 2
    1 -> 3
    2 -> 5
    3 -> 5
    else -> 6
}

/**
 * 5-step personalized first-run onboarding wizard & TV setup assistant.
 */
@Composable
fun OnboardingOverlay(
    step: Int,
    userName: String,
    selectedPlatform: TvPlatform,
    detectedSummary: String,
    themeLabel: String,
    themeSwatchArgb: Long?,
    themeMode: ThemeMode,
    seasonalTouches: Boolean,
    spotlightMode: SpotlightMode,
    separateGames: Boolean,
    weatherCity: String,
    accessibilityActive: Boolean,
    focusIdx: Int,
    onAction: (Int) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val safeStep = step.coerceIn(0, ONBOARDING_STEP_COUNT - 1)
    val hour = remember { LocalTime.now().hour }
    val greetingPreview = remember(hour, userName) {
        Greetings.line(Greetings.forHour(hour, 2026L), userName)
    }
    val guidance = TvPlatformHelper.guidanceFor(selectedPlatform)

    val title: String
    val subtitle: String?
    val actions: List<String>
    val primaryIdx: Int

    when (safeStep) {
        0 -> {
            title = "Welcome to Hearth"
            subtitle = "Let's make your TV feel yours."
            actions = listOf("Get started", "Skip setup")
            primaryIdx = 0
        }
        1 -> {
            title = "What should we call you?"
            subtitle = null
            actions = listOf(
                if (userName.isBlank()) "Set your name" else "Name: $userName",
                if (userName.isBlank()) "Skip" else "Continue",
                "Back",
            )
            primaryIdx = 1
        }
        2 -> {
            title = "Make it yours"
            subtitle = null
            actions = listOf(
                "Accent: $themeLabel",
                "Theme mode: ${themeMode.label}",
                "Seasonal touches: ${if (seasonalTouches) "On" else "Off"}",
                "Continue",
                "Back",
            )
            primaryIdx = 3
        }
        3 -> {
            title = "Set up your Home"
            subtitle = null
            actions = listOf(
                "Top spotlight: ${spotlightMode.label}",
                "Separate Games: ${if (separateGames) "On" else "Off"}",
                "Weather city: $weatherCity",
                "Continue",
                "Back",
            )
            primaryIdx = 3
        }
        else -> {
            title = "Default Home"
            subtitle = null
            actions = listOf(
                "Device: ${selectedPlatform.label}",
                "1. Allow Restricted Settings (App Info)",
                if (accessibilityActive) "2. Accessibility Override: Active" else "2. Open Accessibility Settings",
                "Open Default Home Selector",
                "Finish",
                "Back",
            )
            primaryIdx = 4
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(cs.surface.copy(alpha = 0.96f))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 560.dp, max = 720.dp)
                .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 71, catchChance = 0.56f),
            shape = RoundedCornerShape(30.dp),
            color = cs.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 32.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (i in 0 until ONBOARDING_STEP_COUNT) {
                            Box(
                                modifier = Modifier
                                    .width(if (i == safeStep) 36.dp else 16.dp)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            i == safeStep -> cs.primary
                                            i < safeStep -> cs.primary.copy(alpha = 0.45f)
                                            else -> cs.surfaceContainerHighest
                                        },
                                    ),
                            )
                        }
                    }
                    Text(
                        text = if (safeStep == 4) detectedSummary else "${safeStep + 1} of $ONBOARDING_STEP_COUNT",
                        style = MaterialTheme.typography.labelLarge,
                        color = cs.primary,
                    )
                }

                Spacer(Modifier.height(2.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.emphasized(240f),
                    color = cs.onSurface,
                )

                subtitle?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.titleMedium,
                        color = cs.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }

                if (safeStep == 1) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = greetingPreview,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                            style = MaterialTheme.typography.headlineSmall.emphasized(200f),
                            color = cs.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (safeStep == 4) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cs.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = guidance.recommendation,
                                style = MaterialTheme.typography.titleSmall.flex(Axes(wght = 740f, rond = 90f)),
                                color = cs.onSurface,
                            )
                            Text(
                                text = guidance.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                lineHeight = MaterialTheme.typography.bodySmall.lineHeight,
                            )
                        }
                    }
                }

                actions.forEachIndexed { idx, label ->
                    val focused = idx == focusIdx
                    val isPrimary = idx == primaryIdx
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(LocalPressPulse.current, focused, depth = 0.97f)
                            .focusEmphasis(focused, 16.dp, 20.dp, 1.02f)
                            .clickable { onAction(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            focused && isPrimary -> cs.primary
                            focused -> cs.secondaryContainer
                            isPrimary -> cs.primaryContainer
                            else -> cs.surfaceContainerHigh
                        },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = if (safeStep == 4) 9.dp else 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.flex(
                                    Axes(wght = if (focused || isPrimary) 740f else 540f, rond = 100f),
                                ),
                                color = when {
                                    focused && isPrimary -> cs.onPrimary
                                    focused -> cs.onSecondaryContainer
                                    isPrimary -> cs.onPrimaryContainer
                                    else -> cs.onSurface
                                },
                            )
                            if (safeStep == 2 && idx == 0 && themeSwatchArgb != null) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(themeSwatchArgb)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Shown on launch after updates when the device relies on Accessibility Override
 * (and Hearth is not the default Home app), reminding the user to re-enable it.
 */
@Composable
fun AccessibilityReminderOverlay(
    platform: TvPlatform,
    focusIdx: Int,
    onAction: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val guidance = TvPlatformHelper.guidanceFor(platform)
    val actions = listOf(
        "1. Allow Restricted Settings (App Info)",
        "2. Open Accessibility Settings",
        "Later",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 480.dp, max = 660.dp)
                .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 89, catchChance = 0.56f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(30.dp),
            color = cs.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Re-enable Accessibility",
                    style = MaterialTheme.typography.headlineSmall.emphasized(220f),
                    color = cs.onSurface,
                )
                Text(
                    text = "Android TV can turn off Hearth's Home override after an update. " + guidance.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                )
                actions.forEachIndexed { idx, label ->
                    val focused = idx == focusIdx
                    val isPrimary = idx == 1
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(LocalPressPulse.current, focused, depth = 0.97f)
                            .focusEmphasis(focused, 16.dp, 20.dp, 1.02f)
                            .clickable { onAction(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            focused && isPrimary -> cs.primary
                            focused -> cs.secondaryContainer
                            isPrimary -> cs.primaryContainer
                            else -> cs.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.titleSmall.flex(Axes(wght = if (focused || isPrimary) 740f else 540f, rond = 100f)),
                            color = when {
                                focused && isPrimary -> cs.onPrimary
                                focused -> cs.onSecondaryContainer
                                isPrimary -> cs.onPrimaryContainer
                                else -> cs.onSurface
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Auto-update prompt overlay for GitHub Releases. */
@Composable
fun UpdateOverlay(
    release: ReleaseInfo,
    isDownloading: Boolean,
    progress: Float,
    focusIdx: Int,
    onAction: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val sizeLabel = if (release.apkSizeBytes > 0L) {
        " · %.1f MB".format(release.apkSizeBytes / (1024f * 1024f))
    } else ""
    val actions = listOf(
        if (isDownloading) "Downloading… ${(progress * 100).toInt()}%" else "Download & Install",
        "Later",
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.68f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .widthIn(min = 440.dp, max = 580.dp)
                .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 83, catchChance = 0.56f)
                .clickable(enabled = false) {},
            shape = RoundedCornerShape(30.dp),
            color = cs.surfaceContainer,
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Update available",
                    style = MaterialTheme.typography.headlineSmall.emphasized(220f),
                    color = cs.onSurface,
                )
                Text(
                    text = "${release.tagName}$sizeLabel",
                    style = MaterialTheme.typography.titleSmall,
                    color = cs.primary,
                )
                if (release.notes.isNotBlank()) {
                    Text(
                        text = release.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 6,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isDownloading) {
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
                actions.forEachIndexed { idx, label ->
                    val focused = idx == focusIdx
                    val isPrimary = idx == 0
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusEmphasis(focused, 16.dp, 20.dp, 1.02f)
                            .clickable(enabled = !isDownloading || idx == 1) { onAction(idx) },
                        shape = RoundedCornerShape(16.dp),
                        color = when {
                            focused && isPrimary -> cs.primary
                            focused -> cs.secondaryContainer
                            isPrimary -> cs.primaryContainer
                            else -> cs.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                            style = MaterialTheme.typography.titleSmall.flex(Axes(wght = 740f, rond = 100f)),
                            color = when {
                                focused && isPrimary -> cs.onPrimary
                                focused -> cs.onSecondaryContainer
                                isPrimary -> cs.onPrimaryContainer
                                else -> cs.onSurface
                            },
                        )
                    }
                }
            }
        }
    }
}

/** 10-foot on-screen keyboard overlay ported from Material-Frontend's RenameOverlay. */
@Composable
fun TextInputOverlay(
    heading: String,
    text: String,
    keys: List<List<String>>,
    kr: Int,
    kc: Int,
    onKeyClick: (Int, Int) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .padding(horizontal = 64.dp, vertical = 56.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            Text(heading, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = text + "▏",
                style = MaterialTheme.typography.displaySmall.emphasized(220f),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                keys.forEachIndexed { r, rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        rowKeys.forEachIndexed { c, k ->
                            val f = r == kr && c == kc
                            val w = when {
                                k.length > 3 -> 124.dp
                                k.length > 1 -> 88.dp
                                else -> 56.dp
                            }
                            Box(
                                modifier = Modifier
                                    .size(width = w, height = 54.dp)
                                    .pressBounce(LocalPressPulse.current, f, depth = 0.88f)
                                    .focusEmphasis(f, 24.dp, 14.dp, 1.08f)
                                    .background(
                                        when {
                                            f -> MaterialTheme.colorScheme.primaryContainer
                                            k == "SAVE" || k == "DONE" -> MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                    )
                                    .clickable { onKeyClick(r, c) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = k,
                                    style = MaterialTheme.typography.titleMedium.reactive(f) {
                                        copy(wght = 860f, wdth = 112f, rond = 100f)
                                    },
                                    color = if (f) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

sealed interface SearchHit {
    data class App(val item: AppItem) : SearchHit
    data class Watch(val item: WatchNextItem) : SearchHit
}

@Composable
fun SearchOverlay(
    appRepo: AppRepository,
    query: String,
    keys: List<List<String>>,
    kr: Int,
    kc: Int,
    inResults: Boolean,
    resultIdx: Int,
    results: List<SearchHit>,
    onKeyClick: (Int, Int) -> Unit,
    onResultClick: (SearchHit) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
            .padding(horizontal = 56.dp, vertical = 48.dp),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .width(680.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("Search", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = (if (query.isEmpty()) "Type…" else query) + "▏",
                style = MaterialTheme.typography.displaySmall.emphasized(200f),
                color = if (query.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                keys.forEachIndexed { r, rowKeys ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowKeys.forEachIndexed { c, k ->
                            val f = !inResults && r == kr && c == kc
                            val w = if (k.length > 2) 118.dp else 52.dp
                            Box(
                                modifier = Modifier
                                    .size(width = w, height = 50.dp)
                                    .focusEmphasis(f, 22.dp, 14.dp, 1.08f)
                                    .background(if (f) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh)
                                    .clickable { onKeyClick(r, c) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = k,
                                    style = MaterialTheme.typography.titleSmall.flex(Axes(wght = if (f) 800f else 560f, rond = 100f)),
                                    color = if (f) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(420.dp)
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "${results.size}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            results.take(7).forEachIndexed { idx, hit ->
                val f = inResults && idx == resultIdx
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusEmphasis(f, 18.dp, 20.dp, 1.03f)
                        .background(if (f) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.6f))
                        .clickable { onResultClick(hit) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (hit) {
                        is SearchHit.App -> {
                            val icon = rememberAppIcon(appRepo, hit.item)
                            if (icon != null) {
                                Image(icon, hit.item.displayLabel, Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)), contentScale = ContentScale.Fit)
                            }
                            Column {
                                Text(hit.item.displayLabel, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(hit.item.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        is SearchHit.Watch -> {
                            Column {
                                Text(hit.item.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(hit.item.appName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
