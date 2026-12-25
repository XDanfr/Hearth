package cc.xdan.materialtv.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.HomeShelf
import cc.xdan.materialtv.data.ReleaseInfo
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.ShelfBuilder
import cc.xdan.materialtv.data.SpotlightEntry
import cc.xdan.materialtv.data.TvPlatformHelper
import cc.xdan.materialtv.data.UserAppMeta
import cc.xdan.materialtv.data.WatchNextRepository
import cc.xdan.materialtv.data.WeatherRepository
import cc.xdan.materialtv.input.TvInputBus
import cc.xdan.materialtv.input.TvNav
import cc.xdan.materialtv.model.AccentPresets
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.BackdropIntensity
import cc.xdan.materialtv.model.CardSize
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.PalettePreset
import cc.xdan.materialtv.model.ShelfCardStyle
import cc.xdan.materialtv.model.SpotlightMode
import cc.xdan.materialtv.model.ThemeMode
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.apps.AppFilter
import cc.xdan.materialtv.ui.components.PRESS_DELAY_MS
import cc.xdan.materialtv.ui.components.PickerOption
import cc.xdan.materialtv.ui.components.SearchHit
import cc.xdan.materialtv.ui.components.onboardingActionCount
import cc.xdan.materialtv.ui.settings.SettingEntry
import cc.xdan.materialtv.ui.settings.accentNameFor
import cc.xdan.materialtv.ui.widgets.WidgetAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class LauncherTab(val label: String) {
    HOME("Home"),
    APPS("Apps"),
    WIDGETS("Widgets"),
    SETTINGS("Settings"),
}

internal sealed interface Overlay {
    data class AppActions(val app: AppItem, val inFavouritesShelf: Boolean, val focus: Int = 0) : Overlay
    data class Rename(val target: RenameTarget, val initialText: String) : Overlay
    data object Search : Overlay
    data class Power(val focus: Int = 0) : Overlay
    data class ShelfOrder(val focus: Int = 0) : Overlay
    data class Onboarding(val step: Int = 0, val focus: Int = 0) : Overlay
    data class AccessibilityReminder(val focus: Int = 0) : Overlay
    data class Update(val release: ReleaseInfo, val focus: Int = 0) : Overlay
    data class OptionPicker(
        val title: String,
        val options: List<PickerOption>,
        val focus: Int,
        val onSelect: (Int) -> Unit,
    ) : Overlay
}

internal sealed interface RenameTarget {
    data class App(val packageName: String) : RenameTarget
    data object UserName : RenameTarget
    data object WeatherCity : RenameTarget
}

internal val keyboardRowsLower = listOf(
    listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j"),
    listOf("k", "l", "m", "n", "o", "p", "q", "r", "s", "t"),
    listOf("u", "v", "w", "x", "y", "z", "0", "1", "2", "3"),
    listOf("4", "5", "6", "7", "8", "9", " ", "-", "⌫", "SAVE"),
)

/**
 * Pure Back-press decision helper (never exits the launcher).
 * - If an overlay is open: closes it.
 * - Else if content is focused: focuses the top bar.
 * - Else if on top bar of a non-Home tab: goes to Home and focuses Spotlight (or shelf 0).
 * - Else if on top bar of Home: focuses Spotlight (or shelf 0).
 */
internal data class BackResult(
    val closeOverlay: Boolean = false,
    val barFocus: Boolean,
    val tabOrdinal: Int,
    val row: Int,
    val spotIdx: Int,
)

internal fun computeBack(
    hasOverlay: Boolean,
    barFocus: Boolean,
    tabOrdinal: Int,
    hasSpotlight: Boolean,
    currentRow: Int,
    currentSpotIdx: Int,
): BackResult {
    if (hasOverlay) return BackResult(closeOverlay = true, barFocus = barFocus, tabOrdinal = tabOrdinal, row = currentRow, spotIdx = currentSpotIdx)
    if (!barFocus) return BackResult(barFocus = true, tabOrdinal = tabOrdinal, row = currentRow, spotIdx = currentSpotIdx)
    val topRow = if (hasSpotlight) -1 else 0
    return BackResult(barFocus = false, tabOrdinal = 0, row = topRow, spotIdx = 0)
}

/**
 * Pure D-pad state transition for the Apps tab (filter chip bar + app grid).
 * Kept framework-free so category navigation can be unit-tested cleanly on the JVM.
 */
internal data class AppsNavState(
    val barFocus: Boolean,
    val filterRowFocus: Boolean,
    val filterIdx: Int,
    val filterFocusIdx: Int,
    val gridIdx: Int,
    val activateApp: Boolean = false,
    val openAppActions: Boolean = false,
)

internal fun stepAppsNav(
    nav: TvNav,
    filterRowFocus: Boolean,
    filterIdx: Int,
    filterFocusIdx: Int,
    filterCount: Int,
    gridIdx: Int,
    gridCols: Int,
    appCount: Int,
): AppsNavState {
    val safeFilterCount = filterCount.coerceAtLeast(1)
    val safeCols = gridCols.coerceAtLeast(1)
    val safeFilterIdx = filterIdx.coerceIn(0, safeFilterCount - 1)
    val safeFilterFocusIdx = filterFocusIdx.coerceIn(0, safeFilterCount - 1)
    val safeGridIdx = if (appCount > 0) gridIdx.coerceIn(0, appCount - 1) else 0

    // If the current category has no apps, keep D-pad focus in the filter row so the user is never stranded.
    if (filterRowFocus || appCount == 0) {
        return when (nav) {
            TvNav.UP -> AppsNavState(
                barFocus = true,
                filterRowFocus = false,
                filterIdx = safeFilterIdx,
                filterFocusIdx = safeFilterFocusIdx,
                gridIdx = safeGridIdx,
            )
            TvNav.DOWN -> AppsNavState(
                barFocus = false,
                filterRowFocus = appCount == 0,
                filterIdx = safeFilterIdx,
                filterFocusIdx = safeFilterFocusIdx,
                gridIdx = 0,
            )
            TvNav.LEFT -> AppsNavState(
                barFocus = false,
                filterRowFocus = true,
                filterIdx = safeFilterIdx,
                filterFocusIdx = (safeFilterFocusIdx - 1).coerceAtLeast(0),
                gridIdx = safeGridIdx,
            )
            TvNav.RIGHT -> AppsNavState(
                barFocus = false,
                filterRowFocus = true,
                filterIdx = safeFilterIdx,
                filterFocusIdx = (safeFilterFocusIdx + 1).coerceAtMost(safeFilterCount - 1),
                gridIdx = safeGridIdx,
            )
            TvNav.CONFIRM -> AppsNavState(
                barFocus = false,
                filterRowFocus = true,
                filterIdx = safeFilterFocusIdx,
                filterFocusIdx = safeFilterFocusIdx,
                gridIdx = 0,
            )
            TvNav.PREV_PAGE -> {
                val next = (safeFilterIdx - 1 + safeFilterCount) % safeFilterCount
                AppsNavState(false, appCount == 0, next, next, 0)
            }
            TvNav.NEXT_PAGE -> {
                val next = (safeFilterIdx + 1) % safeFilterCount
                AppsNavState(false, appCount == 0, next, next, 0)
            }
            else -> AppsNavState(false, true, safeFilterIdx, safeFilterFocusIdx, safeGridIdx)
        }
    }

    return when (nav) {
        TvNav.LEFT -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx - 1).coerceAtLeast(0))
        TvNav.RIGHT -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx + 1).coerceAtMost(appCount - 1))
        TvNav.UP -> if (safeGridIdx < safeCols) {
            AppsNavState(false, true, safeFilterIdx, safeFilterIdx, safeGridIdx)
        } else {
            AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx - safeCols).coerceAtLeast(0))
        }
        TvNav.DOWN -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, (safeGridIdx + safeCols).coerceAtMost(appCount - 1))
        TvNav.PREV_PAGE -> {
            val next = (safeFilterIdx - 1 + safeFilterCount) % safeFilterCount
            AppsNavState(false, false, next, next, 0)
        }
        TvNav.NEXT_PAGE -> {
            val next = (safeFilterIdx + 1) % safeFilterCount
            AppsNavState(false, false, next, next, 0)
        }
        TvNav.CONFIRM -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, safeGridIdx, activateApp = true)
        TvNav.LONG_CONFIRM -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, safeGridIdx, openAppActions = true)
        else -> AppsNavState(false, false, safeFilterIdx, safeFilterFocusIdx, safeGridIdx)
    }
}

