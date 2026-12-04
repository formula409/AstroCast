package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.DeviceThermostat
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CelestialObject
import com.example.data.model.HourlyForecastPoint
import com.example.data.model.MoonPhaseInfo
import com.example.data.model.SkyRating
import com.example.data.model.StargazingWeather
import com.example.ui.components.HourlyTrendsChartCard
import com.example.ui.components.MoonPhaseCard
import com.example.ui.components.MoonPhaseIcon
import com.example.ui.components.SkyDirectionCompassCard
import com.example.ui.components.SunAndDarkWindowCard
import com.example.ui.theme.ExpressiveWavyProgressBar
import com.example.ui.theme.LocalAstroColors
import com.example.ui.theme.ScallopedBadgeShape
import com.example.ui.theme.connectedItemShape
import com.example.viewmodel.AstroUiState
import kotlin.math.roundToInt

@Composable
fun TonightScreen(
    uiState: AstroUiState,
    formatTemp: (Double) -> String,
    onRefreshWeather: () -> Unit,
    onOpen3DSkyMap: () -> Unit,
    onLocateTargetIn3D: (CelestialObject) -> Unit,
    onOpenTargetsTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val weather = uiState.weather

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("tonight_feed"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 112.dp // Clear Android 17 Floating Pill Navigation Dock
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Expressive Hero Observatory Card with Scalloped Sky Score Badge
            item {
                ExpressiveObservatoryHeroCard(
                    uiState = uiState,
                    weather = weather,
                    onRefresh = onRefreshWeather
                )
            }

            // 2. Atmospheric Conditions Bento Grid + Wavy Cloud Altitude Card
            item {
                ExpressiveSectionTitle(
                    title = "Conditions",
                    subtitle = weather?.hazeLevel?.label
                )
            }

            item {
                if (weather != null) {
                    ExpressiveAtmosphericBento(
                        weather = weather,
                        moonInfo = uiState.moonInfo,
                        formatTemp = formatTemp
                    )
                } else {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(136.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = cs.surfaceContainer
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = astro.goldAccent)
                        }
                    }
                }
            }

            // 3. 24-Hour Forecast Trends + Pixel-Style Capsule Hourly Carousel
            if (weather != null && weather.hourlyForecast.size >= 2) {
                item {
                    ExpressiveSectionTitle(
                        title = "24-hour forecast",
                        subtitle = "Clouds, temp & wind (mph)"
                    )
                }

                item {
                    HourlyTrendsChartCard(
                        points = weather.hourlyForecast,
                        useFahrenheit = uiState.useFahrenheit,
                        formatTemp = formatTemp
                    )
                }

                item {
                    ExpressiveHourlyPillStrip(
                        points = weather.hourlyForecast,
                        formatTemp = formatTemp
                    )
                }
            }

            // 4. Twilight & Lunar Cycle
            item {
                ExpressiveSectionTitle(
                    title = "Twilight & moon",
                    subtitle = "%.1fh true dark".format(uiState.sunInfo.darkWindowHours)
                )
            }

            item {
                SunAndDarkWindowCard(sunInfo = uiState.sunInfo)
            }

            item {
                MoonPhaseCard(moonInfo = uiState.moonInfo)
            }

            // 5. Sky Orientation & Connected Prime Targets List
            item {
                ExpressiveSectionTitle(
                    title = "Sky compass",
                    subtitle = "Bortle ${uiState.location.bortleEstimate}"
                )
            }

            item {
                SkyDirectionCompassCard(
                    location = uiState.location,
                    lstLabel = uiState.lstLabel,
                    compass = uiState.compass,
                    moonInfo = uiState.moonInfo,
                    planets = uiState.planets,
                    onOpen3DSkyMap = onOpen3DSkyMap
                )
            }

            item {
                ExpressivePrimeTargetsGroup(
                    planets = uiState.planets,
                    stars = uiState.stars,
                    nebulae = uiState.nebulae,
                    galaxies = uiState.galaxies,
                    onLocateIn3D = onLocateTargetIn3D,
                    onSeeAll = onOpenTargetsTab
                )
            }
        }
    }
}

