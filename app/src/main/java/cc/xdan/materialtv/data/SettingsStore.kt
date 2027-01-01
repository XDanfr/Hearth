package cc.xdan.materialtv.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cc.xdan.materialtv.model.AppSortOrder
import cc.xdan.materialtv.model.BackdropIntensity
import cc.xdan.materialtv.model.CardSize
import cc.xdan.materialtv.model.ClockStyle
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.PalettePreset
import cc.xdan.materialtv.model.PinnedAppWidget
import cc.xdan.materialtv.model.SeasonalSchedule
import cc.xdan.materialtv.model.ShelfCardStyle
import cc.xdan.materialtv.model.ShelfIds
import cc.xdan.materialtv.model.SpotlightMode
import cc.xdan.materialtv.model.ThemeMode
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.model.WidgetKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "material_tv_prefs")

data class UserAppMeta(
    val favourites: List<String> = emptyList(),
    val spotlightPins: Set<String> = emptySet(),
    val hiddenPackages: Set<String> = emptySet(),
    val customLabels: Map<String, String> = emptyMap(),
    val customCategories: Map<String, String> = emptyMap(),
    val lastLaunched: Map<String, Long> = emptyMap(),
    val launchCounts: Map<String, Int> = emptyMap(),
    val pinnedWidgets: List<PinnedAppWidget> = emptyList(),
)

data class PersistedState(
    val loaded: Boolean = false,
    val settings: LauncherSettings = LauncherSettings(),
    val appMeta: UserAppMeta = UserAppMeta(),
)

class SettingsStore(private val context: Context) {
    private val syncPrefs = context.getSharedPreferences(OVERRIDE_PREFS, Context.MODE_PRIVATE)

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PALETTE_PRESET = stringPreferencesKey("palette_preset")
        val COLOR_FROM_FOCUSED = booleanPreferencesKey("color_from_focused")
        val AMBIENT_FOCUS_GLOW = booleanPreferencesKey("ambient_focus_glow")
        val SEED_COLOR = longPreferencesKey("seed_color")
        val BACKDROP_INTENSITY = stringPreferencesKey("backdrop_intensity")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val SPOTLIGHT_MODE = stringPreferencesKey("spotlight_mode")
        val SHELF_CARD_STYLE = stringPreferencesKey("shelf_card_style")
        val CARD_SIZE = stringPreferencesKey("card_size")
        val SHOW_GREETING = booleanPreferencesKey("show_greeting")
        val USER_NAME = stringPreferencesKey("user_name")
        val SHOW_CLOCK = booleanPreferencesKey("show_clock")
        val CLOCK_24H = booleanPreferencesKey("clock_24h")
        val CLOCK_STYLE = stringPreferencesKey("clock_style")
        val APPS_SORT_ORDER = stringPreferencesKey("apps_sort_order")
        val SHOW_HOME_WIDGETS = booleanPreferencesKey("show_home_widgets")
        val PINNED_HOME_WIDGETS = stringPreferencesKey("pinned_home_widgets")
        val SEPARATE_GAMES = booleanPreferencesKey("separate_games")
        val GROUP_BY_CATEGORY = booleanPreferencesKey("group_by_category")
        val SHELF_ORDER = stringPreferencesKey("shelf_order")
        val HIDDEN_SHELVES = stringPreferencesKey("hidden_shelves")
        val SHOW_CONTINUE_WATCHING = booleanPreferencesKey("show_continue_watching")
        val SHOW_SAMPLE_CW = booleanPreferencesKey("show_sample_cw")
        val WEATHER_CITY = stringPreferencesKey("weather_city")
        val OVERRIDE_HOME = booleanPreferencesKey("override_home")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val TV_PLATFORM = stringPreferencesKey("tv_platform")
        val SEASONAL_TOUCHES = booleanPreferencesKey("seasonal_touches")
        val SEASONAL_TOUCHES_PERIOD = stringPreferencesKey("seasonal_touches_period")

