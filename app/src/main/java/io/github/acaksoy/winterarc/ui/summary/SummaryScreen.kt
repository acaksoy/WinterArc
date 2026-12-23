package io.github.acaksoy.winterarc.ui.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import io.github.acaksoy.winterarc.AppContainer
import io.github.acaksoy.winterarc.data.repo.WorkoutSummary
import io.github.acaksoy.winterarc.ui.SummaryRoute
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.Eyebrow
import io.github.acaksoy.winterarc.ui.components.OutlinePill
import io.github.acaksoy.winterarc.ui.components.PrimaryButton
import io.github.acaksoy.winterarc.ui.components.SegmentedSwitch
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SummaryViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val sessionId = handle.toRoute<SummaryRoute>().sessionId
    val report: StateFlow<WorkoutReport?> = c.workoutReport(sessionId).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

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

enum class ReportTab { OVERVIEW, CHANGES, SETS }

@Composable
fun SummaryScreen(onDone: () -> Unit) {
    val vm = appViewModel { c, h -> SummaryViewModel(c, h) }
    val report by vm.report.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(ReportTab.OVERVIEW) }
    val r = report ?: return
    val summary = vm.summary ?: return
    SummaryContent(r, summary, tab, vm.answer, onTab = { tab = it }, onAnswer = vm::answer, onDone = onDone)
}

@Composable
fun SummaryContent(
    report: WorkoutReport,
    summary: WorkoutSummary,
    tab: ReportTab,
    answer: Boolean?,
    onTab: (ReportTab) -> Unit,
    onAnswer: (Boolean) -> Unit,
    onDone: () -> Unit,
) {
    val changeCount = summary.planChanges.sumOf { it.count }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 4.dp)) {
            Eyebrow("Workout complete")
            Text(report.full.session.planName, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp))
            SegmentedSwitch(
                ReportTab.entries, tab,
                label = {
                    when (it) {
                        ReportTab.OVERVIEW -> "Overview"
                        ReportTab.CHANGES -> if (changeCount == 0) "Changes" else "Changes · $changeCount"
                        ReportTab.SETS -> "Sets"
                    }
                },
                onSelect = onTab,
            )
        }
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when (tab) {
                ReportTab.OVERVIEW -> reportOverview(report)
                ReportTab.CHANGES -> reportChanges(summary.planChanges, summary.planStillExists)
                ReportTab.SETS -> reportSets(report)
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
            if (summary.planStillExists && changeCount > 0 && answer == null) {
                Text("Update the plan with these changes?", style = MaterialTheme.typography.titleMedium)
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinePill("Keep plan", { onAnswer(false) }, Modifier.weight(1f))
                    OutlinePill("Update plan", { onAnswer(true) }, Modifier.weight(1f), highlighted = true)
                }
            } else {
                if (answer != null) {
                    Text(
                        if (answer) "Plan updated" else "Plan kept as it was",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (answer) WaColors.AccentText else WaColors.Muted,
                        modifier = Modifier.padding(bottom = 10.dp),
                    )
                }
                PrimaryButton("Done", onDone)
            }
        }
    }
}
