package io.github.acaksoy.winterarc.ui.plans

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.IconButton44
import io.github.acaksoy.winterarc.ui.components.MusclesTrainedCard
import io.github.acaksoy.winterarc.ui.components.PrimaryButton

@Composable
fun NewPlanScreen(onClose: () -> Unit, onSaved: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> NewPlanViewModel(c) }
    val notes by vm.notes.collectAsStateWithLifecycle()
    val muscles by vm.muscles.collectAsStateWithLifecycle()
    var picking by rememberSaveable { mutableStateOf(false) }
    var editingKey by rememberSaveable { mutableStateOf<Long?>(null) }

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton44(R.drawable.ic_close, "Close", onClose)
            Spacer(Modifier.width(6.dp))
            Text("New plan", style = MaterialTheme.typography.headlineSmall)
        }
        PlanEditorList(
            draft = vm.draft,
            onAddExercise = { picking = true },
            onEditSets = { editingKey = it },
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            header = {
                item(key = "name") { PlanNameField(vm.draft) }
                item(key = "label") { SectionLabel("Exercises") }
            },
            footer = {
                if (vm.draft.items.isNotEmpty()) {
                    item(key = "muscles") { MusclesTrainedCard(vm.draft.items.toList().muscleGroups(muscles)) }
                }
            },
        )
        PrimaryButton(
            "Save plan",
            onClick = { vm.save(onSaved) },
            enabled = vm.draft.canSave,
            modifier = Modifier.padding(20.dp),
        )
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
}
