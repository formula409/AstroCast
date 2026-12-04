package com.example.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive spatial spring for shape morphing, pill expansion, and card state changes.
 */
object ExpressiveMotion {
    fun <T> spatialSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    fun <T> effectsSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Signature Material 3 Expressive scalloped/clover organic badge shape
 * (inspired by Android 16/17 Pixel Weather & Clock expressive containers).
 */
class ScallopedBadgeShape(
    private val lobes: Int = 10,
    private val amplitudeFraction: Float = 0.065f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = size.minDimension / 2f * (1f - amplitudeFraction)
        val amp = size.minDimension / 2f * amplitudeFraction
        val steps = lobes * 14
        val path = Path()
        for (i in 0..steps) {
            val theta = (2.0 * PI * i / steps) - PI / 2.0
            val r = baseRadius + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return Outline.Generic(path)
    }
}

/**
 * Android 17 / Material 3 Expressive connected list container shape:
 * outer corners are generously rounded (24dp), inner seams are tightly nested (6dp).
 */
fun connectedItemShape(
    index: Int,
    count: Int,
    outerCorner: Dp = 24.dp,
    innerCorner: Dp = 6.dp
): RoundedCornerShape {
    if (count <= 1) return RoundedCornerShape(outerCorner)
    return when (index) {
        0 -> RoundedCornerShape(
            topStart = outerCorner,
            topEnd = outerCorner,
            bottomStart = innerCorner,
            bottomEnd = innerCorner
        )
        count - 1 -> RoundedCornerShape(
            topStart = innerCorner,
            topEnd = innerCorner,
            bottomStart = outerCorner,
            bottomEnd = outerCorner
        )
        else -> RoundedCornerShape(innerCorner)
    }
}

/**
 * Signature Material 3 Expressive wavy progress indicator for atmospheric cloud layers
 * and observing telemetry bars.
 */
@Composable
fun ExpressiveWavyProgressBar(
    progress: Float,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier,
    animated: Boolean = true
) {
    val clamped = progress.coerceIn(0.04f, 1f)
    val phase = if (animated) {
        val transition = rememberInfiniteTransition(label = "m3_wavy_progress")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_phase"
        )
        anim
    } else {
        0f
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        if (size.width <= 2f || size.height <= 2f) return@Canvas
        val strokeW = 3.5.dp.toPx()
        val cy = size.height / 2f
        val startX = strokeW
        val usableW = (size.width - strokeW * 2f).coerceAtLeast(1f)
        val splitX = startX + usableW * clamped

        // Track tail (flat rounded track after active wave)
        if (splitX < startX + usableW - 4.dp.toPx()) {
            drawLine(
                color = trackColor,
                start = Offset(splitX + 4.dp.toPx(), cy),
                end = Offset(startX + usableW, cy),
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )
        }

        // Expressive wavy active segment
        val waveLen = 14.dp.toPx()
        val amp = (size.height * 0.24f).coerceAtMost(2.4.dp.toPx())
        val path = Path()
        val activeW = (splitX - startX).coerceAtLeast(2f)
        val steps = (activeW / 2.5f).toInt().coerceIn(8, 80)
        for (i in 0..steps) {
            val frac = i.toFloat() / steps
            val x = startX + activeW * frac
            val edgeFade = sin(frac * PI).toFloat().coerceIn(0.25f, 1f)
            val y = cy + sin((x / waveLen) * 2.0 * PI + phase).toFloat() * amp * edgeFade
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = activeColor,
            style = Stroke(
                width = strokeW,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}
