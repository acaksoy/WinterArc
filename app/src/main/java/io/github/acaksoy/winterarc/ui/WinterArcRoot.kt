package io.github.acaksoy.winterarc.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.ui.components.CelebrationHost
import io.github.acaksoy.winterarc.ui.components.WaSnackbarHost
import io.github.acaksoy.winterarc.ui.history.HistoryScreen
import io.github.acaksoy.winterarc.ui.history.SessionDetailScreen
import io.github.acaksoy.winterarc.ui.plans.NewPlanScreen
import io.github.acaksoy.winterarc.ui.plans.PlanDetailScreen
import io.github.acaksoy.winterarc.ui.plans.PlansScreen
import io.github.acaksoy.winterarc.ui.progress.ProgressScreen
import io.github.acaksoy.winterarc.ui.summary.SummaryScreen
import io.github.acaksoy.winterarc.ui.theme.WaColors
import io.github.acaksoy.winterarc.ui.workout.WorkoutScreen
import kotlin.reflect.KClass

private data class Tab(val route: Any, val type: KClass<*>, val label: String, @DrawableRes val icon: Int)

private val tabs = listOf(
    Tab(PlansRoute, PlansRoute::class, "Plans", R.drawable.ic_plans),
    Tab(ProgressRoute, ProgressRoute::class, "Progress", R.drawable.ic_progress),
    Tab(HistoryRoute, HistoryRoute::class, "History", R.drawable.ic_history),
)

/**
 * App root. Always starts on the plans list (no splash). [openWorkout] is set when the user taps
 * the workout notification.
 */
@Composable
fun WinterArcRoot(openWorkout: Boolean = false, onWorkoutOpened: () -> Unit = {}) {
    val nav = rememberNavController()
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination
    val selectedTab = tabs.firstOrNull { tab -> current?.hasRoute(tab.type) == true }
    val snackbars = remember { SnackbarHostState() }

    LaunchedEffect(openWorkout) {
        if (openWorkout) {
            if (current?.hasRoute(WorkoutRoute::class) != true) nav.navigate(WorkoutRoute) { launchSingleTop = true }
            onWorkoutOpened()
        }
    }

    Box(Modifier.fillMaxSize().background(WaColors.Background)) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f)) {
                NavHost(navController = nav, startDestination = PlansRoute) {
                    composable<PlansRoute> {
                        PlansScreen(
                            onNewPlan = { nav.navigate(NewPlanRoute) },
                            onOpenPlan = { nav.navigate(PlanDetailRoute(it)) },
                            onResumeWorkout = { nav.navigate(WorkoutRoute) { launchSingleTop = true } },
                        )
                    }
                    composable<ProgressRoute> { ProgressScreen() }
                    composable<HistoryRoute> { HistoryScreen(onOpen = { nav.navigate(SessionDetailRoute(it)) }) }
                    composable<NewPlanRoute> {
                        NewPlanScreen(
                            onClose = { nav.popBackStack() },
                            onSaved = { id -> nav.navigate(PlanDetailRoute(id)) { popUpTo<NewPlanRoute> { inclusive = true } } },
                        )
                    }
                    composable<PlanDetailRoute> {
                        PlanDetailScreen(
                            onBack = { nav.popBackStack() },
                            onWorkout = { nav.navigate(WorkoutRoute) { launchSingleTop = true } },
                        )
                    }
                    composable<WorkoutRoute> {
                        WorkoutScreen(
                            onExit = { if (!nav.popBackStack()) nav.navigate(PlansRoute) },
                            onFinished = { id ->
                                nav.navigate(SummaryRoute(id)) { popUpTo<WorkoutRoute> { inclusive = true } }
                            },
                        )
                    }
                    composable<SummaryRoute> {
                        SummaryScreen(onDone = { nav.popBackStack(PlansRoute, inclusive = false) })
                    }
                    composable<SessionDetailRoute> { SessionDetailScreen(onBack = { nav.popBackStack() }) }
                }
            }
            if (selectedTab != null) {
                BottomBar(selected = selectedTab) { tab ->
                    nav.navigate(tab.route) {
                        popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                }
            }
        }
        CelebrationHost(snackbars)
        WaSnackbarHost(
            snackbars,
            Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (selectedTab != null) 72.dp else 88.dp, start = 12.dp, end = 12.dp),
        )
    }
}

@Composable
private fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(WaColors.Card)
            .navigationBarsPadding()
            .height(64.dp)
            .selectableGroup(),
    ) {
        tabs.forEach { tab ->
            val isSelected = tab == selected
            val color = if (isSelected) WaColors.Accent else WaColors.Muted
            Column(
                Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(tab) }),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(painterResource(tab.icon), contentDescription = null, tint = color, modifier = Modifier.size(22.dp))
                Spacer(Modifier.height(4.dp))
                Text(tab.label, style = MaterialTheme.typography.labelMedium, color = color)
            }
        }
    }
}