@Stable
internal class LauncherCoordinator(
    private val context: Context,
    private val scope: CoroutineScope,
    private val appRepo: AppRepository,
    private val watchNextRepo: WatchNextRepository,
    private val settingsStore: SettingsStore,
    private val weatherRepo: WeatherRepository,
    val updateCoordinator: UpdateCoordinator,
) {
    private var apps: List<AppItem> = emptyList()
    private var watchNext: List<WatchNextItem> = emptyList()
    private var settings: LauncherSettings = LauncherSettings()
    private var appMeta: UserAppMeta = UserAppMeta()
    private var onRescanApps: () -> Unit = {}
    private var onRefreshSystem: () -> Unit = {}
    private var onAddAppWidget: () -> Unit = {}
    private var onRemoveAppWidget: (Int) -> Unit = {}

    var shelves by mutableStateOf<List<HomeShelf>>(emptyList())
        private set
    var spotlight by mutableStateOf<List<SpotlightEntry>>(emptyList())
        private set
    var filters by mutableStateOf(defaultFilters(false))
        private set
    var filteredApps by mutableStateOf<List<AppItem>>(emptyList())
        private set

    val detectedPlatform: TvPlatform = TvPlatformHelper.detectPlatform(context)
    var activePlatform by mutableStateOf(detectedPlatform)
        private set
    var accessibilityActive by mutableStateOf(TvPlatformHelper.isAccessibilityOverrideActive(context))
        private set
    var weather by mutableStateOf(WeatherState())
        private set

    var tab by mutableStateOf(LauncherTab.HOME)
        private set
    var barFocus by mutableStateOf(false)
        private set
    var topActionFocus by mutableIntStateOf(-1) // -1 = tabs, 0 = profile, 1 = search, 2 = power
        private set

    // Home focus: always begin on Spotlight (-1) once apps/watch-next load
    var row by mutableIntStateOf(-1)
        private set
    var spotIdx by mutableIntStateOf(0)
        private set
    val cols = mutableStateMapOf<Int, Int>()

    // Apps focus (filter chip row + grid)
    var filterIdx by mutableIntStateOf(0)
        private set
    var filterRowFocus by mutableStateOf(false)
        private set
    var filterFocusIdx by mutableIntStateOf(0)
        private set
    var gridIdx by mutableIntStateOf(0)
        private set
    var gridCols by mutableIntStateOf(5)
        private set

    // Widgets focus (0..5 = 3×2 grid, 6..9 = shortcuts, 10+ = pinned)
    var widgetFocusIdx by mutableIntStateOf(0)
        private set
    val maxWidgetIdx: Int
        get() = 9 + appMeta.pinnedWidgets.size

    // Settings focus
    var settingFocusIdx by mutableIntStateOf(0)
        private set

    // Overlays
    val overlays = mutableStateListOf<Overlay>()

    // Onboarding & reminder one-shot flags
    private var onboardingPrompted = false
    private var accessibilityReminderPrompted = false

    // Text input / Search overlay state
    var renameText by mutableStateOf("")
        private set
    var kr by mutableIntStateOf(0)
        private set
    var kc by mutableIntStateOf(0)
        private set
    var upperCase by mutableStateOf(false)
        private set

    var searchQuery by mutableStateOf("")
        private set
    var searchInResults by mutableStateOf(false)
        private set
    var searchResultIdx by mutableIntStateOf(0)
        private set

    var pressPulse by mutableIntStateOf(0)
        private set

    val powerLabels = listOf("Switch Profile", "TV Settings", "Network", "Display", "Default Home", "Refresh Apps")

    val focusedHomeApp: AppItem?
        get() = when (tab) {
            LauncherTab.HOME -> when {
                row == -1 -> (spotlight.getOrNull(spotIdx) as? SpotlightEntry.App)?.item
                else -> (shelves.getOrNull(row) as? HomeShelf.Apps)?.let { s ->
                    s.apps.getOrNull((cols[row] ?: 0).coerceIn(0, (s.apps.size - 1).coerceAtLeast(0)))
                }
            }
            LauncherTab.APPS -> if (filterRowFocus) null else filteredApps.getOrNull(gridIdx)
            else -> null
        }

    val focusedHomeWatch: WatchNextItem?
        get() = if (tab == LauncherTab.HOME) {
            when {
                row == -1 -> (spotlight.getOrNull(spotIdx) as? SpotlightEntry.Watch)?.item
                else -> (shelves.getOrNull(row) as? HomeShelf.ContinueWatching)?.let { s ->
                    s.items.getOrNull((cols[row] ?: 0).coerceIn(0, (s.items.size - 1).coerceAtLeast(0)))
                }
            }
        } else null

    val searchResults: List<SearchHit>
        get() {
            val q = searchQuery.trim().lowercase()
            val appHits = apps.filter {
                !it.isHidden && (q.isEmpty() || it.displayLabel.lowercase().contains(q) || it.category.lowercase().contains(q))
            }
                .take(10)
                .map { SearchHit.App(it) }
            val watchHits = if (q.isEmpty()) emptyList() else watchNext.filter {
                it.title.lowercase().contains(q) || (it.episodeTitle?.lowercase()?.contains(q) == true)
            }.map { SearchHit.Watch(it) }
            return watchHits + appHits
        }

    private var inputsInitialized = false

    fun syncInputs(
        apps: List<AppItem>,
        watchNext: List<WatchNextItem>,
        settings: LauncherSettings,
        appMeta: UserAppMeta,
        onRescanApps: () -> Unit,
        onRefreshSystem: () -> Unit,
        onAddAppWidget: () -> Unit,
        onRemoveAppWidget: (Int) -> Unit,
    ) {
        val dataChanged = !inputsInitialized ||
            this.apps != apps ||
            this.watchNext != watchNext ||
            this.settings != settings ||
            this.appMeta != appMeta

        this.apps = apps
        this.watchNext = watchNext
        this.settings = settings
        this.appMeta = appMeta
        this.onRescanApps = onRescanApps
        this.onRefreshSystem = onRefreshSystem
        this.onAddAppWidget = onAddAppWidget
        this.onRemoveAppWidget = onRemoveAppWidget

        if (!dataChanged) return
        inputsInitialized = true

        activePlatform = settings.tvPlatform ?: detectedPlatform
        shelves = ShelfBuilder.buildShelves(apps, watchNext, settings)
        spotlight = ShelfBuilder.buildSpotlight(apps, watchNext, settings)

        if (row == -1 && spotlight.isEmpty() && apps.isNotEmpty()) row = 0
        if (row >= shelves.size) row = if (shelves.isEmpty()) -1 else shelves.lastIndex
        if (spotIdx > spotlight.lastIndex && spotlight.isNotEmpty()) spotIdx = spotlight.lastIndex

        val hasHidden = apps.any { it.isHidden }
        filters = defaultFilters(hasHidden)
        if (filterIdx > filters.lastIndex) filterIdx = 0
        if (filterFocusIdx > filters.lastIndex) filterFocusIdx = filters.lastIndex
        filteredApps = computeFilteredApps(apps, filters, filterIdx)
        if (gridIdx > filteredApps.lastIndex) gridIdx = filteredApps.lastIndex.coerceAtLeast(0)
        if (filteredApps.isEmpty() && tab == LauncherTab.APPS && !barFocus) {
            filterRowFocus = true
            filterFocusIdx = filterIdx
        }
    }

    fun refreshAccessibilityStatus() {
        accessibilityActive = TvPlatformHelper.isAccessibilityOverrideActive(context)
    }

    suspend fun refreshWeather(city: String, force: Boolean = false) {
        weather = weather.copy(city = city, isLoading = true)
        weather = weatherRepo.fetch(city, force = force)
    }

    fun maybeShowLaunchPrompts(settingsLoaded: Boolean) {
        if (!settingsLoaded) return
        if (!settings.onboardingCompleted && !onboardingPrompted) {
            onboardingPrompted = true
            overlays += Overlay.Onboarding(step = 0, focus = 0)
        } else if (settings.onboardingCompleted && !accessibilityReminderPrompted) {
            accessibilityReminderPrompted = true
            val needsAccessibility = TvPlatformHelper.guidanceFor(activePlatform).prefersAccessibility
            val isDefault = TvPlatformHelper.isDefaultHome(context)
            val a11yActive = TvPlatformHelper.isAccessibilityOverrideActive(context)
            if (needsAccessibility && !isDefault && !a11yActive) {
                overlays += Overlay.AccessibilityReminder(focus = 0)
            }
        }
    }

    fun onAutoUpdateFound(release: ReleaseInfo) {
        if (overlays.none { it is Overlay.Update || it is Overlay.Onboarding }) {
            overlays += Overlay.Update(release)
        }
    }

    fun onTabSelected(target: LauncherTab) {
        tab = target
        barFocus = false
        topActionFocus = -1
        if (target == LauncherTab.APPS) {
            filterFocusIdx = filterIdx
            filterRowFocus = filteredApps.isEmpty()
        }
    }

    fun onFilterClick(idx: Int) {
        filterIdx = idx.coerceIn(0, filters.lastIndex)
        filterFocusIdx = filterIdx
        gridIdx = 0
        barFocus = false
        filterRowFocus = true
        filteredApps = computeFilteredApps(apps, filters, filterIdx)
    }

    fun onFilterGridCols(cols: Int) {
        gridCols = cols
    }

    fun onAppClick(index: Int) {
        barFocus = false
        filterRowFocus = false
        if (gridIdx == index) {
            filteredApps.getOrNull(index)?.let(::launchApp)
        } else {
            gridIdx = index
        }
    }

    fun onWidgetFocusIndex(index: Int) {
        widgetFocusIdx = index
    }

    fun onSettingSelect(index: Int) {
        settingFocusIdx = index
    }

    fun openSearchOverlay() {
        searchQuery = ""
        searchInResults = false
        kr = 0
        kc = 0
        overlays += Overlay.Search
    }

    fun openPowerOverlay() {
        overlays += Overlay.Power()
    }

    fun dismissOverlay(overlay: Overlay) {
        overlays.remove(overlay)
    }

    fun handlePowerPick(overlay: Overlay.Power, idx: Int) {
        overlays.remove(overlay)
        when (idx) {
            0 -> switchProfile()
            1 -> openSystemIntent(Settings.ACTION_SETTINGS)
            2 -> openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
            3 -> openSystemIntent(Settings.ACTION_DISPLAY_SETTINGS)
            4 -> TvPlatformHelper.openHomeSettings(context)
            5 -> onRescanApps()
        }
    }

    fun handleShelfToggle(id: String) {
        scope.launch { settingsStore.toggleShelfVisibility(id) }
    }

    fun handleAccessibilityReminderAction(overlay: Overlay.AccessibilityReminder, idx: Int) {
        when (idx) {
            0 -> TvPlatformHelper.openSelfAppInfo(context)
            1 -> {
                scope.launch { settingsStore.updateSettings { it.copy(overrideHomeEnabled = true) } }
                TvPlatformHelper.openAccessibilitySettings(context)
            }
            else -> overlays.remove(overlay)
        }
    }

    fun handleUpdateAction(overlay: Overlay.Update, idx: Int) {
        if (idx == 0) {
            updateCoordinator.startDownload(overlay.release) { overlays.remove(overlay) }
        } else {
            overlays.remove(overlay)
        }
    }

    fun handleOptionPickerPick(overlay: Overlay.OptionPicker, idx: Int) {
        overlay.onSelect(idx)
        overlays.remove(overlay)
    }

    fun handleRenameKeyClick(overlay: Overlay.Rename, r: Int, c: Int) {
        val keys = currentRenameKeys()
        kr = r
        kc = c
        when (val k = keys[r][c]) {
            "⌫" -> renameText = renameText.dropLast(1)
            "SAVE" -> {
                commitRename(overlay.target, renameText)
                overlays.remove(overlay)
            }
            else -> renameText += k
        }
    }

    fun handleSearchKeyClick(r: Int, c: Int) {
        val keys = currentSearchKeys()
        kr = r
        kc = c
        when (val k = keys[r][c]) {
            "⌫" -> searchQuery = searchQuery.dropLast(1)
            "DONE" -> if (searchResults.isNotEmpty()) {
                searchInResults = true
                searchResultIdx = 0
            }
            else -> searchQuery += k
        }
    }

    fun handleSearchResultClick(overlay: Overlay.Search, hit: SearchHit) {
        overlays.remove(overlay)
        when (hit) {
            is SearchHit.App -> launchApp(hit.item)
            is SearchHit.Watch -> launchWatch(hit.item)
        }
    }

    fun currentRenameKeys(): List<List<String>> =
        if (upperCase) keyboardRowsLower.map { r -> r.map { if (it.length == 1) it.uppercase() else it } }
        else keyboardRowsLower

    fun currentSearchKeys(): List<List<String>> =
        keyboardRowsLower.map { r -> r.map { if (it == "SAVE") "DONE" else it } }

    fun openSystemIntent(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    fun switchProfile() {
        if (!TvPlatformHelper.switchProfile(context)) {
            Toast.makeText(context, "Profiles unavailable", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchApp(app: AppItem) {
        if (appRepo.launchApp(app)) {
            scope.launch { settingsStore.recordLaunch(app.packageName) }
        } else {
            Toast.makeText(context, "Unable to open ${app.displayLabel}", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchWatch(item: WatchNextItem) {
        if (item.isSample) {
            Toast.makeText(context, "Sample item", Toast.LENGTH_SHORT).show()
        } else if (!watchNextRepo.launchItem(item)) {
            Toast.makeText(context, "Unable to open ${item.title}", Toast.LENGTH_SHORT).show()
        }
    }

    fun handleWidgetAction(action: WidgetAction) {
        when (action) {
            WidgetAction.RefreshWeather -> scope.launch {
                refreshWeather(settings.weatherCity, force = true)
            }
            WidgetAction.RefreshSystem -> onRefreshSystem()
            WidgetAction.OpenNetwork -> openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
            WidgetAction.OpenSettings -> openSystemIntent(Settings.ACTION_SETTINGS)
            WidgetAction.OpenDisplay -> openSystemIntent(Settings.ACTION_DISPLAY_SETTINGS)
            WidgetAction.SetDefaultHome -> TvPlatformHelper.openHomeSettings(context)
            WidgetAction.SwitchProfile -> switchProfile()
            WidgetAction.AddAppWidget -> onAddAppWidget()
            is WidgetAction.RemoveAppWidget -> {
                onRemoveAppWidget(action.id)
                Toast.makeText(context, "Removed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun onSpotClick(i: Int) {
        if (row == -1 && spotIdx == i) {
            when (val e = spotlight.getOrNull(i)) {
                is SpotlightEntry.App -> launchApp(e.item)
                is SpotlightEntry.Watch -> launchWatch(e.item)
                null -> {}
            }
        } else {
            row = -1
            spotIdx = i
            barFocus = false
        }
    }

    fun onShelfItemClick(r: Int, c: Int) {
        if (row == r && (cols[r] ?: 0) == c) {
            when (val s = shelves.getOrNull(r)) {
                is HomeShelf.ContinueWatching -> s.items.getOrNull(c)?.let(::launchWatch)
                is HomeShelf.Apps -> s.apps.getOrNull(c)?.let(::launchApp)
                is HomeShelf.Widgets -> {
                    val kind = s.kinds.getOrNull(c)
                    if (kind == WidgetKind.PROFILE) switchProfile()
                    else if (kind == WidgetKind.WEATHER) handleWidgetAction(WidgetAction.RefreshWeather)
                    else tab = LauncherTab.WIDGETS
                }
                null -> {}
            }
        } else {
            row = r
            cols[r] = c
            barFocus = false
        }
    }

    fun buildAppActionLabels(o: Overlay.AppActions): List<String> = buildList {
        add(if (o.app.isFavourite) "Remove from Favourites" else "Add to Favourites")
        add(if (o.app.isSpotlightPinned) "Unpin from Spotlight" else "Pin to Spotlight")
        if (o.inFavouritesShelf && o.app.isFavourite) {
            add("Move Left")
            add("Move Right")
        }
        add("Rename")
        add(if (o.app.isHidden) "Unhide" else "Hide")
        add("App Info")
        add("Uninstall")
    }

    fun executeAppAction(o: Overlay.AppActions, idx: Int) {
        val label = buildAppActionLabels(o).getOrNull(idx) ?: return
        val pkg = o.app.packageName
        when (label) {
            "Add to Favourites", "Remove from Favourites" -> {
                scope.launch { settingsStore.toggleFavourite(pkg) }
                overlays.remove(o)
            }
            "Pin to Spotlight", "Unpin from Spotlight" -> {
                scope.launch { settingsStore.toggleSpotlightPin(pkg) }
                overlays.remove(o)
            }
            "Move Left" -> { scope.launch { settingsStore.moveFavourite(pkg, -1) }; overlays.remove(o) }
            "Move Right" -> { scope.launch { settingsStore.moveFavourite(pkg, +1) }; overlays.remove(o) }
            "Rename" -> {
                overlays.remove(o)
                renameText = o.app.displayLabel
                kr = 0
                kc = 0
                overlays += Overlay.Rename(RenameTarget.App(pkg), o.app.displayLabel)
            }
            "Hide", "Unhide" -> { scope.launch { settingsStore.toggleHidden(pkg) }; overlays.remove(o) }
            "App Info" -> { overlays.remove(o); appRepo.openAppInfo(pkg) }
            "Uninstall" -> { overlays.remove(o); appRepo.uninstallApp(pkg) }
        }
    }

    fun commitRename(target: RenameTarget, value: String) {
        when (target) {
            is RenameTarget.App -> scope.launch { settingsStore.setCustomLabel(target.packageName, value) }
            RenameTarget.UserName -> scope.launch { settingsStore.updateSettings { it.copy(userName = value.trim().take(28)) } }
            RenameTarget.WeatherCity -> scope.launch {
                val city = value.trim().ifBlank { "London" }
                settingsStore.updateSettings { it.copy(weatherCity = city) }
            }
        }
    }

    private fun cycleOnboardingTheme(delta: Int) {
        // Indices 0..AccentPresets.lastIndex = fixed accent presets; last slot = Dynamic.
        val count = AccentPresets.size + 1
        val currentIdx = if (settings.colorFromFocused) AccentPresets.size
        else AccentPresets.indexOfFirst { it.second == settings.seedColorArgb }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta + count) % count
        scope.launch {
            if (nextIdx == AccentPresets.size) {
                settingsStore.updateSettings { it.copy(colorFromFocused = true) }
            } else {
                val seed = AccentPresets[nextIdx].second
                settingsStore.updateSettings { it.copy(colorFromFocused = false, seedColorArgb = seed) }
            }
        }
    }

    fun handleOnboardingAction(o: Overlay.Onboarding, idx: Int, delta: Int = 1, fromDirectional: Boolean = false) {
        val overlayIdx = overlays.indexOfLast { it is Overlay.Onboarding }
        fun goStep(nextStep: Int, nextFocus: Int = 0) {
            if (overlayIdx >= 0) overlays[overlayIdx] = Overlay.Onboarding(step = nextStep, focus = nextFocus)
        }
        fun finish() {
            scope.launch { settingsStore.updateSettings { it.copy(onboardingCompleted = true) } }
            overlays.remove(o)
        }
        when (o.step) {
            0 -> when (idx) {
                0 -> goStep(1, 0)
                1 -> finish()
            }
            1 -> when (idx) {
                0 -> {
                    renameText = settings.userName
                    kr = 0
                    kc = 0
                    overlays += Overlay.Rename(RenameTarget.UserName, settings.userName)
                }
                1 -> goStep(2, 0)
                2 -> goStep(0, 0)
            }
            2 -> when (idx) {
                0 -> if (fromDirectional) {
                    cycleOnboardingTheme(delta)
                } else {
                    val currentIdx = if (settings.colorFromFocused) AccentPresets.size
                    else AccentPresets.indexOfFirst { it.second == settings.seedColorArgb }.coerceAtLeast(0)
                    val options = AccentPresets.map { (name, argb) ->
                        PickerOption(name, swatchArgb = argb, selected = !settings.colorFromFocused && argb == settings.seedColorArgb)
                    } + PickerOption("Dynamic", swatchArgb = null, selected = settings.colorFromFocused)
                    overlays += Overlay.OptionPicker(
                        title = "Accent color",
                        options = options,
                        focus = currentIdx,
                        onSelect = { picked ->
                            scope.launch {
                                if (picked == AccentPresets.size) {
                                    settingsStore.updateSettings { it.copy(colorFromFocused = true) }
                                } else {
                                    val seed = AccentPresets.getOrNull(picked)?.second ?: return@launch
                                    settingsStore.updateSettings { it.copy(colorFromFocused = false, seedColorArgb = seed) }
                                }
                            }
                        },
                    )
                }
                1 -> if (fromDirectional) {
                    val list = ThemeMode.entries
                    scope.launch { settingsStore.updateSettings { it.copy(themeMode = list[(it.themeMode.ordinal + delta + list.size) % list.size]) } }
                } else {
                    val list = ThemeMode.entries
                    overlays += Overlay.OptionPicker(
                        title = "Theme mode",
                        options = list.map { PickerOption(it.label, selected = it == settings.themeMode) },
                        focus = settings.themeMode.ordinal,
                        onSelect = { picked ->
                            val mode = list.getOrNull(picked) ?: return@OptionPicker
                            scope.launch { settingsStore.updateSettings { it.copy(themeMode = mode) } }
                        },
                    )
                }
                2 -> scope.launch { settingsStore.updateSettings { it.copy(seasonalTouches = !it.seasonalTouches) } }
                3 -> goStep(3, 0)
                4 -> goStep(1, 0)
            }
            3 -> when (idx) {
                0 -> if (fromDirectional) {
                    val list = SpotlightMode.entries
                    scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = list[(it.spotlightMode.ordinal + delta + list.size) % list.size]) } }
                } else {
                    val list = SpotlightMode.entries
                    overlays += Overlay.OptionPicker(
                        title = "Top spotlight",
                        options = list.map { PickerOption(it.label, selected = it == settings.spotlightMode) },
                        focus = settings.spotlightMode.ordinal,
                        onSelect = { picked ->
                            val mode = list.getOrNull(picked) ?: return@OptionPicker
                            scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = mode) } }
                        },
                    )
                }
                1 -> scope.launch { settingsStore.updateSettings { it.copy(separateGames = !it.separateGames) } }
                2 -> {
                    renameText = settings.weatherCity
                    kr = 0
                    kc = 0
                    overlays += Overlay.Rename(RenameTarget.WeatherCity, settings.weatherCity)
                }
                3 -> goStep(4, 0)
                4 -> goStep(2, 0)
            }
            else -> when (idx) {
                0 -> {
                    val platforms = TvPlatform.entries
                    val next = platforms[(activePlatform.ordinal + delta + platforms.size) % platforms.size]
                    scope.launch { settingsStore.updateSettings { it.copy(tvPlatform = next) } }
                }
                1 -> TvPlatformHelper.openSelfAppInfo(context)
                2 -> {
                    scope.launch { settingsStore.updateSettings { it.copy(overrideHomeEnabled = true) } }
                    TvPlatformHelper.openAccessibilitySettings(context)
                }
                3 -> TvPlatformHelper.openHomeSettings(context)
                4 -> finish()
                5 -> goStep(3, 0)
            }
        }
    }

    fun buildSettingEntries(
        currentSettings: LauncherSettings,
        isAccessibilityActive: Boolean,
        platform: TvPlatform,
        isCheckingUpdate: Boolean,
        availableUpdate: ReleaseInfo?,
    ): List<SettingEntry> = listOf(
        // Appearance
        SettingEntry("Appearance", "Theme mode", currentSettings.themeMode.label, onActivate = {
            val list = ThemeMode.entries
            overlays += Overlay.OptionPicker(
                title = "Theme mode",
                options = list.map { PickerOption(it.label, selected = it == currentSettings.themeMode) },
                focus = currentSettings.themeMode.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(themeMode = picked) } }
                },
            )
        }, onStep = { d ->
            val list = ThemeMode.entries
            scope.launch { settingsStore.updateSettings { it.copy(themeMode = list[(it.themeMode.ordinal + d + list.size) % list.size]) } }
        }),
        SettingEntry("Appearance", "Palette style", currentSettings.palettePreset.label, onActivate = {
            val list = PalettePreset.entries
            overlays += Overlay.OptionPicker(
                title = "Palette style",
                options = list.map { PickerOption(it.label, selected = it == currentSettings.palettePreset) },
                focus = currentSettings.palettePreset.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(palettePreset = picked) } }
                },
            )
        }, onStep = { d ->
            val list = PalettePreset.entries
            scope.launch { settingsStore.updateSettings { it.copy(palettePreset = list[(it.palettePreset.ordinal + d + list.size) % list.size]) } }
        }),
        SettingEntry("Appearance", "Dynamic color", if (currentSettings.colorFromFocused) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(colorFromFocused = !it.colorFromFocused) } }
        }),
        SettingEntry("Appearance", "Accent color", accentNameFor(currentSettings.seedColorArgb), swatchArgb = currentSettings.seedColorArgb, onActivate = {
            val currentIdx = AccentPresets.indexOfFirst { it.second == currentSettings.seedColorArgb }.coerceAtLeast(0)
            overlays += Overlay.OptionPicker(
                title = "Accent color",
                options = AccentPresets.map { (name, argb) ->
                    PickerOption(name, swatchArgb = argb, selected = argb == currentSettings.seedColorArgb)
                },
                focus = currentIdx,
                onSelect = { idx ->
                    val picked = AccentPresets.getOrNull(idx)?.second ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(seedColorArgb = picked) } }
                },
            )
        }, onStep = { d ->
            val idx = AccentPresets.indexOfFirst { it.second == currentSettings.seedColorArgb }.coerceAtLeast(0)
            val next = AccentPresets[(idx + d + AccentPresets.size) % AccentPresets.size].second
            scope.launch { settingsStore.updateSettings { it.copy(seedColorArgb = next) } }
        }),
        SettingEntry("Appearance", "Backdrop", currentSettings.backdropIntensity.label, onActivate = {
            val list = BackdropIntensity.entries
            overlays += Overlay.OptionPicker(
                title = "Backdrop",
                options = list.map { PickerOption(it.label, selected = it == currentSettings.backdropIntensity) },
                focus = currentSettings.backdropIntensity.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(backdropIntensity = picked) } }
                },
            )
        }, onStep = { d ->
            val list = BackdropIntensity.entries
            scope.launch { settingsStore.updateSettings { it.copy(backdropIntensity = list[(it.backdropIntensity.ordinal + d + list.size) % list.size]) } }
        }),
        SettingEntry("Appearance", "Reduce motion", if (currentSettings.reduceMotion) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(reduceMotion = !it.reduceMotion) } }
        }),
        SettingEntry("Appearance", "Seasonal touches", if (currentSettings.seasonalTouches) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(seasonalTouches = !it.seasonalTouches) } }
        }),

        // Home & Layout
        SettingEntry("Home & Layout", "Top spotlight", currentSettings.spotlightMode.label, onActivate = {
            val list = SpotlightMode.entries
            overlays += Overlay.OptionPicker(
                title = "Top spotlight",
                options = list.map { PickerOption(it.label, selected = it == currentSettings.spotlightMode) },
                focus = currentSettings.spotlightMode.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = picked) } }
                },
            )
        }, onStep = { d ->
            val list = SpotlightMode.entries
            scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = list[(it.spotlightMode.ordinal + d + list.size) % list.size]) } }
        }),
        SettingEntry("Home & Layout", "Shelf card style", currentSettings.shelfCardStyle.label, onActivate = {
            val list = ShelfCardStyle.entries
            overlays += Overlay.OptionPicker(
                title = "Shelf card style",
                options = list.map { PickerOption(it.label, selected = it == currentSettings.shelfCardStyle) },
                focus = currentSettings.shelfCardStyle.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(shelfCardStyle = picked) } }
                },
            )
        }, onStep = { d ->
            val list = ShelfCardStyle.entries
            scope.launch { settingsStore.updateSettings { it.copy(shelfCardStyle = list[(it.shelfCardStyle.ordinal + d + list.size) % list.size]) } }
        }),
        SettingEntry("Home & Layout", "Card size", currentSettings.cardSize.label, onActivate = {
            val list = CardSize.entries
            overlays += Overlay.OptionPicker(
                title = "Card size",
                options = list.map { PickerOption(it.label, selected = it == currentSettings.cardSize) },
                focus = currentSettings.cardSize.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(cardSize = picked) } }
                },
            )
        }, onStep = { d ->
            val list = CardSize.entries
            scope.launch { settingsStore.updateSettings { it.copy(cardSize = list[(it.cardSize.ordinal + d + list.size) % list.size]) } }
        }),
        SettingEntry("Home & Layout", "Shelf order & visibility", "Customize", onActivate = {
            overlays += Overlay.ShelfOrder()
        }),
        SettingEntry("Home & Layout", "Greeting", if (currentSettings.showGreeting) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(showGreeting = !it.showGreeting) } }
        }),
        SettingEntry("Home & Layout", "Name", currentSettings.userName.ifBlank { "None" }, onActivate = {
            renameText = currentSettings.userName
            kr = 0
            kc = 0
            overlays += Overlay.Rename(RenameTarget.UserName, currentSettings.userName)
        }),
        SettingEntry("Home & Layout", "Top-bar clock", if (currentSettings.showClock) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(showClock = !it.showClock) } }
        }),
        SettingEntry("Home & Layout", "Widgets shelf", if (currentSettings.showHomeWidgets) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(showHomeWidgets = !it.showHomeWidgets) } }
        }),

        // Categories
        SettingEntry("Categories", "Separate Games shelf", if (currentSettings.separateGames) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(separateGames = !it.separateGames) } }
        }),
        SettingEntry("Categories", "Group apps by category", if (currentSettings.groupByCategory) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(groupByCategory = !it.groupByCategory) } }
        }),

        // Continue Watching
        SettingEntry("Continue Watching", "Enabled", if (currentSettings.showContinueWatching) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(showContinueWatching = !it.showContinueWatching) } }
        }),
        SettingEntry("Continue Watching", "Sample preview", if (currentSettings.showSampleContinueWatching) "On" else "Off", onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(showSampleContinueWatching = !it.showSampleContinueWatching) } }
        }),

        // TV & Default Home
        SettingEntry(
            "TV & Default Home",
            "Home override (Accessibility)",
            if (currentSettings.overrideHomeEnabled && isAccessibilityActive) "Active"
            else if (currentSettings.overrideHomeEnabled) "Needs Access"
            else "Off",
            onActivate = {
                scope.launch {
                    val next = !currentSettings.overrideHomeEnabled
                    settingsStore.updateSettings { it.copy(overrideHomeEnabled = next) }
                    if (next && !TvPlatformHelper.isAccessibilityOverrideActive(context)) {
                        TvPlatformHelper.openAccessibilitySettings(context)
                    }
                }
            },
        ),
        SettingEntry("TV & Default Home", "TV Setup", platform.label, onActivate = {
            overlays += Overlay.Onboarding(step = 0, focus = 0)
        }),
        SettingEntry("TV & Default Home", "Switch Profile", "Open", onActivate = { switchProfile() }),
        SettingEntry("TV & Default Home", "Default Home selector", "Open", onActivate = { TvPlatformHelper.openHomeSettings(context) }),
        SettingEntry("TV & Default Home", "Weather city", currentSettings.weatherCity, onActivate = {
            renameText = currentSettings.weatherCity
            kr = 0
            kc = 0
            overlays += Overlay.Rename(RenameTarget.WeatherCity, currentSettings.weatherCity)
        }),
        SettingEntry("TV & Default Home", "Rescan apps", "Refresh", onActivate = {
            onRescanApps()
            Toast.makeText(context, "Refreshed", Toast.LENGTH_SHORT).show()
        }),
        SettingEntry(
            "TV & Default Home",
            "Updates",
            when {
                isCheckingUpdate -> "Checking…"
                availableUpdate != null -> availableUpdate.tagName
                else -> "v${updateCoordinator.currentVersion}"
            },
            onActivate = {
                val found = availableUpdate
                if (found != null) overlays += Overlay.Update(found)
                else updateCoordinator.triggerManualCheck { overlays += Overlay.Update(it) }
            },
        ),
    )

    suspend fun handleNav(nav: TvNav) {
        val top = overlays.lastOrNull()
        if (nav == TvNav.CONFIRM && top !is Overlay.Search && top !is Overlay.Rename) {
            pressPulse++
            delay(PRESS_DELAY_MS)
        }
        if (nav == TvNav.HOME) {
            overlays.clear()
            val topRow = if (spotlight.isNotEmpty()) -1 else 0
            if (tab != LauncherTab.HOME) {
                tab = LauncherTab.HOME
                barFocus = false
                topActionFocus = -1
                row = topRow
                spotIdx = 0
            } else {
                barFocus = true
                topActionFocus = -1
                row = topRow
                spotIdx = 0
            }
            return
        }
        if (nav == TvNav.BACK) {
            val res = computeBack(
                hasOverlay = top != null,
                barFocus = barFocus,
                tabOrdinal = tab.ordinal,
                hasSpotlight = spotlight.isNotEmpty(),
                currentRow = row,
                currentSpotIdx = spotIdx,
            )
            if (res.closeOverlay) {
                if (top is Overlay.Onboarding) {
                    if (top.step > 0) {
                        overlays[overlays.lastIndex] = top.copy(step = top.step - 1, focus = 0)
                    } else {
                        scope.launch { settingsStore.updateSettings { it.copy(onboardingCompleted = true) } }
                        overlays.removeAt(overlays.lastIndex)
                    }
                } else {
                    overlays.removeAt(overlays.lastIndex)
                }
            } else {
                barFocus = res.barFocus
                if (!res.barFocus) topActionFocus = -1
                tab = LauncherTab.entries[res.tabOrdinal]
                row = res.row
                spotIdx = res.spotIdx
                if (tab == LauncherTab.APPS && !res.barFocus) {
                    filterFocusIdx = filterIdx
                    filterRowFocus = filteredApps.isEmpty()
                }
            }
            return
        }
        if (top != null) {
            handleOverlayNav(top, nav)
        } else if (barFocus) {
            handleTopBarNav(nav)
        } else {
            handleTabNav(nav)
        }
    }

    private fun handleOverlayNav(top: Overlay, nav: TvNav) {
        when (top) {
            is Overlay.AppActions -> {
                val count = buildAppActionLabels(top).size
                when (nav) {
                    TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + count) % count)
                    TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % count)
                    TvNav.CONFIRM -> executeAppAction(top, top.focus)
                    TvNav.LONG_CONFIRM, TvNav.MENU -> overlays.remove(top)
                    else -> {}
                }
            }
            is Overlay.ShelfOrder -> {
                val order = settings.shelfOrder
                when (nav) {
                    TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + order.size) % order.size)
                    TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % order.size)
                    TvNav.LEFT -> {
                        val id = order.getOrNull(top.focus) ?: return
                        scope.launch { settingsStore.moveShelf(id, -1) }
                        overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1).coerceAtLeast(0))
                    }
                    TvNav.RIGHT -> {
                        val id = order.getOrNull(top.focus) ?: return
                        scope.launch { settingsStore.moveShelf(id, +1) }
                        overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1).coerceAtMost(order.lastIndex))
                    }
                    TvNav.CONFIRM -> {
                        val id = order.getOrNull(top.focus) ?: return
                        scope.launch { settingsStore.toggleShelfVisibility(id) }
                    }
                    TvNav.MENU -> overlays.remove(top)
                    else -> {}
                }
            }
            is Overlay.Onboarding -> {
                val count = onboardingActionCount(top.step)
                when (nav) {
                    TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + count) % count)
                    TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % count)
                    TvNav.LEFT -> {
                        val canCycle = (top.step == 2 && top.focus in 0..1) ||
                            (top.step == 3 && top.focus == 0) ||
                            (top.step == 4 && top.focus == 0)
                        if (canCycle) handleOnboardingAction(top, top.focus, delta = -1, fromDirectional = true)
                    }
                    TvNav.RIGHT -> {
                        val canCycle = (top.step == 2 && top.focus in 0..1) ||
                            (top.step == 3 && top.focus == 0) ||
                            (top.step == 4 && top.focus == 0)
                        if (canCycle) handleOnboardingAction(top, top.focus, delta = +1, fromDirectional = true)
                    }
                    TvNav.CONFIRM -> handleOnboardingAction(top, top.focus, delta = +1, fromDirectional = false)
                    else -> {}
                }
            }
            is Overlay.Update -> {
                when (nav) {
                    TvNav.UP, TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = 1 - top.focus)
                    TvNav.CONFIRM -> handleUpdateAction(top, top.focus)
                    else -> {}
                }
            }
            is Overlay.AccessibilityReminder -> {
                when (nav) {
                    TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + 3) % 3)
                    TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % 3)
                    TvNav.CONFIRM -> handleAccessibilityReminderAction(top, top.focus)
                    TvNav.MENU -> overlays.remove(top)
                    else -> {}
                }
            }
            is Overlay.OptionPicker -> {
                val count = top.options.size
                if (count > 0) {
                    when (nav) {
                        TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + count) % count)
                        TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % count)
                        TvNav.CONFIRM -> handleOptionPickerPick(top, top.focus)
                        TvNav.MENU -> overlays.remove(top)
                        else -> {}
                    }
                }
            }
            is Overlay.Power -> {
                when (nav) {
                    TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + powerLabels.size) % powerLabels.size)
                    TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % powerLabels.size)
                    TvNav.CONFIRM -> handlePowerPick(top, top.focus)
                    TvNav.MENU -> overlays.remove(top)
                    else -> {}
                }
            }
            is Overlay.Rename -> {
                val keys = currentRenameKeys()
                when (nav) {
                    TvNav.UP -> kr = (kr - 1).coerceAtLeast(0)
                    TvNav.DOWN -> { kr = (kr + 1).coerceAtMost(keys.lastIndex); kc = kc.coerceAtMost(keys[kr].lastIndex) }
                    TvNav.LEFT -> kc = (kc - 1).coerceAtLeast(0)
                    TvNav.RIGHT -> kc = (kc + 1).coerceAtMost(keys[kr].lastIndex)
                    TvNav.CONFIRM -> handleRenameKeyClick(top, kr, kc.coerceAtMost(keys[kr].lastIndex))
                    TvNav.LONG_CONFIRM -> upperCase = !upperCase
                    else -> {}
                }
            }
            is Overlay.Search -> {
                val keys = currentSearchKeys()
                val res = searchResults
                when (nav) {
                    TvNav.UP -> if (searchInResults) searchResultIdx = (searchResultIdx - 1).coerceAtLeast(0) else kr = (kr - 1).coerceAtLeast(0)
                    TvNav.DOWN -> if (searchInResults) searchResultIdx = (searchResultIdx + 1).coerceAtMost((res.size - 1).coerceAtLeast(0)) else { kr = (kr + 1).coerceAtMost(keys.lastIndex); kc = kc.coerceAtMost(keys[kr].lastIndex) }
                    TvNav.LEFT -> if (searchInResults) searchInResults = false else kc = (kc - 1).coerceAtLeast(0)
                    TvNav.RIGHT -> if (!searchInResults && kc == keys[kr].lastIndex && res.isNotEmpty()) { searchInResults = true; searchResultIdx = 0 } else if (!searchInResults) kc = (kc + 1).coerceAtMost(keys[kr].lastIndex)
                    TvNav.CONFIRM -> if (searchInResults) {
                        res.getOrNull(searchResultIdx)?.let { handleSearchResultClick(top, it) }
                    } else {
                        handleSearchKeyClick(kr, kc.coerceAtMost(keys[kr].lastIndex))
                    }
                    TvNav.LONG_CONFIRM -> if (!searchInResults) searchQuery = searchQuery.dropLast(1)
                    else -> {}
                }
            }
        }
    }

    private fun handleTopBarNav(nav: TvNav) {
        when (nav) {
            TvNav.LEFT -> when {
                topActionFocus == 2 -> topActionFocus = 1
                topActionFocus == 1 -> topActionFocus = 0
                topActionFocus == 0 -> topActionFocus = -1
                else -> tab = LauncherTab.entries[(tab.ordinal + LauncherTab.entries.size - 1) % LauncherTab.entries.size]
            }
            TvNav.RIGHT -> when {
                topActionFocus == 0 -> topActionFocus = 1
                topActionFocus == 1 -> topActionFocus = 2
                topActionFocus == -1 && tab == LauncherTab.entries.last() -> topActionFocus = 0
                topActionFocus == -1 -> tab = LauncherTab.entries[tab.ordinal + 1]
            }
            TvNav.PREV_TAB -> { topActionFocus = -1; tab = LauncherTab.entries[(tab.ordinal + LauncherTab.entries.size - 1) % LauncherTab.entries.size] }
            TvNav.NEXT_TAB -> { topActionFocus = -1; tab = LauncherTab.entries[(tab.ordinal + 1) % LauncherTab.entries.size] }
            TvNav.CONFIRM -> when (topActionFocus) {
                0 -> switchProfile()
                1 -> openSearchOverlay()
                2 -> openPowerOverlay()
                else -> enterCurrentTabFromTopBar()
            }
            TvNav.DOWN -> enterCurrentTabFromTopBar()
            TvNav.MENU -> openPowerOverlay()
            TvNav.SEARCH -> openSearchOverlay()
            else -> {}
        }
    }

    private fun enterCurrentTabFromTopBar() {
        barFocus = false
        topActionFocus = -1
        if (tab == LauncherTab.APPS) {
            filterRowFocus = true
            filterFocusIdx = filterIdx
        }
    }

    private fun handleTabNav(nav: TvNav) {
        when (nav) {
            TvNav.PREV_TAB -> tab = LauncherTab.entries[(tab.ordinal + LauncherTab.entries.size - 1) % LauncherTab.entries.size]
            TvNav.NEXT_TAB -> tab = LauncherTab.entries[(tab.ordinal + 1) % LauncherTab.entries.size]
            TvNav.SEARCH -> openSearchOverlay()
            TvNav.MENU -> openPowerOverlay()
            else -> when (tab) {
                LauncherTab.HOME -> handleHomeNav(nav)
                LauncherTab.APPS -> handleAppsTabNav(nav)
                LauncherTab.WIDGETS -> handleWidgetsNav(nav)
                LauncherTab.SETTINGS -> handleSettingsNav(nav)
            }
        }
    }

    private fun handleHomeNav(nav: TvNav) {
        val topRow = if (spotlight.isEmpty()) 0 else -1
        if (row == -1) {
            when (nav) {
                TvNav.UP -> barFocus = true
                TvNav.DOWN -> if (shelves.isNotEmpty()) row = 0
                TvNav.LEFT -> spotIdx = (spotIdx - 1).coerceAtLeast(0)
                TvNav.RIGHT -> spotIdx = (spotIdx + 1).coerceAtMost((spotlight.size - 1).coerceAtLeast(0))
                TvNav.CONFIRM -> when (val e = spotlight.getOrNull(spotIdx)) {
                    is SpotlightEntry.App -> launchApp(e.item)
                    is SpotlightEntry.Watch -> launchWatch(e.item)
                    null -> {}
                }
                TvNav.LONG_CONFIRM -> (spotlight.getOrNull(spotIdx) as? SpotlightEntry.App)?.let {
                    overlays += Overlay.AppActions(it.item, inFavouritesShelf = false)
                }
                else -> {}
            }
        } else {
            val shelf = shelves.getOrNull(row)
            val count = when (shelf) {
                is HomeShelf.ContinueWatching -> shelf.items.size
                is HomeShelf.Apps -> shelf.apps.size
                is HomeShelf.Widgets -> shelf.kinds.size
                null -> 0
            }
            when (nav) {
                TvNav.UP -> if (row == topRow) barFocus = true else row = (row - 1).coerceAtLeast(topRow)
                TvNav.DOWN -> row = (row + 1).coerceAtMost((shelves.size - 1).coerceAtLeast(0))
                TvNav.LEFT -> cols[row] = ((cols[row] ?: 0) - 1).coerceAtLeast(0)
                TvNav.RIGHT -> cols[row] = ((cols[row] ?: 0) + 1).coerceAtMost((count - 1).coerceAtLeast(0))
                TvNav.CONFIRM -> when (shelf) {
                    is HomeShelf.ContinueWatching -> focusedHomeWatch?.let(::launchWatch)
                    is HomeShelf.Apps -> focusedHomeApp?.let(::launchApp)
                    is HomeShelf.Widgets -> {
                        val kind = shelf.kinds.getOrNull(cols[row] ?: 0)
                        if (kind == WidgetKind.PROFILE) switchProfile()
                        else if (kind == WidgetKind.WEATHER) handleWidgetAction(WidgetAction.RefreshWeather)
                        else tab = LauncherTab.WIDGETS
                    }
                    null -> {}
                }
                TvNav.LONG_CONFIRM -> if (shelf is HomeShelf.Apps) {
                    focusedHomeApp?.let { overlays += Overlay.AppActions(it, inFavouritesShelf = shelf.isFavourites) }
                }
                else -> {}
            }
        }
    }

    private fun handleAppsTabNav(nav: TvNav) {
        val next = stepAppsNav(
            nav = nav,
            filterRowFocus = filterRowFocus,
            filterIdx = filterIdx,
            filterFocusIdx = filterFocusIdx,
            filterCount = filters.size,
            gridIdx = gridIdx,
            gridCols = gridCols,
            appCount = filteredApps.size,
        )
        barFocus = next.barFocus
        if (next.barFocus) topActionFocus = -1
        filterRowFocus = next.filterRowFocus
        val filterChanged = next.filterIdx != filterIdx
        filterIdx = next.filterIdx
        filterFocusIdx = next.filterFocusIdx
        if (filterChanged) {
            filteredApps = computeFilteredApps(apps, filters, filterIdx)
            if (filteredApps.isEmpty()) filterRowFocus = true
        }
        gridIdx = next.gridIdx.coerceIn(0, (filteredApps.size - 1).coerceAtLeast(0))
        if (next.activateApp) {
            filteredApps.getOrNull(gridIdx)?.let(::launchApp)
        } else if (next.openAppActions) {
            filteredApps.getOrNull(gridIdx)?.let {
                overlays += Overlay.AppActions(it, inFavouritesShelf = filters.getOrNull(filterIdx) == AppFilter.FAVOURITES)
            }
        }
    }

    private fun handleWidgetsNav(nav: TvNav) {
        when (nav) {
            TvNav.UP -> if (widgetFocusIdx <= 2) barFocus = true else widgetFocusIdx = when (widgetFocusIdx) {
                in 3..5 -> widgetFocusIdx - 3
                in 6..9 -> (widgetFocusIdx - 3).coerceIn(3, 5)
                else -> 6
            }
            TvNav.DOWN -> widgetFocusIdx = when (widgetFocusIdx) {
                in 0..2 -> widgetFocusIdx + 3
                in 3..5 -> (widgetFocusIdx + 3).coerceIn(6, 9)
                else -> maxWidgetIdx
            }
            TvNav.LEFT -> widgetFocusIdx = (widgetFocusIdx - 1).coerceAtLeast(0)
            TvNav.RIGHT -> widgetFocusIdx = (widgetFocusIdx + 1).coerceAtMost(maxWidgetIdx)
            TvNav.CONFIRM -> when (widgetFocusIdx) {
                0, 3, 4 -> handleWidgetAction(WidgetAction.RefreshSystem)
                1 -> handleWidgetAction(WidgetAction.RefreshWeather)
                2 -> handleWidgetAction(WidgetAction.OpenNetwork)
                5 -> handleWidgetAction(WidgetAction.SwitchProfile)
                6 -> handleWidgetAction(WidgetAction.OpenSettings)
                7 -> handleWidgetAction(WidgetAction.OpenDisplay)
                8 -> handleWidgetAction(WidgetAction.SetDefaultHome)
                9 -> handleWidgetAction(WidgetAction.AddAppWidget)
                else -> appMeta.pinnedWidgets.getOrNull(widgetFocusIdx - 10)?.let {
                    handleWidgetAction(WidgetAction.RemoveAppWidget(it.appWidgetId))
                }
            }
            else -> {}
        }
    }

    private fun handleSettingsNav(nav: TvNav) {
        val entries = buildSettingEntries(
            currentSettings = settings,
            isAccessibilityActive = accessibilityActive,
            platform = activePlatform,
            isCheckingUpdate = updateCoordinator.checkingUpdate,
            availableUpdate = updateCoordinator.availableUpdate,
        )
        when (nav) {
            TvNav.UP -> if (settingFocusIdx <= 0) barFocus = true else settingFocusIdx = (settingFocusIdx - 1).coerceAtLeast(0)
            TvNav.DOWN -> settingFocusIdx = (settingFocusIdx + 1).coerceAtMost(entries.lastIndex)
            TvNav.LEFT -> entries.getOrNull(settingFocusIdx)?.let { it.onStep?.invoke(-1) ?: it.onActivate() }
            TvNav.RIGHT -> entries.getOrNull(settingFocusIdx)?.let { it.onStep?.invoke(+1) ?: it.onActivate() }
            TvNav.CONFIRM -> entries.getOrNull(settingFocusIdx)?.onActivate?.invoke()
            else -> {}
        }
    }

    private fun defaultFilters(hasHidden: Boolean): List<AppFilter> = buildList {
        add(AppFilter.ALL)
        add(AppFilter.FAVOURITES)
        add(AppFilter.VIDEO)
        add(AppFilter.GAMES)
        add(AppFilter.MUSIC)
        add(AppFilter.OTHER)
        if (hasHidden) add(AppFilter.HIDDEN)
    }

    private fun computeFilteredApps(
        allApps: List<AppItem>,
        activeFilters: List<AppFilter>,
        idx: Int,
    ): List<AppItem> = when (activeFilters.getOrElse(idx) { AppFilter.ALL }) {
        AppFilter.ALL -> allApps.filter { !it.isHidden }
        AppFilter.FAVOURITES -> allApps.filter { !it.isHidden && it.isFavourite }.sortedBy { it.favouriteOrder }
        AppFilter.VIDEO -> allApps.filter { !it.isHidden && it.category == "Video" }
        AppFilter.GAMES -> allApps.filter { !it.isHidden && it.isGame }
        AppFilter.MUSIC -> allApps.filter { !it.isHidden && it.category == "Music" }
        AppFilter.OTHER -> allApps.filter { !it.isHidden && !it.isGame && it.category != "Video" && it.category != "Music" }
        AppFilter.HIDDEN -> allApps.filter { it.isHidden }
    }
}

