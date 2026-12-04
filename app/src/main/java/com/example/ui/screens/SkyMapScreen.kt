package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.astronomy.AstronomyCatalog
import com.example.data.astronomy.AstronomyEngine
import com.example.data.astronomy.CelestialSearchEngine
import com.example.data.astronomy.CelestialSearchItem
import com.example.data.astronomy.ConstellationSummary
import com.example.data.model.CelestialCategory
import com.example.data.model.CelestialObject
import com.example.ui.components.ArCameraPreview
import com.example.ui.theme.LocalAstroColors
import com.example.viewmodel.AstroUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.tan

private data class ProjectedPoint(
    val x: Float,
    val y: Float,
    val visible: Boolean,
    val depth: Float
)

/**
 * Interactive 3D Celestial Sphere Sky Map with integrated Search & Highlighting
 * for stars, constellations, planets, nebulae, and galaxies.
 */
@Composable
fun SkyMapScreen(
    uiState: AstroUiState,
    onTimeOffsetChanged: (Float) -> Unit,
    onClearFocusedObject: () -> Unit,
    onClearFocusedConstellation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme

    var cameraAzDeg by remember { mutableFloatStateOf(180f) }
    var cameraAltDeg by remember { mutableFloatStateOf(32f) }
    var fovDeg by remember { mutableFloatStateOf(64f) }
    var liveCompassMode by remember { mutableStateOf(false) }

    var showConstellations by remember { mutableStateOf(true) }
    var showGrid by remember { mutableStateOf(true) }
    var showDeepSky by remember { mutableStateOf(true) }
    var showLabels by remember { mutableStateOf(true) }

    var arCameraEnabled by remember { mutableStateOf(false) }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var showCameraPermissionPrompt by remember { mutableStateOf(false) }
    var arCameraError by remember { mutableStateOf<String?>(null) }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (granted) {
            arCameraError = null
            showCameraPermissionPrompt = false
            arCameraEnabled = true
            showConstellations = true
            if (uiState.compass.isSensorLive) {
                liveCompassMode = true
            }
        } else {
            arCameraEnabled = false
            showCameraPermissionPrompt = true
        }
    }

    fun toggleArCameraMode() {
        if (arCameraEnabled) {
            arCameraEnabled = false
            arCameraError = null
            showCameraPermissionPrompt = false
        } else {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
            hasCameraPermission = granted
            if (granted) {
                arCameraError = null
                showCameraPermissionPrompt = false
                arCameraEnabled = true
                showConstellations = true
                if (uiState.compass.isSensorLive) {
                    liveCompassMode = true
                }
            } else {
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
            }
        }
    }

    val isLiveArFeedVisible = arCameraEnabled && hasCameraPermission && arCameraError == null

    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var selectedObject by remember { mutableStateOf<CelestialObject?>(null) }
    var highlightedConstellation by remember { mutableStateOf<ConstellationSummary?>(null) }

    // Pulsing animation for highlighted target beacon on the 3D map
    val infiniteTransition = rememberInfiniteTransition(label = "highlight_pulse")
    val pulseFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_ring"
    )

    val allConstellations = remember(uiState.stars, uiState.nebulae, uiState.galaxies) {
        CelestialSearchEngine.buildConstellations(uiState.stars + uiState.nebulae + uiState.galaxies)
    }

    val searchItems = remember(searchQuery, uiState.stars, uiState.planets, uiState.nebulae, uiState.galaxies) {
        CelestialSearchEngine.search(
            query = searchQuery,
            stars = uiState.stars,
            planets = uiState.planets,
            nebulae = uiState.nebulae,
            galaxies = uiState.galaxies
        )
    }

    fun focusOnObject(target: CelestialObject) {
        liveCompassMode = false
        if (target.category == CelestialCategory.NEBULA || target.category == CelestialCategory.GALAXY) {
            showDeepSky = true
        }
        cameraAzDeg = target.azimuthDeg.toFloat()
        cameraAltDeg = target.altitudeDeg.toFloat().coerceIn(-65f, 86f)
        selectedObject = target
        highlightedConstellation = null
        isSearchOpen = false
    }

    fun focusOnConstellation(summary: ConstellationSummary) {
        liveCompassMode = false
        showConstellations = true
        cameraAzDeg = summary.centerAzDeg.toFloat()
        cameraAltDeg = summary.centerAltDeg.toFloat().coerceIn(-60f, 84f)
        highlightedConstellation = summary
        selectedObject = null
        isSearchOpen = false
    }

    // Jump camera when user taps "Locate in 3D" from another tab
    LaunchedEffect(uiState.focusedObjectIn3D) {
        val target = uiState.focusedObjectIn3D
        if (target != null) {
            focusOnObject(target)
            onClearFocusedObject()
        }
    }

    // Jump camera when user highlights a constellation from Targets search
    LaunchedEffect(uiState.focusedConstellationIn3D, allConstellations) {
        val constName = uiState.focusedConstellationIn3D
        if (constName != null) {
            val match = allConstellations.firstOrNull { it.name.equals(constName, ignoreCase = true) }
            if (match != null) {
                focusOnConstellation(match)
            }
            onClearFocusedConstellation()
        }
    }

    // Keep highlighted object/constellation fresh when time scrubber changes
    LaunchedEffect(uiState.stars, uiState.planets, uiState.nebulae, uiState.galaxies) {
        selectedObject?.let { current ->
            val updated = (uiState.stars + uiState.planets + uiState.nebulae + uiState.galaxies)
                .firstOrNull { it.id == current.id }
            if (updated != null) selectedObject = updated
        }
        highlightedConstellation?.let { current ->
            val updated = allConstellations.firstOrNull { it.name == current.name }
            if (updated != null) highlightedConstellation = updated
        }
    }

    // Track live hardware compass when enabled
    LaunchedEffect(liveCompassMode, uiState.compass) {
        if (liveCompassMode && uiState.compass.isSensorLive) {
            cameraAzDeg = uiState.compass.azimuthDeg
            cameraAltDeg = uiState.compass.pitchDeg.coerceIn(-15f, 88f)
        }
    }

    val allObjects = remember(uiState.stars, uiState.planets, uiState.nebulae, uiState.galaxies, showDeepSky) {
        buildList {
            addAll(uiState.stars)
            addAll(uiState.planets)
            if (showDeepSky) {
                addAll(uiState.nebulae)
                addAll(uiState.galaxies)
            }
        }
    }

    val starLookup = remember(uiState.stars) { uiState.stars.associateBy { it.id } }

    val ambientStars = remember {
        val list = mutableListOf<Triple<Double, Double, Float>>()
        var seed = 42197L
        repeat(220) {
            seed = (seed * 1664525L + 1013904223L) and 0x7FFFFFFFL
            val ra = (seed % 2400) / 100.0
            seed = (seed * 1664525L + 1013904223L) and 0x7FFFFFFFL
            val sinDec = ((seed % 2000) / 1000.0) - 1.0
            val dec = kotlin.math.asin(sinDec.coerceIn(-0.99, 0.99)) * 180.0 / PI
            seed = (seed * 1664525L + 1013904223L) and 0x7FFFFFFFL
            val alpha = 0.2f + ((seed % 60) / 100f)
            list.add(Triple(ra, dec, alpha))
        }
        list
    }

    val hitTargets = remember { mutableListOf<Pair<CelestialObject, Offset>>() }

    val labelPaint = remember(astro.isNightVision, cs.onSurface) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 30f
            color = cs.onSurface.toArgb()
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        }
    }
    val highlightLabelPaint = remember(astro.goldAccent) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 34f
            color = astro.goldAccent.toArgb()
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        }
    }
    val subLabelPaint = remember(astro.cyanAccent) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 25f
            color = astro.cyanAccent.toArgb()
        }
    }
    val cardinalPaint = remember(astro.goldAccent) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 38f
            color = astro.goldAccent.toArgb()
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.MONOSPACE, android.graphics.Typeface.BOLD)
        }
    }

    val constellationNamePaint = remember(astro.cyanAccent) {
        android.graphics.Paint().apply {
            isAntiAlias = true
            textSize = 28f
            color = astro.cyanAccent.copy(alpha = 0.88f).toArgb()
            textAlign = android.graphics.Paint.Align.CENTER
            typeface = android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (astro.isNightVision) Color(0xFF050000) else Color(0xFF040711))
    ) {
        // Live CameraX AR Night Sky Feed underneath the transparent celestial overlay
        if (isLiveArFeedVisible) {
            ArCameraPreview(
                redNightMode = astro.isNightVision,
                onCameraError = { err ->
                    arCameraError = err
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("ar_camera_preview")
            )
        }

        // 3D Celestial Sphere & AR Constellation Overlay Canvas
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("sky_map_3d_canvas")
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val isPinching = zoom != 1f && zoom.isFinite() && zoom > 0f
                        if (isPinching) {
                            fovDeg = (fovDeg / zoom).coerceIn(22f, 110f)
                        }
                        if (pan != Offset.Zero && (!isPinching || pan.getDistance() > 8f)) {
                            liveCompassMode = false
                            val sensitivity = fovDeg / 560f
                            cameraAzDeg = ((cameraAzDeg - pan.x * sensitivity) % 360f + 360f) % 360f
                            cameraAltDeg = (cameraAltDeg + pan.y * sensitivity).coerceIn(-68f, 89f)
                        }
                    }
                }
                .pointerInput(allObjects) {
                    detectTapGestures { tapOffset ->
                        if (isSearchOpen) {
                            isSearchOpen = false
                            return@detectTapGestures
                        }
                        var nearest: CelestialObject? = null
                        var bestDist = 72f
                        for ((obj, pos) in hitTargets) {
                            val d = hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                            if (d < bestDist) {
                                bestDist = d
                                nearest = obj
                            }
                        }
                        selectedObject = nearest
                        if (nearest != null) highlightedConstellation = null
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val focal = (w.coerceAtMost(h) / (2f * tan((fovDeg * PI / 360.0)).toFloat()))

            if (!isLiveArFeedVisible) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = if (astro.isNightVision) {
                            listOf(Color(0xFF040000), Color(0xFF120202), Color(0xFF1D0303))
                        } else {
                            listOf(Color(0xFF03060F), Color(0xFF091229), Color(0xFF101C3A))
                        }
                    )
                )
            }

            val camAz = cameraAzDeg * PI / 180.0
            val camAlt = cameraAltDeg * PI / 180.0
            val fx = cos(camAlt) * sin(camAz)
            val fy = cos(camAlt) * cos(camAz)
            val fz = sin(camAlt)
            val rx = cos(camAz)
            val ry = -sin(camAz)
            val rz = 0.0
            val ux = -sin(camAlt) * sin(camAz)
            val uy = -sin(camAlt) * cos(camAz)
            val uz = cos(camAlt)

            fun projectAltAz(altDeg: Double, azDeg: Double): ProjectedPoint {
                val a = altDeg * PI / 180.0
                val az = azDeg * PI / 180.0
                val vx = cos(a) * sin(az)
                val vy = cos(a) * cos(az)
                val vz = sin(a)

                val depth = (vx * fx + vy * fy + vz * fz).toFloat()
                if (depth <= 0.08f) return ProjectedPoint(0f, 0f, false, depth)

                val px = (vx * rx + vy * ry + vz * rz).toFloat()
                val py = (vx * ux + vy * uy + vz * uz).toFloat()

                val sx = w / 2f + (px / depth) * focal
                val sy = h / 2f - (py / depth) * focal
                val onScreen = sx > -160f && sx < w + 160f && sy > -160f && sy < h + 160f
                return ProjectedPoint(sx, sy, onScreen, depth)
            }

            // 1. 3D Altitude & Azimuth Celestial Grid
            if (showGrid) {
                val gridColor = astro.cyanAccent.copy(alpha = 0.14f)
                listOf(0.0, 30.0, 60.0).forEach { altRing ->
                    val ringStroke = if (altRing == 0.0) 2.2.dp.toPx() else 1.dp.toPx()
                    val ringColor = if (altRing == 0.0) astro.goldAccent.copy(alpha = 0.45f) else gridColor
                    var prev: ProjectedPoint? = null
                    for (azStep in 0..360 step 5) {
                        val cur = projectAltAz(altRing, azStep.toDouble())
                        if (prev != null && prev.visible && cur.visible && hypot(cur.x - prev.x, cur.y - prev.y) < w * 0.6f) {
                            drawLine(ringColor, Offset(prev.x, prev.y), Offset(cur.x, cur.y), strokeWidth = ringStroke)
                        }
                        prev = cur
                    }
                }
                for (azLine in 0 until 360 step 45) {
                    var prev: ProjectedPoint? = null
                    for (altStep in 0..90 step 6) {
                        val cur = projectAltAz(altStep.toDouble(), azLine.toDouble())
                        if (prev != null && prev.visible && cur.visible && hypot(cur.x - prev.x, cur.y - prev.y) < h * 0.6f) {
                            drawLine(gridColor, Offset(prev.x, prev.y), Offset(cur.x, cur.y), strokeWidth = 1.dp.toPx())
                        }
                        prev = cur
                    }
                }
                val effectiveTime = uiState.currentTimeMillis + (uiState.skyTimeOffsetHours * 3600_000f).toLong()
                var prevEcl: ProjectedPoint? = null
                val eclColor = astro.goldAccent.copy(alpha = 0.25f)
                for (raStep in 0..24) {
                    val raH = raStep.toDouble()
                    val decD = 23.44 * sin(raH * 15.0 * PI / 180.0)
                    val (alt, az) = AstronomyEngine.equatorialToHorizontal(
                        raH, decD, uiState.location.latitude, uiState.location.longitude, effectiveTime
                    )
                    val cur = projectAltAz(alt, az)
                    if (prevEcl != null && prevEcl.visible && cur.visible && hypot(cur.x - prevEcl.x, cur.y - prevEcl.y) < w * 0.6f) {
                        drawLine(
                            color = eclColor,
                            start = Offset(prevEcl.x, prevEcl.y),
                            end = Offset(cur.x, cur.y),
                            strokeWidth = 1.3.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                        )
                    }
                    prevEcl = cur
                }
            }

            // 2. Ambient Faint Starfield (only in 3D dome mode so live AR sky stays crystal clear)
            if (!isLiveArFeedVisible) {
                val effectiveTime = uiState.currentTimeMillis + (uiState.skyTimeOffsetHours * 3600_000f).toLong()
                val ambientColor = if (astro.isNightVision) astro.goldAccent else Color(0xFFDCE8FF)
                ambientStars.forEach { (ra, dec, alpha) ->
                    val (alt, az) = AstronomyEngine.equatorialToHorizontal(
                        ra, dec, uiState.location.latitude, uiState.location.longitude, effectiveTime
                    )
                    if (alt > -5.0) {
                        val pt = projectAltAz(alt, az)
                        if (pt.visible) {
                            drawCircle(
                                color = ambientColor.copy(alpha = alpha * if (alt < 0) 0.25f else 0.7f),
                                radius = 1.4.dp.toPx(),
                                center = Offset(pt.x, pt.y)
                            )
                        }
                    }
                }
            }

            // 3. Constellation Stick Lines (boosted luminous AR projection + golden search highlight)
            if (showConstellations || highlightedConstellation != null) {
                val activeConstName = highlightedConstellation?.name
                AstronomyCatalog.constellationLines.forEach { seg ->
                    val isHighlightedSeg = activeConstName != null &&
                        seg.constellationName.equals(activeConstName, ignoreCase = true)
                    if (!showConstellations && !isHighlightedSeg) return@forEach

                    val s1 = starLookup[seg.fromStarId]
                    val s2 = starLookup[seg.toStarId]
                    if (s1 != null && s2 != null) {
                        val p1 = projectAltAz(s1.altitudeDeg, s1.azimuthDeg)
                        val p2 = projectAltAz(s2.altitudeDeg, s2.azimuthDeg)
                        if (p1.visible && p2.visible && hypot(p1.x - p2.x, p1.y - p2.y) < w * 0.85f) {
                            if (isHighlightedSeg) {
                                drawLine(
                                    color = astro.goldAccent.copy(alpha = 0.40f),
                                    start = Offset(p1.x, p1.y),
                                    end = Offset(p2.x, p2.y),
                                    strokeWidth = 7.dp.toPx()
                                )
                                drawLine(
                                    color = astro.goldAccent,
                                    start = Offset(p1.x, p1.y),
                                    end = Offset(p2.x, p2.y),
                                    strokeWidth = 2.6.dp.toPx()
                                )
                            } else if (isLiveArFeedVisible) {
                                // Crisp AR constellation glow over live camera feed
                                drawLine(
                                    color = astro.cyanAccent.copy(alpha = 0.24f),
                                    start = Offset(p1.x, p1.y),
                                    end = Offset(p2.x, p2.y),
                                    strokeWidth = 5.dp.toPx()
                                )
                                drawLine(
                                    color = astro.cyanAccent.copy(alpha = 0.85f),
                                    start = Offset(p1.x, p1.y),
                                    end = Offset(p2.x, p2.y),
                                    strokeWidth = 1.9.dp.toPx()
                                )
                            } else {
                                drawLine(
                                    color = astro.cyanAccent.copy(alpha = 0.34f),
                                    start = Offset(p1.x, p1.y),
                                    end = Offset(p2.x, p2.y),
                                    strokeWidth = 1.4.dp.toPx()
                                )
                            }
                        }
                    }
                }

                // In AR mode, label every visible mapped constellation directly on the live camera feed
                if (isLiveArFeedVisible && showLabels) {
                    val mappedConstellations = setOf(
                        "Orion", "Ursa Major", "Cassiopeia", "Canis Major",
                        "Cygnus", "Gemini", "Taurus", "Perseus", "Leo"
                    )
                    allConstellations
                        .filter { it.name in mappedConstellations && it.isVisible && it.name != activeConstName }
                        .forEach { c ->
                            val cp = projectAltAz(c.centerAltDeg, c.centerAzDeg)
                            if (cp.visible) {
                                drawContext.canvas.nativeCanvas.drawText(
                                    c.name.uppercase(),
                                    cp.x,
                                    cp.y - 10.dp.toPx(),
                                    constellationNamePaint
                                )
                            }
                        }
                }
            }

            // 4. Plot Stars, Planets, Nebulae & Galaxies + Animated Highlight Reticle
            hitTargets.clear()
            val activeConstName = highlightedConstellation?.name
            allObjects.forEach { obj ->
                val pt = projectAltAz(obj.altitudeDeg, obj.azimuthDeg)
                if (!pt.visible) return@forEach

                val offset = Offset(pt.x, pt.y)
                hitTargets.add(Pair(obj, offset))

                val isSelected = selectedObject?.id == obj.id
                val isInHighlightedConstellation = activeConstName != null &&
                    obj.constellation.equals(activeConstName, ignoreCase = true)
                val baseColor = if (astro.isNightVision) astro.goldAccent else obj.spectralColor
                val dimAlpha = if (obj.isAboveHorizon || isSelected || isInHighlightedConstellation) 1f else 0.35f

                when (obj.category) {
                    CelestialCategory.STAR -> {
                        val r = ((4.8 - obj.magnitude.coerceIn(-1.5, 3.5)) * 1.45).toFloat().dp.toPx().coerceAtLeast(2.4.dp.toPx())
                        drawCircle(baseColor.copy(alpha = 0.24f * dimAlpha), radius = r * 2.4f, center = offset)
                        drawCircle(baseColor.copy(alpha = dimAlpha), radius = r, center = offset)
                    }
                    CelestialCategory.PLANET -> {
                        val r = 6.dp.toPx()
                        drawCircle(baseColor.copy(alpha = 0.3f * dimAlpha), radius = r * 2.2f, center = offset)
                        drawCircle(baseColor.copy(alpha = dimAlpha), radius = r, center = offset)
                        if (obj.id == "saturn") {
                            drawLine(
                                color = baseColor.copy(alpha = dimAlpha),
                                start = Offset(pt.x - r * 2.1f, pt.y + r * 0.5f),
                                end = Offset(pt.x + r * 2.1f, pt.y - r * 0.5f),
                                strokeWidth = 2.dp.toPx()
                            )
                        }
                    }
                    CelestialCategory.NEBULA -> {
                        val r = 7.5.dp.toPx()
                        drawCircle(baseColor.copy(alpha = 0.22f * dimAlpha), radius = r * 1.8f, center = offset)
                        drawCircle(
                            color = baseColor.copy(alpha = 0.85f * dimAlpha),
                            radius = r,
                            center = offset,
                            style = Stroke(width = 1.6.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                        )
                    }
                    CelestialCategory.GALAXY -> {
                        val r = 7.dp.toPx()
                        drawCircle(baseColor.copy(alpha = 0.20f * dimAlpha), radius = r * 1.7f, center = offset)
                        drawOval(
                            color = baseColor.copy(alpha = 0.85f * dimAlpha),
                            topLeft = Offset(pt.x - r * 1.4f, pt.y - r * 0.7f),
                            size = androidx.compose.ui.geometry.Size(r * 2.8f, r * 1.4f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    }
                }

                // Highlight ring on every member of a searched constellation
                if (isInHighlightedConstellation) {
                    val pulseR = (12f + pulseFraction * 10f).dp.toPx()
                    drawCircle(
                        color = astro.goldAccent.copy(alpha = (1f - pulseFraction) * 0.65f),
                        radius = pulseR,
                        center = offset,
                        style = Stroke(width = 1.6.dp.toPx())
                    )
                    drawCircle(
                        color = astro.goldAccent.copy(alpha = 0.85f),
                        radius = 10.dp.toPx(),
                        center = offset,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                // Prominent pulsing beacon & crosshair reticle on searched/tapped object
                if (isSelected) {
                    val outerPulseRadius = (18f + pulseFraction * 22f).dp.toPx()
                    drawCircle(
                        color = astro.goldAccent.copy(alpha = (1f - pulseFraction) * 0.75f),
                        radius = outerPulseRadius,
                        center = offset,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val innerR = 18.dp.toPx()
                    drawCircle(
                        color = astro.goldAccent,
                        radius = innerR,
                        center = offset,
                        style = Stroke(width = 2.2.dp.toPx())
                    )
                    val tickOuter = 26.dp.toPx()
                    val tickInner = 14.dp.toPx()
                    drawLine(astro.goldAccent, Offset(pt.x - tickOuter, pt.y), Offset(pt.x - tickInner, pt.y), 2.dp.toPx())
                    drawLine(astro.goldAccent, Offset(pt.x + tickInner, pt.y), Offset(pt.x + tickOuter, pt.y), 2.dp.toPx())
                    drawLine(astro.goldAccent, Offset(pt.x, pt.y - tickOuter), Offset(pt.x, pt.y - tickInner), 2.dp.toPx())
                    drawLine(astro.goldAccent, Offset(pt.x, pt.y + tickInner), Offset(pt.x, pt.y + tickOuter), 2.dp.toPx())
                }

                val shouldDrawLabel = isSelected || isInHighlightedConstellation || (showLabels && (
                    obj.category == CelestialCategory.PLANET ||
                        obj.category == CelestialCategory.NEBULA ||
                        obj.category == CelestialCategory.GALAXY ||
                        obj.magnitude <= 1.25
                    ) && obj.isAboveHorizon)

                if (shouldDrawLabel) {
                    val paint = when {
                        isSelected || isInHighlightedConstellation -> highlightLabelPaint
                        obj.category == CelestialCategory.PLANET -> labelPaint
                        else -> subLabelPaint
                    }
                    drawContext.canvas.nativeCanvas.drawText(
                        obj.name,
                        pt.x + if (isSelected) 22.dp.toPx() else 12.dp.toPx(),
                        pt.y + 4.dp.toPx(),
                        paint
                    )
                }
            }

            // 5. Highlighted Constellation Centroid Label & Beacon
            highlightedConstellation?.let { summary ->
                val cp = projectAltAz(summary.centerAltDeg, summary.centerAzDeg)
                if (cp.visible) {
                    val beaconR = (28f + pulseFraction * 26f).dp.toPx()
                    drawCircle(
                        color = astro.goldAccent.copy(alpha = (1f - pulseFraction) * 0.55f),
                        radius = beaconR,
                        center = Offset(cp.x, cp.y),
                        style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f)))
                    )
                    drawContext.canvas.nativeCanvas.drawText(
                        summary.name.uppercase(),
                        cp.x + 14.dp.toPx(),
                        cp.y - 12.dp.toPx(),
                        highlightLabelPaint
                    )
                }
            }

            // 6. Moon in 3D Sky
            val moonPt = projectAltAz(uiState.moonInfo.altitudeDeg, uiState.moonInfo.azimuthDeg)
            if (moonPt.visible) {
                val mOffset = Offset(moonPt.x, moonPt.y)
                val mr = 13.dp.toPx()
                drawCircle(astro.goldAccent.copy(alpha = 0.25f), radius = mr * 2.1f, center = mOffset)
                drawCircle(astro.goldAccent, radius = mr, center = mOffset)
                if (showLabels) {
                    drawContext.canvas.nativeCanvas.drawText(
                        "Moon (${uiState.moonInfo.illuminationPercent}%)",
                        moonPt.x + mr + 8.dp.toPx(),
                        moonPt.y + 4.dp.toPx(),
                        labelPaint
                    )
                }
            }

            // 7. Cardinal Horizon Markers
            val cardinals = listOf(
                0.0 to "N", 45.0 to "NE", 90.0 to "E", 135.0 to "SE",
                180.0 to "S", 225.0 to "SW", 270.0 to "W", 315.0 to "NW"
            )
            cardinals.forEach { (az, label) ->
                val cp = projectAltAz(1.5, az)
                if (cp.visible) {
                    drawContext.canvas.nativeCanvas.drawText(label, cp.x, cp.y, cardinalPaint)
                }
            }

            // Center aiming reticle
            val cx = w / 2f
            val cy = h / 2f
            val retColor = astro.cyanAccent.copy(alpha = 0.45f)
            drawCircle(retColor, radius = 14.dp.toPx(), center = Offset(cx, cy), style = Stroke(1.dp.toPx()))
            drawLine(retColor, Offset(cx - 20.dp.toPx(), cy), Offset(cx - 10.dp.toPx(), cy), 1.dp.toPx())
            drawLine(retColor, Offset(cx + 10.dp.toPx(), cy), Offset(cx + 20.dp.toPx(), cy), 1.dp.toPx())
        }

        // TOP HUD: Direction Telemetry + Search Button + Zoom/Compass + Layer Chips + Expandable Search Overlay
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            androidx.compose.material3.Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.90f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = buildString {
                                if (isLiveArFeedVisible) append("AR LIVE · ")
                                append("${cameraAzDeg.toInt()}° ${AstronomyEngine.cardinalDirection(cameraAzDeg.toDouble())} · ALT ${cameraAltDeg.toInt()}°")
                            },
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isLiveArFeedVisible) astro.goldAccent else astro.cyanAccent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${uiState.location.formattedShortLatLon()} · FOV ${fovDeg.toInt()}° · Pinch to zoom",
                            style = MaterialTheme.typography.labelSmall,
                            color = cs.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = { toggleArCameraMode() },
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    if (isLiveArFeedVisible) astro.goldAccent.copy(alpha = 0.24f) else cs.surfaceVariant.copy(alpha = 0.7f),
                                    CircleShape
                                )
                                .testTag("sky_ar_toggle_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CameraAlt,
                                contentDescription = stringResource(R.string.cd_ar_mode),
                                tint = if (isLiveArFeedVisible) astro.goldAccent else astro.cyanAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { isSearchOpen = !isSearchOpen },
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    if (isSearchOpen) astro.goldAccent.copy(alpha = 0.24f) else cs.surfaceVariant.copy(alpha = 0.7f),
                                    CircleShape
                                )
                                .testTag("sky_map_search_button")
                        ) {
                            Icon(
                                imageVector = if (isSearchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search stars, constellations, or deep-sky objects",
                                tint = astro.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = {
                                if (uiState.compass.isSensorLive) {
                                    liveCompassMode = !liveCompassMode
                                } else {
                                    cameraAzDeg = 180f
                                    cameraAltDeg = 35f
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    if (liveCompassMode) astro.cyanAccent.copy(alpha = 0.22f) else cs.surfaceVariant.copy(alpha = 0.7f),
                                    CircleShape
                                )
                                .testTag("sky_compass_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (liveCompassMode) Icons.Rounded.MyLocation else Icons.Rounded.Explore,
                                contentDescription = "Toggle live compass sky tracking",
                                tint = if (liveCompassMode) astro.cyanAccent else astro.goldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Celestial Search Panel right over the 3D Sky Map
            AnimatedVisibility(visible = isSearchOpen) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = cs.surface.copy(alpha = 0.96f)),
                    border = BorderStroke(1.dp, astro.goldAccent.copy(alpha = 0.7f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = {
                                Text(
                                    "Search stars, constellations, M31, M42, Jupiter…",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = astro.goldAccent)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sky_search_input")
                        )

                        // Quick suggestion chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("Orion", "Ursa Major", "Andromeda", "M42", "Jupiter", "Sirius", "Polaris").forEach { quick ->
                                FilterChip(
                                    selected = searchQuery.equals(quick, ignoreCase = true),
                                    onClick = { searchQuery = quick },
                                    label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        if (searchItems.isEmpty()) {
                            Text(
                                text = "No matching star, constellation, or deep-sky object found.",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 230.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(searchItems, key = { it.key }) { item ->
                                    SkySearchResultRow(
                                        item = item,
                                        onClick = {
                                            when (item) {
                                                is CelestialSearchItem.ObjectMatch -> focusOnObject(item.obj)
                                                is CelestialSearchItem.ConstellationMatch -> focusOnConstellation(item.summary)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!isSearchOpen) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SkyLayerChip("Constellations", showConstellations, { showConstellations = !showConstellations })
                    SkyLayerChip("Deep Sky", showDeepSky, { showDeepSky = !showDeepSky })
                    SkyLayerChip("Grid", showGrid, { showGrid = !showGrid })
                    SkyLayerChip("Labels", showLabels, { showLabels = !showLabels })
                }

                // Graceful inline message if device has no camera or camera failed to bind
                if (arCameraError != null) {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = cs.surface.copy(alpha = 0.92f)),
                        border = BorderStroke(1.dp, astro.statusFair)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "AR Camera unavailable: $arCameraError (Showing 3D Sky Dome)",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    arCameraError = null
                                    arCameraEnabled = false
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss camera error", tint = cs.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Camera Permission Prompt Card when user denied permission for AR Mode
        if (showCameraPermissionPrompt && !hasCameraPermission) {
            Card(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = cs.surface.copy(alpha = 0.96f)),
                border = BorderStroke(1.dp, astro.goldAccent)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        tint = astro.goldAccent,
                        modifier = Modifier.size(32.dp)
                    )
                    Text(
                        text = stringResource(R.string.ar_permission_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = cs.onSurface
                    )
                    Text(
                        text = stringResource(R.string.ar_permission_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showCameraPermissionPrompt = false },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text(stringResource(R.string.ar_back_to_3d))
                        }
                        Button(
                            onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.height(48.dp).testTag("grant_ar_camera_button")
                        ) {
                            Text(stringResource(R.string.ar_grant_camera))
                        }
                    }
                }
            }
        }

        // FLOATING RIGHT-EDGE ZOOM PILL (Clean companion to two-finger pinch-to-zoom)
        if (!isSearchOpen) {
            androidx.compose.material3.Surface(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp),
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.88f),
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    IconButton(
                        onClick = { fovDeg = (fovDeg - 12f).coerceIn(22f, 110f) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("sky_zoom_in_button")
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = "Zoom in sky map",
                            tint = cs.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .height(1.dp)
                            .background(cs.outlineVariant)
                    )
                    IconButton(
                        onClick = { fovDeg = (fovDeg + 12f).coerceIn(22f, 110f) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("sky_zoom_out_button")
                    ) {
                        Icon(
                            Icons.Rounded.Remove,
                            contentDescription = "Zoom out sky map",
                            tint = cs.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // BOTTOM OVERLAY: Highlighted Object OR Constellation Telemetry Card + Time Scrubber
        // Cleared cleanly above the Android 17 Floating Pill Navigation Dock
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = selectedObject != null) {
                selectedObject?.let { obj ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = cs.surface.copy(alpha = 0.94f)),
                        border = BorderStroke(1.dp, astro.goldAccent)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${obj.name} (${obj.catalogId})",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = "${obj.category.label} · ${obj.constellation} · ${obj.distanceLabel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = astro.goldAccent
                                    )
                                }
                                IconButton(
                                    onClick = { selectedObject = null },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Close target details", tint = cs.onSurfaceVariant)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = obj.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                val horizonTag = if (obj.isAboveHorizon) {
                                    "ALT ${obj.altitudeDeg.toInt()}° · AZ ${obj.azimuthDeg.toInt()}° (${obj.cardinalDirection})"
                                } else {
                                    "Below Horizon (${obj.altitudeDeg.toInt()}° · ${obj.cardinalDirection})"
                                }
                                Text(
                                    text = horizonTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (obj.isAboveHorizon) astro.cyanAccent else astro.statusFair
                                )
                                Text(
                                    text = "Mag %.1f · %s".format(obj.magnitude, obj.equipmentTip),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = cs.onSurface
                                )
                            }
                        }
                    }
                }
            }

            AnimatedVisibility(visible = highlightedConstellation != null) {
                highlightedConstellation?.let { summary ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = cs.surface.copy(alpha = 0.94f)),
                        border = BorderStroke(1.dp, astro.goldAccent)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = buildString {
                                            append(summary.name)
                                            if (summary.alias != null) append(" · ${summary.alias}")
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = "Constellation Highlighted · ${summary.memberObjects.size} mapped objects",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = astro.goldAccent
                                    )
                                }
                                IconButton(
                                    onClick = { highlightedConstellation = null },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear constellation highlight", tint = cs.onSurfaceVariant)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Includes: ${summary.memberObjects.take(5).joinToString(", ") { it.name }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "CENTER ALT ${summary.centerAltDeg.toInt()}° · AZ ${summary.centerAzDeg.toInt()}° (${summary.cardinalDirection})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = astro.cyanAccent
                                )
                                Text(
                                    text = if (summary.isVisible) "Visible Now" else "Below Horizon",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (summary.isVisible) astro.statusPrime else astro.statusFair
                                )
                            }
                        }
                    }
                }
            }

            // Expressive Pill Sky Time Scrubber (+0h .. +12h)
            androidx.compose.material3.Surface(
                shape = CircleShape,
                color = cs.surfaceContainerHigh.copy(alpha = 0.90f),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = astro.goldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.skyTimeOffsetHours == 0f) "NOW" else "+%.1fh".format(uiState.skyTimeOffsetHours),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = astro.goldAccent,
                        modifier = Modifier
                            .width(50.dp)
                            .clickable { onTimeOffsetChanged(0f) }
                    )
                    Slider(
                        value = uiState.skyTimeOffsetHours,
                        onValueChange = onTimeOffsetChanged,
                        valueRange = 0f..12f,
                        steps = 23,
                        colors = SliderDefaults.colors(
                            thumbColor = astro.goldAccent,
                            activeTrackColor = astro.cyanAccent,
                            inactiveTrackColor = astro.cardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sky_time_scrubber")
                    )
                }
            }
        }
    }
}

