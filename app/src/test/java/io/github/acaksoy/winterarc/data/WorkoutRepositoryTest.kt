package io.github.acaksoy.winterarc.data

import androidx.test.core.app.ApplicationProvider
import io.github.acaksoy.winterarc.data.db.STARTER_EXERCISES
import io.github.acaksoy.winterarc.data.db.WinterArcDatabase
import io.github.acaksoy.winterarc.data.repo.DraftExercise
import io.github.acaksoy.winterarc.data.repo.PlanRepository
import io.github.acaksoy.winterarc.data.repo.WorkoutRepository
import io.github.acaksoy.winterarc.data.repo.loggedSets
import io.github.acaksoy.winterarc.domain.PriorBest
import io.github.acaksoy.winterarc.domain.RecordKind
import io.github.acaksoy.winterarc.domain.SessionRecords
import io.github.acaksoy.winterarc.domain.SetShape
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorkoutRepositoryTest {
    private lateinit var db: WinterArcDatabase
    private lateinit var plans: PlanRepository
    private lateinit var workouts: WorkoutRepository
    private var now = 1_000_000L

    @Before fun setUp() {
        Locale.setDefault(Locale.US)
        db = WinterArcDatabase.create(ApplicationProvider.getApplicationContext(), inMemory = true)
        plans = PlanRepository(db)
        workouts = WorkoutRepository(db, plans) { now }
    }

    @After fun tearDown() = db.close()

    private suspend fun benchPlan(name: String = "Push Day"): Long {
        val bench = plans.createExercise("Bench Press")
        return plans.save(
            null, name,
            listOf(DraftExercise(0, bench.id, bench.name, 120, List(3) { SetShape(60_000, 8) })),
        )
    }

    /** Runs a whole workout, checking every set, and finishes it. */
    private suspend fun doWorkout(planId: Long, weightG: Int? = null): List<String> {
        val id = workouts.start(planId)
        val messages = mutableListOf<String>()
        workouts.get(id)!!.ordered.flatMap { it.sets }.forEach { set ->
            if (weightG != null) workouts.updateSet(set.id, weightG = weightG)
            now += 60_000
            messages += workouts.toggleSet(set.id).map { it.message }
        }
        now += 60_000
        messages += workouts.finish(id).map { it.message }
        return messages
    }

    @Test fun seedsStarterLibrary() = runTest {
        assertEquals(STARTER_EXERCISES.size, plans.library().first().size)
    }

    @Test fun createExerciseReusesSameNameIgnoringCase() = runTest {
        val a = plans.createExercise("  bench   press ")
        val b = plans.createExercise("Bench Press")
        assertEquals(a.id, b.id)
    }

    @Test fun firstEverWorkoutHasNoCelebration() = runTest {
        val planId = benchPlan()
        assertTrue(doWorkout(planId, weightG = 60_000).isEmpty())
    }

    @Test fun heavierSetCelebratesOnceThenVolumeAtFinish() = runTest {
        val planId = benchPlan()
        doWorkout(planId)
        val messages = doWorkout(planId, weightG = 62_500)
        assertEquals(
            listOf(
                "New record! Bench Press best weight: 62.5 kg",
                "New record! Bench Press best volume: 1,500 kg",
            ),
            messages,
        )
    }

    @Test fun recordsAreSharedAcrossPlans() = runTest {
        val push = benchPlan("Push Day")
        val upper = benchPlan("Upper Body")
        doWorkout(push)
        val messages = doWorkout(upper, weightG = 65_000)
        assertTrue(messages.first().contains("best weight: 65 kg"))
    }

    @Test fun checkingStartsRestAndUncheckingCancelsIt() = runTest {
        val id = workouts.start(benchPlan())
        val first = workouts.get(id)!!.ordered.first().sets.first()
        workouts.toggleSet(first.id)
        val resting = workouts.getActive()!!
        assertEquals(now + 120_000, resting.restEndsAt)
        workouts.toggleSet(first.id)
        assertNull(workouts.getActive()!!.restEndsAt)
    }

    @Test fun restTakenIsRecordedWhenNextSetIsChecked() = runTest {
        val id = workouts.start(benchPlan())
        val sets = workouts.get(id)!!.ordered.first().sets
        workouts.toggleSet(sets[0].id)
        now += 45_000
        workouts.toggleSet(sets[1].id)
        assertEquals(45, workouts.get(id)!!.ordered.first().sets[0].restTakenSec)
    }

    @Test fun deletingPlanKeepsSessionsAndStats() = runTest {
        val planId = benchPlan()
        doWorkout(planId)
        plans.delete(planId)
        val history = workouts.history().first()
        assertEquals(1, history.size)
        assertEquals("Push Day", history.first().planName)
        assertEquals(3 * 60_000L * 8, history.first().volumeGReps)
        // Still counts as history: the next heavier set is a record.
        val other = benchPlan("Other")
        assertTrue(doWorkout(other, weightG = 70_000).any { it.contains("best weight") })
    }

    @Test fun summaryAndApplyToPlan() = runTest {
        val planId = benchPlan()
        val id = workouts.start(planId)
        val se = workouts.get(id)!!.ordered.first()
        workouts.updateSet(se.sets[2].id, weightG = 62_500, reps = 6)
        workouts.addExercises(id, listOf(plans.createExercise("Lat Pulldown").id))
        workouts.finish(id)

        val summary = workouts.summary(id)!!
        assertEquals(
            listOf("Bench Press set 3: 60 kg × 8 → 62.5 kg × 6", "Added Lat Pulldown (3 sets)"),
            summary.planChanges,
        )
        workouts.applyToPlan(id)
        val plan = plans.getPlan(planId)!!.ordered
        assertEquals(listOf("Bench Press", "Lat Pulldown"), plan.map { it.exercise.name })
        assertEquals(62_500, plan.first().sets[2].weightG)
        assertTrue(workouts.summary(id)!!.planChanges.isEmpty())
    }

    @Test fun onlyOneActiveWorkout() = runTest {
        val planId = benchPlan()
        val a = workouts.start(planId)
        val b = workouts.start(planId)
        assertEquals(a, b)
        workouts.delete(a)
        assertNull(workouts.getActive())
        assertNotNull(plans.getPlan(planId))
    }

    @Test fun volumeRecordIgnoresUncheckedSets() = runTest {
        val planId = benchPlan()
        doWorkout(planId)
        val id = workouts.start(planId)
        val sets = workouts.get(id)!!.ordered.first().sets
        sets.forEach { workouts.updateSet(it.id, weightG = 100_000) } // heavier, but never checked
        assertTrue(workouts.finish(id).none { it.kind == RecordKind.VOLUME })
    }

    @Test fun reorderKeepsSetsWithTheirExercise() = runTest {
        val id = workouts.start(benchPlan())
        workouts.addExercises(id, listOf(plans.createExercise("Row A").id, plans.createExercise("Row B").id))
        val before = workouts.get(id)!!.ordered
        workouts.reorder(id, listOf(before[2], before[0], before[1]).map { it.item.id })
        val after = workouts.get(id)!!.ordered
        assertEquals(listOf("Row B", "Bench Press", "Row A"), after.map { it.exercise.name })
        assertEquals(before[0].sets, after[1].sets)
    }

    /** The squat case: 20 kg then 40 kg in the first workout ever celebrates, and marks that set. */
    @Test fun secondSetOfFirstWorkoutCanBeARecord() = runTest {
        val id = workouts.start(benchPlan())
        val sets = workouts.get(id)!!.ordered.first().sets
        workouts.updateSet(sets[0].id, weightG = 20_000)
        workouts.updateSet(sets[1].id, weightG = 40_000)
        assertTrue(workouts.toggleSet(sets[0].id).isEmpty())
        now += 60_000
        assertEquals(listOf(RecordKind.WEIGHT), workouts.toggleSet(sets[1].id).map { it.kind })
        val marks = SessionRecords.recordSets(workouts.get(id)!!.loggedSets(), workouts.priorBests(id).first())
        assertEquals(mapOf(sets[1].id to setOf(RecordKind.WEIGHT)), marks)
    }

    /** Looking back at an old workout must not compare it with later ones. */
    @Test fun priorBestsIgnoreLaterWorkouts() = runTest {
        val planId = benchPlan()
        doWorkout(planId)
        now += 60_000
        doWorkout(planId, weightG = 62_500)
        now += 60_000
        doWorkout(planId, weightG = 80_000)
        val second = workouts.history().first()[1]
        assertEquals(listOf(PriorBest(60_000, 8, 1_440_000)), workouts.priorBests(second.id).first().values.toList())
    }
}