@Composable
internal fun rememberLauncherCoordinator(
    appRepo: AppRepository,
    watchNextRepo: WatchNextRepository,
    settingsStore: SettingsStore,
    weatherRepo: WeatherRepository,
    inputBus: TvInputBus,
    apps: List<AppItem>,
    watchNext: List<WatchNextItem>,
    settings: LauncherSettings,
    settingsLoaded: Boolean,
    appMeta: UserAppMeta,
    onRescanApps: () -> Unit,
    onRefreshSystem: () -> Unit,
    onAddAppWidget: () -> Unit,
    onRemoveAppWidget: (Int) -> Unit,
): LauncherCoordinator {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val updateCoordinator = rememberUpdateCoordinator(context)
    val coordinator = remember(context, scope, appRepo, watchNextRepo, settingsStore, weatherRepo, updateCoordinator) {
        LauncherCoordinator(
            context = context,
            scope = scope,
            appRepo = appRepo,
            watchNextRepo = watchNextRepo,
            settingsStore = settingsStore,
            weatherRepo = weatherRepo,
            updateCoordinator = updateCoordinator,
        )
    }

    coordinator.syncInputs(
        apps = apps,
        watchNext = watchNext,
        settings = settings,
        appMeta = appMeta,
        onRescanApps = onRescanApps,
        onRefreshSystem = onRefreshSystem,
        onAddAppWidget = onAddAppWidget,
        onRemoveAppWidget = onRemoveAppWidget,
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        coordinator.refreshAccessibilityStatus()
    }

    LaunchedEffect(settings.weatherCity) {
        coordinator.refreshWeather(settings.weatherCity)
    }

    LaunchedEffect(settingsLoaded) {
        coordinator.maybeShowLaunchPrompts(settingsLoaded)
    }

    LaunchedEffect(updateCoordinator) {
        updateCoordinator.checkOnLaunch(coordinator::onAutoUpdateFound)
    }

    LaunchedEffect(inputBus, coordinator) {
        inputBus.events.collect { nav ->
            coordinator.handleNav(nav)
        }
    }

    return coordinator
}
