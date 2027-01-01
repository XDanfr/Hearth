package cc.xdan.materialtv

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.ShelfBuilder
import cc.xdan.materialtv.data.UserAppMeta
import cc.xdan.materialtv.model.AccentPresets
import cc.xdan.materialtv.model.AppCategoryOptions
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.AppSortOrder
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.ShelfIds
import cc.xdan.materialtv.ui.components.AppActionId
import cc.xdan.materialtv.ui.components.buildAppActions
import cc.xdan.materialtv.ui.settings.accentNameFor
import cc.xdan.materialtv.ui.theme.HearthPalettes
import cc.xdan.materialtv.ui.theme.HearthShapes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HearthDesignSystemTest {

    @Test
    fun allCuratedPalettesMeetWcagTextContrastInDarkLightAndAmoled() {
        for (palette in HearthPalettes.curated) {
            for ((dark, amoled) in listOf(true to false, true to true, false to false)) {
                val cs = HearthPalettes.buildCuratedScheme(palette, dark = dark, amoled = amoled)
                val tag = "${palette.name} (dark=$dark, amoled=$amoled)"

                assertTrue("$tag primary/onPrimary", HearthPalettes.colourContrast(cs.primary, cs.onPrimary) >= 4.5f)
                assertTrue("$tag primaryContainer/onPrimaryContainer", HearthPalettes.colourContrast(cs.primaryContainer, cs.onPrimaryContainer) >= 4.5f)
                assertTrue("$tag secondary/onSecondary", HearthPalettes.colourContrast(cs.secondary, cs.onSecondary) >= 4.5f)
                assertTrue("$tag secondaryContainer/onSecondaryContainer", HearthPalettes.colourContrast(cs.secondaryContainer, cs.onSecondaryContainer) >= 4.5f)
                assertTrue("$tag tertiary/onTertiary", HearthPalettes.colourContrast(cs.tertiary, cs.onTertiary) >= 4.5f)
                assertTrue("$tag tertiaryContainer/onTertiaryContainer", HearthPalettes.colourContrast(cs.tertiaryContainer, cs.onTertiaryContainer) >= 4.5f)
                assertTrue("$tag surface/onSurface", HearthPalettes.colourContrast(cs.surface, cs.onSurface) >= 4.5f)
                assertTrue("$tag surfaceContainerHigh/onSurface", HearthPalettes.colourContrast(cs.surfaceContainerHigh, cs.onSurface) >= 4.5f)
                assertTrue("$tag surfaceContainer/onSurfaceVariant", HearthPalettes.colourContrast(cs.surfaceContainer, cs.onSurfaceVariant) >= 4.5f)
            }
        }
    }

    @Test
    fun accentPresetsPreserveLegacySwatchesAndIncludeNewCuratedPalettes() {
        assertEquals("Mint", accentNameFor(0xFF7BD88FL))
        assertEquals("Ocean", accentNameFor(0xFF66B2FFL))
        assertEquals("Rose", accentNameFor(0xFFFF6B8BL))
        assertEquals("Hearth Ember", accentNameFor(0xFFFF7854L))
        assertEquals("Forest", accentNameFor(0xFF5CD67AL))
        assertEquals("Midnight Indigo", accentNameFor(0xFF7B8EFFL))
        assertTrue(AccentPresets.size >= 10)
        assertTrue(HearthPalettes.meetsContrast(Color.White, Color.Black))
        assertFalse(HearthPalettes.meetsContrast(Color(0xFF777777), Color(0xFF888888)))
    }

    @Test
    fun enlivenArtworkSeedBoostsGreyscaleAndPreservesVividColors() {
        val vivid = Color(0xFFE53935)
        assertEquals(vivid, HearthPalettes.enlivenArtworkSeed(vivid))

        val grey = Color(0xFF444444)
        val enlivened = HearthPalettes.enlivenArtworkSeed(grey)
        val max = maxOf(enlivened.red, enlivened.green, enlivened.blue)
        val min = minOf(enlivened.red, enlivened.green, enlivened.blue)
        assertTrue("Expected enlivened greyscale color to have chroma", (max - min) >= 0.22f)
        assertTrue("Expected enlivened greyscale color to be lifted from muddy dark", max >= 0.50f)
    }

    @Test
    fun harmonizeSeedBlendsTowardFocusAccent() {
        val base = Color(0xFFFF7854)
        val focus = Color(0xFF4CA8FF)
        assertEquals(base, HearthPalettes.harmonizeSeed(base, null))
        val blended = HearthPalettes.harmonizeSeed(base, focus, fraction = 0.25f)
        assertNotEquals(base, blended)
        assertNotEquals(focus, blended)
    }

    @Test
    fun hearthShapesOpticalNestingAndConnectedSegments() {
        // inner = outer - padding, clamped at CornerSmall (8.dp)
        assertEquals(18.dp, HearthShapes.nestedRadius(outer = 26.dp, padding = 8.dp))
        assertEquals(HearthShapes.CornerSmall, HearthShapes.nestedRadius(outer = 10.dp, padding = 6.dp))

        // Segmented stack: single vs top / middle / bottom
        val single = HearthShapes.segmentedItemShape(index = 0, count = 1)
        val top = HearthShapes.segmentedItemShape(index = 0, count = 3)
        val mid = HearthShapes.segmentedItemShape(index = 1, count = 3)
        val bot = HearthShapes.segmentedItemShape(index = 2, count = 3)
        assertEquals(single.topStart, single.bottomStart)
        assertNotEquals(top.topStart, top.bottomStart)
        assertEquals(mid.topStart, mid.bottomEnd)
        assertEquals(top.bottomStart, bot.topStart)

        // Connected pill group: selected segment morphs into full pill (all outer)
        val sel = HearthShapes.connectedSegmentCorners(index = 1, count = 4, selected = true, outer = 28.dp, inner = 6.dp)
        assertEquals(HearthShapes.SegmentCorners(28.dp, 28.dp, 28.dp, 28.dp), sel)

        val firstUnsel = HearthShapes.connectedSegmentCorners(index = 0, count = 4, selected = false, outer = 28.dp, inner = 6.dp)
        assertEquals(HearthShapes.SegmentCorners(28.dp, 6.dp, 6.dp, 28.dp), firstUnsel)

        val lastUnsel = HearthShapes.connectedSegmentCorners(index = 3, count = 4, selected = false, outer = 28.dp, inner = 6.dp)
        assertEquals(HearthShapes.SegmentCorners(6.dp, 28.dp, 28.dp, 6.dp), lastUnsel)
    }

    @Test
    fun appSortOrdersSortConsistently() {
        val apps = listOf(
            AppItem("pkg.z", "c", "Zeta", lastLaunchedAt = 300L, launchCount = 2, isFavourite = false),
            AppItem("pkg.a", "c", "Alpha", lastLaunchedAt = 100L, launchCount = 9, isFavourite = true, favouriteOrder = 1),
            AppItem("pkg.m", "c", "Mango", lastLaunchedAt = 500L, launchCount = 5, isFavourite = true, favouriteOrder = 0),
        )
        assertEquals(listOf("pkg.a", "pkg.m", "pkg.z"), ShelfBuilder.sortApps(apps, AppSortOrder.ALPHA).map { it.packageName })
        assertEquals(listOf("pkg.m", "pkg.z", "pkg.a"), ShelfBuilder.sortApps(apps, AppSortOrder.RECENT).map { it.packageName })
        assertEquals(listOf("pkg.a", "pkg.m", "pkg.z"), ShelfBuilder.sortApps(apps, AppSortOrder.MOST_USED).map { it.packageName })
        assertEquals(listOf("pkg.m", "pkg.a", "pkg.z"), ShelfBuilder.sortApps(apps, AppSortOrder.FAVOURITES_FIRST).map { it.packageName })
    }

    @Test
    fun customCategoryOverrideUpdatesShelfPlacementAndGameFlag() {
        val raw = listOf(
            AppItem("pkg.util", "c", "File Manager", isTvApp = true, isGame = false, category = "Utility"),
            AppItem("pkg.game", "c", "Arcade", isTvApp = true, isGame = true, category = "Game"),
        )
        val meta = UserAppMeta(
            customCategories = mapOf(
                "pkg.util" to AppCategoryOptions.GAME,
                "pkg.game" to AppCategoryOptions.VIDEO,
            ),
        )
        val merged = ShelfBuilder.mergeApps(raw, meta)
        val util = merged.first { it.packageName == "pkg.util" }
        val game = merged.first { it.packageName == "pkg.game" }

        assertTrue(util.isGame)
        assertEquals("Game", util.category)
        assertFalse(game.isGame)
        assertEquals("Video", game.category)

        val shelves = ShelfBuilder.buildShelves(
            merged,
            emptyList(),
            LauncherSettings(separateGames = true, groupByCategory = true, hiddenShelves = setOf(ShelfIds.WIDGETS)),
        )
        assertTrue(shelves.any { it.id == ShelfIds.GAMES })
        assertTrue(shelves.any { it.id == ShelfIds.VIDEO })
    }

    @Test
    fun appQuickActionsIncludeReorderCategoryAndDestructiveUninstall() {
        val favApp = AppItem("pkg.a", "c", "Aperture", isFavourite = true, category = "Video")
        val actionsInFav = buildAppActions(favApp, inFavouritesShelf = true)
        assertTrue(actionsInFav.any { it.id == AppActionId.MOVE_LEFT })
        assertTrue(actionsInFav.any { it.id == AppActionId.MOVE_RIGHT })
        assertTrue(actionsInFav.any { it.id == AppActionId.CHANGE_CATEGORY && it.badge == "Streaming" })
        assertTrue(actionsInFav.last().id == AppActionId.UNINSTALL && actionsInFav.last().destructive)

        val actionsOutsideFav = buildAppActions(favApp, inFavouritesShelf = false)
        assertFalse(actionsOutsideFav.any { it.id == AppActionId.MOVE_LEFT })
        assertFalse(actionsOutsideFav.any { it.id == AppActionId.MOVE_RIGHT })
    }
}
