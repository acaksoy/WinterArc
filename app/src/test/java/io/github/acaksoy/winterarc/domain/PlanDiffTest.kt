package io.github.acaksoy.winterarc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class PlanDiffTest {
    init { Locale.setDefault(Locale.US) }

    private fun ex(id: Long, name: String, rest: Int, vararg sets: Pair<Int, Int>) =
        ExerciseShape(id, name, rest, sets.map { SetShape(it.first, it.second) })

    private val bench = ex(1, "Bench Press", 120, 60_000 to 8, 60_000 to 8, 60_000 to 8)

    @Test fun identicalHasNoChanges() {
        assertTrue(PlanDiff.changes(PlanShape(listOf(bench)), PlanShape(listOf(bench))).isEmpty())
    }

    @Test fun groupsChangesByExercise() {
        val new = ex(1, "Bench Press", 90, 62_500 to 8, 60_000 to 10, 62_500 to 6, 60_000 to 8)
        val lat = ex(2, "Lat Pulldown", 90, 50_000 to 10, 50_000 to 10)
        val changes = PlanDiff.changes(PlanShape(listOf(bench)), PlanShape(listOf(new, lat)))
        assertEquals(
            listOf(
                ExerciseChange(
                    "Bench Press", ChangeKind.CHANGED,
                    listOf(
                        ChangeLine("Set 1", "60", "62.5 kg"),
                        ChangeLine("Set 2", "8", "10 reps"),
                        ChangeLine("Set 3", "60 kg × 8", "62.5 kg × 6"),
                        ChangeLine("Set 4", null, "60 kg × 8"),
                        ChangeLine("Rest", "2:00", "1:30"),
                    ),
                ),
                ExerciseChange("Lat Pulldown", ChangeKind.ADDED, listOf(ChangeLine("2 sets", null, "50 kg × 10"))),
            ),
            changes,
        )
        assertEquals(6, changes.sumOf { it.count })
    }

    @Test fun reportsRemovedSetsAndExercises() {
        val lat = ex(2, "Lat Pulldown", 90, 50_000 to 10)
        val shorter = ex(1, "Bench Press", 120, 60_000 to 8, 60_000 to 8)
        assertEquals(
            listOf(
                ExerciseChange("Bench Press", ChangeKind.CHANGED, listOf(ChangeLine("Set 3", "60 kg × 8", null))),
                ExerciseChange("Lat Pulldown", ChangeKind.REMOVED, emptyList()),
            ),
            PlanDiff.changes(PlanShape(listOf(bench, lat)), PlanShape(listOf(shorter))),
        )
    }

    /** Reordering during a workout is a change too, also when something else changed. */
    @Test fun reportsANewOrder() {
        val lat = ex(2, "Lat Pulldown", 90, 50_000 to 10)
        val changes = PlanDiff.changes(PlanShape(listOf(bench, lat)), PlanShape(listOf(lat, bench)))
        assertEquals(listOf(ChangeKind.ORDER), changes.map { it.kind })
        assertEquals(listOf("Lat Pulldown", "Bench Press"), changes.single().lines.map { it.new })
    }

    @Test fun addingInTheMiddleIsNotANewOrder() {
        val lat = ex(2, "Lat Pulldown", 90, 50_000 to 10)
        val row = ex(3, "Row", 90, 50_000 to 10)
        val changes = PlanDiff.changes(PlanShape(listOf(bench, lat)), PlanShape(listOf(bench, row, lat)))
        assertEquals(listOf(ChangeKind.ADDED), changes.map { it.kind })
    }

    @Test fun estimateRoundsUpToFiveMinutes() {
        // 3 sets: 3*45 + 2*120 = 375 s = 6.25 min -> 10
        assertEquals(10, PlanEstimate.minutes(PlanShape(listOf(bench))))
        assertEquals(0, PlanEstimate.minutes(PlanShape(emptyList())))
    }
}
