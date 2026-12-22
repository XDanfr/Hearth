package cc.xdan.materialtv.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import cc.xdan.materialtv.MainActivity
import cc.xdan.materialtv.data.SettingsStore
import cc.xdan.materialtv.data.TvPlatformHelper

/**
 * Optional AccessibilityService workaround for locked-down TV OS builds (Google TV, Fire TV, TCL, Xiaomi).
 *
 * Uses a strict Home-Activity ALLOWLIST + isFullScreen check so popups, dialogs, Gemini,
 * Assistant, profile picker, and the Google TV Home-hold quick settings panel are NEVER closed.
 */
class MaterialTvAccessibilityService : AccessibilityService() {

    private val homeActivityNames = setOf(
        "com.google.android.apps.tv.launcherx.home.HomeActivity",
        "com.google.android.apps.tv.launcherx.home.VanillaModeHomeActivity",
        "com.google.android.tvlauncher.MainActivity",
        "com.google.android.leanbacklauncher.MainActivity",
        "com.amazon.tv.launcher.ui.HomeActivity_vTarget",
        "com.amazon.tv.launcher.ui.HomeActivity",
    )

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val prefs = getSharedPreferences(SettingsStore.OVERRIDE_PREFS, MODE_PRIVATE)
        if (!prefs.getBoolean(SettingsStore.KEY_OVERRIDE_ENABLED, false)) return

        // Ignore overlays, dialogs, popups, and side panels (like the Home-hold quick settings panel).
        if (!event.isFullScreen) return

        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return
        if (pkg !in TvPlatformHelper.stockLaunchers) return

        val cls = event.className?.toString().orEmpty()
        val isKnownHomeActivity = cls in homeActivityNames ||
            cls.endsWith(".home.HomeActivity") ||
            cls.endsWith(".HomeActivity_vTarget") ||
            (pkg in setOf("com.xiaomi.mitv.tvhome", "com.tcl.cyberui") && cls.endsWith("MainActivity"))

        if (!isKnownHomeActivity) return

        val launch = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)
        }
        runCatching { startActivity(launch) }
    }

    override fun onInterrupt() = Unit
}
