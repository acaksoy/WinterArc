package io.github.acaksoy.winterarc.data.repo

import androidx.room.withTransaction
import io.github.acaksoy.winterarc.data.db.ExerciseSessionStat
import io.github.acaksoy.winterarc.data.db.SessionEntity
import io.github.acaksoy.winterarc.data.db.SessionExerciseEntity
import io.github.acaksoy.winterarc.data.db.SessionFull
import io.github.acaksoy.winterarc.data.db.SessionListRow
import io.github.acaksoy.winterarc.data.db.SessionSetEntity
import io.github.acaksoy.winterarc.data.db.SessionStatus
import io.github.acaksoy.winterarc.data.db.WinterArcDatabase
import io.github.acaksoy.winterarc.domain.ExerciseChange
import io.github.acaksoy.winterarc.domain.ExerciseShape
import io.github.acaksoy.winterarc.domain.LoggedSet
import io.github.acaksoy.winterarc.domain.PlanDiff
import io.github.acaksoy.winterarc.domain.PlanShape
import io.github.acaksoy.winterarc.domain.PriorBest
import io.github.acaksoy.winterarc.domain.RecordHit
import io.github.acaksoy.winterarc.domain.Records
import io.github.acaksoy.winterarc.domain.RestSteps
import io.github.acaksoy.winterarc.domain.SetShape
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

data class WorkoutSummary(
    val session: SessionEntity,
    val durationMs: Long,
    val setsDone: Int,
    val setsTotal: Int,
    val volumeGReps: Long,
    /** Changes "Update the plan?" would apply; empty when nothing differs or the plan is gone. */
    val planChanges: List<ExerciseChange>,
    val planStillExists: Boolean,
)

fun SessionFull.toShape() = PlanShape(
    ordered.map { se ->
        ExerciseShape(se.exercise.id, se.exercise.name, se.item.restSec, se.sets.map { SetShape(it.weightG, it.reps) })
    },
)

/** The checked sets, for the record rules. */
fun SessionFull.loggedSets(): List<LoggedSet> = ordered.flatMap { se ->
    se.sets.filter { it.done }.map { LoggedSet(it.id, se.exercise.id, se.exercise.name, it.weightG, it.reps, it.completedAt ?: 0) }
}

