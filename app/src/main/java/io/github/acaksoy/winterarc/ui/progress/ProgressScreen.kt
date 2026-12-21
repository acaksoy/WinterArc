package io.github.acaksoy.winterarc.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import io.github.acaksoy.winterarc.AppContainer
import io.github.acaksoy.winterarc.data.db.ExerciseBest
import io.github.acaksoy.winterarc.data.db.ExerciseSessionStat
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.domain.Metric
import io.github.acaksoy.winterarc.domain.ProgressMath
import io.github.acaksoy.winterarc.domain.Range
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.CardShape
import io.github.acaksoy.winterarc.ui.components.EmptyHint
import io.github.acaksoy.winterarc.ui.components.Eyebrow
import io.github.acaksoy.winterarc.ui.components.LineChart
import io.github.acaksoy.winterarc.ui.components.rememberNow
import io.github.acaksoy.winterarc.ui.theme.MinTouch
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn

data class ProgressUi(
    val exercises: List<ExerciseBest>,
    val selected: ExerciseBest?,
    val stats: List<ExerciseSessionStat>,
    val metric: Metric,
    val range: Range,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProgressViewModel(c: AppContainer) : ViewModel() {
    private val selectedId = MutableStateFlow<Long?>(null)
    private val metric = MutableStateFlow(Metric.WEIGHT)
    private val range = MutableStateFlow(Range.MONTH)
    private val exercises = c.stats.exercisesWithHistory()

    private val selected = combine(exercises, selectedId) { list, id -> list.firstOrNull { it.exerciseId == id } ?: list.firstOrNull() }

    val ui: StateFlow<ProgressUi?> = combine(
        exercises,
        selected,
        selected.flatMapLatest { if (it == null) flowOf(emptyList()) else c.stats.exerciseStats(it.exerciseId) },
        metric,
        range,
    ) { list, sel, stats, m, r -> ProgressUi(list, sel, stats, m, r) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val balancePlan = MutableStateFlow<Long?>(null)
    val balance: StateFlow<MuscleBalanceUi?> = combine(c.plans.planCards(), c.plans.muscles(), balancePlan) { cards, muscles, planId ->
        MuscleBalanceUi.of(cards.map { it.plan }, muscles, planId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun balancePlan(id: Long?) { balancePlan.value = id }

    fun select(id: Long) { selectedId.value = id }
    fun metric(m: Metric) { metric.value = m }
    fun range(r: Range) { range.value = r }
}

@Composable
fun ProgressScreen() {
    val vm = appViewModel { c, _ -> ProgressViewModel(c) }
    val ui by vm.ui.collectAsStateWithLifecycle()
    val balance by vm.balance.collectAsStateWithLifecycle()
    val now by rememberNow(60_000)
    ProgressContent(ui, now, vm::select, vm::metric, vm::range, balance, vm::balancePlan)
}

@Composable
fun ProgressContent(
    ui: ProgressUi?,
    now: Long,
    onSelect: (Long) -> Unit,
    onMetric: (Metric) -> Unit,
    onRange: (Range) -> Unit,
    balance: MuscleBalanceUi? = null,
    onBalancePlan: (Long?) -> Unit = {},
) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        val sel = ui?.selected
        item {
            Eyebrow("Progress")
            Text(sel?.name ?: "Progress", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 4.dp))
            Text("Counts every session, from any plan", style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted)
        }
        if (ui == null) return@LazyColumn
        if (sel == null) {
            item { EmptyHint("Finish a workout to see your progress here") }
            muscleBalanceSection(balance, onBalancePlan)
            return@LazyColumn
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MetricCard(Metric.WEIGHT, ui.stats.maxOfOrNull { it.bestWeightG }?.let { Kg.withUnit(it) } ?: "–", ui.metric, onMetric, Modifier.weight(1f))
                MetricCard(Metric.REPS, ui.stats.maxOfOrNull { it.bestReps }?.toString() ?: "–", ui.metric, onMetric, Modifier.weight(1f))
                MetricCard(Metric.VOLUME, ui.stats.maxOfOrNull { it.volumeGReps }?.let { Kg.volume(it) } ?: "–", ui.metric, onMetric, Modifier.weight(1f))
            }
        }
        item { RangeSwitch(ui.range, onRange) }
        item {
            val (points, start, end) = ProgressMath.window(ui.stats, ui.metric, ui.range, now)
            Column(Modifier.fillMaxWidth().clip(CardShape).background(WaColors.Card).padding(16.dp)) {
                Row {
                    Text(ui.metric.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    ProgressMath.delta(points, ui.metric)?.let { d ->
                        Text(d, style = MaterialTheme.typography.titleSmall, color = if (d.startsWith("+")) WaColors.AccentText else WaColors.Muted)
                    }
                }
                Box(Modifier.fillMaxWidth().height(170.dp).padding(vertical = 12.dp), contentAlignment = Alignment.Center) {
                    LineChart(points, start, end, Modifier.fillMaxSize())
                    if (points.isEmpty()) Text("No workouts in this range", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                }
                Row {
                    Text(ui.range.startLabel, style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = Modifier.weight(1f))
                    Text("Today", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                }
            }
        }
        muscleBalanceSection(balance, onBalancePlan)
        val others = ui.exercises.filter { it.exerciseId != sel.exerciseId }
        if (others.isNotEmpty()) {
            item { Text("Other exercises", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp)) }
            items(others, key = { it.exerciseId }) { ex ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(WaColors.Card)
                        .clickable(role = Role.Button) { onSelect(ex.exerciseId) }
                        .heightIn(min = 56.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(ex.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text("Best ${Kg.withUnit(ex.bestWeightG)}", style = MaterialTheme.typography.bodyLarge, color = WaColors.Muted)
                }
            }
        }
    }
}

@Composable
private fun MetricCard(metric: Metric, value: String, selected: Metric, onClick: (Metric) -> Unit, modifier: Modifier) {
    val isSel = metric == selected
    Column(
        modifier
            .clip(CardShape)
            .background(WaColors.Card)
            .border(1.5.dp, if (isSel) WaColors.AccentText else WaColors.Card, CardShape)
            .clickable(role = Role.RadioButton) { onClick(metric) }
            .padding(12.dp),
    ) {
        Text(metric.title, style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
        Text(value, style = MaterialTheme.typography.titleLarge, maxLines = 1)
    }
}

@Composable
private fun RangeSwitch(selected: Range, onRange: (Range) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(CardShape).background(WaColors.Card).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Range.entries.forEach { r ->
            val isSel = r == selected
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = MinTouch)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) WaColors.Raised else WaColors.Card)
                    .clickable(role = Role.Tab) { onRange(r) },
                contentAlignment = Alignment.Center,
            ) {
                Text(r.label, style = MaterialTheme.typography.titleSmall, color = if (isSel) WaColors.Text else WaColors.Muted)
            }
        }
    }
}
