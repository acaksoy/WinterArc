package io.github.acaksoy.winterarc.ui.plans

import io.github.acaksoy.winterarc.data.db.PlanFull
import io.github.acaksoy.winterarc.data.repo.DraftExercise
import io.github.acaksoy.winterarc.domain.MuscleBalance
import io.github.acaksoy.winterarc.domain.MuscleGroup
import io.github.acaksoy.winterarc.domain.MuscleHit
import io.github.acaksoy.winterarc.domain.MuscleWork

/** Muscles of every exercise, by exercise id, as the plan screens get them. */
typealias MuscleMap = Map<Long, List<MuscleHit>>

fun PlanFull.muscleWork(muscles: MuscleMap): List<MuscleWork> =
    exercises.map { MuscleWork(it.sets.size, muscles[it.exercise.id].orEmpty()) }

fun PlanFull.muscleGroups(muscles: MuscleMap): Map<MuscleGroup, Double> =
    MuscleBalance.groups(MuscleBalance.sets(muscleWork(muscles)))

/** Follows the draft as you edit: add an exercise or a set and the chart moves. */
fun List<DraftExercise>.muscleGroups(muscles: MuscleMap): Map<MuscleGroup, Double> =
    MuscleBalance.groups(MuscleBalance.sets(map { MuscleWork(it.sets.size, muscles[it.exerciseId].orEmpty()) }))
