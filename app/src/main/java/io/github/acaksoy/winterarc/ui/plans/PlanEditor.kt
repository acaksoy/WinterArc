package io.github.acaksoy.winterarc.ui.plans

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.data.db.ExerciseEntity
import io.github.acaksoy.winterarc.data.repo.DraftExercise
import io.github.acaksoy.winterarc.domain.Durations
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.domain.Reps
import io.github.acaksoy.winterarc.domain.RestSteps
import io.github.acaksoy.winterarc.domain.SetShape
import io.github.acaksoy.winterarc.ui.components.CardShape
import io.github.acaksoy.winterarc.ui.components.DashedAddButton
import io.github.acaksoy.winterarc.ui.components.FieldLabel
import io.github.acaksoy.winterarc.ui.components.IconButton44
import io.github.acaksoy.winterarc.ui.components.InnerShape
import io.github.acaksoy.winterarc.ui.components.ExerciseTile
import io.github.acaksoy.winterarc.ui.components.NumberField
import io.github.acaksoy.winterarc.ui.components.PrimaryButton
import io.github.acaksoy.winterarc.ui.components.ReorderRow
import io.github.acaksoy.winterarc.ui.components.WaTextField
import io.github.acaksoy.winterarc.ui.theme.WaColors
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Editable plan held by a ViewModel while creating or editing. */
class PlanDraft(name: String = "", items: List<DraftExercise> = emptyList()) {
    var name by mutableStateOf(name)
    val items = mutableStateListOf<DraftExercise>().apply { addAll(items) }
    private var nextKey = -1L

    val canSave: Boolean get() = name.isNotBlank() && items.isNotEmpty()

    fun add(exercise: ExerciseEntity, template: SetShape) {
        items += DraftExercise(nextKey--, exercise.id, exercise.name, RestSteps.DEFAULT, List(3) { template })
    }

    fun remove(key: Long) = items.removeAll { it.key == key }

    fun move(fromKey: Any, toKey: Any) {
        val from = items.indexOfFirst { it.key == fromKey }
        val to = items.indexOfFirst { it.key == toKey }
        if (from >= 0 && to >= 0) items.add(to, items.removeAt(from))
    }

    fun update(key: Long, change: (DraftExercise) -> DraftExercise) {
        val i = items.indexOfFirst { it.key == key }
        if (i >= 0) items[i] = change(items[i])
    }
}

/**
 * The plan editor list: [header] items first, then draggable exercise cards and "+ Add exercise".
 * Cards reorder by dragging the handle. [compact] shows only names and handles; tapping a name edits its sets.
 */
@Composable
fun PlanEditorList(
    draft: PlanDraft,
    onAddExercise: () -> Unit,
    onEditSets: (Long) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
    footer: LazyListScope.() -> Unit = {},
    header: LazyListScope.() -> Unit = {},
) {
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to -> draft.move(from.key, to.key) }
    LazyColumn(
        modifier,
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        header()
        itemsIndexed(draft.items, key = { _, item -> item.key }) { _, item ->
            ReorderableItem(reorderState, key = item.key) { dragging ->
                if (compact) {
                    ReorderRow(item.name, dragging, Modifier.draggableHandle()) { onEditSets(item.key) }
                    return@ReorderableItem
                }
                EditorExerciseCard(
                    item = item,
                    dragging = dragging,
                    onRemove = { draft.remove(item.key) },
                    onEditSets = { onEditSets(item.key) },
                    onCycleRest = { draft.update(item.key) { it.copy(restSec = RestSteps.next(it.restSec)) } },
                    dragHandle = Modifier.draggableHandle(),
                )
            }
        }
        item(key = "add") { DashedAddButton("Add exercise", onAddExercise) }
        footer()
    }
}

