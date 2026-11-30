package com.iqoominimal.launcher.model

data class AppInfo(
    val label: String,
    val customLabel: String,
    val packageName: String,
    val activityName: String,
    val isHidden: Boolean = false
) {
    val displayName: String
        get() = customLabel.ifBlank { label }
}

enum class LauncherTheme(val label: String) {
    OLED_BLACK("OLED Black"),
    DARK("Dark"),
    LIGHT("Light")
}

enum class TextAlignOption(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right")
}
