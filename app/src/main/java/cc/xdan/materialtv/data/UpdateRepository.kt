package cc.xdan.materialtv.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class ReleaseInfo(
    val tagName: String,
    val versionName: String,
    val title: String,
    val notes: String,
    val apkUrl: String,
    val apkSizeBytes: Long,
)

object UpdateRepository {
    private const val LATEST_URL = "https://api.github.com/repos/XDanfr/Hearth/releases/latest"

    fun currentVersionName(context: Context): String = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    }.getOrDefault("1.0")

    /** Compares dotted numeric versions (ignoring leading v/V). */
    fun isNewerVersion(remoteTag: String, currentVersion: String): Boolean {
        val rParts = parseVersionParts(remoteTag)
        val cParts = parseVersionParts(currentVersion)
        val maxLen = maxOf(rParts.size, cParts.size)
        for (i in 0 until maxLen) {
            val r = rParts.getOrElse(i) { 0 }
            val c = cParts.getOrElse(i) { 0 }
            if (r > c) return true
            if (r < c) return false
        }
        return false
    }

    private fun parseVersionParts(raw: String): List<Int> {
        val cleaned = raw.trim().removePrefix("v").removePrefix("V").substringBefore('-').substringBefore('+')
        return cleaned.split('.').mapNotNull { it.toIntOrNull() }
    }

    suspend fun checkLatest(currentVersion: String): ReleaseInfo? = withContext(Dispatchers.IO) {
        var conn: HttpURLConnection? = null
        try {
            conn = (URL(LATEST_URL).openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
                requestMethod = "GET"
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Hearth-AndroidTV/$currentVersion")
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext null
            }
            val body = conn.inputStream.bufferedReader().use { it.readText() }

            val json = JSONObject(body)
            val tag = json.optString("tag_name", "")
            if (tag.isBlank() || !isNewerVersion(tag, currentVersion)) return@withContext null

            val assets = json.optJSONArray("assets") ?: return@withContext null
            var apkUrl: String? = null
            var apkSize = 0L
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                val name = a.optString("name", "")
                if (name.endsWith(".apk", ignoreCase = true)) {
                    apkUrl = a.optString("browser_download_url", "").takeIf { it.isNotBlank() }
                    apkSize = a.optLong("size", 0L)
                    break
                }
            }
            val url = apkUrl ?: return@withContext null
            ReleaseInfo(
                tagName = tag,
                versionName = tag.removePrefix("v").removePrefix("V"),
                title = json.optString("name", tag).ifBlank { tag },
                notes = json.optString("body", "").trim().take(600),
                apkUrl = url,
                apkSizeBytes = apkSize,
            )
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun downloadApk(
        context: Context,
        url: String,
        onProgress: (Float) -> Unit,
    ): File? = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "updates").apply { mkdirs() }
        val outFile = File(dir, "hearth-update.apk")
        var conn: HttpURLConnection? = null
        try {
            val parsedUrl = URL(url)
            if (!parsedUrl.protocol.equals("https", ignoreCase = true)) {
                return@withContext null
            }
            if (outFile.exists()) outFile.delete()

            conn = (parsedUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 20000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Hearth-AndroidTV")
            }
            if (conn.responseCode !in 200..299) {
                return@withContext null
            }
            val total = conn.contentLengthLong
            var readTotal = 0L
            conn.inputStream.use { input ->
                FileOutputStream(outFile).use { output ->
                    val buf = ByteArray(16 * 1024)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val n = input.read(buf)
                        if (n <= 0) break
                        output.write(buf, 0, n)
                        readTotal += n
                        if (total > 0L) {
                            onProgress((readTotal.toFloat() / total.toFloat()).coerceIn(0f, 1f))
                        }
                    }
                    output.flush()
                }
            }
            onProgress(1f)
            outFile
        } catch (e: CancellationException) {
            outFile.delete()
            throw e
        } catch (_: Exception) {
            outFile.delete()
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun installApk(context: Context, apkFile: File): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
            val permIntent = Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(permIntent) }
            return false
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apkFile)
        val installIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return runCatching { context.startActivity(installIntent) }.isSuccess
    }
}
