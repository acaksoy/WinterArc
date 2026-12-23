package io.github.acaksoy.winterarc.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SessionRecordsTest {
    private fun set(id: Long, w: Int, r: Int, at: Long = id, ex: Long = 1) = LoggedSet(id, ex, "Back Squat", w, r, at)
    private val prior = mapOf(1L to PriorBest(60_000, 10, 1_800_000))

    /** 20 kg, then 40 kg in the very first workout: the second set is a record. */
    @Test fun firstWorkoutCountsFromTheSecondSet() {
        assertEquals(
            mapOf(2L to setOf(RecordKind.WEIGHT)),
            SessionRecords.recordSets(listOf(set(1, 20_000, 8), set(2, 40_000, 8), set(3, 40_000, 8)), emptyMap()),
        )
    }

    @Test fun earlierWorkoutsSetTheMark() {
        assertTrue(SessionRecords.recordSets(listOf(set(1, 20_000, 8), set(2, 60_000, 10)), prior).isEmpty())
        assertEquals(
            mapOf(1L to setOf(RecordKind.WEIGHT, RecordKind.REPS)),
            SessionRecords.recordSets(listOf(set(1, 62_500, 11), set(2, 62_500, 11)), prior),
        )
    }

    @Test fun goesByWhenSetsWereCheckedNotTheirPosition() {
        val sets = listOf(set(1, 40_000, 8, at = 20), set(2, 20_000, 8, at = 10))
        assertEquals(setOf(1L), SessionRecords.recordSets(sets, emptyMap()).keys)
    }

    @Test fun exercisesDoNotMix() {
        assertTrue(SessionRecords.recordSets(listOf(set(1, 20_000, 8), set(2, 90_000, 8, ex = 2)), emptyMap()).isEmpty())
    }

    @Test fun reportShowsFinalBestNextToTheOldOne() {
        val report = SessionRecords.report(listOf(set(1, 60_000, 10), set(2, 62_500, 10), set(3, 65_000, 12)), prior, Locale.US)
        assertEquals(
            listOf("65 kg" to "60 kg", "12 reps" to "10", "2,005 kg" to "1,800 kg"),
            report.map { it.value to it.previous },
        )
    }

    /** Volume needs an earlier workout to compare with. */
    @Test fun firstWorkoutReportHasNoVolumeRecord() {
        val report = SessionRecords.report(listOf(set(1, 20_000, 8), set(2, 40_000, 8)), emptyMap(), Locale.US)
        assertEquals(listOf(Triple(RecordKind.WEIGHT, "40 kg", "20 kg")), report.map { Triple(it.kind, it.value, it.previous) })
    }
}
