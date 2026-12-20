package io.github.acaksoy.winterarc.domain

import io.github.acaksoy.winterarc.data.db.ExerciseSessionStat

enum class Metric(val title: String) { WEIGHT("Best weight"), REPS("Best reps"), VOLUME("Volume") }

enum class Range(val label: String, val days: Int?, val startLabel: String) {
    WEEK("Week", 7, "7 days ago"),
    MONTH("Month", 30, "4 weeks ago"),
    YEAR("Year", 365, "12 months ago"),
    ALL("All", null, "First workout"),
}

data class ChartPoint(val time: Long, val value: Float)

object ProgressMath {
    private const val DAY = 86_400_000L

    fun value(stat: ExerciseSessionStat, metric: Metric): Float = when (metric) {
        Metric.WEIGHT -> stat.bestWeightG / 1000f
        Metric.REPS -> stat.bestReps.toFloat()
        Metric.VOLUME -> stat.volumeGReps / 1000f // kg
    }

    /** Points inside the range and the x-axis window [start, end]. */
    fun window(stats: List<ExerciseSessionStat>, metric: Metric, range: Range, now: Long): Triple<List<ChartPoint>, Long, Long> {
        val start = range.days?.let { now - it * DAY } ?: (stats.firstOrNull()?.time ?: now)
        val points = stats.filter { it.time in start..now }.map { ChartPoint(it.time, value(it, metric)) }
        return Triple(points, start, now)
    }

    /** "+5 kg", "-2 reps", "+120 kg" between the first and last point, or null with < 2 points. */
    fun delta(points: List<ChartPoint>, metric: Metric): String? {
        if (points.size < 2) return null
        val d = points.last().value - points.first().value
        val sign = if (d >= 0) "+" else "−"
        val abs = kotlin.math.abs(d)
        return when (metric) {
            Metric.WEIGHT -> "$sign${Kg.format((abs * 1000).toInt())} kg"
            Metric.REPS -> "$sign${abs.toInt()} reps"
            Metric.VOLUME -> "$sign${Kg.volume((abs * 1000).toLong()).removeSuffix(" kg")} kg"
        }
    }
}
