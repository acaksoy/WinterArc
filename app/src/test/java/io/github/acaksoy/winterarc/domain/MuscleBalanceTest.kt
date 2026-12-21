package io.github.acaksoy.winterarc.domain

import io.github.acaksoy.winterarc.domain.Muscle.BACK
import io.github.acaksoy.winterarc.domain.Muscle.BICEPS
import io.github.acaksoy.winterarc.domain.Muscle.CHEST
import io.github.acaksoy.winterarc.domain.Muscle.QUADS
import io.github.acaksoy.winterarc.domain.Muscle.SHOULDERS
import io.github.acaksoy.winterarc.domain.Muscle.TRICEPS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class MuscleBalanceTest {
    private val bench = listOf(MuscleHit(CHEST, true), MuscleHit(TRICEPS, false), MuscleHit(SHOULDERS, false))
    private val row = listOf(MuscleHit(BACK, true), MuscleHit(BICEPS, false))

    @Test fun mainMusclesCountEverySetHelpersHalf() {
        val sets = MuscleBalance.sets(listOf(MuscleWork(3, bench)))
        assertEquals(3.0, sets[CHEST]!!, 0.0)
        assertEquals(1.5, sets[TRICEPS]!!, 0.0)
        assertEquals(1.5, sets[SHOULDERS]!!, 0.0)
    }

    @Test fun addingAnExerciseAddsItsSets() {
        val before = MuscleBalance.sets(listOf(MuscleWork(3, bench)))
        val after = MuscleBalance.sets(listOf(MuscleWork(3, bench), MuscleWork(2, listOf(MuscleHit(CHEST, true)))))
        assertEquals(before[CHEST]!! + 2, after[CHEST]!!, 0.0)
    }

    @Test fun groupsHaveEveryAxisAndArmsAddUp() {
        val groups = MuscleBalance.groups(mapOf(BICEPS to 3.0, TRICEPS to 1.5, CHEST to 2.0))
        assertEquals(MuscleGroup.entries, groups.keys.toList())
        assertEquals(4.5, groups[MuscleGroup.ARMS]!!, 0.0)
        assertEquals(0.0, groups[MuscleGroup.CALVES]!!, 0.0)
    }

    @Test fun flagsAPairWhenOneSideGetsFarMore() {
        val sets = MuscleBalance.sets(listOf(MuscleWork(3, bench), MuscleWork(6, row)))
        // Rows also count half a set for biceps, so biceps vs triceps (3 vs 1.5) is flagged too.
        val found = MuscleBalance.imbalances(sets).associateBy { it.less }
        assertEquals(setOf(CHEST, TRICEPS), found.keys)
        assertEquals(BACK, found.getValue(CHEST).more)
        assertEquals("Back gets 2× the sets of chest", MuscleBalance.describe(found.getValue(CHEST), Locale.US))
    }

    @Test fun closePairsAndTinyNumbersAreNotFlagged() {
        assertTrue(MuscleBalance.imbalances(mapOf(CHEST to 4.0, BACK to 3.0)).isEmpty()) // 1.33×
        assertTrue(MuscleBalance.imbalances(mapOf(CHEST to 2.0)).isEmpty()) // under 3 sets
    }

    @Test fun anUntrainedSideIsFlaggedAndSaidPlainly() {
        val found = MuscleBalance.imbalances(mapOf(QUADS to 6.0))
        assertEquals("Hamstrings gets no sets, quads gets 6", MuscleBalance.describe(found.single(), Locale.US))
    }

    @Test fun formatsHalvesAndWholes() {
        assertEquals("6", MuscleBalance.format(6.0, Locale.US))
        assertEquals("7.5", MuscleBalance.format(7.5, Locale.US))
        assertEquals("2.6", MuscleBalance.format(2.5999, Locale.US))
    }
}
