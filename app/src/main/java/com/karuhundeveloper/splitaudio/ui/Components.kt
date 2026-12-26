package com.karuhundeveloper.splitaudio.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.karuhundeveloper.splitaudio.R
import com.karuhundeveloper.splitaudio.engine.InputTarget
import com.karuhundeveloper.splitaudio.engine.OutputTarget
import com.karuhundeveloper.splitaudio.ui.theme.SplitAudioThemeTokens
import kotlin.math.roundToInt

/**
 * SplitAudio brand mark: matte graphite studio mixer tile with two bold fader tracks.
 * Left Signal Crimson fader rides high (Music / Bluetooth); right matte white fader sits low (Social / Speaker).
 */
@Composable
fun SplitAudioMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Matte charcoal hardware chassis
        drawRoundRect(
            color = Color(0xFF141416),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f),
        )

        val slotColor = Color(0xFF2E2E34)
        val crimson = Color(0xFFC81E1E)
        val white = Color(0xFFF5F5F4)
        val rightFill = Color(0xFF7B7B84)
        val darkLine = Color(0xFF141416)

        val trackW = w * 0.11f
        val trackTop = h * 0.19f
        val trackH = h * 0.62f
        val trackR = CornerRadius(trackW / 2f, trackW / 2f)

        val leftX = w * 0.34f
        val rightX = w * 0.66f

        // Recessed mixer slots
        drawRoundRect(
            color = slotColor,
            topLeft = Offset(leftX - trackW / 2f, trackTop),
            size = Size(trackW, trackH),
            cornerRadius = trackR,
        )
        drawRoundRect(
            color = slotColor,
            topLeft = Offset(rightX - trackW / 2f, trackTop),
            size = Size(trackW, trackH),
            cornerRadius = trackR,
        )

        // Lower filled track segments (indicating opposing levels)
        val leftKnobCenterY = h * 0.39f
        val rightKnobCenterY = h * 0.62f
        drawRoundRect(
            color = crimson,
            topLeft = Offset(leftX - trackW / 2f, leftKnobCenterY),
            size = Size(trackW, (trackTop + trackH) - leftKnobCenterY),
            cornerRadius = trackR,
        )
        drawRoundRect(
            color = rightFill,
            topLeft = Offset(rightX - trackW / 2f, rightKnobCenterY),
            size = Size(trackW, (trackTop + trackH) - rightKnobCenterY),
            cornerRadius = trackR,
        )

        // Hardware fader caps
        val capW = w * 0.26f
        val capH = h * 0.18f
        val capR = CornerRadius(w * 0.045f, w * 0.045f)

        drawRoundRect(
            color = crimson,
            topLeft = Offset(leftX - capW / 2f, leftKnobCenterY - capH / 2f),
            size = Size(capW, capH),
            cornerRadius = capR,
        )
        drawLine(
            color = white,
            start = Offset(leftX - capW * 0.30f, leftKnobCenterY),
            end = Offset(leftX + capW * 0.30f, leftKnobCenterY),
            strokeWidth = h * 0.025f,
            cap = StrokeCap.Round,
        )

        drawRoundRect(
            color = white,
            topLeft = Offset(rightX - capW / 2f, rightKnobCenterY - capH / 2f),
            size = Size(capW, capH),
            cornerRadius = capR,
        )
        drawLine(
            color = darkLine,
            start = Offset(rightX - capW * 0.30f, rightKnobCenterY),
            end = Offset(rightX + capW * 0.30f, rightKnobCenterY),
            strokeWidth = h * 0.025f,
            cap = StrokeCap.Round,
        )
    }
}

/** 4-option segmented pill for choosing preferred mic input (Auto / Phone / Headset / BT). */
@Composable
fun InputSegmentedPill(
    selected: InputTarget,
    onSelect: (InputTarget) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = SplitAudioThemeTokens.palette
    val items = InputTarget.entries
    val selectedIndex = items.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.surfaceMuted)
            .padding(4.dp),
    ) {
        val segWidth = maxWidth / items.size
        val thumbOffset by animateDpAsState(
            targetValue = segWidth * selectedIndex,
            animationSpec = spring(stiffness = 520f, dampingRatio = 0.88f),
            label = "inputThumb",
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(thumbOffset.toPx().roundToInt(), 0) }
                .fillMaxHeight()
                .fillMaxWidth(1f / items.size)
                .shadow(elevation = 1.dp, shape = RoundedCornerShape(10.dp))
                .clip(RoundedCornerShape(10.dp))
                .background(palette.surface),
        )

        Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
            items.forEach { target ->
                val isSelected = target == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) palette.text else palette.muted,
                    label = "inputLabelColor",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onSelect(target) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = inputTargetLabel(target),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
fun inputTargetLabel(target: InputTarget): String = when (target) {
    InputTarget.AUTO -> stringResource(R.string.input_auto)
    InputTarget.PHONE_MIC -> stringResource(R.string.input_phone)
    InputTarget.WIRED_HEADSET -> stringResource(R.string.input_headset)
    InputTarget.BLUETOOTH_SCO -> stringResource(R.string.input_bluetooth)
}

@Composable
fun outputTargetLabel(target: OutputTarget): String = when (target) {
    OutputTarget.SYSTEM -> stringResource(R.string.output_system)
    OutputTarget.BLUETOOTH -> stringResource(R.string.output_bluetooth)
    OutputTarget.SPEAKER -> stringResource(R.string.output_speaker)
    OutputTarget.WIRED_USB -> stringResource(R.string.output_wired)
}

/** Real segmented level meter driven exclusively by live PCM-16 RMS readings. */
@Composable
fun RmsMeterBar(
    normalizedLevel: Float,
    modifier: Modifier = Modifier,
    segments: Int = 24,
) {
    val palette = SplitAudioThemeTokens.palette
    val activeCount = (normalizedLevel.coerceIn(0f, 1f) * segments).roundToInt()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(14.dp),
    ) {
        val gap = 3.dp.toPx()
        val totalGap = gap * (segments - 1)
        val segW = (size.width - totalGap) / segments
        val h = size.height

        for (i in 0 until segments) {
            val active = i < activeCount
            val color = when {
                !active -> palette.surfaceMuted
                i >= segments - 4 -> palette.accent
                i >= segments - 8 -> palette.warningText
                else -> palette.text
            }
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (segW + gap), 0f),
                size = Size(maxOf(1f, segW), h),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
            )
        }
    }
}

/** Functional status label (never used decoratively). */
@Composable
fun StatusTag(
    text: String,
    backgroundColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = backgroundColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}
