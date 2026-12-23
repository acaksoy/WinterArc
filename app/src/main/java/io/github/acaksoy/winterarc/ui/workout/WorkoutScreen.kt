package io.github.acaksoy.winterarc.ui.workout

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.data.db.ExerciseEntity
import io.github.acaksoy.winterarc.data.db.SessionExerciseFull
import io.github.acaksoy.winterarc.data.db.SessionFull
import io.github.acaksoy.winterarc.data.db.SessionSetEntity
import io.github.acaksoy.winterarc.domain.Durations
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.domain.RecordKind
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.CardShape
import io.github.acaksoy.winterarc.ui.components.ConfirmDialog
import io.github.acaksoy.winterarc.ui.components.DashedAddButton
import io.github.acaksoy.winterarc.ui.components.IconButton44
import io.github.acaksoy.winterarc.ui.components.ExerciseTile
import io.github.acaksoy.winterarc.ui.components.NumberField
import io.github.acaksoy.winterarc.ui.components.OutlinePill
import io.github.acaksoy.winterarc.ui.components.RecordWheel
import io.github.acaksoy.winterarc.ui.components.ReorderRow
import io.github.acaksoy.winterarc.ui.components.SetAura
import io.github.acaksoy.winterarc.ui.components.WaCard
import io.github.acaksoy.winterarc.ui.components.WaTextField
import io.github.acaksoy.winterarc.ui.components.rememberNow
import io.github.acaksoy.winterarc.ui.plans.ExercisePickerDialog
import io.github.acaksoy.winterarc.ui.theme.MinTouch
import io.github.acaksoy.winterarc.ui.theme.WaColors
import io.github.acaksoy.winterarc.workout.WorkoutService
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

/** Everything the workout screen can ask for. */
class WorkoutActions(
    val onWeight: (setId: Long, text: String) -> Unit = { _, _ -> },
    val onReps: (setId: Long, text: String) -> Unit = { _, _ -> },
    val onToggle: (SessionExerciseFull, SessionSetEntity) -> Unit = { _, _ -> },
    val onAddSet: (sessionExerciseId: Long) -> Unit = {},
    val onRemoveSet: (setId: Long) -> Unit = {},
    val onCycleRest: (sessionExerciseId: Long) -> Unit = {},
    val onEditNote: (ExerciseEntity) -> Unit = {},
    val onAddExercise: () -> Unit = {},
    val onSkipRest: () -> Unit = {},
    val onExtendRest: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onEditing: (Boolean) -> Unit = {},
    val onReorder: (orderedIds: List<Long>) -> Unit = {},
    val onNotificationSettings: () -> Unit = {},
)

