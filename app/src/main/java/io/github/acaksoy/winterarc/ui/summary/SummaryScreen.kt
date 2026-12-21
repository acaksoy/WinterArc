package io.github.acaksoy.winterarc.ui.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import io.github.acaksoy.winterarc.AppContainer
import io.github.acaksoy.winterarc.data.db.SessionFull
import io.github.acaksoy.winterarc.data.repo.WorkoutSummary
import io.github.acaksoy.winterarc.ui.SummaryRoute
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.Eyebrow
import io.github.acaksoy.winterarc.ui.components.PrimaryButton
import io.github.acaksoy.winterarc.ui.components.WaCard
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SummaryViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val sessionId = handle.toRoute<SummaryRoute>().sessionId
    val full: StateFlow<SessionFull?> = c.workouts.observe(sessionId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    /** Plan changes as they were when the workout ended (computed once, before any answer). */
    var summary by mutableStateOf<WorkoutSummary?>(null)
        private set

    /** null: not answered yet; true: plan updated; false: plan kept. */
    var answer by mutableStateOf<Boolean?>(handle.get<Boolean>("answer"))
        private set

    private val savedState = handle

    init {
        viewModelScope.launch { summary = c.workouts.summary(sessionId) }
    }

    fun answer(updatePlan: Boolean) {
        answer = updatePlan
        savedState["answer"] = updatePlan
        if (updatePlan) c.appScope.launch { c.workouts.applyToPlan(sessionId) }
    }
}

@Composable
fun SummaryScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> SummaryViewModel(c, h) }
    val full by vm.full.collectAsStateWithLifecycle()
    val summary = vm.summary
    val f = full

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "title") {
                Eyebrow("Workout complete")
                Text(f?.session?.planName ?: "", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
            }
            if (summary != null) {
                item(key = "changes") {
                    WaCard {
                        Text("What changed", style = MaterialTheme.typography.titleMedium)
                        val lines = summary.planChanges
                        if (lines.isEmpty()) {
                            Text(
                                if (summary.planStillExists) "Everything went to plan" else "The plan this workout came from was deleted",
                                style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted, modifier = Modifier.padding(top = 4.dp),
                            )
                        } else {
                            lines.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp)) }
                        }
                        when (vm.answer) {
                            true -> Text("Plan updated", style = MaterialTheme.typography.bodySmall, color = WaColors.AccentText, modifier = Modifier.padding(top = 8.dp))
                            false -> Text("Plan kept as it was", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = Modifier.padding(top = 8.dp))
                            null -> Unit
                        }
                    }
                }
            }
            if (f != null) sessionReport(f)
        }
        PrimaryButton("Done", onDone, Modifier.padding(20.dp))
    }

    if (summary != null && summary.planStillExists && summary.planChanges.isNotEmpty() && vm.answer == null) {
        AlertDialog(
            onDismissRequest = {},
            properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
            containerColor = WaColors.Card,
            title = { Text("Update the plan with these changes?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column {
                    summary.planChanges.take(6).forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium, color = WaColors.Text) }
                    if (summary.planChanges.size > 6) Text("…and ${summary.planChanges.size - 6} more", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                }
            },
            confirmButton = { TextButton(onClick = { vm.answer(true) }) { Text("Yes", color = WaColors.AccentText, style = MaterialTheme.typography.labelLarge) } },
            dismissButton = { TextButton(onClick = { vm.answer(false) }) { Text("No", color = WaColors.Text, style = MaterialTheme.typography.labelLarge) } },
        )
    }
}