class WorkoutRepository(
    private val db: WinterArcDatabase,
    private val planRepository: PlanRepository,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val sessions = db.sessionDao()
    private val stats = db.statsDao()

    val active: Flow<SessionEntity?> = sessions.observeActive()

    suspend fun getActive(): SessionEntity? = sessions.getActive()

    fun observe(sessionId: Long): Flow<SessionFull?> = sessions.observeFull(sessionId)

    suspend fun get(sessionId: Long): SessionFull? = sessions.getFull(sessionId)

    fun history(): Flow<List<SessionListRow>> = sessions.observeHistory()

    /** Starts a workout from a plan, or returns the workout already in progress. */
    suspend fun start(planId: Long): Long = db.withTransaction {
        sessions.getActive()?.let { return@withTransaction it.id }
        val plan = planRepository.getPlan(planId) ?: error("Plan $planId not found")
        val sessionId = sessions.insertSession(SessionEntity(planId = planId, planName = plan.plan.name, startedAt = clock()))
        plan.ordered.forEachIndexed { index, pe ->
            val seId = sessions.insertExercise(
                SessionExerciseEntity(sessionId = sessionId, exerciseId = pe.exercise.id, position = index, restSec = pe.item.restSec),
            )
            sessions.insertSets(
                pe.sets.mapIndexed { i, s ->
                    SessionSetEntity(
                        sessionExerciseId = seId, position = i,
                        plannedWeightG = s.weightG, plannedReps = s.reps, weightG = s.weightG, reps = s.reps,
                    )
                },
            )
        }
        sessionId
    }

    suspend fun updateSet(setId: Long, weightG: Int? = null, reps: Int? = null) {
        val set = sessions.getSet(setId) ?: return
        sessions.updateSet(set.copy(weightG = weightG ?: set.weightG, reps = reps ?: set.reps))
    }

    /**
     * Checks or unchecks a set. Checking starts the exercise's rest (unless the whole workout is done)
     * and returns any weight/reps records the set beats.
     */
    suspend fun toggleSet(setId: Long): List<RecordHit> = db.withTransaction {
        val set = sessions.getSet(setId) ?: return@withTransaction emptyList()
        val se = sessions.getExercise(set.sessionExerciseId) ?: return@withTransaction emptyList()
        val session = sessions.get(se.sessionId) ?: return@withTransaction emptyList()
        val now = clock()

        if (set.done) {
            sessions.updateSet(set.copy(done = false, completedAt = null))
            if (session.restSetId == setId) sessions.setRest(session.id, null, null, null)
            return@withTransaction emptyList()
        }

        val name = db.exerciseDao().get(se.exerciseId)?.name.orEmpty()
        val hits = Records.forCheckedSet(
            exerciseName = name,
            priorBestWeightG = stats.priorBestWeight(se.exerciseId, session.id, setId),
            priorBestReps = stats.priorBestReps(se.exerciseId, session.id, setId),
            weightG = set.weightG,
            reps = set.reps,
        )
        sessions.updateSet(set.copy(done = true, completedAt = now))
        endRunningRest(session, now)

        val full = sessions.getFull(session.id)
        val allDone = full != null && full.exercises.all { ex -> ex.sets.all { it.done } }
        if (!allDone) {
            sessions.setRest(session.id, now + se.restSec * 1000L, se.restSec, setId)
        }
        hits
    }

    /** Records how long the running rest actually lasted and clears it. */
    private suspend fun endRunningRest(session: SessionEntity, now: Long) {
        val endsAt = session.restEndsAt ?: return
        val total = session.restTotalSec ?: 0
        val startedAt = endsAt - total * 1000L
        val taken = ((minOf(now, endsAt) - startedAt) / 1000).toInt().coerceIn(0, total)
        session.restSetId?.let { sessions.setRestTaken(it, taken) }
        sessions.setRest(session.id, null, null, null)
    }

    suspend fun skipRest(sessionId: Long) = db.withTransaction {
        val s = sessions.get(sessionId) ?: return@withTransaction
        endRunningRest(s, clock())
    }

    /** Called when the countdown reaches zero. */
    suspend fun completeRest(sessionId: Long) = db.withTransaction {
        val s = sessions.get(sessionId) ?: return@withTransaction
        val endsAt = s.restEndsAt ?: return@withTransaction
        endRunningRest(s, maxOf(clock(), endsAt))
    }

    suspend fun extendRest(sessionId: Long, seconds: Int) = db.withTransaction {
        val s = sessions.get(sessionId) ?: return@withTransaction
        val endsAt = s.restEndsAt ?: return@withTransaction
        sessions.setRest(sessionId, endsAt + seconds * 1000L, (s.restTotalSec ?: 0) + seconds, s.restSetId)
    }

    suspend fun setExerciseRest(sessionExerciseId: Long, restSec: Int) = sessions.setExerciseRest(sessionExerciseId, restSec)

    suspend fun cycleExerciseRest(sessionExerciseId: Long) {
        val se = sessions.getExercise(sessionExerciseId) ?: return
        sessions.setExerciseRest(sessionExerciseId, RestSteps.next(se.restSec))
    }

    /** Puts the workout's exercises in the given order. */
    suspend fun reorder(sessionId: Long, orderedIds: List<Long>) = db.withTransaction {
        orderedIds.forEachIndexed { index, id -> sessions.setExercisePosition(sessionId, id, index) }
    }

    suspend fun addSet(sessionExerciseId: Long) = db.withTransaction {
        val existing = sessions.setsOf(sessionExerciseId)
        val last = existing.lastOrNull()
        sessions.insertSet(
            SessionSetEntity(
                sessionExerciseId = sessionExerciseId, position = (last?.position ?: -1) + 1,
                plannedWeightG = null, plannedReps = null,
                weightG = last?.weightG ?: 0, reps = last?.reps ?: 10,
            ),
        )
    }

    suspend fun removeSet(setId: Long) = db.withTransaction {
        val set = sessions.getSet(setId) ?: return@withTransaction
        val se = sessions.getExercise(set.sessionExerciseId) ?: return@withTransaction
        val session = sessions.get(se.sessionId)
        if (session?.restSetId == setId) sessions.setRest(session.id, null, null, null)
        sessions.deleteSet(set)
    }

    /** Adds library exercises to the running workout, 3 sets at the last weight used (or empty). */
    suspend fun addExercises(sessionId: Long, exerciseIds: List<Long>) = db.withTransaction {
        var position = sessions.maxExercisePosition(sessionId)
        exerciseIds.forEach { exerciseId ->
            position += 1
            val seId = sessions.insertExercise(
                SessionExerciseEntity(
                    sessionId = sessionId, exerciseId = exerciseId, position = position,
                    restSec = RestSteps.DEFAULT, addedDuringSession = true,
                ),
            )
            val last = db.lastSetDao().lastDoneSet(exerciseId)
            sessions.insertSets(
                (0 until 3).map { i ->
                    SessionSetEntity(
                        sessionExerciseId = seId, position = i, plannedWeightG = null, plannedReps = null,
                        weightG = last?.weightG ?: 0, reps = last?.reps ?: 10,
                    )
                },
            )
        }
    }

    /** Ends the workout and returns volume records (checked at the end of a session only). */
    suspend fun finish(sessionId: Long): List<RecordHit> = db.withTransaction {
        val full = sessions.getFull(sessionId) ?: return@withTransaction emptyList()
        val now = clock()
        endRunningRest(full.session, now)

        val volumes = linkedMapOf<Long, Pair<String, Long>>()
        full.ordered.forEach { se ->
            val v = se.sets.filter { it.done }.sumOf { it.weightG.toLong() * it.reps }
            val prev = volumes[se.exercise.id]?.second ?: 0L
            volumes[se.exercise.id] = se.exercise.name to (prev + v)
        }
        val hits = volumes.mapNotNull { (exerciseId, pair) ->
            if (pair.second <= 0) null
            else Records.forSessionVolume(pair.first, stats.priorBestVolume(exerciseId, sessionId), pair.second)
        }
        val fresh = sessions.get(sessionId)!!
        sessions.updateSession(fresh.copy(status = SessionStatus.FINISHED, endedAt = now))
        hits
    }

    suspend fun delete(sessionId: Long) = sessions.deleteSession(sessionId)

    suspend fun summary(sessionId: Long): WorkoutSummary? {
        val full = sessions.getFull(sessionId) ?: return null
        val s = full.session
        val allSets = full.exercises.flatMap { it.sets }
        val done = allSets.filter { it.done }
        val plan = s.planId?.let { planRepository.getPlan(it) }
        val changes = if (plan != null) PlanDiff.changes(plan.toShape(), full.toShape()) else emptyList()
        return WorkoutSummary(
            session = s,
            durationMs = (s.endedAt ?: clock()) - s.startedAt,
            setsDone = done.size,
            setsTotal = allSets.size,
            volumeGReps = done.sumOf { it.weightG.toLong() * it.reps },
            planChanges = changes,
            planStillExists = plan != null,
        )
    }

    /** "Yes" on "Update the plan with these changes?": the plan takes this workout's exercises and sets. */
    suspend fun applyToPlan(sessionId: Long) {
        val full = sessions.getFull(sessionId) ?: return
        val planId = full.session.planId ?: return
        planRepository.replaceContents(planId, full.toShape())
    }

    /** Bests from before this workout, for finding its records. */
    fun priorBests(sessionId: Long): Flow<Map<Long, PriorBest>> = stats.observePriorBests(sessionId)
        .map { rows -> rows.associate { it.exerciseId to PriorBest(it.weightG, it.reps, it.volumeGReps) } }
        .distinctUntilChanged()

    suspend fun bestSet(exerciseId: Long): SessionSetEntity? = stats.bestSet(exerciseId)
}

class StatsRepository(db: WinterArcDatabase) {
    private val stats = db.statsDao()
    fun exercisesWithHistory() = stats.observeExercisesWithHistory()
    fun exerciseStats(exerciseId: Long): Flow<List<ExerciseSessionStat>> = stats.observeExerciseStats(exerciseId)
}
