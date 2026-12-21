package io.github.acaksoy.winterarc.domain

import java.util.Locale

enum class RecordKind(val label: String) { WEIGHT("best weight"), REPS("best reps"), VOLUME("best volume") }

data class RecordHit(val exerciseName: String, val kind: RecordKind, val value: String) {
    val message: String get() = "New record! $exerciseName ${kind.label}: $value"
}

/**
 * Record rules (per exercise, across all plans):
 *  - no celebration until the exercise has history in an earlier finished session;
 *  - weight/reps compare a checked set against every earlier done set, including this workout's;
 *  - volume compares this session's total against the best earlier finished session.
 */
object Records {
    fun forCheckedSet(
        exerciseName: String,
        hasHistory: Boolean,
        priorBestWeightG: Int?,
        priorBestReps: Int?,
        weightG: Int,
        reps: Int,
        locale: Locale = Locale.getDefault(),
    ): List<RecordHit> {
        if (!hasHistory) return emptyList()
        val hits = mutableListOf<RecordHit>()
        if (priorBestWeightG != null && weightG > priorBestWeightG) {
            hits += RecordHit(exerciseName, RecordKind.WEIGHT, Kg.withUnit(weightG, locale))
        }
        if (priorBestReps != null && reps > priorBestReps) {
            hits += RecordHit(exerciseName, RecordKind.REPS, reps.toString())
        }
        return hits
    }

    fun forSessionVolume(
        exerciseName: String,
        priorBestVolume: Long?,
        volumeGReps: Long,
        locale: Locale = Locale.getDefault(),
    ): RecordHit? =
        if (priorBestVolume != null && volumeGReps > priorBestVolume) {
            RecordHit(exerciseName, RecordKind.VOLUME, Kg.volume(volumeGReps, locale))
        } else {
            null
        }
}

/** What the record toast shows: one record, plus how many other exercises also beat theirs. */
data class RecordToast(val hit: RecordHit, val otherExercises: Int) {
    /** "New best weight": the toast's top line, never cut off. */
    val headline: String get() = "New ${hit.kind.label}"

    /** "Bench Press", or "Bench Press +2 more" when other exercises also set a record. */
    val label: String
        get() = if (otherExercises > 0) "${hit.exerciseName} +$otherExercises more" else hit.exerciseName

    /** "62.5 kg", "12 reps", "1,850 kg". */
    val value: String get() = if (hit.kind == RecordKind.REPS) "${hit.value} reps" else hit.value

    companion object {
        /**
         * Picks one record to show. Weight beats reps beats volume, so a set that sets both a
         * weight and a reps record shows only the weight. Several volume records at the end of a
         * workout show the first and count the rest.
         */
        fun from(hits: List<RecordHit>): RecordToast? {
            val top = hits.minByOrNull { it.kind.ordinal } ?: return null
            val others = hits.map { it.exerciseName }.distinct().count { it != top.exerciseName }
            return RecordToast(top, others)
        }
    }
}
