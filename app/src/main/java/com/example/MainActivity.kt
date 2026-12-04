package com.example

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.EventsAndWidgetScreen
import com.example.ui.screens.SkyMapScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.screens.TonightScreen
import com.example.ui.theme.AstroCastTheme
import com.example.ui.theme.ExpressiveMotion
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.AstroTab
import com.example.viewmodel.AstroViewModel
import com.example.widget.AstroCastWidgetProvider

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            val viewModel: AstroViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            AstroCastTheme(redNightMode = uiState.redNightMode) {
                AstroCastAppShell(viewModel = viewModel)
            }
        }
    }
}

private data class NavDestination(
    val tab: AstroTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navDestinations = listOf(
    NavDestination(AstroTab.TONIGHT, R.string.nav_tonight, Icons.Rounded.NightsStay, Icons.Outlined.NightsStay, "nav_tonight"),
    NavDestination(AstroTab.SKY_MAP, R.string.nav_sky_map, Icons.Rounded.Public, Icons.Outlined.Public, "nav_sky_map"),
    NavDestination(AstroTab.TARGETS, R.string.nav_targets, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_targets"),
    NavDestination(AstroTab.EVENTS, R.string.nav_events, Icons.Rounded.Event, Icons.Outlined.Event, "nav_events")
)

private val LOCATION_PERMISSIONS = arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION
)

@Composable
private fun AstroCastAppShell(viewModel: AstroViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val cs = MaterialTheme.colorScheme

    var showLocationSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var userTriggeredGpsRequest by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    val pinSuccessMsg = stringResource(R.string.pin_widget_success)
    val pinManualMsg = stringResource(R.string.pin_widget_manual)
    val permissionDeniedMsg = stringResource(R.string.gps_permission_denied)

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val granted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            results[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        val wasUserTriggered = userTriggeredGpsRequest
        userTriggeredGpsRequest = false
        viewModel.onLocationPermissionResult(granted = granted, userInitiated = wasUserTriggered)
        if (!granted && !wasUserTriggered) {
            viewModel.showToast(permissionDeniedMsg)
        }
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            viewModel.onLocationPermissionResult(granted = true, userInitiated = false)
        } else {
            userTriggeredGpsRequest = false
            try {
                locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
            } catch (_: Exception) {
            }
        }
    }

    fun triggerGpsLocate() {
        val hasFine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasFine || hasCoarse) {
            viewModel.applyDeviceLocation(silentIfUnavailable = false)
        } else {
            userTriggeredGpsRequest = true
            locationPermissionLauncher.launch(LOCATION_PERMISSIONS)
        }
    }

    BackHandler(enabled = uiState.selectedTab != AstroTab.TONIGHT) {
        viewModel.selectTab(AstroTab.TONIGHT)
    }

    LaunchedEffect(uiState.statusToast) {
        val msg = uiState.statusToast
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun requestPinHomeScreenWidget() {
        try {
            val mgr = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, AstroCastWidgetProvider::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && mgr != null && mgr.isRequestPinAppWidgetSupported) {
                val requested = mgr.requestPinAppWidget(provider, null, null)
                viewModel.showToast(if (requested) pinSuccessMsg else pinManualMsg)
            } else {
                viewModel.showToast(pinManualMsg)
            }
        } catch (_: Exception) {
            viewModel.showToast(pinManualMsg)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = cs.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier.padding(bottom = if (useNavRail) 16.dp else 92.dp)
                )
            },
            topBar = {
                ExpressiveObservatoryTopBar(
                    locationName = uiState.location.name,
                    isGpsActive = uiState.location.isCurrentGps,
                    redNightMode = uiState.redNightMode,
                    onOpenLocationPicker = { showLocationSheet = true },
                    onToggleNightVision = { viewModel.toggleRedNightMode() },
                    onOpenSettings = { showSettingsSheet = true }
                )
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = cs.surfaceContainerLow,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.size(16.dp))
                        navDestinations.forEach { dest ->
                            val selected = uiState.selectedTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = cs.onPrimaryContainer,
                                    selectedTextColor = cs.primary,
                                    indicatorColor = cs.primaryContainer,
                                    unselectedIconColor = cs.onSurfaceVariant,
                                    unselectedTextColor = cs.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = uiState.selectedTab,
                        transitionSpec = {
                            fadeIn(animationSpec = ExpressiveMotion.effectsSpring()) togetherWith
                                fadeOut(animationSpec = ExpressiveMotion.effectsSpring())
                        },
                        label = "expressive_tab_content"
                    ) { activeTab ->
                        when (activeTab) {
                            AstroTab.TONIGHT -> TonightScreen(
                                uiState = uiState,
                                formatTemp = viewModel::formatTemperature,
                                onRefreshWeather = { viewModel.refreshWeather() },
                                onOpen3DSkyMap = { viewModel.selectTab(AstroTab.SKY_MAP) },
                                onLocateTargetIn3D = { viewModel.locateObjectIn3D(it) },
                                onOpenTargetsTab = { viewModel.selectTab(AstroTab.TARGETS) }
                            )
                            AstroTab.SKY_MAP -> SkyMapScreen(
                                uiState = uiState,
                                onTimeOffsetChanged = viewModel::setSkyTimeOffsetHours,
                                onClearFocusedObject = viewModel::clearFocusedObject,
                                onClearFocusedConstellation = viewModel::clearFocusedConstellation
                            )
                            AstroTab.TARGETS -> TargetsScreen(
                                uiState = uiState,
                                onLocateIn3D = { viewModel.locateObjectIn3D(it) },
                                onLocateConstellationIn3D = { viewModel.locateConstellationIn3D(it) }
                            )
                            AstroTab.EVENTS -> EventsAndWidgetScreen(
                                uiState = uiState,
                                formatTemp = viewModel::formatTemperature,
                                onPinWidget = ::requestPinHomeScreenWidget
                            )
                        }
                    }

                    // Android 17 / Material 3 Expressive Floating Pill Navigation Dock
                    if (!useNavRail) {
                        ExpressiveFloatingNavDock(
                            selectedTab = uiState.selectedTab,
                            onSelectTab = viewModel::selectTab,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }

        // Subtle dark-sky screen dimmer overlay when Red Light Mode + Dimmer > 0
        if (uiState.redNightMode && uiState.redDimLevel > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0A0000).copy(alpha = uiState.redDimLevel))
            )
        }
    }

    if (showLocationSheet) {
        LocationPickerSheet(
            currentLocation = uiState.location,
            searchResults = uiState.searchResults,
            isSearching = uiState.isSearchingLocation,
            onSearchQueryChanged = viewModel::searchCities,
            onSelectLocation = viewModel::selectLocation,
            onRequestDeviceLocation = ::triggerGpsLocate,
            onDismiss = { showLocationSheet = false }
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            redNightMode = uiState.redNightMode,
            redDimLevel = uiState.redDimLevel,
            useFahrenheit = uiState.useFahrenheit,
            location = uiState.location,
            onToggleRedNightMode = viewModel::setRedNightMode,
            onRedDimLevelChanged = viewModel::setRedDimLevel,
            onSetUseFahrenheit = viewModel::setUseFahrenheit,
            onOpenLocationPicker = { showLocationSheet = true },
            onPinWidget = ::requestPinHomeScreenWidget,
            onDismiss = { showSettingsSheet = false }
        )
    }
}

