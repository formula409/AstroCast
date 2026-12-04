package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.data.astronomy.MoonPhaseHelper
import com.example.data.astronomy.MoonPhaseType

data class ObservingLocation(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val bortleEstimate: Int = 4,
    val isCurrentGps: Boolean = false
) {
    fun formattedLatLon(): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        return "%.4f°%s, %.4f°%s".format(
            kotlin.math.abs(latitude), latDir,
            kotlin.math.abs(longitude), lonDir
        )
    }

    fun formattedShortLatLon(): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        return "%.2f°%s, %.2f°%s".format(
            kotlin.math.abs(latitude), latDir,
            kotlin.math.abs(longitude), lonDir
        )
    }

    fun formattedDms(): Pair<String, String> = Pair(
        toDms(latitude, "N", "S"),
        toDms(longitude, "E", "W")
    )

    private fun toDms(value: Double, pos: String, neg: String): String {
        val dir = if (value >= 0) pos else neg
        val abs = kotlin.math.abs(value)
        val deg = abs.toInt()
        val minFloat = (abs - deg) * 60.0
        val min = minFloat.toInt()
        val sec = ((minFloat - min) * 60.0).toInt()
        return "%d°%02d'%02d\"%s".format(deg, min, sec, dir)
    }
}

enum class HazeLevel(val label: String, val detail: String) {
    CRYSTAL("Crystal Clear", "Superior atmospheric transparency (>15 mi)"),
    LIGHT("Light Haze", "Minor aerosol scatter (7–15 mi)"),
    MODERATE("Moderate Haze", "Reduced faint deep-sky contrast (4–7 mi)"),
    HEAVY("Heavy Haze / Mist", "Poor transparency; stick to Moon & planets (<4 mi)")
}

enum class SkyRating(val label: String, val summary: String) {
    PRIME("Prime", "Exceptional skies for deep-sky & astrophotography"),
    GOOD("Good", "Strong stargazing conditions across most constellations"),
    FAIR("Fair", "Partial interference; bright stars & planets favored"),
    POOR("Poor", "Heavy cloud or haze obstruction tonight")
}

data class HourlyForecastPoint(
    val hourLabel: String,
    val epochHour: Long,
    val cloudCoverPercent: Int,
    val temperatureC: Double,
    val visibilityKm: Double,
    val stargazingScore: Int,
    val isNightHour: Boolean,
    val windSpeedMph: Double = 6.0
)

data class StargazingWeather(
    val temperatureC: Double,
    val apparentTempC: Double,
    val dewPointC: Double,
    val humidityPercent: Int,
    val cloudCoverPercent: Int,
    val cloudCoverLow: Int,
    val cloudCoverMid: Int,
    val cloudCoverHigh: Int,
    val visibilityKm: Double,
    val windSpeedMph: Double,
    val hazeLevel: HazeLevel,
    val stargazingScore: Int,
    val rating: SkyRating,
    val apiSunriseTime: String?,
    val apiSunsetTime: String?,
    val hourlyForecast: List<HourlyForecastPoint>,
    val isLiveNetwork: Boolean,
    val lastUpdatedLabel: String
) {
    val visibilityMiles: Double get() = visibilityKm * 0.621371
}

data class MoonPhaseInfo(
    val phaseName: String,
    val illuminationPercent: Int,
    val ageDays: Double,
    val phaseFraction: Double, // 0.0 = New, 0.5 = Full, 1.0 = New
    val altitudeDeg: Double,
    val azimuthDeg: Double,
    val nextFullMoonDays: Int,
    val nextNewMoonDays: Int,
    val deepSkyImpact: String,
    val phaseType: MoonPhaseType = MoonPhaseHelper.determineMoonPhase(phaseFraction)
)

data class SunTwilightInfo(
    val sunriseTime: String,
    val sunsetTime: String,
    val civilDusk: String,
    val astronomicalDusk: String,
    val astronomicalDawn: String,
    val darkWindowHours: Double,
    val isCurrentlyNight: Boolean,
    val sunAltitudeDeg: Double
)

enum class CelestialCategory(val label: String) {
    STAR("Stars"),
    PLANET("Planets"),
    NEBULA("Nebulae"),
    GALAXY("Galaxies")
}

data class CelestialObject(
    val id: String,
    val name: String,
    val catalogId: String,
    val category: CelestialCategory,
    val constellation: String,
    val raHours: Double,       // Right Ascension in hours (0..24)
    val decDeg: Double,        // Declination in degrees (-90..+90)
    val magnitude: Double,
    val distanceLabel: String,
    val equipmentTip: String,
    val description: String,
    val spectralColor: Color,
    // Dynamically computed for observer's Lat/Lon and time:
    val altitudeDeg: Double = 0.0,
    val azimuthDeg: Double = 0.0,
    val cardinalDirection: String = "N",
    val isAboveHorizon: Boolean = false,
    val optimalScore: Int = 0
)

data class ConstellationSegment(
    val constellationName: String,
    val fromStarId: String,
    val toStarId: String
)

enum class EventType(val label: String) {
    METEOR_SHOWER("Meteor Shower"),
    LUNAR("Lunar Phase"),
    PLANETARY("Planetary"),
    SOLAR_SEASON("Seasonal")
}

data class AstronomicalEvent(
    val id: String,
    val title: String,
    val dateLabel: String,
    val daysAway: Int,
    val type: EventType,
    val peakDetail: String,
    val viewingDirection: String,
    val description: String
)

data class SkyCompassReading(
    val azimuthDeg: Float = 180f, // Facing South by default
    val pitchDeg: Float = 35f,    // Looking 35° up
    val cardinalLabel: String = "S",
    val isSensorLive: Boolean = false
)
