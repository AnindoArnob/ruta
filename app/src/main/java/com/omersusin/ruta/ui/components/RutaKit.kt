package com.omersusin.ruta.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omersusin.ruta.ui.theme.RutaMotion
import com.omersusin.ruta.ui.theme.RutaRadii
import com.omersusin.ruta.ui.theme.RutaType
import com.omersusin.ruta.ui.theme.rememberReducedMotion

/**
 * Button label: 18 bold at 1x, grows to 24 at most so the longest Turkish
 * action still fits on one line at font scale 2.
 */
@Composable
private fun buttonTextStyle(): TextStyle {
    val fontScale = LocalDensity.current.fontScale
    val scale = fontScale.coerceAtMost(1.3f)
    val size = minOf(19f * scale, 24f) / fontScale
    return RutaType.button.copy(
        fontSize = size.sp,
        lineHeight = (size + 2f).sp,
    )
}

private val ChipText = RutaType.small.copy(
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
)

private val SegmentText = RutaType.label.copy(
    letterSpacing = 0.2.sp,
)

enum class RutaButtonVariant {
    /** The one coral action on the screen. */
    Primary,

    /** Ink filled action, used when coral already marks something else. */
    Ink,

    /** 1dp ink border, paper fill. Secondary actions. */
    Outline,
}

/**
 * Text button, 6 or 8dp corners, never a pill. Press scale is the only
 * motion; the action itself decides its haptic.
 */
@Composable
fun RutaButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: RutaButtonVariant = RutaButtonVariant.Primary,
    enabled: Boolean = true,
    fillWidth: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val container = when (variant) {
        RutaButtonVariant.Primary ->
            if (enabled) colors.primary else colors.surfaceContainerHigh
        RutaButtonVariant.Ink ->
            if (enabled) colors.onBackground else colors.surfaceContainerHigh
        RutaButtonVariant.Outline -> Color.Transparent
    }
    val content = when (variant) {
        RutaButtonVariant.Primary ->
            if (enabled) colors.onPrimary else colors.onSurfaceVariant
        RutaButtonVariant.Ink ->
            if (enabled) colors.background else colors.onSurfaceVariant
        RutaButtonVariant.Outline ->
            if (enabled) colors.onBackground else colors.onSurfaceVariant
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) RutaMotion.PressScale else 1f,
        animationSpec = tween(
            durationMillis = if (pressed) RutaMotion.PressDownMs else RutaMotion.PressUpMs,
            easing = RutaMotion.Ease,
        ),
        label = "rutaButtonPress",
    )
    val labelStyle = buttonTextStyle()
    val shape = RoundedCornerShape(RutaRadii.lg)
    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.widthIn(min = 96.dp))
            .defaultMinSize(minHeight = 56.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .then(
                if (variant == RutaButtonVariant.Primary && enabled) {
                    Modifier.shadow(4.dp, shape, clip = false)
                } else {
                    Modifier
                },
            )
            .clip(shape)
            .background(container)
            .then(
                if (variant == RutaButtonVariant.Outline) {
                    Modifier.border(BorderStroke(1.dp, colors.outline), shape)
                } else {
                    Modifier
                },
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 24.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = labelStyle,
                color = content,
                textAlign = TextAlign.Center,
            )
        }
    }
}

/**
 * Square 6dp icon control with a 48dp floor. Set [round] for the live
 * recenter control only. The caller supplies the 24dp glyph.
 */
@Composable
fun RutaIconButton(
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    round: Boolean = false,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val reduced = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reduced) RutaMotion.PressScale else 1f,
        animationSpec = tween(
            durationMillis = if (pressed) RutaMotion.PressDownMs else RutaMotion.PressUpMs,
            easing = RutaMotion.Ease,
        ),
        label = "rutaIconButtonPress",
    )
    val shape = if (round) CircleShape else RoundedCornerShape(RutaRadii.sm)
    val description = contentDescription
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(colors.background)
            .border(BorderStroke(1.dp, colors.outline), shape)
            .semantics { this.contentDescription = description }
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** 32dp filter chip with a 48dp touch floor. */
@Composable
fun RutaChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(RutaRadii.sm)
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .height(32.dp)
            .clip(shape)
            .background(if (selected) colors.onBackground else Color.Transparent)
            .border(BorderStroke(1.dp, colors.outline), shape)
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ChipText,
            color = if (selected) colors.background else colors.onBackground,
        )
    }
}

/**
 * Two to four mono segments in one framed row, 46dp. Selection is ink
 * fill, not coral.
 */
@Composable
fun <T> RutaSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(RutaRadii.sm)
    Row(
        modifier = modifier
            .heightIn(min = 46.dp)
            .clip(shape)
            .border(BorderStroke(1.dp, colors.onBackground), shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEachIndexed { index, option ->
            val isSelected = option == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .background(if (isSelected) colors.onBackground else Color.Transparent)
                    .clickable(role = Role.Button) { onSelect(option) }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label(option),
                    style = SegmentText,
                    color = if (isSelected) colors.background else colors.onBackground,
                    maxLines = 1,
                )
            }
            if (index != options.lastIndex) {
                Box(
                    Modifier
                        .width(1.dp)
                        .height(44.dp)
                        .background(colors.onBackground),
                )
            }
        }
    }
}

/** Label plus mono value. Columns are separated by the caller. */
@Composable
fun RutaStat(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    unit: String? = null,
) {
    Column(modifier = modifier) {
        Text(
            text = label.uppercase(),
            style = RutaType.label,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = RutaType.data,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (unit != null) {
                Spacer(Modifier.width(3.dp))
                Text(
                    text = unit,
                    style = RutaType.label,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
        }
    }
}

/**
 * 56dp line separated row. The trailing slot carries a value, chevron
 * or switch. The 1dp line is drawn by the row so lists stay aligned.
 */
@Composable
fun RutaListRow(
    label: String,
    modifier: Modifier = Modifier,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    showDivider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val base = modifier
        .fillMaxWidth()
        .heightIn(min = 56.dp)
    Column(base) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (onClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 24.dp)
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = RutaType.body,
                color = colors.onBackground,
                modifier = Modifier.weight(1f),
            )
            if (value != null) {
                Text(
                    text = value,
                    style = RutaType.data.copy(fontSize = 13.sp, lineHeight = 18.sp),
                    color = colors.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                Spacer(Modifier.width(8.dp))
                trailing()
            }
        }
        if (showDivider) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.outline),
            )
        }
    }
}

/** Ink track when on, paper thumb. The only fully round control besides icons. */
@Composable
fun RutaSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = rememberRutaHaptics()
    Switch(
        checked = checked,
        onCheckedChange = {
            haptics(RutaHaptic.Light)
            onCheckedChange(it)
        },
        modifier = modifier,
        enabled = enabled,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.background,
            checkedTrackColor = colors.onBackground,
            checkedBorderColor = colors.onBackground,
            uncheckedThumbColor = colors.onSurfaceVariant,
            uncheckedTrackColor = Color.Transparent,
            uncheckedBorderColor = colors.outline,
        ),
    )
}

/** 1dp rule with an optional mono section label on the left. */
@Composable
fun RutaRule(
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label.uppercase(),
                style = RutaType.label,
                color = colors.onSurfaceVariant,
            )
            Spacer(Modifier.height(6.dp))
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(colors.outline),
        )
    }
}
