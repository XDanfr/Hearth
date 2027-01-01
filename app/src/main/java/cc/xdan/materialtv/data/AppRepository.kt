package cc.xdan.materialtv.data

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.palette.graphics.Palette
import cc.xdan.materialtv.model.AppItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AppRepository(private val context: Context) {
    private val pm: PackageManager = context.packageManager
    private val iconCache = WeightedLruCache<String, ImageBitmap>(
        maxWeight = ICON_CACHE_MAX_BYTES,
        weightOf = { _, img -> estimateImageBytes(img) },
    )
    private val bannerCache = WeightedLruCache<String, ImageBitmap>(
        maxWeight = BANNER_CACHE_MAX_BYTES,
        weightOf = { _, img -> estimateImageBytes(img) },
    )
    private val backdropCache = WeightedLruCache<String, ImageBitmap>(
        maxWeight = BACKDROP_CACHE_MAX_BYTES,
        weightOf = { _, img -> estimateImageBytes(img) },
    )
    private val colorCache = WeightedLruCache<String, Int>(maxWeight = METADATA_CACHE_MAX_ENTRIES)
    private val hasBannerCache = WeightedLruCache<String, Boolean>(maxWeight = METADATA_CACHE_MAX_ENTRIES)

    private fun categoryLabel(pkg: String, label: String, info: ApplicationInfo, isGame: Boolean, isTvApp: Boolean): String {
        if (isGame) return "Game"
        val lower = "$pkg ${label.lowercase()}"
        val videoHints = listOf("youtube", "smarttube", "netflix", "plex", "jellyfin", "emby", "disney", "prime", "hbo", "max", "hulu", "kodi", "stremio", "twitch", "aperture", "vlc", "mpv", "livetv", "tv.player", "bbc", "iplayer", "itvx", "crunchyroll", "apple.tv", "paramount", "peacock", "tubi", "pluto")
        val musicHints = listOf("spotify", "music", "tidal", "deezer", "soundcloud", "pandora", "podcast", "symfonium", "poweramp", "radio", "tunein")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            when (info.category) {
                ApplicationInfo.CATEGORY_GAME -> return "Game"
                ApplicationInfo.CATEGORY_VIDEO -> return "Video"
                ApplicationInfo.CATEGORY_AUDIO -> return "Music"
                ApplicationInfo.CATEGORY_IMAGE -> return "Media"
                ApplicationInfo.CATEGORY_NEWS -> return "News"
                ApplicationInfo.CATEGORY_SOCIAL -> return "Social"
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> return "Utility"
            }
        }
        if (videoHints.any { it in lower }) return "Video"
        if (musicHints.any { it in lower }) return "Music"
        return if (isTvApp) "TV App" else "App"
    }

    suspend fun loadApps(): List<AppItem> = withContext(Dispatchers.IO) {
        val selfPkg = context.packageName
        val leanbackIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

        val leanbackInfos: List<ResolveInfo> = queryActivities(leanbackIntent)
        val launcherInfos: List<ResolveInfo> = queryActivities(launcherIntent)

        val byPkg = LinkedHashMap<String, Pair<ResolveInfo, Boolean>>()
        leanbackInfos.forEach { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@forEach
            if (pkg == selfPkg) return@forEach
            byPkg[pkg] = ri to true
        }
        launcherInfos.forEach { ri ->
            val pkg = ri.activityInfo?.packageName ?: return@forEach
            if (pkg == selfPkg) return@forEach
            if (!byPkg.containsKey(pkg)) {
                byPkg[pkg] = ri to false
            }
        }

        byPkg.values.map { (ri, isTv) ->
            val ai = ri.activityInfo
            val pkg = ai.packageName
            val appInfo = ai.applicationInfo
            val label = runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg)
            @Suppress("DEPRECATION")
            val isGame = (appInfo.flags and ApplicationInfo.FLAG_IS_GAME) != 0 ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo.category == ApplicationInfo.CATEGORY_GAME) ||
                pkg.contains("play.games", ignoreCase = true) ||
                label.contains("Games", ignoreCase = true) ||
                pkg.contains("retroarch", ignoreCase = true) ||
                pkg.contains("emulator", ignoreCase = true)

            val hasBanner = hasBannerCache.getOrPut(pkg) {
                ai.banner != 0 || appInfo.banner != 0 || ai.loadBanner(pm) != null || appInfo.loadBanner(pm) != null
            }
            val color = colorCache.get(pkg) ?: run {
                val drawable = runCatching { ai.loadBanner(pm) ?: appInfo.loadBanner(pm) ?: ri.loadIcon(pm) }.getOrNull()
                val extracted = drawable?.let { extractSeedColor(it) }
                if (extracted != null) colorCache.put(pkg, extracted)
                extracted
            }
            AppItem(
                packageName = pkg,
                componentName = ComponentName(pkg, ai.name).flattenToString(),
                label = label,
                isTvApp = isTv,
                isGame = isGame,
                category = categoryLabel(pkg, label, appInfo, isGame, isTv),
                hasBanner = hasBanner,
                dominantColor = color,
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun peekIcon(app: AppItem): ImageBitmap? = iconCache.get(app.packageName)

    fun peekBanner(app: AppItem): ImageBitmap? = if (app.hasBanner) bannerCache.get(app.packageName) else null

    suspend fun loadIcon(app: AppItem): ImageBitmap? = withContext(Dispatchers.IO) {
        iconCache.get(app.packageName)?.let { return@withContext it }
        val cn = ComponentName.unflattenFromString(app.componentName) ?: return@withContext null
        val drawable = runCatching {
            pm.getActivityIcon(cn)
        }.getOrElse {
            runCatching { pm.getApplicationIcon(app.packageName) }.getOrNull()
        } ?: return@withContext null
        val bmp = drawableToBitmap(drawable, ICON_MAX_PX, ICON_MAX_PX)
        if (colorCache.get(app.packageName) == null) {
            extractSeedColor(bmp)?.let { colorCache.put(app.packageName, it) }
        }
        bmp.asImageBitmap().also { iconCache.put(app.packageName, it) }
    }

    suspend fun loadBanner(app: AppItem): ImageBitmap? = withContext(Dispatchers.IO) {
        bannerCache.get(app.packageName)?.let { return@withContext it }
        if (!app.hasBanner) return@withContext null
        val cn = ComponentName.unflattenFromString(app.componentName) ?: return@withContext null
        val drawable = runCatching {
            pm.getActivityBanner(cn) ?: pm.getApplicationBanner(app.packageName)
        }.getOrNull() ?: return@withContext null
        val bmp = drawableToBitmap(drawable, BANNER_MAX_W, BANNER_MAX_H)
        bmp.asImageBitmap().also { bannerCache.put(app.packageName, it) }
    }

    /**
     * Tiny 64×36 downsampled banner for soft GPU-free atmospheric backdrop scaling.
     * Bilinear upscaling looks identical to a 28.dp blur at <1% of GPU cost on Mali-G31.
     */
    suspend fun loadBackdrop(app: AppItem): ImageBitmap? = withContext(Dispatchers.IO) {
        backdropCache.get(app.packageName)?.let { return@withContext it }
        if (!app.hasBanner) return@withContext null
        val cn = ComponentName.unflattenFromString(app.componentName) ?: return@withContext null
        val drawable = runCatching {
            pm.getActivityBanner(cn) ?: pm.getApplicationBanner(app.packageName)
        }.getOrNull() ?: return@withContext null
        val bmp = drawableToBitmap(drawable, BACKDROP_MAX_W, BACKDROP_MAX_H, Bitmap.Config.RGB_565)
        bmp.asImageBitmap().also { backdropCache.put(app.packageName, it) }
    }

    fun launchApp(app: AppItem): Boolean {
        val cn = ComponentName.unflattenFromString(app.componentName)
        val explicit = if (cn != null) {
            Intent(Intent.ACTION_MAIN).apply {
                component = cn
                addCategory(if (app.isTvApp) Intent.CATEGORY_LEANBACK_LAUNCHER else Intent.CATEGORY_LAUNCHER)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            }
        } else null
        if (explicit != null && runCatching { context.startActivity(explicit) }.isSuccess) {
            return true
        }
        val leanback = pm.getLeanbackLaunchIntentForPackage(app.packageName)
            ?: pm.getLaunchIntentForPackage(app.packageName)
            ?: return false
        leanback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(leanback) }.isSuccess
    }

    fun openAppInfo(pkg: String) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", pkg, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun uninstallApp(pkg: String) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.fromParts("package", pkg, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun registerPackageReceiver(onChanged: () -> Unit): BroadcastReceiver {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val pkg = intent?.data?.schemeSpecificPart
                if (pkg != null) {
                    iconCache.remove(pkg)
                    bannerCache.remove(pkg)
                    backdropCache.remove(pkg)
                    colorCache.remove(pkg)
                    hasBannerCache.remove(pkg)
                }
                onChanged()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            context.registerReceiver(receiver, filter)
        }
        return receiver
    }

    private fun queryActivities(intent: Intent): List<ResolveInfo> {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }
    }

    private fun drawableToBitmap(
        drawable: Drawable,
        maxW: Int,
        maxH: Int,
        config: Bitmap.Config = Bitmap.Config.ARGB_8888,
    ): Bitmap {
        if (drawable is BitmapDrawable) {
            val src = drawable.bitmap
            if (src != null && !src.isRecycled) {
                val (tw, th) = calculateDownsampledSize(src.width, src.height, maxW, maxH)
                return if (tw == src.width && th == src.height && src.config == config) {
                    src
                } else {
                    val scaled = if (tw == src.width && th == src.height) src else Bitmap.createScaledBitmap(src, tw, th, true)
                    if (config == Bitmap.Config.RGB_565 && scaled.config != Bitmap.Config.RGB_565) {
                        scaled.copy(Bitmap.Config.RGB_565, false) ?: scaled
                    } else scaled
                }
            }
        }
        val (w, h) = calculateDownsampledSize(drawable.intrinsicWidth, drawable.intrinsicHeight, maxW, maxH)
        val bitmap = Bitmap.createBitmap(w, h, config)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }

    private fun extractSeedColor(drawable: Drawable): Int? =
        runCatching { extractSeedColor(drawableToBitmap(drawable, 96, 96)) }.getOrNull()

    private fun extractSeedColor(bitmap: Bitmap): Int? = runCatching {
        val (tw, th) = calculateDownsampledSize(bitmap.width, bitmap.height, 64, 64)
        val scaled = if (tw != bitmap.width || th != bitmap.height) {
            Bitmap.createScaledBitmap(bitmap, tw, th, true)
        } else bitmap
        val palette = Palette.from(scaled).maximumColorCount(8).generate()
        palette.vibrantSwatch?.rgb
            ?: palette.lightVibrantSwatch?.rgb
            ?: palette.dominantSwatch?.rgb
            ?: palette.mutedSwatch?.rgb
    }.getOrNull()

    private fun estimateImageBytes(image: ImageBitmap): Long =
        (image.width.toLong() * image.height.toLong() * 4L).coerceAtLeast(1L)

    companion object {
        private const val ICON_MAX_PX = 128
        private const val BANNER_MAX_W = 384
        private const val BANNER_MAX_H = 216
        private const val BACKDROP_MAX_W = 64
        private const val BACKDROP_MAX_H = 36

        private const val ICON_CACHE_MAX_BYTES = 4L * 1024L * 1024L
        private const val BANNER_CACHE_MAX_BYTES = 8L * 1024L * 1024L
        private const val BACKDROP_CACHE_MAX_BYTES = 1L * 1024L * 1024L
        private const val METADATA_CACHE_MAX_ENTRIES = 512L
    }
}
