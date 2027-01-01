package cc.xdan.materialtv.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.ReleaseInfo
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.TvPlatformHelper
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.ui.components.AccessibilityReminderOverlay
import cc.xdan.materialtv.ui.components.AppActionItem
import cc.xdan.materialtv.ui.components.AppActionsOverlay
import cc.xdan.materialtv.ui.components.MenuOverlay
import cc.xdan.materialtv.ui.components.OnboardingOverlay
import cc.xdan.materialtv.ui.components.OptionPickerOverlay
import cc.xdan.materialtv.ui.components.PickerOption
import cc.xdan.materialtv.ui.components.SearchHit
import cc.xdan.materialtv.ui.components.SearchOverlay
import cc.xdan.materialtv.ui.components.ShelfOrderOverlay
import cc.xdan.materialtv.ui.components.TextInputOverlay
import cc.xdan.materialtv.ui.components.UpdateOverlay
import cc.xdan.materialtv.ui.components.buildAppActions
import cc.xdan.materialtv.ui.settings.PalettePickerOverlay
import cc.xdan.materialtv.ui.settings.PalettePreviewSession
import cc.xdan.materialtv.ui.settings.accentNameFor
import cc.xdan.materialtv.ui.theme.SeasonalSnowPopupHost
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

enum class LauncherTab(val label: String) {
    HOME("Home"),
    APPS("Apps"),
    WIDGETS("Widgets"),
    SETTINGS("Settings"),
}

sealed interface Overlay {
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
    data class PalettePicker(val session: PalettePreviewSession) : Overlay
}

sealed interface RenameTarget {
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

internal val powerLabels = listOf(
    "Switch Profile",
    "TV Settings",
    "Network",
    "Display",
    "Default Home",
    "Refresh Apps",
)

@Composable
internal fun LauncherOverlayHost(
    overlays: List<Overlay>,
    context: Context,
    scope: CoroutineScope,
    appRepo: AppRepository,
    settingsStore: SettingsStore,
    settings: LauncherSettings,
    activePlatform: TvPlatform,
    accessibilityActive: Boolean,
    downloadingUpdate: Boolean,
    downloadProgress: Float,
    renameText: String,
    upperCase: Boolean,
    kr: Int,
    kc: Int,
    searchQuery: String,
    searchInResults: Boolean,
    searchResultIdx: Int,
    searchResults: List<SearchHit>,
    onDismissOverlay: (Overlay) -> Unit,
    onPaletteFocus: (Overlay.PalettePicker, Int) -> Unit,
    onPaletteCommit: (Overlay.PalettePicker, Int) -> Unit,
    onExecuteAppAction: (Overlay.AppActions, AppActionItem) -> Unit,
    onHandleOnboardingAction: (Overlay.Onboarding, Int) -> Unit,
    onStartUpdateDownload: (Overlay.Update) -> Unit,
    onPowerAction: (Int) -> Unit,
    onRenameKey: (Overlay.Rename, Int, Int, String) -> Unit,
    onSearchKey: (Int, Int, String) -> Unit,
    onSearchResultClick: (Overlay.Search, SearchHit) -> Unit,
) {
    overlays.forEach { overlay ->
        SeasonalSnowPopupHost(
            modifier = Modifier.fillMaxSize(),
            flakeCount = 20,
        ) {
            when (overlay) {
                is Overlay.AppActions -> {
                    val actions = buildAppActions(overlay.app, overlay.inFavouritesShelf)
                    AppActionsOverlay(
                        appRepo = appRepo,
                        app = overlay.app,
                        actions = actions,
                        focusIdx = overlay.focus,
                        onPick = { action -> onExecuteAppAction(overlay, action) },
                        onDismiss = { onDismissOverlay(overlay) },
                    )
                }
                is Overlay.ShelfOrder -> ShelfOrderOverlay(
                    shelfOrder = settings.shelfOrder,
                    hiddenShelves = settings.hiddenShelves,
                    focusIdx = overlay.focus,
                    onToggle = { id -> scope.launch { settingsStore.toggleShelfVisibility(id) } },
                    onDismiss = { onDismissOverlay(overlay) },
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
                    onAction = { onHandleOnboardingAction(overlay, it) },
                )
                is Overlay.Update -> UpdateOverlay(
                    release = overlay.release,
                    isDownloading = downloadingUpdate,
                    progress = downloadProgress,
                    focusIdx = overlay.focus,
                    onAction = { idx -> if (idx == 0) onStartUpdateDownload(overlay) else onDismissOverlay(overlay) },
                    onDismiss = { onDismissOverlay(overlay) },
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
                            else -> onDismissOverlay(overlay)
                        }
                    },
                    onDismiss = { onDismissOverlay(overlay) },
                )
                is Overlay.OptionPicker -> OptionPickerOverlay(
                    title = overlay.title,
                    options = overlay.options,
                    focusIdx = overlay.focus,
                    onPick = { idx ->
                        overlay.onSelect(idx)
                        onDismissOverlay(overlay)
                    },
                    onDismiss = { onDismissOverlay(overlay) },
                )
                is Overlay.PalettePicker -> PalettePickerOverlay(
                    session = overlay.session,
                    onFocusChoice = { idx -> onPaletteFocus(overlay, idx) },
                    onCommitChoice = { idx -> onPaletteCommit(overlay, idx) },
                    onDismiss = { onDismissOverlay(overlay) },
                )
                is Overlay.Power -> MenuOverlay(
                    title = "System",
                    items = powerLabels,
                    focusIdx = overlay.focus,
                    onPick = { idx ->
                        onDismissOverlay(overlay)
                        onPowerAction(idx)
                    },
                    onDismiss = { onDismissOverlay(overlay) },
                )
                is Overlay.Rename -> {
                    val keys = if (upperCase) {
                        keyboardRowsLower.map { r -> r.map { if (it.length == 1) it.uppercase() else it } }
                    } else keyboardRowsLower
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
                        onKeyClick = { r, c -> onRenameKey(overlay, r, c, keys[r][c]) },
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
                        onKeyClick = { r, c -> onSearchKey(r, c, keys[r][c]) },
                        onResultClick = { hit -> onSearchResultClick(overlay, hit) },
                    )
                }
            }
        }
    }
}
