package cc.xdan.materialtv.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.TonalBadgePill
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.CuratedPalette
import cc.xdan.materialtv.ui.theme.HearthEmphasizedType
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.HearthOrganicShapes
import cc.xdan.materialtv.ui.theme.HearthPalettes
import cc.xdan.materialtv.ui.theme.HearthShapes
import cc.xdan.materialtv.ui.theme.LocalIsDarkTheme
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.emphasized
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.seasonalSnowCap

const val PALETTE_GRID_COLS = 4

@Immutable
data class PaletteSelection(
    val seedColorArgb: Long,
    val colorFromFocused: Boolean,
)

@Immutable
data class AccentPaletteChoice(
    val id: String,
    val name: String,
    val subtitle: String,
    val seedArgb: Long?,
    val isDynamic: Boolean = false,
    val curatedPalette: CuratedPalette? = null,
)

@Immutable
data class TriSwatchColors(
    val primary: Color,
    val secondaryContainer: Color,
    val tertiary: Color,
    val onPrimary: Color,
    val cardContainer: Color,
    val focusedCardContainer: Color,
)

object PaletteSwatchOptions {
    val all: List<AccentPaletteChoice> = listOf(
        AccentPaletteChoice(
            id = "hearth_ember",
            name = "Hearth Ember",
            subtitle = "Warm clay",
            seedArgb = 0xFFFF7854L,
            curatedPalette = HearthPalettes.curated[0],
        ),
        AccentPaletteChoice(
            id = "forest",
            name = "Forest",
            subtitle = "Deep moss",
            seedArgb = 0xFF5CD67AL,
            curatedPalette = HearthPalettes.curated[1],
        ),
        AccentPaletteChoice(
            id = "ocean",
            name = "Ocean",
            subtitle = "Coastal blue",
            seedArgb = 0xFF66B2FFL,
            curatedPalette = HearthPalettes.curated[2],
        ),
        AccentPaletteChoice(
            id = "violet",
            name = "Violet",
            subtitle = "Velvet plum",
            seedArgb = 0xFFC59BFFL,
            curatedPalette = HearthPalettes.curated[3],
        ),
        AccentPaletteChoice(
            id = "rose",
            name = "Rose",
            subtitle = "Petal blush",
            seedArgb = 0xFFFF6B8BL,
            curatedPalette = HearthPalettes.curated[4],
        ),
        AccentPaletteChoice(
            id = "amber",
            name = "Amber",
            subtitle = "Golden glow",
            seedArgb = 0xFFFFC857L,
            curatedPalette = HearthPalettes.curated[5],
        ),
        AccentPaletteChoice(
            id = "midnight_indigo",
            name = "Midnight Indigo",
            subtitle = "Deep twilight",
            seedArgb = 0xFF7B8EFFL,
            curatedPalette = HearthPalettes.curated[6],
        ),
        AccentPaletteChoice(
            id = "dynamic",
            name = "Dynamic Colour",
            subtitle = "Matches focus",
            seedArgb = null,
            isDynamic = true,
            curatedPalette = null,
        ),
    )

    fun resolveInitialFocus(
        selection: PaletteSelection,
        options: List<AccentPaletteChoice> = all,
    ): Int {
        if (selection.colorFromFocused) {
            return options.indexOfFirst { it.isDynamic }.coerceAtLeast(0)
        }
        val exact = options.indexOfFirst { !it.isDynamic && it.seedArgb == selection.seedColorArgb }
        return if (exact >= 0) exact else 0
    }

    fun choiceLabel(
        selection: PaletteSelection,
        options: List<AccentPaletteChoice> = all,
    ): String {
        if (selection.colorFromFocused) return "Dynamic Colour"
        return options.firstOrNull { !it.isDynamic && it.seedArgb == selection.seedColorArgb }?.name
            ?: accentNameFor(selection.seedColorArgb)
    }

    fun triSwatchColors(
        choice: AccentPaletteChoice,
        dark: Boolean,
        activeScheme: ColorScheme,
    ): TriSwatchColors {
        val curated = choice.curatedPalette
        if (curated != null) {
            val scheme = HearthPalettes.buildCuratedScheme(curated, dark = dark)
            return TriSwatchColors(
                primary = scheme.primary,
                secondaryContainer = scheme.secondaryContainer,
                tertiary = scheme.tertiary,
                onPrimary = scheme.onPrimary,
                cardContainer = lerp(activeScheme.surfaceContainerHigh, scheme.primaryContainer, 0.34f),
                focusedCardContainer = lerp(scheme.primaryContainer, scheme.primary, 0.14f),
            )
        }
        return TriSwatchColors(
            primary = activeScheme.primary,
            secondaryContainer = activeScheme.secondaryContainer,
            tertiary = activeScheme.tertiary,
            onPrimary = activeScheme.onPrimary,
            cardContainer = lerp(activeScheme.surfaceContainerHigh, activeScheme.tertiaryContainer, 0.38f),
            focusedCardContainer = lerp(activeScheme.primaryContainer, activeScheme.tertiaryContainer, 0.42f),
        )
    }
}

