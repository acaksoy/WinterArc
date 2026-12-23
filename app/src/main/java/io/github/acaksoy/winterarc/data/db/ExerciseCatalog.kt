package io.github.acaksoy.winterarc.data.db

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * The built-in exercise library: each base exercise with its equipment variants. Every variant
 * is its own exercise with its own records, named "Bench Press (Barbell)"; bodyweight moves have
 * no suffix. Generated from docs/exercise-library.md, keep the two in step.
 */
private val CATALOG: List<Pair<String, List<String>>> = listOf(
    // Chest
    "Bench Press" to listOf("Barbell", "Dumbbell", "Smith machine"),
    "Incline Bench Press" to listOf("Barbell", "Dumbbell", "Smith machine"),
    "Decline Bench Press" to listOf("Barbell", "Dumbbell"),
    "Close-Grip Bench Press" to listOf("Barbell", "Smith machine"),
    "Floor Press" to listOf("Barbell", "Dumbbell"),
    "Chest Press" to listOf("Machine"),
    "Incline Chest Press" to listOf("Machine"),
    "Chest Fly" to listOf("Dumbbell", "Cable", "Machine"),
    "Incline Chest Fly" to listOf("Dumbbell", "Cable"),
    "Low-to-High Fly" to listOf("Cable"),
    "Push-up" to listOf("Bodyweight", "Weighted"),
    "Dips" to listOf("Bodyweight", "Weighted", "Assisted"),
    "Pullover" to listOf("Dumbbell"),
    "Decline Chest Press" to listOf("Machine"),
    "High-to-Low Fly" to listOf("Cable"),
    "Incline Push-up" to listOf("Bodyweight"),
    "Decline Push-up" to listOf("Bodyweight"),
    "Diamond Push-up" to listOf("Bodyweight"),
    // Shoulders
    "Overhead Press" to listOf("Barbell"),
    "Shoulder Press" to listOf("Dumbbell", "Machine", "Smith machine"),
    "Arnold Press" to listOf("Dumbbell"),
    "Landmine Press" to listOf("Barbell"),
    "Lateral Raise" to listOf("Dumbbell", "Cable", "Machine"),
    "Front Raise" to listOf("Dumbbell", "Cable", "Barbell"),
    "Reverse Fly" to listOf("Dumbbell", "Cable", "Machine"),
    "Face Pull" to listOf("Cable"),
    "Upright Row" to listOf("Barbell", "Dumbbell", "Cable"),
    "Shrug" to listOf("Barbell", "Dumbbell", "Machine", "Trap bar"),
    "Push Press" to listOf("Barbell"),
    "Y-Raise" to listOf("Dumbbell", "Cable"),
    "External Rotation" to listOf("Cable", "Dumbbell"),
    // Back
    "Deadlift" to listOf("Barbell", "Trap bar"),
    "Rack Pull" to listOf("Barbell"),
    "Pull-up" to listOf("Bodyweight", "Weighted", "Assisted"),
    "Chin-up" to listOf("Bodyweight", "Weighted", "Assisted"),
    "Lat Pulldown" to listOf("Cable", "Machine"),
    "Close-Grip Lat Pulldown" to listOf("Cable"),
    "Single-Arm Lat Pulldown" to listOf("Cable"),
    "Straight-Arm Pulldown" to listOf("Cable"),
    "Bent-over Row" to listOf("Barbell", "Dumbbell", "Smith machine"),
    "Pendlay Row" to listOf("Barbell"),
    "One-Arm Row" to listOf("Dumbbell", "Cable"),
    "T-Bar Row" to listOf("Barbell", "Machine"),
    "Seated Row" to listOf("Cable", "Machine"),
    "Chest-Supported Row" to listOf("Dumbbell", "Machine"),
    "Inverted Row" to listOf("Bodyweight"),
    "Back Extension" to listOf("Bodyweight", "Weighted", "Machine"),
    "Good Morning" to listOf("Barbell"),
    "High Row" to listOf("Machine", "Cable"),
    "Low Row" to listOf("Machine"),
    "Seal Row" to listOf("Barbell", "Dumbbell"),
    "Meadows Row" to listOf("Barbell"),
    "Neutral-Grip Pull-up" to listOf("Bodyweight", "Weighted"),
    "Lat Pullover" to listOf("Machine"),
    "Superman" to listOf("Bodyweight"),
    // Biceps
    "Biceps Curl" to listOf("Barbell", "EZ bar", "Dumbbell", "Cable", "Machine"),
    "Hammer Curl" to listOf("Dumbbell", "Cable"),
    "Preacher Curl" to listOf("EZ bar", "Dumbbell", "Machine"),
    "Incline Curl" to listOf("Dumbbell"),
    "Concentration Curl" to listOf("Dumbbell"),
    "Behind-the-Body Curl" to listOf("Cable"),
    "Reverse Curl" to listOf("Barbell", "EZ bar", "Cable"),
    "Spider Curl" to listOf("Dumbbell", "EZ bar"),
    "Zottman Curl" to listOf("Dumbbell"),
    "Overhead Curl" to listOf("Cable"),
    // Triceps
    "Triceps Pushdown" to listOf("Cable"),
    "Rope Pushdown" to listOf("Cable"),
    "Overhead Triceps Extension" to listOf("Dumbbell", "Cable", "EZ bar"),
    "Skull Crusher" to listOf("EZ bar", "Barbell", "Dumbbell"),
    "Triceps Kickback" to listOf("Dumbbell", "Cable"),
    "Triceps Extension" to listOf("Machine"),
    "Triceps Dip" to listOf("Machine"),
    "Single-Arm Pushdown" to listOf("Cable"),
    "Bench Dip" to listOf("Bodyweight"),
    "JM Press" to listOf("Barbell"),
    // Forearms and grip
    "Wrist Curl" to listOf("Barbell", "Dumbbell"),
    "Reverse Wrist Curl" to listOf("Dumbbell"),
    "Farmer's Carry" to listOf("Dumbbell", "Trap bar"),
    // Quads
    "Back Squat" to listOf("Barbell"),
    "Front Squat" to listOf("Barbell"),
    "Squat" to listOf("Smith machine"),
    "Hack Squat" to listOf("Machine"),
    "Pendulum Squat" to listOf("Machine"),
    "Belt Squat" to listOf("Machine"),
    "Goblet Squat" to listOf("Dumbbell", "Kettlebell"),
    "Leg Press" to listOf("Machine"),
    "Single-Leg Leg Press" to listOf("Machine"),
    "Bulgarian Split Squat" to listOf("Dumbbell", "Barbell", "Smith machine"),
    "Lunge" to listOf("Dumbbell", "Barbell"),
    "Walking Lunge" to listOf("Dumbbell"),
    "Step-up" to listOf("Dumbbell"),
    "Leg Extension" to listOf("Machine"),
    "Bodyweight Squat" to listOf("Bodyweight"),
    "Box Squat" to listOf("Barbell"),
    "Split Squat" to listOf("Dumbbell"),
    "Reverse Lunge" to listOf("Dumbbell", "Barbell"),
    "Lateral Lunge" to listOf("Dumbbell"),
    "Sissy Squat" to listOf("Bodyweight"),
    "Wall Sit" to listOf("Bodyweight"),
    // Hamstrings
    "Romanian Deadlift" to listOf("Barbell", "Dumbbell"),
    "Stiff-Leg Deadlift" to listOf("Barbell", "Dumbbell"),
    "Lying Leg Curl" to listOf("Machine"),
    "Seated Leg Curl" to listOf("Machine"),
    "Standing Leg Curl" to listOf("Machine"),
    "Nordic Curl" to listOf("Bodyweight"),
    "Single-Leg Romanian Deadlift" to listOf("Dumbbell"),
    "Glute-Ham Raise" to listOf("Bodyweight"),
    // Glutes and hips
    "Hip Thrust" to listOf("Barbell", "Machine", "Smith machine"),
    "Glute Bridge" to listOf("Barbell", "Bodyweight"),
    "Glute Kickback" to listOf("Cable", "Machine"),
    "Sumo Deadlift" to listOf("Barbell"),
    "Kettlebell Swing" to listOf("Kettlebell"),
    "Hip Abduction" to listOf("Machine", "Cable"),
    "Hip Adduction" to listOf("Machine"),
    "Pull-Through" to listOf("Cable"),
    "Single-Leg Hip Thrust" to listOf("Bodyweight"),
    "Reverse Hyperextension" to listOf("Machine"),
    // Calves
    "Standing Calf Raise" to listOf("Machine", "Smith machine", "Dumbbell"),
    "Seated Calf Raise" to listOf("Machine"),
    "Calf Press" to listOf("Machine"),
    "Single-Leg Calf Raise" to listOf("Dumbbell"),
    "Donkey Calf Raise" to listOf("Machine"),
    "Tibialis Raise" to listOf("Bodyweight"),
    // Core
    "Plank" to listOf("Bodyweight"),
    "Side Plank" to listOf("Bodyweight"),
    "Crunch" to listOf("Bodyweight", "Machine"),
    "Kneeling Crunch" to listOf("Cable"),
    "Hanging Leg Raise" to listOf("Bodyweight"),
    "Hanging Knee Raise" to listOf("Bodyweight"),
    "Captain's Chair Leg Raise" to listOf("Bodyweight"),
    "Ab Wheel Rollout" to listOf("Bodyweight"),
    "Decline Sit-up" to listOf("Bodyweight", "Weighted"),
    "Russian Twist" to listOf("Dumbbell"),
    "Woodchopper" to listOf("Cable"),
    "Pallof Press" to listOf("Cable"),
    "Dead Bug" to listOf("Bodyweight"),
    "Sit-up" to listOf("Bodyweight"),
    "Lying Leg Raise" to listOf("Bodyweight"),
    "Reverse Crunch" to listOf("Bodyweight"),
    "Bicycle Crunch" to listOf("Bodyweight"),
    "Mountain Climber" to listOf("Bodyweight"),
    "Toes-to-Bar" to listOf("Bodyweight"),
    "V-up" to listOf("Bodyweight"),
    "Side Bend" to listOf("Dumbbell"),
    "Bird Dog" to listOf("Bodyweight"),
)

