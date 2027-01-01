package cc.xdan.materialtv

import android.app.Activity
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Intent
import android.database.ContentObserver
import android.os.Bundle
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import cc.xdan.materialtv.data.AppRepository
import cc.xdan.materialtv.data.PersistedState
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.ShelfBuilder
import cc.xdan.materialtv.data.SystemInfoProvider
import cc.xdan.materialtv.data.WatchNextRepository
import cc.xdan.materialtv.data.WeatherRepository
import cc.xdan.materialtv.input.TvInputBus
import cc.xdan.materialtv.model.AppItem
import cc.xdan.materialtv.model.PinnedAppWidget
import cc.xdan.materialtv.model.SystemSnapshot
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WatchNextStatus
import cc.xdan.materialtv.ui.LauncherScreen
import cc.xdan.materialtv.ui.settings.PaletteSelection
import cc.xdan.materialtv.ui.theme.LocalArtworkSeed
import cc.xdan.materialtv.ui.theme.MaterialTvTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var appRepo: AppRepository
    private lateinit var watchNextRepo: WatchNextRepository
    private lateinit var settingsStore: SettingsStore
    private lateinit var weatherRepo: WeatherRepository
    private lateinit var inputBus: TvInputBus

    private var packageReceiver: BroadcastReceiver? = null
    private var watchNextObserver: ContentObserver? = null
    private var appWidgetHost: AppWidgetHost? = null
    private var appWidgetManager: AppWidgetManager? = null

    private val rawAppsState = mutableStateOf<List<AppItem>>(emptyList())
    private val watchNextState = mutableStateOf<List<WatchNextItem>>(emptyList())
    private val watchNextStatusState = mutableStateOf(WatchNextStatus.EMPTY)
    private val systemState = mutableStateOf(SystemSnapshot())

    private var pendingWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    private val pickWidgetLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val id = pendingWidgetId
        pendingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID
        if (result.resultCode == Activity.RESULT_OK && id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            val info = appWidgetManager?.getAppWidgetInfo(id)
            val label = info?.loadLabel(packageManager) ?: "Widget"
            lifecycleScope.launch {
                settingsStore.addPinnedWidget(PinnedAppWidget(id, label))
            }
        } else if (id != AppWidgetManager.INVALID_APPWIDGET_ID) {
            runCatching { appWidgetHost?.deleteAppWidgetId(id) }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hideSystemBars()

        appRepo = AppRepository(this)
        watchNextRepo = WatchNextRepository(this)
        settingsStore = SettingsStore(this)
        weatherRepo = WeatherRepository()
        inputBus = TvInputBus(lifecycleScope)

        appWidgetManager = runCatching { AppWidgetManager.getInstance(this) }.getOrNull()
        appWidgetHost = runCatching { AppWidgetHost(this, APP_WIDGET_HOST_ID) }.getOrNull()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    inputBus.emit(cc.xdan.materialtv.input.TvNav.BACK)
                }
            },
        )

        packageReceiver = appRepo.registerPackageReceiver { reloadApps() }
        watchNextObserver = watchNextRepo.observeChanges { reloadWatchNext() }

        reloadApps()
        reloadWatchNext()
        refreshSystem()

        setContent {
            val persisted by settingsStore.state.collectAsState(initial = PersistedState())
            val rawApps by rawAppsState
            val liveWatchNext by watchNextState
            val watchNextStatus by watchNextStatusState
            val systemSnapshot by systemState

            val mergedApps = remember(rawApps, persisted.appMeta) {
                ShelfBuilder.mergeApps(rawApps, persisted.appMeta)
            }
            val effectiveWatchNext = remember(liveWatchNext, persisted.settings.showSampleContinueWatching) {
                if (liveWatchNext.isNotEmpty()) liveWatchNext
                else if (persisted.settings.showSampleContinueWatching) WatchNextRepository.sampleItems()
                else emptyList()
            }

            val seedState = remember { mutableStateOf<Color?>(null) }
            var palettePreview by remember { mutableStateOf<PaletteSelection?>(null) }
            val themedSettings = remember(persisted.settings, palettePreview) {
                palettePreview?.let { preview ->
                    persisted.settings.copy(
                        seedColorArgb = preview.seedColorArgb,
                        colorFromFocused = preview.colorFromFocused,
                    )
                } ?: persisted.settings
            }

            LaunchedEffect(Unit) {
                refreshSystem()
            }

            CompositionLocalProvider(LocalArtworkSeed provides seedState) {
                MaterialTvTheme(
                    settings = themedSettings,
                    artworkSeed = seedState.value,
                ) {
                    LauncherScreen(
                        appRepo = appRepo,
                        watchNextRepo = watchNextRepo,
                        settingsStore = settingsStore,
                        weatherRepo = weatherRepo,
                        inputBus = inputBus,
                        apps = mergedApps,
                        watchNext = effectiveWatchNext,
                        watchNextStatus = watchNextStatus,
                        settings = persisted.settings,
                        settingsLoaded = persisted.loaded,
                        appMeta = persisted.appMeta,
                        systemSnapshot = systemSnapshot,
                        appWidgetHost = appWidgetHost,
                        appWidgetManager = appWidgetManager,
                        onRescanApps = ::reloadApps,
                        onRefreshSystem = ::refreshSystem,
                        onAddAppWidget = ::launchWidgetPicker,
                        onRemoveAppWidget = ::removeWidget,
                        onPalettePreviewChange = { palettePreview = it },
                    )
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        runCatching { appWidgetHost?.startListening() }
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        reloadWatchNext()
        refreshSystem()
    }

    override fun onStop() {
        super.onStop()
        runCatching { appWidgetHost?.stopListening() }
    }

    override fun onDestroy() {
        super.onDestroy()
        packageReceiver?.let { runCatching { unregisterReceiver(it) } }
        watchNextObserver?.let { runCatching { contentResolver.unregisterContentObserver(it) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (::inputBus.isInitialized) {
            inputBus.emit(cc.xdan.materialtv.input.TvNav.HOME)
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (inputBus.handleKeyEvent(event)) return true
        return super.dispatchKeyEvent(event)
    }

    private fun reloadApps() {
        lifecycleScope.launch {
            rawAppsState.value = appRepo.loadApps()
        }
    }

    private fun reloadWatchNext() {
        lifecycleScope.launch {
            val result = watchNextRepo.loadWatchNext()
            watchNextState.value = result.items
            watchNextStatusState.value = result.status
        }
    }

    private fun refreshSystem() {
        systemState.value = SystemInfoProvider.snapshot(this)
    }

    private fun launchWidgetPicker() {
        val host = appWidgetHost
        if (host == null) {
            Toast.makeText(this, "AppWidgets unavailable on this device", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val id = host.allocateAppWidgetId()
            pendingWidgetId = id
            val pickIntent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).apply {
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            }
            pickWidgetLauncher.launch(pickIntent)
        } catch (_: Throwable) {
            Toast.makeText(this, "No widget picker available on this TV build", Toast.LENGTH_SHORT).show()
        }
    }

    private fun removeWidget(appWidgetId: Int) {
        lifecycleScope.launch {
            settingsStore.removePinnedWidget(appWidgetId)
            runCatching { appWidgetHost?.deleteAppWidgetId(appWidgetId) }
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    }

    private companion object {
        const val APP_WIDGET_HOST_ID = 4201
    }
}
