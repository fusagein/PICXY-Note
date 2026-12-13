package com.picxy.note.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.picxy.note.R
import com.picxy.note.ui.theme.PicxyColors
import kotlin.math.roundToInt

val LocalPicxyHaptics = compositionLocalOf { true }
val LocalPicxyAnimScale = compositionLocalOf { 1.0f }

@Composable
fun ProvidePicxyPrefs(haptics: Boolean, animScale: Float, content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalPicxyHaptics provides haptics,
        LocalPicxyAnimScale provides animScale,
        content = content
    )
}

@Composable
fun TablerIcon(
    @DrawableRes resId: Int,
    tint: Color = PicxyColors.PureWhite,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    Icon(
        painter = painterResource(resId),
        contentDescription = null,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun PicxyIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    filled: Boolean = false,
    enabled: Boolean = true,
    content: @Composable (Color) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalPicxyHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.91f else 1f,
        animationSpec = spring(stiffness = 700f, dampingRatio = 0.72f),
        label = "icon_btn"
    )
    val bg = when {
        !enabled -> PicxyColors.SurfaceDark
        filled -> PicxyColors.PureWhite
        else -> PicxyColors.SurfaceElevated
    }
    val tint = when {
        !enabled -> PicxyColors.TextMuted
        filled -> PicxyColors.PureBlack
        else -> PicxyColors.PureWhite
    }

    Box(
        modifier = modifier
            .scale(scale)
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (filled && enabled) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = null) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        content(tint)
    }
}

@Composable
fun PicxyPillButton(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = true,
    enabled: Boolean = true,
    @DrawableRes iconRes: Int? = null,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalPicxyHaptics.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.75f),
        label = "pill_btn"
    )
    val bg by animateColorAsState(
        targetValue = when {
            !enabled -> PicxyColors.SurfaceDark
            primary -> PicxyColors.PureWhite
            else -> PicxyColors.SurfaceElevated
        },
        animationSpec = tween(160),
        label = "pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = when {
            !enabled -> PicxyColors.TextMuted
            primary -> PicxyColors.PureBlack
            else -> PicxyColors.PureWhite
        },
        animationSpec = tween(160),
        label = "pill_fg"
    )

    Row(
        modifier = modifier
            .scale(scale)
            .height(50.dp)
            .clip(CircleShape)
            .background(bg)
            .border(1.dp, if (primary && enabled) PicxyColors.PureWhite else PicxyColors.Hairline, CircleShape)
            .clickable(enabled = enabled, interactionSource = interactionSource, indication = null) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconRes != null) {
            TablerIcon(iconRes, tint = fg, size = 17.dp)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = fg)
    }
}

@Composable
fun PicxyToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalPicxyHaptics.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) PicxyColors.PureWhite else PicxyColors.SurfaceElevated,
        animationSpec = tween(200),
        label = "toggle_track"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) PicxyColors.PureBlack else PicxyColors.TextSecondary,
        animationSpec = tween(200),
        label = "toggle_thumb"
    )
    val offset by animateDpAsState(
        targetValue = if (checked) 22.dp else 3.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "toggle_off"
    )

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.dp, if (checked) PicxyColors.PureWhite else PicxyColors.SubtleBorder, CircleShape)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = offset)
                .size(22.dp)
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Tactile 4-digit monochrome PIN pad for locking/unlocking private notes.
 */
@Composable
fun PinPadSheetContent(
    title: String,
    subtitle: String,
    errorSignal: Int,
    errorText: String?,
    onPinComplete: (String) -> Unit,
    onCancel: () -> Unit
) {
    var pin by remember(errorSignal) { mutableStateOf("") }
    val shake = remember { Animatable(0f) }
    val haptic = LocalHapticFeedback.current
    val hapticsOn = LocalPicxyHaptics.current

    LaunchedEffect(errorSignal) {
        if (errorSignal > 0) {
            if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            listOf(-18f, 18f, -12f, 12f, -6f, 0f).forEach { target ->
                shake.animateTo(target, tween(38))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(PicxyColors.SurfaceElevated)
                .border(1.dp, PicxyColors.SubtleBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            TablerIcon(R.drawable.ic_tabler_shield_lock, tint = PicxyColors.PureWhite, size = 20.dp)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = PicxyColors.PureWhite)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = errorText ?: subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = if (errorText != null) PicxyColors.PureWhite else PicxyColors.TextSecondary
        )

        Spacer(modifier = Modifier.height(22.dp))

        // 4 PIN Dots
        Row(
            modifier = Modifier.offset { IntOffset(shake.value.roundToInt(), 0) },
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            repeat(4) { idx ->
                val filled = idx < pin.length
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(if (filled) PicxyColors.PureWhite else Color.Transparent)
                        .border(1.5.dp, if (filled) PicxyColors.PureWhite else PicxyColors.SubtleBorder, CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        val rows = listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("CANCEL", "0", "DEL")
        )
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    row.forEach { key ->
                        Box(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(CircleShape)
                                .background(if (key == "CANCEL" || key == "DEL") PicxyColors.SurfaceDark else PicxyColors.SurfaceElevated)
                                .border(1.dp, PicxyColors.Hairline, CircleShape)
                                .clickable {
                                    if (hapticsOn) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    when (key) {
                                        "CANCEL" -> onCancel()
                                        "DEL" -> if (pin.isNotEmpty()) pin = pin.dropLast(1)
                                        else -> if (pin.length < 4) {
                                            pin += key
                                            if (pin.length == 4) {
                                                onPinComplete(pin)
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            when (key) {
                                "CANCEL" -> TablerIcon(R.drawable.ic_tabler_x, tint = PicxyColors.TextSecondary, size = 20.dp)
                                "DEL" -> TablerIcon(R.drawable.ic_tabler_backspace, tint = PicxyColors.TextSecondary, size = 20.dp)
                                else -> Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontWeight = FontWeight.Light,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = PicxyColors.PureWhite
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
