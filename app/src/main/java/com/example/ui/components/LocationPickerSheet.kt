package com.example.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.astronomy.AstronomyCatalog
import com.example.data.model.ObservingLocation
import com.example.ui.theme.LocalAstroColors
import com.example.ui.theme.connectedItemShape

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    currentLocation: ObservingLocation,
    searchResults: List<ObservingLocation>,
    isSearching: Boolean,
    onSearchQueryChanged: (String) -> Unit,
    onSelectLocation: (ObservingLocation) -> Unit,
    onRequestDeviceLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    var query by remember { mutableStateOf("") }
    var latInput by remember { mutableStateOf("%.4f".format(currentLocation.latitude)) }
    var lonInput by remember { mutableStateOf("%.4f".format(currentLocation.longitude)) }
    var coordError by remember { mutableStateOf<String?>(null) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            onRequestDeviceLocation()
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = cs.surfaceContainerLow,
        contentColor = cs.onSurface
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Observing location",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Weather, sunrise/sunset, and 3D celestial coordinates recalculate instantly for your latitude and longitude.",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant
                )
            }

            item {
                FilledTonalButton(
                    onClick = {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("use_device_location_button"),
                    shape = CircleShape,
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = astro.cyanAccent.copy(alpha = 0.20f),
                        contentColor = astro.cyanAccent
                    )
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Use current GPS location", style = MaterialTheme.typography.labelLarge)
                }
            }

            item {
                TextField(
                    value = query,
                    onValueChange = {
                        query = it
                        onSearchQueryChanged(it)
                    },
                    placeholder = {
                        Text(
                            text = "Search city or dark-sky region",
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
                        if (isSearching) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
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
                        .heightIn(min = 56.dp)
                        .testTag("location_search_input")
                )
            }

            if (searchResults.isNotEmpty()) {
                item {
                    Text(
                        text = "Search results",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = astro.cyanAccent
                    )
                }
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        searchResults.forEachIndexed { index, loc ->
                            LocationRowCard(
                                location = loc,
                                isSelected = false,
                                shape = connectedItemShape(index, searchResults.size),
                                onClick = {
                                    onSelectLocation(loc)
                                    onDismiss()
                                }
                            )
                        }
                    }
                }
            }

            // Manual Lat / Lon coordinate entry (Borderless 28dp Tonal Card)
            item {
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = cs.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Manual coordinates",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = astro.goldAccent
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            TextField(
                                value = latInput,
                                onValueChange = { latInput = it; coordError = null },
                                label = { Text("Lat (-90..90)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = cs.surfaceContainerHigh,
                                    unfocusedContainerColor = cs.surfaceContainerHigh,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_lat_input")
                            )
                            TextField(
                                value = lonInput,
                                onValueChange = { lonInput = it; coordError = null },
                                label = { Text("Lon (-180..180)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(18.dp),
                                colors = TextFieldDefaults.colors(
                                    focusedContainerColor = cs.surfaceContainerHigh,
                                    unfocusedContainerColor = cs.surfaceContainerHigh,
                                    focusedIndicatorColor = Color.Transparent,
                                    unfocusedIndicatorColor = Color.Transparent
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("manual_lon_input")
                            )
                        }
                        if (coordError != null) {
                            Text(
                                text = coordError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.error
                            )
                        }
                        Button(
                            onClick = {
                                val lat = latInput.trim().toDoubleOrNull()
                                val lon = lonInput.trim().toDoubleOrNull()
                                if (lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
                                    coordError = "Enter valid latitude (-90 to 90) and longitude (-180 to 180)."
                                } else {
                                    onSelectLocation(
                                        ObservingLocation(
                                            name = "Custom Observatory",
                                            region = "Manual Coordinates",
                                            latitude = lat,
                                            longitude = lon,
                                            bortleEstimate = 3
                                        )
                                    )
                                    onDismiss()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("apply_coordinates_button"),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = astro.goldAccent,
                                contentColor = cs.onPrimary
                            )
                        ) {
                            Text("Apply coordinates", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Dark-sky observatories & cities",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = astro.goldAccent,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                val presets = AstronomyCatalog.presetLocations
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    presets.forEachIndexed { index, preset ->
                        LocationRowCard(
                            location = preset,
                            isSelected = preset.name == currentLocation.name,
                            shape = connectedItemShape(index, presets.size),
                            onClick = {
                                onSelectLocation(preset)
                                onDismiss()
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(28.dp)) }
        }
    }
}

@Composable
private fun LocationRowCard(
    location: ObservingLocation,
    isSelected: Boolean,
    shape: Shape,
    onClick: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = if (isSelected) astro.goldAccent.copy(alpha = 0.18f) else cs.surfaceContainer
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
                Surface(
                    shape = CircleShape,
                    color = (if (isSelected) astro.goldAccent else astro.cyanAccent).copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Place,
                            contentDescription = null,
                            tint = if (isSelected) astro.goldAccent else astro.cyanAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = location.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )
                    Text(
                        text = "${location.region} · Bortle ${location.bortleEstimate}",
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
            Text(
                text = location.formattedShortLatLon(),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (isSelected) astro.goldAccent else astro.cyanAccent
            )
        }
    }
}
