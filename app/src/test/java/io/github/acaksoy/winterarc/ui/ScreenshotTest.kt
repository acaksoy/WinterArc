package io.github.acaksoy.winterarc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.acaksoy.winterarc.data.repo.toDraft
import io.github.acaksoy.winterarc.data.repo.toShape
import io.github.acaksoy.winterarc.ui.plans.PlanDetailBody
import io.github.acaksoy.winterarc.ui.plans.muscleGroups
import io.github.acaksoy.winterarc.ui.progress.muscleBalanceSection
import io.github.acaksoy.winterarc.ui.plans.PlanDraft
import io.github.acaksoy.winterarc.ui.plans.PlanEditorList
import io.github.acaksoy.winterarc.ui.plans.PlanNameField
import io.github.acaksoy.winterarc.ui.plans.PlansContent
import io.github.acaksoy.winterarc.ui.plans.SectionLabel
import io.github.acaksoy.winterarc.ui.theme.WaColors
import io.github.acaksoy.winterarc.ui.theme.WinterArcTheme
import io.github.acaksoy.winterarc.ui.components.RecordToastCard
import io.github.acaksoy.winterarc.domain.RecordKind
import io.github.acaksoy.winterarc.domain.RecordToast
import io.github.acaksoy.winterarc.domain.Records
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.util.Locale

