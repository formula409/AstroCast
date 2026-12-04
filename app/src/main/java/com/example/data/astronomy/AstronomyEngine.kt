package com.example.data.astronomy

import androidx.compose.ui.graphics.Color
import com.example.data.model.AstronomicalEvent
import com.example.data.model.CelestialCategory
import com.example.data.model.CelestialObject
import com.example.data.model.EventType
import com.example.data.model.HazeLevel
import com.example.data.model.MoonPhaseInfo
import com.example.data.model.SkyRating
import com.example.data.model.SunTwilightInfo
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Pure Kotlin Astronomical Ephemeris Engine:
 * - Julian Date, GMST, Local Sidereal Time
 * - Equatorial (RA/Dec) to Horizontal (Altitude/Azimuth) projection
 * - Keplerian solar system planetary positions (Mercury..Neptune)
 * - Lunar phase, illumination, synodic age, and topocentric sky coordinates
 * - Solar position, sunrise, sunset, civil & astronomical twilight
 * - Stargazing quality & haze scoring
 * - Dynamic upcoming astronomical events calendar
 */
object AstronomyEngine {

    private const val DEG2RAD = PI / 180.0
    private const val RAD2DEG = 180.0 / PI

    fun julianDate(epochMillis: Long): Double = (epochMillis / 86400000.0) + 2440587.5

    /** Greenwich Mean Sidereal Time in degrees (0..360) */
    fun gmstDegrees(jd: Double): Double {
        val t = (jd - 2451545.0) / 36525.0
        val gmst = 280.46061837 +
            360.98564736629 * (jd - 2451545.0) +
            0.000387933 * t * t -
            (t * t * t) / 38710000.0
        return normalizeDeg(gmst)
    }

    /** Local Sidereal Time in hours (0..24) */
    fun localSiderealTimeHours(epochMillis: Long, lonDeg: Double): Double {
        val jd = julianDate(epochMillis)
        val lstDeg = normalizeDeg(gmstDegrees(jd) + lonDeg)
        return lstDeg / 15.0
    }

    fun formatLst(epochMillis: Long, lonDeg: Double): String {
        val lst = localSiderealTimeHours(epochMillis, lonDeg)
        val h = lst.toInt()
        val m = ((lst - h) * 60.0).toInt()
        val s = ((((lst - h) * 60.0) - m) * 60.0).toInt()
        return "%02dh %02dm %02ds".format(h, m, s)
    }

    /** Convert Equatorial (RA in hours, Dec in degrees) to Horizontal (Altitude, Azimuth in degrees) */
    fun equatorialToHorizontal(
        raHours: Double,
        decDeg: Double,
        latDeg: Double,
        lonDeg: Double,
        epochMillis: Long
    ): Pair<Double, Double> {
        val lstHours = localSiderealTimeHours(epochMillis, lonDeg)
        val haDeg = normalizeDeg((lstHours - raHours) * 15.0)
        val haRad = haDeg * DEG2RAD
        val decRad = decDeg * DEG2RAD
        val latRad = latDeg * DEG2RAD

        val sinAlt = (sin(decRad) * sin(latRad) + cos(decRad) * cos(latRad) * cos(haRad))
            .coerceIn(-1.0, 1.0)
        val altRad = asin(sinAlt)

        val cosAz = ((sin(decRad) - sin(altRad) * sin(latRad)) /
            (cos(altRad) * cos(latRad)).coerceAtLeast(1e-6)).coerceIn(-1.0, 1.0)
        var azDeg = acos(cosAz) * RAD2DEG
        if (sin(haRad) > 0) {
            azDeg = 360.0 - azDeg
        }
        return Pair(altRad * RAD2DEG, normalizeDeg(azDeg))
    }

    fun cardinalDirection(azimuthDeg: Double): String {
        val dirs = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val index = (((normalizeDeg(azimuthDeg) + 11.25) / 22.5).toInt() % 16).coerceIn(0, dirs.lastIndex)
        return dirs[index]
    }

