package io.github.acaksoy.winterarc.domain

import java.util.Locale

enum class RecordKind(val label: String) { WEIGHT("best weight"), REPS("best reps"), VOLUME("volume") }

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
