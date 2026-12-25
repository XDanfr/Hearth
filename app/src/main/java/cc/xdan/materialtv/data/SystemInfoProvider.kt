package cc.xdan.materialtv.data

import android.app.ActivityManager
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
            storageUsedGb = storageUsed,
            storageTotalGb = storageTotal,
            memoryUsedGb = memUsed,
            memoryTotalGb = memTotal,
        )
    }
}
