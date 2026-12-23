package io.github.acaksoy.winterarc.domain

/** A plan reduced to what matters for comparing it with a finished workout. */
data class PlanShape(val exercises: List<ExerciseShape>)

data class ExerciseShape(val exerciseId: Long, val name: String, val restSec: Int, val sets: List<SetShape>)

data class SetShape(val weightG: Int, val reps: Int) {
    fun text() = "${Kg.withUnit(weightG)} × $reps"
}

/** One line of a change: "Set 2 · 20 → 40 kg". [old] is null for something new, [new] is null for something removed. */
data class ChangeLine(val label: String, val old: String?, val new: String?)

enum class ChangeKind { CHANGED, ADDED, REMOVED, ORDER }

/** Everything that changed about one exercise of the plan. */
data class ExerciseChange(val name: String, val kind: ChangeKind, val lines: List<ChangeLine>) {
    /** An added or removed exercise is one change, however many sets it has. */
    val count: Int get() = if (kind == ChangeKind.CHANGED) lines.size else 1
}

object PlanDiff {
    /** What applying [new] would change in [old], grouped by exercise in workout order. Empty when they match. */
    fun changes(old: PlanShape, new: PlanShape): List<ExerciseChange> {
        val out = mutableListOf<ExerciseChange>()
        val unmatchedOld = old.exercises.toMutableList()
        val kept = mutableListOf<ExerciseShape>()
        for (n in new.exercises) {
            val o = unmatchedOld.firstOrNull { it.exerciseId == n.exerciseId }
            if (o == null) {
                out += ExerciseChange(n.name, ChangeKind.ADDED, addedLines(n))
                continue
            }
            unmatchedOld.remove(o)
            kept += o
            val lines = setLines(o, n)
            if (lines.isNotEmpty()) out += ExerciseChange(n.name, ChangeKind.CHANGED, lines)
        }
        unmatchedOld.forEach { out += ExerciseChange(it.name, ChangeKind.REMOVED, emptyList()) }
        val keptBefore = old.exercises.filter { o -> kept.any { it === o } }
        if (keptBefore.map { it.exerciseId } != kept.map { it.exerciseId }) {
            out += ExerciseChange(
                "Exercise order", ChangeKind.ORDER,
                new.exercises.mapIndexed { i, e -> ChangeLine("${i + 1}", null, e.name) },
            )
        }
        return out
    }

    private fun setLines(o: ExerciseShape, n: ExerciseShape): List<ChangeLine> = buildList {
        for (i in 0 until maxOf(o.sets.size, n.sets.size)) {
            val a = o.sets.getOrNull(i)
            val b = n.sets.getOrNull(i)
            val label = "Set ${i + 1}"
            when {
                a == null -> add(ChangeLine(label, null, b?.text()))
                b == null -> add(ChangeLine(label, a.text(), null))
                a == b -> Unit
                a.reps == b.reps -> add(ChangeLine(label, Kg.format(a.weightG), Kg.withUnit(b.weightG)))
                a.weightG == b.weightG -> add(ChangeLine(label, "${a.reps}", "${b.reps} reps"))
                else -> add(ChangeLine(label, a.text(), b.text()))
            }
        }
        if (o.restSec != n.restSec) {
            add(ChangeLine("Rest", Durations.clock(o.restSec.toLong()), Durations.clock(n.restSec.toLong())))
        }
    }

    /** "3 sets · 8 kg × 12" when they are all the same, otherwise one line per set. */
    private fun addedLines(n: ExerciseShape): List<ChangeLine> =
        if (n.sets.distinct().size == 1) {
            listOf(ChangeLine("${n.sets.size} ${if (n.sets.size == 1) "set" else "sets"}", null, n.sets.first().text()))
        } else {
            n.sets.mapIndexed { i, s -> ChangeLine("Set ${i + 1}", null, s.text()) }
        }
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