/**
 * Pure, immutable state machine for live-previewing accent palettes in the swatch grid.
 * Moving focus updates [preview] immediately; pressing Back calls [revert] cleanly back to
 * [original], while Center/OK calls [commit].
 */
@Immutable
data class PalettePreviewSession(
    val original: PaletteSelection,
    val preview: PaletteSelection,
    val focusedIndex: Int,
) {
    val activeSelection: PaletteSelection get() = preview

    val isPreviewingChange: Boolean get() = preview != original

    fun focusIndex(
        index: Int,
        options: List<AccentPaletteChoice> = PaletteSwatchOptions.all,
    ): PalettePreviewSession {
        if (options.isEmpty()) return this
        val safeIdx = index.coerceIn(0, options.lastIndex)
        val choice = options[safeIdx]
        val nextPreview = if (choice.isDynamic) {
            original.copy(colorFromFocused = true)
        } else {
            PaletteSelection(
                seedColorArgb = choice.seedArgb ?: original.seedColorArgb,
                colorFromFocused = false,
            )
        }
        return copy(preview = nextPreview, focusedIndex = safeIdx)
    }

    fun moveGrid(
        deltaRow: Int,
        deltaCol: Int,
        cols: Int = PALETTE_GRID_COLS,
        options: List<AccentPaletteChoice> = PaletteSwatchOptions.all,
    ): PalettePreviewSession {
        if (options.isEmpty() || cols <= 0) return this
        val count = options.size
        val rowCount = (count + cols - 1) / cols
        val curRow = focusedIndex / cols
        val curCol = focusedIndex % cols

        val nextIdx = when {
            deltaCol != 0 -> {
                val targetCol = (curCol + deltaCol + cols) % cols
                val candidate = curRow * cols + targetCol
                if (candidate < count) candidate else count - 1
            }
            deltaRow != 0 -> {
                val targetRow = (curRow + deltaRow + rowCount) % rowCount
                val candidate = targetRow * cols + curCol
                if (candidate < count) candidate else count - 1
            }
            else -> focusedIndex
        }
        return focusIndex(nextIdx, options)
    }

    fun commit(): PaletteSelection = preview

    fun revert(): PaletteSelection = original

    companion object {
        fun start(
            current: PaletteSelection,
            options: List<AccentPaletteChoice> = PaletteSwatchOptions.all,
        ): PalettePreviewSession {
            val idx = PaletteSwatchOptions.resolveInitialFocus(current, options)
            return PalettePreviewSession(
                original = current,
                preview = current,
                focusedIndex = idx,
            )
        }
    }
}

/**
 * M3 Expressive Swatch-Grid Accent Palette Picker Overlay.
 * Displays rich 4×2 palette preview cards with organic `MaterialShapes` colour tri-swatches
 * (`primary` + `secondaryContainer` + `tertiary`) and live-previews the colour scheme on D-pad focus.
 */
