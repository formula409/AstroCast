package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.astronomy.AstronomyEngine
import com.example.data.astronomy.MoonPhaseType
import com.example.data.model.MoonPhaseInfo
import com.example.data.model.SunTwilightInfo
import com.example.ui.theme.LocalAstroColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Crisp vector-style icon representing each of the 8 [MoonPhaseType] phases,
 * fully compatible with Observatory Dark and Red Light night-vision palettes.
 */
@Composable
fun MoonPhaseIcon(
    phaseType: MoonPhaseType,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    litTint: Color = LocalAstroColors.current.goldAccent,
    shadowTint: Color = MaterialTheme.colorScheme.background
) {
    val rimColor = litTint.copy(alpha = 0.85f)
    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "${phaseType.displayName} icon"
            }
    ) {
        val r = this.size.minDimension / 2f * 0.86f
        val cx = this.size.width / 2f
        val cy = this.size.height / 2f

        // Base unlit lunar disc
        drawCircle(color = shadowTint, radius = r, center = Offset(cx, cy))

        when (phaseType) {
            MoonPhaseType.NEW_MOON -> {
                // Dark disc with crisp lunar rim
            }
            MoonPhaseType.FULL_MOON -> {
                drawCircle(color = litTint, radius = r, center = Offset(cx, cy))
            }
            else -> {
                val fraction = phaseType.canonicalFraction
                val waxing = fraction <= 0.5
                val terminatorScale = cos(fraction * 2.0 * PI).toFloat()
                val steps = 32
                val path = Path()
                if (waxing) {
                    for (i in 0..steps) {
                        val theta = -PI / 2.0 + (PI * i / steps)
                        val x = cx + r * cos(theta).toFloat()
                        val y = cy + r * sin(theta).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    for (i in steps downTo 0) {
                        val theta = -PI / 2.0 + (PI * i / steps)
                        val x = cx + r * terminatorScale * cos(theta).toFloat()
                        val y = cy + r * sin(theta).toFloat()
                        path.lineTo(x, y)
                    }
                } else {
                    for (i in 0..steps) {
                        val theta = -PI / 2.0 + (PI * i / steps)
                        val x = cx - r * cos(theta).toFloat()
                        val y = cy + r * sin(theta).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    for (i in steps downTo 0) {
                        val theta = -PI / 2.0 + (PI * i / steps)
                        val x = cx - r * terminatorScale * cos(theta).toFloat()
                        val y = cy + r * sin(theta).toFloat()
                        path.lineTo(x, y)
                    }
                }
                path.close()
                drawPath(path = path, color = litTint)
            }
        }

        drawCircle(
            color = rimColor,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = (r * 0.14f).coerceAtLeast(1.dp.toPx()))
        )
    }
}

@Composable
fun MoonPhaseCanvas(
    phaseFraction: Double,
    modifier: Modifier = Modifier
) {
    val astroColors = LocalAstroColors.current
    val litColor = if (astroColors.isNightVision) astroColors.goldAccent else Color(0xFFF6E3B4)
    val shadowColor = if (astroColors.isNightVision) Color(0xFF1C0606) else Color(0xFF0D1426)
    val rimColor = astroColors.goldAccent.copy(alpha = 0.45f)

    Canvas(
        modifier = modifier.semantics {
            contentDescription = "Lunar phase visualization"
        }
    ) {
        val r = size.minDimension / 2f * 0.88f
        val cx = size.width / 2f
        val cy = size.height / 2f

        // Subtle atmospheric lunar halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(litColor.copy(alpha = 0.22f), Color.Transparent),
                center = Offset(cx, cy),
                radius = r * 1.28f
            ),
            radius = r * 1.28f,
            center = Offset(cx, cy)
        )

        // Base unlit disk
        drawCircle(color = shadowColor, radius = r, center = Offset(cx, cy))

        // Draw illuminated portion accurately using limb + terminator curve
        val waxing = phaseFraction <= 0.5
        val terminatorScale = cos(phaseFraction * 2.0 * PI).toFloat() // +1 new, 0 quarter, -1 full

        val path = Path()
        val steps = 48
        if (waxing) {
            // Right semicircular limb from top (-90°) to bottom (+90°)
            for (i in 0..steps) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = cx + r * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            // Terminator curve back from bottom to top
            for (i in steps downTo 0) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = cx + r * terminatorScale * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                path.lineTo(x, y)
            }
        } else {
            // Left semicircular limb from top to bottom
            for (i in 0..steps) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = cx - r * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            // Terminator curve back from bottom to top
            for (i in steps downTo 0) {
                val theta = -PI / 2.0 + (PI * i / steps)
                val x = cx - r * terminatorScale * cos(theta).toFloat()
                val y = cy + r * sin(theta).toFloat()
                path.lineTo(x, y)
            }
        }
        path.close()
        drawPath(path = path, color = litColor)

        // Subtle crater / maria shading circles clipped visually inside disk
        drawCircle(
            color = shadowColor.copy(alpha = 0.14f),
            radius = r * 0.22f,
            center = Offset(cx - r * 0.2f, cy - r * 0.18f)
        )
        drawCircle(
            color = shadowColor.copy(alpha = 0.12f),
            radius = r * 0.16f,
            center = Offset(cx + r * 0.25f, cy + r * 0.12f)
        )
        drawCircle(
            color = shadowColor.copy(alpha = 0.10f),
            radius = r * 0.12f,
            center = Offset(cx + r * 0.08f, cy - r * 0.34f)
        )

        // Fine lunar rim ring
        drawCircle(
            color = rimColor,
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5.dp.toPx())
        )
    }
}