@Composable
private fun ExpressiveSectionTitle(
    title: String,
    subtitle: String? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = cs.onSurface
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpressiveObservatoryHeroCard(
    uiState: AstroUiState,
    weather: StargazingWeather?,
    onRefresh: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val score = weather?.stargazingScore ?: 0
    val rating = weather?.rating ?: SkyRating.GOOD
    val statusColor = when (rating) {
        SkyRating.PRIME -> astro.statusPrime
        SkyRating.GOOD -> astro.cyanAccent
        SkyRating.FAIR -> astro.statusFair
        SkyRating.POOR -> astro.statusPoor
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = cs.surfaceContainer
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(254.dp)
        ) {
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
                painter = painterResource(id = R.drawable.img_observatory_hero_1795744895172),
                contentDescription = stringResource(R.string.cd_hero_sky),
                contentScale = ContentScale.Crop,
                colorFilter = redFilter,
                modifier = Modifier.fillMaxSize()
            )

            // Smooth atmospheric gradient scrim
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                cs.background.copy(alpha = 0.45f),
                                cs.background.copy(alpha = 0.62f),
                                cs.background.copy(alpha = 0.94f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Row: Friendly Date & Time + Expressive Pill Sync Chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = uiState.formattedDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = astro.goldAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = uiState.formattedTime,
                            style = MaterialTheme.typography.headlineMedium,
                            color = cs.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        shape = CircleShape,
                        color = cs.surfaceContainerHigh.copy(alpha = 0.85f),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onRefresh)
                            .testTag("refresh_weather_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (uiState.isLoadingWeather) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(13.dp),
                                    strokeWidth = 1.8.dp,
                                    color = astro.cyanAccent
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = stringResource(R.string.cd_refresh),
                                    tint = if (weather?.isLiveNetwork == true) astro.cyanAccent else astro.statusFair,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = weather?.lastUpdatedLabel ?: "Syncing...",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (weather?.isLiveNetwork == true) astro.cyanAccent else astro.statusFair,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Bottom Row: Iconic Material 3 Expressive Scalloped Sky Score Badge + Summary + Moon Pill
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Material 3 Expressive Scalloped Organic Badge (Android 17 Pixel signature)
                        Surface(
                            shape = ScallopedBadgeShape(lobes = 10, amplitudeFraction = 0.06f),
                            color = statusColor.copy(alpha = 0.22f),
                            modifier = Modifier.size(84.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (weather != null) "$score" else "—",
                                        style = MaterialTheme.typography.displayMedium,
                                        color = statusColor
                                    )
                                    Text(
                                        text = "Sky score",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurface.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Surface(
                                shape = CircleShape,
                                color = statusColor.copy(alpha = 0.18f)
                            ) {
                                Text(
                                    text = "${rating.label} seeing",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = rating.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = uiState.location.formattedShortLatLon(),
                                style = MaterialTheme.typography.labelSmall,
                                color = astro.cyanAccent
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // Expressive Moon Phase Pill on Hero
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                        modifier = Modifier.testTag("dashboard_hero_moon_badge")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            MoonPhaseIcon(
                                phaseType = uiState.moonInfo.phaseType,
                                size = 28.dp,
                                litTint = astro.goldAccent
                            )
                            Text(
                                text = uiState.moonInfo.phaseType.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurface,
                                maxLines = 1
                            )
                            Text(
                                text = "${uiState.moonInfo.illuminationPercent}% lit",
                                style = MaterialTheme.typography.labelSmall,
                                color = astro.goldAccent,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveAtmosphericBento(
    weather: StargazingWeather,
    moonInfo: MoonPhaseInfo,
    formatTemp: (Double) -> String
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val dewMarginC = (weather.temperatureC - weather.dewPointC).coerceAtLeast(0.0)
    val dewRisk = when {
        dewMarginC <= 2.0 -> "High dew risk"
        dewMarginC <= 5.0 -> "Moderate dew"
        else -> "Optics dry"
    }
    val dewRiskColor = when {
        dewMarginC <= 2.0 -> astro.statusPoor
        dewMarginC <= 5.0 -> astro.statusFair
        else -> astro.statusPrime
    }
    val windMphRounded = weather.windSpeedMph.roundToInt()
    val windFeeling = when {
        weather.windSpeedMph < 7.0 -> "Calm"
        weather.windSpeedMph < 14.0 -> "Breezy"
        else -> "Gusty"
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 2x2 Borderless Tonal Bento Tiles (28.dp corners)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveBentoTile(
                icon = Icons.Rounded.Air,
                title = "Wind speed",
                value = "$windMphRounded mph",
                subtitle = "$windFeeling · ${weather.humidityPercent}% RH",
                accent = astro.cyanAccent,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_wind_tile")
            )
            ExpressiveBentoTile(
                icon = Icons.Rounded.DeviceThermostat,
                title = "Temperature",
                value = formatTemp(weather.temperatureC),
                subtitle = "Dew ${formatTemp(weather.dewPointC)}",
                accent = astro.goldAccent,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ExpressiveBentoTile(
                icon = Icons.Rounded.Visibility,
                title = "Visibility",
                value = "%.1f mi".format(weather.visibilityMiles),
                subtitle = weather.hazeLevel.label,
                accent = when {
                    weather.visibilityMiles >= 12.0 -> astro.statusPrime
                    weather.visibilityMiles >= 6.0 -> astro.statusFair
                    else -> astro.statusPoor
                },
                modifier = Modifier.weight(1f)
            )
            ExpressiveMoonBentoTile(
                moonInfo = moonInfo,
                modifier = Modifier.weight(1f)
            )
        }

        // Expressive Cloud Layers Card with Material 3 Expressive Wavy Progress Indicators
        Surface(
            modifier = Modifier.fillMaxWidth(),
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
                                .size(38.dp)
                                .background(astro.cyanAccent.copy(alpha = 0.16f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cloud,
                                contentDescription = null,
                                tint = astro.cyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Cloud cover",
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSurfaceVariant
                            )
                            Text(
                                text = "${weather.cloudCoverPercent}% total sky",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = when {
                                    weather.cloudCoverPercent <= 20 -> astro.statusPrime
                                    weather.cloudCoverPercent <= 50 -> astro.statusFair
                                    else -> astro.statusPoor
                                }
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = dewRiskColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = dewRisk,
                            style = MaterialTheme.typography.labelMedium,
                            color = dewRiskColor,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExpressiveCloudLayerWell("Low", weather.cloudCoverLow, Modifier.weight(1f))
                    ExpressiveCloudLayerWell("Mid", weather.cloudCoverMid, Modifier.weight(1f))
                    ExpressiveCloudLayerWell("High", weather.cloudCoverHigh, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExpressiveCloudLayerWell(
    label: String,
    percent: Int,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val barColor = when {
        percent <= 20 -> astro.statusPrime
        percent <= 50 -> astro.statusFair
        else -> astro.statusPoor
    }

    Column(
        modifier = modifier
            .background(cs.surfaceContainerHigh, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = cs.onSurface
            )
        }
        ExpressiveWavyProgressBar(
            progress = percent / 100f,
            activeColor = barColor,
            trackColor = cs.surfaceContainerLowest
        )
    }
}

@Composable
private fun ExpressiveBentoTile(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(accent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpressiveMoonBentoTile(
    moonInfo: MoonPhaseInfo,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.testTag("dashboard_moon_phase_tile"),
        shape = RoundedCornerShape(28.dp),
        color = cs.surfaceContainer
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(astro.goldAccent.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    MoonPhaseIcon(
                        phaseType = moonInfo.phaseType,
                        size = 18.dp,
                        litTint = astro.goldAccent
                    )
                }
                Text(
                    text = "Moon phase",
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = moonInfo.phaseType.shortLabel,
                style = MaterialTheme.typography.headlineMedium,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${moonInfo.illuminationPercent}% lit · ${"%.1f".format(moonInfo.ageDays)}d",
                style = MaterialTheme.typography.labelMedium,
                color = astro.goldAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Pixel Weather–inspired tall pill capsule hourly forecast carousel.
 */
@Composable
private fun ExpressiveHourlyPillStrip(
    points: List<HourlyForecastPoint>,
    formatTemp: (Double) -> String
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(points) { pt ->
            val scoreColor = when {
                pt.stargazingScore >= 75 -> astro.statusPrime
                pt.stargazingScore >= 50 -> astro.statusFair
                else -> astro.statusPoor
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = if (pt.isNightHour) cs.surfaceContainerHigh else cs.surfaceContainer
            ) {
                Column(
                    modifier = Modifier
                        .width(72.dp)
                        .padding(vertical = 14.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = pt.hourLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (pt.isNightHour) astro.cyanAccent else cs.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .background(scoreColor.copy(alpha = 0.18f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${pt.stargazingScore}",
                            style = MaterialTheme.typography.labelLarge,
                            color = scoreColor
                        )
                    }
                    Text(
                        text = "${pt.cloudCoverPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = "${pt.windSpeedMph.roundToInt()} mph",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1
                    )
                    Text(
                        text = formatTemp(pt.temperatureC),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                }
            }
        }
    }
}

/**
 * Android 17 / Material 3 Expressive Connected List Group for Tonight's Prime Targets.
 */
@Composable
private fun ExpressivePrimeTargetsGroup(
    planets: List<CelestialObject>,
    stars: List<CelestialObject>,
    nebulae: List<CelestialObject>,
    galaxies: List<CelestialObject>,
    onLocateIn3D: (CelestialObject) -> Unit,
    onSeeAll: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    val featured = listOfNotNull(
        planets.firstOrNull { it.isAboveHorizon } ?: planets.firstOrNull(),
        nebulae.firstOrNull { it.isAboveHorizon } ?: nebulae.firstOrNull(),
        galaxies.firstOrNull { it.isAboveHorizon } ?: galaxies.firstOrNull(),
        stars.firstOrNull { it.isAboveHorizon } ?: stars.firstOrNull()
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Prime targets tonight",
                style = MaterialTheme.typography.titleLarge,
                color = cs.onSurface
            )

            Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onSeeAll)
                    .testTag("see_all_targets_link")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "See all",
                        style = MaterialTheme.typography.labelMedium,
                        color = astro.cyanAccent
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = astro.cyanAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Connected List Items (24.dp outer corners, 6.dp inner seams, 3.dp gap)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            featured.forEachIndexed { index, obj ->
                val shape = connectedItemShape(index, featured.size, outerCorner = 24.dp, innerCorner = 6.dp)
                val orbColor = if (astro.isNightVision) astro.goldAccent else obj.spectralColor

                Surface(
                    shape = shape,
                    color = cs.surfaceContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 64.dp)
                        .clip(shape)
                        .clickable { onLocateIn3D(obj) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(orbColor.copy(alpha = 0.16f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .background(orbColor, CircleShape)
                                )
                            }
                            Spacer(modifier = Modifier.width(14.dp))
                            Column {
                                Text(
                                    text = obj.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${obj.category.label} · ${obj.constellation} · Mag %.1f".format(obj.magnitude),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHigh
                            ) {
                                Text(
                                    text = if (obj.isAboveHorizon) "${obj.altitudeDeg.toInt()}° ${obj.cardinalDirection}" else "Rising",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (obj.isAboveHorizon) astro.cyanAccent else cs.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = cs.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
