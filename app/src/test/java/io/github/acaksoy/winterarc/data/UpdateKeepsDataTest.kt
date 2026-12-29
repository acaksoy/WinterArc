package io.github.acaksoy.winterarc.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import io.github.acaksoy.winterarc.data.db.STARTER_EXERCISES
import io.github.acaksoy.winterarc.data.db.WinterArcDatabase
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** Opens a database file as an older release left it on the phone: your plans, workouts and notes must survive the update. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UpdateKeepsDataTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test fun updatingFromVersion151KeepsPlansWorkoutsAndNotes() {
        val dir = listOf(File("schemas"), File("app/schemas")).first { it.exists() }
        val schema = JSONObject(File(dir, "${WinterArcDatabase::class.java.name}/3.json").readText()).getJSONObject("database")
        val path = context.getDatabasePath("winter_arc.db").apply { parentFile!!.mkdirs() }
        val rowsBefore = mutableMapOf<String, Int>()
        SQLiteDatabase.openOrCreateDatabase(path, null).use { old ->
            val entities = schema.getJSONArray("entities")
            val tables = (0 until entities.length()).map { entities.getJSONObject(it) }
            tables.forEach { t ->
                val name = t.getString("tableName")
                old.execSQL(t.getString("createSql").replace("\${TABLE_NAME}", name))
                val indices = t.optJSONArray("indices")
                for (i in 0 until (indices?.length() ?: 0)) {
                    old.execSQL(indices!!.getJSONObject(i).getString("createSql").replace("\${TABLE_NAME}", name))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (i in 0 until setup.length()) old.execSQL(setup.getString(i))
            // One linked row in every table: an exercise with a note, its plan and a finished workout.
            tables.forEach { t ->
                val name = t.getString("tableName")
                val fields = t.getJSONArray("fields")
                val columns = (0 until fields.length()).map { fields.getJSONObject(it) }
                val values = columns.map { c ->
                    when {
                        name == "exercise" && c.getString("columnName") == "name" -> "Rear Delt Fly (Cable)"
                        name == "exercise" && c.getString("columnName") == "note" -> "pulley at shoulder height"
                        name == "exercise_muscle" && c.getString("columnName") == "muscle" -> "BACK"
                        c.getString("affinity") == "INTEGER" -> 1
                        c.getString("affinity") == "REAL" -> 1.0
                        else -> "Push Day"
                    }
                }
                val names = columns.joinToString { "`${it.getString("columnName")}`" }
                old.execSQL("INSERT INTO `$name` ($names) VALUES (${values.joinToString { "?" }})", values.toTypedArray<Any>())
                rowsBefore[name] = 1
            }
            old.version = 3
        }

        val db = WinterArcDatabase.create(context)
        val sql = db.openHelper.writableDatabase
        fun one(q: String) = sql.query(q).use { it.moveToFirst(); it.getString(0) }

        assertTrue(rowsBefore.keys.containsAll(listOf("plan", "plan_exercise", "plan_set", "session", "session_exercise", "session_set")))
        (rowsBefore.keys - setOf("exercise", "exercise_muscle")).forEach { assertEquals(it, "1", one("SELECT COUNT(*) FROM `$it`")) }
        assertEquals("Push Day", one("SELECT name FROM `plan`"))
        assertEquals("Reverse Fly (Cable)", one("SELECT e.name FROM plan_exercise p JOIN exercise e ON e.id = p.exerciseId"))
        assertEquals("pulley at shoulder height", one("SELECT note FROM exercise WHERE id = 1"))
        assertEquals(STARTER_EXERCISES.size.toString(), one("SELECT COUNT(*) FROM exercise"))
        db.close()
    }
}
