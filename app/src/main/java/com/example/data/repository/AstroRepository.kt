package com.example.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.astronomy.AstronomyCatalog
import com.example.data.astronomy.AstronomyEngine
import com.example.data.model.HourlyForecastPoint
import com.example.data.model.ObservingLocation
import com.example.data.model.StargazingWeather
import com.example.data.network.NetworkModule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

private val Context.astroDataStore by preferencesDataStore(name = "astrocast_prefs")

data class UserPrefs(
    val location: ObservingLocation = AstronomyCatalog.presetLocations.first(),
    val useFahrenheit: Boolean = true,
    val redNightMode: Boolean = false,
    val redDimLevel: Float = 0.0f,
    val hasManualLocationOverride: Boolean = false
)

data class WidgetSnapshot(
    val locationName: String,
    val latLonShort: String,
    val dateTimeLabel: String,
    val scoreBadge: String,
    val cloudsLabel: String,
    val hazeLabel: String,
    val tempLabel: String,
    val moonLabel: String,
    val sunTimesLabel: String,
    val targetsLabel: String
)

class AstroRepository(private val context: Context) {

    private object Keys {
        val LOC_NAME = stringPreferencesKey("loc_name")
        val LOC_REGION = stringPreferencesKey("loc_region")
        val LOC_LAT = doublePreferencesKey("loc_lat")
        val LOC_LON = doublePreferencesKey("loc_lon")
        val LOC_BORTLE = intPreferencesKey("loc_bortle")
        val LOC_GPS = booleanPreferencesKey("loc_gps")
        val USE_FAHRENHEIT = booleanPreferencesKey("use_fahrenheit")
        val RED_NIGHT_MODE = booleanPreferencesKey("red_night_mode")
        val RED_DIM_LEVEL = floatPreferencesKey("red_dim_level")
        val MANUAL_OVERRIDE = booleanPreferencesKey("manual_location_override")
    }

    val userPrefsFlow: Flow<UserPrefs> = context.astroDataStore.data.map { prefs ->
        val defaultLoc = AstronomyCatalog.presetLocations.first()
        val loc = ObservingLocation(
            name = prefs[Keys.LOC_NAME] ?: defaultLoc.name,
            region = prefs[Keys.LOC_REGION] ?: defaultLoc.region,
            latitude = prefs[Keys.LOC_LAT] ?: defaultLoc.latitude,
            longitude = prefs[Keys.LOC_LON] ?: defaultLoc.longitude,
            bortleEstimate = prefs[Keys.LOC_BORTLE] ?: defaultLoc.bortleEstimate,
            isCurrentGps = prefs[Keys.LOC_GPS] ?: false
        )
        UserPrefs(
            location = loc,
            useFahrenheit = prefs[Keys.USE_FAHRENHEIT] ?: true,
            redNightMode = prefs[Keys.RED_NIGHT_MODE] ?: false,
            redDimLevel = prefs[Keys.RED_DIM_LEVEL] ?: 0.0f,
            hasManualLocationOverride = prefs[Keys.MANUAL_OVERRIDE] ?: false
        )
    }

    suspend fun saveLocation(location: ObservingLocation, isManualChoice: Boolean = !location.isCurrentGps) {
        context.astroDataStore.edit { prefs ->
            prefs[Keys.LOC_NAME] = location.name
            prefs[Keys.LOC_REGION] = location.region
            prefs[Keys.LOC_LAT] = location.latitude
            prefs[Keys.LOC_LON] = location.longitude
            prefs[Keys.LOC_BORTLE] = location.bortleEstimate
            prefs[Keys.LOC_GPS] = location.isCurrentGps
            prefs[Keys.MANUAL_OVERRIDE] = isManualChoice
        }
        // Mirror coordinates for AppWidget background refresh
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
            .putString("lat", location.latitude.toString())
            .putString("lon", location.longitude.toString())
            .putString("loc_name", location.name)
            .apply()
    }

    suspend fun setUseFahrenheit(useF: Boolean) {
        context.astroDataStore.edit { it[Keys.USE_FAHRENHEIT] = useF }
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean("use_f", useF)
            .apply()
    }

    suspend fun setRedNightMode(enabled: Boolean) {
        context.astroDataStore.edit { it[Keys.RED_NIGHT_MODE] = enabled }
    }

    suspend fun setRedDimLevel(level: Float) {
        context.astroDataStore.edit { it[Keys.RED_DIM_LEVEL] = level.coerceIn(0f, 0.55f) }
    }

