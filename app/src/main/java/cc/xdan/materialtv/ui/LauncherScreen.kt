package cc.xdan.materialtv.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.HomeShelf
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.ShelfBuilder
import cc.xdan.materialtv.data.SpotlightEntry
import cc.xdan.materialtv.data.ReleaseInfo
import cc.xdan.materialtv.data.TvPlatformHelper
import cc.xdan.materialtv.data.UpdateRepository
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
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.ThemeMode
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WatchNextStatus
import cc.xdan.materialtv.model.WeatherState
import cc.xdan.materialtv.model.WidgetKind
import cc.xdan.materialtv.ui.apps.AppFilter
import cc.xdan.materialtv.ui.apps.AppsTab
import cc.xdan.materialtv.ui.components.AccessibilityReminderOverlay
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.MenuOverlay
import cc.xdan.materialtv.ui.components.OnboardingOverlay
import cc.xdan.materialtv.ui.components.OptionPickerOverlay
import cc.xdan.materialtv.ui.components.PickerOption
import cc.xdan.materialtv.ui.components.PRESS_DELAY_MS
import cc.xdan.materialtv.ui.components.SearchHit
import cc.xdan.materialtv.ui.components.SearchOverlay
import cc.xdan.materialtv.ui.components.ShelfOrderOverlay
import cc.xdan.materialtv.ui.components.TextInputOverlay
import cc.xdan.materialtv.ui.components.UpdateOverlay
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.onboardingActionCount
import cc.xdan.materialtv.ui.components.pressBounce
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import cc.xdan.materialtv.ui.components.rememberAppBackdrop
import androidx.compose.ui.graphics.FilterQuality
import cc.xdan.materialtv.ui.home.HomeTab
import cc.xdan.materialtv.ui.settings.SettingEntry
import cc.xdan.materialtv.ui.settings.SettingsTab
import cc.xdan.materialtv.ui.settings.accentNameFor
import cc.xdan.materialtv.ui.theme.ArtworkSeedEffect
import cc.xdan.materialtv.ui.theme.Axes
import cc.xdan.materialtv.ui.theme.ProvideSeasonalSnow
import cc.xdan.materialtv.ui.theme.SeasonalSnowOverlay
import cc.xdan.materialtv.ui.theme.SeasonalSnowPopupHost
import cc.xdan.materialtv.ui.theme.flex
import cc.xdan.materialtv.ui.theme.reactive
import cc.xdan.materialtv.ui.theme.seasonalSnowCap
import cc.xdan.materialtv.ui.theme.seasonalSnowPalette
import cc.xdan.materialtv.ui.widgets.WidgetAction
import cc.xdan.materialtv.ui.widgets.WidgetsTab
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private enum class LauncherTab(val label: String) {
    HOME("Home"),
    APPS("Apps"),
    WIDGETS("Widgets"),
    SETTINGS("Settings"),
}

