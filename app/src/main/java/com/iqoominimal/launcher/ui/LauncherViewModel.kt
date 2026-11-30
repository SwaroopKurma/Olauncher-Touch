package com.iqoominimal.launcher.ui

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.Application
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.iqoominimal.launcher.data.LauncherPrefs
import com.iqoominimal.launcher.model.AppInfo
import com.iqoominimal.launcher.model.LauncherTheme
import com.iqoominimal.launcher.model.TextAlignOption
import com.iqoominimal.launcher.service.LauncherAccessibilityService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class ScreenMode { HOME, DRAWER, SETTINGS }

data class LauncherUiState(
    val allApps: List<AppInfo> = emptyList(),
    val homeApps: List<AppInfo> = emptyList(),
    val screenMode: ScreenMode = ScreenMode.HOME,
    val searchQuery: String = "",
    val theme: LauncherTheme = LauncherTheme.OLED_BLACK,
    val textAlign: TextAlignOption = TextAlignOption.LEFT,
    val fontSizeSp: Int = 22,
    val homeAppCount: Int = 6,
    val autoLaunchSingleMatch: Boolean = true,
    val showLivePill: Boolean = true,
    val doubleTapLock: Boolean = true,
    val showGestureHintBar: Boolean = true,
    val swipeLeftPkg: String = "",
    val swipeRightPkg: String = "",
    val showHiddenApps: Boolean = false
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = LauncherPrefs(application)
    private val pm: PackageManager = application.packageManager

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            theme = prefs.theme,
            textAlign = prefs.textAlign,
            fontSizeSp = prefs.fontSizeSp,
            homeAppCount = prefs.homeAppCount,
            autoLaunchSingleMatch = prefs.autoLaunchSingleMatch,
            showLivePill = prefs.showLivePill,
            doubleTapLock = prefs.doubleTapLock,
            showGestureHintBar = prefs.showGestureHintBar,
            swipeLeftPkg = prefs.swipeLeftPkg,
            swipeRightPkg = prefs.swipeRightPkg
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            loadInstalledApps()
        }
    }

    init {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        application.registerReceiver(packageReceiver, filter)
        loadInstalledApps()
    }

    override fun onCleared() {
        runCatching { getApplication<Application>().unregisterReceiver(packageReceiver) }
        super.onCleared()
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = pm.queryIntentActivities(mainIntent, 0)
            val hidden = prefs.getHiddenApps()
            val selfPkg = getApplication<Application>().packageName

            val apps = resolved
                .filter { it.activityInfo.packageName != selfPkg }
                .map { ri ->
                    val pkg = ri.activityInfo.packageName
                    val label = ri.loadLabel(pm).toString()
                    AppInfo(
                        label = label,
                        customLabel = prefs.getCustomName(pkg),
                        packageName = pkg,
                        activityName = ri.activityInfo.name,
                        isHidden = pkg in hidden
                    )
                }
                .distinctBy { it.packageName }
                .sortedBy { it.displayName.lowercase() }

            val pinnedPkgs = prefs.getHomeApps()
            val homeApps = if (pinnedPkgs.isEmpty()) {
                apps.filterNot { it.isHidden }.take(_uiState.value.homeAppCount)
            } else {
                pinnedPkgs.mapNotNull { pkg -> apps.find { it.packageName == pkg } }
                    .take(_uiState.value.homeAppCount)
            }

            _uiState.value = _uiState.value.copy(allApps = apps, homeApps = homeApps)
        }
    }

    fun setScreenMode(mode: ScreenMode) {
        _uiState.value = _uiState.value.copy(
            screenMode = mode,
            searchQuery = if (mode == ScreenMode.DRAWER) _uiState.value.searchQuery else ""
        )
    }

    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        if (_uiState.value.autoLaunchSingleMatch && query.isNotBlank()) {
            val matches = filteredDrawerApps(query)
            if (matches.size == 1) {
                launchApp(matches.first())
                _uiState.value = _uiState.value.copy(searchQuery = "", screenMode = ScreenMode.HOME)
            }
        }
    }

    fun filteredDrawerApps(query: String = _uiState.value.searchQuery): List<AppInfo> {
        val base = if (_uiState.value.showHiddenApps) {
            _uiState.value.allApps.filter { it.isHidden }
        } else {
            _uiState.value.allApps.filterNot { it.isHidden }
        }
        return if (query.isBlank()) base else base.filter {
            it.displayName.contains(query, ignoreCase = true)
        }
    }

    fun launchApp(app: AppInfo) {
        val ctx = getApplication<Application>()
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(app.packageName, app.activityName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
        }
        val opts = ActivityOptions.makeCustomAnimation(
            ctx,
            android.R.anim.fade_in,
            android.R.anim.fade_out
        ).toBundle()
        runCatching { ctx.startActivity(intent, opts) }
        _uiState.value = _uiState.value.copy(screenMode = ScreenMode.HOME, searchQuery = "")
    }

    fun launchPackage(pkg: String) {
        if (pkg.isBlank()) return
        val app = _uiState.value.allApps.find { it.packageName == pkg }
        if (app != null) {
            launchApp(app)
        } else {
            val ctx = getApplication<Application>()
            ctx.packageManager.getLaunchIntentForPackage(pkg)?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { ctx.startActivity(it) }
            }
        }
    }

    fun openClock() {
        val ctx = getApplication<Application>()
        val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    fun openCalendar() {
        val ctx = getApplication<Application>()
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_APP_CALENDAR)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    fun triggerDoubleTapLock() {
        if (!_uiState.value.doubleTapLock) return
        LauncherAccessibilityService.instance?.lockScreen()
    }

    @SuppressLint("WrongConstant")
    fun expandNotifications() {
        if (LauncherAccessibilityService.instance?.openNotifications() == true) return
        runCatching {
            val sbService = getApplication<Application>().getSystemService("statusbar")
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            statusBarManager.getMethod("expandNotificationsPanel").invoke(sbService)
        }
    }

    fun openRecents(): Boolean {
        return LauncherAccessibilityService.instance?.openRecents() == true
    }

    fun pinToHome(pkg: String) {
        val current = _uiState.value.homeApps.map { it.packageName }.toMutableList()
        if (pkg !in current) {
            if (current.size >= _uiState.value.homeAppCount && current.isNotEmpty()) {
                current.removeAt(current.lastIndex)
            }
            current.add(pkg)
            prefs.setHomeApps(current)
            loadInstalledApps()
        }
    }

    fun removeFromHome(pkg: String) {
        val current = _uiState.value.homeApps.map { it.packageName }.filterNot { it == pkg }
        prefs.setHomeApps(current)
        loadInstalledApps()
    }

    fun renameApp(pkg: String, newName: String) {
        prefs.setCustomName(pkg, newName)
        loadInstalledApps()
    }

    fun toggleHideApp(pkg: String) {
        prefs.toggleHiddenApp(pkg)
        loadInstalledApps()
    }

    fun openAppInfo(pkg: String) {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$pkg")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }

    fun uninstallApp(pkg: String) {
        val ctx = getApplication<Application>()
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:$pkg")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }
    }

    fun cycleTheme() {
        val next = LauncherTheme.entries[(_uiState.value.theme.ordinal + 1) % LauncherTheme.entries.size]
        prefs.theme = next
        _uiState.value = _uiState.value.copy(theme = next)
    }

    fun cycleTextAlign() {
        val next = TextAlignOption.entries[(_uiState.value.textAlign.ordinal + 1) % TextAlignOption.entries.size]
        prefs.textAlign = next
        _uiState.value = _uiState.value.copy(textAlign = next)
    }

    fun setFontSize(sizeSp: Int) {
        prefs.fontSizeSp = sizeSp
        _uiState.value = _uiState.value.copy(fontSizeSp = sizeSp)
    }

    fun setHomeAppCount(count: Int) {
        prefs.homeAppCount = count
        _uiState.value = _uiState.value.copy(homeAppCount = count)
        loadInstalledApps()
    }

    fun toggleAutoLaunch(enabled: Boolean) {
        prefs.autoLaunchSingleMatch = enabled
        _uiState.value = _uiState.value.copy(autoLaunchSingleMatch = enabled)
    }

    fun toggleLivePill(enabled: Boolean) {
        prefs.showLivePill = enabled
        _uiState.value = _uiState.value.copy(showLivePill = enabled)
    }

    fun toggleDoubleTapLock(enabled: Boolean) {
        prefs.doubleTapLock = enabled
        _uiState.value = _uiState.value.copy(doubleTapLock = enabled)
    }

    fun toggleGestureHintBar(enabled: Boolean) {
        prefs.showGestureHintBar = enabled
        _uiState.value = _uiState.value.copy(showGestureHintBar = enabled)
    }

    fun toggleShowHiddenApps() {
        _uiState.value = _uiState.value.copy(showHiddenApps = !_uiState.value.showHiddenApps)
    }

    fun setSwipeLeftPkg(pkg: String) {
        prefs.swipeLeftPkg = pkg
        _uiState.value = _uiState.value.copy(swipeLeftPkg = pkg)
    }

    fun setSwipeRightPkg(pkg: String) {
        prefs.swipeRightPkg = pkg
        _uiState.value = _uiState.value.copy(swipeRightPkg = pkg)
    }

    fun openSystemDefaultHomeSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    fun openAccessibilitySettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    fun openNotificationListenerSettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }

    fun openSecuritySettings() {
        val ctx = getApplication<Application>()
        val intent = Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { ctx.startActivity(intent) }
    }
}
