package io.github.acaksoy.winterarc.workout

import io.github.acaksoy.winterarc.data.db.SessionFull
import io.github.acaksoy.winterarc.domain.Kg
import java.util.Locale

/** What the workout notification says; rebuilt whenever one of these changes. */
data class WorkoutNotice(
    val planName: String,
    val startedAt: Long,
    val restEndsAt: Long?,
    val restingExercise: String?,
    val next: String?,
) {
    companion object {
        fun of(full: SessionFull, locale: Locale = Locale.getDefault()): WorkoutNotice {
            val exercises = full.ordered
            val resting = exercises.firstOrNull { ex -> ex.sets.any { it.id == full.session.restSetId } }
            return WorkoutNotice(
                planName = full.session.planName,
                startedAt = full.session.startedAt,
                restEndsAt = full.session.restEndsAt,
                restingExercise = resting?.exercise?.name,
                next = nextSet(full, resting?.item?.id, locale),
            )
        }

        /** The next open set: in the exercise being rested first, otherwise the first one in the workout. */
        private fun nextSet(full: SessionFull, restingId: Long?, locale: Locale): String? {
            val exercises = full.ordered
            val ex = exercises.firstOrNull { it.item.id == restingId && it.sets.any { s -> !s.done } }
                ?: exercises.firstOrNull { it.sets.any { s -> !s.done } }
                ?: return null
            val index = ex.sets.indexOfFirst { !it.done }
            val set = ex.sets[index]
            val what = "set ${index + 1} · ${Kg.withUnit(set.weightG, locale)} × ${set.reps}"
            return if (ex.item.id == restingId) "Next: $what" else "Next: ${ex.exercise.name}, $what"
        }
    }
}
