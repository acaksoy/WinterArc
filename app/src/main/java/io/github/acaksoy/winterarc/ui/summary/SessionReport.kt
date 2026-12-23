package io.github.acaksoy.winterarc.ui.summary

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.AppContainer
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.data.db.SessionFull
import io.github.acaksoy.winterarc.data.repo.loggedSets
import io.github.acaksoy.winterarc.domain.ChangeKind
import io.github.acaksoy.winterarc.domain.ChangeLine
import io.github.acaksoy.winterarc.domain.Durations
import io.github.acaksoy.winterarc.domain.ExerciseChange
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.domain.MuscleBalance
import io.github.acaksoy.winterarc.domain.MuscleGroup
import io.github.acaksoy.winterarc.domain.MuscleWork
import io.github.acaksoy.winterarc.domain.PriorBest
import io.github.acaksoy.winterarc.domain.SessionRecord
import io.github.acaksoy.winterarc.domain.SessionRecords
import io.github.acaksoy.winterarc.ui.components.ExerciseTile
import io.github.acaksoy.winterarc.ui.components.MuscleBars
import io.github.acaksoy.winterarc.ui.components.RecordWheel
import io.github.acaksoy.winterarc.ui.components.WaCard
import io.github.acaksoy.winterarc.ui.plans.MuscleMap
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

/** A saved workout with what the report works out from it. */
data class WorkoutReport(
    val full: SessionFull,
    val records: List<SessionRecord>,
    val recordSetIds: Set<Long>,
    /** Trained body parts only, counted from checked sets. */
    val bodyParts: Map<MuscleGroup, Double>,
) {
    companion object {
        fun of(full: SessionFull, priors: Map<Long, PriorBest>, muscles: MuscleMap): WorkoutReport {
            val logged = full.loggedSets()
            val work = full.exercises.map { ex -> MuscleWork(ex.sets.count { it.done }, muscles[ex.exercise.id].orEmpty()) }
            return WorkoutReport(
                full = full,
                records = SessionRecords.report(logged, priors),
                recordSetIds = SessionRecords.recordSets(logged, priors).keys,
                bodyParts = MuscleBalance.groups(MuscleBalance.sets(work)).filterValues { it > 0 },
            )
        }
    }
}

fun AppContainer.workoutReport(sessionId: Long): Flow<WorkoutReport?> =
    combine(workouts.observe(sessionId), workouts.priorBests(sessionId), plans.muscles()) { full, priors, muscles ->
        full?.let { WorkoutReport.of(it, priors, muscles) }
    }

/** Total weight, personal records and body parts trained. */
fun LazyListScope.reportOverview(report: WorkoutReport) {
    val full = report.full
    val sets = full.exercises.flatMap { it.sets }
    val done = sets.filter { it.done }
    item(key = "total") {
        WaCard {
            Text("Total weight lifted", style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted)
            Text(Kg.volume(done.sumOf { it.weightG.toLong() * it.reps }), style = MaterialTheme.typography.headlineLarge)
            val duration = full.session.endedAt?.let { Durations.human(it - full.session.startedAt) }
            Text(
                listOfNotNull(duration, "${done.size} of ${sets.size} sets done").joinToString(" · "),
                style = MaterialTheme.typography.bodyMedium,
                color = WaColors.Muted,
            )
        }
    }
    if (report.records.isNotEmpty()) item(key = "records") { RecordsCard(report.records) }
    if (report.bodyParts.isNotEmpty()) {
        item(key = "parts") {
            WaCard {
                Text("Body parts trained", style = MaterialTheme.typography.titleMedium)
                Text("Sets per body part · helper muscles count half", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                MuscleBars(report.bodyParts, Modifier.padding(top = 12.dp))
            }
        }
    }
}

@Composable
private fun RecordsCard(records: List<SessionRecord>) {
    WaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RecordWheel(Modifier.size(28.dp))
            Spacer(Modifier.width(10.dp))
            Text(
                "${records.size} personal ${if (records.size == 1) "record" else "records"}",
                style = MaterialTheme.typography.titleMedium,
                color = WaColors.Record,
            )
        }
        records.groupBy { it.exerciseId }.values.forEach { own ->
            Text(own.first().exerciseName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 12.dp))
            own.forEach { r ->
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        r.kind.label.replaceFirstChar { it.uppercase() },
                        style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted, modifier = Modifier.weight(1f),
                    )
                    Text("was ${r.previous}", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                    Spacer(Modifier.width(10.dp))
                    Text(r.value, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

/** Every change to the plan, one card per exercise. */
fun LazyListScope.reportChanges(changes: List<ExerciseChange>, planStillExists: Boolean) {
    if (changes.isEmpty()) {
        item(key = "no-changes") {
            WaCard {
                Text(
                    if (planStillExists) "Everything went to plan" else "The plan this workout came from was deleted",
                    style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted,
                )
            }
        }
    }
    items(changes) { ChangeCard(it) }
}

@Composable
private fun ChangeCard(change: ExerciseChange) {
    WaCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(change.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            when (change.kind) {
                ChangeKind.ADDED -> Text("New exercise", style = MaterialTheme.typography.bodySmall, color = WaColors.AccentText)
                ChangeKind.REMOVED -> Text("Removed", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                ChangeKind.CHANGED -> Text(
                    "${change.count} ${if (change.count == 1) "change" else "changes"}",
                    style = MaterialTheme.typography.bodySmall, color = WaColors.Muted,
                )
                ChangeKind.ORDER -> Unit
            }
        }
        if (change.lines.isNotEmpty()) Spacer(Modifier.height(4.dp))
        change.lines.forEach { ChangeRow(it, isSet = change.kind == ChangeKind.CHANGED) }
    }
}

@Composable
private fun ChangeRow(line: ChangeLine, isSet: Boolean) {
    val body = MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(line.label, style = body, color = WaColors.Muted, modifier = Modifier.weight(1f))
        when {
            line.new == null -> Text("Removed · ${line.old}", style = body, color = WaColors.Muted)
            line.old == null && isSet -> Text("New · ${line.new}", style = body, color = WaColors.AccentText)
            line.old == null -> Text(line.new, style = body, textAlign = TextAlign.End)
            else -> {
                Text("${line.old} → ", style = body, color = WaColors.Muted)
                Text(line.new, style = body)
            }
        }
    }
}

/** Every exercise with its sets, the rest taken and which sets were records. */
fun LazyListScope.reportSets(report: WorkoutReport) {
    items(report.full.ordered, key = { "ex-${it.item.id}" }) { ex ->
        WaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ExerciseTile(ex.exercise.name, 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(ex.exercise.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (ex.item.addedDuringSession) Text("Added", style = MaterialTheme.typography.bodySmall, color = WaColors.AccentText)
            }
            Spacer(Modifier.height(8.dp))
            Column {
                ex.sets.forEachIndexed { i, s ->
                    Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${i + 1}", style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted, modifier = Modifier.width(28.dp))
                        Text(
                            "${Kg.withUnit(s.weightG)} × ${s.reps}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (s.done) WaColors.Text else WaColors.Muted,
                        )
                        if (s.id in report.recordSetIds) {
                            Text("New PR", style = MaterialTheme.typography.bodySmall, color = WaColors.Record, modifier = Modifier.padding(start = 10.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        s.restTakenSec?.let {
                            Text("rest ${Durations.clock(it.toLong())}", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                            Spacer(Modifier.width(10.dp))
                        }
                        if (s.done) Icon(painterResource(R.drawable.ic_check), "Done", tint = WaColors.Muted, modifier = Modifier.size(16.dp))
                        else Text("skipped", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                    }
                }
            }
        }
    }
}