@Composable
fun WorkoutScreen(onExit: () -> Unit, onFinished: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> WorkoutViewModel(c) }
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Checked again each time the screen comes back, e.g. from the phone's settings.
    var notificationsOff by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        notificationsOff = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose { }
    }

    var editing by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    var confirmFinish by rememberSaveable { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var noteFor by remember { mutableStateOf<ExerciseEntity?>(null) }

    when (val s = state) {
        WorkoutState.Loading -> Box(Modifier.fillMaxSize())
        WorkoutState.None -> LaunchedEffect(Unit) { onExit() }
        is WorkoutState.Active -> {
            val full = s.full
            val sessionId = full.session.id
            LaunchedEffect(sessionId) { WorkoutService.start(context) }
            full.exercises.forEach { vm.loadBest(it.exercise.id) }
            val now by rememberNow()
            WorkoutContent(
                full = full,
                now = now,
                bests = vm.bests,
                records = s.records,
                editing = editing,
                notificationsOff = notificationsOff,
                actions = WorkoutActions(
                    onWeight = vm::setWeight,
                    onReps = vm::setReps,
                    onToggle = { _, set -> vm.toggle(set.id) },
                    onAddSet = vm::addSet,
                    onRemoveSet = vm::removeSet,
                    onCycleRest = vm::cycleRest,
                    onEditNote = { noteFor = it },
                    onAddExercise = { picking = true },
                    onSkipRest = { vm.skipRest(sessionId) },
                    onExtendRest = { vm.extendRest(sessionId) },
                    onStop = { confirmFinish = true },
                    onDelete = { confirmDelete = true },
                    onEditing = { editing = it },
                    onReorder = { vm.reorder(sessionId, it) },
                    onNotificationSettings = {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    },
                ),
            )

            if (confirmFinish) {
                val open = full.exercises.sumOf { ex -> ex.sets.count { !it.done } }
                ConfirmDialog(
                    title = "Finish workout?",
                    text = if (open == 0) "Save this workout and see the summary."
                    else "$open ${if (open == 1) "set is" else "sets are"} not checked. Only checked sets count toward your records.",
                    confirmLabel = "Finish",
                    destructive = false,
                    onConfirm = { confirmFinish = false; vm.finish(sessionId, onFinished) },
                    onDismiss = { confirmFinish = false },
                )
            }
            if (confirmDelete) {
                ConfirmDialog(
                    title = "Are you sure?",
                    text = "Delete this workout in progress? Nothing from it will be saved.",
                    confirmLabel = "Delete",
                    onConfirm = { confirmDelete = false; vm.delete(sessionId, onExit) },
                    onDismiss = { confirmDelete = false },
                )
            }
            if (picking) {
                ExercisePickerDialog(
                    onDismiss = { picking = false },
                    onPicked = { list -> picking = false; vm.addExercises(sessionId, list.map { it.id }) },
                )
            }
            noteFor?.let { ex ->
                val current = full.exercises.firstOrNull { it.exercise.id == ex.id }?.exercise ?: ex
                NoteDialog(current, onSave = { vm.setNote(ex.id, it); noteFor = null }, onDismiss = { noteFor = null })
            }
        }
    }
}

@Composable
fun WorkoutContent(
    full: SessionFull,
    now: Long,
    bests: Map<Long, SessionSetEntity?>,
    records: Map<Long, Set<RecordKind>>,
    editing: Boolean,
    actions: WorkoutActions,
    notificationsOff: Boolean = false,
) {
    val exercises = full.ordered

    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        WorkoutHeader(full, now, actions)
        val s = full.session
        val endsAt = s.restEndsAt
        if (endsAt != null) {
            val restingName = exercises.firstOrNull { ex -> ex.sets.any { it.id == s.restSetId } }?.exercise?.name
            RestBanner(
                remainingMs = endsAt - now,
                totalSec = s.restTotalSec ?: 0,
                exerciseName = restingName,
                onAdd = actions.onExtendRest,
                onSkip = actions.onSkipRest,
            )
        }
        EditBar(full, editing, actions)
        if (editing) {
            ReorderList(exercises, actions.onReorder, Modifier.weight(1f))
        } else {
            LazyColumn(
                Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (notificationsOff) item(key = "notifications") { NotificationsOffCard(actions.onNotificationSettings) }
                items(exercises, key = { it.item.id }) { ex -> ExerciseCard(ex, bests[ex.exercise.id], records, actions) }
                item(key = "add") { DashedAddButton("Add exercise", actions.onAddExercise) }
            }
        }
    }
}

@Composable
private fun WorkoutHeader(full: SessionFull, now: Long, actions: WorkoutActions) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text("${full.session.planName} · in progress", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
            Text(Durations.clockMs(now - full.session.startedAt), style = MaterialTheme.typography.displayLarge)
        }
        IconButton44(
            R.drawable.ic_delete, "Delete workout", actions.onDelete,
            tint = WaColors.Destructive, border = WaColors.Hairline, iconSize = 20.dp,
        )
        Spacer(Modifier.width(8.dp))
        Row(
            Modifier
                .heightIn(min = MinTouch)
                .clip(RoundedCornerShape(50))
                .background(WaColors.Text)
                .clickable(role = Role.Button, onClick = actions.onStop)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(painterResource(R.drawable.ic_stop), null, tint = WaColors.OnLight, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text("Stop", style = MaterialTheme.typography.titleSmall, color = WaColors.OnLight)
        }
    }
}

