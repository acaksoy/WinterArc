package io.github.acaksoy.winterarc.ui.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.data.db.SessionFull
import io.github.acaksoy.winterarc.domain.Durations
import io.github.acaksoy.winterarc.domain.Kg
import io.github.acaksoy.winterarc.ui.components.CardShape
import io.github.acaksoy.winterarc.ui.components.LetterTile
import io.github.acaksoy.winterarc.ui.components.WaCard
import io.github.acaksoy.winterarc.ui.theme.WaColors

@Composable
fun MetricTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .clip(CardShape)
            .background(WaColors.Card)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
        Text(value, style = MaterialTheme.typography.titleLarge)
    }
}

/** Duration / sets / volume tiles plus every exercise with its sets, for summary and history. */
fun LazyListScope.sessionReport(full: SessionFull) {
    val sets = full.exercises.flatMap { it.sets }
    val done = sets.filter { it.done }
    val endedAt = full.session.endedAt
    item(key = "metrics") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MetricTile("Duration", if (endedAt != null) Durations.human(endedAt - full.session.startedAt) else "–", Modifier.weight(1f))
            MetricTile("Sets", "${done.size}/${sets.size}", Modifier.weight(1f))
            MetricTile("Volume", Kg.volume(done.sumOf { it.weightG.toLong() * it.reps }), Modifier.weight(1f))
        }
    }
    items(full.ordered, key = { "ex-${it.item.id}" }) { ex ->
        WaCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LetterTile(ex.exercise.name, 40.dp)
                Spacer(Modifier.width(12.dp))
                Text(ex.exercise.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (ex.item.addedDuringSession) Text("Added", style = MaterialTheme.typography.bodySmall, color = WaColors.AccentText)
            }
            Spacer(Modifier.height(8.dp))
            ex.sets.forEachIndexed { i, s ->
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}", style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted, modifier = Modifier.width(28.dp))
                    Text(
                        "${Kg.withUnit(s.weightG)} × ${s.reps}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (s.done) WaColors.Text else WaColors.Muted,
                        modifier = Modifier.weight(1f),
                    )
                    s.restTakenSec?.let {
                        Text("rest ${Durations.clock(it.toLong())}", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                        Spacer(Modifier.width(10.dp))
                    }
                    if (s.done) Icon(painterResource(R.drawable.ic_check), "Done", tint = WaColors.Muted, modifier = Modifier.size(16.dp))
                    else Text("skipped", style = MaterialTheme.typography.bodySmall, color = WaColors.Muted)
                }
            }
        }
    }
}

