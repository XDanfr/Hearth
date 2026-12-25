package cc.xdan.materialtv.ui

import android.content.Context
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import cc.xdan.materialtv.data.ReleaseInfo
import cc.xdan.materialtv.data.UpdateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@Stable
class UpdateCoordinator(
    private val context: Context,
    private val scope: CoroutineScope,
) {
    val currentVersion: String = UpdateRepository.currentVersionName(context)

    var checkingUpdate by mutableStateOf(false)
        private set
    var availableUpdate by mutableStateOf<ReleaseInfo?>(null)
        private set
    var downloadingUpdate by mutableStateOf(false)
        private set
    var downloadProgress by mutableFloatStateOf(0f)
        private set

    suspend fun checkOnLaunch(onFound: (ReleaseInfo) -> Unit) {
        val found = UpdateRepository.checkLatest(currentVersion)
        if (found != null) {
            availableUpdate = found
            onFound(found)
        }
    }

    fun triggerManualCheck(onFound: (ReleaseInfo) -> Unit) {
        if (checkingUpdate) return
        checkingUpdate = true
        scope.launch {
            val found = try {
                UpdateRepository.checkLatest(currentVersion)
            } finally {
                checkingUpdate = false
            }
            availableUpdate = found
            if (found != null) {
                onFound(found)
            } else {
                Toast.makeText(context, "Up to date (v$currentVersion)", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun startDownload(release: ReleaseInfo, onReadyToInstall: () -> Unit) {
        if (downloadingUpdate) return
        downloadingUpdate = true
        downloadProgress = 0f
        scope.launch {
            val file = try {
                UpdateRepository.downloadApk(context, release.apkUrl) { downloadProgress = it }
            } finally {
                downloadingUpdate = false
            }
            if (file != null) {
                onReadyToInstall()
                val launched = UpdateRepository.installApk(context, file)
                if (!launched) {
                    Toast.makeText(context, "Allow install permission, then try again", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(context, "Download failed", Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
fun rememberUpdateCoordinator(context: Context): UpdateCoordinator {
    val scope = rememberCoroutineScope()
    return remember(context, scope) { UpdateCoordinator(context, scope) }
}
