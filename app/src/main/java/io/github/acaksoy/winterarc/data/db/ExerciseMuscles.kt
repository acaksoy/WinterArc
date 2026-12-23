package io.github.acaksoy.winterarc.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.acaksoy.winterarc.domain.Muscle
import io.github.acaksoy.winterarc.domain.Muscle.BACK
import io.github.acaksoy.winterarc.domain.Muscle.BICEPS
import io.github.acaksoy.winterarc.domain.Muscle.CALVES
import io.github.acaksoy.winterarc.domain.Muscle.CHEST
import io.github.acaksoy.winterarc.domain.Muscle.CORE
import io.github.acaksoy.winterarc.domain.Muscle.FOREARMS
import io.github.acaksoy.winterarc.domain.Muscle.GLUTES
import io.github.acaksoy.winterarc.domain.Muscle.HAMSTRINGS
import io.github.acaksoy.winterarc.domain.Muscle.QUADS
import io.github.acaksoy.winterarc.domain.Muscle.SHOULDERS
import io.github.acaksoy.winterarc.domain.Muscle.TRICEPS
import io.github.acaksoy.winterarc.domain.MuscleHit

/** Main muscles count every set, [also] muscles half. */
private class Works(val main: List<Muscle>, val also: List<Muscle> = emptyList())

private fun main(vararg m: Muscle) = Works(m.toList())
private infix fun Works.also(m: List<Muscle>) = Works(main, m)

/**
 * Which muscles each base exercise trains; every equipment variant shares it.
 * Written out for review in docs/muscle-map.md, keep the two in step.
 */
