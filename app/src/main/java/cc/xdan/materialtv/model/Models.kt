package cc.xdan.materialtv.model

import androidx.compose.runtime.Immutable
import java.time.LocalDate
import java.time.Month

object SeasonalSchedule {
    fun isSeasonalTouchesSeason(today: LocalDate = LocalDate.now()): Boolean =
        today.month == Month.DECEMBER

    fun seasonPeriod(today: LocalDate = LocalDate.now()): String =
        if (today.month == Month.DECEMBER) "${today.year}-dec" else "${today.year}-off"

    fun resolveSeasonalTouches(
        storedEnabled: Boolean?,
        storedPeriod: String?,
        today: LocalDate = LocalDate.now(),
    ): Boolean =
        if (storedPeriod == seasonPeriod(today) && storedEnabled != null) {
            storedEnabled
        } else {
            isSeasonalTouchesSeason(today)
        }
}

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    AMOLED("AMOLED"),
    LIGHT("Light"),
    SYSTEM("System"),
}

enum class PalettePreset(val label: String) {
    TONAL_SPOT("Tonal Spot"),
    VIBRANT("Vibrant"),
    EXPRESSIVE("Expressive"),
    NEUTRAL("Neutral"),
    FIDELITY("Fidelity"),
    MONOCHROME("Monochrome"),
}

enum class ClockStyle(val label: String) {
    EXPRESSIVE("Expressive Pill"),
    COMPACT("Compact"),
    MINIMAL("Minimal"),
}

enum class AppSortOrder(val label: String) {
    ALPHA("A–Z"),
    RECENT("Recently Used"),
    MOST_USED("Most Used"),
    FAVOURITES_FIRST("Favourites First"),
}

object AppCategoryOptions {
    const val AUTO = "Auto"
    const val VIDEO = "Video"
    const val GAME = "Game"
    const val MUSIC = "Music"
    const val UTILITY = "Utility"

    val all: List<Pair<String, String>> = listOf(
        AUTO to "Auto (detect)",
        VIDEO to "Streaming / Video",
        GAME to "Games",
        MUSIC to "Music & Audio",
        UTILITY to "Utilities & Apps",
    )

    fun displayName(category: String): String = when (category) {
        VIDEO -> "Streaming"
        GAME -> "Games"
        MUSIC -> "Music"
        UTILITY -> "Utilities"
        else -> category
    }
}

enum class BackdropIntensity(val label: String) {
    OFF("Off"),
    SUBTLE("Subtle"),
    VIVID("Vivid"),
}

enum class CardSize(val label: String, val scale: Float) {
    COMPACT("Compact", 0.88f),
    STANDARD("Standard", 1f),
    LARGE("Large", 1.14f),
}

enum class SpotlightMode(val label: String) {
    CONTINUE_WATCHING("Continue Watching"),
    APPS("Apps"),
    OFF("Off"),
}

enum class ShelfCardStyle(val label: String) {
    EXPAND_TO_BANNER("Icon → Banner"),
    ALWAYS_BANNER("Banner"),
    ALWAYS_SQUARE("Icon"),
}

enum class TvPlatform(val label: String) {
    GOOGLE_TV("Google TV"),
    ANDROID_TV("Android TV / Shield"),
    FIRE_TV("Fire TV"),
    OTHER("Other"),
}

enum class WatchNextStatus {
    AVAILABLE,
    EMPTY,
    PERMISSION_RESTRICTED,
}

enum class WidgetKind(val title: String) {
    CLOCK("Clock"),
    WEATHER("Weather"),
    NETWORK("Network"),
    STORAGE("Storage"),
    MEMORY("Memory"),
    PROFILE("Profile"),
}

object ShelfIds {
    const val CONTINUE_WATCHING = "continue_watching"
    const val FAVOURITES = "favourites"
    const val WIDGETS = "widgets"
    const val RECENT = "recent"
    const val GAMES = "games"
    const val VIDEO = "video"
    const val MUSIC = "music"
    const val TV_APPS = "tv_apps"
    const val OTHER_APPS = "other_apps"

    val defaultOrder: List<String> = listOf(
        CONTINUE_WATCHING,
        FAVOURITES,
        WIDGETS,
        RECENT,
        GAMES,
        VIDEO,
        MUSIC,
        TV_APPS,
        OTHER_APPS,
    )

    fun labelFor(id: String): String = when (id) {
        CONTINUE_WATCHING -> "Continue watching"
        FAVOURITES -> "Favourites"
        WIDGETS -> "Widgets"
        RECENT -> "Recent"
        GAMES -> "Games"
        VIDEO -> "Video"
        MUSIC -> "Music"
        TV_APPS -> "TV apps"
        OTHER_APPS -> "Other apps"
        else -> id
    }
}

