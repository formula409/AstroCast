package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.astronomy.CelestialSearchEngine
import com.example.data.astronomy.ConstellationSummary
import com.example.data.model.CelestialCategory
import com.example.data.model.CelestialObject
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalAstroColors
import com.example.ui.theme.connectedItemShape
import com.example.viewmodel.AstroUiState

@Composable
fun TargetsScreen(
    uiState: AstroUiState,
    onLocateIn3D: (CelestialObject) -> Unit,
    onLocateConstellationIn3D: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<CelestialCategory?>(null) }
    var aboveHorizonOnly by remember { mutableStateOf(true) }

    val matchingConstellations = remember(searchQuery, uiState.stars, uiState.nebulae, uiState.galaxies) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            emptyList()
        } else {
            CelestialSearchEngine.buildConstellations(uiState.stars + uiState.nebulae + uiState.galaxies)
                .filter { c ->
                    c.name.lowercase().contains(q) || (c.alias?.lowercase()?.contains(q) == true)
                }
        }
    }

    val combinedList = remember(
        uiState.stars, uiState.planets, uiState.nebulae, uiState.galaxies,
        selectedCategory, aboveHorizonOnly, searchQuery
    ) {
        val q = searchQuery.trim().lowercase()
        val raw = when (selectedCategory) {
            null -> uiState.planets + uiState.nebulae + uiState.galaxies + uiState.stars
            CelestialCategory.STAR -> uiState.stars
            CelestialCategory.PLANET -> uiState.planets
            CelestialCategory.NEBULA -> uiState.nebulae
            CelestialCategory.GALAXY -> uiState.galaxies
        }
        val queryFiltered = if (q.isEmpty()) {
            raw
        } else {
            raw.filter { obj ->
                obj.name.lowercase().contains(q) ||
                    obj.catalogId.lowercase().contains(q) ||
                    obj.constellation.lowercase().contains(q) ||
                    obj.category.label.lowercase().contains(q) ||
                    obj.description.lowercase().contains(q)
            }
        }
        val horizonFiltered = if (aboveHorizonOnly && q.isEmpty()) {
            queryFiltered.filter { it.isAboveHorizon }
        } else {
            queryFiltered
        }
        horizonFiltered.sortedByDescending { it.optimalScore }
    }

    val visiblePlanetCount = uiState.planets.count { it.isAboveHorizon }
    val visibleDeepSkyCount = uiState.nebulae.count { it.isAboveHorizon } + uiState.galaxies.count { it.isAboveHorizon }
    val visibleStarCount = uiState.stars.count { it.isAboveHorizon }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            // Expressive 32dp Borderless Deep-Sky Hero Banner
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(32.dp),
                    color = cs.surfaceContainer
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(164.dp)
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
                            painter = painterResource(id = R.drawable.img_deep_sky_nebula_1795744895328),
                            contentDescription = stringResource(R.string.cd_nebula_art),
                            contentScale = ContentScale.Crop,
                            colorFilter = redFilter,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            cs.background.copy(alpha = 0.25f),
                                            cs.background.copy(alpha = 0.92f)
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
                            Surface(
                                shape = CircleShape,
                                color = cs.surfaceContainerHigh.copy(alpha = 0.85f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = astro.violetAccent,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Celestial targets tonight",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = astro.violetAccent
                                    )
                                }
                            }

                            Column {
                                Text(
                                    text = "Stars, Planets & Deep Sky",
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = cs.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "$visiblePlanetCount Planets · $visibleDeepSkyCount Deep Sky · $visibleStarCount Bright Stars above horizon",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = astro.cyanAccent
                                )
                            }
                        }
                    }
                }
            }

            // Android 17 Pixel-Style Full-Pill Filled Search Bar
            item {
                TextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = "Search stars, constellations, M31, Orion, Jupiter…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = cs.onSurfaceVariant
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = astro.goldAccent
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Clear search",
                                    tint = cs.onSurfaceVariant
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = cs.surfaceContainerHigh,
                        unfocusedContainerColor = cs.surfaceContainerHigh,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                        disabledIndicatorColor = Color.Transparent,
                        cursorColor = astro.goldAccent,
                        focusedTextColor = cs.onSurface,
                        unfocusedTextColor = cs.onSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .heightIn(min = 56.dp)
                        .testTag("targets_search_input")
                )
            }

            // Expressive Morphing Category Filter Chips + Above Horizon Toggle
            item {
                Column(
                    modifier = Modifier.padding(bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExpressiveCategoryChip(
                            label = "All Optimal",
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            tag = "filter_all_targets"
                        )
                        CelestialCategory.entries.forEach { cat ->
                            ExpressiveCategoryChip(
                                label = cat.label,
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = cat },
                                tag = "filter_${cat.name.lowercase()}"
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${combinedList.size + matchingConstellations.size} matches · tap 3D Sky to highlight",
                            style = MaterialTheme.typography.labelMedium,
                            color = cs.onSurfaceVariant
                        )
                        ExpressiveTogglePill(
                            label = if (aboveHorizonOnly) "Above horizon" else "Full catalog",
                            selected = aboveHorizonOnly,
                            onClick = { aboveHorizonOnly = !aboveHorizonOnly },
                            tag = "toggle_above_horizon_chip"
                        )
                    }
                }
            }

            // Matching Constellations Connected Group when searching
            if (matchingConstellations.isNotEmpty()) {
                item {
                    Text(
                        text = "Constellations",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = astro.goldAccent,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                item(key = "constellations_group") {
                    Column(
                        modifier = Modifier.padding(top = 8.dp, bottom = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        matchingConstellations.forEachIndexed { index, summary ->
                            ConstellationMatchCard(
                                summary = summary,
                                shape = connectedItemShape(index, matchingConstellations.size),
                                onHighlightIn3D = { onLocateConstellationIn3D(summary.name) }
                            )
                        }
                    }
                }
            }

            if (combinedList.isEmpty() && matchingConstellations.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(28.dp),
                        color = cs.surfaceContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = astro.cyanAccent.copy(alpha = 0.16f),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Explore,
                                        contentDescription = null,
                                        tint = astro.cyanAccent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (searchQuery.isNotBlank()) "No celestial match for \"$searchQuery\"" else "None currently above your horizon",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = cs.onSurface
                            )
                            Text(
                                text = "Try searching Orion, Andromeda, M42, Jupiter, Sirius, or switch to Full catalog.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                // Connected Android 17 grouped items rendered lazily with tight 3dp seams
                itemsIndexed(
                    items = combinedList,
                    key = { _, obj -> obj.id }
                ) { index, obj ->
                    Box(modifier = Modifier.padding(bottom = if (index == combinedList.lastIndex) 0.dp else 3.dp)) {
                        CelestialTargetCard(
                            obj = obj,
                            shape = connectedItemShape(index, combinedList.size),
                            onLocateIn3D = { onLocateIn3D(obj) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveCategoryChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 14.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "cat_chip_corner"
    )
    val bg by animateColorAsState(
        targetValue = if (selected) astro.cyanAccent.copy(alpha = 0.22f) else cs.surfaceContainerHigh,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "cat_chip_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) astro.cyanAccent else cs.onSurfaceVariant,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "cat_chip_fg"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = bg,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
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
private fun ExpressiveTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val corner by animateDpAsState(
        targetValue = if (selected) 24.dp else 14.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "horizon_pill_corner"
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(corner),
        color = if (selected) astro.goldAccent.copy(alpha = 0.20f) else cs.surfaceContainerHigh,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(tag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.FilterList,
                contentDescription = null,
                tint = if (selected) astro.goldAccent else cs.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (selected) astro.goldAccent else cs.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ConstellationMatchCard(
    summary: ConstellationSummary,
    shape: Shape,
    onHighlightIn3D: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = cs.surfaceContainerHigh
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildString {
                        append(summary.name)
                        if (summary.alias != null) append(" (${summary.alias})")
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Text(
                    text = "Constellation · ${summary.memberObjects.size} mapped objects · Brightest: ${summary.brightestName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Center ${summary.centerAltDeg.toInt()}° Alt · ${summary.centerAzDeg.toInt()}° ${summary.cardinalDirection}",
                    style = MaterialTheme.typography.labelSmall,
                    color = astro.cyanAccent
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            FilledTonalButton(
                onClick = onHighlightIn3D,
                modifier = Modifier
                    .height(48.dp)
                    .testTag("highlight_constellation_${summary.name.lowercase()}"),
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = astro.goldAccent.copy(alpha = 0.22f),
                    contentColor = astro.goldAccent
                )
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Highlight", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun CelestialTargetCard(
    obj: CelestialObject,
    shape: Shape,
    onLocateIn3D: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val orbColor = if (astro.isNightVision) astro.goldAccent else obj.spectralColor
    val scoreColor = when {
        obj.optimalScore >= 75 -> astro.statusPrime
        obj.optimalScore >= 45 -> astro.statusFair
        else -> cs.onSurfaceVariant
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
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(orbColor.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .background(orbColor, CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = obj.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = cs.onSurface
                        )
                        Text(
                            text = "${obj.catalogId} · ${obj.constellation} · ${obj.category.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = astro.goldAccent
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = scoreColor.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = if (obj.isAboveHorizon) "${obj.optimalScore}% Opt" else "Below",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = obj.description,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = cs.surfaceContainerLowest
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TelemetryItem("Direction", "${obj.azimuthDeg.toInt()}° ${obj.cardinalDirection}")
                    TelemetryItem("Altitude", "${obj.altitudeDeg.toInt()}°")
                    TelemetryItem("Magnitude", "%.1f".format(obj.magnitude))
                    TelemetryItem("Distance", obj.distanceLabel)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Optics: ${obj.equipmentTip}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(8.dp))

                FilledTonalButton(
                    onClick = onLocateIn3D,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("locate_3d_${obj.id}"),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = astro.cyanAccent.copy(alpha = 0.18f),
                        contentColor = astro.cyanAccent
                    )
                ) {
                    Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("3D Sky", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun TelemetryItem(label: String, value: String) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
