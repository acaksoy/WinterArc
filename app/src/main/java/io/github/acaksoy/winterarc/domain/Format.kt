package io.github.acaksoy.winterarc.domain

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToLong

/** Weights are stored as whole grams; the UI always speaks kilograms. */
object Kg {
    const val MAX_G = 1_000_000 // 1000 kg: sanity ceiling for input

    fun format(weightG: Int, locale: Locale = Locale.getDefault()): String {
        val df = DecimalFormat("0.##", DecimalFormatSymbols.getInstance(locale))
        return df.format(BigDecimal(weightG).divide(BigDecimal(1000)))
    }

    fun withUnit(weightG: Int, locale: Locale = Locale.getDefault()) = "${format(weightG, locale)} kg"

    /** Accepts "62.5", "62,5", " 60 ". Returns null for anything that is not a weight. */
    fun parse(text: String): Int? {
        val clean = text.trim().replace(',', '.')
        if (clean.isEmpty() || clean.count { it == '.' } > 1) return null
        val value = clean.toBigDecimalOrNull() ?: return null
        if (value.signum() < 0) return null
        val grams = value.multiply(BigDecimal(1000)).setScale(0, RoundingMode.HALF_UP)
        return grams.toInt().takeIf { grams <= BigDecimal(MAX_G) }
    }

    /** Volume in gram-reps shown as whole kilograms with grouping: "1,520 kg". */
    fun volume(gramReps: Long, locale: Locale = Locale.getDefault()): String {
        val df = DecimalFormat("#,##0", DecimalFormatSymbols.getInstance(locale))
        return "${df.format((gramReps / 1000.0).roundToLong())} kg"
    }
}

object Reps {
    const val MAX = 999
    fun parse(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it in 0..MAX }
}

object Durations {
    /** 125 -> "2:05"; 3725 -> "1:02:05". */
    fun clock(totalSeconds: Long): String {
        val s = totalSeconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%d:%02d".format(m, sec)
    }

    fun clockMs(ms: Long) = clock(TimeUnit.MILLISECONDS.toSeconds(ms))

    /** "48 min", "1 h 12 min". */
    fun human(ms: Long): String {
        val minutes = (ms / 60_000).coerceAtLeast(0)
        return if (minutes < 60) "$minutes min" else "${minutes / 60} h ${minutes % 60} min"
    }

    /** "today", "yesterday", "3 days ago", "2 weeks ago". Based on calendar days. */
    fun ago(then: Long, now: Long = System.currentTimeMillis()): String {
        val days = daysBetween(then, now)
        return when {
            days <= 0 -> "today"
            days == 1L -> "yesterday"
            days < 14 -> "$days days ago"
            days < 60 -> "${days / 7} weeks ago"
            else -> "${days / 30} months ago"
        }
    }

    private fun daysBetween(a: Long, b: Long): Long {
        val tz = java.util.TimeZone.getDefault()
        val da = (a + tz.getOffset(a)) / 86_400_000
        val db = (b + tz.getOffset(b)) / 86_400_000
        return db - da
    }
}

object RestSteps {
    val ALL: List<Int> = (30..300 step 30).toList()
    const val DEFAULT = 90

    /** Tap-to-cycle: 0:30 → 1:00 → … → 5:00 → 0:30. */
    fun next(current: Int): Int = ALL.firstOrNull { it > current } ?: ALL.first()
    fun previous(current: Int): Int = ALL.lastOrNull { it < current } ?: ALL.last()
}
