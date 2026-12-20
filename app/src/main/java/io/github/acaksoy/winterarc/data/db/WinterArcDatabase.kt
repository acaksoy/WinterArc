package io.github.acaksoy.winterarc.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExerciseEntity::class, PlanEntity::class, PlanExerciseEntity::class, PlanSetEntity::class,
        SessionEntity::class, SessionExerciseEntity::class, SessionSetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class WinterArcDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun planDao(): PlanDao
    abstract fun sessionDao(): SessionDao
    abstract fun statsDao(): StatsDao
    abstract fun lastSetDao(): LastSetDao

    companion object {
        fun create(context: Context, inMemory: Boolean = false): WinterArcDatabase {
            val builder = if (inMemory) {
                Room.inMemoryDatabaseBuilder(context, WinterArcDatabase::class.java).allowMainThreadQueries()
            } else {
                Room.databaseBuilder(context, WinterArcDatabase::class.java, "winter_arc.db")
            }
            return builder.addCallback(SeedCallback).build()
        }
    }
}

/** Starter library so the exercise picker is not empty on first launch. */
val STARTER_EXERCISES = listOf(
    "Bench Press", "Incline Dumbbell Press", "Chest Fly", "Push-up", "Dips",
    "Shoulder Press", "Lateral Raise", "Face Pull",
    "Deadlift", "Romanian Deadlift", "Lat Pulldown", "Pull-up", "Barbell Row", "Seated Cable Row",
    "Biceps Curl", "Preacher Curl", "Hammer Curl", "Triceps Pushdown", "Skull Crusher",
    "Squat", "Leg Press", "Leg Extension", "Leg Curl", "Hip Thrust", "Calf Raise",
    "Plank", "Cable Crunch",
)

private object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        val now = System.currentTimeMillis()
        STARTER_EXERCISES.forEach { name ->
            db.execSQL(
                "INSERT INTO exercise (name, note, archived, createdAt) VALUES (?, '', 0, ?)",
                arrayOf<Any>(name, now),
            )
        }
    }
}
