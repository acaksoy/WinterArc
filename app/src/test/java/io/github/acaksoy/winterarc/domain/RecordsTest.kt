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

    @Test fun toastShowsOnlyWeightWhenWeightAndRepsBothBeaten() {
        val toast = RecordToast.from(check(true, 60_000, 10, 65_000, 12))!!
        assertEquals(RecordKind.WEIGHT, toast.hit.kind)
        assertEquals("New best weight", toast.headline)
        assertEquals("Bench Press", toast.label)
        assertEquals("65 kg", toast.value)
    }

    @Test fun toastShowsRepsWithUnit() {
        val toast = RecordToast.from(check(true, 60_000, 10, 50_000, 12))!!
        assertEquals("New best reps", toast.headline)
        assertEquals("12 reps", toast.value)
    }

    @Test fun toastCountsOtherVolumeRecords() {
        val hits = listOfNotNull(
            Records.forSessionVolume("Bench Press", 1_400_000L, 1_520_000L, Locale.US),
            Records.forSessionVolume("Lat Pulldown", 900_000L, 1_000_000L, Locale.US),
            Records.forSessionVolume("Dips", 300_000L, 400_000L, Locale.US),
        )
        val toast = RecordToast.from(hits)!!
        assertEquals("New best volume", toast.headline)
        assertEquals("Bench Press +2 more", toast.label)
        assertEquals("1,520 kg", toast.value)
    }

    @Test fun noToastWithoutRecords() {
        assertNull(RecordToast.from(emptyList()))
    }
}
