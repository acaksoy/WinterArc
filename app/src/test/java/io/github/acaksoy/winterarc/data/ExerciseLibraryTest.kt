package io.github.acaksoy.winterarc.data

import androidx.test.core.app.ApplicationProvider
import io.github.acaksoy.winterarc.data.db.MIGRATION_1_2
import io.github.acaksoy.winterarc.data.db.MIGRATION_2_3
import io.github.acaksoy.winterarc.data.db.MIGRATION_3_4
import io.github.acaksoy.winterarc.data.db.MUSCLE_MAPPED_BASES
import io.github.acaksoy.winterarc.data.db.catalogMuscles
import io.github.acaksoy.winterarc.data.db.RENAMED_STARTERS
import io.github.acaksoy.winterarc.data.db.STARTER_EXERCISES
import io.github.acaksoy.winterarc.data.db.WinterArcDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExerciseLibraryTest {
    private val db = WinterArcDatabase.create(ApplicationProvider.getApplicationContext(), inMemory = true)
    private val sql get() = db.openHelper.writableDatabase

    @After fun close() = db.close()

    /** The 27 names version 1 seeded. */
    private val v1Starters = listOf(
        "Bench Press", "Incline Dumbbell Press", "Chest Fly", "Push-up", "Dips",
        "Shoulder Press", "Lateral Raise", "Face Pull",
        "Deadlift", "Romanian Deadlift", "Lat Pulldown", "Pull-up", "Barbell Row", "Seated Cable Row",
        "Biceps Curl", "Preacher Curl", "Hammer Curl", "Triceps Pushdown", "Skull Crusher",
        "Squat", "Leg Press", "Leg Extension", "Leg Curl", "Hip Thrust", "Calf Raise",
        "Plank", "Cable Crunch",
    )

    private fun insert(name: String, note: String = ""): Long {
        sql.execSQL(
            "INSERT INTO exercise (name, note, archived, createdAt) VALUES (?, ?, 0, 0)",
            arrayOf<Any>(name, note),
        )
        return sql.query("SELECT id FROM exercise WHERE name = ?", arrayOf<Any>(name)).use {
            it.moveToFirst()
            it.getLong(0)
        }
    }

    private fun names(): List<String> =
        sql.query("SELECT name FROM exercise").use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }

    private fun nameOf(id: Long): String =
        sql.query("SELECT name FROM exercise WHERE id = ?", arrayOf<Any>(id)).use {
            it.moveToFirst()
            it.getString(0)
        }

    @Test fun libraryHasNoDuplicatesAndCoversEveryRename() {
        assertEquals(223, STARTER_EXERCISES.size)
        assertEquals(STARTER_EXERCISES.size, STARTER_EXERCISES.map { it.lowercase() }.distinct().size)
        RENAMED_STARTERS.forEach { (old, new) ->
            assertTrue("$new is missing", new in STARTER_EXERCISES)
            assertTrue("$old is in v1", old in v1Starters)
        }
        (v1Starters - RENAMED_STARTERS.keys).forEach { assertTrue("$it kept", it in STARTER_EXERCISES) }
    }

    @Test fun upgradeRenamesInPlaceAddsTheRestAndLeavesUserExercisesAlone() {
        // Put the database back into its version 1 state, with some history.
        sql.execSQL("DELETE FROM exercise")
        val ids = v1Starters.associateWith { insert(it, note = if (it == "Bench Press") "seat on notch 4" else "") }
        val mine = insert("Bench Press (Barbell, close grip)")

        MIGRATION_1_2.migrate(sql)

        assertEquals("Bench Press (Barbell)", nameOf(ids.getValue("Bench Press")))
        assertEquals("Back Squat (Barbell)", nameOf(ids.getValue("Squat")))
        assertEquals("Plank", nameOf(ids.getValue("Plank")))
        assertEquals("Bench Press (Barbell, close grip)", nameOf(mine))
        sql.query("SELECT note FROM exercise WHERE id = ?", arrayOf<Any>(ids.getValue("Bench Press"))).use {
            it.moveToFirst()
            assertEquals("seat on notch 4", it.getString(0))
        }
        val all = names()
        assertEquals(STARTER_EXERCISES.size + 1, all.size)
        assertTrue(all.containsAll(STARTER_EXERCISES))
    }

    @Test fun upgradeSkipsARenameWhenTheNewNameIsTaken() {
        sql.execSQL("DELETE FROM exercise")
        val old = insert("Deadlift")
        val taken = insert("deadlift (barbell)") // made by the user before the update

        MIGRATION_1_2.migrate(sql)

        assertEquals("Deadlift", nameOf(old))
        assertEquals("deadlift (barbell)", nameOf(taken))
        assertEquals(STARTER_EXERCISES.size + 1, names().size)
    }

    private fun muscleRows(exerciseId: Long): List<Pair<String, Boolean>> =
        sql.query("SELECT muscle, main FROM exercise_muscle WHERE exerciseId = ? ORDER BY muscle", arrayOf<Any>(exerciseId)).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0) to (c.getInt(1) == 1)) }
        }

    private fun idOf(name: String): Long =
        sql.query("SELECT id FROM exercise WHERE name = ?", arrayOf<Any>(name)).use {
            it.moveToFirst()
            it.getLong(0)
        }

    @Test fun everyLibraryExerciseHasAMainMuscleAndNoMappingIsOrphaned() {
        STARTER_EXERCISES.forEach { name ->
            assertTrue("$name has no main muscle", catalogMuscles(name).any { it.main })
        }
        val bases = STARTER_EXERCISES.map { it.substringBefore(" (") }.toSet()
        assertEquals(bases, MUSCLE_MAPPED_BASES)
    }

    @Test fun aNewDatabaseTagsTheLibrary() {
        assertEquals(
            listOf("CHEST" to true, "SHOULDERS" to false, "TRICEPS" to false),
            muscleRows(idOf("Bench Press (Barbell)")),
        )
        val tagged = sql.query("SELECT COUNT(DISTINCT exerciseId) FROM exercise_muscle").use { it.moveToFirst(); it.getInt(0) }
        assertEquals(STARTER_EXERCISES.size, tagged)
    }

    @Test fun upgradeTwoToThreeTagsTheLibraryAndLeavesYourExercisesUntagged() {
        sql.execSQL("DROP TABLE exercise_muscle")
        val mine = insert("My Weird Press")
        MIGRATION_2_3.migrate(sql)
        assertEquals(listOf("QUADS" to true), muscleRows(idOf("Leg Extension (Machine)")))
        assertTrue(muscleRows(mine).isEmpty())
    }

    @Test fun upgradeThreeToFourRenamesReverseFlyAndAddsTheNewExercises() {
        // Back to version 3: the old name with its old muscles, none of the new exercises.
        val fly = idOf("Reverse Fly (Cable)")
        sql.execSQL("UPDATE exercise SET name = 'Rear Delt Fly (Cable)', note = 'pulley at shoulder height' WHERE id = $fly")
        sql.execSQL("UPDATE exercise_muscle SET main = 0 WHERE exerciseId = $fly AND muscle = 'BACK'")
        sql.execSQL("DELETE FROM exercise WHERE name IN ('Sit-up', 'Sissy Squat')")
        val mine = insert("sissy squat")

        MIGRATION_3_4.migrate(sql)

        assertEquals("Reverse Fly (Cable)", nameOf(fly))
        assertEquals(listOf("BACK" to true, "SHOULDERS" to true), muscleRows(fly))
        assertEquals(listOf("CORE" to true), muscleRows(idOf("Sit-up")))
        assertEquals("sissy squat", nameOf(mine))
        assertTrue(muscleRows(mine).isEmpty())
        assertEquals(STARTER_EXERCISES.size, names().size)
    }

    /** docs/muscle-map.md is the list you review; the app must say exactly the same. */
    @Test fun muscleMapDocMatchesTheApp() {
        val doc = listOf(java.io.File("docs/muscle-map.md"), java.io.File("../docs/muscle-map.md")).first { it.exists() }
        fun parse(cell: String) = cell.replace(Regex("\\s*\\([^)]*\\)"), "").split(",").map { it.trim() }.filter { it.isNotEmpty() && it != "–" && it != "-" }.toSet()
        val rows = doc.readLines()
            .filter { it.startsWith("| ") && !it.startsWith("| Exercise") && !it.startsWith("| ---") }
            .map { line -> line.trim('|').split("|").map { it.trim() } }
        assertEquals(MUSCLE_MAPPED_BASES.size, rows.size)
        rows.forEach { (name, main, also) ->
            val hits = catalogMuscles(name)
            assertEquals("$name main", parse(main), hits.filter { it.main }.map { it.muscle.label }.toSet())
            assertEquals("$name also", parse(also), hits.filter { !it.main }.map { it.muscle.label }.toSet())
        }
    }
}
