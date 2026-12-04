package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.astronomy.AstronomyCatalog
import com.example.data.astronomy.AstronomyEngine
import com.example.data.model.AstronomicalEvent
import com.example.data.model.CelestialObject
import com.example.data.model.MoonPhaseInfo
import com.example.data.model.ObservingLocation
import com.example.data.model.SkyCompassReading
import com.example.data.model.StargazingWeather
import com.example.data.model.SunTwilightInfo
import com.example.data.repository.AstroRepository
import com.example.data.repository.WidgetSnapshot
import com.example.sensor.SkyCompassSensor
import com.example.widget.AstroCastWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class AstroTab {
    TONIGHT,
    SKY_MAP,
    TARGETS,
    EVENTS
}

data class AstroUiState(
    val selectedTab: AstroTab = AstroTab.TONIGHT,
    val location: ObservingLocation = AstronomyCatalog.presetLocations.first(),
    val useFahrenheit: Boolean = true,
    val redNightMode: Boolean = false,
    val redDimLevel: Float = 0.0f,
    val hasManualLocationOverride: Boolean = false,
    val hasLocationPermission: Boolean = false,
    val isLocatingGps: Boolean = false,
    val currentTimeMillis: Long = System.currentTimeMillis(),
    val skyTimeOffsetHours: Float = 0f,
    val formattedDate: String = "",
    val formattedTime: String = "",
    val formattedShortTime: String = "",
    val lstLabel: String = "",
    val isLoadingWeather: Boolean = true,
    val weather: StargazingWeather? = null,
    val moonInfo: MoonPhaseInfo = AstronomyEngine.computeMoonInfo(
        System.currentTimeMillis(),
        AstronomyCatalog.presetLocations.first().latitude,
        AstronomyCatalog.presetLocations.first().longitude
    ),
    val sunInfo: SunTwilightInfo = AstronomyEngine.computeSunTwilight(
        System.currentTimeMillis(),
        AstronomyCatalog.presetLocations.first().latitude,
        AstronomyCatalog.presetLocations.first().longitude
    ),
    val stars: List<CelestialObject> = emptyList(),
    val planets: List<CelestialObject> = emptyList(),
    val nebulae: List<CelestialObject> = emptyList(),
    val galaxies: List<CelestialObject> = emptyList(),
    val events: List<AstronomicalEvent> = emptyList(),
    val compass: SkyCompassReading = SkyCompassReading(),
    val focusedObjectIn3D: CelestialObject? = null,
    val focusedConstellationIn3D: String? = null,
    val searchResults: List<ObservingLocation> = emptyList(),
    val isSearchingLocation: Boolean = false,
    val statusToast: String? = null
)

class AstroViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AstroRepository(application)
    private val compassSensor = SkyCompassSensor(application)

    private val _uiState = MutableStateFlow(
        AstroUiState(hasLocationPermission = repository.hasLocationPermission())
    )
    val uiState: StateFlow<AstroUiState> = _uiState.asStateFlow()

    private val dateFmt = SimpleDateFormat("EEEE, MMM d, yyyy", Locale.getDefault())
    private val timeFmt = SimpleDateFormat("h:mm:ss a", Locale.getDefault())
    private val shortTimeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val widgetDateFmt = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())

    private val safeExceptionHandler = CoroutineExceptionHandler { _, _ -> }

    init {
        observePreferences()
        observeCompass()
        startLiveClock()
    }

    private fun observePreferences() {
        viewModelScope.launch(safeExceptionHandler) {
            var lastCoords: Pair<Double, Double>? = null
            repository.userPrefsFlow
                .catch { /* keep default preferences on DataStore IO error */ }
                .collect { prefs ->
                    val coords = Pair(prefs.location.latitude, prefs.location.longitude)
                    _uiState.update {
                        it.copy(
                            location = prefs.location,
                            useFahrenheit = prefs.useFahrenheit,
                            redNightMode = prefs.redNightMode,
                            redDimLevel = prefs.redDimLevel,
                            hasManualLocationOverride = prefs.hasManualLocationOverride
                        )
                    }
                    recomputeAstronomy()
                    if (lastCoords != coords) {
                        lastCoords = coords
                        refreshWeather()
                    } else {
                        syncWidgetSnapshot()
                    }
                }
        }
    }

    private fun observeCompass() {
        viewModelScope.launch(safeExceptionHandler) {
            compassSensor.readings()
                .catch { /* fall back to manual sky dome if sensor flow fails */ }
                .collect { reading ->
                    _uiState.update { it.copy(compass = reading) }
                }
        }
    }

    private fun startLiveClock() {
        viewModelScope.launch(safeExceptionHandler) {
            var tickCount = 0
            while (isActive) {
                try {
                    val now = System.currentTimeMillis()
                    val loc = _uiState.value.location
                    _uiState.update {
                        it.copy(
                            currentTimeMillis = now,
                            formattedDate = dateFmt.format(Date(now)),
                            formattedTime = timeFmt.format(Date(now)),
                            formattedShortTime = shortTimeFmt.format(Date(now)),
                            lstLabel = AstronomyEngine.formatLst(now, loc.longitude)
                        )
                    }
                    if (tickCount % 30 == 0) {
                        recomputeAstronomy()
                    }
                } catch (ce: CancellationException) {
                    throw ce
                } catch (_: Exception) {
                }
                tickCount++
                delay(1000L)
            }
        }
    }

    fun selectTab(tab: AstroTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setSkyTimeOffsetHours(hours: Float) {
        _uiState.update { it.copy(skyTimeOffsetHours = hours) }
        recomputeAstronomy()
    }

    fun locateObjectIn3D(obj: CelestialObject) {
        _uiState.update {
            it.copy(
                focusedObjectIn3D = obj,
                focusedConstellationIn3D = null,
                selectedTab = AstroTab.SKY_MAP
            )
        }
    }

    fun locateConstellationIn3D(constellationName: String) {
        _uiState.update {
            it.copy(
                focusedObjectIn3D = null,
                focusedConstellationIn3D = constellationName,
                selectedTab = AstroTab.SKY_MAP
            )
        }
    }

    fun clearFocusedObject() {
        _uiState.update { it.copy(focusedObjectIn3D = null) }
    }

    fun clearFocusedConstellation() {
        _uiState.update { it.copy(focusedConstellationIn3D = null) }
    }

    fun setUseFahrenheit(useFahrenheit: Boolean) {
        viewModelScope.launch {
            repository.setUseFahrenheit(useFahrenheit)
            syncWidgetSnapshot()
        }
    }

    fun toggleTemperatureUnit() {
        setUseFahrenheit(!_uiState.value.useFahrenheit)
    }

    fun setRedNightMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setRedNightMode(enabled)
        }
    }

    fun toggleRedNightMode() {
        setRedNightMode(!_uiState.value.redNightMode)
    }

    fun setRedDimLevel(level: Float) {
        viewModelScope.launch {
            repository.setRedDimLevel(level)
        }
    }

    fun selectLocation(location: ObservingLocation) {
        viewModelScope.launch {
            repository.saveLocation(location, isManualChoice = !location.isCurrentGps)
        }
    }

    fun onLocationPermissionResult(granted: Boolean, userInitiated: Boolean = false) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
        if (granted) {
            if (userInitiated || !_uiState.value.hasManualLocationOverride || _uiState.value.location.isCurrentGps) {
                applyDeviceLocation(silentIfUnavailable = !userInitiated)
            }
        } else if (userInitiated) {
            showToast("Location permission denied — select a site or enter Lat/Lon manually.")
        }
    }

    fun applyDeviceLocation(silentIfUnavailable: Boolean = false) {
        if (_uiState.value.isLocatingGps) return
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isLocatingGps = true, hasLocationPermission = repository.hasLocationPermission()) }
            val deviceLoc = try {
                repository.fetchCurrentGpsLocation()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                null
            }
            _uiState.update { it.copy(isLocatingGps = false) }
            if (deviceLoc != null) {
                repository.saveLocation(deviceLoc, isManualChoice = false)
                showToast("GPS locked: ${deviceLoc.name} (${deviceLoc.formattedShortLatLon()})")
            } else if (!silentIfUnavailable) {
                showToast("GPS signal unavailable right now — pick a site or enter Lat/Lon.")
            }
        }
    }

    fun searchCities(query: String) {
        if (query.trim().length < 2) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearchingLocation = false) }
            return
        }
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isSearchingLocation = true) }
            val results = repository.searchLocations(query)
            _uiState.update { it.copy(searchResults = results, isSearchingLocation = false) }
        }
    }

    fun refreshWeather() {
        viewModelScope.launch(safeExceptionHandler) {
            _uiState.update { it.copy(isLoadingWeather = true) }
            try {
                val st = _uiState.value
                val moon = AstronomyEngine.computeMoonInfo(
                    st.currentTimeMillis,
                    st.location.latitude,
                    st.location.longitude
                )
                val weather = repository.fetchLiveStargazingWeather(st.location, moon.illuminationPercent)
                _uiState.update {
                    it.copy(
                        weather = weather,
                        isLoadingWeather = false
                    )
                }
                recomputeAstronomy()
                syncWidgetSnapshot()
            } catch (ce: CancellationException) {
                throw ce
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoadingWeather = false) }
            }
        }
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(statusToast = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(statusToast = null) }
    }

    fun formatTemperature(tempC: Double): String {
        return if (_uiState.value.useFahrenheit) {
            "${(tempC * 9.0 / 5.0 + 32.0).roundToInt()}°F"
        } else {
            "${tempC.roundToInt()}°C"
        }
    }

    private fun recomputeAstronomy() {
        val st = _uiState.value
        val effectiveEpoch = st.currentTimeMillis + (st.skyTimeOffsetHours * 3600_000f).toLong()
        val lat = st.location.latitude
        val lon = st.location.longitude
        val clouds = st.weather?.cloudCoverPercent ?: 15

        val moon = AstronomyEngine.computeMoonInfo(effectiveEpoch, lat, lon)
        val sun = AstronomyEngine.computeSunTwilight(
            epochMillis = st.currentTimeMillis,
            latDeg = lat,
            lonDeg = lon,
            apiSunrise = st.weather?.apiSunriseTime,
            apiSunset = st.weather?.apiSunsetTime
        )
        val planets = AstronomyEngine.computePlanets(effectiveEpoch, lat, lon, clouds, moon.illuminationPercent)
        val stars = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.brightStars, effectiveEpoch, lat, lon, clouds, moon.illuminationPercent)
        val nebulae = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.nebulae, effectiveEpoch, lat, lon, clouds, moon.illuminationPercent)
        val galaxies = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.galaxiesAndClusters, effectiveEpoch, lat, lon, clouds, moon.illuminationPercent)
        val events = AstronomyEngine.computeUpcomingEvents(st.currentTimeMillis, moon)

        _uiState.update {
            it.copy(
                moonInfo = moon,
                sunInfo = sun,
                planets = planets,
                stars = stars,
                nebulae = nebulae,
                galaxies = galaxies,
                events = events
            )
        }
    }

    private fun syncWidgetSnapshot() {
        val st = _uiState.value
        val w = st.weather ?: return
        val topTargets = listOfNotNull(
            st.planets.firstOrNull { it.isAboveHorizon }?.name,
            st.nebulae.firstOrNull { it.isAboveHorizon }?.name,
            st.stars.firstOrNull { it.isAboveHorizon }?.name
        ).ifEmpty { listOf("Orion Nebula", "Sirius") }.joinToString(" · ")

        val snapshot = WidgetSnapshot(
            locationName = st.location.name,
            latLonShort = st.location.formattedShortLatLon(),
            dateTimeLabel = "${widgetDateFmt.format(Date(st.currentTimeMillis))} · ${st.location.formattedShortLatLon()}",
            scoreBadge = "${w.stargazingScore} · ${w.rating.label}",
            cloudsLabel = "${w.cloudCoverPercent}%",
            hazeLabel = w.hazeLevel.label.substringBefore(" "),
            tempLabel = formatTemperature(w.temperatureC),
            moonLabel = "${st.moonInfo.illuminationPercent}% ${st.moonInfo.phaseName.substringAfterLast(" ")}",
            sunTimesLabel = "Sunset ${st.sunInfo.sunsetTime} · Sunrise ${st.sunInfo.sunriseTime}",
            targetsLabel = topTargets
        )
        try {
            repository.saveWidgetSnapshot(snapshot)
            AstroCastWidgetProvider.updateAllWidgets(getApplication())
        } catch (_: Exception) {
        }
    }
}