private const val BODYWEIGHT = "Bodyweight"

fun variantName(base: String, equipment: String): String =
    if (equipment == BODYWEIGHT) base else "$base ($equipment)"

/** Every exercise the app starts with, in catalog order. */
val STARTER_EXERCISES: List<String> =
    CATALOG.flatMap { (base, equipment) -> equipment.map { variantName(base, it) } }

/**
 * Version 1 shipped 27 unqualified starter names. They are renamed to their variant so the new
 * library doesn't duplicate them; their history and notes stay because the row is kept.
 */
val RENAMED_STARTERS: Map<String, String> = mapOf(
    "Bench Press" to "Bench Press (Barbell)",
    "Incline Dumbbell Press" to "Incline Bench Press (Dumbbell)",
    "Chest Fly" to "Chest Fly (Dumbbell)",
    "Shoulder Press" to "Shoulder Press (Dumbbell)",
    "Lateral Raise" to "Lateral Raise (Dumbbell)",
    "Face Pull" to "Face Pull (Cable)",
    "Deadlift" to "Deadlift (Barbell)",
    "Romanian Deadlift" to "Romanian Deadlift (Barbell)",
    "Lat Pulldown" to "Lat Pulldown (Cable)",
    "Barbell Row" to "Bent-over Row (Barbell)",
    "Seated Cable Row" to "Seated Row (Cable)",
    "Biceps Curl" to "Biceps Curl (Dumbbell)",
    "Preacher Curl" to "Preacher Curl (EZ bar)",
    "Hammer Curl" to "Hammer Curl (Dumbbell)",
    "Triceps Pushdown" to "Triceps Pushdown (Cable)",
    "Skull Crusher" to "Skull Crusher (EZ bar)",
    "Squat" to "Back Squat (Barbell)",
    "Leg Press" to "Leg Press (Machine)",
    "Leg Extension" to "Leg Extension (Machine)",
    "Leg Curl" to "Lying Leg Curl (Machine)",
    "Hip Thrust" to "Hip Thrust (Barbell)",
    "Calf Raise" to "Standing Calf Raise (Machine)",
    "Cable Crunch" to "Kneeling Crunch (Cable)",
)

/** Adds every library exercise that isn't there yet. Names are unique (case-insensitive). */
fun seedLibrary(db: SupportSQLiteDatabase, now: Long = System.currentTimeMillis()) {
    STARTER_EXERCISES.forEach { name ->
        db.execSQL(
            "INSERT OR IGNORE INTO exercise (name, note, archived, createdAt) VALUES (?, '', 0, ?)",
            arrayOf<Any>(name, now),
        )
    }
}

/**
 * 1 → 2: the big exercise library. Renames the old starter exercises in place (skipped when the
 * new name is already taken, e.g. the user made "Bench Press (Barbell)" themselves), then adds
 * the rest. Exercises the user created are never touched; nothing is deleted.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        RENAMED_STARTERS.forEach { (old, new) ->
            db.execSQL("UPDATE OR IGNORE exercise SET name = ? WHERE name = ?", arrayOf<Any>(new, old))
        }
        seedLibrary(db)
    }
}
