package io.github.acaksoy.winterarc.ui

import io.github.acaksoy.winterarc.data.db.ExerciseEntity
import io.github.acaksoy.winterarc.data.db.PlanEntity
import io.github.acaksoy.winterarc.data.db.PlanExerciseEntity
import io.github.acaksoy.winterarc.data.db.PlanExerciseFull
import io.github.acaksoy.winterarc.data.db.PlanFull
import io.github.acaksoy.winterarc.data.db.PlanSetEntity
import io.github.acaksoy.winterarc.data.repo.PlanCard

/** Fixed data mirroring the design reference. */
object SampleData {
    const val NOW = 1_766_000_000_000L
    private const val DAY = 86_400_000L
    private var nextId = 1L

    fun exercise(name: String, note: String = "") = ExerciseEntity(id = nextId++, name = name, note = note, createdAt = 0)

    fun plan(name: String, vararg items: Triple<String, Int, Pair<Int, Int>>, sets: Int = 3): PlanFull {
        val planId = nextId++
        return PlanFull(
            PlanEntity(planId, name, 0, 0, 0),
            items.mapIndexed { i, (exName, rest, wr) ->
                val peId = nextId++
                PlanExerciseFull(
                    PlanExerciseEntity(peId, planId, nextId, i, rest),
                    exercise(exName),
                    List(sets) { s -> PlanSetEntity(nextId++, peId, s, wr.first, wr.second) },
                )
            },
        )
    }

    val push = plan(
        "Push Day",
        Triple("Bench Press", 120, 60_000 to 8),
        Triple("Shoulder Press", 90, 30_000 to 10),
        Triple("Preacher Curl", 60, 20_000 to 12),
        Triple("Triceps Pushdown", 60, 25_000 to 12),
        Triple("Leg Press", 120, 120_000 to 10),
    )
    val pull = plan("Pull Day", Triple("Deadlift", 180, 120_000 to 5), Triple("Lat Pulldown", 90, 50_000 to 10), Triple("Preacher Curl", 60, 20_000 to 12))
    val legs = plan("Leg Day", Triple("Squat", 180, 80_000 to 6), Triple("Leg Press", 120, 120_000 to 10), Triple("Calf Raise", 60, 60_000 to 15))

    /** Muscles of every sample exercise, from the library mapping. */
    val muscles: Map<Long, List<io.github.acaksoy.winterarc.domain.MuscleHit>> = listOf(push, pull, legs)
        .flatMap { it.exercises }
        .associate { pe ->
            val name = if (pe.exercise.name == "Calf Raise") "Standing Calf Raise" else pe.exercise.name
            pe.exercise.id to io.github.acaksoy.winterarc.data.db.catalogMuscles(name)
        }

    val cards = listOf(PlanCard(push, NOW - 2 * DAY), PlanCard(pull, NOW - 4 * DAY), PlanCard(legs, NOW - 6 * DAY))
}

object SampleSession {
    private const val NOW = SampleData.NOW

    private fun set(id: Long, seId: Long, pos: Int, w: Int, r: Int, done: Boolean, rest: Int? = null) =
        io.github.acaksoy.winterarc.data.db.SessionSetEntity(id, seId, pos, w, r, w, r, done, if (done) NOW else null, rest)

    private fun ex(seId: Long, exId: Long, name: String, pos: Int, rest: Int, note: String, sets: List<io.github.acaksoy.winterarc.data.db.SessionSetEntity>, added: Boolean = false) =
        io.github.acaksoy.winterarc.data.db.SessionExerciseFull(
            io.github.acaksoy.winterarc.data.db.SessionExerciseEntity(seId, 1, exId, pos, rest, added),
            io.github.acaksoy.winterarc.data.db.ExerciseEntity(exId, name, note, createdAt = 0),
            sets,
        )

    fun active(resting: Boolean) = io.github.acaksoy.winterarc.data.db.SessionFull(
        io.github.acaksoy.winterarc.data.db.SessionEntity(
            1, 1, "Push Day", NOW - (24 * 60 + 24) * 1000L,
            restEndsAt = if (resting) NOW + 83_000 else null, restTotalSec = if (resting) 120 else null, restSetId = if (resting) 13 else null,
        ),
        listOf(
            ex(10, 100, "Bench Press", 0, 120, "Seat on notch 4, grip one thumb from the rings", listOf(
                set(11, 10, 0, 60_000, 8, true, 118),
                set(12, 10, 1, 60_000, 8, true, 125),
                set(13, 10, 2, 60_000, 8, true),
                set(14, 10, 3, 62_500, 6, false),
            )),
            ex(20, 200, "Shoulder Press", 1, 90, "", List(3) { set(21L + it, 20, it, 30_000, 10, false) }),
            ex(30, 300, "Preacher Curl", 2, 60, "", List(3) { set(31L + it, 30, it, 20_000, 12, false) }),
        ),
    )

    fun finished() = active(false).let { f ->
        f.copy(
            session = f.session.copy(endedAt = NOW, status = "FINISHED"),
            exercises = f.exercises.map { e -> e.copy(sets = e.sets.map { it.copy(done = e.item.id != 30L) }) } +
                ex(40, 400, "Lat Pulldown", 3, 90, "", List(3) { set(41L + it, 40, it, 50_000, 10, true) }, added = true),
        )
    }

    val bestBench = set(99, 0, 0, 60_000, 10, true)
}
