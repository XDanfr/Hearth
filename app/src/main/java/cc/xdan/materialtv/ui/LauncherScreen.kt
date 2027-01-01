package cc.xdan.materialtv.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.HomeShelf
import cc.xdan.materialtv.data.ReleaseInfo
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.ShelfBuilder
import cc.xdan.materialtv.data.SpotlightEntry
import cc.xdan.materialtv.data.TvPlatformHelper
import cc.xdan.materialtv.data.UpdateRepository
import cc.xdan.materialtv.data.UserAppMeta
import cc.xdan.materialtv.data.WatchNextRepository
import cc.xdan.materialtv.data.WeatherRepository
import cc.xdan.materialtv.input.TvInputBus
import cc.xdan.materialtv.input.TvNav
import cc.xdan.materialtv.model.AccentPresets
import cc.xdan.materialtv.model.AppCategoryOptions
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.AppSortOrder
import cc.xdan.materialtv.model.BackdropIntensity
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.SpotlightMode
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.ThemeMode
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WatchNextStatus
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.apps.AppFilter
import cc.xdan.materialtv.ui.apps.AppsTab
import cc.xdan.materialtv.ui.components.AppActionId
import cc.xdan.materialtv.ui.components.AppActionItem
import cc.xdan.materialtv.ui.components.ExpressiveFeedbackPill
import cc.xdan.materialtv.ui.components.FeedbackMessage
import cc.xdan.materialtv.ui.components.FeedbackMessages
import cc.xdan.materialtv.ui.components.LauncherBackdrop
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.PRESS_DELAY_MS
import cc.xdan.materialtv.ui.components.PickerOption
import cc.xdan.materialtv.ui.components.SearchHit
import cc.xdan.materialtv.ui.components.TopBar
import cc.xdan.materialtv.ui.components.buildAppActions
import cc.xdan.materialtv.ui.components.onboardingActionCount
import cc.xdan.materialtv.ui.home.HomeTab
import cc.xdan.materialtv.ui.settings.PalettePreviewSession
import cc.xdan.materialtv.ui.settings.PaletteSelection
import cc.xdan.materialtv.ui.settings.PaletteSwatchOptions
import cc.xdan.materialtv.ui.settings.SettingsTab
import cc.xdan.materialtv.ui.settings.buildSettingEntries
import cc.xdan.materialtv.ui.theme.ArtworkSeedEffect
import cc.xdan.materialtv.ui.theme.HearthMotion
import cc.xdan.materialtv.ui.theme.LocalReduceMotion
import cc.xdan.materialtv.ui.theme.ProvideSeasonalSnow
import cc.xdan.materialtv.ui.theme.SeasonalSnowOverlay
import cc.xdan.materialtv.ui.theme.seasonalSnowPalette
import cc.xdan.materialtv.ui.widgets.WidgetAction
import cc.xdan.materialtv.ui.widgets.WidgetDashboardNav
import cc.xdan.materialtv.ui.widgets.WidgetMetricsFormatter
import cc.xdan.materialtv.ui.widgets.WidgetMoveResult
import cc.xdan.materialtv.ui.widgets.WidgetsTab
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Pure Back-press decision helper (never exits the launcher).
 * - If an overlay is open: closes it.
 * - Else if content is focused: focuses the top bar.
 * - Else if on top bar of any tab: goes to Home and focuses Spotlight (or shelf 0).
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LauncherScreen(
    appRepo: AppRepository,
    watchNextRepo: WatchNextRepository,
    settingsStore: SettingsStore,
    weatherRepo: WeatherRepository,
    inputBus: TvInputBus,
    apps: List<AppItem>,
    watchNext: List<WatchNextItem>,
    watchNextStatus: WatchNextStatus,
    settings: LauncherSettings,
    settingsLoaded: Boolean,
    appMeta: UserAppMeta,
    systemSnapshot: SystemSnapshot,
    appWidgetHost: AppWidgetHost?,
    appWidgetManager: AppWidgetManager?,
    onRescanApps: () -> Unit,
    onRefreshSystem: () -> Unit,
    onAddAppWidget: () -> Unit,
    onRemoveAppWidget: (Int) -> Unit,
    onPalettePreviewChange: (PaletteSelection?) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var weather by remember { mutableStateOf(WeatherState(city = settings.weatherCity)) }
    LaunchedEffect(settings.weatherCity) {
        weather = weather.copy(city = settings.weatherCity, isLoading = true)
        weather = weatherRepo.fetch(settings.weatherCity)
    }

    val detectedPlatform = remember { TvPlatformHelper.detectPlatform(context) }
    val activePlatform = settings.tvPlatform ?: detectedPlatform
    var accessibilityActive by remember { mutableStateOf(TvPlatformHelper.isAccessibilityOverrideActive(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        accessibilityActive = TvPlatformHelper.isAccessibilityOverrideActive(context)
    }

    val shelves = remember(apps, watchNext, settings) { ShelfBuilder.buildShelves(apps, watchNext, settings) }
    val spotlight = remember(apps, watchNext, settings) { ShelfBuilder.buildSpotlight(apps, watchNext, settings) }

    var tab by remember { mutableStateOf(LauncherTab.HOME) }
    var barFocus by remember { mutableStateOf(false) }
    var topActionFocus by remember { mutableIntStateOf(-1) } // -1 = tabs, 0 = profile, 1 = search, 2 = power
    if (!barFocus) topActionFocus = -1

    // Home focus
    var row by remember { mutableIntStateOf(-1) }
    var spotIdx by remember { mutableIntStateOf(0) }
    val cols = remember { mutableStateMapOf<Int, Int>() }
    if (row == -1 && spotlight.isEmpty() && apps.isNotEmpty()) row = 0
    if (row >= shelves.size) row = if (shelves.isEmpty()) -1 else shelves.lastIndex
    if (spotIdx > spotlight.lastIndex && spotlight.isNotEmpty()) spotIdx = spotlight.lastIndex

    // Apps focus (grid + D-pad navigable toolbar: 0..filters.lastIndex, sort, search)
    val hasHidden = remember(apps) { apps.any { it.isHidden } }
    val filters = remember(hasHidden) {
        buildList {
            add(AppFilter.ALL)
            add(AppFilter.FAVOURITES)
            add(AppFilter.VIDEO)
            add(AppFilter.GAMES)
            add(AppFilter.MUSIC)
            add(AppFilter.OTHER)
            if (hasHidden) add(AppFilter.HIDDEN)
        }
    }
    var filterIdx by remember { mutableIntStateOf(0) }
    if (filterIdx > filters.lastIndex) filterIdx = 0
    var appsToolbarFocus by remember { mutableStateOf(false) }
    var appsToolbarIdx by remember { mutableIntStateOf(0) }
    val appsToolbarMaxIdx = filters.size + 1 // +0 = Sort pill, +1 = Search pill
    if (appsToolbarIdx > appsToolbarMaxIdx) appsToolbarIdx = appsToolbarMaxIdx

    var gridIdx by remember { mutableIntStateOf(0) }
    var gridCols by remember { mutableIntStateOf(5) }
    val filteredApps = remember(apps, filters, filterIdx, settings.appsSortOrder) {
        val base = when (filters.getOrElse(filterIdx) { AppFilter.ALL }) {
            AppFilter.ALL -> apps.filter { !it.isHidden }
            AppFilter.FAVOURITES -> apps.filter { !it.isHidden && it.isFavourite }
            AppFilter.VIDEO -> apps.filter { !it.isHidden && it.category == "Video" }
            AppFilter.GAMES -> apps.filter { !it.isHidden && it.isGame }
            AppFilter.MUSIC -> apps.filter { !it.isHidden && it.category == "Music" }
            AppFilter.OTHER -> apps.filter { !it.isHidden && !it.isGame && it.category != "Video" && it.category != "Music" }
            AppFilter.HIDDEN -> apps.filter { it.isHidden }
        }
        if (filters.getOrElse(filterIdx) { AppFilter.ALL } == AppFilter.FAVOURITES && settings.appsSortOrder == AppSortOrder.ALPHA) {
            base.sortedWith(compareBy({ it.favouriteOrder }, { it.displayLabel.lowercase() }))
        } else {
            ShelfBuilder.sortApps(base, settings.appsSortOrder)
        }
    }
    if (gridIdx > filteredApps.lastIndex) gridIdx = filteredApps.lastIndex.coerceAtLeast(0)
    if (filteredApps.isEmpty() && tab == LauncherTab.APPS && !barFocus) appsToolbarFocus = true

    // Widgets & Settings focus
    var widgetFocusIdx by remember { mutableIntStateOf(WidgetDashboardNav.INITIAL_FOCUS) }
    val pinnedWidgetCount = appMeta.pinnedWidgets.size
    val maxWidgetIdx = WidgetDashboardNav.maxIndex(pinnedWidgetCount)
    if (widgetFocusIdx > maxWidgetIdx) widgetFocusIdx = maxWidgetIdx
    var settingFocusIdx by remember { mutableIntStateOf(0) }

    // Overlays & Expressive Feedback Pill
    val settingsNow by rememberUpdatedState(settings)
    val overlays = remember { mutableStateListOf<Overlay>() }
    var feedbackMessage by remember { mutableStateOf<FeedbackMessage?>(null) }
    fun showFeedback(message: FeedbackMessage) {
        feedbackMessage = message
    }

    fun openPalettePicker() {
        val curSettings = settingsNow
        val current = PaletteSelection(
            seedColorArgb = curSettings.seedColorArgb,
            colorFromFocused = curSettings.colorFromFocused,
        )
        val session = PalettePreviewSession.start(current)
        onPalettePreviewChange(session.activeSelection)
        overlays += Overlay.PalettePicker(session)
    }

    fun updatePalettePickerFocus(overlay: Overlay.PalettePicker, idx: Int) {
        val pos = overlays.lastIndexOf(overlay)
        if (pos < 0) return
        val next = overlay.session.focusIndex(idx)
        overlays[pos] = Overlay.PalettePicker(next)
        onPalettePreviewChange(next.activeSelection)
    }

    fun commitPalettePicker(overlay: Overlay.PalettePicker, idx: Int = overlay.session.focusedIndex) {
        val finalSession = overlay.session.focusIndex(idx)
        val committed = finalSession.commit()
        val label = PaletteSwatchOptions.choiceLabel(committed)
        overlays.remove(overlay)
        scope.launch {
            settingsStore.updateSettings {
                it.copy(
                    seedColorArgb = committed.seedColorArgb,
                    colorFromFocused = committed.colorFromFocused,
                )
            }
            onPalettePreviewChange(null)
        }
        showFeedback(FeedbackMessages.paletteChanged(label, isDynamic = committed.colorFromFocused))
    }

    fun dismissOverlay(overlay: Overlay) {
        if (overlay is Overlay.PalettePicker) {
            onPalettePreviewChange(null)
        }
        overlays.remove(overlay)
    }

    // First-run onboarding / post-update Accessibility reminder
    var onboardingPrompted by remember { mutableStateOf(false) }
    var accessibilityReminderPrompted by remember { mutableStateOf(false) }
    LaunchedEffect(settingsLoaded) {
        if (!settingsLoaded) return@LaunchedEffect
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

    // Keyboard & Search state
    var renameText by remember { mutableStateOf("") }
    var kr by remember { mutableIntStateOf(0) }
    var kc by remember { mutableIntStateOf(0) }
    var upperCase by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var searchInResults by remember { mutableStateOf(false) }
    var searchResultIdx by remember { mutableIntStateOf(0) }

    val searchResults = remember(searchQuery, apps, watchNext) {
        val q = searchQuery.trim().lowercase()
        val appHits = apps.filter {
            !it.isHidden && (q.isEmpty() || it.displayLabel.lowercase().contains(q) || it.displayCategory.lowercase().contains(q))
        }.take(10).map { SearchHit.App(it) }
        val watchHits = if (q.isEmpty()) emptyList() else watchNext.filter {
            it.title.lowercase().contains(q) || (it.episodeTitle?.lowercase()?.contains(q) == true)
        }.map { SearchHit.Watch(it) }
        watchHits + appHits
    }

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

    fun openSearchOverlay() {
        searchQuery = ""
        searchInResults = false
        kr = 0
        kc = 0
        overlays += Overlay.Search
    }

    fun openRenameOverlay(target: RenameTarget, initial: String) {
        renameText = initial
        kr = 0
        kc = 0
        overlays += Overlay.Rename(target, initial)
    }

    fun cycleAppsSort() {
        val list = AppSortOrder.entries
        val next = list[(settingsNow.appsSortOrder.ordinal + 1) % list.size]
        scope.launch { settingsStore.updateSettings { it.copy(appsSortOrder = next) } }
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
        val curSettings = settingsNow
        when (action) {
            WidgetAction.ToggleHomeWidgetsShelf -> {
                val next = !curSettings.showHomeWidgets
                scope.launch { settingsStore.updateSettings { it.copy(showHomeWidgets = next) } }
                showFeedback(FeedbackMessages.homeWidgetsShelfToggled(next))
            }
            WidgetAction.ToggleClockFormat -> {
                val next = !curSettings.clock24Hour
                scope.launch { settingsStore.updateSettings { it.copy(clock24Hour = next) } }
                showFeedback(
                    FeedbackMessage(
                        id = System.nanoTime(),
                        title = if (next) "24-hour clock" else "12-hour clock",
                        detail = "Time",
                    ),
                )
            }
            WidgetAction.RefreshAll -> {
                onRefreshSystem()
                val city = curSettings.weatherCity
                scope.launch {
                    weather = weather.copy(isLoading = true)
                    weather = weatherRepo.fetch(city, force = true)
                }
                showFeedback(FeedbackMessages.refreshed("Weather & system"))
            }
            is WidgetAction.TogglePinWidget -> {
                val nowPinned = action.kind !in curSettings.pinnedHomeWidgets
                scope.launch { settingsStore.togglePinnedHomeWidget(action.kind) }
                showFeedback(
                    FeedbackMessages.widgetPinToggled(
                        widgetTitle = WidgetMetricsFormatter.displayTitle(action.kind),
                        nowPinned = nowPinned,
                    ),
                )
            }
            WidgetAction.RefreshWeather -> {
                val city = curSettings.weatherCity
                scope.launch {
                    weather = weather.copy(isLoading = true)
                    weather = weatherRepo.fetch(city, force = true)
                }
                showFeedback(FeedbackMessages.refreshed(city))
            }
            WidgetAction.RefreshSystem -> {
                onRefreshSystem()
                showFeedback(FeedbackMessages.refreshed("System stats"))
            }
            WidgetAction.OpenNetwork -> openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
            WidgetAction.OpenSettings -> openSystemIntent(Settings.ACTION_SETTINGS)
            WidgetAction.OpenDisplay -> openSystemIntent(Settings.ACTION_DISPLAY_SETTINGS)
            WidgetAction.SetDefaultHome -> TvPlatformHelper.openHomeSettings(context)
            WidgetAction.SwitchProfile -> switchProfile()
            WidgetAction.AddAppWidget -> onAddAppWidget()
            is WidgetAction.RemoveAppWidget -> {
                onRemoveAppWidget(action.id)
                showFeedback(
                    FeedbackMessages.widgetPinToggled(
                        widgetTitle = "Android widget",
                        nowPinned = false,
                    ),
                )
            }
        }
    }

    fun handlePowerAction(idx: Int) {
        when (idx) {
            0 -> switchProfile()
            1 -> openSystemIntent(Settings.ACTION_SETTINGS)
            2 -> openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
            3 -> openSystemIntent(Settings.ACTION_DISPLAY_SETTINGS)
            4 -> TvPlatformHelper.openHomeSettings(context)
            5 -> onRescanApps()
        }
    }

    // Auto-update state
    val currentVersion = remember { UpdateRepository.currentVersionName(context) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var availableUpdate by remember { mutableStateOf<ReleaseInfo?>(null) }
    var downloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableStateOf(0f) }

    LaunchedEffect(Unit) {
        val found = UpdateRepository.checkLatest(currentVersion)
        if (found != null) {
            availableUpdate = found
            if (overlays.none { it is Overlay.Update || it is Overlay.Onboarding }) {
                overlays += Overlay.Update(found)
            }
        }
    }

    fun triggerManualUpdateCheck() {
        if (checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            val found = UpdateRepository.checkLatest(currentVersion)
            checkingUpdate = false
            availableUpdate = found
            if (found != null) {
                overlays += Overlay.Update(found)
            } else {
                Toast.makeText(context, "Up to date (v$currentVersion)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun startUpdateDownload(o: Overlay.Update) {
        if (downloadingUpdate) return
        downloadingUpdate = true
        downloadProgress = 0f
        scope.launch {
            val file = UpdateRepository.downloadApk(context, o.release.apkUrl) { downloadProgress = it }
            downloadingUpdate = false
            if (file != null) {
                overlays.remove(o)
                val launched = UpdateRepository.installApk(context, file)
                if (!launched) {
                    Toast.makeText(context, "Allow install permission, then try again", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(context, "Download failed", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val settingEntries = remember(settings, accessibilityActive, activePlatform, checkingUpdate, availableUpdate) {
        buildSettingEntries(
            context = context,
            scope = scope,
            settingsStore = settingsStore,
            settings = settings,
            accessibilityActive = accessibilityActive,
            activePlatform = activePlatform,
            currentVersion = currentVersion,
            checkingUpdate = checkingUpdate,
            availableUpdate = availableUpdate,
            onPushOverlay = { overlays += it },
            onOpenPalettePicker = ::openPalettePicker,
            onShowFeedback = ::showFeedback,
            onOpenRename = ::openRenameOverlay,
            onSwitchProfile = ::switchProfile,
            onRescanApps = onRescanApps,
            onCheckUpdates = ::triggerManualUpdateCheck,
        )
    }

    fun executeAppAction(o: Overlay.AppActions, action: AppActionItem) {
        val pkg = o.app.packageName
        val label = o.app.displayLabel
        when (action.id) {
            AppActionId.TOGGLE_FAVOURITE -> {
                val nowFavourite = !o.app.isFavourite
                scope.launch { settingsStore.toggleFavourite(pkg) }
                overlays.remove(o)
                showFeedback(FeedbackMessages.favouriteToggled(label, nowFavourite))
            }
            AppActionId.TOGGLE_SPOTLIGHT -> {
                val nowPinned = !o.app.isSpotlightPinned
                scope.launch { settingsStore.toggleSpotlightPin(pkg) }
                overlays.remove(o)
                showFeedback(FeedbackMessages.spotlightToggled(label, nowPinned))
            }
            AppActionId.MOVE_LEFT -> {
                scope.launch { settingsStore.moveFavourite(pkg, -1) }
                overlays.remove(o)
                showFeedback(FeedbackMessages.appMoved(label, movedLeft = true))
            }
            AppActionId.MOVE_RIGHT -> {
                scope.launch { settingsStore.moveFavourite(pkg, +1) }
                overlays.remove(o)
                showFeedback(FeedbackMessages.appMoved(label, movedLeft = false))
            }
            AppActionId.CHANGE_CATEGORY -> {
                overlays.remove(o)
                val currentKey = o.app.customCategory ?: AppCategoryOptions.AUTO
                val currentIdx = AppCategoryOptions.all.indexOfFirst { it.first == currentKey }.coerceAtLeast(0)
                overlays += Overlay.OptionPicker(
                    title = "Category · $label",
                    options = AppCategoryOptions.all.map { (key, optLabel) ->
                        PickerOption(label = optLabel, selected = key == currentKey)
                    },
                    focus = currentIdx,
                    onSelect = { idx ->
                        val pickedKey = AppCategoryOptions.all.getOrNull(idx)?.first ?: return@OptionPicker
                        scope.launch { settingsStore.setCustomCategory(pkg, pickedKey) }
                        val catDisplay = if (pickedKey == AppCategoryOptions.AUTO) "Auto" else AppCategoryOptions.displayName(pickedKey)
                        showFeedback(FeedbackMessages.categoryChanged(label, catDisplay))
                    },
                )
            }
            AppActionId.RENAME -> {
                overlays.remove(o)
                openRenameOverlay(RenameTarget.App(pkg), label)
            }
            AppActionId.TOGGLE_HIDDEN -> {
                val nowHidden = !o.app.isHidden
                scope.launch { settingsStore.toggleHidden(pkg) }
                overlays.remove(o)
                showFeedback(FeedbackMessages.hiddenToggled(label, nowHidden))
            }
            AppActionId.APP_INFO -> {
                overlays.remove(o)
                appRepo.openAppInfo(pkg)
            }
            AppActionId.UNINSTALL -> {
                overlays.remove(o)
                appRepo.uninstallApp(pkg)
            }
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

    fun cycleOnboardingTheme(delta: Int) {
        val cur = settingsNow
        val count = AccentPresets.size + 1
        val currentIdx = if (cur.colorFromFocused) AccentPresets.size
        else AccentPresets.indexOfFirst { it.second == cur.seedColorArgb }.coerceAtLeast(0)
        val nextIdx = (currentIdx + delta + count) % count
        scope.launch {
            if (nextIdx == AccentPresets.size) {
                settingsStore.updateSettings { it.copy(colorFromFocused = true) }
            } else {
                val seed = AccentPresets[nextIdx].second
                settingsStore.updateSettings { it.copy(colorFromFocused = false, seedColorArgb = seed) }
            }
        }
        val (label, isDynamic) = if (nextIdx == AccentPresets.size) {
            "Dynamic Colour" to true
        } else {
            AccentPresets[nextIdx].first to false
        }
        showFeedback(FeedbackMessages.paletteChanged(label, isDynamic))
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
                0 -> openRenameOverlay(RenameTarget.UserName, settings.userName)
                1 -> goStep(2, 0)
                2 -> goStep(0, 0)
            }
            2 -> when (idx) {
                0 -> if (fromDirectional) {
                    cycleOnboardingTheme(delta)
                } else {
                    openPalettePicker()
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
                2 -> openRenameOverlay(RenameTarget.WeatherCity, settings.weatherCity)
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

    val focusedHomeApp: AppItem? = when (tab) {
        LauncherTab.HOME -> when {
            row == -1 -> (spotlight.getOrNull(spotIdx) as? SpotlightEntry.App)?.item
            else -> (shelves.getOrNull(row) as? HomeShelf.Apps)?.let { s ->
                s.apps.getOrNull((cols[row] ?: 0).coerceIn(0, (s.apps.size - 1).coerceAtLeast(0)))
            }
        }
        LauncherTab.APPS -> if (!appsToolbarFocus) filteredApps.getOrNull(gridIdx) else null
        else -> null
    }
    val focusedHomeWatch: WatchNextItem? = if (tab == LauncherTab.HOME) {
        when {
            row == -1 -> (spotlight.getOrNull(spotIdx) as? SpotlightEntry.Watch)?.item
            else -> (shelves.getOrNull(row) as? HomeShelf.ContinueWatching)?.let { s ->
                s.items.getOrNull((cols[row] ?: 0).coerceIn(0, (s.items.size - 1).coerceAtLeast(0)))
            }
        }
    } else null

    ArtworkSeedEffect(focusedHomeWatch?.dominantColor ?: focusedHomeApp?.dominantColor)

    val shelvesNow by rememberUpdatedState(shelves)
    val spotlightNow by rememberUpdatedState(spotlight)
    val filteredAppsNow by rememberUpdatedState(filteredApps)
    val filtersNow by rememberUpdatedState(filters)
    val settingEntriesNow by rememberUpdatedState(settingEntries)
    val searchResultsNow by rememberUpdatedState(searchResults)
    val focusedAppNow by rememberUpdatedState(focusedHomeApp)
    val focusedWatchNow by rememberUpdatedState(focusedHomeWatch)
    val pinnedWidgetCountNow by rememberUpdatedState(pinnedWidgetCount)
    val pinnedWidgetsNow by rememberUpdatedState(appMeta.pinnedWidgets)

    var pressPulse by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        inputBus.events.collect { nav ->
            val top = overlays.lastOrNull()
            if (nav == TvNav.CONFIRM && top !is Overlay.Search && top !is Overlay.Rename) {
                pressPulse++
                delay(PRESS_DELAY_MS)
            }
            if (nav == TvNav.HOME) {
                onPalettePreviewChange(null)
                overlays.clear()
                val topRow = if (spotlightNow.isNotEmpty()) -1 else 0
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
                return@collect
            }
            if (nav == TvNav.BACK) {
                val res = computeBack(
                    hasOverlay = top != null,
                    barFocus = barFocus,
                    tabOrdinal = tab.ordinal,
                    hasSpotlight = spotlightNow.isNotEmpty(),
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
                    } else if (top is Overlay.PalettePicker) {
                        onPalettePreviewChange(null)
                        overlays.removeAt(overlays.lastIndex)
                    } else {
                        overlays.removeAt(overlays.lastIndex)
                    }
                } else {
                    barFocus = res.barFocus
                    if (!res.barFocus) topActionFocus = -1
                    tab = LauncherTab.entries[res.tabOrdinal]
                    row = res.row
                    spotIdx = res.spotIdx
                }
                return@collect
            }

            when (top) {
                is Overlay.AppActions -> {
                    val actions = buildAppActions(top.app, top.inFavouritesShelf)
                    val count = actions.size
                    when (nav) {
                        TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + count) % count)
                        TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % count)
                        TvNav.CONFIRM -> actions.getOrNull(top.focus)?.let { executeAppAction(top, it) }
                        TvNav.LONG_CONFIRM, TvNav.MENU -> overlays.remove(top)
                        else -> {}
                    }
                }
                is Overlay.ShelfOrder -> {
                    val order = settingsNow.shelfOrder
                    when (nav) {
                        TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + order.size) % order.size)
                        TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % order.size)
                        TvNav.LEFT -> {
                            val id = order.getOrNull(top.focus) ?: return@collect
                            scope.launch { settingsStore.moveShelf(id, -1) }
                            overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1).coerceAtLeast(0))
                        }
                        TvNav.RIGHT -> {
                            val id = order.getOrNull(top.focus) ?: return@collect
                            scope.launch { settingsStore.moveShelf(id, +1) }
                            overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1).coerceAtMost(order.lastIndex))
                        }
                        TvNav.CONFIRM -> {
                            val id = order.getOrNull(top.focus) ?: return@collect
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
                        TvNav.CONFIRM -> if (top.focus == 0) startUpdateDownload(top) else overlays.remove(top)
                        else -> {}
                    }
                }
                is Overlay.AccessibilityReminder -> {
                    when (nav) {
                        TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + 3) % 3)
                        TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % 3)
                        TvNav.CONFIRM -> when (top.focus) {
                            0 -> TvPlatformHelper.openSelfAppInfo(context)
                            1 -> {
                                scope.launch { settingsStore.updateSettings { it.copy(overrideHomeEnabled = true) } }
                                TvPlatformHelper.openAccessibilitySettings(context)
                            }
                            else -> overlays.remove(top)
                        }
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
                            TvNav.CONFIRM -> {
                                top.onSelect(top.focus)
                                overlays.remove(top)
                            }
                            TvNav.MENU -> overlays.remove(top)
                            else -> {}
                        }
                    }
                }
                is Overlay.PalettePicker -> {
                    when (nav) {
                        TvNav.UP -> {
                            val next = top.session.moveGrid(deltaRow = -1, deltaCol = 0)
                            overlays[overlays.lastIndex] = Overlay.PalettePicker(next)
                            onPalettePreviewChange(next.activeSelection)
                        }
                        TvNav.DOWN -> {
                            val next = top.session.moveGrid(deltaRow = +1, deltaCol = 0)
                            overlays[overlays.lastIndex] = Overlay.PalettePicker(next)
                            onPalettePreviewChange(next.activeSelection)
                        }
                        TvNav.LEFT -> {
                            val next = top.session.moveGrid(deltaRow = 0, deltaCol = -1)
                            overlays[overlays.lastIndex] = Overlay.PalettePicker(next)
                            onPalettePreviewChange(next.activeSelection)
                        }
                        TvNav.RIGHT -> {
                            val next = top.session.moveGrid(deltaRow = 0, deltaCol = +1)
                            overlays[overlays.lastIndex] = Overlay.PalettePicker(next)
                            onPalettePreviewChange(next.activeSelection)
                        }
                        TvNav.CONFIRM -> commitPalettePicker(top)
                        TvNav.MENU -> dismissOverlay(top)
                        else -> {}
                    }
                }
                is Overlay.Power -> {
                    when (nav) {
                        TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + powerLabels.size) % powerLabels.size)
                        TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % powerLabels.size)
                        TvNav.CONFIRM -> {
                            overlays.remove(top)
                            handlePowerAction(top.focus)
                        }
                        TvNav.MENU -> overlays.remove(top)
                        else -> {}
                    }
                }
                is Overlay.Rename -> {
                    val keys = if (upperCase) keyboardRowsLower.map { r -> r.map { if (it.length == 1) it.uppercase() else it } } else keyboardRowsLower
                    when (nav) {
                        TvNav.UP -> kr = (kr - 1).coerceAtLeast(0)
                        TvNav.DOWN -> { kr = (kr + 1).coerceAtMost(keys.lastIndex); kc = kc.coerceAtMost(keys[kr].lastIndex) }
                        TvNav.LEFT -> kc = (kc - 1).coerceAtLeast(0)
                        TvNav.RIGHT -> kc = (kc + 1).coerceAtMost(keys[kr].lastIndex)
                        TvNav.CONFIRM -> when (val k = keys[kr][kc.coerceAtMost(keys[kr].lastIndex)]) {
                            "⌫" -> renameText = renameText.dropLast(1)
                            "SAVE" -> { commitRename(top.target, renameText); overlays.remove(top) }
                            else -> renameText += k
                        }
                        TvNav.LONG_CONFIRM -> upperCase = !upperCase
                        else -> {}
                    }
                }
                is Overlay.Search -> {
                    val keys = keyboardRowsLower.map { r -> r.map { if (it == "SAVE") "DONE" else it } }
                    val res = searchResultsNow
                    when (nav) {
                        TvNav.UP -> if (searchInResults) searchResultIdx = (searchResultIdx - 1).coerceAtLeast(0) else kr = (kr - 1).coerceAtLeast(0)
                        TvNav.DOWN -> if (searchInResults) searchResultIdx = (searchResultIdx + 1).coerceAtMost((res.size - 1).coerceAtLeast(0)) else { kr = (kr + 1).coerceAtMost(keys.lastIndex); kc = kc.coerceAtMost(keys[kr].lastIndex) }
                        TvNav.LEFT -> if (searchInResults) searchInResults = false else kc = (kc - 1).coerceAtLeast(0)
                        TvNav.RIGHT -> if (!searchInResults && kc == keys[kr].lastIndex && res.isNotEmpty()) { searchInResults = true; searchResultIdx = 0 } else if (!searchInResults) kc = (kc + 1).coerceAtMost(keys[kr].lastIndex)
                        TvNav.CONFIRM -> if (searchInResults) {
                            res.getOrNull(searchResultIdx)?.let { hit ->
                                overlays.remove(top)
                                when (hit) {
                                    is SearchHit.App -> launchApp(hit.item)
                                    is SearchHit.Watch -> launchWatch(hit.item)
                                }
                            }
                        } else when (val k = keys[kr][kc.coerceAtMost(keys[kr].lastIndex)]) {
                            "⌫" -> searchQuery = searchQuery.dropLast(1)
                            "DONE" -> if (res.isNotEmpty()) { searchInResults = true; searchResultIdx = 0 }
                            else -> searchQuery += k
                        }
                        TvNav.LONG_CONFIRM -> if (!searchInResults) searchQuery = searchQuery.dropLast(1)
                        else -> {}
                    }
                }
                null -> if (barFocus) {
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
                            2 -> overlays += Overlay.Power()
                            else -> barFocus = false
                        }
                        TvNav.DOWN -> barFocus = false
                        TvNav.MENU -> overlays += Overlay.Power()
                        TvNav.SEARCH -> openSearchOverlay()
                        else -> {}
                    }
                } else {
                    when (nav) {
                        TvNav.PREV_TAB -> tab = LauncherTab.entries[(tab.ordinal + LauncherTab.entries.size - 1) % LauncherTab.entries.size]
                        TvNav.NEXT_TAB -> tab = LauncherTab.entries[(tab.ordinal + 1) % LauncherTab.entries.size]
                        TvNav.SEARCH -> openSearchOverlay()
                        TvNav.MENU -> overlays += Overlay.Power()
                        else -> when (tab) {
                            LauncherTab.HOME -> {
                                val topRow = if (spotlightNow.isEmpty()) 0 else -1
                                if (row == -1) {
                                    when (nav) {
                                        TvNav.UP -> barFocus = true
                                        TvNav.DOWN -> if (shelvesNow.isNotEmpty()) row = 0
                                        TvNav.LEFT -> spotIdx = (spotIdx - 1).coerceAtLeast(0)
                                        TvNav.RIGHT -> spotIdx = (spotIdx + 1).coerceAtMost((spotlightNow.size - 1).coerceAtLeast(0))
                                        TvNav.CONFIRM -> when (val e = spotlightNow.getOrNull(spotIdx)) {
                                            is SpotlightEntry.App -> launchApp(e.item)
                                            is SpotlightEntry.Watch -> launchWatch(e.item)
                                            null -> {}
                                        }
                                        TvNav.LONG_CONFIRM -> (spotlightNow.getOrNull(spotIdx) as? SpotlightEntry.App)?.let {
                                            overlays += Overlay.AppActions(it.item, inFavouritesShelf = false)
                                        }
                                        else -> {}
                                    }
                                } else {
                                    val shelf = shelvesNow.getOrNull(row)
                                    val count = when (shelf) {
                                        is HomeShelf.ContinueWatching -> shelf.items.size
                                        is HomeShelf.Apps -> shelf.apps.size
                                        is HomeShelf.Widgets -> shelf.kinds.size
                                        null -> 0
                                    }
                                    when (nav) {
                                        TvNav.UP -> if (row == topRow) barFocus = true else row = (row - 1).coerceAtLeast(topRow)
                                        TvNav.DOWN -> row = (row + 1).coerceAtMost((shelvesNow.size - 1).coerceAtLeast(0))
                                        TvNav.LEFT -> cols[row] = ((cols[row] ?: 0) - 1).coerceAtLeast(0)
                                        TvNav.RIGHT -> cols[row] = ((cols[row] ?: 0) + 1).coerceAtMost((count - 1).coerceAtLeast(0))
                                        TvNav.CONFIRM -> when (shelf) {
                                            is HomeShelf.ContinueWatching -> focusedWatchNow?.let { launchWatch(it) }
                                            is HomeShelf.Apps -> focusedAppNow?.let { launchApp(it) }
                                            is HomeShelf.Widgets -> {
                                                val kind = shelf.kinds.getOrNull(cols[row] ?: 0)
                                                if (kind == WidgetKind.PROFILE) switchProfile()
                                                else if (kind == WidgetKind.WEATHER) handleWidgetAction(WidgetAction.RefreshWeather)
                                                else tab = LauncherTab.WIDGETS
                                            }
                                            null -> {}
                                        }
                                        TvNav.LONG_CONFIRM -> if (shelf is HomeShelf.Apps) {
                                            focusedAppNow?.let { overlays += Overlay.AppActions(it, inFavouritesShelf = shelf.isFavourites) }
                                        }
                                        else -> {}
                                    }
                                }
                            }
                            LauncherTab.APPS -> {
                                val list = filteredAppsNow
                                val fCount = filtersNow.size
                                val maxToolbar = fCount + 1
                                if (appsToolbarFocus) {
                                    when (nav) {
                                        TvNav.UP -> barFocus = true
                                        TvNav.DOWN -> if (list.isNotEmpty()) appsToolbarFocus = false
                                        TvNav.LEFT -> appsToolbarIdx = (appsToolbarIdx - 1).coerceAtLeast(0)
                                        TvNav.RIGHT -> appsToolbarIdx = (appsToolbarIdx + 1).coerceAtMost(maxToolbar)
                                        TvNav.CONFIRM -> when {
                                            appsToolbarIdx in 0 until fCount -> {
                                                filterIdx = appsToolbarIdx
                                                gridIdx = 0
                                            }
                                            appsToolbarIdx == fCount -> cycleAppsSort()
                                            else -> openSearchOverlay()
                                        }
                                        TvNav.PREV_PAGE -> { filterIdx = (filterIdx - 1 + fCount) % fCount; appsToolbarIdx = filterIdx; gridIdx = 0 }
                                        TvNav.NEXT_PAGE -> { filterIdx = (filterIdx + 1) % fCount; appsToolbarIdx = filterIdx; gridIdx = 0 }
                                        else -> {}
                                    }
                                } else {
                                    when (nav) {
                                        TvNav.LEFT -> gridIdx = (gridIdx - 1).coerceAtLeast(0)
                                        TvNav.RIGHT -> gridIdx = (gridIdx + 1).coerceAtMost((list.size - 1).coerceAtLeast(0))
                                        TvNav.UP -> if (gridIdx < gridCols) {
                                            appsToolbarFocus = true
                                            appsToolbarIdx = filterIdx
                                        } else {
                                            gridIdx = (gridIdx - gridCols).coerceAtLeast(0)
                                        }
                                        TvNav.DOWN -> gridIdx = (gridIdx + gridCols).coerceAtMost((list.size - 1).coerceAtLeast(0))
                                        TvNav.PREV_PAGE -> { filterIdx = (filterIdx - 1 + fCount) % fCount; gridIdx = 0 }
                                        TvNav.NEXT_PAGE -> { filterIdx = (filterIdx + 1) % fCount; gridIdx = 0 }
                                        TvNav.CONFIRM -> list.getOrNull(gridIdx)?.let { launchApp(it) }
                                        TvNav.LONG_CONFIRM -> list.getOrNull(gridIdx)?.let {
                                            overlays += Overlay.AppActions(
                                                it,
                                                inFavouritesShelf = filtersNow.getOrNull(filterIdx) == AppFilter.FAVOURITES,
                                            )
                                        }
                                    }
                                }
                            }
                            LauncherTab.WIDGETS -> {
                                when (nav) {
                                    TvNav.UP, TvNav.DOWN, TvNav.LEFT, TvNav.RIGHT -> {
                                        when (val moved = WidgetDashboardNav.move(widgetFocusIdx, nav, pinnedWidgetCountNow)) {
                                            WidgetMoveResult.FocusTopBar -> barFocus = true
                                            is WidgetMoveResult.FocusIndex -> widgetFocusIdx = moved.index
                                        }
                                    }
                                    TvNav.LONG_CONFIRM -> {
                                        WidgetDashboardNav.widgetKindForCardIndex(widgetFocusIdx)?.let { kind ->
                                            handleWidgetAction(WidgetAction.TogglePinWidget(kind))
                                        }
                                    }
                                    TvNav.CONFIRM -> when (widgetFocusIdx) {
                                        0 -> handleWidgetAction(WidgetAction.ToggleHomeWidgetsShelf)
                                        1 -> handleWidgetAction(WidgetAction.ToggleClockFormat)
                                        2 -> handleWidgetAction(WidgetAction.RefreshAll)
                                        3 -> handleWidgetAction(WidgetAction.ToggleClockFormat)
                                        4 -> handleWidgetAction(WidgetAction.RefreshWeather)
                                        5 -> handleWidgetAction(WidgetAction.OpenNetwork)
                                        6, 7 -> handleWidgetAction(WidgetAction.RefreshSystem)
                                        8 -> handleWidgetAction(WidgetAction.SwitchProfile)
                                        in WidgetDashboardNav.PIN_ROW_START..WidgetDashboardNav.PIN_ROW_END -> {
                                            WidgetDashboardNav.widgetKindForPinIndex(widgetFocusIdx)?.let { kind ->
                                                handleWidgetAction(WidgetAction.TogglePinWidget(kind))
                                            }
                                        }
                                        15 -> handleWidgetAction(WidgetAction.OpenSettings)
                                        16 -> handleWidgetAction(WidgetAction.OpenDisplay)
                                        17 -> handleWidgetAction(WidgetAction.SetDefaultHome)
                                        18 -> handleWidgetAction(WidgetAction.AddAppWidget)
                                        else -> pinnedWidgetsNow.getOrNull(widgetFocusIdx - WidgetDashboardNav.PINNED_APP_WIDGETS_START)?.let {
                                            handleWidgetAction(WidgetAction.RemoveAppWidget(it.appWidgetId))
                                        }
                                    }
                                    else -> {}
                                }
                            }
                            LauncherTab.SETTINGS -> {
                                val entries = settingEntriesNow
                                when (nav) {
                                    TvNav.UP -> if (settingFocusIdx <= 0) barFocus = true else settingFocusIdx = (settingFocusIdx - 1).coerceAtLeast(0)
                                    TvNav.DOWN -> settingFocusIdx = (settingFocusIdx + 1).coerceAtMost(entries.lastIndex)
                                    TvNav.LEFT -> entries.getOrNull(settingFocusIdx)?.let { it.onStep?.invoke(-1) ?: it.onActivate() }
                                    TvNav.RIGHT -> entries.getOrNull(settingFocusIdx)?.let { it.onStep?.invoke(+1) ?: it.onActivate() }
                                    TvNav.CONFIRM -> entries.getOrNull(settingFocusIdx)?.onActivate?.invoke()
                                    else -> {}
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val cs = MaterialTheme.colorScheme
    val reduced = LocalReduceMotion.current
    val snowPalette = seasonalSnowPalette(
        primary = cs.primary,
        secondary = cs.secondary,
        tertiary = cs.tertiary,
        primaryContainer = cs.primaryContainer,
        onSurface = cs.onSurface,
        background = cs.background,
        surfaceContainerLowest = cs.surfaceContainerLowest,
    )

    CompositionLocalProvider(LocalPressPulse provides pressPulse) {
        ProvideSeasonalSnow(
            enabled = settings.seasonalTouches,
            palette = snowPalette,
            reducedMotion = settings.reduceMotion,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cs.surface),
            ) {
                if (settings.backdropIntensity != BackdropIntensity.OFF || settings.ambientFocusGlow) {
                    LauncherBackdrop(
                        appRepo = appRepo,
                        app = focusedHomeApp,
                        watch = focusedHomeWatch,
                        ambientFocusGlow = settings.ambientFocusGlow,
                        intensity = settings.backdropIntensity,
                    )
                }

                Column(Modifier.fillMaxSize()) {
                    TopBar(
                        tab = tab,
                        barFocus = barFocus,
                        topActionFocus = topActionFocus,
                        showClock = settings.showClock,
                        clock24Hour = settings.clock24Hour,
                        clockStyle = settings.clockStyle,
                        systemSnapshot = systemSnapshot,
                        weather = weather,
                        onTab = { tab = it; barFocus = false; topActionFocus = -1 },
                        onProfile = ::switchProfile,
                        onSearch = ::openSearchOverlay,
                        onPower = { overlays += Overlay.Power() },
                    )

                    AnimatedContent(
                        targetState = tab,
                        modifier = Modifier.weight(1f),
                        transitionSpec = {
                            (fadeIn(HearthMotion.effects(reduced)) + slideInHorizontally(HearthMotion.slide(reduced)) {
                                it / 12 * if (targetState.ordinal > initialState.ordinal) 1 else -1
                            }).togetherWith(fadeOut(HearthMotion.exit()))
                        },
                        label = "tabTransition",
                    ) { t ->
                        when (t) {
                            LauncherTab.HOME -> HomeTab(
                                appRepo = appRepo,
                                shelves = shelves,
                                spotlight = spotlight,
                                row = row,
                                cols = cols,
                                spotIdx = spotIdx,
                                contentFocus = !barFocus && overlays.isEmpty(),
                                settings = settings,
                                systemSnapshot = systemSnapshot,
                                weather = weather,
                                onSpotClick = { i ->
                                    if (row == -1 && spotIdx == i) {
                                        when (val e = spotlight.getOrNull(i)) {
                                            is SpotlightEntry.App -> launchApp(e.item)
                                            is SpotlightEntry.Watch -> launchWatch(e.item)
                                            null -> {}
                                        }
                                    } else {
                                        row = -1; spotIdx = i; barFocus = false
                                    }
                                },
                                onShelfItemClick = { r, c ->
                                    if (row == r && (cols[r] ?: 0) == c) {
                                        when (val s = shelves.getOrNull(r)) {
                                            is HomeShelf.ContinueWatching -> s.items.getOrNull(c)?.let { launchWatch(it) }
                                            is HomeShelf.Apps -> s.apps.getOrNull(c)?.let { launchApp(it) }
                                            is HomeShelf.Widgets -> {
                                                val kind = s.kinds.getOrNull(c)
                                                if (kind == WidgetKind.PROFILE) switchProfile()
                                                else if (kind == WidgetKind.WEATHER) handleWidgetAction(WidgetAction.RefreshWeather)
                                                else tab = LauncherTab.WIDGETS
                                            }
                                            null -> {}
                                        }
                                    } else {
                                        row = r; cols[r] = c; barFocus = false
                                    }
                                },
                            )
                            LauncherTab.APPS -> AppsTab(
                                appRepo = appRepo,
                                filters = filters,
                                filterIdx = filterIdx,
                                sortOrder = settings.appsSortOrder,
                                apps = filteredApps,
                                gridIdx = gridIdx,
                                toolbarFocused = appsToolbarFocus,
                                toolbarFocusIdx = appsToolbarIdx,
                                active = !barFocus && overlays.isEmpty(),
                                onCols = { gridCols = it },
                                onFilterClick = {
                                    filterIdx = it
                                    appsToolbarIdx = it
                                    appsToolbarFocus = false
                                    gridIdx = 0
                                },
                                onCycleSort = ::cycleAppsSort,
                                onOpenSearch = ::openSearchOverlay,
                                onAppClick = { i ->
                                    appsToolbarFocus = false
                                    if (gridIdx == i) filteredApps.getOrNull(i)?.let { launchApp(it) }
                                    else gridIdx = i
                                },
                            )
                            LauncherTab.WIDGETS -> WidgetsTab(
                                focusIndex = widgetFocusIdx,
                                active = !barFocus && overlays.isEmpty(),
                                clock24Hour = settings.clock24Hour,
                                showHomeWidgets = settings.showHomeWidgets,
                                pinnedHomeWidgets = settings.pinnedHomeWidgets,
                                systemSnapshot = systemSnapshot,
                                weather = weather,
                                userName = settings.userName,
                                pinnedWidgets = appMeta.pinnedWidgets,
                                appWidgetHost = appWidgetHost,
                                appWidgetManager = appWidgetManager,
                                onFocusIndex = { widgetFocusIdx = it },
                                onAction = ::handleWidgetAction,
                            )
                            LauncherTab.SETTINGS -> SettingsTab(
                                entries = settingEntries,
                                focusIdx = settingFocusIdx,
                                active = !barFocus && overlays.isEmpty(),
                                watchNextStatus = watchNextStatus,
                                onSelect = { settingFocusIdx = it },
                            )
                        }
                    }
                }

                if (settings.seasonalTouches) {
                    SeasonalSnowOverlay(flakeCount = 42)
                }

                LauncherOverlayHost(
                    overlays = overlays,
                    context = context,
                    scope = scope,
                    appRepo = appRepo,
                    settingsStore = settingsStore,
                    settings = settings,
                    activePlatform = activePlatform,
                    accessibilityActive = accessibilityActive,
                    downloadingUpdate = downloadingUpdate,
                    downloadProgress = downloadProgress,
                    renameText = renameText,
                    upperCase = upperCase,
                    kr = kr,
                    kc = kc,
                    searchQuery = searchQuery,
                    searchInResults = searchInResults,
                    searchResultIdx = searchResultIdx,
                    searchResults = searchResults,
                    onDismissOverlay = ::dismissOverlay,
                    onPaletteFocus = ::updatePalettePickerFocus,
                    onPaletteCommit = ::commitPalettePicker,
                    onExecuteAppAction = ::executeAppAction,
                    onHandleOnboardingAction = { o, idx -> handleOnboardingAction(o, idx) },
                    onStartUpdateDownload = ::startUpdateDownload,
                    onPowerAction = ::handlePowerAction,
                    onRenameKey = { o, r, c, k ->
                        kr = r; kc = c
                        when (k) {
                            "⌫" -> renameText = renameText.dropLast(1)
                            "SAVE" -> { commitRename(o.target, renameText); overlays.remove(o) }
                            else -> renameText += k
                        }
                    },
                    onSearchKey = { r, c, k ->
                        kr = r; kc = c
                        when (k) {
                            "⌫" -> searchQuery = searchQuery.dropLast(1)
                            "DONE" -> if (searchResults.isNotEmpty()) { searchInResults = true; searchResultIdx = 0 }
                            else -> searchQuery += k
                        }
                    },
                    onSearchResultClick = { o, hit ->
                        overlays.remove(o)
                        when (hit) {
                            is SearchHit.App -> launchApp(hit.item)
                            is SearchHit.Watch -> launchWatch(hit.item)
                        }
                    },
                )

                ExpressiveFeedbackPill(
                    message = feedbackMessage,
                    onDismiss = { id ->
                        if (feedbackMessage?.id == id) {
                            feedbackMessage = null
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 26.dp),
                )
            }
        }
    }
}
