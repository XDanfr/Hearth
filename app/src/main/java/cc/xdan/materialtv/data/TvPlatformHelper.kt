package cc.xdan.materialtv.data

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import cc.xdan.materialtv.model.TvPlatform
import cc.xdan.materialtv.service.MaterialTvAccessibilityService

data class PlatformGuidance(
    val title: String,
    val recommendation: String,
    val notes: String,
    val prefersAccessibility: Boolean,
)

object TvPlatformHelper {
    val stockLaunchers = setOf(
        "com.google.android.apps.tv.launcherx",
        "com.google.android.tvlauncher",
        "com.amazon.tv.launcher",
        "com.google.android.leanbacklauncher",
        "com.xiaomi.mitv.tvhome",
        "com.tcl.cyberui",
    )

    fun detectPlatform(context: Context): TvPlatform {
        val mfr = Build.MANUFACTURER.lowercase()
        val model = Build.MODEL.lowercase()
        if ("amazon" in mfr || "aft" in model || isInstalled(context, "com.amazon.tv.launcher")) {
            return TvPlatform.FIRE_TV
        }
        if (isInstalled(context, "com.google.android.apps.tv.launcherx")) {
            return TvPlatform.GOOGLE_TV
        }
        if (isInstalled(context, "com.google.android.tvlauncher") || "nvidia" in mfr || "shield" in model) {
            return TvPlatform.ANDROID_TV
        }
        return TvPlatform.OTHER
    }

    fun detectedSummary(context: Context, override: TvPlatform? = null): String {
        val platform = override ?: detectPlatform(context)
        val androidVer = Build.VERSION.RELEASE ?: "Unknown"
        return "${platform.label} · Android $androidVer (API ${Build.VERSION.SDK_INT})"
    }

    fun guidanceFor(platform: TvPlatform, sdkInt: Int = Build.VERSION.SDK_INT): PlatformGuidance {
        val restrictedNote = if (sdkInt >= 33) {
            "On Android 13+, allow restricted settings BEFORE enabling Accessibility, or the toggle will turn right back off (updates can also reset it). If App Info has no restricted-settings option on Google TV 14, run over ADB: adb shell appops set cc.xdan.materialtv ACCESS_RESTRICTED_SETTINGS allow"
        } else {
            ""
        }
        return when (platform) {
            TvPlatform.GOOGLE_TV -> PlatformGuidance(
                title = "Google TV",
                recommendation = "Use Home Override (Accessibility)",
                notes = listOf(
                    "Keeps Gemini, Assistant, and the Home-hold quick settings popup working without disabling Google TV Home.",
                    restrictedNote,
                ).filter { it.isNotBlank() }.joinToString(" "),
                prefersAccessibility = true,
            )
            TvPlatform.ANDROID_TV -> PlatformGuidance(
                title = "Android TV / Shield",
                recommendation = "Default Home or Accessibility",
                notes = listOf(
                    "Older Android TV and Nvidia Shield builds support setting a default Home app or using Accessibility override.",
                    restrictedNote,
                ).filter { it.isNotBlank() }.joinToString(" "),
                prefersAccessibility = false,
            )
            TvPlatform.FIRE_TV -> PlatformGuidance(
                title = "Amazon Fire TV",
                recommendation = "Use Home on Fire (recommended)",
                notes = "Install Home on Fire (github.com/toolicious/home-on-fire) — free, open-source, no root required for Fire OS 7 & 8. It redirects the Home button via Accessibility and supports optional launch on boot (handles Fire OS 7's system switch delay; near-instant on Fire OS 8). Alternatively, enable Hearth's built-in Accessibility override below.",
                prefersAccessibility = true,
            )
            TvPlatform.OTHER -> PlatformGuidance(
                title = "Other Android TV",
                recommendation = "Try Default Home, else Accessibility",
                notes = listOf(
                    "If the TV ignores the Default Home selector or resets on reboot, enable Home Override via Accessibility.",
                    restrictedNote,
                ).filter { it.isNotBlank() }.joinToString(" "),
                prefersAccessibility = true,
            )
        }
    }

    fun switchProfile(context: Context): Boolean {
        val candidates = listOf(
            Intent("com.google.android.gms.account.ProfilePickerDelegation").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent().apply {
                component = ComponentName(
                    "com.google.android.apps.tv.launcherx",
                    "com.google.android.apps.tv.launcherx.profile.chooser.ProfileChooserActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
            Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        for (intent in candidates) {
            if (runCatching { context.startActivity(intent) }.isSuccess) {
                return true
            }
        }
        return false
    }

    fun isDefaultHome(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == context.packageName
    }

    fun isAccessibilityOverrideActive(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false
        val expected = ComponentName(context, MaterialTvAccessibilityService::class.java).flattenToString()
        val short = ComponentName(context, MaterialTvAccessibilityService::class.java).flattenToShortString()
        return enabled.split(':').any { it.equals(expected, ignoreCase = true) || it.equals(short, ignoreCase = true) }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    fun openHomeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(intent) }.isFailure) {
            runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }

    fun openSelfAppInfo(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    private fun isInstalled(context: Context, pkg: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(pkg, 0)
        }
        true
    }.getOrDefault(false)
}
