package io.github.acaksoy.winterarc.ui.plans

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.data.db.SessionEntity
import io.github.acaksoy.winterarc.data.repo.PlanCard
import io.github.acaksoy.winterarc.domain.Durations
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.CardShape
import io.github.acaksoy.winterarc.ui.components.EmptyHint
import io.github.acaksoy.winterarc.ui.components.Eyebrow
import io.github.acaksoy.winterarc.ui.components.Pill
import io.github.acaksoy.winterarc.ui.components.WaCard
import io.github.acaksoy.winterarc.ui.components.rememberNow
import io.github.acaksoy.winterarc.ui.theme.WaColors

@Composable
fun PlansScreen(onNewPlan: () -> Unit, onOpenPlan: (Long) -> Unit, onResumeWorkout: () -> Unit) {
    val vm = appViewModel { c, _ -> PlansViewModel(c) }
    val plans by vm.plans.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    PlansContent(plans, active, onNewPlan, onOpenPlan, onResumeWorkout)
}

@Composable
fun PlansContent(
    plans: List<PlanCard>?,
    active: SessionEntity?,
    onNewPlan: () -> Unit,
    onOpenPlan: (Long) -> Unit,
    onResumeWorkout: () -> Unit,
    now: Long? = null,
) {
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Eyebrow("Winter Arc")
                Text("Workout plans", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
            }
            if (active != null) item { ActiveWorkoutCard(active, onResumeWorkout, now) }
            if (plans != null && plans.isEmpty()) {
                item { EmptyHint("No plans yet. Tap \"New plan\" to build your first one.") }
            }
            items(plans.orEmpty(), key = { it.plan.plan.id }) { card -> PlanCardView(card, now) { onOpenPlan(card.plan.plan.id) } }
        }
        ExtendedFloatingActionButton(
            onClick = onNewPlan,
            containerColor = WaColors.Accent,
            contentColor = WaColors.OnAccent,
            shape = MaterialTheme.shapes.extraLarge,
            icon = { Icon(painterResource(R.drawable.ic_add), contentDescription = null, modifier = Modifier.size(20.dp)) },
            text = { Text("New plan", style = MaterialTheme.typography.labelLarge) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(20.dp),
        )
    }
}

@Composable
private fun PlanCardView(card: PlanCard, now: Long?, onClick: () -> Unit) {
    val exercises = card.plan.ordered
    WaCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(card.plan.plan.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Icon(painterResource(R.drawable.ic_chevron_right), null, tint = WaColors.Muted)
        }
        if (exercises.isNotEmpty()) {
            Text(
                exercises.joinToString(" · ") { it.exercise.name },
                style = MaterialTheme.typography.bodyMedium,
                color = WaColors.Muted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("${exercises.size} ${if (exercises.size == 1) "exercise" else "exercises"}")
            Pill(card.lastDoneAt?.let { "Last: ${Durations.ago(it, now ?: System.currentTimeMillis())}" } ?: "Not done yet")
        }
    }
}

@Composable
private fun ActiveWorkoutCard(active: SessionEntity, onResume: () -> Unit, fixedNow: Long?) {
    val now = fixedNow ?: rememberNow().value
    Row(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(WaColors.Card)
            .border(1.5.dp, WaColors.Accent, CardShape)
            .clickable(onClick = onResume)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("${active.planName} · in progress", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
            Text(Durations.clockMs(now - active.startedAt), style = MaterialTheme.typography.headlineSmall)
        }
        Text(
            "Resume",
            style = MaterialTheme.typography.labelLarge,
            color = WaColors.OnAccent,
            modifier = Modifier
                .clip(CardShape)
                .background(WaColors.Accent)
                .padding(horizontal = 18.dp, vertical = 12.dp),
        )
        Spacer(Modifier.width(0.dp))
    }
}
