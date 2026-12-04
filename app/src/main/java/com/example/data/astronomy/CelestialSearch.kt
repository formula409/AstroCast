package com.example.data.astronomy

import com.example.data.model.CelestialObject
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

data class ConstellationSummary(
    val name: String,
    val alias: String?,
    val memberObjects: List<CelestialObject>,
    val centerAltDeg: Double,
    val centerAzDeg: Double,
    val cardinalDirection: String,
    val isVisible: Boolean,
    val brightestName: String
)

sealed interface CelestialSearchItem {
    val key: String
    val title: String
    val subtitle: String
    val badge: String
    val altitudeDeg: Double
    val azimuthDeg: Double
    val cardinalDirection: String
    val isAboveHorizon: Boolean

    data class ObjectMatch(val obj: CelestialObject) : CelestialSearchItem {
        override val key: String = "obj_${obj.id}"
        override val title: String = obj.name
        override val subtitle: String = "${obj.catalogId} · ${obj.constellation}"
        override val badge: String = obj.category.label.dropLast(1).let {
            when (obj.category) {
                com.example.data.model.CelestialCategory.NEBULA -> "Nebula"
                com.example.data.model.CelestialCategory.GALAXY -> "Galaxy"
                com.example.data.model.CelestialCategory.PLANET -> "Planet"
                com.example.data.model.CelestialCategory.STAR -> "Star"
            }
        }
        override val altitudeDeg: Double = obj.altitudeDeg
        override val azimuthDeg: Double = obj.azimuthDeg
        override val cardinalDirection: String = obj.cardinalDirection
        override val isAboveHorizon: Boolean = obj.isAboveHorizon
    }

    data class ConstellationMatch(val summary: ConstellationSummary) : CelestialSearchItem {
        override val key: String = "const_${summary.name}"
        override val title: String = summary.name
        override val subtitle: String = buildString {
            if (summary.alias != null) append("${summary.alias} · ")
            append("${summary.memberObjects.size} mapped objects · Brightest: ${summary.brightestName}")
        }
        override val badge: String = "Constellation"
        override val altitudeDeg: Double = summary.centerAltDeg
        override val azimuthDeg: Double = summary.centerAzDeg
        override val cardinalDirection: String = summary.cardinalDirection
        override val isAboveHorizon: Boolean = summary.isVisible
    }
}

object CelestialSearchEngine {

    private val constellationAliases = mapOf(
        "Ursa Major" to "Big Dipper",
        "Ursa Minor" to "Little Dipper",
        "Orion" to "The Hunter",
        "Cygnus" to "Northern Cross",
        "Taurus" to "The Bull",
        "Canis Major" to "Great Dog",
        "Cassiopeia" to "The Queen (W)",
        "Scorpius" to "The Scorpion",
        "Leo" to "The Lion",
        "Gemini" to "The Twins",
        "Lyra" to "The Harp",
        "Perseus" to "The Hero"
    )

    fun buildConstellations(allObjects: List<CelestialObject>): List<ConstellationSummary> {
        val grouped = allObjects
            .filter { it.constellation.isNotBlank() && !it.constellation.contains("/") }
            .groupBy { it.constellation }

        return grouped.map { (name, members) ->
            // Circular mean for azimuth so N (355° + 5°) averages cleanly to 0°
            val sinSum = members.sumOf { sin(it.azimuthDeg * PI / 180.0) }
            val cosSum = members.sumOf { cos(it.azimuthDeg * PI / 180.0) }
            val meanAz = AstronomyEngine.normalizeDeg(atan2(sinSum, cosSum) * 180.0 / PI)
            val meanAlt = members.map { it.altitudeDeg }.average()
            val brightest = members.minByOrNull { it.magnitude }?.name ?: members.first().name
            ConstellationSummary(
                name = name,
                alias = constellationAliases[name],
                memberObjects = members,
                centerAltDeg = meanAlt,
                centerAzDeg = meanAz,
                cardinalDirection = AstronomyEngine.cardinalDirection(meanAz),
                isVisible = members.any { it.isAboveHorizon },
                brightestName = brightest
            )
        }.sortedByDescending { it.memberObjects.size }
    }

    fun search(
        query: String,
        stars: List<CelestialObject>,
        planets: List<CelestialObject>,
        nebulae: List<CelestialObject>,
        galaxies: List<CelestialObject>
    ): List<CelestialSearchItem> {
        val q = query.trim().lowercase()
        val allObjects = planets + nebulae + galaxies + stars
        val constellations = buildConstellations(stars + nebulae + galaxies)

        if (q.isEmpty()) {
            // Popular default suggestions when opening search
            val featuredConstellations = constellations
                .filter { it.name in setOf("Orion", "Ursa Major", "Cassiopeia", "Cygnus") }
                .map { CelestialSearchItem.ConstellationMatch(it) }
            val featuredObjects = listOfNotNull(
                planets.firstOrNull { it.id == "jupiter" },
                nebulae.firstOrNull { it.id == "m42" },
                galaxies.firstOrNull { it.id == "m31" },
                stars.firstOrNull { it.id == "sirius" },
                stars.firstOrNull { it.id == "polaris" },
                planets.firstOrNull { it.id == "saturn" }
            ).map { CelestialSearchItem.ObjectMatch(it) }
            return featuredConstellations + featuredObjects
        }

        val matchingConstellations = constellations.filter { c ->
            c.name.lowercase().contains(q) ||
                (c.alias?.lowercase()?.contains(q) == true)
        }.map { CelestialSearchItem.ConstellationMatch(it) }

        val matchingObjects = allObjects.filter { obj ->
            obj.name.lowercase().contains(q) ||
                obj.catalogId.lowercase().contains(q) ||
                obj.constellation.lowercase().contains(q) ||
                obj.category.label.lowercase().contains(q) ||
                obj.description.lowercase().contains(q)
        }.sortedWith(
            compareByDescending<CelestialObject> { it.name.lowercase().startsWith(q) }
                .thenByDescending { it.catalogId.lowercase().startsWith(q) }
                .thenByDescending { it.isAboveHorizon }
                .thenBy { it.magnitude }
        ).map { CelestialSearchItem.ObjectMatch(it) }

        return (matchingConstellations + matchingObjects).take(24)
    }
}
