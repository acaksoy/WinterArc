package io.github.acaksoy.winterarc.domain

/** A plan reduced to what matters for comparing it with a finished workout. */
data class PlanShape(val exercises: List<ExerciseShape>)

data class ExerciseShape(val exerciseId: Long, val name: String, val restSec: Int, val sets: List<SetShape>)

data class SetShape(val weightG: Int, val reps: Int) {
    fun text() = "${Kg.withUnit(weightG)} × $reps"
}

object PlanDiff {
    /** Human-readable changes that applying [new] would make to [old]. Empty when they match. */
    fun changes(old: PlanShape, new: PlanShape): List<String> {
        val out = mutableListOf<String>()
        val unmatchedOld = old.exercises.toMutableList()
        for (n in new.exercises) {
            val o = unmatchedOld.firstOrNull { it.exerciseId == n.exerciseId }
            if (o == null) {
                out += "Added ${n.name} (${n.sets.size} ${plural(n.sets.size, "set")})"
                continue
            }
            unmatchedOld.remove(o)
            val count = maxOf(o.sets.size, n.sets.size)
            for (i in 0 until count) {
                val a = o.sets.getOrNull(i)
                val b = n.sets.getOrNull(i)
                when {
                    a == null && b != null -> out += "${n.name}: added set ${i + 1} (${b.text()})"
                    a != null && b == null -> out += "${n.name}: removed set ${i + 1}"
                    a != null && b != null && a != b -> out += "${n.name} set ${i + 1}: ${a.text()} → ${b.text()}"
                }
            }
            if (o.restSec != n.restSec) {
                out += "${n.name}: rest ${Durations.clock(o.restSec.toLong())} → ${Durations.clock(n.restSec.toLong())}"
            }
        }
        unmatchedOld.forEach { out += "Removed ${it.name}" }
        if (out.isEmpty() && old.exercises.map { it.exerciseId } != new.exercises.map { it.exerciseId }) {
            out += "New exercise order"
        }
        return out
    }

    private fun plural(n: Int, word: String) = if (n == 1) word else "${word}s"
}

object PlanEstimate {
    private const val SECONDS_PER_SET = 45

    /** Rough length in minutes, rounded to 5: work time per set plus rests between sets. */
    fun minutes(plan: PlanShape): Int {
        var total = 0
        plan.exercises.forEach { ex ->
            total += ex.sets.size * SECONDS_PER_SET + (ex.sets.size - 1).coerceAtLeast(0) * ex.restSec
        }
        // A short changeover between exercises.
        total += (plan.exercises.size - 1).coerceAtLeast(0) * 60
        val minutes = total / 60.0
        return if (minutes <= 0) 0 else ((minutes / 5).let { kotlin.math.ceil(it) } * 5).toInt()
    }
}