@Composable
fun MoonPhaseCard(
    moonInfo: MoonPhaseInfo,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(astro.goldAccent.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    MoonPhaseIcon(
                        phaseType = moonInfo.phaseType,
                        size = 18.dp,
                        litTint = astro.goldAccent
                    )
                }
                Text(
                    text = "Lunar phase & glare",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MoonPhaseCanvas(
                    phaseFraction = moonInfo.phaseFraction,
                    modifier = Modifier.size(84.dp)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = moonInfo.phaseName,
                        style = MaterialTheme.typography.titleLarge,
                        color = cs.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = "${moonInfo.illuminationPercent}% Lit",
                            style = MaterialTheme.typography.labelMedium,
                            color = astro.goldAccent
                        )
                        Text(
                            text = "Age %.1fd".format(moonInfo.ageDays),
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    val altText = if (moonInfo.altitudeDeg >= 0) {
                        "Up at ${moonInfo.altitudeDeg.toInt()}° ${AstronomyEngine.cardinalShort(moonInfo.azimuthDeg)}"
                    } else {
                        "Below horizon (${moonInfo.altitudeDeg.toInt()}°)"
                    }
                    Text(
                        text = altText,
                        style = MaterialTheme.typography.labelMedium,
                        color = astro.cyanAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceContainerHigh, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = moonInfo.deepSkyImpact,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Next New Moon: in ${moonInfo.nextNewMoonDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = "Next Full: in ${moonInfo.nextFullMoonDays}d",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 8-phase lunar cycle pill strip highlighting current phase
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceContainerLowest, androidx.compose.foundation.shape.CircleShape)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MoonPhaseType.entries.forEach { phase ->
                    val isCurrent = phase == moonInfo.phaseType
                    Box(
                        modifier = Modifier
                            .background(
                                if (isCurrent) astro.goldAccent.copy(alpha = 0.22f) else Color.Transparent,
                                androidx.compose.foundation.shape.CircleShape
                            )
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        MoonPhaseIcon(
                            phaseType = phase,
                            size = if (isCurrent) 22.dp else 16.dp,
                            litTint = if (isCurrent) astro.goldAccent else cs.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SunAndDarkWindowCard(
    sunInfo: SunTwilightInfo,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(astro.goldAccent.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WbTwilight,
                            contentDescription = null,
                            tint = astro.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Twilight & darkness",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            color = astro.violetAccent.copy(alpha = 0.16f),
                            shape = androidx.compose.foundation.shape.CircleShape
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "%.1fh dark".format(sunInfo.darkWindowHours),
                        style = MaterialTheme.typography.labelMedium,
                        color = astro.violetAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Twilight Night Arc Visualization
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                val horizonY = size.height * 0.72f
                // Horizon baseline
                drawLine(
                    color = astro.cardBorder,
                    start = Offset(0f, horizonY),
                    end = Offset(size.width, horizonY),
                    strokeWidth = 1.5.dp.toPx()
                )
                // Night depression arc (Sunset -> Astro Dusk -> Midnight -> Astro Dawn -> Sunrise)
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            astro.goldAccent,
                            astro.violetAccent,
                            astro.cyanAccent,
                            astro.violetAccent,
                            astro.goldAccent
                        )
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(size.width * 0.08f, 10.dp.toPx()),
                    size = Size(size.width * 0.84f, (horizonY - 10.dp.toPx()) * 2f),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                )
                // Sunset & Sunrise horizon dots
                drawCircle(
                    color = astro.goldAccent,
                    radius = 5.dp.toPx(),
                    center = Offset(size.width * 0.08f, horizonY)
                )
                drawCircle(
                    color = astro.goldAccent,
                    radius = 5.dp.toPx(),
                    center = Offset(size.width * 0.92f, horizonY)
                )
                // Zenith midnight star dot
                drawCircle(
                    color = astro.cyanAccent,
                    radius = 4.dp.toPx(),
                    center = Offset(size.width * 0.5f, 10.dp.toPx())
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SunTimeColumn("Sunset", sunInfo.sunsetTime, astro.goldAccent, Alignment.Start)
                SunTimeColumn("Astro Dusk", sunInfo.astronomicalDusk, astro.violetAccent, Alignment.CenterHorizontally)
                SunTimeColumn("Astro Dawn", sunInfo.astronomicalDawn, astro.cyanAccent, Alignment.CenterHorizontally)
                SunTimeColumn("Sunrise", sunInfo.sunriseTime, astro.goldAccent, Alignment.End)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceContainerHigh, RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = astro.cyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (sunInfo.isCurrentlyNight) "Nighttime observing active" else "Daylight · Solar alt ${sunInfo.sunAltitudeDeg.toInt()}°",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurface
                    )
                }
                Text(
                    text = "Civil dusk ${sunInfo.civilDusk}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SunTimeColumn(
    label: String,
    value: String,
    accent: Color,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = accent
        )
    }
}