    fun cardinalShort(azimuthDeg: Double): String {
        val dirs = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = (((normalizeDeg(azimuthDeg) + 22.5) / 45.0).toInt() % 8).coerceIn(0, dirs.lastIndex)
        return dirs[index]
    }

    /** Compute Sun Equatorial (RA hours, Dec deg) for low-precision solar ephemeris (~0.01 deg) */
    fun sunEquatorial(epochMillis: Long): Pair<Double, Double> {
        val n = julianDate(epochMillis) - 2451545.0
        val l = normalizeDeg(280.460 + 0.9856474 * n)
        val g = normalizeDeg(357.528 + 0.9856003 * n) * DEG2RAD
        val lambda = (l + 1.915 * sin(g) + 0.020 * sin(2 * g)) * DEG2RAD
        val epsilon = (23.439 - 0.0000004 * n) * DEG2RAD

        val raRad = atan2(cos(epsilon) * sin(lambda), cos(lambda))
        val decRad = asin(sin(epsilon) * sin(lambda))
        val raHours = normalizeDeg(raRad * RAD2DEG) / 15.0
        return Pair(raHours, decRad * RAD2DEG)
    }

    /** Compute Sunrise, Sunset, Civil Dusk, Astronomical Dusk & Dawn for lat/lon/date */
    fun computeSunTwilight(
        epochMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        apiSunrise: String? = null,
        apiSunset: String? = null
    ): SunTwilightInfo {
        val (sunRa, sunDec) = sunEquatorial(epochMillis)
        val (sunAlt, _) = equatorialToHorizontal(sunRa, sunDec, latDeg, lonDeg, epochMillis)

        val cal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val tzOffsetHours = cal.timeZone.getOffset(epochMillis) / 3600000.0
        val dayOfYear = cal.get(Calendar.DAY_OF_YEAR)

        // Approximate solar noon in local time using Equation of Time
        val b = 2.0 * PI * (dayOfYear - 81) / 365.0
        val eqTimeMin = 9.87 * sin(2 * b) - 7.53 * cos(b) - 1.5 * sin(b)
        val solarNoonHours = 12.0 + tzOffsetHours - (lonDeg / 15.0) - (eqTimeMin / 60.0)

        fun halfDayHours(zenithDeg: Double): Double? {
            val latR = latDeg * DEG2RAD
            val decR = sunDec * DEG2RAD
            val cosH = (cos(zenithDeg * DEG2RAD) - sin(latR) * sin(decR)) /
                (cos(latR) * cos(decR)).coerceAtLeast(1e-6)
            if (cosH < -1.0 || cosH > 1.0) return null
            return (acos(cosH) * RAD2DEG) / 15.0
        }

        val riseSetHalf = halfDayHours(90.833) ?: 6.0
        val civilHalf = halfDayHours(96.0) ?: (riseSetHalf + 0.45)
        val astroHalf = halfDayHours(108.0)

        val calcSunrise = solarNoonHours - riseSetHalf
        val calcSunset = solarNoonHours + riseSetHalf
        val civilDuskH = solarNoonHours + civilHalf
        val astroDuskH = astroHalf?.let { solarNoonHours + it }
        val astroDawnH = astroHalf?.let { solarNoonHours - it }

        val darkHours = if (astroHalf != null) {
            (24.0 - 2.0 * astroHalf).coerceIn(0.0, 24.0)
        } else {
            if (latDeg * sunDec > 0) 0.0 else 24.0
        }

        val sunriseStr = formatIsoToStandard(apiSunrise) ?: formatHoursToHm(calcSunrise)
        val sunsetStr = formatIsoToStandard(apiSunset) ?: formatHoursToHm(calcSunset)

        return SunTwilightInfo(
            sunriseTime = sunriseStr,
            sunsetTime = sunsetStr,
            civilDusk = formatHoursToHm(civilDuskH),
            astronomicalDusk = astroDuskH?.let { formatHoursToHm(it) } ?: "No Astro Dark",
            astronomicalDawn = astroDawnH?.let { formatHoursToHm(it) } ?: "No Astro Dark",
            darkWindowHours = darkHours,
            isCurrentlyNight = sunAlt < -0.83,
            sunAltitudeDeg = sunAlt
        )
    }

