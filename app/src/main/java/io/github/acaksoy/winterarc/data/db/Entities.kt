package io.github.acaksoy.winterarc.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** One shared library entry. The note follows the exercise into every plan and workout. */
@Entity(tableName = "exercise", indices = [Index(value = ["name"], unique = true)])
data class ExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val note: String = "",
    /** Reserved for a custom icon; null shows the letter tile. */
    val iconKey: String? = null,
    /** Reserved for an animated WebP in assets/exercises/, e.g. "bench_press.webp". */
    val animAsset: String? = null,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "plan")
data class PlanEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "plan_exercise",
    foreignKeys = [
        ForeignKey(PlanEntity::class, ["id"], ["planId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["exerciseId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("planId"), Index("exerciseId")],
)
data class PlanExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long,
    val exerciseId: Long,
    val position: Int,
    val restSec: Int,
)

@Entity(
    tableName = "plan_set",
    foreignKeys = [ForeignKey(PlanExerciseEntity::class, ["id"], ["planExerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("planExerciseId")],
)
data class PlanSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planExerciseId: Long,
    val position: Int,
    /** Weight in grams: 62.5 kg is stored as 62500. */
    val weightG: Int,
    val reps: Int,
)

object SessionStatus {
    const val ACTIVE = "ACTIVE"
    const val FINISHED = "FINISHED"
}

/**
 * A workout. Deleting its plan only clears [planId]; [planName] keeps the label for history.
 * Rest state lives here too, so the UI and the background service share one source of truth.
 */
@Entity(
    tableName = "session",
    foreignKeys = [ForeignKey(PlanEntity::class, ["id"], ["planId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("planId"), Index("status")],
)
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val planId: Long?,
    val planName: String,
    val startedAt: Long,
    val endedAt: Long? = null,
    val status: String = SessionStatus.ACTIVE,
    /** Wall-clock end of the running rest, or null when not resting. */
    val restEndsAt: Long? = null,
    val restTotalSec: Int? = null,
    /** The set whose check started the running rest. */
    val restSetId: Long? = null,
)

@Entity(
    tableName = "session_exercise",
    foreignKeys = [
        ForeignKey(SessionEntity::class, ["id"], ["sessionId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(ExerciseEntity::class, ["id"], ["exerciseId"], onDelete = ForeignKey.RESTRICT),
    ],
    indices = [Index("sessionId"), Index("exerciseId")],
)
data class SessionExerciseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val exerciseId: Long,
    val position: Int,
    val restSec: Int,
    val addedDuringSession: Boolean = false,
)

@Entity(
    tableName = "session_set",
    foreignKeys = [ForeignKey(SessionExerciseEntity::class, ["id"], ["sessionExerciseId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("sessionExerciseId")],
)
data class SessionSetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionExerciseId: Long,
    val position: Int,
    /** What the plan asked for; null for sets added during the workout. */
    val plannedWeightG: Int?,
    val plannedReps: Int?,
    val weightG: Int,
    val reps: Int,
    val done: Boolean = false,
    val completedAt: Long? = null,
    /** Actual rest taken after this set, in seconds. */
    val restTakenSec: Int? = null,
)

/**
 * A muscle an exercise trains. [muscle] is a [io.github.acaksoy.winterarc.domain.Muscle] name;
 * [main] muscles count each set in full toward the muscle balance, the others count half.
 */
@Entity(
    tableName = "exercise_muscle",
    primaryKeys = ["exerciseId", "muscle"],
    foreignKeys = [ForeignKey(ExerciseEntity::class, ["id"], ["exerciseId"], onDelete = ForeignKey.CASCADE)],
)
data class ExerciseMuscleEntity(
    val exerciseId: Long,
    val muscle: String,
    val main: Boolean,
)