@Suppress("ModifierParameter") // dragHandle goes on the handle icon, not the card
@Composable
private fun EditorExerciseCard(
    item: DraftExercise,
    dragging: Boolean,
    onRemove: () -> Unit,
    onEditSets: () -> Unit,
    onCycleRest: () -> Unit,
    dragHandle: Modifier,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .then(if (dragging) Modifier.shadow(12.dp, CardShape) else Modifier)
            .clip(CardShape)
            .background(if (dragging) WaColors.Raised else WaColors.Card)
            .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExerciseTile(item.name)
            Spacer(Modifier.width(12.dp))
            Text(item.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            IconButton44(R.drawable.ic_drag, "Drag to reorder", {}, modifier = dragHandle, tint = WaColors.Muted)
            IconButton44(R.drawable.ic_close, "Remove ${item.name}", onRemove, tint = WaColors.Muted, iconSize = 18.dp)
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val first = item.sets.firstOrNull()
            StatCell("Sets", item.sets.size.toString(), Modifier.weight(1f), onEditSets)
            StatCell("kg × reps", if (first == null) "–" else "${Kg.format(first.weightG)} × ${first.reps}", Modifier.weight(1f), onEditSets)
            StatCell("Rest", Durations.clock(item.restSec.toLong()), Modifier.weight(1f), onCycleRest)
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(InnerShape)
            .background(WaColors.Raised)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 52.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
        Text(value, style = MaterialTheme.typography.titleMedium)
    }
}

/** Bottom sheet to edit one exercise's sets (kg × reps each), its rest and its note. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetsSheet(
    item: DraftExercise,
    note: String,
    onNoteChange: (String) -> Unit,
    onChange: (DraftExercise) -> Unit,
    onDismiss: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = WaColors.Card) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExerciseTile(item.name)
                Spacer(Modifier.width(12.dp))
                Text(item.name, style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.height(16.dp))
            FieldLabel("Note (shown everywhere this exercise appears)")
            WaTextField(note, onNoteChange, "e.g. seat on notch 4", textStyle = MaterialTheme.typography.bodyLarge, singleLine = false)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                Text("Set", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = Modifier.width(40.dp))
                Text("kg", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = Modifier.weight(1f))
                Text("Reps", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = Modifier.weight(1f).padding(start = 8.dp))
                Spacer(Modifier.width(44.dp))
            }
            item.sets.forEachIndexed { index, set ->
                Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${index + 1}", style = MaterialTheme.typography.titleMedium, modifier = Modifier.width(40.dp))
                    NumberField(
                        display = Kg.format(set.weightG),
                        onValue = { t -> Kg.parse(t)?.let { g -> onChange(item.withSet(index, set.copy(weightG = g))) } },
                        modifier = Modifier.weight(1f),
                        contentDescription = "Set ${index + 1} weight in kilograms",
                    )
                    Spacer(Modifier.width(8.dp))
                    NumberField(
                        display = set.reps.toString(),
                        onValue = { t -> Reps.parse(t)?.let { r -> onChange(item.withSet(index, set.copy(reps = r))) } },
                        modifier = Modifier.weight(1f),
                        decimal = false,
                        contentDescription = "Set ${index + 1} reps",
                    )
                    IconButton44(
                        R.drawable.ic_remove, "Remove set ${index + 1}",
                        onClick = { if (item.sets.size > 1) onChange(item.copy(sets = item.sets.filterIndexed { i, _ -> i != index })) },
                        tint = if (item.sets.size > 1) WaColors.Muted else WaColors.Hairline,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            DashedAddButton("Add set", { onChange(item.copy(sets = item.sets + (item.sets.lastOrNull() ?: SetShape(0, 10)))) })
            Spacer(Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Rest between sets", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                IconButton44(R.drawable.ic_remove, "Shorter rest", { onChange(item.copy(restSec = RestSteps.previous(item.restSec))) }, background = WaColors.Raised)
                Text(
                    Durations.clock(item.restSec.toLong()),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.width(72.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                IconButton44(R.drawable.ic_add, "Longer rest", { onChange(item.copy(restSec = RestSteps.next(item.restSec))) }, background = WaColors.Raised)
            }
            Spacer(Modifier.height(20.dp))
            PrimaryButton("Done", onDismiss)
            if (onRemove != null) {
                TextButton(onClick = onRemove, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
                    Text("Remove from plan", style = MaterialTheme.typography.labelLarge, color = WaColors.Destructive)
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun DraftExercise.withSet(index: Int, set: SetShape) = copy(sets = sets.toMutableList().also { it[index] = set })

/** Small "Exercises" label row used above editor lists. */
@Composable
fun SectionLabel(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = Modifier.padding(top = 4.dp))
}

@Composable
fun PlanNameField(draft: PlanDraft) {
    Column {
        FieldLabel("Plan name")
        WaTextField(draft.name, { draft.name = it.take(40) }, "e.g. Upper Body", textStyle = MaterialTheme.typography.titleLarge)
    }
}

