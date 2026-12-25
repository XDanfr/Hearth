package cc.xdan.materialtv.data

import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.tvprovider.media.tv.TvContractCompat
import cc.xdan.materialtv.model.WatchNextItem
import cc.xdan.materialtv.model.WatchNextStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class WatchNextResult(
    val items: List<WatchNextItem>,
    val status: WatchNextStatus,
)

class WatchNextRepository(private val context: Context) {
    private val pm = context.packageManager

    suspend fun loadWatchNext(): WatchNextResult = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            TvContractCompat.WatchNextPrograms._ID,
            TvContractCompat.WatchNextPrograms.COLUMN_PACKAGE_NAME,
            TvContractCompat.WatchNextPrograms.COLUMN_TITLE,
            TvContractCompat.WatchNextPrograms.COLUMN_EPISODE_TITLE,
            TvContractCompat.WatchNextPrograms.COLUMN_SHORT_DESCRIPTION,
            TvContractCompat.WatchNextPrograms.COLUMN_POSTER_ART_URI,
            TvContractCompat.WatchNextPrograms.COLUMN_THUMBNAIL_URI,
            TvContractCompat.WatchNextPrograms.COLUMN_INTENT_URI,
            TvContractCompat.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS,
            TvContractCompat.WatchNextPrograms.COLUMN_DURATION_MILLIS,
            TvContractCompat.WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS,
        )
        val tvItems = mutableListOf<WatchNextItem>()
        var tvStatus = WatchNextStatus.EMPTY
        try {
            val cursor = context.contentResolver.query(
                TvContractCompat.WatchNextPrograms.CONTENT_URI,
                projection,
                null,
                null,
                null,
            )
            if (cursor != null) {
                cursor.use { c ->
                    readCursorInto(c, tvItems)
                }
                tvStatus = if (tvItems.isEmpty()) WatchNextStatus.EMPTY else WatchNextStatus.AVAILABLE
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: SecurityException) {
            tvStatus = WatchNextStatus.PERMISSION_RESTRICTED
        } catch (_: Exception) {
            tvStatus = WatchNextStatus.PERMISSION_RESTRICTED
        }

        val apertureItems = loadFromProvider(Uri.parse(APERTURE_WATCH_NEXT_URI_STRING), projection)
        val merged = dedupeWatchNext(tvItems + apertureItems)
            .sortedByDescending { it.lastEngagementMs }
            .take(12)

        WatchNextResult(
            items = merged,
            status = when {
                merged.isNotEmpty() -> WatchNextStatus.AVAILABLE
                tvStatus == WatchNextStatus.PERMISSION_RESTRICTED -> WatchNextStatus.PERMISSION_RESTRICTED
                else -> WatchNextStatus.EMPTY
            },
        )
    }

    private fun loadFromProvider(uri: Uri, projection: Array<String>): List<WatchNextItem> = runCatching {
        val out = mutableListOf<WatchNextItem>()
        val cursor = context.contentResolver.query(uri, projection, null, null, null) ?: return emptyList()
        cursor.use { c ->
            readCursorInto(c, out)
        }
        out
    }.getOrDefault(emptyList())

    private fun readCursorInto(c: android.database.Cursor, out: MutableList<WatchNextItem>) {
        val idxId = c.getColumnIndex(TvContractCompat.WatchNextPrograms._ID)
        val idxPkg = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_PACKAGE_NAME)
        val idxTitle = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_TITLE)
        val idxEp = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_EPISODE_TITLE)
        val idxDesc = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_SHORT_DESCRIPTION)
        val idxPoster = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_POSTER_ART_URI)
        val idxThumb = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_THUMBNAIL_URI)
        val idxIntent = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_INTENT_URI)
        val idxPos = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS)
        val idxDur = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_DURATION_MILLIS)
        val idxTime = c.getColumnIndex(TvContractCompat.WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS)

        while (c.moveToNext()) {
            val pkg = if (idxPkg >= 0) c.getString(idxPkg).orEmpty() else ""
            val title = if (idxTitle >= 0) c.getString(idxTitle).orEmpty() else ""
            if (title.isBlank()) continue
            val appName = runCatching {
                pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
            }.getOrDefault(pkg)
            val thumb = (if (idxThumb >= 0) c.getString(idxThumb) else null)?.takeIf { it.isNotBlank() }
            val primaryPoster = (if (idxPoster >= 0) c.getString(idxPoster) else null)?.takeIf { it.isNotBlank() }
            val poster = thumb ?: primaryPoster
            val fallback = if (thumb != null && primaryPoster != null && primaryPoster != thumb) primaryPoster else null

            out += WatchNextItem(
                id = if (idxId >= 0) "${pkg}:${c.getLong(idxId)}" else "$pkg-$title",
                packageName = pkg,
                appName = appName,
                title = title,
                episodeTitle = if (idxEp >= 0) c.getString(idxEp)?.takeIf { it.isNotBlank() } else null,
                description = if (idxDesc >= 0) c.getString(idxDesc)?.takeIf { it.isNotBlank() } else null,
                posterUri = poster,
                fallbackPosterUri = fallback,
                intentUri = if (idxIntent >= 0) c.getString(idxIntent)?.takeIf { it.isNotBlank() } else null,
                playbackPositionMs = if (idxPos >= 0) c.getLong(idxPos) else 0L,
                durationMs = if (idxDur >= 0) c.getLong(idxDur) else 0L,
                lastEngagementMs = if (idxTime >= 0) c.getLong(idxTime) else 0L,
            )
        }
    }

    fun observeChanges(onChanged: () -> Unit): ContentObserver? {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                onChanged()
            }
        }
        return try {
            runCatching {
                context.contentResolver.registerContentObserver(
                    TvContractCompat.WatchNextPrograms.CONTENT_URI,
                    true,
                    observer,
                )
            }
            runCatching {
                context.contentResolver.registerContentObserver(
                    Uri.parse(APERTURE_WATCH_NEXT_URI_STRING),
                    true,
                    observer,
                )
            }
            observer
        } catch (_: Throwable) {
            null
        }
    }

    fun launchItem(item: WatchNextItem): Boolean {
        if (item.isSample) return false
        item.intentUri?.let { uri ->
            val parsed = runCatching { Intent.parseUri(uri, Intent.URI_INTENT_SCHEME) }.getOrNull()
            if (parsed != null) {
                parsed.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(parsed) }.isSuccess) return true
            }
        }
        val fallback = pm.getLeanbackLaunchIntentForPackage(item.packageName)
            ?: pm.getLaunchIntentForPackage(item.packageName)
            ?: return false
        fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { context.startActivity(fallback) }.isSuccess
    }

    companion object {
        const val APERTURE_WATCH_NEXT_URI_STRING = "content://cc.xdan.aperture.watchnext/items"

        /** Deduplicates Watch Next rows across TvProvider and direct app providers (like Aperture). */
        fun dedupeWatchNext(items: List<WatchNextItem>): List<WatchNextItem> {
            val seen = mutableSetOf<String>()
            return items.filter { item ->
                val key = if (!item.intentUri.isNullOrBlank()) {
                    "${item.packageName}|${item.intentUri}"
                } else {
                    "${item.packageName}|${item.title.lowercase()}|${item.episodeTitle.orEmpty().lowercase()}"
                }
                seen.add(key)
            }
        }

        fun sampleItems(): List<WatchNextItem> = listOf(
            WatchNextItem(
                id = "sample-1",
                packageName = "sample.stream",
                appName = "Cinema+",
                title = "Horizon Drift",
                episodeTitle = "S2 · E4 — Signal Lost",
                description = "A salvage crew intercepts a repeating beacon at the edge of the Kuiper relay.",
                playbackPositionMs = 28 * 60_000L,
                durationMs = 52 * 60_000L,
                lastEngagementMs = System.currentTimeMillis() - 35 * 60_000L,
                dominantColor = 0xFF4CA8FF.toInt(),
                isSample = true,
            ),
            WatchNextItem(
                id = "sample-2",
                packageName = "sample.docu",
                appName = "Atlas TV",
                title = "Quiet Architecture",
                episodeTitle = "E2 — Concrete & Light",
                description = "Exploring civic spaces designed around daylight, acoustics, and natural stone.",
                playbackPositionMs = 19 * 60_000L,
                durationMs = 44 * 60_000L,
                lastEngagementMs = System.currentTimeMillis() - 4 * 3600_000L,
                dominantColor = 0xFFE6A15C.toInt(),
                isSample = true,
            ),
            WatchNextItem(
                id = "sample-3",
                packageName = "sample.nature",
                appName = "Fieldwork",
                title = "Highland Seasons",
                episodeTitle = "Winter Crossing",
                description = "Follow migratory herds through sub-zero ridges in the northern tundra.",
                playbackPositionMs = 41 * 60_000L,
                durationMs = 58 * 60_000L,
                lastEngagementMs = System.currentTimeMillis() - 26 * 3600_000L,
                dominantColor = 0xFF7BD88F.toInt(),
                isSample = true,
            ),
            WatchNextItem(
                id = "sample-4",
                packageName = "sample.music",
                appName = "Live Stage",
                title = "Midnight Sessions",
                episodeTitle = "Acoustic Trio in Kyoto",
                description = "Recorded live to analog tape inside a century-old timber hall.",
                playbackPositionMs = 14 * 60_000L,
                durationMs = 36 * 60_000L,
                lastEngagementMs = System.currentTimeMillis() - 2 * 86_400_000L,
                dominantColor = 0xFFC59BFF.toInt(),
                isSample = true,
            ),
        )
    }
}
