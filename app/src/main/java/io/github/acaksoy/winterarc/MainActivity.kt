package io.github.acaksoy.winterarc

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.lifecycleScope
import io.github.acaksoy.winterarc.ui.WinterArcRoot
import io.github.acaksoy.winterarc.ui.theme.WinterArcTheme
import io.github.acaksoy.winterarc.workout.WorkoutService
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val openWorkout = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) openWorkout.value = intent.getBooleanExtra(EXTRA_OPEN_WORKOUT, false)
        setContent {
            WinterArcTheme {
                WinterArcRoot(openWorkout = openWorkout.value, onWorkoutOpened = { openWorkout.value = false })
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_WORKOUT, false)) openWorkout.value = true
    }

    override fun onStart() {
        super.onStart()
        // A workout may still be running from before the app was closed: bring its timer back.
        lifecycleScope.launch {
            if (container.workouts.getActive() != null) WorkoutService.start(this@MainActivity)
        }
    }

    companion object {
        const val EXTRA_OPEN_WORKOUT = "open_workout"
    }
}
