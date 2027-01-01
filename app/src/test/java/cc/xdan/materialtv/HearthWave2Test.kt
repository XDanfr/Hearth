package cc.xdan.materialtv

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import cc.xdan.materialtv.data.HomeShelf
import cc.xdan.materialtv.data.ShelfBuilder
import cc.xdan.materialtv.input.TvNav
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.ShelfIds
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.components.DEFAULT_FEEDBACK_DURATION_MS
import cc.xdan.materialtv.ui.components.FeedbackIcon
import cc.xdan.materialtv.ui.components.FeedbackMessages
import cc.xdan.materialtv.ui.components.FeedbackTone
import cc.xdan.materialtv.ui.settings.PALETTE_GRID_COLS
import cc.xdan.materialtv.ui.settings.PalettePreviewSession
import cc.xdan.materialtv.ui.settings.PaletteSelection
import cc.xdan.materialtv.ui.settings.PaletteSwatchOptions
import cc.xdan.materialtv.ui.widgets.WidgetDashboardNav
import cc.xdan.materialtv.ui.widgets.WidgetMetricsFormatter
import cc.xdan.materialtv.ui.widgets.WidgetMoveResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HearthWave2Test {

    @Test
    fun paletteSwatchOptionsCoverAllCuratedPalettesAndDynamicColour() {
        val names = PaletteSwatchOptions.all.map { it.name }
        assertEquals(
            listOf(
                "Hearth Ember",
                "Forest",
                "Ocean",
                "Violet",
                "Rose",
                "Amber",
                "Midnight Indigo",
                "Dynamic Colour",
            ),
            names,
        )
        assertEquals(PALETTE_GRID_COLS * 2, PaletteSwatchOptions.all.size)
        assertEquals(PaletteSwatchOptions.all.size, PaletteSwatchOptions.all.map { it.id }.toSet().size)
        assertTrue(PaletteSwatchOptions.all.last().isDynamic)

        // Verify tri-swatch resolution returns distinct primary, secondaryContainer, and tertiary colors
        val darkBase = darkColorScheme()
        val lightBase = lightColorScheme()
        for (choice in PaletteSwatchOptions.all) {
            val darkSwatches = PaletteSwatchOptions.triSwatchColors(choice, dark = true, activeScheme = darkBase)
            val lightSwatches = PaletteSwatchOptions.triSwatchColors(choice, dark = false, activeScheme = lightBase)
            assertNotEquals(darkSwatches.primary, darkSwatches.secondaryContainer)
            assertNotEquals(lightSwatches.primary, lightSwatches.secondaryContainer)
        }
    }

    @Test
    fun palettePreviewSessionLivePreviewsNavigatesCommitsAndRevertsCleanly() {
        val initial = PaletteSelection(seedColorArgb = 0xFFFF7854L, colorFromFocused = false) // Hearth Ember (idx 0)
        val session = PalettePreviewSession.start(initial)
        assertEquals(0, session.focusedIndex)
        assertEquals(initial, session.activeSelection)
        assertFalse(session.isPreviewingChange)

        // Move right to Forest (idx 1) -> live preview updates immediately
        val onForest = session.moveGrid(deltaRow = 0, deltaCol = +1)
        assertEquals(1, onForest.focusedIndex)
        assertEquals(0xFF5CD67AL, onForest.activeSelection.seedColorArgb)
        assertFalse(onForest.activeSelection.colorFromFocused)
        assertTrue(onForest.isPreviewingChange)

        // Move down to Amber (idx 5)
        val onAmber = onForest.moveGrid(deltaRow = +1, deltaCol = 0)
        assertEquals(5, onAmber.focusedIndex)
        assertEquals(0xFFFFC857L, onAmber.activeSelection.seedColorArgb)

        // Move right twice to Dynamic Colour (idx 7)
        val onDynamic = onAmber
            .moveGrid(deltaRow = 0, deltaCol = +1)
            .moveGrid(deltaRow = 0, deltaCol = +1)
        assertEquals(7, onDynamic.focusedIndex)
        assertTrue(onDynamic.activeSelection.colorFromFocused)
        assertEquals("Dynamic Colour", PaletteSwatchOptions.choiceLabel(onDynamic.activeSelection))

        // Back / Cancel reverts cleanly to original Hearth Ember selection
        assertEquals(initial, onDynamic.revert())

        // Center / OK commits the currently previewed selection
        assertEquals(onAmber.activeSelection, onAmber.commit())
        assertEquals("Amber", PaletteSwatchOptions.choiceLabel(onAmber.commit()))

        // Starting while Dynamic Colour is active focuses Dynamic Colour card directly
        val dynamicStart = PalettePreviewSession.start(PaletteSelection(0xFFFF7854L, colorFromFocused = true))
        assertEquals(7, dynamicStart.focusedIndex)
    }

    @Test
    fun feedbackMessagesProvideConsistentCopyIconsTonesAndDuration() {
        val pinFav = FeedbackMessages.favouriteToggled("Aperture", nowFavourite = true, id = 1L)
        assertEquals("Pinned to Favourites", pinFav.title)
        assertEquals("Aperture", pinFav.detail)
        assertEquals(FeedbackIcon.FAVOURITE, pinFav.icon)
        assertEquals(FeedbackTone.PRIMARY, pinFav.tone)
        assertEquals(DEFAULT_FEEDBACK_DURATION_MS, pinFav.durationMs)
        assertEquals(2200L, pinFav.durationMs)

        val unpinFav = FeedbackMessages.favouriteToggled("Aperture", nowFavourite = false, id = 2L)
        assertEquals("Removed from Favourites", unpinFav.title)
        assertEquals(FeedbackIcon.UNFAVOURITE, unpinFav.icon)

        val hidden = FeedbackMessages.hiddenToggled("Demo", nowHidden = true, id = 3L)
        assertEquals("App hidden", hidden.title)
        assertEquals(FeedbackTone.WARNING, hidden.tone)

        val restored = FeedbackMessages.hiddenToggled("Demo", nowHidden = false, id = 4L)
        assertEquals("App restored", restored.title)
        assertEquals(FeedbackIcon.UNHIDE, restored.icon)

        val movedLeft = FeedbackMessages.appMoved("Netflix", movedLeft = true, id = 5L)
        val movedRight = FeedbackMessages.appMoved("Netflix", movedLeft = false, id = 6L)
        assertEquals("Moved left", movedLeft.title)
        assertEquals("Moved right", movedRight.title)

        val cat = FeedbackMessages.categoryChanged("Spotify", "Music", id = 7L)
        assertEquals("Category · Music", cat.title)
        assertEquals("Spotify", cat.detail)
        assertEquals(FeedbackIcon.CATEGORY, cat.icon)

        val palette = FeedbackMessages.paletteChanged("Ocean", isDynamic = false, id = 8L)
        assertEquals("Palette · Ocean", palette.title)
        assertEquals("Applied", palette.detail)
        assertEquals(FeedbackIcon.PALETTE, palette.icon)

        val dynamicPalette = FeedbackMessages.paletteChanged("Dynamic Colour", isDynamic = true, id = 9L)
        assertEquals("Adapts to focus", dynamicPalette.detail)
    }

    @Test
    fun widgetDashboardNavCoversToolbarCardsPinPillsQuickActionsAndAppWidgets() {
        // Toolbar UP -> TopBar
        assertEquals(WidgetMoveResult.FocusTopBar, WidgetDashboardNav.move(0, TvNav.UP, pinnedWidgetCount = 0))
        assertEquals(WidgetMoveResult.FocusTopBar, WidgetDashboardNav.move(2, TvNav.UP, pinnedWidgetCount = 0))

        // Toolbar DOWN -> Row 1 cards (3..5)
        assertEquals(WidgetMoveResult.FocusIndex(3), WidgetDashboardNav.move(0, TvNav.DOWN, pinnedWidgetCount = 0))
        assertEquals(WidgetMoveResult.FocusIndex(5), WidgetDashboardNav.move(2, TvNav.DOWN, pinnedWidgetCount = 0))

        // Row 1 UP -> Toolbar; Row 1 DOWN -> Row 2 cards (6..8)
        assertEquals(WidgetMoveResult.FocusIndex(1), WidgetDashboardNav.move(4, TvNav.UP, pinnedWidgetCount = 0))
        assertEquals(WidgetMoveResult.FocusIndex(7), WidgetDashboardNav.move(4, TvNav.DOWN, pinnedWidgetCount = 0))

        // Row 2 DOWN -> Connected Pin-to-Home pills (9..14)
        assertEquals(WidgetMoveResult.FocusIndex(9), WidgetDashboardNav.move(6, TvNav.DOWN, pinnedWidgetCount = 0))
        assertEquals(WidgetMoveResult.FocusIndex(11), WidgetDashboardNav.move(7, TvNav.DOWN, pinnedWidgetCount = 0))
        assertEquals(WidgetMoveResult.FocusIndex(13), WidgetDashboardNav.move(8, TvNav.DOWN, pinnedWidgetCount = 0))

        // Pin-to-Home pills DOWN -> Quick Actions (15..18)
        assertEquals(WidgetMoveResult.FocusIndex(15), WidgetDashboardNav.move(9, TvNav.DOWN, pinnedWidgetCount = 0))
        assertEquals(WidgetMoveResult.FocusIndex(18), WidgetDashboardNav.move(14, TvNav.DOWN, pinnedWidgetCount = 0))

        // Quick Actions DOWN -> Pinned AppWidgets when present, clamped when none
        assertEquals(WidgetMoveResult.FocusIndex(16), WidgetDashboardNav.move(16, TvNav.DOWN, pinnedWidgetCount = 0))
        assertEquals(WidgetMoveResult.FocusIndex(19), WidgetDashboardNav.move(16, TvNav.DOWN, pinnedWidgetCount = 2))
        assertEquals(WidgetMoveResult.FocusIndex(20), WidgetDashboardNav.move(19, TvNav.RIGHT, pinnedWidgetCount = 2))

        // Card & Pin index mappings to WidgetKind
        assertEquals(WidgetKind.CLOCK, WidgetDashboardNav.widgetKindForCardIndex(3))
        assertEquals(WidgetKind.PROFILE, WidgetDashboardNav.widgetKindForCardIndex(8))
        assertEquals(WidgetKind.WEATHER, WidgetDashboardNav.widgetKindForPinIndex(10))
        assertEquals(WidgetKind.MEMORY, WidgetDashboardNav.widgetKindForPinIndex(13))
    }

    @Test
    fun widgetMetricsFormatterAndShelfBuilderPinnedHomeWidgetsWorkTogether() {
        assertEquals("62%", WidgetMetricsFormatter.percent(0.624f))
        assertEquals("100%", WidgetMetricsFormatter.percent(1.4f))
        assertEquals("14.2 / 32 GB", WidgetMetricsFormatter.storageSummary(14.2f, 32f))
        assertEquals("2.4 / 4.0 GB", WidgetMetricsFormatter.memorySummary(2.4f, 4.0f))
        assertEquals("17.8 GB free", WidgetMetricsFormatter.freeSpaceChip(14.2f, 32f))
        assertEquals("4/6", WidgetMetricsFormatter.pinnedRatio(4))
        assertEquals("Updating…", WidgetMetricsFormatter.weatherSubtitle(WeatherState(isLoading = true)))
        assertEquals("Clear · 12 km/h", WidgetMetricsFormatter.weatherSubtitle(WeatherState(condition = "Clear", windKmh = 12)))

        // ShelfBuilder respects pinnedHomeWidgets subset
        val subset = setOf(WidgetKind.CLOCK, WidgetKind.WEATHER)
        val shelvesSubset = ShelfBuilder.buildShelves(
            apps = emptyList(),
            watchNext = emptyList(),
            settings = LauncherSettings(showHomeWidgets = true, pinnedHomeWidgets = subset),
        )
        val widgetShelf = shelvesSubset.first { it.id == ShelfIds.WIDGETS } as HomeShelf.Widgets
        assertEquals(listOf(WidgetKind.CLOCK, WidgetKind.WEATHER), widgetShelf.kinds)

        // ShelfBuilder omits Widgets shelf when all widgets are unpinned
        val shelvesEmpty = ShelfBuilder.buildShelves(
            apps = emptyList(),
            watchNext = emptyList(),
            settings = LauncherSettings(showHomeWidgets = true, pinnedHomeWidgets = emptySet()),
        )
        assertFalse(shelvesEmpty.any { it.id == ShelfIds.WIDGETS })
    }
}
