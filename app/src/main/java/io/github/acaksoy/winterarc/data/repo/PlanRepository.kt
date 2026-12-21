package io.github.acaksoy.winterarc.data.repo

import androidx.room.withTransaction
import io.github.acaksoy.winterarc.data.db.ExerciseEntity
import io.github.acaksoy.winterarc.data.db.ExerciseMuscleEntity
import io.github.acaksoy.winterarc.data.db.PlanEntity
import io.github.acaksoy.winterarc.data.db.PlanExerciseEntity
import io.github.acaksoy.winterarc.data.db.PlanFull
import io.github.acaksoy.winterarc.data.db.PlanSetEntity
import io.github.acaksoy.winterarc.data.db.WinterArcDatabase
import io.github.acaksoy.winterarc.domain.ExerciseShape
import io.github.acaksoy.winterarc.domain.Muscle
import io.github.acaksoy.winterarc.domain.MuscleHit
import io.github.acaksoy.winterarc.domain.PlanShape
import io.github.acaksoy.winterarc.domain.SetShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

data class PlanCard(val plan: PlanFull, val lastDoneAt: Long?)

/** Editable copy of a plan exercise. [key] is stable while editing, for drag and drop. */
data class DraftExercise(
    val key: Long,
    val exerciseId: Long,
    val name: String,
    val restSec: Int,
    val sets: List<SetShape>,
)

fun PlanFull.toShape() = PlanShape(
    ordered.map { pe ->
        ExerciseShape(pe.exercise.id, pe.exercise.name, pe.item.restSec, pe.sets.map { SetShape(it.weightG, it.reps) })
    },
)

fun PlanFull.toDraft(): List<DraftExercise> = ordered.map { pe ->
    DraftExercise(pe.item.id, pe.exercise.id, pe.exercise.name, pe.item.restSec, pe.sets.map { SetShape(it.weightG, it.reps) })
}

class PlanRepository(private val db: WinterArcDatabase) {
    private val plans = db.planDao()
    private val exercises = db.exerciseDao()
    private val muscleDao = db.muscleDao()

    fun planCards(): Flow<List<PlanCard>> =
        combine(plans.observePlans(), plans.observeLastDone()) { list, last ->
            val byPlan = last.associate { it.planId to it.lastStartedAt }
            list.map { PlanCard(it, byPlan[it.plan.id]) }
        }

    fun plan(id: Long): Flow<PlanFull?> = plans.observePlan(id)

    suspend fun getPlan(id: Long): PlanFull? = plans.getPlan(id)

    /** Creates ([planId] null) or replaces a plan with the drafted exercises. Returns the plan id. */
    suspend fun save(planId: Long?, name: String, draft: List<DraftExercise>): Long = db.withTransaction {
        val now = System.currentTimeMillis()
        val id = if (planId == null) {
            plans.insertPlan(PlanEntity(name = name.trim(), position = plans.maxPosition() + 1, createdAt = now, updatedAt = now))
        } else {
            val existing = plans.getPlan(planId)?.plan ?: error("Plan $planId not found")
            plans.updatePlan(existing.copy(name = name.trim(), updatedAt = now))
            plans.clearPlanExercises(planId)
            planId
        }
        writeExercises(id, draft.map { ExerciseShape(it.exerciseId, it.name, it.restSec, it.sets) })
        id
    }

    /** Replaces a plan's exercises with [shape] (used when a finished workout updates its plan). */
    suspend fun replaceContents(planId: Long, shape: PlanShape) = db.withTransaction {
        val existing = plans.getPlan(planId)?.plan ?: return@withTransaction
        plans.updatePlan(existing.copy(updatedAt = System.currentTimeMillis()))
        plans.clearPlanExercises(planId)
        writeExercises(planId, shape.exercises)
    }

    private suspend fun writeExercises(planId: Long, items: List<ExerciseShape>) {
        items.forEachIndexed { index, ex ->
            val peId = plans.insertPlanExercise(
                PlanExerciseEntity(planId = planId, exerciseId = ex.exerciseId, position = index, restSec = ex.restSec),
            )
            plans.insertPlanSets(ex.sets.mapIndexed { i, s -> PlanSetEntity(planExerciseId = peId, position = i, weightG = s.weightG, reps = s.reps) })
        }
    }

    suspend fun reorder(orderedPlanExerciseIds: List<Long>) = db.withTransaction {
        orderedPlanExerciseIds.forEachIndexed { index, id -> plans.setPosition(id, index) }
    }

    /** Past sessions survive: their planId is set to null and they keep the plan's name. */
    suspend fun delete(planId: Long) = plans.deletePlan(planId)

    fun library(): Flow<List<ExerciseEntity>> = exercises.observeLibrary()

    /** Muscles of every exercise, by exercise id. */
    fun muscles(): Flow<Map<Long, List<MuscleHit>>> = muscleDao.observeAll().map { rows ->
        rows.groupBy { it.exerciseId }.mapValues { (_, list) ->
            list.mapNotNull { r -> Muscle.parse(r.muscle)?.let { MuscleHit(it, r.main) } }
        }
    }

    /**
     * Returns the existing exercise with that name (un-archiving it) or creates it. [muscles] are
     * only written for a new exercise; an existing one keeps what it has.
     */
    suspend fun createExercise(name: String, muscles: List<MuscleHit> = emptyList()): ExerciseEntity {
        val clean = name.trim().replace(Regex("\\s+"), " ")
        require(clean.isNotEmpty())
        exercises.findByName(clean)?.let { found ->
            if (found.archived) exercises.setArchived(found.id, false)
            return found.copy(archived = false)
        }
        val id = exercises.insert(ExerciseEntity(name = clean))
        if (muscles.isNotEmpty()) {
            muscleDao.insertAll(muscles.map { ExerciseMuscleEntity(id, it.muscle.name, it.main) })
        }
        return exercises.get(id)!!
    }

    suspend fun setNote(exerciseId: Long, note: String) = exercises.setNote(exerciseId, note.trim())
}
