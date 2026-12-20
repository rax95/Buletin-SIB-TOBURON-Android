package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.tr
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Pure scale calculation helper for two-finger pinch-to-resize text gestures.
 */
internal fun computePinchedFontScale(
    currentScale: Float,
    zoomChange: Float,
    minScale: Float,
    maxScale: Float
): Float {
    if (!zoomChange.isFinite() || zoomChange <= 0f) {
        return currentScale.coerceIn(minScale, maxScale)
    }
    return (currentScale * zoomChange).coerceIn(minScale, maxScale)
}

/**
 * Detects two-finger pinch gestures on [PointerEventPass.Initial] without interfering with
 * single-finger scrolling, tapping, long-pressing, or text selection.
 */
fun Modifier.pinchToAdjustTextScale(
    currentScale: Float,
    minScale: Float,
    maxScale: Float,
    enabled: Boolean = true,
    onScaleChange: (Float) -> Unit,
    onScaleCommit: (Float) -> Unit = onScaleChange,
    onPinchStateChange: (Boolean) -> Unit = {}
): Modifier {
    if (!enabled) return this
    return this.composedPinchDetector(
        currentScale = currentScale,
        minScale = minScale,
        maxScale = maxScale,
        onScaleChange = onScaleChange,
        onScaleCommit = onScaleCommit,
        onPinchStateChange = onPinchStateChange
    )
}

private fun Modifier.composedPinchDetector(
    currentScale: Float,
    minScale: Float,
    maxScale: Float,
    onScaleChange: (Float) -> Unit,
    onScaleCommit: (Float) -> Unit,
    onPinchStateChange: (Boolean) -> Unit
): Modifier = composed {
    val latestScale by rememberUpdatedState(currentScale)
    val latestOnScaleChange by rememberUpdatedState(onScaleChange)
    val latestOnScaleCommit by rememberUpdatedState(onScaleCommit)
    val latestOnPinchStateChange by rememberUpdatedState(onPinchStateChange)
    val haptics = LocalHapticFeedback.current

    pointerInput(minScale, maxScale) {
        val activationThreshold = 0.025f
        val frameDeadzone = 0.003f

        awaitEachGesture {
            var isPinching = false
            var pendingZoom = 1f
            var liveScale = latestScale
            var hitBoundaryThisGesture = false

            try {
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    val pressedCount = event.changes.count { it.pressed }
                    if (pressedCount == 0) break

                    if (pressedCount >= 2) {
                        val zoomChange = event.calculateZoom()
                        if (!zoomChange.isFinite() || zoomChange <= 0f) continue

                        if (!isPinching) {
                            liveScale = latestScale
                            pendingZoom *= zoomChange
                            if (abs(pendingZoom - 1f) >= activationThreshold) {
                                isPinching = true
                                latestOnPinchStateChange(true)
                                val next = computePinchedFontScale(
                                    currentScale = liveScale,
                                    zoomChange = pendingZoom,
                                    minScale = minScale,
                                    maxScale = maxScale
                                )
                                pendingZoom = 1f
                                if (abs(next - liveScale) > 0.0005f) {
                                    liveScale = next
                                    latestOnScaleChange(next)
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } else {
                            if (abs(zoomChange - 1f) >= frameDeadzone) {
                                val next = computePinchedFontScale(
                                    currentScale = liveScale,
                                    zoomChange = zoomChange,
                                    minScale = minScale,
                                    maxScale = maxScale
                                )
                                val atBound = (next <= minScale + 0.0005f && zoomChange < 1f) ||
                                    (next >= maxScale - 0.0005f && zoomChange > 1f)
                                if (atBound && !hitBoundaryThisGesture) {
                                    hitBoundaryThisGesture = true
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } else if (!atBound) {
                                    hitBoundaryThisGesture = false
                                }
                                if (abs(next - liveScale) > 0.0005f) {
                                    liveScale = next
                                    latestOnScaleChange(next)
                                }
                            }
                            event.changes.forEach { it.consume() }
                        }
                    } else if (isPinching) {
                        // Consume remaining finger movement/release after exiting a pinch
                        // so lists do not jump or trigger accidental clicks on lift.
                        event.changes.forEach { it.consume() }
                    } else {
                        pendingZoom = 1f
                    }
                }
            } finally {
                if (isPinching) {
                    latestOnPinchStateChange(false)
                    latestOnScaleCommit(liveScale)
                }
            }
        }
    }
}

/**
 * Container that adds two-finger pinch-to-resize text support and shows a transient
 * Material 3 percentage badge (with one-tap reset to 100%) while pinching.
 */
@Composable
fun PinchToZoomTextContainer(
    fontScale: Float,
    minScale: Float,
    maxScale: Float,
    defaultScale: Float = 1.0f,
    onScaleChange: (Float) -> Unit,
    onScaleCommit: (Float) -> Unit = onScaleChange,
    enabled: Boolean = true,
    indicatorTopPadding: Dp = 14.dp,
    indicatorTag: String = "pinch_zoom_scale_indicator",
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    var isPinching by remember { mutableStateOf(false) }
    var showBadge by remember { mutableStateOf(false) }

    LaunchedEffect(isPinching, fontScale) {
        if (isPinching) {
            showBadge = true
        } else if (showBadge) {
            delay(1500L)
            showBadge = false
        }
    }

    val isDefaultScale = abs(fontScale - defaultScale) <= 0.02f
    val percent = (fontScale * 100f).roundToInt()

    Box(
        modifier = modifier.pinchToAdjustTextScale(
            currentScale = fontScale,
            minScale = minScale,
            maxScale = maxScale,
            enabled = enabled,
            onScaleChange = onScaleChange,
            onScaleCommit = onScaleCommit,
            onPinchStateChange = { active ->
                isPinching = active
                if (active) showBadge = true
            }
        )
    ) {
        content()

        AnimatedVisibility(
            visible = showBadge && enabled,
            enter = fadeIn() + scaleIn(initialScale = 0.88f),
            exit = fadeOut() + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = indicatorTopPadding)
        ) {
            val badgeDesc = if (isDefaultScale) {
                tr("Saiz teks $percent%", "Text size $percent%")
            } else {
                tr(
                    "Saiz teks $percent%. Ketik untuk tetapkan semula ke 100%",
                    "Text size $percent%. Tap to reset to 100%"
                )
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .then(
                        if (!isDefaultScale) {
                            Modifier.clickable(
                                role = Role.Button,
                                onClickLabel = tr("Tetapkan semula saiz teks", "Reset text size")
                            ) {
                                onScaleChange(defaultScale)
                                onScaleCommit(defaultScale)
                            }
                        } else {
                            Modifier
                        }
                    )
                    .semantics { contentDescription = badgeDesc }
                    .testTag(indicatorTag)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.92f),
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    shadowElevation = 6.dp,
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.clip(RoundedCornerShape(50))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FormatSize,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.inverseOnSurface,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$percent%",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.inverseOnSurface
                        )
                        if (!isDefaultScale) {
                            Icon(
                                imageVector = Icons.Filled.RestartAlt,
                                contentDescription = tr("Tetapkan semula", "Reset"),
                                tint = MaterialTheme.colorScheme.inversePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
