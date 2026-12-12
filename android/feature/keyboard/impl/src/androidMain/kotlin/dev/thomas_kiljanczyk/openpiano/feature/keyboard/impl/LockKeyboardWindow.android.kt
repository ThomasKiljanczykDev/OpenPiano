package dev.thomas_kiljanczyk.openpiano.feature.keyboard.impl

import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.runtime.Composable
import dev.thomas_kiljanczyk.openpiano.core.ui.LockDisplayCutoutMode
import dev.thomas_kiljanczyk.openpiano.core.ui.LockScreenOrientation

@Composable
internal actual fun LockKeyboardWindow() {
    LockScreenOrientation(ActivityInfo.SCREEN_ORIENTATION_USER_LANDSCAPE)
    LockDisplayCutoutMode(WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS)
}
