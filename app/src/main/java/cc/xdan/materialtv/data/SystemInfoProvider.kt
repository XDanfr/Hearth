package cc.xdan.materialtv.data

import android.app.ActivityManager
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import cc.xdan.materialtv.model.SystemSnapshot

object SystemInfoProvider {
    fun snapshot(context: Context): SystemSnapshot {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        val activeNetwork = cm?.activeNetwork
        val caps = activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val isWifi = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
        val isEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true
        val isConnected = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val netLabel = when {
            isEthernet -> "Ethernet"
            isWifi -> "Wi-Fi"
            isConnected -> "Online"
            else -> "Offline"
        }

        val (btAudio, audioLabel) = runCatching {
            val audio = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val outputs = audio?.getDevices(AudioManager.GET_DEVICES_OUTPUTS).orEmpty()
            val btDevice = outputs.firstOrNull { d ->
                d.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    d.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        (d.type == AudioDeviceInfo.TYPE_BLE_HEADSET || d.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
            }
            if (btDevice != null) {
                true to btDevice.productName?.toString()?.takeIf { it.isNotBlank() }
            } else {
                false to null
            }
        }.getOrDefault(false to null)

        val (storageUsed, storageTotal) = runCatching {
            val stat = StatFs(Environment.getDataDirectory().path)
            val total = stat.totalBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            val free = stat.availableBytes.toDouble() / (1024.0 * 1024.0 * 1024.0)
            ((total - free).coerceAtLeast(0.0).toFloat()) to total.toFloat()
        }.getOrDefault(0f to 1f)

        val (memUsed, memTotal) = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            val total = info.totalMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
            val avail = info.availMem.toDouble() / (1024.0 * 1024.0 * 1024.0)
            ((total - avail).coerceAtLeast(0.0).toFloat()) to total.toFloat()
        }.getOrDefault(0f to 1f)

        return SystemSnapshot(
            networkLabel = netLabel,
            isConnected = isConnected,
            isWifi = isWifi,
            isEthernet = isEthernet,
            bluetoothAudioConnected = btAudio,
            audioOutputLabel = audioLabel,
            storageUsedGb = storageUsed,
            storageTotalGb = storageTotal,
            memoryUsedGb = memUsed,
            memoryTotalGb = memTotal,
        )
    }
}
