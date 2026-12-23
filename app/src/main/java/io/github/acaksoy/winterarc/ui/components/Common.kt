package io.github.acaksoy.winterarc.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.CornerRadius
import io.github.acaksoy.winterarc.R
import io.github.acaksoy.winterarc.ui.theme.MinTouch
import io.github.acaksoy.winterarc.ui.theme.SpaceGrotesk
import io.github.acaksoy.winterarc.ui.theme.WaColors

val CardShape = RoundedCornerShape(16.dp)
val InnerShape = RoundedCornerShape(12.dp)

/** Top-level tab screen: muted eyebrow over a big Space Grotesk title. */
@Composable
fun TabScreen(eyebrow: String, title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp),
    ) {
        Eyebrow(eyebrow, Modifier.padding(top = 24.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, modifier = Modifier.padding(top = 4.dp, bottom = 20.dp))
        content()
    }
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier, color: Color = WaColors.Muted) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = color, modifier = modifier)
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted, modifier = modifier)
}

@Composable
fun WaCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(WaColors.Card)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content,
    )
}

/** Raised square with the figure of the movement; an exercise you made yourself shows its first letter. */
@Composable
fun ExerciseTile(name: String, size: Dp = 44.dp) {
    val icon = remember(name) { exerciseIcon(name) }
    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(WaColors.Raised),
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) {
            ExerciseFigure(icon, Modifier.size(size * 0.84f))
        } else {
            Text(
                name.trim().take(1).uppercase(),
                style = TextStyle(fontFamily = SpaceGrotesk, fontWeight = FontWeight.Medium, fontSize = (size.value * 0.4f).sp),
                color = WaColors.Muted,
            )
        }
    }
}

/** Quiet meta line such as "5 exercises · 2 days ago". */
@Composable
fun MetaLine(parts: List<String>, modifier: Modifier = Modifier) {
    Text(parts.joinToString(" · "), style = MaterialTheme.typography.bodyMedium, color = WaColors.Muted, modifier = modifier)
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(CardShape)
            .background(if (enabled) WaColors.Accent else WaColors.Raised)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val color = if (enabled) WaColors.OnAccent else WaColors.Muted
        if (icon != null) {
            Icon(painterResource(icon), null, tint = color, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = color)
    }
}

/** Dashed "+ Add exercise" button from the design. */
@Composable
fun DashedAddButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(CardShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(
                color = WaColors.Hairline.copy(alpha = 1f),
                cornerRadius = CornerRadius(16.dp.toPx()),
                style = Stroke(width = 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()))),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_add), null, tint = WaColors.AccentText, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun IconButton44(
    @DrawableRes icon: Int,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = WaColors.Text,
    background: Color = Color.Transparent,
    border: Color? = null,
    iconSize: Dp = 22.dp,
) {
    Box(
        modifier
            .size(MinTouch)
            .clip(CircleShape)
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, CircleShape) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Outlined pill button such as the plan's "Edit" toggle. */
@Composable
fun OutlinePill(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    filled: Boolean = false,
) {
    Box(
        modifier
            .heightIn(min = MinTouch)
            .clip(RoundedCornerShape(50))
            .background(if (highlighted) WaColors.Accent else if (filled) WaColors.Text else Color.Transparent)
            .border(1.dp, if (highlighted) WaColors.Accent else if (filled) WaColors.Text else WaColors.Hairline, RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = if (highlighted) WaColors.OnAccent else if (filled) WaColors.OnLight else WaColors.Text)
    }
}

/** Screen header with a back arrow and optional trailing content. */
@Composable
fun BackHeader(onBack: () -> Unit, @DrawableRes icon: Int = R.drawable.ic_back, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton44(icon, "Back", onBack)
        Spacer(Modifier.weight(1f))
        trailing()
        Spacer(Modifier.width(12.dp))
    }
}

/** "Are you sure?" before anything is deleted. */
@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    destructive: Boolean = true,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WaColors.Card,
        titleContentColor = WaColors.Text,
        textContentColor = WaColors.Muted,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(text, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = if (destructive) WaColors.Destructive else WaColors.AccentText, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = WaColors.Text, style = MaterialTheme.typography.labelLarge) }
        },
    )
}

/**
 * Number input that keeps the user's raw text (so "62," can be typed) and reports parsed values.
 * [display] is the stored value formatted; the field resyncs when it changes from outside.
 */
@Composable
fun NumberField(
    display: String,
    onValue: (String) -> Unit,
    modifier: Modifier = Modifier,
    decimal: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
    background: Color = WaColors.Background,
    contentDescription: String? = null,
    highlight: Boolean = false,
) {
    var text by remember { mutableStateOf(display) }
    var lastDisplay by remember { mutableStateOf(display) }
    if (display != lastDisplay) {
        lastDisplay = display
        text = display
    }
    BasicTextField(
        value = text,
        onValueChange = { new ->
            val filtered = new.filter { it.isDigit() || (decimal && (it == '.' || it == ',')) }.take(7)
            text = filtered
            onValue(filtered)
        },
        singleLine = true,
        textStyle = textStyle.copy(color = WaColors.Text, textAlign = TextAlign.Center),
        cursorBrush = SolidColor(WaColors.AccentText),
        keyboardOptions = KeyboardOptions(
            keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number,
            imeAction = ImeAction.Done,
        ),
        modifier = modifier
            .heightIn(min = MinTouch)
            .clip(InnerShape)
            .background(background)
            .border(1.dp, if (highlight) WaColors.Record else WaColors.Hairline, InnerShape)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
        decorationBox = { inner ->
            Box(Modifier.padding(horizontal = 8.dp, vertical = 12.dp), contentAlignment = Alignment.Center) { inner() }
        },
    )
}

/** Single-line text input styled like the design's plan name field. */
@Composable
fun WaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    textStyle: TextStyle = MaterialTheme.typography.titleMedium,
    singleLine: Boolean = true,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = textStyle.copy(color = WaColors.Text),
        cursorBrush = SolidColor(WaColors.AccentText),
        keyboardOptions = KeyboardOptions(imeAction = if (singleLine) ImeAction.Done else ImeAction.Default),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(InnerShape)
            .background(WaColors.Card)
            .border(1.dp, WaColors.Hairline, InnerShape),
        decorationBox = { inner ->
            Box(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), contentAlignment = Alignment.CenterStart) {
                if (value.isEmpty()) Text(placeholder, style = textStyle, color = WaColors.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                inner()
            }
        },
    )
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = WaColors.Muted, modifier = modifier.padding(bottom = 6.dp))
}
