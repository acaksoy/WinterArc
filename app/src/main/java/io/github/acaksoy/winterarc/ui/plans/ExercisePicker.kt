package io.github.acaksoy.winterarc.ui.plans

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.container
import io.github.acaksoy.winterarc.data.db.ExerciseEntity
import io.github.acaksoy.winterarc.ui.components.IconButton44
import io.github.acaksoy.winterarc.ui.components.LetterTile
import io.github.acaksoy.winterarc.ui.components.PrimaryButton
import io.github.acaksoy.winterarc.ui.components.WaTextField
import io.github.acaksoy.winterarc.ui.theme.WaColors
import kotlinx.coroutines.launch

/** Full-screen library picker: search, tick several exercises, or create a new one by name. */
@Composable
fun ExercisePickerDialog(onDismiss: () -> Unit, onPicked: (List<ExerciseEntity>) -> Unit) {
    val container = LocalContext.current.container
    val library by container.plans.library().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        ExercisePickerContent(
            library = library,
            onDismiss = onDismiss,
            onDone = onPicked,
            onCreate = { name, picked ->
                scope.launch {
                    val created = container.plans.createExercise(name)
                    picked(created)
                }
            },
        )
    }
}

@Composable
fun ExercisePickerContent(
    library: List<ExerciseEntity>,
    onDismiss: () -> Unit,
    onDone: (List<ExerciseEntity>) -> Unit,
    onCreate: (name: String, picked: (ExerciseEntity) -> Unit) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val selected = remember { mutableStateListOf<ExerciseEntity>() }
    val q = query.trim()
    val filtered = if (q.isEmpty()) library else library.filter { it.name.contains(q, ignoreCase = true) }
    val exact = library.any { it.name.equals(q, ignoreCase = true) }

    Column(
        Modifier
            .fillMaxSize()
            .background(WaColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton44(R.drawable.ic_close, "Close", onDismiss)
            Spacer(Modifier.width(8.dp))
            Text("Add exercise", style = MaterialTheme.typography.headlineSmall)
        }
        WaTextField(query, { query = it }, "Search or type a new exercise", Modifier.padding(horizontal = 20.dp))
        LazyColumn(Modifier.weight(1f).padding(top = 12.dp)) {
            if (q.isNotEmpty() && !exact) {
                item {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onCreate(q) { created -> if (selected.none { it.id == created.id }) selected += created; query = "" } }
                            .padding(horizontal = 20.dp, vertical = 10.dp)
                            .heightIn(min = 44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(WaColors.Raised), contentAlignment = Alignment.Center) {
                            Icon(painterResource(R.drawable.ic_add), null, tint = WaColors.AccentText)
                        }
                        Spacer(Modifier.width(14.dp))
                        Text("Create \"$q\"", style = MaterialTheme.typography.titleMedium, color = WaColors.AccentText)
                    }
                }
            }
            items(filtered, key = { it.id }) { ex ->
                val isSelected = selected.any { it.id == ex.id }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { if (isSelected) selected.removeAll { it.id == ex.id } else selected += ex }
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LetterTile(ex.name)
                    Spacer(Modifier.width(14.dp))
                    Text(ex.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) WaColors.Accent else Color.Transparent)
                            .border(1.5.dp, if (isSelected) WaColors.Accent else WaColors.Hairline, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) Icon(painterResource(R.drawable.ic_check), null, tint = WaColors.OnAccent, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                text = if (selected.isEmpty()) "Pick exercises" else "Add ${selected.size}",
                enabled = selected.isNotEmpty(),
                onClick = { onDone(selected.toList()) },
            )
        }
    }
}
