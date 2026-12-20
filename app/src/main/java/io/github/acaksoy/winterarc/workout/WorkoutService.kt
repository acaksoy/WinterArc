package io.github.acaksoy.winterarc.workout

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.PowerManager
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import io.github.acaksoy.winterarc.MainActivity
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.container
import io.github.acaksoy.winterarc.data.db.SessionEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/**
 * Runs while a workout is in progress so the rest countdown keeps going with the screen locked or
 * the app in the background. All state lives in the database; this service only watches it, shows
 * the ongoing notification and fires the rest-over alert (holding a wake lock just for the rest).
 */
class WorkoutService : LifecycleService() {
    private var restJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private lateinit var alerts: Alerts

    override fun onCreate() {
        super.onCreate()
        alerts = Alerts(this)
        createChannel(this)
        goForeground(baseNotification().setContentTitle("Workout in progress").build())

        lifecycleScope.launch {
            container.workouts.active.distinctUntilChanged().collect { session ->
                if (session == null) {
                    stopSelfCompletely()
                } else {
                    showNotification(session)
                    scheduleRestEnd(session)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        val action = intent?.action
        if (action == ACTION_SKIP_REST || action == ACTION_ADD_30) {
            lifecycleScope.launch {
                val active = container.workouts.getActive() ?: return@launch
                if (action == ACTION_SKIP_REST) container.workouts.skipRest(active.id)
                else container.workouts.extendRest(active.id, 30)
            }
        }
        return START_STICKY
    }

    private fun scheduleRestEnd(session: SessionEntity) {
        restJob?.cancel()
        val endsAt = session.restEndsAt
        if (endsAt == null) {
            releaseWakeLock()
            return
        }
        restJob = lifecycleScope.launch {
            val remaining = endsAt - System.currentTimeMillis()
            if (remaining > 0) {
                holdWakeLock(remaining + 15_000)
                delay(remaining)
            }
            // Don't buzz for a rest that ended long ago (e.g. the app was killed and came back later).
            if (System.currentTimeMillis() - endsAt < 60_000) alerts.restOver()
            container.workouts.completeRest(session.id)
            releaseWakeLock()
        }
    }

    private fun showNotification(s: SessionEntity) {
        val builder = baseNotification()
        val endsAt = s.restEndsAt
        if (endsAt != null && endsAt > System.currentTimeMillis()) {
            builder.setContentTitle("Rest · ${s.planName}")
                .setContentText("Next set when the timer hits zero")
                .setWhen(endsAt)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .addAction(0, "+30 s", actionIntent(ACTION_ADD_30))
                .addAction(0, "Skip rest", actionIntent(ACTION_SKIP_REST))
        } else {
            builder.setContentTitle("${s.planName} · in progress")
                .setContentText("Started ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.startedAt))}")
                .setWhen(s.startedAt)
                .setUsesChronometer(true)
        }
        if (canNotify()) {
            try {
                NotificationManagerCompat.from(this).notify(NOTIFICATION_ID, builder.build())
            } catch (_: SecurityException) {
                // Permission was revoked a moment ago; the timer keeps running without the notification.
            }
        }
    }

    private fun baseNotification() = NotificationCompat.Builder(this, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_timer)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setShowWhen(true)
        .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
        .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
        .setContentIntent(
            PendingIntent.getActivity(
                this, 0,
                Intent(this, MainActivity::class.java).putExtra(MainActivity.EXTRA_OPEN_WORKOUT, true)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )

    private fun actionIntent(action: String) = PendingIntent.getService(
        this, action.hashCode(),
        Intent(this, WorkoutService::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun goForeground(notification: android.app.Notification) {
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    private fun canNotify() = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun holdWakeLock(timeoutMs: Long) {
        releaseWakeLock()
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "WinterArc:rest")
            .apply { acquire(timeoutMs) }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun stopSelfCompletely() {
        restJob?.cancel()
        releaseWakeLock()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        releaseWakeLock()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "workout"
        const val NOTIFICATION_ID = 42
        const val ACTION_SKIP_REST = "io.github.acaksoy.winterarc.SKIP_REST"
        const val ACTION_ADD_30 = "io.github.acaksoy.winterarc.ADD_30"

        /** Call from the foreground (starting or resuming a workout). Safe to call repeatedly. */
        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, WorkoutService::class.java))
            } catch (e: IllegalStateException) {
                // Android refuses to start foreground services from the background; the next
                // time the app is opened it will try again.
                Log.w("WorkoutService", "Could not start", e)
            }
        }

        fun createChannel(context: Context) {
            val channel = NotificationChannel(CHANNEL_ID, "Workout timer", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Shows the workout clock and rest countdown"
                setShowBadge(false)
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}
