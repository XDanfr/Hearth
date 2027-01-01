package cc.xdan.materialtv.data

import androidx.compose.runtime.Immutable
import cc.xdan.materialtv.model.AppCategoryOptions
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.AppSortOrder
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.ShelfIds
import cc.xdan.materialtv.model.SpotlightMode
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WidgetKind

@Immutable
sealed interface HomeShelf {
    val id: String
    val title: String

    @Immutable
    data class ContinueWatching(
        override val id: String = ShelfIds.CONTINUE_WATCHING,
        override val title: String = "Continue watching",
        val items: List<WatchNextItem>,
    ) : HomeShelf

    @Immutable
    data class Apps(
        override val id: String,
        override val title: String,
        val apps: List<AppItem>,
        val isFavourites: Boolean = false,
    ) : HomeShelf

    @Immutable
    data class Widgets(
        override val id: String = ShelfIds.WIDGETS,
        override val title: String = "Widgets",
        val kinds: List<WidgetKind> = WidgetKind.entries,
    ) : HomeShelf
}

@Immutable
sealed interface SpotlightEntry {
    val key: String
    val dominantColor: Int?

    @Immutable
    data class Watch(val item: WatchNextItem) : SpotlightEntry {
        override val key: String = "cw:${item.id}"
        override val dominantColor: Int? = item.dominantColor
    }

    @Immutable
    data class App(val item: AppItem) : SpotlightEntry {
        override val key: String = "app:${item.packageName}"
        override val dominantColor: Int? = item.dominantColor
    }
}

object ShelfBuilder {
    fun mergeApps(raw: List<AppItem>, meta: UserAppMeta): List<AppItem> {
        val favIndex = meta.favourites.withIndex().associate { (i, pkg) -> pkg to i }
        return raw.map { app ->
            val catOverride = meta.customCategories[app.packageName]?.takeIf { it.isNotBlank() && it != AppCategoryOptions.AUTO }
            val resolvedCategory = catOverride ?: app.category
            val resolvedIsGame = if (catOverride != null) catOverride == AppCategoryOptions.GAME else app.isGame
            app.copy(
                customLabel = meta.customLabels[app.packageName],
                customCategory = catOverride,
                category = resolvedCategory,
                isGame = resolvedIsGame,
                isFavourite = favIndex.containsKey(app.packageName),
                favouriteOrder = favIndex[app.packageName] ?: Int.MAX_VALUE,
                isSpotlightPinned = app.packageName in meta.spotlightPins,
                isHidden = app.packageName in meta.hiddenPackages,
                lastLaunchedAt = meta.lastLaunched[app.packageName],
                launchCount = meta.launchCounts[app.packageName] ?: 0,
            )
        }
    }

    fun sortApps(apps: List<AppItem>, order: AppSortOrder): List<AppItem> = when (order) {
        AppSortOrder.ALPHA -> apps.sortedBy { it.displayLabel.lowercase() }
        AppSortOrder.RECENT -> apps.sortedWith(
            compareByDescending<AppItem> { it.lastLaunchedAt ?: 0L }
                .thenBy { it.displayLabel.lowercase() },
        )
        AppSortOrder.MOST_USED -> apps.sortedWith(
            compareByDescending<AppItem> { it.launchCount }
                .thenByDescending { it.lastLaunchedAt ?: 0L }
                .thenBy { it.displayLabel.lowercase() },
        )
        AppSortOrder.FAVOURITES_FIRST -> apps.sortedWith(
            compareByDescending<AppItem> { it.isFavourite }
                .thenBy { it.favouriteOrder }
                .thenBy { it.displayLabel.lowercase() },
        )
    }