@Composable
private fun RestBanner(remainingMs: Long, totalSec: Int, exerciseName: String?, onAdd: () -> Unit, onSkip: () -> Unit) {
    val remaining = remainingMs.coerceAtLeast(0)
    val fraction = if (totalSec > 0) (remaining / (totalSec * 1000f)).coerceIn(0f, 1f) else 0f
    Column(
        Modifier
            .padding(horizontal = 20.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(CardShape)
            .background(WaColors.Raised)
            .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (exerciseName != null) "Rest · $exerciseName" else "Rest", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                Text(Durations.clockMs(remaining + 999), style = MaterialTheme.typography.headlineMedium, color = WaColors.AccentText)
            }
            OutlinePill("+30 s", onAdd)
            Spacer(Modifier.width(8.dp))
            OutlinePill("Skip", onSkip, filled = true)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)).background(WaColors.Hairline)) {
            Box(Modifier.fillMaxWidth(fraction).height(4.dp).clip(RoundedCornerShape(2.dp)).background(WaColors.Accent))
        }
    }
}

@Composable
private fun NotificationsOffCard(onOpenSettings: () -> Unit) {
    WaCard(onClick = onOpenSettings) {
        Text("Notifications are off", style = MaterialTheme.typography.titleSmall)
        Text(
            "Turn them on to see the rest timer outside the app",
            style = MaterialTheme.typography.bodyMedium,
            color = WaColors.Muted,
        )
    }
}

/** How far along the workout is, and the switch between logging sets and reordering exercises. */
@Composable
private fun EditBar(full: SessionFull, editing: Boolean, actions: WorkoutActions) {
    val sets = full.exercises.flatMap { it.sets }
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (editing) "Drag to reorder" else "${sets.count { it.done }} of ${sets.size} sets done",
            style = MaterialTheme.typography.bodyMedium,
            color = WaColors.Muted,
            modifier = Modifier.weight(1f),
        )
        if (editing) OutlinePill("Done", { actions.onEditing(false) }, highlighted = true)
        else OutlinePill("Edit", { actions.onEditing(true) })
    }
}

/** Exercise names with drag handles. The new order is saved when a card is dropped. */
@Composable
private fun ReorderList(exercises: List<SessionExerciseFull>, onReorder: (List<Long>) -> Unit, modifier: Modifier) {
    val ids = exercises.map { it.item.id }
    var order by remember(ids) { mutableStateOf(exercises) }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        order = order.toMutableList().apply {
            val at = indexOfFirst { it.item.id == from.key }
            val target = indexOfFirst { it.item.id == to.key }
            if (at >= 0 && target >= 0) add(target, removeAt(at))
        }
    }
    LazyColumn(
        modifier,
        state = listState,
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(order, key = { it.item.id }) { ex ->
            ReorderableItem(reorderState, key = ex.item.id) { dragging ->
                ReorderRow(
                    ex.exercise.name, dragging,
                    Modifier.draggableHandle(onDragStopped = { onReorder(order.map { it.item.id }) }),
                )
            }
        }
    }
}

