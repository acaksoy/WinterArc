package io.github.acaksoy.winterarc.domain

import java.util.Locale
import kotlin.math.roundToInt

/** The axes of the radar chart, in the order they go round it. */
enum class MuscleGroup(val label: String) {
    CHEST("Chest"),
    BACK("Back"),
    SHOULDERS("Shoulders"),
    ARMS("Arms"),
    CORE("Core"),
    QUADS("Quads"),
    HAMSTRINGS("Hamstrings"),
    GLUTES("Glutes"),
    CALVES("Calves"),
}

/** What an exercise is tagged with. Arms stay split so biceps can be compared with triceps. */
enum class Muscle(val label: String, val group: MuscleGroup) {
    CHEST("Chest", MuscleGroup.CHEST),
    BACK("Back", MuscleGroup.BACK),
    SHOULDERS("Shoulders", MuscleGroup.SHOULDERS),
    BICEPS("Biceps", MuscleGroup.ARMS),
    TRICEPS("Triceps", MuscleGroup.ARMS),
    FOREARMS("Forearms", MuscleGroup.ARMS),
    CORE("Core", MuscleGroup.CORE),
    QUADS("Quads", MuscleGroup.QUADS),
    HAMSTRINGS("Hamstrings", MuscleGroup.HAMSTRINGS),
    GLUTES("Glutes", MuscleGroup.GLUTES),
    CALVES("Calves", MuscleGroup.CALVES),
    ;

    companion object {
        fun parse(name: String): Muscle? = entries.firstOrNull { it.name == name }
    }
}

/** One muscle an exercise trains: [main] muscles count each set in full, the others half. */
data class MuscleHit(val muscle: Muscle, val main: Boolean)

/** One exercise of a plan as the balance sees it: how many sets, and what they train. */
data class MuscleWork(val sets: Int, val muscles: List<MuscleHit>)

/** [more] gets [ratio] times the sets of [less], for two muscles that should roughly match. */
data class Imbalance(val more: Muscle, val moreSets: Double, val less: Muscle, val lessSets: Double) {
    val ratio: Double get() = if (lessSets == 0.0) Double.POSITIVE_INFINITY else moreSets / lessSets
}

object MuscleBalance {
    const val ALSO_WORKS_SHARE = 0.5

    /** Pairs that pull against each other; a big gap between them is worth a note. */
    val PAIRS = listOf(
        Muscle.CHEST to Muscle.BACK,
        Muscle.QUADS to Muscle.HAMSTRINGS,
        Muscle.BICEPS to Muscle.TRICEPS,
    )

    /** One side gets at least this many times the other... */
    const val FLAG_RATIO = 1.5

    /** ...and at least this many sets, so two stray sets don't raise a flag. */
    const val FLAG_MIN_SETS = 3.0

    /** Weighted sets per muscle: main muscles count every set, the others half of it. */
    fun sets(work: List<MuscleWork>): Map<Muscle, Double> {
        val out = mutableMapOf<Muscle, Double>()
        work.forEach { w ->
            w.muscles.forEach { hit ->
                val add = w.sets * if (hit.main) 1.0 else ALSO_WORKS_SHARE
                out[hit.muscle] = (out[hit.muscle] ?: 0.0) + add
            }
        }
        return out
    }

    /** The radar's nine axes, every one present (0 when untrained), in chart order. */
    fun groups(sets: Map<Muscle, Double>): Map<MuscleGroup, Double> =
        MuscleGroup.entries.associateWith { g -> sets.filterKeys { it.group == g }.values.sum() }

    /** Pairs whose sets are far apart, biggest gap first. */
    fun imbalances(sets: Map<Muscle, Double>): List<Imbalance> = PAIRS.mapNotNull { (a, b) ->
        val sa = sets[a] ?: 0.0
        val sb = sets[b] ?: 0.0
        val (more, moreSets, less, lessSets) = if (sa >= sb) Quad(a, sa, b, sb) else Quad(b, sb, a, sa)
        if (moreSets >= FLAG_MIN_SETS && moreSets >= lessSets * FLAG_RATIO) Imbalance(more, moreSets, less, lessSets) else null
    }.sortedByDescending { it.ratio }

    private data class Quad(val more: Muscle, val moreSets: Double, val less: Muscle, val lessSets: Double)

    /** "6", "7.5": whole numbers without a decimal, halves with one. */
    fun format(sets: Double, locale: Locale = Locale.getDefault()): String {
        val tenths = (sets * 10).roundToInt()
        return if (tenths % 10 == 0) (tenths / 10).toString() else String.format(locale, "%.1f", tenths / 10.0)
    }

    /** "Back gets 2× the sets of chest", or "Chest gets no sets, back gets 6". */
    fun describe(i: Imbalance, locale: Locale = Locale.getDefault()): String =
        if (i.lessSets == 0.0) {
            "${i.less.label} gets no sets, ${i.more.label.lowercase(locale)} gets ${format(i.moreSets, locale)}"
        } else {
            "${i.more.label} gets ${format(i.ratio, locale)}× the sets of ${i.less.label.lowercase(locale)}"
        }
}