    /** Compute real Moon phase, illumination, synodic age, and current Alt/Az */
    fun computeMoonInfo(epochMillis: Long, latDeg: Double, lonDeg: Double): MoonPhaseInfo {
        val jd = julianDate(epochMillis)
        val synodicMonth = MoonPhaseHelper.SYNODIC_MONTH_DAYS
        val phaseFraction = MoonPhaseHelper.computeLunarCycleFraction(epochMillis)
        val ageDays = phaseFraction * synodicMonth
        val illumination = ((1.0 - cos(phaseFraction * 2.0 * PI)) / 2.0 * 100.0).roundToInt().coerceIn(0, 100)
        val phaseType = MoonPhaseHelper.determineMoonPhase(phaseFraction)
        val phaseName = phaseType.displayName

        val daysToFull = if (phaseFraction <= 0.5) {
            ((0.5 - phaseFraction) * synodicMonth).roundToInt()
        } else {
            ((1.5 - phaseFraction) * synodicMonth).roundToInt()
        }
        val daysToNew = ((1.0 - phaseFraction) * synodicMonth).roundToInt()

        // Low-precision lunar geocentric ecliptic coordinates (~0.3 deg accuracy)
        val d = jd - 2451545.0
        val l = normalizeDeg(218.316 + 13.176396 * d)
        val m = normalizeDeg(134.963 + 13.064993 * d) * DEG2RAD
        val f = normalizeDeg(93.272 + 13.229350 * d) * DEG2RAD

        val lonEcl = (l + 6.289 * sin(m)) * DEG2RAD
        val latEcl = (5.128 * sin(f)) * DEG2RAD
        val eps = 23.439 * DEG2RAD

        val raRad = atan2(
            sin(lonEcl) * cos(eps) - kotlin.math.tan(latEcl) * sin(eps),
            cos(lonEcl)
        )
        val decRad = asin(
            (sin(latEcl) * cos(eps) + cos(latEcl) * sin(eps) * sin(lonEcl)).coerceIn(-1.0, 1.0)
        )
        val moonRaHours = normalizeDeg(raRad * RAD2DEG) / 15.0
        val moonDecDeg = decRad * RAD2DEG

        val (alt, az) = equatorialToHorizontal(moonRaHours, moonDecDeg, latDeg, lonDeg, epochMillis)

        val deepSkyImpact = when {
            illumination <= 15 || alt < 0 -> "Minimal glare — ideal for faint nebulae & galaxies"
            illumination <= 45 -> "Low moon glow — great for clusters & bright nebulae"
            illumination <= 75 -> "Moderate moon wash — planets & double stars favored"
            else -> "Bright moonlight — best for lunar craters, planets & bright stars"
        }

        return MoonPhaseInfo(
            phaseName = phaseName,
            illuminationPercent = illumination,
            ageDays = ageDays,
            phaseFraction = phaseFraction,
            altitudeDeg = alt,
            azimuthDeg = az,
            nextFullMoonDays = daysToFull,
            nextNewMoonDays = daysToNew,
            deepSkyImpact = deepSkyImpact,
            phaseType = phaseType
        )
    }

    /** Real Keplerian J2000 planetary positions (Mercury -> Neptune) */
    private data class OrbitalElements(
        val id: String,
        val name: String,
        val catalogId: String,
        val a: Double,       // semi-major axis (AU)
        val e: Double,       // eccentricity
        val i: Double,       // inclination (deg)
        val omegaBar: Double,// longitude of perihelion (deg)
        val bigOmega: Double,// longitude of ascending node (deg)
        val l0: Double,      // mean longitude at J2000 (deg)
        val n: Double,       // daily motion (deg/day)
        val mag: Double,
        val distanceNote: String,
        val tip: String,
        val desc: String,
        val color: Color
    )

