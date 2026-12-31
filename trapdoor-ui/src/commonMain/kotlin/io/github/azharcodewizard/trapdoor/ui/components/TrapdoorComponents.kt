package io.github.azharcodewizard.trapdoor.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.azharcodewizard.trapdoor.TrafficSource
import io.github.azharcodewizard.trapdoor.ui.resources.Res
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_source_fault
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_source_live
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_source_mocked
import io.github.azharcodewizard.trapdoor.ui.resources.trapdoor_source_patched
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorRadii
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorSpacing
import io.github.azharcodewizard.trapdoor.ui.theme.TrapdoorTheme
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun TrapdoorCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = TrapdoorTheme.colors.surface,
    borderColor: Color = TrapdoorTheme.colors.border,
    contentPadding: PaddingValues = PaddingValues(TrapdoorSpacing.sm),
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val clickModifier = if (onClick != null) {
        Modifier.clickable(role = Role.Button, onClick = onClick)
    } else {
        Modifier
    }
    Surface(
        modifier = modifier
            .clip(TrapdoorRadii.card)
            .then(clickModifier),
        shape = TrapdoorRadii.card,
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun TrapdoorBadge(
    text: String,
    foreground: Color,
    background: Color,
    modifier: Modifier = Modifier,
    borderColor: Color? = null
) {
    val borderMod = if (borderColor != null) {
        Modifier.border(1.dp, borderColor, TrapdoorRadii.badge)
    } else {
        Modifier
    }
    Box(
        modifier = modifier
            .clip(TrapdoorRadii.badge)
            .background(background)
            .then(borderMod)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = TrapdoorTheme.typography.monoBadge,
            color = foreground,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
fun SourceBadge(
    source: TrafficSource,
    modifier: Modifier = Modifier
) {
    val colors = TrapdoorTheme.colors
    val (labelRes, fg, bg) = when (source) {
        TrafficSource.LIVE -> Triple(Res.string.trapdoor_source_live, colors.live, colors.liveContainer)
        TrafficSource.MOCKED -> Triple(Res.string.trapdoor_source_mocked, colors.mocked, colors.mockedContainer)
        TrafficSource.PATCHED -> Triple(Res.string.trapdoor_source_patched, colors.patched, colors.patchedContainer)
        TrafficSource.FAULT -> Triple(Res.string.trapdoor_source_fault, colors.fault, colors.faultContainer)
    }
    TrapdoorBadge(
        text = stringResource(labelRes),
        foreground = fg,
        background = bg,
        modifier = modifier
    )
}

@Composable
fun statusColors(statusCode: Int?): Pair<Color, Color> {
    val colors = TrapdoorTheme.colors
    return when {
        statusCode == null -> colors.fault to colors.faultContainer
        statusCode in 200..299 -> colors.live to colors.liveContainer
        statusCode in 300..399 -> colors.patched to colors.patchedContainer
        else -> colors.fault to colors.faultContainer
    }
}

@Composable
fun TrapdoorFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = TrapdoorTheme.colors
    val bg = if (selected) colors.accentContainer else colors.surface
    val fg = if (selected) colors.accent else colors.inkMuted
    val border = if (selected) colors.accent else colors.border
    Box(
        modifier = modifier
            .defaultMinSize(minHeight = TrapdoorSpacing.minTouch)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .clip(TrapdoorRadii.badge)
                .background(bg)
                .border(1.dp, border, TrapdoorRadii.badge)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun TrapdoorButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    destructive: Boolean = false,
    icon: DrawableResource? = null,
    enabled: Boolean = true
) {
    val colors = TrapdoorTheme.colors
    val bg = when {
        !enabled -> colors.surfaceMuted
        primary -> colors.accent
        destructive -> colors.faultContainer
        else -> colors.surface
    }
    val fg = when {
        !enabled -> colors.inkMuted
        primary -> colors.onAccent
        destructive -> colors.fault
        else -> colors.ink
    }
    val border = when {
        !enabled -> colors.border
        primary -> colors.accent
        destructive -> colors.fault.copy(alpha = 0.35f)
        else -> colors.border
    }

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = TrapdoorSpacing.minTouch)
            .clip(TrapdoorRadii.card)
            .background(bg)
            .border(1.dp, border, TrapdoorRadii.card)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun TrapdoorIconButton(
    icon: DrawableResource,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = TrapdoorTheme.colors.ink
) {
    Box(
        modifier = modifier
            .size(TrapdoorSpacing.minTouch)
            .clip(TrapdoorRadii.card)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
fun TrapdoorTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    singleLine: Boolean = true,
    monospace: Boolean = false,
    minLines: Int = 1,
    leadingIcon: DrawableResource? = null
) {
    val colors = TrapdoorTheme.colors
    val textStyle: TextStyle = if (monospace) {
        TrapdoorTheme.typography.monoBody.copy(color = colors.ink)
    } else {
        MaterialTheme.typography.bodyMedium.copy(color = colors.ink)
    }
    Column(modifier = modifier) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.inkMuted
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = minLines,
            textStyle = textStyle,
            cursorBrush = SolidColor(colors.accent),
            decorationBox = { innerTextField ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = TrapdoorSpacing.minTouch)
                        .clip(TrapdoorRadii.card)
                        .background(colors.surface)
                        .border(1.dp, colors.border, TrapdoorRadii.card)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
                ) {
                    if (leadingIcon != null) {
                        Icon(
                            painter = painterResource(leadingIcon),
                            contentDescription = null,
                            tint = colors.inkMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = textStyle.copy(color = colors.inkMuted),
                                maxLines = if (singleLine) 1 else 3,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            }
        )
    }
}

@Composable
fun TrapdoorEmptyState(
    illustration: DrawableResource,
    title: String,
    body: String,
    modifier: Modifier = Modifier,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = TrapdoorTheme.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = TrapdoorSpacing.lg, vertical = TrapdoorSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(illustration),
            contentDescription = null,
            tint = Color.Unspecified,
            modifier = Modifier.size(96.dp)
        )
        Spacer(modifier = Modifier.height(TrapdoorSpacing.md))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.ink,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(TrapdoorSpacing.xs))
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = colors.inkMuted,
            textAlign = TextAlign.Center
        )
        if (actionText != null && onAction != null) {
            Spacer(modifier = Modifier.height(TrapdoorSpacing.md))
            TrapdoorButton(
                text = actionText,
                onClick = onAction,
                primary = true
            )
        }
    }
}
