package io.github.acaksoy.winterarc.ui.components

import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.container
import io.github.acaksoy.winterarc.domain.RecordToast
import io.github.acaksoy.winterarc.domain.shownValue
import io.github.acaksoy.winterarc.domain.title
import io.github.acaksoy.winterarc.ui.theme.WaColors
import io.github.acaksoy.winterarc.workout.Alerts
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withTimeoutOrNull

/** Longest wait for the record sound to end: the slowed wheel sound is about 4.4 s. */
private const val MAX_WAIT_FOR_SOUND_MS = 5_500L

/** How long the toast stays after the sound ends. */
private const val STAY_AFTER_SOUND_MS = 1_300L

/** When several exercises set records at once, each next toast taps this long after it appears. */
private const val NEXT_TOAST_TAP_DELAY_MS = 350L

private val ToastShape = RoundedCornerShape(14.dp)

/**
 * Listens for new records anywhere in the app and shows the record toast at the top of the
 * screen: the wheel spins while its sound plays, then a light tap and a small pop of the values
 * say what the record was. A newer record replaces the one on screen.
 */
@Composable
fun CelebrationHost(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = context.container
    val alerts = remember { Alerts(context.applicationContext) }
    var toast by remember { mutableStateOf<RecordToast?>(null) }
    var lastToast by remember { mutableStateOf<RecordToast?>(null) }
    var pops by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        container.celebrations.collectLatest { hits ->
            RecordToast.from(hits).forEachIndexed { i, next ->
                toast = next
                lastToast = next
                if (i == 0) {
                    val soundEnded = CompletableDeferred<Unit>()
                    alerts.record { soundEnded.complete(Unit) }
                    withTimeoutOrNull(MAX_WAIT_FOR_SOUND_MS) { soundEnded.await() }
                } else {
                    delay(NEXT_TOAST_TAP_DELAY_MS)
                    alerts.tap()
                }
                pops++
                delay(STAY_AFTER_SOUND_MS)
            }
            toast = null
        }
    }
    DisposableEffect(Unit) { onDispose { alerts.stopRecordSounds() } }

    val still = rememberReduceMotion()
    AnimatedVisibility(
        visible = toast != null,
        enter = if (still) fadeIn() else slideInVertically { -it * 2 } + fadeIn(),
        exit = if (still) fadeOut() else slideOutVertically { -it * 2 } + fadeOut(),
        modifier = modifier,
    ) {
        lastToast?.let { RecordToastCard(it, popKey = pops) }
    }
}

/**
 * The record toast (design A): wheel, "New PR", the exercise, then one row per new record
 * ("Best weight   62.5 kg"), so a set that beats weight and reps shows both together.
 * The values pop once each time [popKey] changes (when the sound ends).
 */
@Composable
fun RecordToastCard(toast: RecordToast, modifier: Modifier = Modifier, popKey: Int = 0) {
    val still = rememberReduceMotion()
    val pop = remember { Animatable(1f) }
    LaunchedEffect(popKey) {
        if (popKey == 0 || still) return@LaunchedEffect
        pop.animateTo(1.22f, tween(110))
        pop.animateTo(1f, tween(260))
    }
    Row(
        modifier
            .widthIn(max = 440.dp)
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .shadow(10.dp, ToastShape)
            .clip(ToastShape)
            .background(WaColors.Raised)
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clearAndSetSemantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = toast.hits.joinToString(
                    prefix = "${toast.headline}. ${toast.exerciseName}. ",
                ) { "${it.title}: ${it.shownValue}" }
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        RecordWheel(Modifier.size(36.dp))
        Column(Modifier.weight(1f)) {
            Eyebrow(toast.headline, color = WaColors.Record)
            Text(
                toast.exerciseName,
                style = MaterialTheme.typography.labelMedium,
                color = WaColors.Text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            toast.hits.forEach { hit ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        hit.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = WaColors.Muted,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        hit.shownValue,
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 22.sp),
                        color = WaColors.Record,
                        maxLines = 1,
                        modifier = Modifier.graphicsLayer {
                            scaleX = pop.value
                            scaleY = pop.value
                            transformOrigin = TransformOrigin(1f, 0.5f)
                        },
                    )
                }
            }
        }
    }
}

/** Plays res/drawable-nodpi/record_wheel.webp; holds the first frame when animations are off. */
@Composable
fun RecordWheel(modifier: Modifier = Modifier, description: String? = null) {
    val resources = LocalResources.current
    val still = rememberReduceMotion()
    // Decoded at the size it is shown: several record sets can spin at the same time.
    val px = with(LocalDensity.current) { 40.dp.roundToPx() }
    val drawable = remember {
        runCatching {
            ImageDecoder.decodeDrawable(ImageDecoder.createSource(resources, R.drawable.record_wheel)) { decoder, _, _ ->
                decoder.setTargetSize(px, px)
            }
        }.getOrNull()
    } ?: run {
        Spacer(modifier) // keep the layout even if the image can't load
        return
    }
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
    Canvas(modifier.clearAndSetSemantics { if (description != null) contentDescription = description }) {
        frame // read so each new frame redraws
        drawable.setBounds(0, 0, size.width.toInt(), size.height.toInt())
        drawIntoCanvas { drawable.draw(it.nativeCanvas) }
    }
}
