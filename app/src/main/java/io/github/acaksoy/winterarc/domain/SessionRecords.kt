package io.github.acaksoy.winterarc.domain

import java.util.Locale

/** A checked set, reduced to what the record rules need. */
data class LoggedSet(
    val setId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val weightG: Int,
    val reps: Int,
    val completedAt: Long,
)

/** An exercise's bests from the finished workouts before the one being looked at. */
data class PriorBest(val weightG: Int, val reps: Int, val volumeGReps: Long)

/** One record of a finished workout: the new best and what it was before. */
data class SessionRecord(
    val exerciseId: Long,
    val exerciseName: String,
    val kind: RecordKind,
    val value: String,
    val previous: String,
)

/**
 * Works out which sets of one workout were records, from the sets themselves. Nothing is stored,
 * so correcting or unchecking a set also corrects its record. Same rules as [Records]: the first
 * set ever of an exercise only sets the mark, every later set that beats it is a record.
 */
object SessionRecords {
    /** Set id → what it beat (weight, reps or both). Sets without a record are left out. */
    fun recordSets(sets: List<LoggedSet>, priors: Map<Long, PriorBest>): Map<Long, Set<RecordKind>> {
        val out = mutableMapOf<Long, Set<RecordKind>>()
        sets.groupBy { it.exerciseId }.forEach { (exerciseId, own) ->
            var bestWeight = priors[exerciseId]?.weightG
            var bestReps = priors[exerciseId]?.reps
            own.sortedBy { it.completedAt }.forEach { s ->
                val hits = buildSet {
                    if (bestWeight.let { it != null && s.weightG > it }) add(RecordKind.WEIGHT)
                    if (bestReps.let { it != null && s.reps > it }) add(RecordKind.REPS)
                }
                if (hits.isNotEmpty()) out[s.setId] = hits
                bestWeight = maxOf(bestWeight ?: s.weightG, s.weightG)
                bestReps = maxOf(bestReps ?: s.reps, s.reps)
            }
        }
        return out
    }

    /** The workout's records for the report: per exercise the final best, next to the mark it started from. */
    fun report(
        sets: List<LoggedSet>,
        priors: Map<Long, PriorBest>,
        locale: Locale = Locale.getDefault(),
    ): List<SessionRecord> = sets.groupBy { it.exerciseId }.flatMap { (exerciseId, own) ->
        val prior = priors[exerciseId]
        val first = own.minBy { it.completedAt }
        val name = first.exerciseName
        val startWeight = prior?.weightG ?: first.weightG
        val startReps = prior?.reps ?: first.reps
        val weight = own.maxOf { it.weightG }
        val reps = own.maxOf { it.reps }
        val volume = own.sumOf { it.weightG.toLong() * it.reps }
        buildList {
            if (weight > startWeight) {
                add(SessionRecord(exerciseId, name, RecordKind.WEIGHT, Kg.withUnit(weight, locale), Kg.withUnit(startWeight, locale)))
            }
            if (reps > startReps) add(SessionRecord(exerciseId, name, RecordKind.REPS, "$reps reps", "$startReps"))
            if (prior != null && volume > prior.volumeGReps) {
                add(SessionRecord(exerciseId, name, RecordKind.VOLUME, Kg.volume(volume, locale), Kg.volume(prior.volumeGReps, locale)))
            }
        }
    }
}
