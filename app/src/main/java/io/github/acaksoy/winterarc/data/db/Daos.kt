package io.github.acaksoy.winterarc.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExerciseDao {
    @Query("SELECT * FROM exercise WHERE archived = 0 ORDER BY name COLLATE NOCASE")
    fun observeLibrary(): Flow<List<ExerciseEntity>>

    @Query("SELECT * FROM exercise WHERE id = :id")
    suspend fun get(id: Long): ExerciseEntity?

    @Query("SELECT * FROM exercise WHERE name = :name COLLATE NOCASE LIMIT 1")
    suspend fun findByName(name: String): ExerciseEntity?

    @Insert
    suspend fun insert(exercise: ExerciseEntity): Long

    @Query("UPDATE exercise SET note = :note WHERE id = :id")
    suspend fun setNote(id: Long, note: String)

    @Query("UPDATE exercise SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("UPDATE exercise SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)
}

@Dao
interface PlanDao {
    @Transaction
    @Query("SELECT * FROM plan ORDER BY position, createdAt")
    fun observePlans(): Flow<List<PlanFull>>

    @Transaction
    @Query("SELECT * FROM plan WHERE id = :id")
    fun observePlan(id: Long): Flow<PlanFull?>

    @Transaction
    @Query("SELECT * FROM plan WHERE id = :id")
    suspend fun getPlan(id: Long): PlanFull?

    @Query("SELECT planId, MAX(startedAt) AS lastStartedAt FROM session WHERE planId IS NOT NULL AND status = 'FINISHED' GROUP BY planId")
    fun observeLastDone(): Flow<List<PlanLastDone>>

    @Query("SELECT COALESCE(MAX(position), -1) FROM plan")
    suspend fun maxPosition(): Int

    @Insert suspend fun insertPlan(plan: PlanEntity): Long
    @Update suspend fun updatePlan(plan: PlanEntity)
    @Query("DELETE FROM plan WHERE id = :id") suspend fun deletePlan(id: Long)

    @Insert suspend fun insertPlanExercise(item: PlanExerciseEntity): Long
    @Insert suspend fun insertPlanSets(sets: List<PlanSetEntity>)
    @Query("DELETE FROM plan_exercise WHERE planId = :planId") suspend fun clearPlanExercises(planId: Long)
    @Query("UPDATE plan_exercise SET position = :position WHERE id = :id") suspend fun setPosition(id: Long, position: Int)
}

