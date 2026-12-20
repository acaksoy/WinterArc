package io.github.acaksoy.winterarc.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.container
import io.github.acaksoy.winterarc.ui.theme.WaColors
import io.github.acaksoy.winterarc.workout.Alerts
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val ANIMATION_MS = 3_000L

/**
 * Listens for new records anywhere in the app: shows the snackbar, buzzes, plays the record sound
 * and puts the record wheel over the screen for about three seconds.
 */
@Composable
fun CelebrationHost(snackbars: SnackbarHostState) {
    val context = LocalContext.current
    val container = context.container
    val alerts = remember { Alerts(context.applicationContext) }
    var generation by remember { mutableIntStateOf(0) }
    var showing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        container.celebrations.collect { hits ->
            alerts.record()
            val mine = ++generation
            showing = true
            launch { snackbars.showSnackbar(hits.joinToString("\n") { it.message }) }
            launch {
                delay(ANIMATION_MS)
                if (generation == mine) showing = false
            }
        }
    }

    AnimatedVisibility(showing, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            RecordWheel(Modifier.size(260.dp))
        }
    }
}

/** Plays res/drawable-nodpi/record_wheel.webp; holds the first frame when animations are off. */
@Composable
fun RecordWheel(modifier: Modifier = Modifier) {
    val resources = LocalResources.current
    val still = rememberReduceMotion()
    val drawable = remember {
        runCatching {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(resources, R.drawable.record_wheel))
        }.getOrNull()
    } ?: return
    var frame by remember { mutableIntStateOf(0) }
    DisposableEffect(drawable) {
        val handler = Handler(Looper.getMainLooper())
        drawable.callback = object : Drawable.Callback {
            override fun invalidateDrawable(who: Drawable) { frame++ }
            override fun scheduleDrawable(who: Drawable, what: Runnable, `when`: Long) { handler.postAtTime(what, `when`) }
            override fun unscheduleDrawable(who: Drawable, what: Runnable) { handler.removeCallbacks(what) }
        }
        val anim = drawable as? AnimatedImageDrawable
        if (anim != null && !still) {
            anim.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
            anim.start()
        }
        onDispose {
            anim?.stop()
            drawable.callback = null
        }
    }
    Canvas(modifier.clearAndSetSemantics {}) {
        frame // read so each new frame redraws
        drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        drawIntoCanvas { drawable.draw(it.nativeCanvas) }
    }
}

@Composable
fun WaSnackbarHost(state: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(state, modifier) { data ->
        Snackbar(containerColor = WaColors.Raised, contentColor = WaColors.Text, shape = CardShape) {
            Text(data.visuals.message, style = MaterialTheme.typography.titleSmall, color = WaColors.Accent)
        }
    }
}