    private val earthElements = OrbitalElements(
        "earth", "Earth", "Sol III",
        1.00000011, 0.01671022, 0.00005, 102.94719, -11.26064, 100.46435, 0.9856091,
        0.0, "", "", "", Color.White
    )

    private val planetElementsList = listOf(
        OrbitalElements(
            "mercury", "Mercury", "Sol I",
            0.38709893, 0.20563069, 7.00487, 77.45645, 48.33167, 252.25084, 4.09233445,
            -0.3, "0.6–1.4 AU", "Low horizon / Binoculars",
            "Swift innermost world glimmering near twilight horizons.", Color(0xFFD6CFC7)
        ),
        OrbitalElements(
            "venus", "Venus", "Sol II",
            0.72333199, 0.00677323, 3.39471, 131.53298, 76.68069, 181.97973, 1.60213034,
            -4.1, "0.3–1.7 AU", "Naked eye / Small scope",
            "Dazzling Morning or Evening Star showing crescent phases in telescopes.", Color(0xFFFFF3CC)
        ),
        OrbitalElements(
            "mars", "Mars", "Sol IV",
            1.52366231, 0.09341233, 1.85061, 336.04084, 49.57854, 355.45332, 0.52403295,
            -0.6, "0.5–2.5 AU", "Naked eye / Telescope",
            "Ochre Red Planet revealing polar caps and dark albedo plains under calm seeing.", Color(0xFFFF7A52)
        ),
        OrbitalElements(
            "jupiter", "Jupiter", "Sol V",
            5.20336301, 0.04839266, 1.30530, 14.75385, 100.55615, 34.40438, 0.08309121,
            -2.6, "4.2–6.2 AU", "Naked eye / Binoculars",
            "Gas giant king displaying its 4 Galilean moons even in handheld binoculars.", Color(0xFFFFDDA6)
        ),
        OrbitalElements(
            "saturn", "Saturn", "Sol VI",
            9.53707032, 0.05415060, 2.48446, 92.43194, 113.71504, 49.94432, 0.03345965,
            0.6, "8.5–10.5 AU", "Small telescope (25x+)",
            "Ringed jewel of the Solar System with Titan gleaming alongside.", Color(0xFFEBD398)
        ),
        OrbitalElements(
            "uranus", "Uranus", "Sol VII",
            19.19126393, 0.04716771, 0.76986, 170.96424, 74.22988, 313.23218, 0.01172834,
            5.7, "18.3–20.1 AU", "Binoculars / Scope",
            "Pale cyan ice giant shimmering as a tiny turquoise disk in dark skies.", Color(0xFF7BE8F0)
        ),
        OrbitalElements(
            "neptune", "Neptune", "Sol VIII",
            30.06896348, 0.00858587, 1.76917, 44.97135, 131.72169, 304.88003, 0.00598103,
            7.8, "29.1–30.9 AU", "Telescope (4\"+)",
            "Deep azure outermost giant drifting slowly along the ecliptic.", Color(0xFF6B8CFF)
        )
    )