@Immutable
data class AppItem(
    val packageName: String,
    val componentName: String,
    val label: String,
    val customLabel: String? = null,
    val isTvApp: Boolean = false,
    val isGame: Boolean = false,
    val category: String = "App",
    val customCategory: String? = null,
    val hasBanner: Boolean = false,
    val dominantColor: Int? = null,
    val lastLaunchedAt: Long? = null,
    val launchCount: Int = 0,
    val isFavourite: Boolean = false,
    val favouriteOrder: Int = Int.MAX_VALUE,
    val isSpotlightPinned: Boolean = false,
    val isHidden: Boolean = false,
) {
    val displayLabel: String get() = customLabel?.takeIf { it.isNotBlank() } ?: label
    val displayCategory: String get() = AppCategoryOptions.displayName(category)
}

@Immutable
data class WatchNextItem(
    val id: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val episodeTitle: String? = null,
    val description: String? = null,
    val posterUri: String? = null,
    val fallbackPosterUri: String? = null,
    val intentUri: String? = null,
    val playbackPositionMs: Long = 0L,
    val durationMs: Long = 0L,
    val lastEngagementMs: Long = 0L,
    val dominantColor: Int? = null,
    val isSample: Boolean = false,
) {
    val progressFraction: Float
        get() = if (durationMs > 0L) (playbackPositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f

    val remainingMinutes: Int?
        get() = if (durationMs > playbackPositionMs && durationMs > 0L) {
            ((durationMs - playbackPositionMs) / 60_000L).toInt().coerceAtLeast(1)
        } else null
}

@Immutable
data class PinnedAppWidget(
    val appWidgetId: Int,
    val label: String,
)

@Immutable
data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val palettePreset: PalettePreset = PalettePreset.EXPRESSIVE,
    val colorFromFocused: Boolean = false,
    val ambientFocusGlow: Boolean = true,
    val seedColorArgb: Long = 0xFFFF7854L,
    val backdropIntensity: BackdropIntensity = BackdropIntensity.SUBTLE,
    val reduceMotion: Boolean = false,
    val spotlightMode: SpotlightMode = SpotlightMode.CONTINUE_WATCHING,
    val shelfCardStyle: ShelfCardStyle = ShelfCardStyle.EXPAND_TO_BANNER,
    val cardSize: CardSize = CardSize.STANDARD,
    val showGreeting: Boolean = true,
    val userName: String = "",
    val showClock: Boolean = true,
    val clock24Hour: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.EXPRESSIVE,
    val appsSortOrder: AppSortOrder = AppSortOrder.ALPHA,
    val showHomeWidgets: Boolean = true,
    val pinnedHomeWidgets: Set<WidgetKind> = WidgetKind.entries.toSet(),
    val separateGames: Boolean = true,
    val groupByCategory: Boolean = false,
    val shelfOrder: List<String> = ShelfIds.defaultOrder,
    val hiddenShelves: Set<String> = emptySet(),
    val showContinueWatching: Boolean = true,
    val showSampleContinueWatching: Boolean = false,
    val weatherCity: String = "London",
    val overrideHomeEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val tvPlatform: TvPlatform? = null,
    val seasonalTouches: Boolean = SeasonalSchedule.isSeasonalTouchesSeason(),
)

val AccentPresets: List<Pair<String, Long>> = listOf(
    "Hearth Ember" to 0xFFFF7854L,
    "Forest" to 0xFF5CD67AL,
    "Ocean" to 0xFF66B2FFL,
    "Violet" to 0xFFC59BFFL,
    "Rose" to 0xFFFF6B8BL,
    "Amber" to 0xFFFFC857L,
    "Midnight Indigo" to 0xFF7B8EFFL,
    "Mint" to 0xFF7BD88FL,
    "Coral" to 0xFFFF8A75L,
    "Teal" to 0xFF5CE1E6L,
    "Lime" to 0xFFC7F464L,
)

@Immutable
data class SystemSnapshot(
    val networkLabel: String = "Offline",
    val isConnected: Boolean = false,
    val isWifi: Boolean = false,
    val isEthernet: Boolean = false,
    val bluetoothAudioConnected: Boolean = false,
    val audioOutputLabel: String? = null,
    val storageUsedGb: Float = 0f,
    val storageTotalGb: Float = 1f,
    val memoryUsedGb: Float = 0f,
    val memoryTotalGb: Float = 1f,
) {
    val storageFraction: Float get() = (storageUsedGb / storageTotalGb.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
    val memoryFraction: Float get() = (memoryUsedGb / memoryTotalGb.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
}

@Immutable
data class WeatherState(
    val city: String = "London",
    val temperatureC: Int? = null,
    val condition: String = "Unavailable",
    val windKmh: Int? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val updatedAtMs: Long = 0L,
)
