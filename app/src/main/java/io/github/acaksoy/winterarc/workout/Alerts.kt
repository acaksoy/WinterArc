package io.github.acaksoy.winterarc.workout

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Build
import android.os.PowerManager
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

    private val audio = context.getSystemService(AudioManager::class.java)
    private var restSound: MediaPlayer? = null

    /**
     * Rest is over: two firm pulses and a loud call. It plays as an alarm, so it uses the alarm
     * volume and is heard with the phone on silent, and it asks other apps to turn their music
     * down while it plays.
     */
    fun restOver() {
        vibrate(longArrayOf(0, 400, 180, 400), alarm = true)
        stopRestSound()
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val player = runCatching {
            MediaPlayer.create(context, R.raw.rest_over, attributes, audio.generateAudioSessionId())
        }.getOrNull() ?: return
        val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .build()
        restSound = player
        // The rest's own wake lock ends right after the alert starts; keep the CPU on until it is over.
        player.setWakeMode(context, PowerManager.PARTIAL_WAKE_LOCK)
        player.setOnCompletionListener { done ->
            done.release()
            if (restSound === done) restSound = null
            audio.abandonAudioFocusRequest(focus)
        }
        audio.requestAudioFocus(focus) // play even if another app keeps the focus
        player.start()
    }

    private fun stopRestSound() {
        restSound?.release()
        restSound = null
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

    private fun vibrate(pattern: LongArray, alarm: Boolean = false) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(pattern, -1)
        if (Build.VERSION.SDK_INT >= 33) {
            v.vibrate(effect, VibrationAttributes.createForUsage(if (alarm) VibrationAttributes.USAGE_ALARM else VibrationAttributes.USAGE_NOTIFICATION))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(
                effect,
                AudioAttributes.Builder()
                    .setUsage(if (alarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_NOTIFICATION_EVENT)
                    .build(),
            )
        }
    }
}