    fun saveWidgetSnapshot(snapshot: WidgetSnapshot) {
        context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE).edit()
            .putString("w_location", snapshot.locationName)
            .putString("w_latlon", snapshot.latLonShort)
            .putString("w_datetime", snapshot.dateTimeLabel)
            .putString("w_score", snapshot.scoreBadge)
            .putString("w_clouds", snapshot.cloudsLabel)
            .putString("w_haze", snapshot.hazeLabel)
            .putString("w_temp", snapshot.tempLabel)
            .putString("w_moon", snapshot.moonLabel)
            .putString("w_sun", snapshot.sunTimesLabel)
            .putString("w_targets", snapshot.targetsLabel)
            .apply()
    }

    fun loadWidgetSnapshot(): WidgetSnapshot? {
        val sp = context.getSharedPreferences(WIDGET_PREFS, Context.MODE_PRIVATE)
        val loc = sp.getString("w_location", null) ?: return null
        return WidgetSnapshot(
            locationName = loc,
            latLonShort = sp.getString("w_latlon", "") ?: "",
            dateTimeLabel = sp.getString("w_datetime", "") ?: "",
            scoreBadge = sp.getString("w_score", "—") ?: "—",
            cloudsLabel = sp.getString("w_clouds", "—") ?: "—",
            hazeLabel = sp.getString("w_haze", "—") ?: "—",
            tempLabel = sp.getString("w_temp", "—") ?: "—",
            moonLabel = sp.getString("w_moon", "—") ?: "—",
            sunTimesLabel = sp.getString("w_sun", "") ?: "",
            targetsLabel = sp.getString("w_targets", "") ?: ""
        )
    }

    suspend fun fetchLiveStargazingWeather(
        location: ObservingLocation,
        moonIlluminationPercent: Int
    ): StargazingWeather = withContext(Dispatchers.IO) {
        val timeFmt = SimpleDateFormat("h:mm a", Locale.getDefault())
        try {
            val response = NetworkModule.forecastService.getForecast(
                latitude = location.latitude,
                longitude = location.longitude
            )
            val current = response.current
            val hourly = response.hourly
            val daily = response.daily

            val currentIsoHour = current?.time?.take(13)
            val times = hourly?.time.orEmpty()
            val startIdx = if (currentIsoHour != null) {
                times.indexOfFirst { it.startsWith(currentIsoHour) }.coerceAtLeast(0)
            } else 0

            val tempC = current?.temperature2m ?: hourly?.temperature2m?.getOrNull(startIdx) ?: 14.0
            val apparentC = current?.apparentTemperature ?: tempC
            val humidity = current?.relativeHumidity2m ?: hourly?.relativeHumidity2m?.getOrNull(startIdx) ?: 45
            val dewPointC = hourly?.dewPoint2m?.getOrNull(startIdx) ?: (tempC - ((100 - humidity) / 5.0))
            val cloudsTotal = current?.cloudCover ?: hourly?.cloudCover?.getOrNull(startIdx) ?: 15
            val cloudsLow = hourly?.cloudCoverLow?.getOrNull(startIdx) ?: (cloudsTotal / 3)
            val cloudsMid = hourly?.cloudCoverMid?.getOrNull(startIdx) ?: (cloudsTotal / 3)
            val cloudsHigh = hourly?.cloudCoverHigh?.getOrNull(startIdx) ?: (cloudsTotal / 3)
            val visMeters = hourly?.visibility?.getOrNull(startIdx) ?: 24000.0
            val visKm = (visMeters / 1000.0).coerceIn(0.5, 40.0)
            val windMph = current?.windSpeed10m ?: hourly?.windSpeed10m?.getOrNull(startIdx) ?: 6.0

            val haze = AstronomyEngine.classifyHaze(visKm, humidity)
            val (score, rating) = AstronomyEngine.computeStargazingScore(
                cloudCoverPercent = cloudsTotal,
                visibilityKm = visKm,
                humidityPercent = humidity,
                windSpeedMph = windMph,
                moonIlluminationPercent = moonIlluminationPercent
            )

            val hourlyPoints = mutableListOf<HourlyForecastPoint>()
            val endIdx = (startIdx + 24).coerceAtMost(times.size)
            for (i in startIdx until endIdx) {
                val tStr = times[i]
                val hh = tStr.substringAfter("T", "00:00").take(5)
                val hourInt = hh.take(2).toIntOrNull() ?: 0
                val cPct = hourly?.cloudCover?.getOrNull(i) ?: cloudsTotal
                val tVal = hourly?.temperature2m?.getOrNull(i) ?: tempC
                val vKm = ((hourly?.visibility?.getOrNull(i) ?: visMeters) / 1000.0).coerceIn(0.5, 40.0)
                val hum = hourly?.relativeHumidity2m?.getOrNull(i) ?: humidity
                val wndMph = hourly?.windSpeed10m?.getOrNull(i) ?: windMph
                val (hScore, _) = AstronomyEngine.computeStargazingScore(cPct, vKm, hum, wndMph, moonIlluminationPercent)
                hourlyPoints.add(
                    HourlyForecastPoint(
                        hourLabel = AstronomyEngine.formatHourToShortStandard(hourInt),
                        epochHour = i.toLong(),
                        cloudCoverPercent = cPct,
                        temperatureC = tVal,
                        visibilityKm = vKm,
                        stargazingScore = hScore,
                        isNightHour = hourInt >= 18 || hourInt <= 6,
                        windSpeedMph = wndMph
                    )
                )
            }

            StargazingWeather(
                temperatureC = tempC,
                apparentTempC = apparentC,
                dewPointC = dewPointC,
                humidityPercent = humidity,
                cloudCoverPercent = cloudsTotal,
                cloudCoverLow = cloudsLow,
                cloudCoverMid = cloudsMid,
                cloudCoverHigh = cloudsHigh,
                visibilityKm = visKm,
                windSpeedMph = windMph,
                hazeLevel = haze,
                stargazingScore = score,
                rating = rating,
                apiSunriseTime = daily?.sunrise?.firstOrNull(),
                apiSunsetTime = daily?.sunset?.firstOrNull(),
                hourlyForecast = hourlyPoints,
                isLiveNetwork = true,
                lastUpdatedLabel = "Live · ${timeFmt.format(Date())}"
            )
        } catch (_: Exception) {
            buildOfflineWeatherFallback(moonIlluminationPercent, timeFmt.format(Date()))
        }
    }

    private fun buildOfflineWeatherFallback(
        moonIllum: Int,
        timeLabel: String
    ): StargazingWeather {
        val clouds = 14
        val visKm = 24.0
        val hum = 42
        val windMph = 6.0
        val haze = AstronomyEngine.classifyHaze(visKm, hum)
        val (score, rating) = AstronomyEngine.computeStargazingScore(clouds, visKm, hum, windMph, moonIllum)

        val cal = Calendar.getInstance()
        val points = (0 until 24).map { offset ->
            val h = (cal.get(Calendar.HOUR_OF_DAY) + offset) % 24
            val diurnalRad = ((h - 5) / 24.0) * 2.0 * kotlin.math.PI
            val tempC = 14.0 - 4.5 * kotlin.math.cos(diurnalRad)
            val cloudWave = (12.0 + 14.0 * (0.5 + 0.5 * kotlin.math.sin((offset + 2) * 0.45))).toInt()
            val c = cloudWave.coerceIn(4, 48)
            val hourlyWind = (windMph + 2.5 * kotlin.math.sin(offset * 0.35)).coerceAtLeast(2.0)
            val (s, _) = AstronomyEngine.computeStargazingScore(c, visKm, hum, hourlyWind, moonIllum)
            HourlyForecastPoint(
                hourLabel = AstronomyEngine.formatHourToShortStandard(h),
                epochHour = offset.toLong(),
                cloudCoverPercent = c,
                temperatureC = tempC,
                visibilityKm = visKm,
                stargazingScore = s,
                isNightHour = h >= 18 || h <= 6,
                windSpeedMph = hourlyWind
            )
        }

        return StargazingWeather(
            temperatureC = 13.5,
            apparentTempC = 12.2,
            dewPointC = 4.5,
            humidityPercent = hum,
            cloudCoverPercent = clouds,
            cloudCoverLow = 4,
            cloudCoverMid = 6,
            cloudCoverHigh = 10,
            visibilityKm = visKm,
            windSpeedMph = windMph,
            hazeLevel = haze,
            stargazingScore = score,
            rating = rating,
            apiSunriseTime = null,
            apiSunsetTime = null,
            hourlyForecast = points,
            isLiveNetwork = false,
            lastUpdatedLabel = "Offline estimate · $timeLabel"
        )
    }

    suspend fun searchLocations(query: String): List<ObservingLocation> = withContext(Dispatchers.IO) {
        if (query.trim().length < 2) return@withContext emptyList()
        try {
            val resp = NetworkModule.geocodingService.searchCity(query.trim())
            resp.results.orEmpty().map { r ->
                val region = listOfNotNull(r.admin1, r.country).joinToString(", ")
                ObservingLocation(
                    name = r.name,
                    region = region.ifBlank { "Coordinates" },
                    latitude = r.latitude,
                    longitude = r.longitude,
                    bortleEstimate = 5
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private val fusedLocationClient: FusedLocationProviderClient? by lazy {
        runCatching { LocationServices.getFusedLocationProviderClient(context) }.getOrNull()
    }

    fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

    fun hasLocationPermission(): Boolean {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return hasFineLocationPermission() || hasCoarse
    }

    /**
     * Fetches the device's current latitude and longitude via Google Play Services
     * FusedLocationProviderClient (active high-accuracy/balanced current fix, then fused
     * lastLocation, with a LocationManager fallback) and reverse-geocodes the place name.
     */
    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentGpsLocation(): ObservingLocation? = withContext(Dispatchers.IO) {
        if (!hasLocationPermission()) return@withContext null

        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        // 1. Actively fetch a fresh location fix via FusedLocationProviderClient
        var resolvedLocation: Location? = withTimeoutOrNull(6_000L) {
            requestFusedCurrentLocation(priority)
        }

        // 2. Fall back to FusedLocationProviderClient's cached lastLocation
        if (resolvedLocation == null) {
            resolvedLocation = withTimeoutOrNull(3_000L) {
                requestFusedLastLocation()
            }
        }

        // 3. Final fallback to platform LocationManager last-known fix if Play Services returned null
        if (resolvedLocation == null) {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            if (lm != null) {
                val fallbackProviders = listOf(
                    LocationManager.GPS_PROVIDER,
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
                )
                resolvedLocation = fallbackProviders
                    .mapNotNull { provider ->
                        try {
                            lm.getLastKnownLocation(provider)
                        } catch (_: Exception) {
                            null
                        }
                    }
                    .maxByOrNull { it.time }
            }
        }

        val loc = resolvedLocation ?: return@withContext null
        val (placeName, regionName) = reverseGeocodeLabel(loc.latitude, loc.longitude)

        ObservingLocation(
            name = placeName,
            region = regionName,
            latitude = loc.latitude,
            longitude = loc.longitude,
            bortleEstimate = 4,
            isCurrentGps = true
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestFusedCurrentLocation(priority: Int): Location? =
        suspendCancellableCoroutine { cont ->
            val client = fusedLocationClient
            if (client == null) {
                if (cont.isActive) cont.resume(null)
                return@suspendCancellableCoroutine
            }
            val cancellationTokenSource = CancellationTokenSource()
            cont.invokeOnCancellation { cancellationTokenSource.cancel() }
            try {
                client
                    .getCurrentLocation(priority, cancellationTokenSource.token)
                    .addOnSuccessListener { location ->
                        if (cont.isActive) cont.resume(location)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun requestFusedLastLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            val client = fusedLocationClient
            if (client == null) {
                if (cont.isActive) cont.resume(null)
                return@suspendCancellableCoroutine
            }
            try {
                client.lastLocation
                    .addOnSuccessListener { location ->
                        if (cont.isActive) cont.resume(location)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Throwable) {
                if (cont.isActive) cont.resume(null)
            }
        }

    @Suppress("DEPRECATION")
    private fun reverseGeocodeLabel(lat: Double, lon: Double): Pair<String, String> {
        return try {
            if (!Geocoder.isPresent()) {
                return "Current GPS Sky" to "Live GPS Coordinates"
            }
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            val city = addr?.locality ?: addr?.subAdminArea ?: addr?.featureName
            val region = listOfNotNull(addr?.adminArea, addr?.countryName).joinToString(", ")
            Pair(
                city?.takeIf { it.isNotBlank() } ?: "Current GPS Sky",
                region.ifBlank { "Live GPS Coordinates" }
            )
        } catch (_: Exception) {
            "Current GPS Sky" to "Live GPS Coordinates"
        }
    }

    companion object {
        const val WIDGET_PREFS = "astrocast_widget_prefs"
    }
}