/**
 * Android 17 / Material 3 Expressive Floating Pill Toolbar Navigation Dock
 * with spring-morphing active capsule indicators.
 */
@Composable
private fun ExpressiveFloatingNavDock(
    selectedTab: AstroTab,
    onSelectTab: (AstroTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = cs.surfaceContainerHigh.copy(alpha = 0.96f),
        shadowElevation = 10.dp,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            navDestinations.forEach { dest ->
                val selected = selectedTab == dest.tab
                val pillBg by animateColorAsState(
                    targetValue = if (selected) cs.primaryContainer else Color.Transparent,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "dock_pill_bg_${dest.testTag}"
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant,
                    animationSpec = ExpressiveMotion.effectsSpring(),
                    label = "dock_pill_fg_${dest.testTag}"
                )
                val cornerRadius by animateDpAsState(
                    targetValue = if (selected) 26.dp else 18.dp,
                    animationSpec = ExpressiveMotion.spatialSpring(),
                    label = "dock_pill_corner_${dest.testTag}"
                )

                Row(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(RoundedCornerShape(cornerRadius))
                        .background(pillBg)
                        .clickable { onSelectTab(dest.tab) }
                        .padding(horizontal = if (selected) 16.dp else 14.dp, vertical = 10.dp)
                        .testTag(dest.testTag),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = stringResource(dest.labelRes),
                        tint = contentColor,
                        modifier = Modifier.size(22.dp)
                    )
                    AnimatedVisibility(
                        visible = selected,
                        enter = expandHorizontally(ExpressiveMotion.spatialSpring()) + fadeIn(),
                        exit = shrinkHorizontally(ExpressiveMotion.spatialSpring()) + fadeOut()
                    ) {
                        Row {
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = stringResource(dest.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Android 17 / Material 3 Expressive borderless tonal top header
 * with full-pill location selector and morphing shape action buttons.
 */
@Composable
private fun ExpressiveObservatoryTopBar(
    locationName: String,
    isGpsActive: Boolean,
    redNightMode: Boolean,
    onOpenLocationPicker: () -> Unit,
    onToggleNightVision: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    val nightButtonCorner by animateDpAsState(
        targetValue = if (redNightMode) 16.dp else 24.dp,
        animationSpec = ExpressiveMotion.spatialSpring(),
        label = "night_vision_morph"
    )
    val nightButtonBg by animateColorAsState(
        targetValue = if (redNightMode) Color(0xFFE62420).copy(alpha = 0.28f) else cs.surfaceContainer,
        animationSpec = ExpressiveMotion.effectsSpring(),
        label = "night_vision_bg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(cs.background)
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Expressive Full-Pill Location Selector
        Surface(
            shape = CircleShape,
            color = cs.surfaceContainer,
            modifier = Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 52.dp)
                .clip(CircleShape)
                .clickable(onClick = onOpenLocationPicker)
                .testTag("location_selector_button")
        ) {
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 14.dp, top = 7.dp, bottom = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(
                            color = if (isGpsActive) cs.secondaryContainer else cs.primaryContainer,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isGpsActive) Icons.Rounded.MyLocation else Icons.Rounded.Place,
                        contentDescription = stringResource(R.string.cd_location_picker),
                        tint = if (isGpsActive) cs.onSecondaryContainer else cs.onPrimaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isGpsActive) "Current GPS" else "AstroCast",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isGpsActive) astro.cyanAccent else astro.goldAccent,
                        maxLines = 1
                    )
                    Text(
                        text = locationName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = null,
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Morphing Red Light Mode Button (Circle -> Expressive Squircle when active)
        Surface(
            shape = RoundedCornerShape(nightButtonCorner),
            color = nightButtonBg
        ) {
            IconButton(
                onClick = onToggleNightVision,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("night_vision_toggle_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RemoveRedEye,
                    contentDescription = stringResource(R.string.cd_night_vision),
                    tint = if (redNightMode) Color(0xFFFF524D) else cs.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        // Expressive Tonal Settings Button
        Surface(
            shape = CircleShape,
            color = cs.surfaceContainer
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("open_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = cs.onSurfaceVariant,
                    modifier = Modifier.size(21.dp)
                )
            }
        }
    }
}
