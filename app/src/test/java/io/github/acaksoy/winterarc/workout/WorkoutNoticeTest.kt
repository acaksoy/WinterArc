package io.github.acaksoy.winterarc.workout

import io.github.acaksoy.winterarc.ui.SampleData
import io.github.acaksoy.winterarc.ui.SampleSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class WorkoutNoticeTest {
    private val resting = SampleSession.active(resting = true)
    private fun notice(f: io.github.acaksoy.winterarc.data.db.SessionFull) = WorkoutNotice.of(f, Locale.US)

    @Test fun whileRestingItShowsTheCountdownAndTheNextSetOfThatExercise() {
        val n = notice(resting)
        assertEquals(SampleData.NOW + 83_000, n.restEndsAt)
        assertEquals("Bench Press", n.restingExercise)
        assertEquals("Next: set 4 · 62.5 kg × 6", n.next)
    }

    @Test fun afterTheLastSetItPointsToTheNextExercise() {
        val benchDone = resting.copy(
            exercises = resting.exercises.map { e -> if (e.item.id == 10L) e.copy(sets = e.sets.map { it.copy(done = true) }) else e },
        )
        assertEquals("Next: Shoulder Press, set 1 · 30 kg × 10", notice(benchDone).next)
    }

    @Test fun nothingNextWhenEverySetIsDone() {
        val done = resting.copy(exercises = resting.exercises.map { e -> e.copy(sets = e.sets.map { it.copy(done = true) }) })
        assertNull(notice(done).next)
    }
}
