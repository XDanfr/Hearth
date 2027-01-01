package cc.xdan.materialtv.ui.settings

import android.content.Context
import android.widget.Toast
import cc.xdan.materialtv.data.ReleaseInfo
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.TvPlatformHelper
import cc.xdan.materialtv.model.AccentPresets
import cc.xdan.materialtv.model.AppSortOrder
import cc.xdan.materialtv.model.BackdropIntensity
import cc.xdan.materialtv.model.CardSize
import cc.xdan.materialtv.model.ClockStyle
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.PalettePreset
import cc.xdan.materialtv.model.ShelfCardStyle
import cc.xdan.materialtv.model.SpotlightMode
import cc.xdan.materialtv.model.ThemeMode
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.ui.Overlay
import cc.xdan.materialtv.ui.RenameTarget
import cc.xdan.materialtv.ui.components.FeedbackMessage
import cc.xdan.materialtv.ui.components.FeedbackMessages
import cc.xdan.materialtv.ui.components.PickerOption
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Builds the structured list of Settings entries cleanly decoupled from LauncherScreen.
 */
internal fun buildSettingEntries(
    context: Context,
    scope: CoroutineScope,
    settingsStore: SettingsStore,
    settings: LauncherSettings,
    accessibilityActive: Boolean,
    activePlatform: TvPlatform,
    currentVersion: String,
    checkingUpdate: Boolean,
    availableUpdate: ReleaseInfo?,
    onPushOverlay: (Overlay) -> Unit,
    onOpenPalettePicker: () -> Unit,
    onShowFeedback: (FeedbackMessage) -> Unit,
    onOpenRename: (RenameTarget, String) -> Unit,
    onSwitchProfile: () -> Unit,
    onRescanApps: () -> Unit,
    onCheckUpdates: () -> Unit,
): List<SettingEntry> = listOf(
    // Appearance
    SettingEntry("Appearance", "Theme mode", settings.themeMode.label, onActivate = {
        val list = ThemeMode.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Theme mode",
                options = list.map { PickerOption(it.label, selected = it == settings.themeMode) },
                focus = settings.themeMode.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(themeMode = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = ThemeMode.entries
        scope.launch { settingsStore.updateSettings { it.copy(themeMode = list[(it.themeMode.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry("Appearance", "Palette style", settings.palettePreset.label, onActivate = {
        val list = PalettePreset.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Palette style",
                options = list.map { PickerOption(it.label, selected = it == settings.palettePreset) },
                focus = settings.palettePreset.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(palettePreset = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = PalettePreset.entries
        scope.launch { settingsStore.updateSettings { it.copy(palettePreset = list[(it.palettePreset.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry(
        section = "Appearance",
        title = "Accent color",
        valueText = if (settings.colorFromFocused) "Dynamic Colour" else accentNameFor(settings.seedColorArgb),
        swatchArgb = if (settings.colorFromFocused) null else settings.seedColorArgb,
        onActivate = onOpenPalettePicker,
        onStep = { d ->
            val idx = AccentPresets.indexOfFirst { it.second == settings.seedColorArgb }.coerceAtLeast(0)
            val (nextName, nextArgb) = AccentPresets[(idx + d + AccentPresets.size) % AccentPresets.size]
            scope.launch { settingsStore.updateSettings { it.copy(colorFromFocused = false, seedColorArgb = nextArgb) } }
            onShowFeedback(FeedbackMessages.paletteChanged(nextName, isDynamic = false))
        },
    ),
    SettingEntry("Appearance", "Ambient focus glow", if (settings.ambientFocusGlow) "On" else "Off", onActivate = {
        scope.launch { settingsStore.updateSettings { it.copy(ambientFocusGlow = !it.ambientFocusGlow) } }
    }),
    SettingEntry("Appearance", "Dynamic theme from focus", if (settings.colorFromFocused) "On" else "Off", onActivate = {
        val next = !settings.colorFromFocused
        scope.launch { settingsStore.updateSettings { it.copy(colorFromFocused = next) } }
        onShowFeedback(
            FeedbackMessages.paletteChanged(
                paletteName = if (next) "Dynamic Colour" else accentNameFor(settings.seedColorArgb),
                isDynamic = next,
            ),
        )
    }),
    SettingEntry("Appearance", "Backdrop", settings.backdropIntensity.label, onActivate = {
        val list = BackdropIntensity.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Backdrop",
                options = list.map { PickerOption(it.label, selected = it == settings.backdropIntensity) },
                focus = settings.backdropIntensity.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(backdropIntensity = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = BackdropIntensity.entries
        scope.launch { settingsStore.updateSettings { it.copy(backdropIntensity = list[(it.backdropIntensity.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry("Appearance", "Reduce motion", if (settings.reduceMotion) "On" else "Off", onActivate = {
        scope.launch { settingsStore.updateSettings { it.copy(reduceMotion = !it.reduceMotion) } }
    }),
    SettingEntry(
        section = "Appearance",
        title = "Seasonal touches",
        valueText = if (settings.seasonalTouches) "On" else "Off",
        subtitle = "On in December · Toggle anytime",
        onActivate = {
            scope.launch { settingsStore.updateSettings { it.copy(seasonalTouches = !it.seasonalTouches) } }
        },
    ),

    // Home & Layout
    SettingEntry("Home & Layout", "Top spotlight", settings.spotlightMode.label, onActivate = {
        val list = SpotlightMode.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Top spotlight",
                options = list.map { PickerOption(it.label, selected = it == settings.spotlightMode) },
                focus = settings.spotlightMode.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = SpotlightMode.entries
        scope.launch { settingsStore.updateSettings { it.copy(spotlightMode = list[(it.spotlightMode.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry("Home & Layout", "Shelf card style", settings.shelfCardStyle.label, onActivate = {
        val list = ShelfCardStyle.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Shelf card style",
                options = list.map { PickerOption(it.label, selected = it == settings.shelfCardStyle) },
                focus = settings.shelfCardStyle.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(shelfCardStyle = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = ShelfCardStyle.entries
        scope.launch { settingsStore.updateSettings { it.copy(shelfCardStyle = list[(it.shelfCardStyle.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry("Home & Layout", "Card size", settings.cardSize.label, onActivate = {
        val list = CardSize.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Card size",
                options = list.map { PickerOption(it.label, selected = it == settings.cardSize) },
                focus = settings.cardSize.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(cardSize = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = CardSize.entries
        scope.launch { settingsStore.updateSettings { it.copy(cardSize = list[(it.cardSize.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry("Home & Layout", "Shelf order & visibility", "Customize", onActivate = {
        onPushOverlay(Overlay.ShelfOrder())
    }),
    SettingEntry("Home & Layout", "Greeting", if (settings.showGreeting) "On" else "Off", onActivate = {
        scope.launch { settingsStore.updateSettings { it.copy(showGreeting = !it.showGreeting) } }
    }),
    SettingEntry("Home & Layout", "Name", settings.userName.ifBlank { "None" }, onActivate = {
        onOpenRename(RenameTarget.UserName, settings.userName)
    }),
    SettingEntry("Home & Layout", "Top-bar clock", if (settings.showClock) "On" else "Off", onActivate = {
        scope.launch { settingsStore.updateSettings { it.copy(showClock = !it.showClock) } }
    }),
    SettingEntry("Home & Layout", "Clock style", settings.clockStyle.label, onActivate = {
        val list = ClockStyle.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Clock & status style",
                options = list.map { PickerOption(it.label, selected = it == settings.clockStyle) },
                focus = settings.clockStyle.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(clockStyle = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = ClockStyle.entries
        scope.launch { settingsStore.updateSettings { it.copy(clockStyle = list[(it.clockStyle.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry("Home & Layout", "24-hour clock", if (settings.clock24Hour) "24h" else "12h", onActivate = {
        scope.launch { settingsStore.updateSettings { it.copy(clock24Hour = !it.clock24Hour) } }
    }),
    SettingEntry("Home & Layout", "Widgets shelf", if (settings.showHomeWidgets) "On" else "Off", onActivate = {
        scope.launch { settingsStore.updateSettings { it.copy(showHomeWidgets = !it.showHomeWidgets) } }
    }),

    // Apps & Categories
    SettingEntry("Apps & Categories", "Apps sort order", settings.appsSortOrder.label, onActivate = {
        val list = AppSortOrder.entries
        onPushOverlay(
            Overlay.OptionPicker(
                title = "Apps sort order",
                options = list.map { PickerOption(it.label, selected = it == settings.appsSortOrder) },
                focus = settings.appsSortOrder.ordinal,
                onSelect = { idx ->
                    val picked = list.getOrNull(idx) ?: return@OptionPicker
                    scope.launch { settingsStore.updateSettings { it.copy(appsSortOrder = picked) } }
                },
            ),
        )
    }, onStep = { d ->
        val list = AppSortOrder.entries
        scope.launch { settingsStore.updateSettings { it.copy(appsSortOrder = list[(it.appsSortOrder.ordinal + d + list.size) % list.size]) } }
    }),
    SettingEntry("Apps & Categories", "Separate Games shelf", if (settings.separateGames) "On" else "Off", onActivate = {
        scope.launch { settingsStore.updateSettings { it.copy(separateGames = !it.separateGames) } }
    }),
    SettingEntry("Apps & Categories", "Group apps by category", if (settings.groupByCategory) "On" else "Off", onActivate = {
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
    SettingEntry(
        "TV & Default Home",
        "Home override (Accessibility)",
        if (settings.overrideHomeEnabled && accessibilityActive) "Active"
        else if (settings.overrideHomeEnabled) "Needs Access"
        else "Off",
        onActivate = {
            scope.launch {
                val next = !settings.overrideHomeEnabled
                settingsStore.updateSettings { it.copy(overrideHomeEnabled = next) }
                if (next && !TvPlatformHelper.isAccessibilityOverrideActive(context)) {
                    TvPlatformHelper.openAccessibilitySettings(context)
                }
            }
        },
    ),
    SettingEntry("TV & Default Home", "TV Setup", activePlatform.label, onActivate = {
        onPushOverlay(Overlay.Onboarding(step = 0, focus = 0))
    }),
    SettingEntry("TV & Default Home", "Switch Profile", "Open", onActivate = onSwitchProfile),
    SettingEntry("TV & Default Home", "Default Home selector", "Open", onActivate = { TvPlatformHelper.openHomeSettings(context) }),
    SettingEntry("TV & Default Home", "Weather city", settings.weatherCity, onActivate = {
        onOpenRename(RenameTarget.WeatherCity, settings.weatherCity)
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
            availableUpdate != null -> availableUpdate.tagName
            else -> "v$currentVersion"
        },
        onActivate = {
            if (availableUpdate != null) onPushOverlay(Overlay.Update(availableUpdate)) else onCheckUpdates()
        },
    ),
)