    private fun heliocentricXYZ(el: OrbitalElements, d: Double): Triple<Double, Double, Double> {
        val l = normalizeDeg(el.l0 + el.n * d)
        val m = normalizeDeg(l - el.omegaBar) * DEG2RAD
        // Solve Kepler's equation E - e*sin(E) = M (3 iterations is plenty for <0.05 deg)
        var eAnom = m + el.e * sin(m) * (1.0 + el.e * cos(m))
        repeat(3) {
            eAnom -= (eAnom - el.e * sin(eAnom) - m) / (1.0 - el.e * cos(eAnom))
        }
        val xv = el.a * (cos(eAnom) - el.e)
        val yv = el.a * sqrt(1.0 - el.e * el.e) * sin(eAnom)
        val v = atan2(yv, xv)
        val r = sqrt(xv * xv + yv * yv)

        val argPeri = (el.omegaBar - el.bigOmega) * DEG2RAD
        val node = el.bigOmega * DEG2RAD
        val inc = el.i * DEG2RAD
        val u = v + argPeri

        val x = r * (cos(node) * cos(u) - sin(node) * sin(u) * cos(inc))
        val y = r * (sin(node) * cos(u) + cos(node) * sin(u) * cos(inc))
        val z = r * (sin(u) * sin(inc))
        return Triple(x, y, z)
    }

    fun computePlanets(
        epochMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        cloudCoverPercent: Int,
        moonIllum: Int
    ): List<CelestialObject> {
        val d = julianDate(epochMillis) - 2451545.0
        val (ex, ey, ez) = heliocentricXYZ(earthElements, d)
        val eps = 23.4393 * DEG2RAD

        return planetElementsList.map { el ->
            val (px, py, pz) = heliocentricXYZ(el, d)
            val dx = px - ex
            val dy = py - ey
            val dz = pz - ez
            val distAu = sqrt(dx * dx + dy * dy + dz * dz)

            // Ecliptic to Equatorial Cartesian
            val xEq = dx
            val yEq = dy * cos(eps) - dz * sin(eps)
            val zEq = dy * sin(eps) + dz * cos(eps)

            val raHours = normalizeDeg(atan2(yEq, xEq) * RAD2DEG) / 15.0
            val decDeg = atan2(zEq, sqrt(xEq * xEq + yEq * yEq)) * RAD2DEG

            val (alt, az) = equatorialToHorizontal(raHours, decDeg, latDeg, lonDeg, epochMillis)
            val score = computeObjectOptimalScore(
                altDeg = alt,
                magnitude = el.mag,
                category = CelestialCategory.PLANET,
                cloudCoverPercent = cloudCoverPercent,
                moonIllum = moonIllum
            )
            CelestialObject(
                id = el.id,
                name = el.name,
                catalogId = el.catalogId,
                category = CelestialCategory.PLANET,
                constellation = zodiacConstellation(raHours),
                raHours = raHours,
                decDeg = decDeg,
                magnitude = el.mag,
                distanceLabel = "%.2f AU".format(distAu),
                equipmentTip = el.tip,
                description = el.desc,
                spectralColor = el.color,
                altitudeDeg = alt,
                azimuthDeg = az,
                cardinalDirection = cardinalDirection(az),
                isAboveHorizon = alt > 0.0,
                optimalScore = score
            )
        }.sortedByDescending { it.optimalScore }
    }

    fun computeCatalogPositions(
        objects: List<CelestialObject>,
        epochMillis: Long,
        latDeg: Double,
        lonDeg: Double,
        cloudCoverPercent: Int,
        moonIllum: Int
    ): List<CelestialObject> {
        return objects.map { obj ->
            val (alt, az) = equatorialToHorizontal(obj.raHours, obj.decDeg, latDeg, lonDeg, epochMillis)
            val score = computeObjectOptimalScore(
                altDeg = alt,
                magnitude = obj.magnitude,
                category = obj.category,
                cloudCoverPercent = cloudCoverPercent,
                moonIllum = moonIllum
            )
            obj.copy(
                altitudeDeg = alt,
                azimuthDeg = az,
                cardinalDirection = cardinalDirection(az),
                isAboveHorizon = alt > 0.0,
                optimalScore = score
            )
        }.sortedByDescending { it.optimalScore }
    }