@Dao
interface SessionDao {
    @Query("SELECT * FROM session WHERE status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    fun observeActive(): Flow<SessionEntity?>

    @Query("SELECT * FROM session WHERE status = 'ACTIVE' ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActive(): SessionEntity?

    @Transaction
    @Query("SELECT * FROM session WHERE id = :id")
    fun observeFull(id: Long): Flow<SessionFull?>

    @Transaction
    @Query("SELECT * FROM session WHERE id = :id")
    suspend fun getFull(id: Long): SessionFull?

    @Query("SELECT * FROM session WHERE id = :id")
    suspend fun get(id: Long): SessionEntity?

    @Insert suspend fun insertSession(session: SessionEntity): Long
    @Update suspend fun updateSession(session: SessionEntity)
    @Query("DELETE FROM session WHERE id = :id") suspend fun deleteSession(id: Long)

    @Insert suspend fun insertExercise(item: SessionExerciseEntity): Long
    @Query("UPDATE session_exercise SET restSec = :restSec WHERE id = :id") suspend fun setExerciseRest(id: Long, restSec: Int)
    @Query("UPDATE session_exercise SET position = :position WHERE id = :id AND sessionId = :sessionId") suspend fun setExercisePosition(sessionId: Long, id: Long, position: Int)
    @Query("SELECT COALESCE(MAX(position), -1) FROM session_exercise WHERE sessionId = :sessionId") suspend fun maxExercisePosition(sessionId: Long): Int

    @Insert suspend fun insertSet(set: SessionSetEntity): Long
    @Insert suspend fun insertSets(sets: List<SessionSetEntity>)
    @Update suspend fun updateSet(set: SessionSetEntity)
    @Delete suspend fun deleteSet(set: SessionSetEntity)
    @Query("SELECT * FROM session_set WHERE id = :id") suspend fun getSet(id: Long): SessionSetEntity?
    @Query("SELECT * FROM session_exercise WHERE id = :id") suspend fun getExercise(id: Long): SessionExerciseEntity?
    @Query("SELECT * FROM session_set WHERE sessionExerciseId = :sessionExerciseId ORDER BY position") suspend fun setsOf(sessionExerciseId: Long): List<SessionSetEntity>

    @Query("UPDATE session SET restEndsAt = :endsAt, restTotalSec = :totalSec, restSetId = :setId WHERE id = :sessionId")
    suspend fun setRest(sessionId: Long, endsAt: Long?, totalSec: Int?, setId: Long?)

    @Query("UPDATE session_set SET restTakenSec = :sec WHERE id = :setId")
    suspend fun setRestTaken(setId: Long, sec: Int)

    @Query(
        """
        SELECT s.id, s.planName, s.startedAt, s.endedAt,
               COALESCE(SUM(CASE WHEN ss.done = 1 THEN 1 ELSE 0 END), 0) AS setsDone,
               COALESCE(SUM(CASE WHEN ss.done = 1 THEN CAST(ss.weightG AS INTEGER) * ss.reps ELSE 0 END), 0) AS volumeGReps,
               COUNT(DISTINCT se.id) AS exerciseCount
        FROM session s
        LEFT JOIN session_exercise se ON se.sessionId = s.id
        LEFT JOIN session_set ss ON ss.sessionExerciseId = se.id
        WHERE s.status = 'FINISHED'
        GROUP BY s.id
        ORDER BY s.startedAt DESC
        """
    )
    fun observeHistory(): Flow<List<SessionListRow>>
}

/** Records and progress, always across every plan: one exercise has one history. */
@Dao
interface StatsDao {
    /** Heaviest done set before this one: finished sessions plus earlier sets of [sessionId]. */
    @Query(
        """
        SELECT MAX(ss.weightG) FROM session_set ss
          JOIN session_exercise se ON ss.sessionExerciseId = se.id
          JOIN session s ON se.sessionId = s.id
          WHERE se.exerciseId = :exerciseId AND ss.done = 1 AND ss.id != :excludeSetId
            AND (s.status = 'FINISHED' OR s.id = :sessionId)
        """
    )
    suspend fun priorBestWeight(exerciseId: Long, sessionId: Long, excludeSetId: Long): Int?

    @Query(
        """
        SELECT MAX(ss.reps) FROM session_set ss
          JOIN session_exercise se ON ss.sessionExerciseId = se.id
          JOIN session s ON se.sessionId = s.id
          WHERE se.exerciseId = :exerciseId AND ss.done = 1 AND ss.id != :excludeSetId
            AND (s.status = 'FINISHED' OR s.id = :sessionId)
        """
    )
    suspend fun priorBestReps(exerciseId: Long, sessionId: Long, excludeSetId: Long): Int?

    /** Best single-session volume of an exercise in finished sessions other than [excludeSessionId]. */
    @Query(
        """
        SELECT MAX(v) FROM (
          SELECT SUM(CAST(ss.weightG AS INTEGER) * ss.reps) AS v FROM session_set ss
            JOIN session_exercise se ON ss.sessionExerciseId = se.id
            JOIN session s ON se.sessionId = s.id
            WHERE se.exerciseId = :exerciseId AND ss.done = 1 AND s.status = 'FINISHED' AND s.id != :excludeSessionId
            GROUP BY s.id)
        """
    )
    suspend fun priorBestVolume(exerciseId: Long, excludeSessionId: Long): Long?

    /** Per exercise of [sessionId]: bests over the finished workouts that started before it. */
    @Query(
        """
        SELECT exerciseId, MAX(w) AS weightG, MAX(r) AS reps, MAX(v) AS volumeGReps FROM (
          SELECT se.exerciseId AS exerciseId, MAX(ss.weightG) AS w, MAX(ss.reps) AS r,
                 SUM(CAST(ss.weightG AS INTEGER) * ss.reps) AS v
          FROM session_set ss
            JOIN session_exercise se ON ss.sessionExerciseId = se.id
            JOIN session s ON se.sessionId = s.id
          WHERE ss.done = 1 AND s.status = 'FINISHED' AND s.id != :sessionId
            AND s.startedAt < (SELECT startedAt FROM session WHERE id = :sessionId)
            AND se.exerciseId IN (SELECT exerciseId FROM session_exercise WHERE sessionId = :sessionId)
          GROUP BY se.exerciseId, s.id)
        GROUP BY exerciseId
        """
    )
    fun observePriorBests(sessionId: Long): Flow<List<PriorBestRow>>

    @Query(
        """
        SELECT s.id AS sessionId, s.startedAt AS time,
               MAX(ss.weightG) AS bestWeightG, MAX(ss.reps) AS bestReps,
               SUM(CAST(ss.weightG AS INTEGER) * ss.reps) AS volumeGReps
        FROM session_set ss
          JOIN session_exercise se ON ss.sessionExerciseId = se.id
          JOIN session s ON se.sessionId = s.id
        WHERE se.exerciseId = :exerciseId AND ss.done = 1 AND s.status = 'FINISHED'
        GROUP BY s.id
        ORDER BY s.startedAt
        """
    )
    fun observeExerciseStats(exerciseId: Long): Flow<List<ExerciseSessionStat>>

    @Query(
        """
        SELECT e.id AS exerciseId, e.name AS name, MAX(ss.weightG) AS bestWeightG
        FROM session_set ss
          JOIN session_exercise se ON ss.sessionExerciseId = se.id
          JOIN session s ON se.sessionId = s.id
          JOIN exercise e ON e.id = se.exerciseId
        WHERE ss.done = 1 AND s.status = 'FINISHED'
        GROUP BY e.id
        ORDER BY MAX(s.startedAt) DESC
        """
    )
    fun observeExercisesWithHistory(): Flow<List<ExerciseBest>>

    /** Best (heaviest) done set of an exercise in finished sessions, for "Best 60 kg × 10". */
    @Query(
        """
        SELECT ss.* FROM session_set ss
          JOIN session_exercise se ON ss.sessionExerciseId = se.id
          JOIN session s ON se.sessionId = s.id
        WHERE se.exerciseId = :exerciseId AND ss.done = 1 AND s.status = 'FINISHED'
        ORDER BY ss.weightG DESC, ss.reps DESC LIMIT 1
        """
    )
    suspend fun bestSet(exerciseId: Long): SessionSetEntity?
}

@Dao
interface LastSetDao {
    /** Most recent done set of an exercise in a finished session: the default for a newly added exercise. */
    @Query(
        """
        SELECT ss.* FROM session_set ss
          JOIN session_exercise se ON ss.sessionExerciseId = se.id
          JOIN session s ON se.sessionId = s.id
        WHERE se.exerciseId = :exerciseId AND ss.done = 1 AND s.status = 'FINISHED'
        ORDER BY s.startedAt DESC, ss.position DESC LIMIT 1
        """
    )
    suspend fun lastDoneSet(exerciseId: Long): SessionSetEntity?
}

@Dao
interface MuscleDao {
    @Query("SELECT * FROM exercise_muscle")
    fun observeAll(): Flow<List<ExerciseMuscleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rows: List<ExerciseMuscleEntity>)
}