private val BASE_MUSCLES: Map<String, Works> = mapOf(
    // Chest
    "Bench Press" to (main(CHEST) also listOf(TRICEPS, SHOULDERS)),
    "Incline Bench Press" to (main(CHEST) also listOf(SHOULDERS, TRICEPS)),
    "Decline Bench Press" to (main(CHEST) also listOf(TRICEPS)),
    "Close-Grip Bench Press" to (main(TRICEPS) also listOf(CHEST, SHOULDERS)),
    "Floor Press" to (main(CHEST) also listOf(TRICEPS)),
    "Chest Press" to (main(CHEST) also listOf(TRICEPS, SHOULDERS)),
    "Incline Chest Press" to (main(CHEST) also listOf(SHOULDERS, TRICEPS)),
    "Chest Fly" to (main(CHEST) also listOf(SHOULDERS)),
    "Incline Chest Fly" to (main(CHEST) also listOf(SHOULDERS)),
    "Low-to-High Fly" to (main(CHEST) also listOf(SHOULDERS)),
    "Push-up" to (main(CHEST) also listOf(TRICEPS, SHOULDERS, CORE)),
    "Dips" to (main(CHEST) also listOf(TRICEPS, SHOULDERS)),
    "Pullover" to (main(CHEST) also listOf(BACK, TRICEPS)),
    "Decline Chest Press" to (main(CHEST) also listOf(TRICEPS)),
    "High-to-Low Fly" to (main(CHEST) also listOf(SHOULDERS)),
    "Incline Push-up" to (main(CHEST) also listOf(TRICEPS, SHOULDERS)),
    "Decline Push-up" to (main(CHEST) also listOf(SHOULDERS, TRICEPS)),
    "Diamond Push-up" to (main(TRICEPS) also listOf(CHEST, SHOULDERS)),
    // Shoulders
    "Overhead Press" to (main(SHOULDERS) also listOf(TRICEPS, CORE)),
    "Shoulder Press" to (main(SHOULDERS) also listOf(TRICEPS)),
    "Arnold Press" to (main(SHOULDERS) also listOf(TRICEPS)),
    "Landmine Press" to (main(SHOULDERS) also listOf(CHEST, TRICEPS, CORE)),
    "Lateral Raise" to main(SHOULDERS),
    "Front Raise" to main(SHOULDERS),
    "Reverse Fly" to main(BACK, SHOULDERS),
    "Face Pull" to (main(SHOULDERS) also listOf(BACK)),
    "Upright Row" to (main(SHOULDERS) also listOf(BACK, BICEPS)),
    "Shrug" to (main(BACK) also listOf(FOREARMS)),
    "Push Press" to (main(SHOULDERS) also listOf(TRICEPS, QUADS)),
    "Y-Raise" to (main(SHOULDERS) also listOf(BACK)),
    "External Rotation" to main(SHOULDERS),
    // Back
    "Deadlift" to (main(BACK, GLUTES, HAMSTRINGS) also listOf(QUADS, FOREARMS, CORE)),
    "Rack Pull" to (main(BACK) also listOf(GLUTES, HAMSTRINGS, FOREARMS)),
    "Pull-up" to (main(BACK) also listOf(BICEPS, FOREARMS)),
    "Chin-up" to (main(BACK) also listOf(BICEPS)),
    "Lat Pulldown" to (main(BACK) also listOf(BICEPS)),
    "Close-Grip Lat Pulldown" to (main(BACK) also listOf(BICEPS)),
    "Single-Arm Lat Pulldown" to (main(BACK) also listOf(BICEPS)),
    "Straight-Arm Pulldown" to main(BACK),
    "Bent-over Row" to (main(BACK) also listOf(BICEPS, SHOULDERS)),
    "Pendlay Row" to (main(BACK) also listOf(BICEPS, SHOULDERS)),
    "One-Arm Row" to (main(BACK) also listOf(BICEPS)),
    "T-Bar Row" to (main(BACK) also listOf(BICEPS, SHOULDERS)),
    "Seated Row" to (main(BACK) also listOf(BICEPS)),
    "Chest-Supported Row" to (main(BACK) also listOf(BICEPS, SHOULDERS)),
    "Inverted Row" to (main(BACK) also listOf(BICEPS, CORE)),
    "Back Extension" to (main(BACK) also listOf(GLUTES, HAMSTRINGS)),
    "Good Morning" to (main(HAMSTRINGS) also listOf(BACK, GLUTES)),
    "High Row" to (main(BACK) also listOf(BICEPS, SHOULDERS)),
    "Low Row" to (main(BACK) also listOf(BICEPS)),
    "Seal Row" to (main(BACK) also listOf(BICEPS, SHOULDERS)),
    "Meadows Row" to (main(BACK) also listOf(BICEPS)),
    "Neutral-Grip Pull-up" to (main(BACK) also listOf(BICEPS)),
    "Lat Pullover" to main(BACK),
    "Superman" to (main(BACK) also listOf(GLUTES)),
    // Biceps
    "Biceps Curl" to (main(BICEPS) also listOf(FOREARMS)),
    "Hammer Curl" to (main(BICEPS) also listOf(FOREARMS)),
    "Preacher Curl" to main(BICEPS),
    "Incline Curl" to main(BICEPS),
    "Concentration Curl" to main(BICEPS),
    "Behind-the-Body Curl" to main(BICEPS),
    "Reverse Curl" to (main(FOREARMS) also listOf(BICEPS)),
    "Spider Curl" to main(BICEPS),
    "Zottman Curl" to (main(BICEPS) also listOf(FOREARMS)),
    "Overhead Curl" to main(BICEPS),
    // Triceps
    "Triceps Pushdown" to main(TRICEPS),
    "Rope Pushdown" to main(TRICEPS),
    "Overhead Triceps Extension" to main(TRICEPS),
    "Skull Crusher" to main(TRICEPS),
    "Triceps Kickback" to main(TRICEPS),
    "Triceps Extension" to main(TRICEPS),
    "Triceps Dip" to (main(TRICEPS) also listOf(CHEST, SHOULDERS)),
    "Single-Arm Pushdown" to main(TRICEPS),
    "Bench Dip" to (main(TRICEPS) also listOf(CHEST, SHOULDERS)),
    "JM Press" to (main(TRICEPS) also listOf(CHEST)),
    // Forearms and grip
    "Wrist Curl" to main(FOREARMS),
    "Reverse Wrist Curl" to main(FOREARMS),
    "Farmer's Carry" to (main(FOREARMS) also listOf(BACK, CORE)),
    // Quads
    "Back Squat" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS, CORE)),
    "Front Squat" to (main(QUADS) also listOf(GLUTES, CORE)),
    "Squat" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS)),
    "Hack Squat" to (main(QUADS) also listOf(GLUTES)),
    "Pendulum Squat" to (main(QUADS) also listOf(GLUTES)),
    "Belt Squat" to (main(QUADS) also listOf(GLUTES)),
    "Goblet Squat" to (main(QUADS) also listOf(GLUTES, CORE)),
    "Leg Press" to (main(QUADS) also listOf(GLUTES, HAMSTRINGS)),
    "Single-Leg Leg Press" to (main(QUADS) also listOf(GLUTES)),
    "Bulgarian Split Squat" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS)),
    "Lunge" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS)),
    "Walking Lunge" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS)),
    "Step-up" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS)),
    "Leg Extension" to main(QUADS),
    "Bodyweight Squat" to main(QUADS, GLUTES),
    "Box Squat" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS, CORE)),
    "Split Squat" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS)),
    "Reverse Lunge" to (main(QUADS, GLUTES) also listOf(HAMSTRINGS)),
    "Lateral Lunge" to main(QUADS, GLUTES),
    "Sissy Squat" to main(QUADS),
    "Wall Sit" to main(QUADS),
    // Hamstrings
    "Romanian Deadlift" to (main(HAMSTRINGS, GLUTES) also listOf(BACK)),
    "Stiff-Leg Deadlift" to (main(HAMSTRINGS) also listOf(GLUTES, BACK)),
    "Lying Leg Curl" to main(HAMSTRINGS),
    "Seated Leg Curl" to main(HAMSTRINGS),
    "Standing Leg Curl" to main(HAMSTRINGS),
    "Nordic Curl" to main(HAMSTRINGS),
    "Single-Leg Romanian Deadlift" to (main(HAMSTRINGS, GLUTES) also listOf(BACK)),
    "Glute-Ham Raise" to (main(HAMSTRINGS) also listOf(GLUTES)),
    // Glutes and hips
    "Hip Thrust" to (main(GLUTES) also listOf(HAMSTRINGS)),
    "Glute Bridge" to (main(GLUTES) also listOf(HAMSTRINGS)),
    "Glute Kickback" to (main(GLUTES) also listOf(HAMSTRINGS)),
    "Sumo Deadlift" to (main(GLUTES, BACK) also listOf(QUADS, HAMSTRINGS, FOREARMS)),
    "Kettlebell Swing" to (main(GLUTES, HAMSTRINGS) also listOf(BACK, CORE)),
    "Hip Abduction" to main(GLUTES),
    "Hip Adduction" to main(QUADS), // inner thigh, counted with the legs
    "Pull-Through" to (main(GLUTES) also listOf(HAMSTRINGS)),
    "Single-Leg Hip Thrust" to (main(GLUTES) also listOf(HAMSTRINGS)),
    "Reverse Hyperextension" to (main(GLUTES) also listOf(HAMSTRINGS, BACK)),
    // Calves
    "Standing Calf Raise" to main(CALVES),
    "Seated Calf Raise" to main(CALVES),
    "Calf Press" to main(CALVES),
    "Single-Leg Calf Raise" to main(CALVES),
    "Donkey Calf Raise" to main(CALVES),
    "Tibialis Raise" to main(CALVES),
    // Core
    "Plank" to main(CORE),
    "Side Plank" to main(CORE),
    "Crunch" to main(CORE),
    "Kneeling Crunch" to main(CORE),
    "Hanging Leg Raise" to main(CORE),
    "Hanging Knee Raise" to main(CORE),
    "Captain's Chair Leg Raise" to main(CORE),
    "Ab Wheel Rollout" to main(CORE),
    "Decline Sit-up" to main(CORE),
    "Russian Twist" to main(CORE),
    "Woodchopper" to (main(CORE) also listOf(SHOULDERS)),
    "Pallof Press" to main(CORE),
    "Dead Bug" to main(CORE),
    "Sit-up" to main(CORE),
    "Lying Leg Raise" to main(CORE),
    "Reverse Crunch" to main(CORE),
    "Bicycle Crunch" to main(CORE),
    "Mountain Climber" to (main(CORE) also listOf(QUADS)),
    "Toes-to-Bar" to main(CORE),
    "V-up" to main(CORE),
    "Side Bend" to main(CORE),
    "Bird Dog" to (main(CORE) also listOf(BACK, GLUTES)),
)

