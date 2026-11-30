package com.iqoominimal.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemGestures
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iqoominimal.launcher.model.AppInfo
import com.iqoominimal.launcher.model.LauncherTheme
import com.iqoominimal.launcher.model.TextAlignOption
import com.iqoominimal.launcher.service.LivePillNotificationService
import com.iqoominimal.launcher.service.LivePillState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LauncherRoot(viewModel: LauncherViewModel) {
    val state by viewModel.uiState.collectAsState()
    val livePill by LivePillNotificationService.pillState.collectAsState()

    val bgColor = when (state.theme) {
        LauncherTheme.OLED_BLACK -> Color(0xFF000000)
        LauncherTheme.DARK -> Color(0xFF121212)
        LauncherTheme.LIGHT -> Color(0xFFF5F5F5)
    }
    val fgColor = when (state.theme) {
        LauncherTheme.OLED_BLACK, LauncherTheme.DARK -> Color(0xFFF2F2F2)
        LauncherTheme.LIGHT -> Color(0xFF141414)
    }
    val mutedColor = fgColor.copy(alpha = 0.62f)

    BackHandler(enabled = state.screenMode != ScreenMode.HOME) {
        if (state.showHiddenApps) viewModel.toggleShowHiddenApps()
        viewModel.setScreenMode(ScreenMode.HOME)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        AnimatedContent(
            targetState = state.screenMode,
            label = "screen_transition"
        ) { mode ->
            when (mode) {
                ScreenMode.HOME -> HomeScreen(
                    state = state,
                    livePill = livePill,
                    fgColor = fgColor,
                    mutedColor = mutedColor,
                    onOpenDrawer = { viewModel.setScreenMode(ScreenMode.DRAWER) },
                    onOpenSettings = { viewModel.setScreenMode(ScreenMode.SETTINGS) },
                    onLaunchApp = viewModel::launchApp,
                    onLaunchPackage = viewModel::launchPackage,
                    onOpenClock = viewModel::openClock,
                    onOpenCalendar = viewModel::openCalendar,
                    onDoubleTapLock = viewModel::triggerDoubleTapLock,
                    onExpandNotifications = viewModel::expandNotifications,
                    onOpenRecents = { viewModel.openRecents() },
                    onRemoveFromHome = viewModel::removeFromHome
                )

                ScreenMode.DRAWER -> AppDrawerScreen(
                    state = state,
                    apps = viewModel.filteredDrawerApps(),
                    fgColor = fgColor,
                    mutedColor = mutedColor,
                    onQueryChange = viewModel::updateSearchQuery,
                    onLaunchApp = viewModel::launchApp,
                    onPinToHome = viewModel::pinToHome,
                    onRenameApp = viewModel::renameApp,
                    onToggleHide = viewModel::toggleHideApp,
                    onAppInfo = viewModel::openAppInfo,
                    onUninstall = viewModel::uninstallApp,
                    onClose = { viewModel.setScreenMode(ScreenMode.HOME) }
                )

                ScreenMode.SETTINGS -> SettingsScreen(
                    state = state,
                    fgColor = fgColor,
                    mutedColor = mutedColor,
                    viewModel = viewModel,
                    onBack = { viewModel.setScreenMode(ScreenMode.HOME) }
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen(
    state: LauncherUiState,
    livePill: LivePillState,
    fgColor: Color,
    mutedColor: Color,
    onOpenDrawer: () -> Unit,
    onOpenSettings: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onLaunchPackage: (String) -> Unit,
    onOpenClock: () -> Unit,
    onOpenCalendar: () -> Unit,
    onDoubleTapLock: () -> Unit,
    onExpandNotifications: () -> Unit,
    onOpenRecents: () -> Boolean,
    onRemoveFromHome: (String) -> Unit
) {
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = Date()
            delay(15_000L)
        }
    }

    val topSafePadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val bottomGesturePadding = WindowInsets.systemGestures.union(WindowInsets.navigationBars)
        .asPaddingValues()
        .calculateBottomPadding()
    val bottomZonePx = with(LocalDensity.current) { (bottomGesturePadding + 28.dp).toPx() }

    val horizontalAlign = when (state.textAlign) {
        TextAlignOption.LEFT -> Alignment.Start
        TextAlignOption.CENTER -> Alignment.CenterHorizontally
        TextAlignOption.RIGHT -> Alignment.End
    }
    val textAlign = when (state.textAlign) {
        TextAlignOption.LEFT -> TextAlign.Start
        TextAlignOption.CENTER -> TextAlign.Center
        TextAlignOption.RIGHT -> TextAlign.End
    }

    var verticalDrag by remember { mutableFloatStateOf(0f) }
    var horizontalDrag by remember { mutableFloatStateOf(0f) }
    var dragStartedInSystemBottomZone by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { onDoubleTapLock() },
                    onLongPress = { onOpenSettings() }
                )
            }
            .pointerInput(bottomZonePx) {
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        verticalDrag = 0f
                        dragStartedInSystemBottomZone = offset.y > (size.height - bottomZonePx)
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (!dragStartedInSystemBottomZone) {
                            verticalDrag += dragAmount
                        }
                    },
                    onDragEnd = {
                        if (!dragStartedInSystemBottomZone) {
                            when {
                                verticalDrag < -110f -> onOpenDrawer()
                                verticalDrag > 110f -> onExpandNotifications()
                            }
                        }
                        verticalDrag = 0f
                    }
                )
            }
            .pointerInput(state.swipeLeftPkg, state.swipeRightPkg) {
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDrag = 0f },
                    onHorizontalDrag = { _, dragAmount -> horizontalDrag += dragAmount },
                    onDragEnd = {
                        when {
                            horizontalDrag < -120f -> onLaunchPackage(state.swipeLeftPkg)
                            horizontalDrag > 120f -> onLaunchPackage(state.swipeRightPkg)
                        }
                        horizontalDrag = 0f
                    }
                )
            }
            .padding(
                top = topSafePadding + 14.dp,
                bottom = bottomGesturePadding + 12.dp,
                start = 28.dp,
                end = 28.dp
            ),
        horizontalAlignment = horizontalAlign
    ) {
        AnimatedVisibility(
            visible = state.showLivePill && livePill.isActive,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            Surface(
                color = fgColor.copy(alpha = 0.10f),
                shape = RoundedCornerShape(50),
                modifier = Modifier
                    .padding(bottom = 14.dp)
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                    .clip(RoundedCornerShape(50))
                    .clickable { onLaunchPackage(livePill.packageName) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = livePill.title,
                        color = fgColor,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (livePill.subtitle.isNotBlank()) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "• ${livePill.subtitle}",
                            color = mutedColor,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        val timeText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        val dateText = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)

        Text(
            text = timeText,
            color = fgColor,
            fontSize = 44.sp,
            fontWeight = FontWeight.Light,
            textAlign = textAlign,
            modifier = Modifier.clickable { onOpenClock() }
        )
        Text(
            text = dateText,
            color = mutedColor,
            fontSize = 15.sp,
            textAlign = textAlign,
            modifier = Modifier
                .padding(top = 2.dp)
                .clickable { onOpenCalendar() }
        )

        Spacer(modifier = Modifier.weight(1f))

        Column(
            horizontalAlignment = horizontalAlign,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            state.homeApps.forEach { app ->
                Text(
                    text = app.displayName,
                    color = fgColor,
                    fontSize = state.fontSizeSp.sp,
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onRemoveFromHome(app.packageName) }
                        )
                        .padding(vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (state.showGestureHintBar) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { onOpenRecents() }) {
                    Icon(
                        imageVector = Icons.Rounded.ViewCarousel,
                        contentDescription = "Recents",
                        tint = mutedColor
                    )
                }
                IconButton(onClick = onOpenDrawer) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = "All Apps",
                        tint = mutedColor
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = mutedColor
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppDrawerScreen(
    state: LauncherUiState,
    apps: List<AppInfo>,
    fgColor: Color,
    mutedColor: Color,
    onQueryChange: (String) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onPinToHome: (String) -> Unit,
    onRenameApp: (String, String) -> Unit,
    onToggleHide: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onClose: () -> Unit
) {
    val topSafePadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val bottomSafePadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var selectedApp by remember { mutableStateOf<AppInfo?>(null) }
    var renameTarget by remember { mutableStateOf<AppInfo?>(null) }
    var renameText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(
                top = topSafePadding + 16.dp,
                bottom = bottomSafePadding,
                start = 24.dp,
                end = 24.dp
            )
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            BasicTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(color = fgColor, fontSize = 20.sp),
                cursorBrush = SolidColor(fgColor),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    if (state.searchQuery.isEmpty()) {
                        Text(
                            text = if (state.showHiddenApps) "Hidden apps..." else "Search apps...",
                            color = mutedColor,
                            fontSize = 20.sp
                        )
                    }
                    inner()
                }
            )
            TextButton(onClick = onClose) {
                Text("Close", color = mutedColor)
            }
        }

        HorizontalDivider(
            modifier = Modifier.padding(vertical = 10.dp),
            color = fgColor.copy(alpha = 0.14f)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(apps, key = { it.packageName }) { app ->
                Text(
                    text = app.displayName,
                    color = fgColor,
                    fontSize = (state.fontSizeSp - 2).coerceAtLeast(16).sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { onLaunchApp(app) },
                            onLongClick = { selectedApp = app }
                        )
                        .padding(vertical = 6.dp)
                )
            }
        }
    }

    selectedApp?.let { app ->
        AlertDialog(
            onDismissRequest = { selectedApp = null },
            title = { Text(app.displayName) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { onPinToHome(app.packageName); selectedApp = null }) {
                        Text("Pin to Home")
                    }
                    TextButton(onClick = {
                        renameTarget = app
                        renameText = app.displayName
                        selectedApp = null
                    }) {
                        Text("Rename")
                    }
                    TextButton(onClick = { onToggleHide(app.packageName); selectedApp = null }) {
                        Text(if (app.isHidden) "Unhide" else "Hide")
                    }
                    TextButton(onClick = { onAppInfo(app.packageName); selectedApp = null }) {
                        Text("App Info")
                    }
                    TextButton(onClick = { onUninstall(app.packageName); selectedApp = null }) {
                        Text("Uninstall")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedApp = null }) { Text("Cancel") }
            }
        )
    }

    renameTarget?.let { app ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename ${app.label}") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onRenameApp(app.packageName, renameText)
                    renameTarget = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsScreen(
    state: LauncherUiState,
    fgColor: Color,
    mutedColor: Color,
    viewModel: LauncherViewModel,
    onBack: () -> Unit
) {
    val topSafePadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
        .calculateTopPadding()
    val bottomSafePadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                top = topSafePadding + 16.dp,
                bottom = bottomSafePadding + 16.dp,
                start = 24.dp,
                end = 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "iQOO Minimal",
                    color = fgColor,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        viewModel.toggleShowHiddenApps()
                        viewModel.setScreenMode(ScreenMode.DRAWER)
                    }
                )
                TextButton(onClick = onBack) { Text("Done", color = mutedColor) }
            }
            Text(
                text = "Tap title above to view hidden apps",
                color = mutedColor,
                fontSize = 12.sp
            )
        }

        item {
            SettingRow("Theme", state.theme.label, fgColor, mutedColor) {
                viewModel.cycleTheme()
            }
        }
        item {
            SettingRow("Alignment", state.textAlign.label, fgColor, mutedColor) {
                viewModel.cycleTextAlign()
            }
        }
        item {
            Column {
                Text("Font Size: ${state.fontSizeSp}sp", color = fgColor, fontSize = 16.sp)
                Slider(
                    value = state.fontSizeSp.toFloat(),
                    onValueChange = { viewModel.setFontSize(it.toInt()) },
                    valueRange = 16f..30f
                )
            }
        }
        item {
            Column {
                Text("Home Apps: ${state.homeAppCount}", color = fgColor, fontSize = 16.sp)
                Slider(
                    value = state.homeAppCount.toFloat(),
                    onValueChange = { viewModel.setHomeAppCount(it.toInt()) },
                    valueRange = 0f..10f,
                    steps = 9
                )
            }
        }
        item {
            SettingToggle("Auto-launch single search match", state.autoLaunchSingleMatch, fgColor) {
                viewModel.toggleAutoLaunch(it)
            }
        }
        item {
            SettingToggle("Minimalist Live Pill (below Origin Island)", state.showLivePill, fgColor) {
                viewModel.toggleLivePill(it)
            }
        }
        item {
            SettingToggle("Double-tap to lock screen", state.doubleTapLock, fgColor) {
                viewModel.toggleDoubleTapLock(it)
            }
        }
        item {
            SettingToggle("Bottom Quick-Access & Recents Bar", state.showGestureHintBar, fgColor) {
                viewModel.toggleGestureHintBar(it)
            }
        }

        item {
            HorizontalDivider(color = fgColor.copy(alpha = 0.14f))
            Spacer(Modifier.height(8.dp))
            Text(
                text = "iQOO / OriginOS 6 Setup",
                color = fgColor,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "1. Set Default Home App\n2. Enable 'Replace system home screen' in Security settings\n3. Enable Accessibility & Notification access for Lock/Recents/Live Pill",
                color = mutedColor,
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = viewModel::openSystemDefaultHomeSettings) {
                    Text("Open Default Home App Settings")
                }
                TextButton(onClick = viewModel::openSecuritySettings) {
                    Text("Open Security Settings (Replace System Home)")
                }
                TextButton(onClick = viewModel::openAccessibilitySettings) {
                    Text("Enable Accessibility Service (Lock & Recents)")
                }
                TextButton(onClick = viewModel::openNotificationListenerSettings) {
                    Text("Enable Notification Access (Live Pill)")
                }
            }
        }
    }
}

@Composable
private fun SettingRow(
    title: String,
    value: String,
    fgColor: Color,
    mutedColor: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = fgColor, fontSize = 16.sp)
        Text(value, color = mutedColor, fontSize = 15.sp)
    }
}

@Composable
private fun SettingToggle(
    title: String,
    checked: Boolean,
    fgColor: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = fgColor, fontSize = 16.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
