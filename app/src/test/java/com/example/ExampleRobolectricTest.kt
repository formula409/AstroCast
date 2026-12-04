package com.example

import android.content.Context
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.astronomy.AstronomyCatalog
import com.example.data.astronomy.AstronomyEngine
import com.example.data.astronomy.MoonPhaseHelper
import com.example.data.model.HazeLevel
import com.example.data.model.HourlyForecastPoint
import com.example.data.model.SkyRating
import com.example.data.model.StargazingWeather
import com.example.data.network.OpenMeteoForecastResponse
import com.example.ui.screens.EventsAndWidgetScreen
import com.example.ui.screens.SkyMapScreen
import com.example.ui.screens.TargetsScreen
import com.example.ui.screens.TonightScreen
import com.example.ui.theme.AstroCastTheme
import com.example.viewmodel.AstroUiState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildSampleUiState(): AstroUiState {
        val now = System.currentTimeMillis()
        val loc = AstronomyCatalog.presetLocations.first()
        val moon = AstronomyEngine.computeMoonInfo(now, loc.latitude, loc.longitude)
        val sun = AstronomyEngine.computeSunTwilight(now, loc.latitude, loc.longitude)
        val hourly = (0 until 24).map { i ->
            HourlyForecastPoint(
                hourLabel = AstronomyEngine.formatHourToShortStandard((19 + i) % 24),
                epochHour = i.toLong(),
                cloudCoverPercent = (10 + i * 2) % 60,
                temperatureC = 12.0 + kotlin.math.sin(i * 0.25) * 4.0,
                visibilityKm = 24.0,
                stargazingScore = 85,
                isNightHour = ((19 + i) % 24) >= 18 || ((19 + i) % 24) <= 6,
                windSpeedMph = 7.0 + (i % 4)
            )
        }
        val weather = StargazingWeather(
            temperatureC = 13.5,
            apparentTempC = 12.2,
            dewPointC = 4.5,
            humidityPercent = 42,
            cloudCoverPercent = 14,
            cloudCoverLow = 4,
            cloudCoverMid = 6,
            cloudCoverHigh = 10,
            visibilityKm = 24.0,
            windSpeedMph = 8.0,
            hazeLevel = HazeLevel.CRYSTAL,
            stargazingScore = 90,
            rating = SkyRating.PRIME,
            apiSunriseTime = null,
            apiSunsetTime = null,
            hourlyForecast = hourly,
            isLiveNetwork = true,
            lastUpdatedLabel = "Live · 8:00 PM"
        )
        return AstroUiState(
            location = loc,
            formattedDate = "Thursday, Nov 26, 2026",
            formattedTime = "8:00:00 PM",
            formattedShortTime = "8:00 PM",
            lstLabel = "01h 22m 10s",
            isLoadingWeather = false,
            weather = weather,
            moonInfo = moon,
            sunInfo = sun,
            stars = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.brightStars, now, loc.latitude, loc.longitude, 14, moon.illuminationPercent),
            planets = AstronomyEngine.computePlanets(now, loc.latitude, loc.longitude, 14, moon.illuminationPercent),
            nebulae = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.nebulae, now, loc.latitude, loc.longitude, 14, moon.illuminationPercent),
            galaxies = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.galaxiesAndClusters, now, loc.latitude, loc.longitude, 14, moon.illuminationPercent),
            events = AstronomyEngine.computeUpcomingEvents(now, moon)
        )
    }

    @Test
    fun `render populated TonightScreen including 24h chart and moon phase icon`() {
        val state = buildSampleUiState()
        composeTestRule.setContent {
            AstroCastTheme(redNightMode = false) {
                TonightScreen(
                    uiState = state,
                    formatTemp = { c -> "${(c * 9.0 / 5.0 + 32.0).toInt()}°F" },
                    onRefreshWeather = {},
                    onOpen3DSkyMap = {},
                    onLocateTargetIn3D = {},
                    onOpenTargetsTab = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_hero_moon_badge").assertExists()
        composeTestRule.onNodeWithTag("tonight_feed")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dashboard_wind_tile"))
        composeTestRule.onNodeWithTag("dashboard_wind_tile").assertExists()
        composeTestRule.onNodeWithTag("tonight_feed")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("dashboard_moon_phase_tile"))
        composeTestRule.onNodeWithTag("dashboard_moon_phase_tile").assertExists()
        composeTestRule.onNodeWithTag("tonight_feed")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("hourly_trends_chart_card"))
        composeTestRule.onNodeWithTag("hourly_trends_chart_card").assertExists()
        composeTestRule.onNodeWithTag("trend_filter_clouds").performClick()
        composeTestRule.onNodeWithTag("trend_filter_temp").performClick()
        composeTestRule.onNodeWithTag("trend_filter_both").performClick()
        // Scroll through the rest of TonightScreen items to verify every card composes without crashing
        for (idx in 4..10) {
            composeTestRule.onNodeWithTag("tonight_feed").performScrollToIndex(idx)
            composeTestRule.waitForIdle()
        }
    }

    @Test
    fun `render SkyMapScreen TargetsScreen and EventsScreen`() {
        val state = buildSampleUiState()
        composeTestRule.setContent {
            AstroCastTheme(redNightMode = true) {
                SkyMapScreen(
                    uiState = state,
                    onTimeOffsetChanged = {},
                    onClearFocusedObject = {},
                    onClearFocusedConstellation = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sky_map_3d_canvas").assertExists()
    }

    @Test
    fun `render TargetsScreen without crashing`() {
        val state = buildSampleUiState()
        composeTestRule.setContent {
            AstroCastTheme(redNightMode = false) {
                TargetsScreen(
                    uiState = state,
                    onLocateIn3D = {},
                    onLocateConstellationIn3D = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `render EventsAndWidgetScreen without crashing`() {
        val state = buildSampleUiState()
        composeTestRule.setContent {
            AstroCastTheme(redNightMode = false) {
                EventsAndWidgetScreen(
                    uiState = state,
                    formatTemp = { c -> "${(c * 9.0 / 5.0 + 32.0).toInt()}°F" },
                    onPinWidget = {}
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun `verify moshi parses OpenMeteo json and MoonPhaseHelper`() {
        val sampleJson = """{"latitude":33.87,"longitude":-115.9,"current":{"cloud_cover":12}}"""
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val parsed = moshi.adapter(OpenMeteoForecastResponse::class.java).fromJson(sampleJson)
        assertNotNull(parsed)
        assertEquals(12, parsed?.current?.cloudCover)
        assertNotNull(MoonPhaseHelper.determineCurrentMoonPhase())
    }
}
