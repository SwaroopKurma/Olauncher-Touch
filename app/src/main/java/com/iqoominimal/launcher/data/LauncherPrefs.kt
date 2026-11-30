package com.iqoominimal.launcher.data

import android.content.Context
import com.iqoominimal.launcher.model.LauncherTheme
import com.iqoominimal.launcher.model.TextAlignOption

class LauncherPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("iqoo_minimal_prefs", Context.MODE_PRIVATE)

    var theme: LauncherTheme
        get() = LauncherTheme.entries.getOrElse(prefs.getInt("theme", 0)) { LauncherTheme.OLED_BLACK }
        set(value) = prefs.edit().putInt("theme", value.ordinal).apply()

    var textAlign: TextAlignOption
        get() = TextAlignOption.entries.getOrElse(prefs.getInt("text_align", 0)) { TextAlignOption.LEFT }
        set(value) = prefs.edit().putInt("text_align", value.ordinal).apply()

    var homeAppCount: Int
        get() = prefs.getInt("home_app_count", 6)
        set(value) = prefs.edit().putInt("home_app_count", value.coerceIn(0, 10)).apply()

    var fontSizeSp: Int
        get() = prefs.getInt("font_size_sp", 22)
        set(value) = prefs.edit().putInt("font_size_sp", value.coerceIn(16, 30)).apply()

    var autoLaunchSingleMatch: Boolean
        get() = prefs.getBoolean("auto_launch", true)
        set(value) = prefs.edit().putBoolean("auto_launch", value).apply()

    var showLivePill: Boolean
        get() = prefs.getBoolean("show_live_pill", true)
        set(value) = prefs.edit().putBoolean("show_live_pill", value).apply()

    var doubleTapLock: Boolean
        get() = prefs.getBoolean("double_tap_lock", true)
        set(value) = prefs.edit().putBoolean("double_tap_lock", value).apply()

    var showGestureHintBar: Boolean
        get() = prefs.getBoolean("show_gesture_hint", true)
        set(value) = prefs.edit().putBoolean("show_gesture_hint", value).apply()

    var swipeLeftPkg: String
        get() = prefs.getString("swipe_left_pkg", "") ?: ""
        set(value) = prefs.edit().putString("swipe_left_pkg", value).apply()

    var swipeRightPkg: String
        get() = prefs.getString("swipe_right_pkg", "") ?: ""
        set(value) = prefs.edit().putString("swipe_right_pkg", value).apply()

    fun getHomeApps(): List<String> {
        val raw = prefs.getString("home_apps", "") ?: ""
        return if (raw.isBlank()) emptyList() else raw.split("|").filter { it.isNotBlank() }
    }

    fun setHomeApps(packages: List<String>) {
        prefs.edit().putString("home_apps", packages.joinToString("|")).apply()
    }

    fun getHiddenApps(): Set<String> = prefs.getStringSet("hidden_apps", emptySet()) ?: emptySet()

    fun toggleHiddenApp(packageName: String) {
        val current = getHiddenApps().toMutableSet()
        if (!current.add(packageName)) current.remove(packageName)
        prefs.edit().putStringSet("hidden_apps", current).apply()
    }

    fun getCustomName(packageName: String): String =
        prefs.getString("rename_$packageName", "") ?: ""

    fun setCustomName(packageName: String, customName: String) {
        prefs.edit().putString("rename_$packageName", customName.trim()).apply()
    }
}
