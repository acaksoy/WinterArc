package io.github.acaksoy.winterarc.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.acaksoy.winterarc.data.db.STARTER_EXERCISES
import io.github.acaksoy.winterarc.ui.components.ExerciseTile
import io.github.acaksoy.winterarc.ui.components.ICON_BASES
import io.github.acaksoy.winterarc.ui.components.exerciseIcon
import io.github.acaksoy.winterarc.ui.theme.WaColors
import io.github.acaksoy.winterarc.ui.theme.WinterArcTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w390dp-h844dp-xxhdpi")
class ExerciseIconsTest {
    @get:Rule val compose = createComposeRule()

    private val bases = STARTER_EXERCISES.map { it.substringBefore(" (") }.distinct()

    @Test fun everyLibraryExerciseHasAFigureInsideTheGrid() {
        assertEquals(bases.toSet(), ICON_BASES)
        bases.forEach { name ->
            val icon = exerciseIcon(name)!!
            val numbers = Regex("-?[0-9.]+").findAll(icon.body + " " + icon.gear).map { it.value.toFloat() }
            assertTrue("$name leaves the grid", numbers.all { it in 1f..47f })
        }
        assertNull(exerciseIcon("My Weird Press"))
    }

    /** Every figure with its name, for checking by eye. */
    @Test fun contactSheets() {
        val pages = bases.chunked(30)
        var page by mutableIntStateOf(0)
        compose.setContent {
            WinterArcTheme {
                Column(Modifier.fillMaxSize().background(WaColors.Background).padding(8.dp)) {
                    pages[page].chunked(5).forEach { row ->
                        Row(Modifier.padding(vertical = 6.dp)) {
                            row.forEach { name ->
                                Column(Modifier.width(74.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    ExerciseTile(name, 68.dp)
                                    Text(name, fontSize = 10.sp, lineHeight = 12.sp, color = WaColors.Text, textAlign = TextAlign.Center, minLines = 3)
                                }
                            }
                        }
                    }
                }
            }
        }
        pages.indices.forEach { i ->
            page = i
            compose.waitForIdle()
            compose.onRoot().captureRoboImage("build/exercise-icons/sheet-${i + 1}.png")
        }
    }
}