private sealed interface Overlay {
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

private sealed interface RenameTarget {
    data class App(val packageName: String) : RenameTarget
    data object UserName : RenameTarget
    data object WeatherCity : RenameTarget
}

private val keyboardRowsLower = listOf(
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

    val shelves = remember(apps, watchNext, settings) {
        ShelfBuilder.buildShelves(apps, watchNext, settings)
    }
    val spotlight = remember(apps, watchNext, settings) {
        ShelfBuilder.buildSpotlight(apps, watchNext, settings)
    }

    var tab by remember { mutableStateOf(LauncherTab.HOME) }
    var barFocus by remember { mutableStateOf(false) }
    var topActionFocus by remember { mutableIntStateOf(-1) } // -1 = tabs, 0 = profile, 1 = search, 2 = power
    if (!barFocus) topActionFocus = -1

    // Home focus: always begin on Spotlight (-1) once apps/watch-next load
    var row by remember { mutableIntStateOf(-1) }
    var spotIdx by remember { mutableIntStateOf(0) }
    val cols = remember { mutableStateMapOf<Int, Int>() }
    if (row == -1 && spotlight.isEmpty() && apps.isNotEmpty()) row = 0
    if (row >= shelves.size) row = if (shelves.isEmpty()) -1 else shelves.lastIndex
    if (spotIdx > spotlight.lastIndex && spotlight.isNotEmpty()) spotIdx = spotlight.lastIndex

    // Apps focus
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
    var gridIdx by remember { mutableIntStateOf(0) }
    var gridCols by remember { mutableIntStateOf(5) }
    val filteredApps = remember(apps, filters, filterIdx) {
        when (filters.getOrElse(filterIdx) { AppFilter.ALL }) {
            AppFilter.ALL -> apps.filter { !it.isHidden }
            AppFilter.FAVOURITES -> apps.filter { !it.isHidden && it.isFavourite }.sortedBy { it.favouriteOrder }
            AppFilter.VIDEO -> apps.filter { !it.isHidden && it.category == "Video" }
            AppFilter.GAMES -> apps.filter { !it.isHidden && it.isGame }
            AppFilter.MUSIC -> apps.filter { !it.isHidden && it.category == "Music" }
            AppFilter.OTHER -> apps.filter { !it.isHidden && !it.isGame && it.category != "Video" && it.category != "Music" }
            AppFilter.HIDDEN -> apps.filter { it.isHidden }
        }
    }
    if (gridIdx > filteredApps.lastIndex) gridIdx = filteredApps.lastIndex.coerceAtLeast(0)

    // Widgets focus (0..5 = 3×2 grid, 6..9 = shortcuts, 10+ = pinned)
    var widgetFocusIdx by remember { mutableIntStateOf(0) }
    val maxWidgetIdx = 9 + appMeta.pinnedWidgets.size

    // Settings focus
    var settingFocusIdx by remember { mutableIntStateOf(0) }

    // Overlays
    val overlays = remember { mutableStateListOf<Overlay>() }

    // Auto-show onboarding once on first launch; otherwise remind to re-enable Accessibility if needed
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

    // Text input / Search overlay state
    var renameText by remember { mutableStateOf("") }
    var kr by remember { mutableIntStateOf(0) }
    var kc by remember { mutableIntStateOf(0) }
    var upperCase by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var searchInResults by remember { mutableStateOf(false) }
    var searchResultIdx by remember { mutableIntStateOf(0) }

    val searchResults = remember(searchQuery, apps, watchNext) {
        val q = searchQuery.trim().lowercase()
        val appHits = apps.filter { !it.isHidden && (q.isEmpty() || it.displayLabel.lowercase().contains(q) || it.category.lowercase().contains(q)) }
            .take(10)
            .map { SearchHit.App(it) }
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
                weather = weather.copy(isLoading = true)
                weather = weatherRepo.fetch(settings.weatherCity, force = true)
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
        listOf(
            // Appearance
            SettingEntry("Appearance", "Theme mode", settings.themeMode.label, onActivate = {
                val list = ThemeMode.entries
                overlays += Overlay.OptionPicker(
                    title = "Theme mode",
                    options = list.map { PickerOption(it.label, selected = it == settings.themeMode) },
                    focus = settings.themeMode.ordinal,
                    onSelect = { idx ->
                        val picked = list.getOrNull(idx) ?: return@OptionPicker
                        scope.launch { settingsStore.updateSettings { it.copy(themeMode = picked) } }
                    },
                )
            }, onStep = { d ->
                val list = ThemeMode.entries
                scope.launch { settingsStore.updateSettings { it.copy(themeMode = list[(it.themeMode.ordinal + d + list.size) % list.size]) } }
            }),
            SettingEntry("Appearance", "Palette style", settings.palettePreset.label, onActivate = {
                val list = PalettePreset.entries
                overlays += Overlay.OptionPicker(
                    title = "Palette style",
                    options = list.map { PickerOption(it.label, selected = it == settings.palettePreset) },
                    focus = settings.palettePreset.ordinal,
                    onSelect = { idx ->
                        val picked = list.getOrNull(idx) ?: return@OptionPicker
                        scope.launch { settingsStore.updateSettings { it.copy(palettePreset = picked) } }
                    },
                )
            }, onStep = { d ->
                val list = PalettePreset.entries
                scope.launch { settingsStore.updateSettings { it.copy(palettePreset = list[(it.palettePreset.ordinal + d + list.size) % list.size]) } }
            }),
            SettingEntry("Appearance", "Dynamic color", if (settings.colorFromFocused) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(colorFromFocused = !it.colorFromFocused) } }
            }),
            SettingEntry("Appearance", "Accent color", accentNameFor(settings.seedColorArgb), swatchArgb = settings.seedColorArgb, onActivate = {
                val currentIdx = AccentPresets.indexOfFirst { it.second == settings.seedColorArgb }.coerceAtLeast(0)
                overlays += Overlay.OptionPicker(
                    title = "Accent color",
                    options = AccentPresets.map { (name, argb) ->
                        PickerOption(name, swatchArgb = argb, selected = argb == settings.seedColorArgb)
                    },
                    focus = currentIdx,
                    onSelect = { idx ->
                        val picked = AccentPresets.getOrNull(idx)?.second ?: return@OptionPicker
                        scope.launch { settingsStore.updateSettings { it.copy(seedColorArgb = picked) } }
                    },
                )
            }, onStep = { d ->
                val idx = AccentPresets.indexOfFirst { it.second == settings.seedColorArgb }.coerceAtLeast(0)
                val next = AccentPresets[(idx + d + AccentPresets.size) % AccentPresets.size].second
                scope.launch { settingsStore.updateSettings { it.copy(seedColorArgb = next) } }
            }),
            SettingEntry("Appearance", "Backdrop", settings.backdropIntensity.label, onActivate = {
                val list = BackdropIntensity.entries
                overlays += Overlay.OptionPicker(
                    title = "Backdrop",
                    options = list.map { PickerOption(it.label, selected = it == settings.backdropIntensity) },
                    focus = settings.backdropIntensity.ordinal,
                    onSelect = { idx ->
                        val picked = list.getOrNull(idx) ?: return@OptionPicker
                        scope.launch { settingsStore.updateSettings { it.copy(backdropIntensity = picked) } }
                    },
                )
            }, onStep = { d ->
                val list = BackdropIntensity.entries
                scope.launch { settingsStore.updateSettings { it.copy(backdropIntensity = list[(it.backdropIntensity.ordinal + d + list.size) % list.size]) } }
            }),
            SettingEntry("Appearance", "Reduce motion", if (settings.reduceMotion) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(reduceMotion = !it.reduceMotion) } }
            }),
            SettingEntry("Appearance", "Seasonal touches", if (settings.seasonalTouches) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(seasonalTouches = !it.seasonalTouches) } }
            }),

            // Home & Layout
            SettingEntry("Home & Layout", "Top spotlight", settings.spotlightMode.label, onActivate = {
                val list = SpotlightMode.entries
                overlays += Overlay.OptionPicker(
                    title = "Top spotlight",
                    options = list.map { PickerOption(it.label, selected = it == settings.spotlightMode) },
                    focus = settings.spotlightMode.ordinal,
                    onSelect = { idx ->
                        val picked = list.getOrNull(idx) ?: return@OptionPicker
                        scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = picked) } }
                    },
                )
            }, onStep = { d ->
                val list = SpotlightMode.entries
                scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = list[(it.spotlightMode.ordinal + d + list.size) % list.size]) } }
            }),
            SettingEntry("Home & Layout", "Shelf card style", settings.shelfCardStyle.label, onActivate = {
                val list = ShelfCardStyle.entries
                overlays += Overlay.OptionPicker(
                    title = "Shelf card style",
                    options = list.map { PickerOption(it.label, selected = it == settings.shelfCardStyle) },
                    focus = settings.shelfCardStyle.ordinal,
                    onSelect = { idx ->
                        val picked = list.getOrNull(idx) ?: return@OptionPicker
                        scope.launch { settingsStore.updateSettings { it.copy(shelfCardStyle = picked) } }
                    },
                )
            }, onStep = { d ->
                val list = ShelfCardStyle.entries
                scope.launch { settingsStore.updateSettings { it.copy(shelfCardStyle = list[(it.shelfCardStyle.ordinal + d + list.size) % list.size]) } }
            }),
            SettingEntry("Home & Layout", "Card size", settings.cardSize.label, onActivate = {
                val list = CardSize.entries
                overlays += Overlay.OptionPicker(
                    title = "Card size",
                    options = list.map { PickerOption(it.label, selected = it == settings.cardSize) },
                    focus = settings.cardSize.ordinal,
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
            SettingEntry("Home & Layout", "Greeting", if (settings.showGreeting) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(showGreeting = !it.showGreeting) } }
            }),
            SettingEntry("Home & Layout", "Name", settings.userName.ifBlank { "None" }, onActivate = {
                renameText = settings.userName; kr = 0; kc = 0
                overlays += Overlay.Rename(RenameTarget.UserName, settings.userName)
            }),
            SettingEntry("Home & Layout", "Top-bar clock", if (settings.showClock) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(showClock = !it.showClock) } }
            }),
            SettingEntry("Home & Layout", "Widgets shelf", if (settings.showHomeWidgets) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(showHomeWidgets = !it.showHomeWidgets) } }
            }),

            // Categories
            SettingEntry("Categories", "Separate Games shelf", if (settings.separateGames) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(separateGames = !it.separateGames) } }
            }),
            SettingEntry("Categories", "Group apps by category", if (settings.groupByCategory) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(groupByCategory = !it.groupByCategory) } }
            }),

            // Continue Watching
            SettingEntry("Continue Watching", "Enabled", if (settings.showContinueWatching) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(showContinueWatching = !it.showContinueWatching) } }
            }),
            SettingEntry("Continue Watching", "Sample preview", if (settings.showSampleContinueWatching) "On" else "Off", onActivate = {
                scope.launch { settingsStore.updateSettings { it.copy(showSampleContinueWatching = !it.showSampleContinueWatching) } }
            }),

            // TV & Default Home
            SettingEntry("TV & Default Home", "Home override (Accessibility)", if (settings.overrideHomeEnabled && accessibilityActive) "Active" else if (settings.overrideHomeEnabled) "Needs Access" else "Off", onActivate = {
                scope.launch {
                    val next = !settings.overrideHomeEnabled
                    settingsStore.updateSettings { it.copy(overrideHomeEnabled = next) }
                    if (next && !TvPlatformHelper.isAccessibilityOverrideActive(context)) {
                        TvPlatformHelper.openAccessibilitySettings(context)
                    }
                }
            }),
            SettingEntry("TV & Default Home", "TV Setup", activePlatform.label, onActivate = {
                overlays += Overlay.Onboarding(step = 0, focus = 0)
            }),
            SettingEntry("TV & Default Home", "Switch Profile", "Open", onActivate = { switchProfile() }),
            SettingEntry("TV & Default Home", "Default Home selector", "Open", onActivate = { TvPlatformHelper.openHomeSettings(context) }),
            SettingEntry("TV & Default Home", "Weather city", settings.weatherCity, onActivate = {
                renameText = settings.weatherCity; kr = 0; kc = 0
                overlays += Overlay.Rename(RenameTarget.WeatherCity, settings.weatherCity)
            }),
            SettingEntry("TV & Default Home", "Rescan apps", "Refresh", onActivate = {
                onRescanApps()
                Toast.makeText(context, "Refreshed", Toast.LENGTH_SHORT).show()
            }),
            SettingEntry(
                "TV & Default Home",
                "Updates",
                when {
                    checkingUpdate -> "Checking…"
                    availableUpdate != null -> availableUpdate!!.tagName
                    else -> "v$currentVersion"
                },
                onActivate = {
                    val found = availableUpdate
                    if (found != null) overlays += Overlay.Update(found) else triggerManualUpdateCheck()
                },
            ),
        )
    }

    val powerLabels = remember {
        listOf("Switch Profile", "TV Settings", "Network", "Display", "Default Home", "Refresh Apps")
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
                overlays.remove(o); renameText = o.app.displayLabel; kr = 0; kc = 0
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

    fun cycleOnboardingTheme(delta: Int) {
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
                    renameText = settings.userName; kr = 0; kc = 0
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
                    renameText = settings.weatherCity; kr = 0; kc = 0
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

    val focusedHomeApp: AppItem? = when (tab) {
        LauncherTab.HOME -> when {
            row == -1 -> (spotlight.getOrNull(spotIdx) as? SpotlightEntry.App)?.item
            else -> (shelves.getOrNull(row) as? HomeShelf.Apps)?.let { s ->
                s.apps.getOrNull((cols[row] ?: 0).coerceIn(0, (s.apps.size - 1).coerceAtLeast(0)))
            }
        }
        LauncherTab.APPS -> filteredApps.getOrNull(gridIdx)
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
    val maxWidgetNow by rememberUpdatedState(maxWidgetIdx)
    val settingsNow by rememberUpdatedState(settings)

    var pressPulse by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        inputBus.events.collect { nav ->
            val top = overlays.lastOrNull()
            if (nav == TvNav.CONFIRM && top !is Overlay.Search && top !is Overlay.Rename) {
                pressPulse++
                delay(PRESS_DELAY_MS)
            }
            if (nav == TvNav.HOME) {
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
                is Overlay.Power -> {
                    when (nav) {
                        TvNav.UP -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus - 1 + powerLabels.size) % powerLabels.size)
                        TvNav.DOWN -> overlays[overlays.lastIndex] = top.copy(focus = (top.focus + 1) % powerLabels.size)
                        TvNav.CONFIRM -> {
                            overlays.remove(top)
                            when (top.focus) {
                                0 -> switchProfile()
                                1 -> openSystemIntent(Settings.ACTION_SETTINGS)
                                2 -> openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
                                3 -> openSystemIntent(Settings.ACTION_DISPLAY_SETTINGS)
                                4 -> TvPlatformHelper.openHomeSettings(context)
                                5 -> onRescanApps()
                            }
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
                            1 -> { searchQuery = ""; searchInResults = false; kr = 0; kc = 0; overlays += Overlay.Search }
                            2 -> overlays += Overlay.Power()
                            else -> barFocus = false
                        }
                        TvNav.DOWN -> barFocus = false
                        TvNav.MENU -> overlays += Overlay.Power()
                        TvNav.SEARCH -> { searchQuery = ""; searchInResults = false; kr = 0; kc = 0; overlays += Overlay.Search }
                        else -> {}
                    }
                } else {
                    when (nav) {
                        TvNav.PREV_TAB -> tab = LauncherTab.entries[(tab.ordinal + LauncherTab.entries.size - 1) % LauncherTab.entries.size]
                        TvNav.NEXT_TAB -> tab = LauncherTab.entries[(tab.ordinal + 1) % LauncherTab.entries.size]
                        TvNav.SEARCH -> { searchQuery = ""; searchInResults = false; kr = 0; kc = 0; overlays += Overlay.Search }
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
                                when (nav) {
                                    TvNav.LEFT -> gridIdx = (gridIdx - 1).coerceAtLeast(0)
                                    TvNav.RIGHT -> gridIdx = (gridIdx + 1).coerceAtMost((list.size - 1).coerceAtLeast(0))
                                    TvNav.UP -> if (gridIdx < gridCols) barFocus = true else gridIdx = (gridIdx - gridCols).coerceAtLeast(0)
                                    TvNav.DOWN -> gridIdx = (gridIdx + gridCols).coerceAtMost((list.size - 1).coerceAtLeast(0))
                                    TvNav.PREV_PAGE -> { filterIdx = (filterIdx - 1 + filtersNow.size) % filtersNow.size; gridIdx = 0 }
                                    TvNav.NEXT_PAGE -> { filterIdx = (filterIdx + 1) % filtersNow.size; gridIdx = 0 }
                                    TvNav.CONFIRM -> list.getOrNull(gridIdx)?.let { launchApp(it) }
                                    TvNav.LONG_CONFIRM -> list.getOrNull(gridIdx)?.let {
                                        overlays += Overlay.AppActions(it, inFavouritesShelf = filtersNow.getOrNull(filterIdx) == AppFilter.FAVOURITES)
                                    }
                                }
                            }
                            LauncherTab.WIDGETS -> {
                                when (nav) {
                                    TvNav.UP -> if (widgetFocusIdx <= 2) barFocus = true else widgetFocusIdx = when (widgetFocusIdx) {
                                        in 3..5 -> widgetFocusIdx - 3
                                        in 6..9 -> (widgetFocusIdx - 3).coerceIn(3, 5)
                                        else -> 6
                                    }
                                    TvNav.DOWN -> widgetFocusIdx = when (widgetFocusIdx) {
                                        in 0..2 -> widgetFocusIdx + 3
                                        in 3..5 -> (widgetFocusIdx + 3).coerceIn(6, 9)
                                        else -> maxWidgetNow
                                    }
                                    TvNav.LEFT -> widgetFocusIdx = (widgetFocusIdx - 1).coerceAtLeast(0)
                                    TvNav.RIGHT -> widgetFocusIdx = (widgetFocusIdx + 1).coerceAtMost(maxWidgetNow)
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
            if (settings.backdropIntensity != BackdropIntensity.OFF) {
                LauncherBackdrop(
                    appRepo = appRepo,
                    app = focusedHomeApp,
                    watch = focusedHomeWatch,
                    vivid = settings.backdropIntensity == BackdropIntensity.VIVID,
                )
            }

            Column(Modifier.fillMaxSize()) {
                TopBar(
                    tab = tab,
                    barFocus = barFocus,
                    topActionFocus = topActionFocus,
                    showClock = settings.showClock,
                    systemSnapshot = systemSnapshot,
                    onTab = { tab = it; barFocus = false; topActionFocus = -1 },
                    onProfile = ::switchProfile,
                    onSearch = { searchQuery = ""; searchInResults = false; kr = 0; kc = 0; overlays += Overlay.Search },
                    onPower = { overlays += Overlay.Power() },
                )

                val motion = MaterialTheme.motionScheme
                AnimatedContent(
                    targetState = tab,
                    modifier = Modifier.weight(1f),
                    transitionSpec = {
                        (fadeIn(motion.defaultEffectsSpec()) + slideInHorizontally(motion.defaultSpatialSpec()) {
                            it / 12 * if (targetState.ordinal > initialState.ordinal) 1 else -1
                        }).togetherWith(fadeOut(motion.fastEffectsSpec()))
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
                            apps = filteredApps,
                            gridIdx = gridIdx,
                            active = !barFocus && overlays.isEmpty(),
                            onCols = { gridCols = it },
                            onFilterClick = { filterIdx = it; gridIdx = 0 },
                            onAppClick = { i ->
                                if (gridIdx == i) filteredApps.getOrNull(i)?.let { launchApp(it) }
                                else gridIdx = i
                            },
                        )
                        LauncherTab.WIDGETS -> WidgetsTab(
                            focusIndex = widgetFocusIdx,
                            active = !barFocus && overlays.isEmpty(),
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

            // Overlays
            overlays.forEach { overlay ->
                SeasonalSnowPopupHost(
                    modifier = Modifier.fillMaxSize(),
                    flakeCount = 20,
                ) {
                when (overlay) {
                    is Overlay.AppActions -> MenuOverlay(
                        title = overlay.app.displayLabel,
                        subtitle = overlay.app.category,
                        items = buildAppActionLabels(overlay),
                        focusIdx = overlay.focus,
                        onPick = { executeAppAction(overlay, it) },
                        onDismiss = { overlays.remove(overlay) },
                    )
                    is Overlay.ShelfOrder -> ShelfOrderOverlay(
                        shelfOrder = settings.shelfOrder,
                        hiddenShelves = settings.hiddenShelves,
                        focusIdx = overlay.focus,
                        onToggle = { id -> scope.launch { settingsStore.toggleShelfVisibility(id) } },
                        onDismiss = { overlays.remove(overlay) },
                    )
                    is Overlay.Onboarding -> OnboardingOverlay(
                        step = overlay.step,
                        userName = settings.userName,
                        selectedPlatform = activePlatform,
                        detectedSummary = TvPlatformHelper.detectedSummary(context, settings.tvPlatform),
                        themeLabel = if (settings.colorFromFocused) "Dynamic" else accentNameFor(settings.seedColorArgb),
                        themeSwatchArgb = if (settings.colorFromFocused) null else settings.seedColorArgb,
                        themeMode = settings.themeMode,
                        seasonalTouches = settings.seasonalTouches,
                        spotlightMode = settings.spotlightMode,
                        separateGames = settings.separateGames,
                        weatherCity = settings.weatherCity,
                        accessibilityActive = accessibilityActive,
                        focusIdx = overlay.focus,
                        onAction = { handleOnboardingAction(overlay, it) },
                    )
                    is Overlay.Update -> UpdateOverlay(
                        release = overlay.release,
                        isDownloading = downloadingUpdate,
                        progress = downloadProgress,
                        focusIdx = overlay.focus,
                        onAction = { idx -> if (idx == 0) startUpdateDownload(overlay) else overlays.remove(overlay) },
                        onDismiss = { overlays.remove(overlay) },
                    )
                    is Overlay.AccessibilityReminder -> AccessibilityReminderOverlay(
                        platform = activePlatform,
                        focusIdx = overlay.focus,
                        onAction = { idx ->
                            when (idx) {
                                0 -> TvPlatformHelper.openSelfAppInfo(context)
                                1 -> {
                                    scope.launch { settingsStore.updateSettings { it.copy(overrideHomeEnabled = true) } }
                                    TvPlatformHelper.openAccessibilitySettings(context)
                                }
                                else -> overlays.remove(overlay)
                            }
                        },
                        onDismiss = { overlays.remove(overlay) },
                    )
                    is Overlay.OptionPicker -> OptionPickerOverlay(
                        title = overlay.title,
                        options = overlay.options,
                        focusIdx = overlay.focus,
                        onPick = { idx ->
                            overlay.onSelect(idx)
                            overlays.remove(overlay)
                        },
                        onDismiss = { overlays.remove(overlay) },
                    )
                    is Overlay.Power -> MenuOverlay(
                        title = "System",
                        items = powerLabels,
                        focusIdx = overlay.focus,
                        onPick = { idx ->
                            overlays.remove(overlay)
                            when (idx) {
                                0 -> switchProfile()
                                1 -> openSystemIntent(Settings.ACTION_SETTINGS)
                                2 -> openSystemIntent(Settings.ACTION_WIFI_SETTINGS)
                                3 -> openSystemIntent(Settings.ACTION_DISPLAY_SETTINGS)
                                4 -> TvPlatformHelper.openHomeSettings(context)
                                5 -> onRescanApps()
                            }
                        },
                        onDismiss = { overlays.remove(overlay) },
                    )
                    is Overlay.Rename -> {
                        val keys = if (upperCase) keyboardRowsLower.map { r -> r.map { if (it.length == 1) it.uppercase() else it } } else keyboardRowsLower
                        val heading = when (overlay.target) {
                            is RenameTarget.App -> "Rename"
                            RenameTarget.UserName -> "Name"
                            RenameTarget.WeatherCity -> "City"
                        }
                        TextInputOverlay(
                            heading = heading,
                            text = renameText,
                            keys = keys,
                            kr = kr,
                            kc = kc,
                            onKeyClick = { r, c ->
                                kr = r; kc = c
                                when (val k = keys[r][c]) {
                                    "⌫" -> renameText = renameText.dropLast(1)
                                    "SAVE" -> { commitRename(overlay.target, renameText); overlays.remove(overlay) }
                                    else -> renameText += k
                                }
                            },
                        )
                    }
                    is Overlay.Search -> {
                        val keys = keyboardRowsLower.map { r -> r.map { if (it == "SAVE") "DONE" else it } }
                        SearchOverlay(
                            appRepo = appRepo,
                            query = searchQuery,
                            keys = keys,
                            kr = kr,
                            kc = kc,
                            inResults = searchInResults,
                            resultIdx = searchResultIdx,
                            results = searchResults,
                            onKeyClick = { r, c ->
                                kr = r; kc = c
                                when (val k = keys[r][c]) {
                                    "⌫" -> searchQuery = searchQuery.dropLast(1)
                                    "DONE" -> if (searchResults.isNotEmpty()) { searchInResults = true; searchResultIdx = 0 }
                                    else -> searchQuery += k
                                }
                            },
                            onResultClick = { hit ->
                                overlays.remove(overlay)
                                when (hit) {
                                    is SearchHit.App -> launchApp(hit.item)
                                    is SearchHit.Watch -> launchWatch(hit.item)
                                }
                            },
                        )
                    }
                }
                }
            }
        }
        }
    }
}

@Composable
private fun LauncherBackdrop(
    appRepo: AppRepository,
    app: AppItem?,
    watch: WatchNextItem?,
    vivid: Boolean,
) {
    val cs = MaterialTheme.colorScheme
    val surface = cs.surface
    val targetTint = (watch?.dominantColor ?: app?.dominantColor)?.let { Color(it) } ?: cs.primary
    val animatedTint by animateColorAsState(
        targetValue = targetTint,
        animationSpec = tween(durationMillis = 260),
        label = "backdropTint",
    )
    val backdrop = if (vivid && app != null && app.hasBanner) rememberAppBackdrop(appRepo, app) else null
    val tintAlpha = if (vivid) 0.30f else 0.16f

    // Single drawBehind pass: ZERO offscreen saveLayer FBOs and minimal Mali-G31 overdraw.
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                drawRect(surface)
                if (backdrop != null) {
                    drawImage(
                        image = backdrop,
                        dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                        alpha = 0.22f,
                        filterQuality = FilterQuality.Low,
                    )
                }
                val radius = size.maxDimension * 0.72f
                drawRect(
                    brush = Brush.radialGradient(
                        0f to animatedTint.copy(alpha = tintAlpha),
                        1f to Color.Transparent,
                        center = Offset(size.width * 0.28f, size.height * 0.16f),
                        radius = radius,
                    ),
                )
            },
    )
}

@Composable
private fun TopBarClock() {
    val time by produceState(LocalTime.now()) {
        while (true) {
            value = LocalTime.now()
            delay(15_000L)
        }
    }
    Text(
        text = time.format(DateTimeFormatter.ofPattern("HH:mm")),
        style = MaterialTheme.typography.titleLarge.flex(Axes(wght = 600f, wdth = 78f, rond = 60f)),
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(horizontal = 4.dp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TopBar(
    tab: LauncherTab,
    barFocus: Boolean,
    topActionFocus: Int,
    showClock: Boolean,
    systemSnapshot: SystemSnapshot,
    onTab: (LauncherTab) -> Unit,
    onProfile: () -> Unit,
    onSearch: () -> Unit,
    onPower: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 48.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // No logo on top-left: clean reactive tab pills aligned directly with content grid.
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LauncherTab.entries.forEach { t ->
                val sel = t == tab
                val bg by animateFloatAsState(if (sel) 1f else 0f, MaterialTheme.motionScheme.fastEffectsSpec(), label = "tabBg")
                Text(
                    text = t.label,
                    modifier = Modifier
                        .pressBounce(LocalPressPulse.current, sel && barFocus && topActionFocus == -1)
                        .focusEmphasis(sel && barFocus && topActionFocus == -1, 50.dp, 50.dp, 1.06f)
                        .seasonalSnowCap(
                            cornerInset = 14.dp,
                            maxHeight = 3.8.dp,
                            shedVersion = if (sel && barFocus && topActionFocus == -1) LocalPressPulse.current else 0,
                            seedBias = t.ordinal * 19 + 5,
                            catchChance = 0.50f,
                        )
                        .clip(RoundedCornerShape(50))
                        .background(cs.secondaryContainer.copy(alpha = bg))
                        .clickable { onTab(t) }
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    style = MaterialTheme.typography.titleMedium
                        .flex { copy(wdth = 92f) }
                        .reactive(sel) { copy(wght = 760f, wdth = 112f, rond = 100f) },
                    color = if (sel) cs.onSecondaryContainer else cs.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.weight(1f))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (systemSnapshot.isConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                contentDescription = systemSnapshot.networkLabel,
                tint = if (systemSnapshot.isConnected) cs.onSurfaceVariant else cs.error,
                modifier = Modifier.size(20.dp),
            )
            TopIconButton(Icons.Rounded.AccountCircle, "Profile", barFocus && topActionFocus == 0, onProfile)
            TopIconButton(Icons.Rounded.Search, "Search", barFocus && topActionFocus == 1, onSearch)
            if (showClock) {
                TopBarClock()
            }
            TopIconButton(Icons.Rounded.PowerSettingsNew, "System", barFocus && topActionFocus == 2, onPower)
        }
    }
}

@Composable
private fun TopIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    focused: Boolean,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .size(40.dp)
            .pressBounce(LocalPressPulse.current, focused)
            .focusEmphasis(focused, 20.dp, 20.dp, 1.1f)
            .clip(CircleShape)
            .background(if (focused) cs.secondaryContainer else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = if (focused) cs.onSecondaryContainer else cs.onSurfaceVariant, modifier = Modifier.size(22.dp))
    }
}
