package io.github.acaksoy.winterarc.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import io.github.acaksoy.winterarc.AppContainer
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.data.db.SessionListRow
import io.github.acaksoy.winterarc.domain.Durations
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.ui.SessionDetailRoute
import io.github.acaksoy.winterarc.ui.appViewModel
import io.github.acaksoy.winterarc.ui.components.BackHeader
import io.github.acaksoy.winterarc.ui.components.ConfirmDialog
import io.github.acaksoy.winterarc.ui.components.EmptyHint
import io.github.acaksoy.winterarc.ui.components.Eyebrow
import io.github.acaksoy.winterarc.ui.components.IconButton44
import io.github.acaksoy.winterarc.ui.components.MetaLine
import io.github.acaksoy.winterarc.ui.components.SegmentedSwitch
import io.github.acaksoy.winterarc.ui.components.WaCard
import io.github.acaksoy.winterarc.ui.summary.ReportTab
import io.github.acaksoy.winterarc.ui.summary.WorkoutReport
import io.github.acaksoy.winterarc.ui.summary.reportOverview
import io.github.acaksoy.winterarc.ui.summary.reportSets
import io.github.acaksoy.winterarc.ui.summary.workoutReport
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class HistoryViewModel(c: AppContainer) : ViewModel() {
    val rows: StateFlow<List<SessionListRow>?> = c.workouts.history().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
}

@Composable
fun HistoryScreen(onOpen: (Long) -> Unit) {
    val vm = appViewModel { c, _ -> HistoryViewModel(c) }
    val rows by vm.rows.collectAsStateWithLifecycle()
    HistoryContent(rows, onOpen)
}

fun sessionDate(time: Long): String =
    SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date(time)) + " · " +
        DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(time))

@Composable
fun HistoryContent(rows: List<SessionListRow>?, onOpen: (Long) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Eyebrow("History")
            Text("Past workouts", style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 4.dp, bottom = 8.dp))
        }
        if (rows != null && rows.isEmpty()) item { EmptyHint("Your saved workouts will show up here") }
        items(rows.orEmpty(), key = { it.id }) { row ->
            WaCard(onClick = { onOpen(row.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.planName, style = MaterialTheme.typography.titleLarge)
                        Text(sessionDate(row.startedAt), style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted)
                    }
                    Icon(painterResource(R.drawable.ic_chevron_right), null, tint = WaColors.Muted)
                }
                MetaLine(
                    listOfNotNull(
                        row.endedAt?.let { Durations.human(it - row.startedAt) },
                        "${row.setsDone} ${if (row.setsDone == 1) "set" else "sets"}",
                        Kg.volume(row.volumeGReps),
                    ),
                    Modifier.padding(top = 12.dp),
                )
            }
        }
    }
}

class SessionDetailViewModel(private val c: AppContainer, handle: SavedStateHandle) : ViewModel() {
    private val id = handle.toRoute<SessionDetailRoute>().sessionId
    val report: StateFlow<WorkoutReport?> = c.workoutReport(id).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    fun delete(onDone: () -> Unit) = viewModelScope.launch {
        withContext(NonCancellable) { c.workouts.delete(id) }
        onDone()
    }
}

@Composable
fun SessionDetailScreen(onBack: () -> Unit) {
    val vm = appViewModel { c, h -> SessionDetailViewModel(c, h) }
    val report by vm.report.collectAsStateWithLifecycle()
    var confirm by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableStateOf(ReportTab.OVERVIEW) }
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        BackHeader(onBack) {
            IconButton44(R.drawable.ic_delete, "Delete workout", { confirm = true }, tint = WaColors.Destructive, border = WaColors.Hairline, iconSize = 20.dp)
        }
        val r = report ?: return@Column
        LazyColumn(
            Modifier.weight(1f),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(r.full.session.planName, style = MaterialTheme.typography.headlineLarge)
                Text(sessionDate(r.full.session.startedAt), style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted, modifier = Modifier.padding(bottom = 6.dp))
            }
            item(key = "tabs") {
                SegmentedSwitch(
                    listOf(ReportTab.OVERVIEW, ReportTab.SETS), tab,
                    label = { if (it == ReportTab.OVERVIEW) "Overview" else "Sets" },
                    onSelect = { tab = it },
                )
            }
            if (tab == ReportTab.OVERVIEW) reportOverview(r) else reportSets(r)
        }
    }
    if (confirm) {
        ConfirmDialog(
            title = "Are you sure?",
            text = "Delete this saved workout? Its sets will no longer count toward your records and progress.",
            confirmLabel = "Delete",
            onConfirm = { confirm = false; vm.delete(onBack) },
            onDismiss = { confirm = false },
        )
    }
}
