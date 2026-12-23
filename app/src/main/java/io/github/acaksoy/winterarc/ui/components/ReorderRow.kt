package io.github.acaksoy.winterarc.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.ui.theme.WaColors

/** An exercise while reordering: just its name and a drag handle, so the list stays short. */
@Suppress("ModifierParameter") // dragHandle goes on the handle icon, not the row
@Composable
fun ReorderRow(name: String, dragging: Boolean, dragHandle: Modifier, onClick: (() -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (dragging) Modifier.shadow(12.dp, CardShape) else Modifier)
            .clip(CardShape)
            .background(if (dragging) WaColors.Raised else WaColors.Card)
            .then(if (dragging) Modifier.border(1.dp, WaColors.AccentText, CardShape) else Modifier)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClickLabel = "Edit sets", onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(start = 16.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
        IconButton44(
            R.drawable.ic_drag, "Drag to reorder $name", {},
            modifier = dragHandle, tint = if (dragging) WaColors.AccentText else WaColors.Muted,
        )
    }
}