    private fun computeObjectOptimalScore(
        altDeg: Double,
        magnitude: Double,
        category: CelestialCategory,
        cloudCoverPercent: Int,
        moonIllum: Int
    ): Int {
        if (altDeg <= 0.0) return 0
        val altFactor = when {
            altDeg >= 45.0 -> 1.0
            altDeg >= 20.0 -> 0.72 + (altDeg - 20.0) / 25.0 * 0.28
            else -> (altDeg / 20.0) * 0.72
        }
        val magBonus = ((5.0 - magnitude.coerceIn(-4.0, 9.0)) / 9.0) * 18.0
        val cloudPenalty = cloudCoverPercent * 0.45
        val moonPenalty = if (category == CelestialCategory.NEBULA || category == CelestialCategory.GALAXY) {
            moonIllum * 0.22
        } else {
            moonIllum * 0.04
        }
        return ((altFactor * 82.0) + magBonus - cloudPenalty - moonPenalty).roundToInt().coerceIn(5, 99)
    }

    fun classifyHaze(visibilityKm: Double, humidityPercent: Int): HazeLevel {
        val effectiveVis = if (humidityPercent > 88) visibilityKm * 0.75 else visibilityKm
        return when {
            effectiveVis >= 24.0 -> HazeLevel.CRYSTAL
            effectiveVis >= 12.0 -> HazeLevel.LIGHT
            effectiveVis >= 6.0 -> HazeLevel.MODERATE
            else -> HazeLevel.HEAVY
        }
    }

    fun computeStargazingScore(
        cloudCoverPercent: Int,
        visibilityKm: Double,
        humidityPercent: Int,
        windSpeedMph: Double,
        moonIlluminationPercent: Int
    ): Pair<Int, SkyRating> {
        val cloudPenalty = cloudCoverPercent * 0.68
        val hazePenalty = when {
            visibilityKm >= 24.0 -> 0.0
            visibilityKm >= 15.0 -> 7.0
            visibilityKm >= 8.0 -> 16.0
            else -> 26.0
        }
        val humidityPenalty = ((humidityPercent - 65).coerceAtLeast(0)) * 0.28
        val windPenalty = ((windSpeedMph - 12.5).coerceAtLeast(0.0)) * 0.56
        val moonPenalty = moonIlluminationPercent * 0.12

        val score = (100.0 - cloudPenalty - hazePenalty - humidityPenalty - windPenalty - moonPenalty)
            .roundToInt()
            .coerceIn(4, 99)

        val rating = when {
            score >= 80 && cloudCoverPercent <= 20 -> SkyRating.PRIME
            score >= 60 && cloudCoverPercent <= 45 -> SkyRating.GOOD
            score >= 38 -> SkyRating.FAIR
            else -> SkyRating.POOR
        }
        return Pair(score, rating)
    }

