package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness3
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AstronomicalEvent
import com.example.data.model.EventType
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalAstroColors
import com.example.ui.theme.connectedItemShape
import com.example.viewmodel.AstroUiState

@Composable
fun EventsAndWidgetScreen(
    uiState: AstroUiState,
    formatTemp: (Double) -> String,
    onPinWidget: () -> Unit,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    var selectedType by remember { mutableStateOf<EventType?>(null) }

    val filteredEvents = remember(uiState.events, selectedType) {
        if (selectedType == null) uiState.events else uiState.events.filter { it.type == selectedType }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Live Home Screen Widget Studio & Pin Card (Borderless 32dp Expressive)
            item {
                WidgetStudioPreviewCard(
                    uiState = uiState,
                    formatTemp = formatTemp,
                    onPinWidget = onPinWidget
                )
            }

            // 2. Expressive Title-Case Header + Morphing Filter Chips
            item {
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = astro.goldAccent.copy(alpha = 0.16f),
                            modifier = Modifier.size(34.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.Event,
                                    contentDescription = null,
                                    tint = astro.goldAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = "Upcoming events",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveEventFilterChip("All events", selectedType == null) { selectedType = null }
                        EventType.entries.forEach { t ->
                            ExpressiveEventFilterChip(t.label, selectedType == t) { selectedType = t }
                        }
                    }
                }
            }

            // 3. Android 17 Connected Grouped Event Cards
            item(key = "events_connected_group") {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    filteredEvents.forEachIndexed { index, event ->
                        AstronomicalEventCard(
                            event = event,
                            shape = connectedItemShape(index, filteredEvents.size)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetStudioPreviewCard(
    uiState: AstroUiState,
    formatTemp: (Double) -> String,
    onPinWidget: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val w = uiState.weather

    val topTargets = listOfNotNull(
        uiState.planets.firstOrNull { it.isAboveHorizon }?.name,
        uiState.nebulae.firstOrNull { it.isAboveHorizon }?.name,
        uiState.stars.firstOrNull { it.isAboveHorizon }?.name
    ).ifEmpty { listOf("Orion Nebula", "Sirius") }.joinToString(" · ")

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = cs.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = astro.goldAccent.copy(alpha = 0.16f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Widgets,
                            contentDescription = null,
                            tint = astro.goldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = "Home screen widget",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "Live glanceable stargazing mirror",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Authentic 22dp Mirror Preview of widget_astrocast.xml
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        brush = Brush.linearGradient(
                            if (astro.isNightVision) {
                                listOf(Color(0xFF1F0707), Color(0xFF0A0202))
                            } else {
                                listOf(cs.surfaceContainerHighest, cs.surfaceContainerLowest)
                            }
                        ),
                        shape = RoundedCornerShape(22.dp)
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.location.name,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${uiState.formattedShortTime} · ${uiState.location.formattedShortLatLon()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = astro.goldAccent.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = if (w != null) "${w.stargazingScore} · ${w.rating.label}" else "Syncing",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = astro.goldAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WidgetMiniTile(
                            label = "Clouds",
                            value = w?.let { "${it.cloudCoverPercent}%" } ?: "—",
                            accent = astro.cyanAccent,
                            modifier = Modifier.weight(1f)
                        )
                        WidgetMiniTile(
                            label = "Haze",
                            value = w?.hazeLevel?.label?.substringBefore(" ") ?: "—",
                            accent = astro.statusPrime,
                            modifier = Modifier.weight(1.1f)
                        )
                        WidgetMiniTile(
                            label = "Temp",
                            value = w?.let { formatTemp(it.temperatureC) } ?: "—",
                            accent = cs.onSurface,
                            modifier = Modifier.weight(0.95f)
                        )
                        WidgetMiniTile(
                            label = "Moon",
                            value = "${uiState.moonInfo.illuminationPercent}%",
                            accent = astro.goldAccent,
                            modifier = Modifier.weight(0.95f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sunset ${uiState.sunInfo.sunsetTime} · Sunrise ${uiState.sunInfo.sunriseTime}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                        Text(
                            text = topTargets,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = astro.violetAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onPinWidget,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("pin_widget_studio_button"),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = astro.goldAccent,
                    contentColor = cs.onPrimary
                )
            ) {
                Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Pin AstroCast widget to home screen", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun WidgetMiniTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpressiveEventFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 14.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "event_chip_corner"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) astro.goldAccent.copy(alpha = 0.22f) else cs.surfaceContainerHigh,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "event_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) astro.goldAccent else cs.onSurfaceVariant,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "event_chip_fg"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = bg,
        modifier = Modifier.heightIn(min = 48.dp)
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = fg
            )
        }
    }
}

@Composable
private fun AstronomicalEventCard(
    event: AstronomicalEvent,
    shape: Shape
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    val (icon, accent) = when (event.type) {
        EventType.METEOR_SHOWER -> Icons.Rounded.AutoAwesome to astro.cyanAccent
        EventType.LUNAR -> Icons.Rounded.Brightness3 to astro.goldAccent
        EventType.PLANETARY -> Icons.Rounded.Public to astro.violetAccent
        EventType.SOLAR_SEASON -> Icons.Rounded.WbSunny to astro.statusPrime
    }

    val countdownText = when (event.daysAway) {
        0 -> "Tonight"
        1 -> "Tomorrow"
        else -> "In ${event.daysAway} days"
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = cs.surfaceContainer
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.16f),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = event.title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = "${event.dateLabel} · ${event.type.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = event.description,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = cs.surfaceContainerLowest
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = event.peakDetail,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = accent
                    )
                    Text(
                        text = "Look: ${event.viewingDirection}",
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurface
                    )
                }
            }
        }
    }
}
