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

/** One record toast: every new record one exercise set at the same moment, listed together. */
data class RecordToast(val exerciseName: String, val hits: List<RecordHit>) {
    /** "New PR", or "New PRs" when there are several. */
    val headline: String get() = if (hits.size == 1) "New PR" else "New PRs"

    companion object {
        /**
         * One toast per exercise, in the order the exercises first appear; inside a toast the
         * records go weight, reps, volume. A checked set gives one toast (weight and reps of that
         * exercise together); finishing a workout can give one per exercise with a volume record.
         */
        fun from(hits: List<RecordHit>): List<RecordToast> =
            hits.groupBy { it.exerciseName }.map { (name, own) -> RecordToast(name, own.sortedBy { it.kind.ordinal }) }
    }
}

/** "Best weight". */
val RecordHit.title: String get() = kind.label.replaceFirstChar { it.uppercase() }

/** "62.5 kg", "12 reps", "1,850 kg". */
val RecordHit.shownValue: String get() = if (kind == RecordKind.REPS) "$value reps" else value
