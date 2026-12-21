package io.github.acaksoy.winterarc.ui.plans

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.data.db.PlanFull
import io.github.acaksoy.winterarc.data.repo.toShape
import io.github.acaksoy.winterarc.domain.Durations
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.domain.PlanEstimate
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.BackHeader
import io.github.acaksoy.winterarc.ui.components.ConfirmDialog
import io.github.acaksoy.winterarc.ui.components.LetterTile
import io.github.acaksoy.winterarc.ui.components.MusclesTrainedCard
import io.github.acaksoy.winterarc.ui.components.OutlinePill
import io.github.acaksoy.winterarc.ui.components.PrimaryButton
import io.github.acaksoy.winterarc.ui.components.WaCard
import io.github.acaksoy.winterarc.ui.theme.WaColors

@Composable
fun PlanDetailScreen(onBack: () -> Unit, onWorkout: () -> Unit) {
    val vm = appViewModel { c, h -> PlanDetailViewModel(c, h) }
    val plan by vm.plan.collectAsStateWithLifecycle()
    val active by vm.active.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val muscles by vm.muscles.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }
    var editingKey by rememberSaveable { mutableStateOf<Long?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = vm.editing) { vm.cancelEditing() }

    Column(Modifier.fillMaxSize().navigationBarsPadding().imePadding()) {
        BackHeader(onBack = { if (vm.editing) vm.cancelEditing() else onBack() }) {
            if (vm.editing) OutlinePill("Done", vm::saveEdits, highlighted = true)
            else OutlinePill("Edit", vm::startEditing)
        }
        val p = plan
        if (p == null) return@Column
        if (vm.editing) {
            PlanEditorList(
                draft = vm.draft,
                onAddExercise = { picking = true },
                onEditSets = { editingKey = it },
                modifier = Modifier.weight(1f),
                header = {
                    item(key = "name") { PlanNameField(vm.draft) }
                    item(key = "label") { SectionLabel("Exercises · drag ≡ to reorder") }
                },
                footer = {
                    item(key = "muscles") { MusclesTrainedCard(vm.draft.items.toList().muscleGroups(muscles)) }
                    item(key = "delete") {
                        TextButton(onClick = { confirmDelete = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text("Delete plan", color = WaColors.Destructive, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
            )
        } else {
            PlanDetailBody(p, Modifier.weight(1f), muscles)
            val activeHere = active
            PrimaryButton(
                text = when {
                    activeHere == null -> "Start workout"
                    activeHere.planId == p.plan.id -> "Resume workout"
                    else -> "Resume ${activeHere.planName}"
                },
                icon = R.drawable.ic_play,
                enabled = p.exercises.isNotEmpty() || activeHere != null,
                onClick = { if (activeHere != null) onWorkout() else vm.startWorkout(onWorkout) },
                modifier = Modifier.padding(20.dp),
            )
        }
    }

    if (picking) {
        ExercisePickerDialog(onDismiss = { picking = false }, onPicked = { vm.addExercises(it); picking = false })
    }
    editingKey?.let { key ->
        val item = vm.draft.items.firstOrNull { it.key == key }
        if (item == null) editingKey = null
        else SetsSheet(
            item = item,
            note = notes[item.exerciseId].orEmpty(),
            onNoteChange = { vm.setNote(item.exerciseId, it) },
            onChange = { changed -> vm.draft.update(key) { changed } },
            onDismiss = { editingKey = null },
        )
    }
    if (confirmDelete) {
        ConfirmDialog(
            title = "Are you sure?",
            text = "Delete the plan \"${plan?.plan?.name}\"? Your past workouts and records stay.",
            confirmLabel = "Delete",
            onConfirm = { confirmDelete = false; vm.delete(onBack) },
            onDismiss = { confirmDelete = false },
        )
    }
}

@Composable
fun PlanDetailBody(p: PlanFull, modifier: Modifier = Modifier, muscles: MuscleMap = emptyMap()) {
    val exercises = p.ordered
    LazyColumn(
        modifier,
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Text(p.plan.name, style = MaterialTheme.typography.headlineLarge)
            Text(
                "${exercises.size} ${if (exercises.size == 1) "exercise" else "exercises"} · about ${PlanEstimate.minutes(p.toShape())} min",
                style = MaterialTheme.typography.bodyMedium,
                color = WaColors.Muted,
                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp),
            )
        }
        items(exercises, key = { it.item.id }) { pe ->
            WaCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    LetterTile(pe.exercise.name, 48.dp)
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(pe.exercise.name, style = MaterialTheme.typography.titleMedium)
                        val first = pe.sets.firstOrNull()
                        val sets = "${pe.sets.size} ${if (pe.sets.size == 1) "set" else "sets"}"
                        val rest = "rest ${Durations.clock(pe.item.restSec.toLong())}"
                        Text(
                            if (first == null) "$sets · $rest" else "$sets · ${Kg.withUnit(first.weightG)} × ${first.reps} · $rest",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WaColors.Muted,
                        )
                    }
                }
            }
        }
        if (exercises.isNotEmpty()) {
            item(key = "muscles") { MusclesTrainedCard(p.muscleGroups(muscles), Modifier.padding(top = 8.dp)) }
        }
    }
}
