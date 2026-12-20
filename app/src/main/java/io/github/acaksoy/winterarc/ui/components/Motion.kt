package io.github.acaksoy.winterarc.ui.components

import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** Tests can force still frames; null means "ask the system". */
val LocalReduceMotionOverride = compositionLocalOf<Boolean?> { null }

/** True when the system "Remove animations" / animator scale 0 setting is on. */
@Composable
fun rememberReduceMotion(): Boolean {
    LocalReduceMotionOverride.current?.let { return it }
    val context = LocalContext.current
    return remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