/** Renders screens on the JVM so the UI can be checked without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private fun shot(name: String, content: @Composable () -> Unit) {
        Locale.setDefault(Locale.US)
        compose.setContent {
            WinterArcTheme { Box(Modifier.fillMaxSize().background(WaColors.Background)) { content() } }
        }
        compose.onRoot().captureRoboImage("screenshots/$name.png")
    }

    @Test fun plansEmpty() = shot("plans_empty") { WinterArcRoot() }

    @Test fun plansList() = shot("plans_list") {
        PlansContent(SampleData.cards, null, {}, {}, {}, now = SampleData.NOW)
    }

    @Test fun planDetail() = shot("plan_detail") { PlanDetailBody(SampleData.push, muscles = SampleData.muscles) }

    /** The plan screen's top bar: back, delete, edit. */
    @Test fun planHeader() = shot("plan_header") {
        io.github.acaksoy.winterarc.ui.components.BackHeader(onBack = {}) {
            io.github.acaksoy.winterarc.ui.components.IconButton44(io.github.acaksoy.winterarc.R.drawable.ic_delete, "Delete plan", {}, tint = WaColors.Destructive, border = WaColors.Hairline, iconSize = 20.dp)
            androidx.compose.foundation.layout.Spacer(Modifier.width(8.dp))
            io.github.acaksoy.winterarc.ui.components.OutlinePill("Edit", {})
        }
    }

    /** The muscle card at the end of the plan screen. */
    @Test fun planMuscles() = shot("plan_muscles") {
        io.github.acaksoy.winterarc.ui.components.MusclesTrainedCard(
            SampleData.push.muscleGroups(SampleData.muscles),
            Modifier.padding(20.dp),
        )
    }

    /** Progress → Muscle balance, all three sample plans together. */
    @Test fun muscleBalance() = shot("muscle_balance") {
        val ui = io.github.acaksoy.winterarc.ui.progress.MuscleBalanceUi.of(listOf(SampleData.push, SampleData.pull, SampleData.legs), SampleData.muscles, null)
        androidx.compose.foundation.lazy.LazyColumn(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(20.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp),
        ) { muscleBalanceSection(ui) {} }
    }

    @Test fun muscleChoice() = shot("muscle_choice") {
        io.github.acaksoy.winterarc.ui.plans.MuscleChoiceDialog("Sissy Squat", {}, {})
    }

    @Test fun workoutResting() = shot("workout_resting") {
        androidx.compose.runtime.CompositionLocalProvider(io.github.acaksoy.winterarc.ui.components.LocalReduceMotionOverride provides true) {
            io.github.acaksoy.winterarc.ui.workout.WorkoutContent(
                SampleSession.active(resting = true), SampleData.NOW, mapOf(100L to SampleSession.bestBench), mapOf(12L to setOf(RecordKind.WEIGHT)), false,
                io.github.acaksoy.winterarc.ui.workout.WorkoutActions(),
            )
        }
    }

    /** Editing during a workout: names and drag handles only. */
    @Test fun workoutEditing() = shot("workout_editing") {
        io.github.acaksoy.winterarc.ui.workout.WorkoutContent(
            SampleSession.active(resting = false), SampleData.NOW, emptyMap(), emptyMap(), true, io.github.acaksoy.winterarc.ui.workout.WorkoutActions(),
        )
    }

    /** Editing a plan: same compact list, with name and muscles around it. */
    @Test fun planEditing() = shot("plan_editing") {
        val draft = PlanDraft("Push Day", SampleData.push.toDraft())
        PlanEditorList(draft, {}, {}, compact = true, header = {
            item { PlanNameField(draft) }
            item { SectionLabel("Drag to reorder, tap a name to change its sets") }
        })
    }

    @Test fun auraCloseUp() = shot("aura_closeup") {
        androidx.compose.runtime.CompositionLocalProvider(io.github.acaksoy.winterarc.ui.components.LocalReduceMotionOverride provides true) {
            androidx.compose.foundation.layout.Row(Modifier.padding(top = 60.dp, start = 10.dp)) {
                (1..3).forEach { n ->
                    androidx.compose.foundation.layout.Column(
                        Modifier.padding(horizontal = 0.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    ) {
                        androidx.compose.material3.Text("$n", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
                        androidx.compose.foundation.layout.Box(Modifier.padding(top = 8.dp).size(120.dp, 64.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
                            io.github.acaksoy.winterarc.ui.components.SetAura(n, Modifier.scale(4f))
                        }
                    }
                }
            }
        }
    }

    /** The end report, one shot per tab. */
    private fun report(name: String, tab: io.github.acaksoy.winterarc.ui.summary.ReportTab, answer: Boolean? = null) = shot(name) {
        val full = SampleSession.finished()
        val muscles = full.exercises.associate { it.exercise.id to io.github.acaksoy.winterarc.data.db.catalogMuscles(it.exercise.name) }
        val planned = SampleData.push.toShape()
        val done = full.toShape()
        // Same exercises by name: the sample plan and session were made with their own ids.
        val ids = done.exercises.associate { it.name to it.exerciseId }
        val plan = planned.copy(exercises = planned.exercises.filter { it.name in ids }.map { it.copy(exerciseId = ids.getValue(it.name)) })
        val changes = io.github.acaksoy.winterarc.domain.PlanDiff.changes(plan, done)
        androidx.compose.runtime.CompositionLocalProvider(io.github.acaksoy.winterarc.ui.components.LocalReduceMotionOverride provides true) {
            io.github.acaksoy.winterarc.ui.summary.SummaryContent(
                io.github.acaksoy.winterarc.ui.summary.WorkoutReport.of(full, mapOf(100L to io.github.acaksoy.winterarc.domain.PriorBest(60_000, 8, 1_440_000)), muscles),
                io.github.acaksoy.winterarc.data.repo.WorkoutSummary(full.session, 0, 0, 0, 0, changes, true),
                tab, answer, {}, {}, {},
            )
        }
    }

    @Test fun summary() = report("summary", io.github.acaksoy.winterarc.ui.summary.ReportTab.OVERVIEW)
    @Test fun summaryChanges() = report("summary_changes", io.github.acaksoy.winterarc.ui.summary.ReportTab.CHANGES)
    @Test fun summarySets() = report("summary_sets", io.github.acaksoy.winterarc.ui.summary.ReportTab.SETS, answer = true)

    @Test fun history() = shot("history") {
        io.github.acaksoy.winterarc.ui.history.HistoryContent(
            listOf(
                io.github.acaksoy.winterarc.data.db.SessionListRow(1, "Push Day", SampleData.NOW - 2 * 86_400_000L, SampleData.NOW - 2 * 86_400_000L + 52 * 60_000L, 15, 4_520_000L, 5),
                io.github.acaksoy.winterarc.data.db.SessionListRow(2, "Pull Day", SampleData.NOW - 4 * 86_400_000L, SampleData.NOW - 4 * 86_400_000L + 47 * 60_000L, 12, 6_300_000L, 4),
            ),
        ) {}
    }

    @Test fun progress() = shot("progress") {
        val day = 86_400_000L
        val stats = listOf(28 to 57_500, 21 to 57_500, 14 to 60_000, 7 to 60_000, 1 to 62_500).mapIndexed { i, (ago, w) ->
            io.github.acaksoy.winterarc.data.db.ExerciseSessionStat(i.toLong(), SampleData.NOW - ago * day, w, 8 + i % 3 + (if (i == 4) 2 else 0), w.toLong() * 24)
        }
        val exercises = listOf(
            io.github.acaksoy.winterarc.data.db.ExerciseBest(1, "Bench Press", 62_500),
            io.github.acaksoy.winterarc.data.db.ExerciseBest(2, "Shoulder Press", 32_500),
            io.github.acaksoy.winterarc.data.db.ExerciseBest(3, "Leg Press", 140_000),
        )
        io.github.acaksoy.winterarc.ui.progress.ProgressContent(
            io.github.acaksoy.winterarc.ui.progress.ProgressUi(exercises, exercises[0], stats, io.github.acaksoy.winterarc.domain.Metric.WEIGHT, io.github.acaksoy.winterarc.domain.Range.MONTH),
            SampleData.NOW, {}, {}, {},
        )
    }

    @Test fun newPlan() = shot("new_plan") {
        val draft = PlanDraft("Upper Body", SampleData.pull.toDraft().take(2))
        PlanEditorList(draft, {}, {}, header = {
            item { PlanNameField(draft) }
            item { SectionLabel("Exercises") }
        })
    }

    @Test fun recordToast() = shot("record_toast") {
        val weightAndReps = Records.forCheckedSet("Bench Press (Barbell)", 60_000, 10, 62_500, 12, Locale.US)
        val reps = Records.forCheckedSet("Lat Pulldown (Cable)", 70_000, 10, 60_000, 12, Locale.US)
        val volume = listOfNotNull(
            Records.forSessionVolume("Bench Press (Barbell)", 1_400_000L, 1_850_000L, Locale.US),
            Records.forSessionVolume("Lat Pulldown (Cable)", 900_000L, 1_000_000L, Locale.US),
        )
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(weightAndReps, reps, volume).flatMap { RecordToast.from(it) }.forEach { RecordToastCard(it) }
        }
    }

    /** The launcher icon as round and squircle launchers mask it, plus the themed (monochrome) look. */
    @Test fun launcherIcon() = shot("launcher_icon") {
        val icon = androidx.compose.ui.res.painterResource(io.github.acaksoy.winterarc.R.drawable.ic_launcher_foreground)
        androidx.compose.foundation.layout.Row(
            Modifier.padding(24.dp),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            listOf(
                androidx.compose.foundation.shape.CircleShape,
                androidx.compose.foundation.shape.RoundedCornerShape(30),
            ).forEach { shape ->
                Box(
                    Modifier.size(150.dp)
                        .then(Modifier.clip(shape))
                        .background(WaColors.Background)
                        .then(Modifier.border(1.dp, WaColors.Raised, shape)),
                ) {
                    androidx.compose.foundation.Image(icon, null, Modifier.fillMaxSize())
                }
            }
        }
    }
}