    fun buildShelves(
        apps: List<AppItem>,
        watchNext: List<WatchNextItem>,
        settings: LauncherSettings,
    ): List<HomeShelf> {
        val visible = apps.filter { !it.isHidden }
        val nonGames = if (settings.separateGames) visible.filter { !it.isGame } else visible
        val games = if (settings.separateGames) visible.filter { it.isGame }.sortedBy { it.displayLabel.lowercase() } else emptyList()

        val watchInSpotlight = settings.spotlightMode == SpotlightMode.CONTINUE_WATCHING && watchNext.isNotEmpty()
        val available = LinkedHashMap<String, HomeShelf>()

        if (settings.showContinueWatching && watchNext.isNotEmpty() && !watchInSpotlight) {
            available[ShelfIds.CONTINUE_WATCHING] = HomeShelf.ContinueWatching(items = watchNext)
        }

        val favs = visible.filter { it.isFavourite }.sortedWith(compareBy({ it.favouriteOrder }, { it.displayLabel.lowercase() }))
        if (favs.isNotEmpty()) {
            available[ShelfIds.FAVOURITES] = HomeShelf.Apps(ShelfIds.FAVOURITES, "Favourites", favs, isFavourites = true)
        }

        val activeHomeWidgets = WidgetKind.entries.filter { it in settings.pinnedHomeWidgets }
        if (settings.showHomeWidgets && activeHomeWidgets.isNotEmpty()) {
            available[ShelfIds.WIDGETS] = HomeShelf.Widgets(kinds = activeHomeWidgets)
        }

        val recents = visible.filter { (it.lastLaunchedAt ?: 0L) > 0L }.sortedByDescending { it.lastLaunchedAt }.take(12)
        if (recents.isNotEmpty()) {
            available[ShelfIds.RECENT] = HomeShelf.Apps(ShelfIds.RECENT, "Recent", recents)
        }

        if (games.isNotEmpty()) {
            available[ShelfIds.GAMES] = HomeShelf.Apps(ShelfIds.GAMES, "Games", games)
        }

        if (settings.groupByCategory) {
            val video = nonGames.filter { it.category == "Video" }.sortedBy { it.displayLabel.lowercase() }
            if (video.isNotEmpty()) {
                available[ShelfIds.VIDEO] = HomeShelf.Apps(ShelfIds.VIDEO, "Video", video)
            }
            val music = nonGames.filter { it.category == "Music" }.sortedBy { it.displayLabel.lowercase() }
            if (music.isNotEmpty()) {
                available[ShelfIds.MUSIC] = HomeShelf.Apps(ShelfIds.MUSIC, "Music", music)
            }
            val others = nonGames.filter { it.category != "Video" && it.category != "Music" }.sortedBy { it.displayLabel.lowercase() }
            if (others.isNotEmpty()) {
                available[ShelfIds.OTHER_APPS] = HomeShelf.Apps(ShelfIds.OTHER_APPS, "Other apps", others)
            }
        } else {
            val tvApps = nonGames.filter { it.isTvApp }.sortedBy { it.displayLabel.lowercase() }
            if (tvApps.isNotEmpty()) {
                available[ShelfIds.TV_APPS] = HomeShelf.Apps(ShelfIds.TV_APPS, "TV apps", tvApps)
            }
            val sideloaded = nonGames.filter { !it.isTvApp }.sortedBy { it.displayLabel.lowercase() }
            if (sideloaded.isNotEmpty()) {
                available[ShelfIds.OTHER_APPS] = HomeShelf.Apps(ShelfIds.OTHER_APPS, "Other apps", sideloaded)
            }
        }

        val fullOrder = (settings.shelfOrder + ShelfIds.defaultOrder).distinct()
        return fullOrder
            .filter { it !in settings.hiddenShelves }
            .mapNotNull { available[it] }
    }

    fun buildSpotlight(
        apps: List<AppItem>,
        watchNext: List<WatchNextItem>,
        settings: LauncherSettings,
    ): List<SpotlightEntry> {
        if (settings.spotlightMode == SpotlightMode.OFF) return emptyList()
        val visible = apps.filter { !it.isHidden }

        if (settings.spotlightMode == SpotlightMode.CONTINUE_WATCHING && watchNext.isNotEmpty()) {
            return watchNext.take(8).map { SpotlightEntry.Watch(it) }
        }

        val entries = mutableListOf<SpotlightEntry>()
        val seen = mutableSetOf<String>()
        visible.filter { it.isSpotlightPinned }.sortedBy { it.displayLabel.lowercase() }.forEach {
            if (seen.add(it.packageName)) entries += SpotlightEntry.App(it)
        }
        visible.filter { it.isFavourite }.sortedBy { it.favouriteOrder }.forEach {
            if (entries.size < 8 && seen.add(it.packageName)) entries += SpotlightEntry.App(it)
        }
        visible.sortedWith(
            compareByDescending<AppItem> { it.hasBanner }
                .thenByDescending { it.lastLaunchedAt ?: 0L }
                .thenBy { it.displayLabel.lowercase() },
        ).forEach {
            if (entries.size < 8 && seen.add(it.packageName)) entries += SpotlightEntry.App(it)
        }
        return entries
    }
}
