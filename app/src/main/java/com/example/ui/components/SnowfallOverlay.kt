package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalIsDarkTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class SnowflakeParticle(
    val xFraction: Float,
    val yOffsetFraction: Float,
    val radiusDp: Float,
    val speedPerSecond: Float,
    val swayAmplitudeDp: Float,
    val swaySpeed: Float,
    val phaseRad: Float,
    val alpha: Float,
    val isCrystal: Boolean
)

/**
 * Non-interactive, lightweight animated snowfall effect layered across the app
 * when Christmas Theme Mode is enabled.
 */
@Composable
fun SnowfallOverlay(
    enabled: Boolean,
    modifier: Modifier = Modifier
) {
    if (!enabled) return

    val isDark = LocalIsDarkTheme.current
    val particles = remember {
        val rng = Random(20261225)
        List(48) { idx ->
            val largeCrystal = idx % 5 == 0
            SnowflakeParticle(
                xFraction = rng.nextFloat(),
                yOffsetFraction = rng.nextFloat(),
                radiusDp = if (largeCrystal) 3.6f + rng.nextFloat() * 1.8f else 2.0f + rng.nextFloat() * 2.5f,
                speedPerSecond = 0.045f + rng.nextFloat() * 0.065f,
                swayAmplitudeDp = 8f + rng.nextFloat() * 14f,
                swaySpeed = 0.7f + rng.nextFloat() * 1.1f,
                phaseRad = rng.nextFloat() * (2f * PI.toFloat()),
                alpha = if (largeCrystal) 0.72f + rng.nextFloat() * 0.24f else 0.58f + rng.nextFloat() * 0.30f,
                isCrystal = largeCrystal
            )
        }
    }

    val elapsedSecondsState = produceState(initialValue = 0f, key1 = enabled) {
        val startNanos = withFrameNanos { it }
        while (true) {
            withFrameNanos { frameTimeNanos ->
                value = (frameTimeNanos - startNanos) / 1_000_000_000f
            }
        }
    }

    val coreColor = Color.White
    val rimColor = if (isDark) Color(0x66DCEEFF) else Color(0x66437C65)

    Canvas(modifier = modifier.fillMaxSize()) {
        val elapsedSeconds = elapsedSecondsState.value
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        for (flake in particles) {
            val yProgress = (flake.yOffsetFraction + flake.speedPerSecond * elapsedSeconds) % 1.0f
            val y = yProgress * (h + 24.dp.toPx()) - 12.dp.toPx()
            val swayPx = sin(elapsedSeconds * flake.swaySpeed + flake.phaseRad) * flake.swayAmplitudeDp.dp.toPx()
            val rawX = flake.xFraction * w + swayPx
            val x = ((rawX % w) + w) % w
            val r = flake.radiusDp.dp.toPx()
            val center = Offset(x, y)

            // Soft icy halo so white snow stays legible on light snow backgrounds
            drawCircle(
                color = rimColor.copy(alpha = rimColor.alpha * flake.alpha),
                radius = r * 1.45f,
                center = center
            )

            if (flake.isCrystal) {
                val arm = r * 1.25f
                val strokeW = (r * 0.34f).coerceAtLeast(1.2f)
                val flakeColor = coreColor.copy(alpha = flake.alpha)
                for (branch in 0 until 3) {
                    val angle = (branch * PI / 3.0) + elapsedSeconds * 0.25f * if (flake.phaseRad > PI) 1f else -1f
                    val dx = (cos(angle) * arm).toFloat()
                    val dy = (sin(angle) * arm).toFloat()
                    drawLine(
                        color = flakeColor,
                        start = Offset(x - dx, y - dy),
                        end = Offset(x + dx, y + dy),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                drawCircle(
                    color = coreColor.copy(alpha = flake.alpha),
                    radius = r,
                    center = center
                )
            }
        }
    }
}
