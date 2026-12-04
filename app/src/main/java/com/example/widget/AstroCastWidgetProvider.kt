package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.astronomy.AstronomyCatalog
import com.example.data.astronomy.AstronomyEngine
import com.example.data.model.ObservingLocation
import com.example.data.repository.AstroRepository
import com.example.data.repository.WidgetSnapshot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class AstroCastWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (widgetId in appWidgetIds) {
            renderCachedOrDefault(context, appWidgetManager, widgetId)
        }
        refreshAsync(context, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, AstroCastWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                refreshAsync(context, ids)
            }
        }
    }

    private fun refreshAsync(context: Context, widgetIds: IntArray) {
        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope.launch {
            try {
                val repo = AstroRepository(context)
                val sp = context.getSharedPreferences(AstroRepository.WIDGET_PREFS, Context.MODE_PRIVATE)
                val defaultLoc = AstronomyCatalog.presetLocations.first()
                val lat = sp.getString("lat", null)?.toDoubleOrNull() ?: defaultLoc.latitude
                val lon = sp.getString("lon", null)?.toDoubleOrNull() ?: defaultLoc.longitude
                val locName = sp.getString("loc_name", null) ?: defaultLoc.name
                val useF = sp.getBoolean("use_f", true)

                val location = ObservingLocation(locName, "", lat, lon)
                val now = System.currentTimeMillis()
                val moon = AstronomyEngine.computeMoonInfo(now, lat, lon)
                val weather = repo.fetchLiveStargazingWeather(location, moon.illuminationPercent)
                val sun = AstronomyEngine.computeSunTwilight(now, lat, lon, weather.apiSunriseTime, weather.apiSunsetTime)
                val planets = AstronomyEngine.computePlanets(now, lat, lon, weather.cloudCoverPercent, moon.illuminationPercent)
                val nebulae = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.nebulae, now, lat, lon, weather.cloudCoverPercent, moon.illuminationPercent)
                val stars = AstronomyEngine.computeCatalogPositions(AstronomyCatalog.brightStars, now, lat, lon, weather.cloudCoverPercent, moon.illuminationPercent)

                val topTargets = listOfNotNull(
                    planets.firstOrNull { it.isAboveHorizon }?.name,
                    nebulae.firstOrNull { it.isAboveHorizon }?.name,
                    stars.firstOrNull { it.isAboveHorizon }?.name
                ).ifEmpty { listOf("Orion Nebula", "Sirius") }.joinToString(" · ")

                val tempText = if (useF) {
                    "${(weather.temperatureC * 9.0 / 5.0 + 32.0).roundToInt()}°F"
                } else {
                    "${weather.temperatureC.roundToInt()}°C"
                }

                val dtFmt = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())
                val snapshot = WidgetSnapshot(
                    locationName = location.name,
                    latLonShort = location.formattedShortLatLon(),
                    dateTimeLabel = "${dtFmt.format(Date(now))} · ${location.formattedShortLatLon()}",
                    scoreBadge = "${weather.stargazingScore} · ${weather.rating.label}",
                    cloudsLabel = "${weather.cloudCoverPercent}%",
                    hazeLabel = weather.hazeLevel.label.substringBefore(" "),
                    tempLabel = tempText,
                    moonLabel = "${moon.illuminationPercent}% ${moon.phaseName.substringAfterLast(" ")}",
                    sunTimesLabel = "Sunset ${sun.sunsetTime} · Sunrise ${sun.sunriseTime}",
                    targetsLabel = topTargets
                )
                repo.saveWidgetSnapshot(snapshot)

                val mgr = AppWidgetManager.getInstance(context)
                for (id in widgetIds) {
                    applySnapshot(context, mgr, id, snapshot)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.example.widget.ACTION_REFRESH_ASTROCAST"

        fun updateAllWidgets(context: Context) {
            try {
                val mgr = AppWidgetManager.getInstance(context) ?: return
                val ids = mgr.getAppWidgetIds(ComponentName(context, AstroCastWidgetProvider::class.java))
                for (id in ids) {
                    renderCachedOrDefault(context, mgr, id)
                }
            } catch (_: Exception) {
            }
        }

        private fun renderCachedOrDefault(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int
        ) {
            val repo = AstroRepository(context)
            val cached = repo.loadWidgetSnapshot()
            if (cached != null) {
                applySnapshot(context, appWidgetManager, widgetId, cached)
            } else {
                val now = System.currentTimeMillis()
                val defLoc = AstronomyCatalog.presetLocations.first()
                val moon = AstronomyEngine.computeMoonInfo(now, defLoc.latitude, defLoc.longitude)
                val sun = AstronomyEngine.computeSunTwilight(now, defLoc.latitude, defLoc.longitude)
                val dtFmt = SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault())
                val fallback = WidgetSnapshot(
                    locationName = defLoc.name,
                    latLonShort = defLoc.formattedShortLatLon(),
                    dateTimeLabel = "${dtFmt.format(Date(now))} · ${defLoc.formattedShortLatLon()}",
                    scoreBadge = "88 · Prime",
                    cloudsLabel = "10%",
                    hazeLabel = "Crystal",
                    tempLabel = "55°F",
                    moonLabel = "${moon.illuminationPercent}% ${moon.phaseName.substringAfterLast(" ")}",
                    sunTimesLabel = "Sunset ${sun.sunsetTime} · Sunrise ${sun.sunriseTime}",
                    targetsLabel = "Jupiter · Orion Nebula · Sirius"
                )
                applySnapshot(context, appWidgetManager, widgetId, fallback)
            }
        }

        private fun applySnapshot(
            context: Context,
            appWidgetManager: AppWidgetManager,
            widgetId: Int,
            snapshot: WidgetSnapshot
        ) {
            val views = RemoteViews(context.packageName, R.layout.widget_astrocast)
            views.setTextViewText(R.id.widget_location, snapshot.locationName)
            views.setTextViewText(R.id.widget_date_time_coords, snapshot.dateTimeLabel)
            views.setTextViewText(R.id.widget_score_badge, snapshot.scoreBadge)
            views.setTextViewText(R.id.widget_clouds, snapshot.cloudsLabel)
            views.setTextViewText(R.id.widget_haze, snapshot.hazeLabel)
            views.setTextViewText(R.id.widget_temp, snapshot.tempLabel)
            views.setTextViewText(R.id.widget_moon, snapshot.moonLabel)
            views.setTextViewText(R.id.widget_sun_times, snapshot.sunTimesLabel)
            views.setTextViewText(R.id.widget_targets, snapshot.targetsLabel)

            // Tap widget to launch AstroCast
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openPending)

            // Tap refresh button to update widget live
            val refreshIntent = Intent(context, AstroCastWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPending = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPending)

            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }
}