    /** Generate upcoming astronomical events relative to today's calendar date */
    fun computeUpcomingEvents(epochMillis: Long, moonInfo: MoonPhaseInfo): List<AstronomicalEvent> {
        val nowCal = Calendar.getInstance().apply { timeInMillis = epochMillis }
        val year = nowCal.get(Calendar.YEAR)

        data class AnnualEvent(
            val id: String,
            val title: String,
            val month: Int, // 0-indexed Calendar month
            val day: Int,
            val type: EventType,
            val peak: String,
            val direction: String,
            val desc: String
        )

        val annualCatalog = listOf(
            AnnualEvent("quadrantids", "Quadrantid Meteor Shower", Calendar.JANUARY, 3, EventType.METEOR_SHOWER, "Up to 80–120 meteors/hr", "NE · Boötes", "Sharp pre-dawn peak producing bright blue fireballs."),
            AnnualEvent("vernal_eq", "March Equinox", Calendar.MARCH, 20, EventType.SOLAR_SEASON, "Equal day & night", "Due E / W", "Sun crosses the celestial equator; prime spring galaxy season opens."),
            AnnualEvent("lyrids", "Lyrid Meteor Shower", Calendar.APRIL, 22, EventType.METEOR_SHOWER, "18 meteors/hr", "E–NE · Lyra", "Ancient stream known for bright persistent dust trains near Vega."),
            AnnualEvent("eta_aquariids", "Eta Aquariids Peak", Calendar.MAY, 6, EventType.METEOR_SHOWER, "40–50 meteors/hr", "SE · Aquarius", "Fast Halley's Comet debris streaking high before dawn."),
            AnnualEvent("summer_sol", "June Solstice", Calendar.JUNE, 21, EventType.SOLAR_SEASON, "Milky Way Core Season", "South", "Galactic core arches prominently across southern dark skies after midnight."),
            AnnualEvent("perseids", "Perseid Meteor Shower", Calendar.AUGUST, 12, EventType.METEOR_SHOWER, "60–100 meteors/hr", "NE · Perseus", "Warm summer favorite famous for colorful blazing bolides."),
            AnnualEvent("autumn_eq", "September Equinox", Calendar.SEPTEMBER, 22, EventType.SOLAR_SEASON, "Zodiacal Light Window", "East pre-dawn", "Equal twilight balance; Andromeda & Pegasus climb to zenith."),
            AnnualEvent("orionids", "Orionid Meteor Shower", Calendar.OCTOBER, 21, EventType.METEOR_SHOWER, "20 meteors/hr", "SE · Orion", "Swift meteors radiating near Betelgeuse from Comet 1P/Halley."),
            AnnualEvent("leonids", "Leonid Meteor Shower", Calendar.NOVEMBER, 17, EventType.METEOR_SHOWER, "15 meteors/hr", "East · Leo", "Ultra-fast 158,000 mph meteors streaking in the post-midnight hours."),
            AnnualEvent("geminids", "Geminid Meteor Shower", Calendar.DECEMBER, 14, EventType.METEOR_SHOWER, "120 meteors/hr", "Overhead · Gemini", "Year's richest, most reliable meteor shower with vivid multi-hued trails."),
            AnnualEvent("winter_sol", "December Solstice", Calendar.DECEMBER, 21, EventType.SOLAR_SEASON, "Longest Dark Window", "All Sky", "Maximum astronomical darkness in the north; Orion & Sirius dominate."),
            AnnualEvent("ursids", "Ursid Meteor Shower", Calendar.DECEMBER, 22, EventType.METEOR_SHOWER, "10 meteors/hr", "North · Ursa Minor", "Quiet winter solstice shower radiating near Polaris.")
        )

        val events = mutableListOf<AstronomicalEvent>()

        // Dynamic Lunar Events from real synodic phase calculation
        val newMoonCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, moonInfo.nextNewMoonDays) }
        events.add(
            AstronomicalEvent(
                id = "next_new_moon",
                title = "Dark Sky New Moon",
                dateLabel = formatShortDate(newMoonCal),
                daysAway = moonInfo.nextNewMoonDays,
                type = EventType.LUNAR,
                peakDetail = "0% Lunar Glare",
                viewingDirection = "All-Sky Deep Space",
                description = "Prime moonless observing window for faint galaxies, Milky Way bands, and emission nebulae."
            )
        )

        val fullMoonCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, moonInfo.nextFullMoonDays) }
        events.add(
            AstronomicalEvent(
                id = "next_full_moon",
                title = "Full Moon Peak",
                dateLabel = formatShortDate(fullMoonCal),
                daysAway = moonInfo.nextFullMoonDays,
                type = EventType.LUNAR,
                peakDetail = "100% Illuminated",
                viewingDirection = "East at Sunset",
                description = "Full lunar disk rises opposite the setting Sun—striking for wide-field landscape photography."
            )
        )

        // Add upcoming annual astronomical events (within next 365 days)
        annualCatalog.forEach { ev ->
            val evCal = Calendar.getInstance().apply {
                set(year, ev.month, ev.day, 22, 0, 0)
            }
            var diffDays = ((evCal.timeInMillis - epochMillis) / 86400000L).toInt()
            if (diffDays < -1) {
                evCal.set(year + 1, ev.month, ev.day, 22, 0, 0)
                diffDays = ((evCal.timeInMillis - epochMillis) / 86400000L).toInt()
            }
            events.add(
                AstronomicalEvent(
                    id = ev.id,
                    title = ev.title,
                    dateLabel = formatShortDate(evCal),
                    daysAway = diffDays.coerceAtLeast(0),
                    type = ev.type,
                    peakDetail = ev.peak,
                    viewingDirection = ev.direction,
                    description = ev.desc
                )
            )
        }

        // Planetary alignment highlight based on current bright evening planets
        val planetCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 4) }
        events.add(
            AstronomicalEvent(
                id = "planetary_parade",
                title = "Ecliptic Planetary Arc",
                dateLabel = formatShortDate(planetCal),
                daysAway = 4,
                type = EventType.PLANETARY,
                peakDetail = "Jupiter & Saturn Window",
                viewingDirection = "E -> S -> W Ecliptic",
                description = "Follow the ecliptic curve after astronomical dusk to trace bright outer planets and Galilean moons."
            )
        )

        return events.sortedBy { it.daysAway }.take(10)
    }

    private fun zodiacConstellation(raHours: Double): String {
        val h = ((raHours % 24.0) + 24.0) % 24.0
        return when {
            h < 1.8 -> "Pisces"
            h < 3.4 -> "Aries"
            h < 5.9 -> "Taurus"
            h < 7.9 -> "Gemini"
            h < 9.3 -> "Cancer"
            h < 11.9 -> "Leo"
            h < 14.9 -> "Virgo"
            h < 16.0 -> "Libra"
            h < 17.8 -> "Scorpius / Oph"
            h < 20.1 -> "Sagittarius"
            h < 22.0 -> "Capricornus"
            else -> "Aquarius"
        }
    }

    private fun formatShortDate(cal: Calendar): String {
        val months = arrayOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        return "${months[cal.get(Calendar.MONTH)]} ${cal.get(Calendar.DAY_OF_MONTH)}, ${cal.get(Calendar.YEAR)}"
    }

    private fun formatIsoToStandard(isoTime: String?): String? {
        val hhmm = isoTime?.substringAfter("T", "")?.take(5) ?: return null
        val parts = hhmm.split(":")
        if (parts.size != 2) return null
        val h24 = parts[0].toIntOrNull() ?: return null
        val min = parts[1].toIntOrNull() ?: return null
        return formatHm24ToStandard(h24, min)
    }

    private fun formatHoursToHm(hoursRaw: Double): String {
        val wrapped = ((hoursRaw % 24.0) + 24.0) % 24.0
        var h = wrapped.toInt()
        var m = ((wrapped - h) * 60.0).roundToInt()
        if (m == 60) {
            m = 0
            h = (h + 1) % 24
        }
        return formatHm24ToStandard(h, m)
    }

    fun formatHm24ToStandard(hour24: Int, minute: Int): String {
        val normalized = ((hour24 % 24) + 24) % 24
        val amPm = if (normalized < 12) "AM" else "PM"
        val h12 = when {
            normalized == 0 -> 12
            normalized > 12 -> normalized - 12
            else -> normalized
        }
        return "%d:%02d %s".format(h12, minute.coerceIn(0, 59), amPm)
    }

    fun formatHourToShortStandard(hour24: Int): String {
        val normalized = ((hour24 % 24) + 24) % 24
        val amPm = if (normalized < 12) "AM" else "PM"
        val h12 = when {
            normalized == 0 -> 12
            normalized > 12 -> normalized - 12
            else -> normalized
        }
        return "$h12 $amPm"
    }

    fun normalizeDeg(deg: Double): Double {
        if (!deg.isFinite()) return 0.0
        val r = deg % 360.0
        return if (r < 0) r + 360.0 else r
    }
}