@Composable
private fun ExerciseCard(ex: SessionExerciseFull, best: SessionSetEntity?, records: Map<Long, Set<RecordKind>>, actions: WorkoutActions) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(WaColors.Card)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ExerciseTile(ex.exercise.name, 52.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(ex.exercise.name, style = MaterialTheme.typography.headlineSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Rest ${Durations.clock(ex.item.restSec.toLong())}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WaColors.Muted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(role = Role.Button, onClickLabel = "Change rest") { actions.onCycleRest(ex.item.id) }
                            .padding(vertical = 2.dp),
                    )
                    if (best != null) {
                        Text(
                            " · Best ${Kg.withUnit(best.weightG)} × ${best.reps}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = WaColors.Muted,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        val note = ex.exercise.note
        Text(
            if (note.isBlank()) "Add a note (e.g. seat on notch 4)" else "Note: $note",
            style = MaterialTheme.typography.bodyMedium,
            color = if (note.isBlank()) WaColors.Muted else WaColors.Text,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(WaColors.Raised)
                .clickable(role = Role.Button, onClickLabel = "Edit note") { actions.onEditNote(ex.exercise) }
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.padding(bottom = 4.dp)) {
            Text("Set", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = Modifier.width(36.dp))
            Spacer(Modifier.width(8.dp))
            Text("kg", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text("Reps", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(56.dp))
        }
        ex.sets.forEachIndexed { index, set -> SetRow(index + 1, ex, set, records[set.id].orEmpty(), actions) }

        val tip = best?.let { b ->
            ex.sets.withIndex().firstOrNull { (_, s) -> !s.done && s.weightG > b.weightG }
        }
        if (tip != null) {
            Text(
                "Tip: set ${tip.index + 1} at ${Kg.withUnit(tip.value.weightG)} beats your record",
                style = MaterialTheme.typography.bodySmall,
                color = WaColors.Muted,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { actions.onAddSet(ex.item.id) }) {
                Icon(painterResource(R.drawable.ic_add), null, tint = WaColors.AccentText, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add set", style = MaterialTheme.typography.labelLarge, color = WaColors.Text)
            }
            Spacer(Modifier.weight(1f))
            val last = ex.sets.lastOrNull()
            if (last != null && ex.sets.size > 1) {
                TextButton(onClick = { actions.onRemoveSet(last.id) }) {
                    Text("Remove last set", style = MaterialTheme.typography.labelLarge, color = WaColors.Muted)
                }
            }
        }
    }
}

@Composable
private fun SetRow(number: Int, ex: SessionExerciseFull, set: SessionSetEntity, beat: Set<RecordKind>, actions: WorkoutActions) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            // A record set swaps its number for the spinning wheel; the flame under it stays.
            if (beat.isEmpty()) Text("$number", style = MaterialTheme.typography.titleMedium)
            else RecordWheel(Modifier.size(30.dp), "Set $number, new record")
            if (set.done) SetAura(number) else Spacer(Modifier.height(16.dp))
        }
        Spacer(Modifier.width(8.dp))
        NumberField(
            display = Kg.format(set.weightG),
            onValue = { actions.onWeight(set.id, it) },
            modifier = Modifier.weight(1f),
            contentDescription = "Set $number weight in kilograms",
            highlight = RecordKind.WEIGHT in beat,
        )
        Spacer(Modifier.width(8.dp))
        NumberField(
            display = set.reps.toString(),
            onValue = { actions.onReps(set.id, it) },
            modifier = Modifier.weight(1f),
            decimal = false,
            contentDescription = "Set $number reps",
            highlight = RecordKind.REPS in beat,
        )
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (set.done) WaColors.Accent else WaColors.Raised)
                .clickable(role = Role.Checkbox, onClickLabel = if (set.done) "Uncheck set $number" else "Check set $number") {
                    actions.onToggle(ex, set)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = if (set.done) "Set $number done" else "Set $number not done",
                tint = if (set.done) WaColors.OnAccent else WaColors.Muted,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun NoteDialog(exercise: ExerciseEntity, onSave: (String) -> Unit, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf(exercise.note) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WaColors.Card,
        title = { Text("Note · ${exercise.name}", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                Text("Stays with this exercise in every plan and workout", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                Spacer(Modifier.height(10.dp))
                WaTextField(text, { text = it.take(300) }, "e.g. seat on notch 4", textStyle = MaterialTheme.typography.bodyLarge, singleLine = false)
            }
        },
        confirmButton = { TextButton(onClick = { onSave(text) }) { Text("Save", color = WaColors.AccentText, style = MaterialTheme.typography.labelLarge) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = WaColors.Text, style = MaterialTheme.typography.labelLarge) } },
    )
}