        val FAVOURITES = stringPreferencesKey("favourites_order")
        val SPOTLIGHT_PINS = stringPreferencesKey("spotlight_pins")
        val HIDDEN_PKGS = stringPreferencesKey("hidden_pkgs")
        val CUSTOM_LABELS = stringPreferencesKey("custom_labels")
        val CUSTOM_CATEGORIES = stringPreferencesKey("custom_categories")
        val LAST_LAUNCHED = stringPreferencesKey("last_launched")
        val LAUNCH_COUNTS = stringPreferencesKey("launch_counts")
        val PINNED_WIDGETS = stringPreferencesKey("pinned_widgets")
    }

    val state: Flow<PersistedState> = context.dataStore.data.map { p ->
        val settings = readSettings(p)
        syncPrefs.edit().putBoolean(KEY_OVERRIDE_ENABLED, settings.overrideHomeEnabled).apply()
        val appMeta = UserAppMeta(
            favourites = decodeList(p[Keys.FAVOURITES]),
            spotlightPins = decodeList(p[Keys.SPOTLIGHT_PINS]).toSet(),
            hiddenPackages = decodeList(p[Keys.HIDDEN_PKGS]).toSet(),
            customLabels = decodeMap(p[Keys.CUSTOM_LABELS]),
            customCategories = decodeMap(p[Keys.CUSTOM_CATEGORIES]),
            lastLaunched = decodeMap(p[Keys.LAST_LAUNCHED]).mapNotNull { (k, v) -> v.toLongOrNull()?.let { k to it } }.toMap(),
            launchCounts = decodeMap(p[Keys.LAUNCH_COUNTS]).mapNotNull { (k, v) -> v.toIntOrNull()?.let { k to it } }.toMap(),
            pinnedWidgets = decodeMap(p[Keys.PINNED_WIDGETS]).mapNotNull { (k, v) -> k.toIntOrNull()?.let { PinnedAppWidget(it, v) } },
        )
        PersistedState(loaded = true, settings = settings, appMeta = appMeta)
    }

    private fun readSettings(p: Preferences, today: LocalDate = LocalDate.now()): LauncherSettings {
        val rawOrder = decodeList(p[Keys.SHELF_ORDER])
        val order = if (rawOrder.isEmpty()) ShelfIds.defaultOrder else {
            (rawOrder + ShelfIds.defaultOrder.filter { it !in rawOrder }).distinct()
        }
        return LauncherSettings(
            themeMode = p[Keys.THEME_MODE]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK,
            palettePreset = p[Keys.PALETTE_PRESET]?.let { runCatching { PalettePreset.valueOf(it) }.getOrNull() } ?: PalettePreset.EXPRESSIVE,
            colorFromFocused = p[Keys.COLOR_FROM_FOCUSED] ?: false,
            ambientFocusGlow = p[Keys.AMBIENT_FOCUS_GLOW] ?: true,
            seedColorArgb = p[Keys.SEED_COLOR] ?: 0xFFFF7854L,
            backdropIntensity = p[Keys.BACKDROP_INTENSITY]?.let { runCatching { BackdropIntensity.valueOf(it) }.getOrNull() } ?: BackdropIntensity.SUBTLE,
            reduceMotion = p[Keys.REDUCE_MOTION] ?: false,
            spotlightMode = p[Keys.SPOTLIGHT_MODE]?.let { runCatching { SpotlightMode.valueOf(it) }.getOrNull() } ?: SpotlightMode.CONTINUE_WATCHING,
            shelfCardStyle = p[Keys.SHELF_CARD_STYLE]?.let { runCatching { ShelfCardStyle.valueOf(it) }.getOrNull() } ?: ShelfCardStyle.EXPAND_TO_BANNER,
            cardSize = p[Keys.CARD_SIZE]?.let { runCatching { CardSize.valueOf(it) }.getOrNull() } ?: CardSize.STANDARD,
            showGreeting = p[Keys.SHOW_GREETING] ?: true,
            userName = p[Keys.USER_NAME] ?: "",
            showClock = p[Keys.SHOW_CLOCK] ?: true,
            clock24Hour = p[Keys.CLOCK_24H] ?: true,
            clockStyle = p[Keys.CLOCK_STYLE]?.let { runCatching { ClockStyle.valueOf(it) }.getOrNull() } ?: ClockStyle.EXPRESSIVE,
            appsSortOrder = p[Keys.APPS_SORT_ORDER]?.let { runCatching { AppSortOrder.valueOf(it) }.getOrNull() } ?: AppSortOrder.ALPHA,
            showHomeWidgets = p[Keys.SHOW_HOME_WIDGETS] ?: true,
            pinnedHomeWidgets = p[Keys.PINNED_HOME_WIDGETS]?.let { raw ->
                if (raw == EMPTY_SENTINEL) {
                    emptySet()
                } else {
                    decodeList(raw).mapNotNull { runCatching { WidgetKind.valueOf(it) }.getOrNull() }.toSet()
                }
            } ?: WidgetKind.entries.toSet(),
            separateGames = p[Keys.SEPARATE_GAMES] ?: true,
            groupByCategory = p[Keys.GROUP_BY_CATEGORY] ?: false,
            shelfOrder = order,
            hiddenShelves = decodeList(p[Keys.HIDDEN_SHELVES]).toSet(),
            showContinueWatching = p[Keys.SHOW_CONTINUE_WATCHING] ?: true,
            showSampleContinueWatching = p[Keys.SHOW_SAMPLE_CW] ?: false,
            weatherCity = p[Keys.WEATHER_CITY] ?: "London",
            overrideHomeEnabled = p[Keys.OVERRIDE_HOME] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_DONE] ?: false,
            tvPlatform = p[Keys.TV_PLATFORM]?.let { runCatching { TvPlatform.valueOf(it) }.getOrNull() },
            seasonalTouches = SeasonalSchedule.resolveSeasonalTouches(
                storedEnabled = p[Keys.SEASONAL_TOUCHES],
                storedPeriod = p[Keys.SEASONAL_TOUCHES_PERIOD],
                today = today,
            ),
        )
    }

    suspend fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        context.dataStore.edit { p ->
            val today = LocalDate.now()
            val prev = readSettings(p, today)
            val next = transform(prev)
            p[Keys.THEME_MODE] = next.themeMode.name
            p[Keys.PALETTE_PRESET] = next.palettePreset.name
            p[Keys.COLOR_FROM_FOCUSED] = next.colorFromFocused
            p[Keys.AMBIENT_FOCUS_GLOW] = next.ambientFocusGlow
            p[Keys.SEED_COLOR] = next.seedColorArgb
            p[Keys.BACKDROP_INTENSITY] = next.backdropIntensity.name
            p[Keys.REDUCE_MOTION] = next.reduceMotion
            p[Keys.SPOTLIGHT_MODE] = next.spotlightMode.name
            p[Keys.SHELF_CARD_STYLE] = next.shelfCardStyle.name
            p[Keys.CARD_SIZE] = next.cardSize.name
            p[Keys.SHOW_GREETING] = next.showGreeting
            p[Keys.USER_NAME] = next.userName
            p[Keys.SHOW_CLOCK] = next.showClock
            p[Keys.CLOCK_24H] = next.clock24Hour
            p[Keys.CLOCK_STYLE] = next.clockStyle.name
            p[Keys.APPS_SORT_ORDER] = next.appsSortOrder.name
            p[Keys.SHOW_HOME_WIDGETS] = next.showHomeWidgets
            p[Keys.PINNED_HOME_WIDGETS] = if (next.pinnedHomeWidgets.isEmpty()) {
                EMPTY_SENTINEL
            } else {
                encodeList(next.pinnedHomeWidgets.map { it.name })
            }
            p[Keys.SEPARATE_GAMES] = next.separateGames
            p[Keys.GROUP_BY_CATEGORY] = next.groupByCategory
            p[Keys.SHELF_ORDER] = encodeList(next.shelfOrder)
            p[Keys.HIDDEN_SHELVES] = encodeList(next.hiddenShelves.toList())
            p[Keys.SHOW_CONTINUE_WATCHING] = next.showContinueWatching
            p[Keys.SHOW_SAMPLE_CW] = next.showSampleContinueWatching
            p[Keys.WEATHER_CITY] = next.weatherCity
            p[Keys.OVERRIDE_HOME] = next.overrideHomeEnabled
            p[Keys.ONBOARDING_DONE] = next.onboardingCompleted
            if (next.tvPlatform != null) p[Keys.TV_PLATFORM] = next.tvPlatform.name else p.remove(Keys.TV_PLATFORM)
            if (next.seasonalTouches != prev.seasonalTouches) {
                p[Keys.SEASONAL_TOUCHES] = next.seasonalTouches
                p[Keys.SEASONAL_TOUCHES_PERIOD] = SeasonalSchedule.seasonPeriod(today)
            }
            syncPrefs.edit().putBoolean(KEY_OVERRIDE_ENABLED, next.overrideHomeEnabled).apply()
        }
    }

    suspend fun moveShelf(shelfId: String, delta: Int) {
        updateSettings { s ->
            val list = s.shelfOrder.toMutableList()
            val idx = list.indexOf(shelfId)
            if (idx < 0) return@updateSettings s
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@updateSettings s
            list.removeAt(idx)
            list.add(target, shelfId)
            s.copy(shelfOrder = list)
        }
    }

    suspend fun toggleShelfVisibility(shelfId: String) {
        updateSettings { s ->
            val next = if (shelfId in s.hiddenShelves) s.hiddenShelves - shelfId else s.hiddenShelves + shelfId
            s.copy(hiddenShelves = next)
        }
    }

    suspend fun togglePinnedHomeWidget(kind: WidgetKind) {
        updateSettings { s ->
            val next = if (kind in s.pinnedHomeWidgets) s.pinnedHomeWidgets - kind else s.pinnedHomeWidgets + kind
            s.copy(pinnedHomeWidgets = next)
        }
    }

    suspend fun toggleFavourite(pkg: String) {
        context.dataStore.edit { p ->
            val list = decodeList(p[Keys.FAVOURITES]).toMutableList()
            if (pkg in list) list.remove(pkg) else list.add(pkg)
            p[Keys.FAVOURITES] = encodeList(list)
        }
    }

    suspend fun moveFavourite(pkg: String, delta: Int) {
        context.dataStore.edit { p ->
            val list = decodeList(p[Keys.FAVOURITES]).toMutableList()
            val idx = list.indexOf(pkg)
            if (idx < 0) return@edit
            val target = (idx + delta).coerceIn(0, list.lastIndex)
            if (target == idx) return@edit
            list.removeAt(idx)
            list.add(target, pkg)
            p[Keys.FAVOURITES] = encodeList(list)
        }
    }

    suspend fun toggleSpotlightPin(pkg: String) {
        context.dataStore.edit { p ->
            val list = decodeList(p[Keys.SPOTLIGHT_PINS]).toMutableList()
            if (pkg in list) list.remove(pkg) else list.add(0, pkg)
            p[Keys.SPOTLIGHT_PINS] = encodeList(list)
        }
    }

    suspend fun toggleHidden(pkg: String) {
        context.dataStore.edit { p ->
            val set = decodeList(p[Keys.HIDDEN_PKGS]).toMutableSet()
            if (pkg in set) set.remove(pkg) else set.add(pkg)
            p[Keys.HIDDEN_PKGS] = encodeList(set.toList())
        }
    }

    suspend fun setCustomLabel(pkg: String, label: String?) {
        context.dataStore.edit { p ->
            val map = decodeMap(p[Keys.CUSTOM_LABELS]).toMutableMap()
            if (label.isNullOrBlank()) map.remove(pkg) else map[pkg] = label.trim()
            p[Keys.CUSTOM_LABELS] = encodeMap(map)
        }
    }

    suspend fun setCustomCategory(pkg: String, category: String?) {
        context.dataStore.edit { p ->
            val map = decodeMap(p[Keys.CUSTOM_CATEGORIES]).toMutableMap()
            if (category.isNullOrBlank() || category == cc.xdan.materialtv.model.AppCategoryOptions.AUTO) {
                map.remove(pkg)
            } else {
                map[pkg] = category
            }
            p[Keys.CUSTOM_CATEGORIES] = encodeMap(map)
        }
    }

    suspend fun recordLaunch(pkg: String, nowMs: Long = System.currentTimeMillis()) {
        context.dataStore.edit { p ->
            val times = decodeMap(p[Keys.LAST_LAUNCHED]).toMutableMap()
            times[pkg] = nowMs.toString()
            p[Keys.LAST_LAUNCHED] = encodeMap(times)

            val counts = decodeMap(p[Keys.LAUNCH_COUNTS]).toMutableMap()
            counts[pkg] = ((counts[pkg]?.toIntOrNull() ?: 0) + 1).toString()
            p[Keys.LAUNCH_COUNTS] = encodeMap(counts)
        }
    }

    suspend fun addPinnedWidget(widget: PinnedAppWidget) {
        context.dataStore.edit { p ->
            val map = decodeMap(p[Keys.PINNED_WIDGETS]).toMutableMap()
            map[widget.appWidgetId.toString()] = widget.label
            p[Keys.PINNED_WIDGETS] = encodeMap(map)
        }
    }

    suspend fun removePinnedWidget(appWidgetId: Int) {
        context.dataStore.edit { p ->
            val map = decodeMap(p[Keys.PINNED_WIDGETS]).toMutableMap()
            map.remove(appWidgetId.toString())
            p[Keys.PINNED_WIDGETS] = encodeMap(map)
        }
    }

    private fun encodeList(items: List<String>): String =
        items.filter { it.isNotBlank() }.joinToString(SEP_ITEM)

    private fun decodeList(raw: String?): List<String> =
        if (raw.isNullOrBlank()) emptyList() else raw.split(SEP_ITEM).filter { it.isNotBlank() }

    private fun encodeMap(map: Map<String, String>): String =
        map.entries.joinToString(SEP_ITEM) { "${it.key.replace(SEP_KV, " ")}$SEP_KV${it.value.replace(SEP_ITEM, " ")}" }

    private fun decodeMap(raw: String?): Map<String, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return buildMap {
            raw.split(SEP_ITEM).forEach { entry ->
                val idx = entry.indexOf(SEP_KV)
                if (idx > 0) {
                    put(entry.substring(0, idx), entry.substring(idx + SEP_KV.length))
                }
            }
        }
    }

    companion object {
        const val OVERRIDE_PREFS = "material_tv_override"
        const val KEY_OVERRIDE_ENABLED = "override_home_enabled"
        private const val SEP_ITEM = "\u001E"
        private const val SEP_KV = "\u001F"
        private const val EMPTY_SENTINEL = "__EMPTY__"
    }
}
