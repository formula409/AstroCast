package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CelestialObject
import com.example.data.model.MoonPhaseInfo
import com.example.data.model.ObservingLocation
import com.example.data.model.SkyCompassReading
import com.example.ui.theme.LocalAstroColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Image-backed visual Sky Direction & Latitude/Longitude Compass Card.
 * Combines our custom celestial astrolabe artwork with a real-time polar sky dome
 * showing cardinal directions, live viewing cone, visible planets, moon bearing, and Lat/Lon.
 */
@Composable
fun SkyDirectionCompassCard(
    location: ObservingLocation,
    lstLabel: String,
    compass: SkyCompassReading,
    moonInfo: MoonPhaseInfo,
    planets: List<CelestialObject>,
    onOpen3DSkyMap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val (latDms, lonDms) = location.formattedDms()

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
                            .background(astro.cyanAccent.copy(alpha = 0.16f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Explore,
                            contentDescription = null,
                            tint = astro.cyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = "Sky orientation",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                }

                Box(
                    modifier = Modifier
                        .background(
                            (if (compass.isSensorLive) astro.statusPrime else cs.onSurfaceVariant).copy(alpha = 0.14f),
                            CircleShape
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (compass.isSensorLive) "Live compass" else "Polar dome",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (compass.isSensorLive) astro.statusPrime else cs.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Visual Image + Interactive Polar Sky Direction Compass
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.18f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (astro.isNightVision) cs.background else Color(0xFF070C1B)),
                contentAlignment = Alignment.Center
            ) {
                // Generated celestial astrolabe background illustration
                val redFilter = if (astro.isNightVision) {
                    ColorFilter.colorMatrix(
                        ColorMatrix(
                            floatArrayOf(
                                0.65f, 0.35f, 0.15f, 0f, 0f,
                                0f, 0f, 0f, 0f, 0f,
                                0f, 0f, 0f, 0f, 0f,
                                0f, 0f, 0f, 1f, 0f
                            )
                        )
                    )
                } else null

                Image(
                    painter = painterResource(id = R.drawable.img_sky_compass_art_1795744897845),
                    contentDescription = stringResource(R.string.cd_compass_art),
                    contentScale = ContentScale.Crop,
                    colorFilter = redFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(0.38f)
                )

                // Dark vignette so plotted celestial markers pop cleanly
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    cs.background.copy(alpha = 0.72f)
                                )
                            )
                        )
                )

                // Live Polar Sky Dome Overlay (Azimuth = angle, Altitude = radial distance from edge to Zenith)
                Canvas(modifier = Modifier.fillMaxSize().padding(18.dp)) {
                    val radius = size.minDimension / 2f * 0.86f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Altitude rings: Horizon (0°), 30°, 60°
                    listOf(1.0f, 0.66f, 0.33f).forEachIndexed { idx, factor ->
                        drawCircle(
                            color = astro.cyanAccent.copy(alpha = if (idx == 0) 0.45f else 0.18f),
                            radius = radius * factor,
                            center = center,
                            style = Stroke(width = if (idx == 0) 1.5.dp.toPx() else 1.dp.toPx())
                        )
                    }

                    // N-S and E-W crosshairs
                    drawLine(
                        color = astro.cyanAccent.copy(alpha = 0.22f),
                        start = Offset(center.x, center.y - radius),
                        end = Offset(center.x, center.y + radius),
                        strokeWidth = 1.dp.toPx()
                    )
                    drawLine(
                        color = astro.cyanAccent.copy(alpha = 0.22f),
                        start = Offset(center.x - radius, center.y),
                        end = Offset(center.x + radius, center.y),
                        strokeWidth = 1.dp.toPx()
                    )

                    // Live Viewing Direction Cone (centered at compass.azimuthDeg)
                    val headingRad = (compass.azimuthDeg - 90f) * (PI / 180.0)
                    val spreadRad = 22.0 * (PI / 180.0)
                    val conePath = Path().apply {
                        moveTo(center.x, center.y)
                        lineTo(
                            center.x + (radius * cos(headingRad - spreadRad)).toFloat(),
                            center.y + (radius * sin(headingRad - spreadRad)).toFloat()
                        )
                        lineTo(
                            center.x + (radius * cos(headingRad + spreadRad)).toFloat(),
                            center.y + (radius * sin(headingRad + spreadRad)).toFloat()
                        )
                        close()
                    }
                    drawPath(
                        path = conePath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                astro.cyanAccent.copy(alpha = 0.32f),
                                astro.cyanAccent.copy(alpha = 0.04f)
                            ),
                            center = center,
                            radius = radius
                        )
                    )

                    // Heading pointer needle
                    val needleEnd = Offset(
                        center.x + (radius * cos(headingRad)).toFloat(),
                        center.y + (radius * sin(headingRad)).toFloat()
                    )
                    drawLine(
                        color = astro.cyanAccent,
                        start = center,
                        end = needleEnd,
                        strokeWidth = 2.dp.toPx()
                    )
                    drawCircle(color = astro.cyanAccent, radius = 4.dp.toPx(), center = needleEnd)

                    // Plot visible planets radially on sky dome
                    planets.filter { it.isAboveHorizon }.forEach { planet ->
                        val rNorm = ((90.0 - planet.altitudeDeg.coerceIn(0.0, 90.0)) / 90.0).toFloat()
                        val angleRad = (planet.azimuthDeg - 90.0) * (PI / 180.0)
                        val px = center.x + (radius * rNorm * cos(angleRad)).toFloat()
                        val py = center.y + (radius * rNorm * sin(angleRad)).toFloat()
                        val dotColor = if (astro.isNightVision) astro.goldAccent else planet.spectralColor
                        drawCircle(color = dotColor.copy(alpha = 0.30f), radius = 8.dp.toPx(), center = Offset(px, py))
                        drawCircle(color = dotColor, radius = 3.8.dp.toPx(), center = Offset(px, py))
                    }

                    // Plot Moon if above horizon
                    if (moonInfo.altitudeDeg >= 0.0) {
                        val rNorm = ((90.0 - moonInfo.altitudeDeg.coerceIn(0.0, 90.0)) / 90.0).toFloat()
                        val angleRad = (moonInfo.azimuthDeg - 90.0) * (PI / 180.0)
                        val mx = center.x + (radius * rNorm * cos(angleRad)).toFloat()
                        val my = center.y + (radius * rNorm * sin(angleRad)).toFloat()
                        drawCircle(color = astro.goldAccent.copy(alpha = 0.28f), radius = 11.dp.toPx(), center = Offset(mx, my))
                        drawCircle(color = astro.goldAccent, radius = 5.5.dp.toPx(), center = Offset(mx, my))
                    }

                    // Zenith center mark
                    drawCircle(color = cs.onSurface, radius = 2.5.dp.toPx(), center = center)
                }

                // Cardinal Labels overlaid cleanly around the compass perimeter
                Text(
                    text = "N",
                    style = MaterialTheme.typography.labelLarge,
                    color = astro.goldAccent,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 6.dp)
                )
                Text(
                    text = "S",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp)
                )
                Text(
                    text = "W",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 10.dp)
                )
                Text(
                    text = "E",
                    style = MaterialTheme.typography.labelLarge,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 10.dp)
                )

                // Heading Pill overlay (top-left)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .background(cs.background.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${compass.azimuthDeg.toInt()}° ${compass.cardinalLabel}",
                        style = MaterialTheme.typography.labelMedium,
                        color = astro.cyanAccent
                    )
                }

                // Zenith legend (bottom-right)
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .background(cs.background.copy(alpha = 0.78f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "LST $lstLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = astro.goldAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Latitude & Longitude Telemetry Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cs.surfaceContainerHigh, RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Latitude",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "%.4f°".format(location.latitude),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = latDms,
                        style = MaterialTheme.typography.labelSmall,
                        color = astro.cyanAccent
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Longitude",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                    Text(
                        text = "%.4f°".format(location.longitude),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = lonDms,
                        style = MaterialTheme.typography.labelSmall,
                        color = astro.cyanAccent
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            FilledTonalButton(
                onClick = onOpen3DSkyMap,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("open_3d_sky_map_button"),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = cs.secondaryContainer,
                    contentColor = cs.onSecondaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Launch 3D & AR sky map",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
