package io.github.acaksoy.winterarc.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.data.db.PlanFull
import io.github.acaksoy.winterarc.domain.Imbalance
import io.github.acaksoy.winterarc.domain.Muscle
import io.github.acaksoy.winterarc.domain.MuscleBalance
import io.github.acaksoy.winterarc.domain.MuscleGroup
import io.github.acaksoy.winterarc.ui.components.CardShape
import io.github.acaksoy.winterarc.ui.components.RadarChart
import io.github.acaksoy.winterarc.ui.plans.MuscleMap
import io.github.acaksoy.winterarc.ui.plans.muscleWork
import io.github.acaksoy.winterarc.ui.theme.MinTouch
import io.github.acaksoy.winterarc.ui.theme.WaColors

/** The muscle balance of all plans together, or of one ([selectedPlanId]). */
data class MuscleBalanceUi(
    val plans: List<Pair<Long, String>>,
    val selectedPlanId: Long?,
    val sets: Map<Muscle, Double>,
) {
    val groups: Map<MuscleGroup, Double> get() = MuscleBalance.groups(sets)

    /** Only for all plans together: one plan is meant to be lopsided (a push day is all push). */
    val imbalances: List<Imbalance> get() = if (selectedPlanId == null) MuscleBalance.imbalances(sets) else emptyList()

    companion object {
        fun of(plans: List<PlanFull>, muscles: MuscleMap, selectedPlanId: Long?): MuscleBalanceUi {
            val chosen = selectedPlanId?.takeIf { id -> plans.any { it.plan.id == id } }
            val work = plans.filter { chosen == null || it.plan.id == chosen }.flatMap { it.muscleWork(muscles) }
            return MuscleBalanceUi(plans.map { it.plan.id to it.plan.name }, chosen, MuscleBalance.sets(work))
        }
    }
}

/** "Muscle balance": plan switch, radar, the pairs that are far apart, most and least trained. */
fun LazyListScope.muscleBalanceSection(balance: MuscleBalanceUi?, onPlan: (Long?) -> Unit) {
    if (balance == null) return
    item(key = "balance-title") {
        Column(Modifier.padding(top = 8.dp)) {
            Text("Muscle balance", style = MaterialTheme.typography.titleMedium)
            Text("Sets in your plans · helper muscles count half", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
        }
    }
    if (balance.plans.isEmpty()) {
        item(key = "balance-empty") {
            Text("Build a plan to see which muscles it trains", style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted)
        }
        return
    }
    item(key = "balance-plans") {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PlanChip("All plans", balance.selectedPlanId == null) { onPlan(null) }
            balance.plans.forEach { (id, name) -> PlanChip(name, balance.selectedPlanId == id) { onPlan(id) } }
        }
    }
    val groups = balance.groups
    item(key = "balance-chart") {
        Box(Modifier.fillMaxWidth().clip(CardShape).background(WaColors.Card).padding(12.dp), contentAlignment = Alignment.Center) {
            if (groups.values.all { it == 0.0 }) {
                Text(
                    "These exercises have no muscles yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WaColors.Muted,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                RadarChart(groups)
            }
        }
    }
    items(balance.imbalances, key = { "imbalance-${it.less}" }) { i ->
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(WaColors.Raised).padding(horizontal = 14.dp, vertical = 12.dp)) {
            Text(MuscleBalance.describe(i), style = MaterialTheme.typography.titleSmall, color = WaColors.AccentText)
            Text(
                "${i.more.label} ${MuscleBalance.format(i.moreSets)} sets · ${i.less.label.lowercase()} ${MuscleBalance.format(i.lessSets)}",
                style = MaterialTheme.typography.bodySmall,
                color = WaColors.Muted,
            )
        }
    }
    val trained = groups.filterValues { it > 0 }
    if (trained.isNotEmpty()) {
        item(key = "balance-most") {
            val most = trained.maxOf { it.value }
            val least = trained.minOf { it.value }
            val untrained = groups.filterValues { it == 0.0 }.keys
            val parts = buildList {
                add("Most sets: ${trained.filterValues { it == most }.keys.joinToString { it.label }} ${MuscleBalance.format(most)}")
                if (least < most) add("Least: ${trained.filterValues { it == least }.keys.joinToString { it.label }} ${MuscleBalance.format(least)}")
                if (untrained.isNotEmpty()) add("Not trained: ${untrained.joinToString { it.label }}")
            }
            Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
        }
    }
}

@androidx.compose.runtime.Composable
private fun PlanChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = MinTouch)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) WaColors.Raised else WaColors.Background)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = if (selected) WaColors.Text else WaColors.Muted)
    }
}
