package io.github.acaksoy.winterarc.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ExerciseEntity::class, PlanEntity::class, PlanExerciseEntity::class, PlanSetEntity::class,
        SessionEntity::class, SessionExerciseEntity::class, SessionSetEntity::class, ExerciseMuscleEntity::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class WinterArcDatabase : RoomDatabase() {
    abstract fun exerciseDao(): ExerciseDao
    abstract fun planDao(): PlanDao
    abstract fun sessionDao(): SessionDao
    abstract fun statsDao(): StatsDao
    abstract fun lastSetDao(): LastSetDao
    abstract fun muscleDao(): MuscleDao

    companion object {
        fun create(context: Context, inMemory: Boolean = false): WinterArcDatabase {
            val builder = if (inMemory) {
                Room.inMemoryDatabaseBuilder(context, WinterArcDatabase::class.java).allowMainThreadQueries()
            } else {
                Room.databaseBuilder(context, WinterArcDatabase::class.java, "winter_arc.db")
            }
            return builder.addCallback(SeedCallback).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4).build()
        }
    }
}

private object SeedCallback : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        seedLibrary(db)
        seedMuscles(db)
    }
}
