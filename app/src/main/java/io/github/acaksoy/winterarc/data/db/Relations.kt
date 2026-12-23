package io.github.acaksoy.winterarc.data.db

import androidx.room.Embedded
import androidx.room.Relation

data class PlanExerciseFull(
    @Embedded val item: PlanExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id") val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "planExerciseId") val sets: List<PlanSetEntity>,
)

data class PlanFull(
    @Embedded val plan: PlanEntity,
    @Relation(entity = PlanExerciseEntity::class, parentColumn = "id", entityColumn = "planId")
    val exercises: List<PlanExerciseFull>,
) {
    val ordered: List<PlanExerciseFull>
        get() = exercises.sortedBy { it.item.position }.map { it.copy(sets = it.sets.sortedBy { s -> s.position }) }
}

data class SessionExerciseFull(
    @Embedded val item: SessionExerciseEntity,
    @Relation(parentColumn = "exerciseId", entityColumn = "id") val exercise: ExerciseEntity,
    @Relation(parentColumn = "id", entityColumn = "sessionExerciseId") val sets: List<SessionSetEntity>,
)

data class SessionFull(
    @Embedded val session: SessionEntity,
    @Relation(entity = SessionExerciseEntity::class, parentColumn = "id", entityColumn = "sessionId")
    val exercises: List<SessionExerciseFull>,
) {
    val ordered: List<SessionExerciseFull>
        get() = exercises.sortedBy { it.item.position }.map { it.copy(sets = it.sets.sortedBy { s -> s.position }) }
}

/** One finished session's numbers for one exercise (a point on the progress chart). */
data class ExerciseSessionStat(
    val sessionId: Long,
    val time: Long,
    val bestWeightG: Int,
    val bestReps: Int,
    /** Sum of weight × reps, in gram-reps. Divide by 1000 for kg. */
    val volumeGReps: Long,
)

data class ExerciseBest(
    val exerciseId: Long,
    val name: String,
    val bestWeightG: Int,
)

data class PriorBestRow(val exerciseId: Long, val weightG: Int, val reps: Int, val volumeGReps: Long)

data class PlanLastDone(val planId: Long, val lastStartedAt: Long)

data class SessionListRow(
    val id: Long,
    val planName: String,
    val startedAt: Long,
    val endedAt: Long?,
    val setsDone: Int,
    val volumeGReps: Long,
    val exerciseCount: Int,
)
