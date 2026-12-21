package io.github.acaksoy.winterarc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class RecordsTest {
    private fun check(history: Boolean, bestW: Int?, bestR: Int?, w: Int, r: Int) =
        Records.forCheckedSet("Bench Press", history, bestW, bestR, w, r, Locale.US)

    @Test fun noCelebrationWithoutHistory() {
        assertTrue(check(history = false, bestW = 50_000, bestR = 5, w = 100_000, r = 20).isEmpty())
    }

    @Test fun heavierSetIsWeightRecord() {
        val hits = check(true, 60_000, 10, 62_500, 6)
        assertEquals(listOf("New record! Bench Press best weight: 62.5 kg"), hits.map { it.message })
    }

    @Test fun equalIsNotARecord() {
        assertTrue(check(true, 60_000, 10, 60_000, 10).isEmpty())
    }

    @Test fun bothRecordsInOneSet() {
        val hits = check(true, 60_000, 10, 65_000, 12)
        assertEquals(listOf(RecordKind.WEIGHT, RecordKind.REPS), hits.map { it.kind })
    }

    @Test fun volumeRecord() {
        assertEquals(
            "New record! Bench Press best volume: 1,520 kg",
            Records.forSessionVolume("Bench Press", 1_400_000L, 1_520_000L, Locale.US)?.message,
        )
        assertNull(Records.forSessionVolume("Bench Press", null, 1_520_000L, Locale.US))
        assertNull(Records.forSessionVolume("Bench Press", 1_600_000L, 1_520_000L, Locale.US))
    }

    @Test fun weightAndRepsOfOneSetShareOneToast() {
        val toasts = RecordToast.from(check(true, 60_000, 10, 65_000, 12))
        assertEquals(1, toasts.size)
        val toast = toasts.single()
        assertEquals("New PRs", toast.headline)
        assertEquals("Bench Press", toast.exerciseName)
        assertEquals(listOf("Best weight" to "65 kg", "Best reps" to "12 reps"), toast.hits.map { it.title to it.shownValue })
    }

    @Test fun singleRecordSaysNewPr() {
        val toast = RecordToast.from(check(true, 60_000, 10, 50_000, 12)).single()
        assertEquals("New PR", toast.headline)
        assertEquals(listOf("Best reps" to "12 reps"), toast.hits.map { it.title to it.shownValue })
    }

    @Test fun volumeRecordsOfDifferentExercisesGetTheirOwnToasts() {
        val hits = listOfNotNull(
            Records.forSessionVolume("Bench Press", 1_400_000L, 1_520_000L, Locale.US),
            Records.forSessionVolume("Lat Pulldown", 900_000L, 1_000_000L, Locale.US),
        )
        val toasts = RecordToast.from(hits)
        assertEquals(listOf("Bench Press", "Lat Pulldown"), toasts.map { it.exerciseName })
        assertEquals("Best volume" to "1,520 kg", toasts[0].hits.single().let { it.title to it.shownValue })
    }

    @Test fun noToastWithoutRecords() {
        assertTrue(RecordToast.from(emptyList()).isEmpty())
    }
}
