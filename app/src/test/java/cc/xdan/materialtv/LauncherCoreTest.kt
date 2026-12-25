package cc.xdan.materialtv

import cc.xdan.materialtv.data.HomeShelf
import cc.xdan.materialtv.data.ShelfBuilder
import cc.xdan.materialtv.data.SpotlightEntry
import cc.xdan.materialtv.data.UpdateRepository
import cc.xdan.materialtv.data.UserAppMeta
import cc.xdan.materialtv.data.WeightedLruCache
import cc.xdan.materialtv.data.calculateDownsampledSize
import cc.xdan.materialtv.input.ConfirmHoldDetector
import cc.xdan.materialtv.input.TvNav
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.ShelfIds
import cc.xdan.materialtv.model.SpotlightMode
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.ui.components.Greetings
import cc.xdan.materialtv.ui.computeBack
import cc.xdan.materialtv.ui.stepAppsNav
import cc.xdan.materialtv.ui.theme.Axes
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherCoreTest {

    @Test
    fun greetingsPreserveQuestionMarkAndName() {
        assertEquals("Good evening.", Greetings.line("Good evening", null))
        assertEquals("Good evening, Dan.", Greetings.line("Good evening", " Dan "))
        assertEquals("What's on tonight?", Greetings.line("What's on tonight?", null))
        assertEquals("What's on tonight, Dan?", Greetings.line("What's on tonight?", "Dan"))
        val lateAfternoon = Greetings.forHour(16, seed = 7L)
        assertTrue(lateAfternoon.isNotBlank())
    }

    @Test
    fun axesQuantizedRoundsAndClamps() {
        val q = Axes(wght = 1500f, wdth = 10f, rond = 73f, opsz = 200f, slnt = -20f).quantized()
        assertEquals(1000f, q.wght)
        assertEquals(25f, q.wdth)
        assertEquals(75f, q.rond)
        assertEquals(144f, q.opsz)
        assertEquals(-10f, q.slnt)
    }

    @Test
    fun continueWatchingMovesBetweenSpotlightAndShelf() {
        val apps = listOf(
            AppItem("pkg.vid", "c", "Tube", isTvApp = true, category = "Video"),
            AppItem("pkg.game", "c", "Chess", isTvApp = true, isGame = true, category = "Game"),
        )
        val cw = listOf(
            WatchNextItem("1", "pkg.vid", "Tube", "Test Show", durationMs = 100L, playbackPositionMs = 50L),
        )

        // Default: CONTINUE_WATCHING puts Watch Next in Spotlight and avoids duplicating it as a shelf
        val defaultSpot = ShelfBuilder.buildSpotlight(apps, cw, LauncherSettings(spotlightMode = SpotlightMode.CONTINUE_WATCHING))
        assertTrue(defaultSpot.all { it is SpotlightEntry.Watch })
        val defaultShelves = ShelfBuilder.buildShelves(apps, cw, LauncherSettings(spotlightMode = SpotlightMode.CONTINUE_WATCHING))
        assertFalse(defaultShelves.any { it.id == ShelfIds.CONTINUE_WATCHING })
        assertTrue(defaultShelves.any { it.id == ShelfIds.GAMES })

        // Switch spotlight to APPS: Continue Watching moves down into shelves
        val appSpot = ShelfBuilder.buildSpotlight(apps, cw, LauncherSettings(spotlightMode = SpotlightMode.APPS))
        assertTrue(appSpot.all { it is SpotlightEntry.App })
        val movedShelves = ShelfBuilder.buildShelves(apps, cw, LauncherSettings(spotlightMode = SpotlightMode.APPS))
        assertTrue(movedShelves.any { it.id == ShelfIds.CONTINUE_WATCHING })
    }

    @Test
    fun shelfBuilderSupportsCategoriesOrderingAndHiddenShelves() {
        val raw = listOf(
            AppItem("pkg.hidden", "c", "Hidden", isTvApp = true),
            AppItem("pkg.v", "c", "Stream", isTvApp = true, category = "Video"),
            AppItem("pkg.m", "c", "Beat", isTvApp = true, category = "Music"),
            AppItem("pkg.g", "c", "Arcade", isTvApp = true, isGame = true, category = "Game"),
            AppItem("pkg.u", "c", "Files", isTvApp = false, category = "App"),
        )
        val merged = ShelfBuilder.mergeApps(raw, UserAppMeta(hiddenPackages = setOf("pkg.hidden")))
        val settings = LauncherSettings(
            separateGames = true,
            groupByCategory = true,
            shelfOrder = listOf(ShelfIds.GAMES, ShelfIds.MUSIC, ShelfIds.VIDEO, ShelfIds.OTHER_APPS),
            hiddenShelves = setOf(ShelfIds.WIDGETS),
        )
        val shelves = ShelfBuilder.buildShelves(merged, emptyList(), settings)
        assertEquals(listOf(ShelfIds.GAMES, ShelfIds.MUSIC, ShelfIds.VIDEO, ShelfIds.OTHER_APPS), shelves.map { it.id })
        val games = shelves.first() as HomeShelf.Apps
        assertEquals(listOf("pkg.g"), games.apps.map { it.packageName })
    }

    @Test
    fun backNavigationStateMachineNeverExits() {
        // Overlay open -> close overlay
        val r1 = computeBack(hasOverlay = true, barFocus = false, tabOrdinal = 1, hasSpotlight = true, currentRow = 0, currentSpotIdx = 0)
        assertTrue(r1.closeOverlay)

        // Content focused -> focus top bar
        val r2 = computeBack(hasOverlay = false, barFocus = false, tabOrdinal = 2, hasSpotlight = true, currentRow = 1, currentSpotIdx = 0)
        assertFalse(r2.closeOverlay)
        assertTrue(r2.barFocus)
        assertEquals(2, r2.tabOrdinal)

        // Top bar on non-Home tab -> go to Home Spotlight
        val r3 = computeBack(hasOverlay = false, barFocus = true, tabOrdinal = 2, hasSpotlight = true, currentRow = 1, currentSpotIdx = 2)
        assertFalse(r3.barFocus)
        assertEquals(0, r3.tabOrdinal)
        assertEquals(-1, r3.row)
        assertEquals(0, r3.spotIdx)

        // Top bar on Home without Spotlight -> focus row 0
        val r4 = computeBack(hasOverlay = false, barFocus = true, tabOrdinal = 0, hasSpotlight = false, currentRow = 2, currentSpotIdx = 0)
        assertFalse(r4.barFocus)
        assertEquals(0, r4.tabOrdinal)
        assertEquals(0, r4.row)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun confirmHoldDetectorDistinguishesShortAndLongPress() = runTest {
        val emitted = mutableListOf<TvNav>()
        val detector = ConfirmHoldDetector(holdThresholdMs = 450L) { emitted += it }

        detector.onKeyDown(this, repeatCount = 0)
        advanceTimeBy(200L)
        runCurrent()
        detector.onKeyUp()
        runCurrent()
        assertEquals(listOf(TvNav.CONFIRM), emitted)

        emitted.clear()
        detector.onKeyDown(this, repeatCount = 0)
        advanceTimeBy(500L)
        runCurrent()
        assertEquals(listOf(TvNav.LONG_CONFIRM), emitted)
        detector.onKeyUp()
        runCurrent()
        assertEquals(listOf(TvNav.LONG_CONFIRM), emitted)
    }

    @Test
    fun updateVersionComparisonHandlesPrefixesAndSegments() {
        assertTrue(UpdateRepository.isNewerVersion("v1.1", "1.0"))
        assertTrue(UpdateRepository.isNewerVersion("v1.0.1", "1.0"))
        assertTrue(UpdateRepository.isNewerVersion("2.0", "1.9.9"))
        assertFalse(UpdateRepository.isNewerVersion("v1.0", "1.0"))
        assertFalse(UpdateRepository.isNewerVersion("v1.0.0", "1.0"))
        assertFalse(UpdateRepository.isNewerVersion("0.9", "1.0"))
    }

    @Test
    fun dedupeWatchNextMergesTvProviderAndAppProviderRows() {
        val fromTv = WatchNextItem(
            id = "tv:1",
            packageName = "cc.xdan.aperture",
            appName = "Aperture",
            title = "Irena's Vow",
            intentUri = "intent://watch?key=jellyfin%3A1%3Aabc#Intent;scheme=aperture;end",
            lastEngagementMs = 2000L,
        )
        val fromProviderDup = fromTv.copy(id = "ap:1", lastEngagementMs = 1900L)
        val unique = fromTv.copy(
            id = "ap:2",
            title = "Deadpool",
            intentUri = "intent://watch?key=jellyfin%3A1%3Adef#Intent;scheme=aperture;end",
            lastEngagementMs = 1800L,
        )
        val result = cc.xdan.materialtv.data.WatchNextRepository.dedupeWatchNext(
            listOf(fromTv, fromProviderDup, unique),
        )
        assertEquals(2, result.size)
        assertEquals(listOf("Irena's Vow", "Deadpool"), result.map { it.title })
    }

    @Test
    fun weightedLruCacheEvictsLeastRecentlyUsedAndTracksWeight() {
        val cache = WeightedLruCache<String, Int>(maxWeight = 10L) { _, v -> v.toLong() }
        cache.put("a", 4)
        cache.put("b", 4)
        assertEquals(8L, cache.currentWeight)

        // Touch "a" so "b" becomes least recently used.
        assertEquals(4, cache.get("a"))
        cache.put("c", 4)
        assertEquals(8L, cache.currentWeight)
        assertEquals(4, cache.get("a"))
        assertNull(cache.get("b"))
        assertEquals(4, cache.get("c"))

        // Replacing an entry updates weight accurately.
        cache.put("a", 6)
        assertEquals(10L, cache.currentWeight)
        // Oversized entries are skipped without corrupting cache state.
        cache.put("huge", 99)
        assertNull(cache.get("huge"))
        assertEquals(10L, cache.currentWeight)

        cache.remove("c")
        assertEquals(6L, cache.currentWeight)
        assertEquals(1, cache.size)
    }

    @Test
    fun calculateDownsampledSizePreservesAspectRatioWithoutUpscaling() {
        assertEquals(128 to 128, calculateDownsampledSize(1024, 1024, 128, 128))
        assertEquals(384 to 216, calculateDownsampledSize(1920, 1080, 384, 216))
        assertEquals(64 to 128, calculateDownsampledSize(500, 1000, 128, 128))
        assertEquals(96 to 54, calculateDownsampledSize(96, 54, 384, 216))
        assertEquals(128 to 128, calculateDownsampledSize(-1, 0, 128, 128))
    }

    @Test
    fun appsTabNavReachesAndActivatesCategoryButtons() {
        // From top grid row, UP focuses the filter chip bar instead of jumping to the top bar.
        val upToFilters = stepAppsNav(
            nav = TvNav.UP,
            filterRowFocus = false,
            filterIdx = 2,
            filterFocusIdx = 0,
            filterCount = 6,
            gridIdx = 1,
            gridCols = 5,
            appCount = 10,
        )
        assertFalse(upToFilters.barFocus)
        assertTrue(upToFilters.filterRowFocus)
        assertEquals(2, upToFilters.filterFocusIdx)

        // RIGHT moves focus across category chips without changing the active selection yet.
        val moveRight = stepAppsNav(
            nav = TvNav.RIGHT,
            filterRowFocus = true,
            filterIdx = 2,
            filterFocusIdx = 2,
            filterCount = 6,
            gridIdx = 4,
            gridCols = 5,
            appCount = 10,
        )
        assertTrue(moveRight.filterRowFocus)
        assertEquals(2, moveRight.filterIdx)
        assertEquals(3, moveRight.filterFocusIdx)

        // CONFIRM activates the focused category chip and resets grid position.
        val confirm = stepAppsNav(
            nav = TvNav.CONFIRM,
            filterRowFocus = true,
            filterIdx = 2,
            filterFocusIdx = 3,
            filterCount = 6,
            gridIdx = 4,
            gridCols = 5,
            appCount = 10,
        )
        assertTrue(confirm.filterRowFocus)
        assertEquals(3, confirm.filterIdx)
        assertEquals(0, confirm.gridIdx)

        // DOWN from filter bar enters the grid when apps exist, or stays on filter bar when empty.
        val downToGrid = stepAppsNav(TvNav.DOWN, true, 3, 3, 6, 0, 5, appCount = 4)
        assertFalse(downToGrid.filterRowFocus)
        val downEmpty = stepAppsNav(TvNav.DOWN, true, 3, 3, 6, 0, 5, appCount = 0)
        assertTrue(downEmpty.filterRowFocus)

        // UP from filter bar returns to the launcher top bar.
        val upToTopBar = stepAppsNav(TvNav.UP, true, 3, 3, 6, 0, 5, appCount = 4)
        assertTrue(upToTopBar.barFocus)
        assertFalse(upToTopBar.filterRowFocus)
    }
}
