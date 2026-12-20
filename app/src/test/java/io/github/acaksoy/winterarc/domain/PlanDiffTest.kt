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

    @Test fun reportsChangedAddedAndRemovedSets() {
        val new = ex(1, "Bench Press", 90, 60_000 to 8, 60_000 to 8, 62_500 to 6, 60_000 to 8)
        val lat = ex(2, "Lat Pulldown", 90, 50_000 to 10)
        assertEquals(
            listOf(
                "Bench Press set 3: 60 kg × 8 → 62.5 kg × 6",
                "Bench Press: added set 4 (60 kg × 8)",
                "Bench Press: rest 2:00 → 1:30",
                "Added Lat Pulldown (1 set)",
            ),
            PlanDiff.changes(PlanShape(listOf(bench)), PlanShape(listOf(new, lat))),
        )
    }

    @Test fun estimateRoundsUpToFiveMinutes() {
        // 3 sets: 3*45 + 2*120 = 375 s = 6.25 min -> 10
        assertEquals(10, PlanEstimate.minutes(PlanShape(listOf(bench))))
        assertEquals(0, PlanEstimate.minutes(PlanShape(emptyList())))
    }
}
