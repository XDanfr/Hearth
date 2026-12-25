package cc.xdan.materialtv.ui

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.TvPlatformHelper
import cc.xdan.materialtv.data.UserAppMeta
import cc.xdan.materialtv.data.WatchNextRepository
import cc.xdan.materialtv.data.WeatherRepository
import cc.xdan.materialtv.input.TvInputBus
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.BackdropIntensity
import cc.xdan.materialtv.model.LauncherSettings
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WatchNextStatus
import cc.xdan.materialtv.ui.apps.AppsTab
import cc.xdan.materialtv.ui.components.AccessibilityReminderOverlay
import cc.xdan.materialtv.ui.components.LocalPressPulse
import cc.xdan.materialtv.ui.components.MenuOverlay
import cc.xdan.materialtv.ui.components.OnboardingOverlay
import cc.xdan.materialtv.ui.components.OptionPickerOverlay
import cc.xdan.materialtv.ui.components.SearchOverlay
import cc.xdan.materialtv.ui.components.ShelfOrderOverlay
import cc.xdan.materialtv.ui.components.TextInputOverlay
import cc.xdan.materialtv.ui.components.UpdateOverlay
import cc.xdan.materialtv.ui.components.focusEmphasis
import cc.xdan.materialtv.ui.components.pressBounce
import cc.xdan.materialtv.ui.components.rememberAppBackdrop
import cc.xdan.materialtv.ui.home.HomeTab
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
import cc.xdan.materialtv.ui.widgets.WidgetsTab
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter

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
    val coordinator = rememberLauncherCoordinator(
        appRepo = appRepo,
        watchNextRepo = watchNextRepo,
        settingsStore = settingsStore,
        weatherRepo = weatherRepo,
        inputBus = inputBus,
        apps = apps,
        watchNext = watchNext,
        settings = settings,
        settingsLoaded = settingsLoaded,
        appMeta = appMeta,
        onRescanApps = onRescanApps,
        onRefreshSystem = onRefreshSystem,
        onAddAppWidget = onAddAppWidget,
        onRemoveAppWidget = onRemoveAppWidget,
    )

    val focusedHomeApp = coordinator.focusedHomeApp
    val focusedHomeWatch = coordinator.focusedHomeWatch
    ArtworkSeedEffect(focusedHomeWatch?.dominantColor ?: focusedHomeApp?.dominantColor)

    val updateCoordinator = coordinator.updateCoordinator
    val settingEntries = remember(
        settings,
        coordinator.accessibilityActive,
        coordinator.activePlatform,
        updateCoordinator.checkingUpdate,
        updateCoordinator.availableUpdate,
    ) {
        coordinator.buildSettingEntries(
            currentSettings = settings,
            isAccessibilityActive = coordinator.accessibilityActive,
            platform = coordinator.activePlatform,
            isCheckingUpdate = updateCoordinator.checkingUpdate,
            availableUpdate = updateCoordinator.availableUpdate,
        )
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

    val contentActive = !coordinator.barFocus && coordinator.overlays.isEmpty()

    CompositionLocalProvider(LocalPressPulse provides coordinator.pressPulse) {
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
                        tab = coordinator.tab,
                        barFocus = coordinator.barFocus,
                        topActionFocus = coordinator.topActionFocus,
                        showClock = settings.showClock,
                        systemSnapshot = systemSnapshot,
                        onTab = coordinator::onTabSelected,
                        onProfile = coordinator::switchProfile,
                        onSearch = coordinator::openSearchOverlay,
                        onPower = coordinator::openPowerOverlay,
                    )

                    val motion = MaterialTheme.motionScheme
                    AnimatedContent(
                        targetState = coordinator.tab,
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
                                shelves = coordinator.shelves,
                                spotlight = coordinator.spotlight,
                                row = coordinator.row,
                                cols = coordinator.cols,
                                spotIdx = coordinator.spotIdx,
                                contentFocus = contentActive,
                                settings = settings,
                                systemSnapshot = systemSnapshot,
                                weather = coordinator.weather,
                                onSpotClick = coordinator::onSpotClick,
                                onShelfItemClick = coordinator::onShelfItemClick,
                            )
                            LauncherTab.APPS -> AppsTab(
                                appRepo = appRepo,
                                filters = coordinator.filters,
                                filterIdx = coordinator.filterIdx,
                                filterRowFocus = coordinator.filterRowFocus,
                                filterFocusIdx = coordinator.filterFocusIdx,
                                apps = coordinator.filteredApps,
                                gridIdx = coordinator.gridIdx,
                                active = contentActive,
                                onCols = coordinator::onFilterGridCols,
                                onFilterClick = coordinator::onFilterClick,
                                onAppClick = coordinator::onAppClick,
                            )
                            LauncherTab.WIDGETS -> WidgetsTab(
                                focusIndex = coordinator.widgetFocusIdx,
                                active = contentActive,
                                systemSnapshot = systemSnapshot,
                                weather = coordinator.weather,
                                userName = settings.userName,
                                pinnedWidgets = appMeta.pinnedWidgets,
                                appWidgetHost = appWidgetHost,
                                appWidgetManager = appWidgetManager,
                                onFocusIndex = coordinator::onWidgetFocusIndex,
                                onAction = coordinator::handleWidgetAction,
                            )
                            LauncherTab.SETTINGS -> SettingsTab(
                                entries = settingEntries,
                                focusIdx = coordinator.settingFocusIdx,
                                active = contentActive,
                                watchNextStatus = watchNextStatus,
                                onSelect = coordinator::onSettingSelect,
                            )
                        }
                    }
                }

                if (settings.seasonalTouches) {
                    SeasonalSnowOverlay(flakeCount = 42)
                }

                LauncherOverlays(
                    coordinator = coordinator,
                    appRepo = appRepo,
                    settings = settings,
                    detectedSummary = TvPlatformHelper.detectedSummary(context, settings.tvPlatform),
                )
            }
        }
    }
}