@Composable
fun PalettePickerOverlay(
    session: PalettePreviewSession,
    onFocusChoice: (Int) -> Unit,
    onCommitChoice: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val dark = LocalIsDarkTheme.current
    val reduced = LocalReduceMotion.current
    val options = PaletteSwatchOptions.all
    val focusedChoice = options.getOrElse(session.focusedIndex) { options.first() }
    val rows = remember(options) { options.chunked(PALETTE_GRID_COLS) }

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(HearthMotion.effects(reduced)) + scaleIn(HearthMotion.fastSpatial(reduced), initialScale = 0.96f),
        exit = fadeOut(HearthMotion.exit()),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier = Modifier
                    .widthIn(min = 660.dp, max = 820.dp)
                    .seasonalSnowCap(cornerInset = 24.dp, maxHeight = 4.6.dp, seedBias = 67, catchChance = 0.56f)
                    .clickable(enabled = false) {},
                shape = HearthShapes.Dialog,
                color = cs.surfaceContainer,
                tonalElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 28.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Header: eyebrow + title + live preview indicator pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "APPEARANCE · LIVE PREVIEW",
                                style = HearthEmphasizedType.eyebrow,
                                color = cs.primary,
                            )
                            Text(
                                text = "Accent Palette",
                                style = MaterialTheme.typography.headlineSmall.emphasized(220f),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TonalBadgePill(
                            text = focusedChoice.name,
                            containerColor = cs.primaryContainer,
                            contentColor = cs.onPrimaryContainer,
                            icon = if (focusedChoice.isDynamic) Icons.Rounded.AutoAwesome else null,
                        )
                    }

                    // 4×2 Rich Swatch Grid
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        rows.forEachIndexed { rowIdx, rowChoices ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowChoices.forEachIndexed { colIdx, choice ->
                                    val idx = rowIdx * PALETTE_GRID_COLS + colIdx
                                    val isFocused = idx == session.focusedIndex
                                    val isSaved = if (choice.isDynamic) {
                                        session.original.colorFromFocused
                                    } else {
                                        !session.original.colorFromFocused && choice.seedArgb == session.original.seedColorArgb
                                    }
                                    PaletteSwatchCard(
                                        choice = choice,
                                        index = idx,
                                        dark = dark,
                                        focused = isFocused,
                                        saved = isSaved,
                                        modifier = Modifier.weight(1f),
                                        onClick = {
                                            if (isFocused) onCommitChoice(idx) else onFocusChoice(idx)
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Compact 10-foot navigation hint
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "D-pad to live preview · OK to apply · Back to revert",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant,
                        )
                        if (session.isPreviewingChange) {
                            Text(
                                text = "Previewing",
                                style = MaterialTheme.typography.labelMedium.flex(Axes(wght = 740f, rond = 100f)),
                                color = cs.primary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatchCard(
    choice: AccentPaletteChoice,
    index: Int,
    dark: Boolean,
    focused: Boolean,
    saved: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val swatches = remember(choice, dark, cs) {
        PaletteSwatchOptions.triSwatchColors(choice, dark, cs)
    }

    val cardBg by animateColorAsState(
        targetValue = if (focused) swatches.focusedCardContainer else swatches.cardContainer,
        animationSpec = HearthMotion.effects(reduced),
        label = "paletteCardBg",
    )

    val primaryShape = organicShapeForPalette(index)
    val tertiaryShape = if (index % 2 == 0) HearthOrganicShapes.Clover4Leaf else HearthOrganicShapes.SoftBurst
    val secondaryShape = if (index % 2 == 0) HearthOrganicShapes.Cookie6Sided else HearthOrganicShapes.Gem

    val bgBrush = remember(cardBg, swatches.primary, focused) {
        Brush.linearGradient(
            listOf(
                lerp(cardBg, swatches.primary, if (focused) 0.16f else 0.08f),
                cardBg,
            ),
        )
    }

    Box(
        modifier = modifier
            .height(142.dp)
            .pressBounce(LocalPressPulse.current, focused, depth = 0.96f)
            .focusEmphasis(
                focused = focused,
                baseCorner = 22.dp,
                focusedCorner = 26.dp,
                scale = 1.04f,
                ringColor = swatches.primary,
            )
            .background(bgBrush)
            .clickable(onClick = onClick)
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top row: organic tri-swatch + active checkmark
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                OrganicTriSwatch(
                    swatches = swatches,
                    primaryShape = primaryShape,
                    secondaryShape = secondaryShape,
                    tertiaryShape = tertiaryShape,
                    ringColor = cardBg,
                    isDynamic = choice.isDynamic,
                )

                if (saved) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(HearthOrganicShapes.Cookie7Sided)
                            .background(swatches.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Active palette",
                            tint = swatches.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }

            // Bottom: bold Flex palette name + subtle mood subtitle
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = choice.name,
                    style = MaterialTheme.typography.titleSmall.flex(
                        Axes(
                            wght = if (focused) 780f else 660f,
                            wdth = if (focused) 103f else 98f,
                            rond = 100f,
                        ),
                    ),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (saved) "Active · ${choice.subtitle}" else choice.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Signature M3 Expressive organic `MaterialShapes` colour tri-swatch:
 * primary polygon + overlapping tertiary and secondaryContainer organic tokens.
 */
@Composable
private fun OrganicTriSwatch(
    swatches: TriSwatchColors,
    primaryShape: Shape,
    secondaryShape: Shape,
    tertiaryShape: Shape,
    ringColor: Color,
    isDynamic: Boolean,
) {
    Box(
        modifier = Modifier.size(width = 72.dp, height = 50.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Primary organic medallion
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(primaryShape)
                .background(swatches.primary),
            contentAlignment = Alignment.Center,
        ) {
            if (isDynamic) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = swatches.onPrimary,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        // Tertiary organic accent swatch (top-right overlap)
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = (-4).dp, y = 0.dp)
                .size(25.dp)
                .clip(tertiaryShape)
                .background(swatches.tertiary)
                .border(2.dp, ringColor, tertiaryShape),
        )

        // Secondary container organic swatch (bottom-right overlap)
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-10).dp, y = 0.dp)
                .size(24.dp)
                .clip(secondaryShape)
                .background(swatches.secondaryContainer)
                .border(2.dp, ringColor, secondaryShape),
        )
    }
}

@Composable
private fun organicShapeForPalette(index: Int): Shape = when (index % 8) {
    0 -> HearthOrganicShapes.Sunny
    1 -> HearthOrganicShapes.Clover4Leaf
    2 -> HearthOrganicShapes.Cookie9Sided
    3 -> HearthOrganicShapes.SoftBurst
    4 -> HearthOrganicShapes.Cookie7Sided
    5 -> HearthOrganicShapes.Gem
    6 -> HearthOrganicShapes.Arch
    else -> HearthOrganicShapes.SoftBurst
}
