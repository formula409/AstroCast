package com.example.data.astronomy

import kotlin.math.floor

/**
 * The 8 canonical phases of the synodic lunar cycle (~29.53059 days).
 * Each entry holds its display name, compact label, canonical cycle fraction
 * for icon rendering, and standard Unicode lunar symbol.
 */
enum class MoonPhaseType(
    val displayName: String,
    val shortLabel: String,
    val canonicalFraction: Double,
    val unicodeSymbol: String
) {
    NEW_MOON("New Moon", "New", 0.0, "\uD83C\uDF11"),
    WAXING_CRESCENT("Waxing Crescent", "Wax Cres", 0.125, "\uD83C\uDF12"),
    FIRST_QUARTER("First Quarter", "1st Qtr", 0.25, "\uD83C\uDF13"),
    WAXING_GIBBOUS("Waxing Gibbous", "Wax Gib", 0.375, "\uD83C\uDF14"),
    FULL_MOON("Full Moon", "Full", 0.5, "\uD83C\uDF15"),
    WANING_GIBBOUS("Waning Gibbous", "Wan Gib", 0.625, "\uD83C\uDF16"),
    LAST_QUARTER("Last Quarter", "Last Qtr", 0.75, "\uD83C\uDF17"),
    WANING_CRESCENT("Waning Crescent", "Wan Cres", 0.875, "\uD83C\uDF18")
}

/**
 * Helper utilities for calculating the lunar cycle position and determining
 * the current [MoonPhaseType] from synodic lunar cycle data.
 */
object MoonPhaseHelper {

    /** Mean synodic lunar month in days (New Moon to New Moon). */
    const val SYNODIC_MONTH_DAYS: Double = 29.53058867

    /** Reference astronomical New Moon epoch: 2000-01-06 18:14 UTC (Julian Date). */
    const val REFERENCE_NEW_MOON_JD: Double = 2451550.2597

    /**
     * Computes the normalized lunar cycle fraction in [0.0, 1.0) for a given Unix
     * epoch timestamp, where 0.0 = New Moon, 0.25 = First Quarter, 0.5 = Full Moon,
     * and 0.75 = Last Quarter.
     */
    fun computeLunarCycleFraction(epochMillis: Long): Double {
        val jd = (epochMillis / 86_400_000.0) + 2440587.5
        val cycles = (jd - REFERENCE_NEW_MOON_JD) / SYNODIC_MONTH_DAYS
        return normalizeCycleFraction(cycles)
    }

    /**
     * Determines the [MoonPhaseType] from a lunar cycle fraction (0.0 .. 1.0).
     * Automatically normalizes out-of-range or negative fractions.
     */
    fun determineMoonPhase(phaseFraction: Double): MoonPhaseType {
        val f = normalizeCycleFraction(phaseFraction)
        return when {
            f < 0.03 || f >= 0.97 -> MoonPhaseType.NEW_MOON
            f < 0.22 -> MoonPhaseType.WAXING_CRESCENT
            f < 0.28 -> MoonPhaseType.FIRST_QUARTER
            f < 0.47 -> MoonPhaseType.WAXING_GIBBOUS
            f < 0.53 -> MoonPhaseType.FULL_MOON
            f < 0.72 -> MoonPhaseType.WANING_GIBBOUS
            f < 0.78 -> MoonPhaseType.LAST_QUARTER
            else -> MoonPhaseType.WANING_CRESCENT
        }
    }

    /**
     * Determines the [MoonPhaseType] from lunar age in days within the synodic month.
     */
    fun determineMoonPhaseFromAge(ageDays: Double): MoonPhaseType =
        determineMoonPhase(ageDays / SYNODIC_MONTH_DAYS)

    /**
     * Convenience helper to determine the current [MoonPhaseType] directly from an
     * epoch timestamp (defaults to current system time).
     */
    fun determineCurrentMoonPhase(epochMillis: Long = System.currentTimeMillis()): MoonPhaseType =
        determineMoonPhase(computeLunarCycleFraction(epochMillis))

    private fun normalizeCycleFraction(raw: Double): Double {
        val mod = raw - floor(raw)
        return if (mod < 0.0) mod + 1.0 else mod
    }
}