/** Base names that have muscles, for the test that keeps them in step with the catalog. */
val MUSCLE_MAPPED_BASES: Set<String> get() = BASE_MUSCLES.keys

/** The muscles of a library exercise, by its full name ("Bench Press (Barbell)") or base name. */
fun catalogMuscles(name: String): List<MuscleHit> {
    val base = name.substringBefore(" (").trim()
    val works = BASE_MUSCLES[base] ?: return emptyList()
    return works.main.map { MuscleHit(it, true) } + works.also.map { MuscleHit(it, false) }
}

/** Tags library exercises with their muscles. Rows that exist already are left alone. */
fun seedMuscles(db: SupportSQLiteDatabase, names: List<String> = STARTER_EXERCISES) {
    names.forEach { name ->
        catalogMuscles(name).forEach { hit ->
            db.execSQL(
                "INSERT OR IGNORE INTO exercise_muscle (exerciseId, muscle, main) SELECT id, ?, ? FROM exercise WHERE name = ?",
                arrayOf<Any>(hit.muscle.name, if (hit.main) 1 else 0, name),
            )
        }
    }
}

/** 2 → 3: the muscle table, filled in for the library. Exercises you made start without muscles. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `exercise_muscle` (`exerciseId` INTEGER NOT NULL, `muscle` TEXT NOT NULL, " +
                "`main` INTEGER NOT NULL, PRIMARY KEY(`exerciseId`, `muscle`), FOREIGN KEY(`exerciseId`) " +
                "REFERENCES `exercise`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
        )
        seedMuscles(db)
    }
}

private const val OLD_REVERSE_FLY = "Rear Delt Fly"

/**
 * 3 → 4: more exercises, and "Rear Delt Fly" becomes "Reverse Fly" with the upper back as a main
 * muscle. Renamed in place, so history and notes stay; skipped where you made that name yourself.
 */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        listOf("Dumbbell", "Cable", "Machine").forEach { equipment ->
            val old = variantName(OLD_REVERSE_FLY, equipment)
            listOf(Muscle.BACK, Muscle.SHOULDERS).forEach { m ->
                db.execSQL(
                    "INSERT OR REPLACE INTO exercise_muscle (exerciseId, muscle, main) SELECT id, ?, 1 FROM exercise WHERE name = ?",
                    arrayOf<Any>(m.name, old),
                )
            }
            db.execSQL("UPDATE OR IGNORE exercise SET name = ? WHERE name = ?", arrayOf<Any>(variantName("Reverse Fly", equipment), old))
        }
        // Only exercises added here get muscles: one you made under the same name keeps what you chose.
        val before = db.query("SELECT name FROM exercise").use { c -> buildSet { while (c.moveToNext()) add(c.getString(0).lowercase()) } }
        seedLibrary(db)
        seedMuscles(db, STARTER_EXERCISES.filter { it.lowercase() !in before })
    }
}
