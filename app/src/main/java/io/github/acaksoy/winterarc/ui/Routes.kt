package io.github.acaksoy.winterarc.ui

import kotlinx.serialization.Serializable

@Serializable data object PlansRoute
@Serializable data object ProgressRoute
@Serializable data object HistoryRoute
@Serializable data class PlanDetailRoute(val planId: Long)
@Serializable data object NewPlanRoute
@Serializable data object WorkoutRoute
@Serializable data class SummaryRoute(val sessionId: Long)
@Serializable data class SessionDetailRoute(val sessionId: Long)
