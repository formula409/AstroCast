package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.HourlyForecastPoint
import com.example.ui.theme.LocalAstroColors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

private enum class TrendSeriesFilter(val label: String, val tag: String) {
    BOTH("Both", "trend_filter_both"),
    CLOUDS("Clouds", "trend_filter_clouds"),
    TEMP("Temp", "trend_filter_temp")
}

/**
 * Interactive 24-hour dual-axis chart visualizing upcoming Cloud Cover (%) and
 * Temperature (°F/°C) trends natively in Jetpack Compose, with nighttime shading,
 * smooth Bézier curves, tap/drag scrubbing, and Red Light Mode compatibility.
 */
@Composable
fun HourlyTrendsChartCard(
    points: List<HourlyForecastPoint>,
    useFahrenheit: Boolean,
    formatTemp: (Double) -> String,
    modifier: Modifier = Modifier
) {
    val chartPoints = remember(points) { points.take(24) }
    if (chartPoints.size < 2) return

    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val textMeasurer = rememberTextMeasurer()

    var activeFilter by remember { mutableStateOf(TrendSeriesFilter.BOTH) }
    var selectedIndex by remember(chartPoints) {
        // Default to the best upcoming night hour, or index 0
        val bestNightIdx = chartPoints.indices
            .filter { chartPoints[it].isNightHour }
            .maxByOrNull { chartPoints[it].stargazingScore }
            ?: 0
        mutableIntStateOf(bestNightIdx)
    }

    val safeIndex = selectedIndex.coerceIn(0, chartPoints.lastIndex)
    val selectedPoint = chartPoints[safeIndex]

    val displayTemps = remember(chartPoints, useFahrenheit) {
        chartPoints.map { pt ->
            if (useFahrenheit) pt.temperatureC * 9.0 / 5.0 + 32.0 else pt.temperatureC
        }
    }
    val rawMinTemp = remember(displayTemps) { displayTemps.minOrNull() ?: 0.0 }
    val rawMaxTemp = remember(displayTemps) { displayTemps.maxOrNull() ?: 10.0 }
    val paddedMinTemp = remember(rawMinTemp, rawMaxTemp) {
        val span = (rawMaxTemp - rawMinTemp).coerceAtLeast(4.0)
        floor(rawMinTemp - span * 0.18).toFloat()
    }
    val paddedMaxTemp = remember(rawMinTemp, rawMaxTemp) {
        val span = (rawMaxTemp - rawMinTemp).coerceAtLeast(4.0)
        ceil(rawMaxTemp + span * 0.18).toFloat()
    }
    val unitSuffix = if (useFahrenheit) "°F" else "°C"

    val avgClouds = remember(chartPoints) {
        chartPoints.map { it.cloudCoverPercent }.average().roundToInt()
    }
    val bestNightPoint = remember(chartPoints) {
        chartPoints.filter { it.isNightHour }.maxByOrNull { it.stargazingScore }
            ?: chartPoints.maxByOrNull { it.stargazingScore }
            ?: chartPoints.first()
    }

    val showClouds = activeFilter != TrendSeriesFilter.TEMP
    val showTemp = activeFilter != TrendSeriesFilter.CLOUDS

    val chartContentDesc = stringResource(R.string.cd_hourly_trends_chart)
    val axisLabelStyle = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)

    androidx.compose.material3.Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hourly_trends_chart_card"),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            // 1. Expressive Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(astro.cyanAccent.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShowChart,
                            contentDescription = null,
                            tint = astro.cyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Cloud & temp trends",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Expressive Full-Pill Segmented Series Switcher
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceContainerHigh, CircleShape)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrendSeriesFilter.entries.forEach { filter ->
                    val isSelected = activeFilter == filter
                    val pillAccent = when (filter) {
                        TrendSeriesFilter.BOTH -> astro.violetAccent
                        TrendSeriesFilter.CLOUDS -> astro.cyanAccent
                        TrendSeriesFilter.TEMP -> astro.goldAccent
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 40.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) pillAccent.copy(alpha = 0.22f) else Color.Transparent
                            )
                            .clickable { activeFilter = filter }
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                            .testTag(filter.tag),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (filter != TrendSeriesFilter.BOTH) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(pillAccent, CircleShape)
                                )
                            }
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) pillAccent else cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Interactive Scrub Readout Strip
            SelectedHourReadoutStrip(
                point = selectedPoint,
                isNow = safeIndex == 0,
                formatTemp = formatTemp
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 3. Dual-Axis Native Interactive Canvas Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(214.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(cs.surfaceContainerLowest)
                    .padding(horizontal = 6.dp, vertical = 8.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(198.dp)
                        .testTag("hourly_trends_canvas")
                        .semantics { contentDescription = chartContentDesc }
                        .pointerInput(chartPoints.size) {
                            val leftPadPx = 36.dp.toPx()
                            val rightPadPx = 40.dp.toPx()
                            fun updateIndexFromX(x: Float) {
                                val chartW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)
                                val frac = ((x - leftPadPx) / chartW).coerceIn(0f, 1f)
                                selectedIndex = (frac * (chartPoints.size - 1)).roundToInt()
                                    .coerceIn(0, chartPoints.lastIndex)
                            }
                            detectTapGestures { offset ->
                                updateIndexFromX(offset.x)
                            }
                        }
                        .pointerInput(chartPoints.size) {
                            val leftPadPx = 36.dp.toPx()
                            val rightPadPx = 40.dp.toPx()
                            fun updateIndexFromX(x: Float) {
                                val chartW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)
                                val frac = ((x - leftPadPx) / chartW).coerceIn(0f, 1f)
                                selectedIndex = (frac * (chartPoints.size - 1)).roundToInt()
                                    .coerceIn(0, chartPoints.lastIndex)
                            }
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                updateIndexFromX(change.position.x)
                            }
                        }
                ) {
                    if (size.width <= 1f || size.height <= 1f) return@Canvas

                    val leftPad = 36.dp.toPx()
                    val rightPad = 40.dp.toPx()
                    val topPad = 12.dp.toPx()
                    val bottomPad = 26.dp.toPx()

                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)
                    val count = chartPoints.size
                    val stepX = plotW / (count - 1).coerceAtLeast(1)

                    fun xFor(index: Int): Float = leftPad + index * stepX
                    fun yForCloud(cloudPct: Int): Float {
                        val norm = (cloudPct.coerceIn(0, 100) / 100f)
                        return topPad + plotH * (1f - norm)
                    }
                    fun yForTemp(tempDisplay: Double): Float {
                        val range = (paddedMaxTemp - paddedMinTemp).coerceAtLeast(1f)
                        val norm = ((tempDisplay.toFloat() - paddedMinTemp) / range).coerceIn(0f, 1f)
                        return topPad + plotH * (1f - norm)
                    }

                    // A. Subtle Nighttime Window Shading Bands
                    val nightBandColor = astro.violetAccent.copy(alpha = if (astro.isNightVision) 0.08f else 0.10f)
                    for (i in chartPoints.indices) {
                        if (chartPoints[i].isNightHour) {
                            val bandStart = (xFor(i) - stepX * 0.5f).coerceAtLeast(leftPad)
                            val bandEnd = (xFor(i) + stepX * 0.5f).coerceAtMost(leftPad + plotW)
                            drawRect(
                                color = nightBandColor,
                                topLeft = Offset(bandStart, topPad),
                                size = Size((bandEnd - bandStart).coerceAtLeast(0f), plotH)
                            )
                        }
                    }

                    // B. Horizontal Reference Gridlines (0%, 50%, 100%)
                    val gridColor = astro.cardBorder.copy(alpha = 0.65f)
                    val dashedEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
                    listOf(0, 50, 100).forEach { pct ->
                        val y = yForCloud(pct)
                        drawLine(
                            color = gridColor,
                            start = Offset(leftPad, y),
                            end = Offset(leftPad + plotW, y),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = if (pct == 0) null else dashedEffect
                        )
                    }

                    // C. Left Y-Axis Labels (Cloud Cover %)
                    if (showClouds) {
                        val cloudLabelColor = astro.cyanAccent.copy(alpha = 0.88f)
                        listOf(100, 50, 0).forEach { pct ->
                            val measured = textMeasurer.measure(
                                text = "$pct%",
                                style = axisLabelStyle.copy(color = cloudLabelColor)
                            )
                            val maxY = (size.height - bottomPad - measured.size.height).coerceAtLeast(0f)
                            val y = (yForCloud(pct) - measured.size.height / 2f).coerceIn(0f, maxY)
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset((leftPad - measured.size.width - 6.dp.toPx()).coerceAtLeast(0f), y)
                            )
                        }
                    }

                    // D. Right Y-Axis Labels (Temperature °F / °C)
                    if (showTemp) {
                        val tempLabelColor = astro.goldAccent.copy(alpha = 0.92f)
                        val midTemp = (paddedMinTemp + paddedMaxTemp) / 2f
                        listOf(paddedMaxTemp, midTemp, paddedMinTemp).forEachIndexed { idx, tVal ->
                            val yFrac = when (idx) {
                                0 -> 0f
                                1 -> 0.5f
                                else -> 1f
                            }
                            val label = "${tVal.roundToInt()}°"
                            val measured = textMeasurer.measure(
                                text = label,
                                style = axisLabelStyle.copy(color = tempLabelColor)
                            )
                            val maxY = (size.height - bottomPad - measured.size.height).coerceAtLeast(0f)
                            val y = (topPad + plotH * yFrac - measured.size.height / 2f).coerceIn(0f, maxY)
                            val xPos = (leftPad + plotW + 6.dp.toPx())
                                .coerceAtMost((size.width - measured.size.width).coerceAtLeast(0f))
                            drawText(
                                textLayoutResult = measured,
                                topLeft = Offset(xPos, y)
                            )
                        }
                    }

                    // E. X-Axis 12-Hour Standard Time Labels
                    val tickStep = when {
                        count >= 20 -> 4
                        count >= 12 -> 3
                        else -> 2
                    }
                    val tickIndices = buildList {
                        var i = 0
                        while (i < count) {
                            add(i)
                            i += tickStep
                        }
                        if (last() != count - 1 && (count - 1 - last()) >= 2) {
                            add(count - 1)
                        }
                    }
                    tickIndices.forEach { idx ->
                        val label = if (idx == 0) "Now" else chartPoints[idx].hourLabel
                        val measured = textMeasurer.measure(
                            text = label,
                            style = axisLabelStyle.copy(
                                color = if (idx == safeIndex) cs.onSurface else cs.onSurfaceVariant,
                                fontWeight = if (idx == safeIndex) FontWeight.Bold else FontWeight.Normal
                            )
                        )
                        val minX = (leftPad - 6f).coerceAtLeast(0f)
                        val maxX = (size.width - measured.size.width - 2f).coerceAtLeast(minX)
                        val rawX = xFor(idx) - measured.size.width / 2f
                        val clampedX = rawX.coerceIn(minX, maxX)
                        val yPos = (topPad + plotH + 8.dp.toPx())
                            .coerceAtMost((size.height - measured.size.height).coerceAtLeast(0f))
                        drawText(
                            textLayoutResult = measured,
                            topLeft = Offset(clampedX, yPos)
                        )
                    }

                    // F. Cloud Cover Smooth Area + Line Curve
                    if (showClouds) {
                        val cloudOffsets = chartPoints.mapIndexed { i, pt ->
                            Offset(xFor(i), yForCloud(pt.cloudCoverPercent))
                        }
                        val cloudStrokePath = buildSmoothBezierPath(cloudOffsets)
                        val cloudFillPath = Path().apply {
                            addPath(cloudStrokePath)
                            lineTo(cloudOffsets.last().x, topPad + plotH)
                            lineTo(cloudOffsets.first().x, topPad + plotH)
                            close()
                        }

                        drawPath(
                            path = cloudFillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    astro.cyanAccent.copy(alpha = 0.34f),
                                    astro.cyanAccent.copy(alpha = 0.04f)
                                ),
                                startY = topPad,
                                endY = topPad + plotH
                            )
                        )
                        drawPath(
                            path = cloudStrokePath,
                            color = astro.cyanAccent,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // G. Temperature Smooth Glowing Trend Line
                    if (showTemp) {
                        val tempOffsets = displayTemps.mapIndexed { i, t ->
                            Offset(xFor(i), yForTemp(t))
                        }
                        val tempPath = buildSmoothBezierPath(tempOffsets)
                        // Soft outer glow
                        drawPath(
                            path = tempPath,
                            color = astro.goldAccent.copy(alpha = 0.26f),
                            style = Stroke(
                                width = 6.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                        // Core bright line
                        drawPath(
                            path = tempPath,
                            color = astro.goldAccent,
                            style = Stroke(
                                width = 2.8.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // H. Active Scrub Crosshair & Data Markers
                    val selX = xFor(safeIndex)
                    drawLine(
                        color = cs.onSurface.copy(alpha = 0.45f),
                        start = Offset(selX, topPad),
                        end = Offset(selX, topPad + plotH),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                    )

                    if (showClouds) {
                        val cY = yForCloud(selectedPoint.cloudCoverPercent)
                        drawCircle(
                            color = astro.cyanAccent.copy(alpha = 0.28f),
                            radius = 9.dp.toPx(),
                            center = Offset(selX, cY)
                        )
                        drawCircle(
                            color = cs.background,
                            radius = 5.dp.toPx(),
                            center = Offset(selX, cY)
                        )
                        drawCircle(
                            color = astro.cyanAccent,
                            radius = 3.5.dp.toPx(),
                            center = Offset(selX, cY)
                        )
                    }

                    if (showTemp) {
                        val tY = yForTemp(displayTemps[safeIndex])
                        drawCircle(
                            color = astro.goldAccent.copy(alpha = 0.30f),
                            radius = 9.dp.toPx(),
                            center = Offset(selX, tY)
                        )
                        drawCircle(
                            color = cs.background,
                            radius = 5.dp.toPx(),
                            center = Offset(selX, tY)
                        )
                        drawCircle(
                            color = astro.goldAccent,
                            radius = 3.5.dp.toPx(),
                            center = Offset(selX, tY)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Legend + Interaction Hint
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(color = astro.cyanAccent, label = "Cloud %")
                    LegendDot(color = astro.goldAccent, label = "Temp ($unitSuffix)")
                    LegendDot(color = astro.violetAccent.copy(alpha = 0.45f), label = "Night")
                }
                Text(
                    text = "Drag to inspect",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. 24-Hour Summary Footer Pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrendSummaryPill(
                    label = "BEST NIGHT HR",
                    value = "${bestNightPoint.hourLabel} · ${bestNightPoint.cloudCoverPercent}%",
                    accent = astro.statusPrime,
                    modifier = Modifier.weight(1.15f)
                )
                TrendSummaryPill(
                    label = "24H AVG CLOUD",
                    value = "$avgClouds%",
                    accent = astro.cyanAccent,
                    modifier = Modifier.weight(0.85f)
                )
                TrendSummaryPill(
                    label = "TEMP RANGE",
                    value = "${rawMinTemp.roundToInt()}°–${rawMaxTemp.roundToInt()}$unitSuffix",
                    accent = astro.goldAccent,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SelectedHourReadoutStrip(
    point: HourlyForecastPoint,
    isNow: Boolean,
    formatTemp: (Double) -> String
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val scoreColor = when {
        point.stargazingScore >= 75 -> astro.statusPrime
        point.stargazingScore >= 50 -> astro.statusFair
        else -> astro.statusPoor
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(cs.surfaceContainerHigh, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (point.isNightHour) Icons.Rounded.DarkMode else Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = if (point.isNightHour) astro.violetAccent else astro.goldAccent,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = if (isNow) "${point.hourLabel} (Now)" else point.hourLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = cs.onSurface
                )
                Text(
                    text = if (point.isNightHour) "Night Sky" else "Daylight",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${point.cloudCoverPercent}%",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = astro.cyanAccent
                )
                Text(
                    text = "Clouds",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatTemp(point.temperatureC),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = astro.goldAccent
                )
                Text(
                    text = "Temp",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${point.windSpeedMph.roundToInt()} mph",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = "Wind",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
            Box(
                modifier = Modifier
                    .background(scoreColor.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${point.stargazingScore}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = scoreColor
                )
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    val cs = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(color, CircleShape)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = cs.onSurfaceVariant
        )
    }
}

@Composable
private fun TrendSummaryPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .background(cs.surfaceContainerHigh, RoundedCornerShape(18.dp))
            .padding(horizontal = 11.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun buildSmoothBezierPath(points: List<Offset>): Path {
    val path = Path()
    if (points.isEmpty()) return path
    path.moveTo(points.first().x, points.first().y)
    if (points.size == 1) return path
    for (i in 0 until points.lastIndex) {
        val p0 = points[i]
        val p1 = points[i + 1]
        val midX = (p0.x + p1.x) / 2f
        path.cubicTo(
            midX, p0.y,
            midX, p1.y,
            p1.x, p1.y
        )
    }
    return path
}