@Composable
private fun SkySearchResultRow(
    item: CelestialSearchItem,
    onClick: () -> Unit
) {
    val astro = LocalAstroColors.current
    val cs = MaterialTheme.colorScheme
    val badgeColor = when (item) {
        is CelestialSearchItem.ConstellationMatch -> astro.goldAccent
        is CelestialSearchItem.ObjectMatch -> when (item.obj.category) {
            CelestialCategory.PLANET -> astro.goldAccent
            CelestialCategory.NEBULA -> astro.cyanAccent
            CelestialCategory.GALAXY -> astro.violetAccent
            CelestialCategory.STAR -> cs.onSurface
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(astro.cardElevated, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("sky_search_result_${item.key}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = cs.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeColor
                    )
                }
            }
            Text(
                text = item.subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (item.isAboveHorizon) "${item.altitudeDeg.toInt()}° ${item.cardinalDirection}" else "Below",
                style = MaterialTheme.typography.labelMedium,
                color = if (item.isAboveHorizon) astro.cyanAccent else cs.onSurfaceVariant
            )
            Text(
                text = "Highlight",
                style = MaterialTheme.typography.labelSmall,
                color = astro.goldAccent
            )
        }
    }
}

@Composable
private fun SkyLayerChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = if (selected) CircleShape else RoundedCornerShape(14.dp),
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = cs.surfaceContainerHigh.copy(alpha = 0.86f),
            labelColor = cs.onSurfaceVariant,
            selectedContainerColor = cs.secondaryContainer,
            selectedLabelColor = cs.onSecondaryContainer
        ),
        border = null
    )
}
