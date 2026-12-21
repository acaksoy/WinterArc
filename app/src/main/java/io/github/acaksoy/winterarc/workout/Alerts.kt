package io.github.acaksoy.winterarc.workout

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import io.github.acaksoy.winterarc.R

/** Record wheel sound speed: 0.75 stretches the 3.3 s clip to about 4.4 s at the same pitch. */
const val WHEEL_SPEED = 0.75f

/** Sound + vibration for rest-over and records. */
class Alerts(private val context: Context) {
    private val vibrator: Vibrator? =
        if (Build.VERSION.SDK_INT >= 31) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    /** Rest is over: two firm pulses plus the phone's default notification sound. */
    fun restOver() {
        vibrate(longArrayOf(0, 400, 180, 400))
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return@runCatching
            RingtoneManager.getRingtone(context, uri)?.apply {
                audioAttributes = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                play()
            }
        }
    }

    private var wheel: MediaPlayer? = null

    /**
     * New record: a short buzz and the record wheel sound, slowed to [WHEEL_SPEED] with its pitch
     * kept, then a light tap. [onSoundEnd] runs on the main thread when the sound ends (straight
     * away if it can't play).
     */
    fun record(onSoundEnd: () -> Unit = {}) {
        vibrate(longArrayOf(0, 60, 70, 140))
        stopRecordSounds()
        val player = runCatching { MediaPlayer.create(context, R.raw.record_wheel) }.getOrNull()
        if (player == null) {
            tap()
            onSoundEnd()
            return
        }
        wheel = player
        player.setOnCompletionListener { done ->
            done.release()
            if (wheel === done) wheel = null
            tap()
            onSoundEnd()
        }
        try {
            player.playbackParams = player.playbackParams.setSpeed(WHEEL_SPEED).setPitch(1f)
        } catch (_: RuntimeException) {
            // Speed change not supported here: play at normal speed.
        }
        player.start()
    }

    /** A light tap, e.g. when the next record toast of a finished workout appears. */
    fun tap() = vibrate(longArrayOf(0, 25))

    /** Cuts the record sound if it is still playing, e.g. when a newer record replaces the toast. */
    fun stopRecordSounds() {
        wheel?.release()
        wheel = null
    }

    private fun vibrate(pattern: LongArray) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(pattern, -1)
        if (Build.VERSION.SDK_INT >= 33) {
            v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_NOTIFICATION))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(effect, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build())
        }
    }
}