@Composable
private fun LauncherOverlays(
    coordinator: LauncherCoordinator,
    appRepo: AppRepository,
    settings: LauncherSettings,
    detectedSummary: String,
) {
    val updateCoordinator = coordinator.updateCoordinator
    coordinator.overlays.forEach { overlay ->
        SeasonalSnowPopupHost(
            modifier = Modifier.fillMaxSize(),
            flakeCount = 20,
        ) {
            when (overlay) {
                is Overlay.AppActions -> MenuOverlay(
                    title = overlay.app.displayLabel,
                    subtitle = overlay.app.category,
                    items = coordinator.buildAppActionLabels(overlay),
                    focusIdx = overlay.focus,
                    onPick = { coordinator.executeAppAction(overlay, it) },
                    onDismiss = { coordinator.dismissOverlay(overlay) },
                )
                is Overlay.ShelfOrder -> ShelfOrderOverlay(
                    shelfOrder = settings.shelfOrder,
                    hiddenShelves = settings.hiddenShelves,
                    focusIdx = overlay.focus,
                    onToggle = coordinator::handleShelfToggle,
                    onDismiss = { coordinator.dismissOverlay(overlay) },
                )
                is Overlay.Onboarding -> OnboardingOverlay(
                    step = overlay.step,
                    userName = settings.userName,
                    selectedPlatform = coordinator.activePlatform,
                    detectedSummary = detectedSummary,
                    themeLabel = if (settings.colorFromFocused) "Dynamic" else accentNameFor(settings.seedColorArgb),
                    themeSwatchArgb = if (settings.colorFromFocused) null else settings.seedColorArgb,
                    themeMode = settings.themeMode,
                    seasonalTouches = settings.seasonalTouches,
                    spotlightMode = settings.spotlightMode,
                    separateGames = settings.separateGames,
                    weatherCity = settings.weatherCity,
                    accessibilityActive = coordinator.accessibilityActive,
                    focusIdx = overlay.focus,
                    onAction = { coordinator.handleOnboardingAction(overlay, it) },
                )
                is Overlay.Update -> UpdateOverlay(
                    release = overlay.release,
                    isDownloading = updateCoordinator.downloadingUpdate,
                    progress = updateCoordinator.downloadProgress,
                    focusIdx = overlay.focus,
                    onAction = { idx -> coordinator.handleUpdateAction(overlay, idx) },
                    onDismiss = { coordinator.dismissOverlay(overlay) },
                )
                is Overlay.AccessibilityReminder -> AccessibilityReminderOverlay(
                    platform = coordinator.activePlatform,
                    focusIdx = overlay.focus,
                    onAction = { idx -> coordinator.handleAccessibilityReminderAction(overlay, idx) },
                    onDismiss = { coordinator.dismissOverlay(overlay) },
                )
                is Overlay.OptionPicker -> OptionPickerOverlay(
                    title = overlay.title,
                    options = overlay.options,
                    focusIdx = overlay.focus,
                    onPick = { idx -> coordinator.handleOptionPickerPick(overlay, idx) },
                    onDismiss = { coordinator.dismissOverlay(overlay) },
                )
                is Overlay.Power -> MenuOverlay(
                    title = "System",
                    items = coordinator.powerLabels,
                    focusIdx = overlay.focus,
                    onPick = { idx -> coordinator.handlePowerPick(overlay, idx) },
                    onDismiss = { coordinator.dismissOverlay(overlay) },
                )
                is Overlay.Rename -> {
                    val heading = when (overlay.target) {
                        is RenameTarget.App -> "Rename"
                        RenameTarget.UserName -> "Name"
                        RenameTarget.WeatherCity -> "City"
                    }
                    TextInputOverlay(
                        heading = heading,
                        text = coordinator.renameText,
                        keys = coordinator.currentRenameKeys(),
                        kr = coordinator.kr,
                        kc = coordinator.kc,
                        onKeyClick = { r, c -> coordinator.handleRenameKeyClick(overlay, r, c) },
                    )
                }
                is Overlay.Search -> SearchOverlay(
                    appRepo = appRepo,
                    query = coordinator.searchQuery,
                    keys = coordinator.currentSearchKeys(),
                    kr = coordinator.kr,
                    kc = coordinator.kc,
                    inResults = coordinator.searchInResults,
                    resultIdx = coordinator.searchResultIdx,
                    results = coordinator.searchResults,
                    onKeyClick = coordinator::handleSearchKeyClick,
                    onResultClick = { hit -> coordinator.handleSearchResultClick(overlay, hit) },
                )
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
