package com.example.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.data.astronomy.AstronomyEngine
import com.example.data.model.SkyCompassReading
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.PI

/**
 * Streams smooth live sky heading (Azimuth 0..360° and Pitch altitude -90..+90°)
 * from the device's rotation vector sensor (or accelerometer + magnetometer fallback).
 */
class SkyCompassSensor(private val context: Context) {

    fun readings(): Flow<SkyCompassReading> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        if (sensorManager == null) {
            trySend(SkyCompassReading(isSensorLive = false))
            awaitClose { }
            return@callbackFlow
        }

        val rotationSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val accelSensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val magSensor = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

        if (rotationSensor == null && (accelSensor == null || magSensor == null)) {
            trySend(SkyCompassReading(isSensorLive = false))
            awaitClose { }
            return@callbackFlow
        }

        val rotMatrix = FloatArray(9)
        val remappedMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var lastAccel: FloatArray? = null
        var lastMag: FloatArray? = null

        var smoothedAz = 180f
        var smoothedPitch = 35f
        val alpha = 0.14f

        fun emitFromMatrix() {
            // Remap coordinate system so when phone is held upright pointing at sky, azimuth/pitch track the back of the device
            if (!SensorManager.remapCoordinateSystem(
                    rotMatrix,
                    SensorManager.AXIS_X,
                    SensorManager.AXIS_Z,
                    remappedMatrix
                )
            ) {
                return
            }
            SensorManager.getOrientation(remappedMatrix, orientation)
            if (!orientation[0].isFinite() || !orientation[1].isFinite()) return

            val rawAz = (((orientation[0] * 180.0 / PI) % 360.0) + 360.0).toFloat() % 360f
            val rawPitch = (-(orientation[1] * 180.0 / PI)).toFloat().coerceIn(-85f, 89f)
            if (!rawAz.isFinite() || !rawPitch.isFinite()) return

            // Shortest-angle low-pass smoothing for azimuth
            var deltaAz = rawAz - smoothedAz
            if (deltaAz > 180f) deltaAz -= 360f
            if (deltaAz < -180f) deltaAz += 360f
            smoothedAz = ((smoothedAz + alpha * deltaAz) % 360f + 360f) % 360f
            smoothedPitch = (smoothedPitch + alpha * (rawPitch - smoothedPitch)).coerceIn(-85f, 89f)

            trySend(
                SkyCompassReading(
                    azimuthDeg = smoothedAz,
                    pitchDeg = smoothedPitch,
                    cardinalLabel = AstronomyEngine.cardinalDirection(smoothedAz.toDouble()),
                    isSensorLive = true
                )
            )
        }

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                try {
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            val vals = event.values ?: return
                            if (vals.size < 3) return
                            // Some Android HALs (e.g., Samsung) emit 5 floats which can throw in getRotationMatrixFromVector
                            val safeVector = if (vals.size > 4) vals.copyOf(4) else vals
                            SensorManager.getRotationMatrixFromVector(rotMatrix, safeVector)
                            emitFromMatrix()
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            val vals = event.values ?: return
                            if (vals.size < 3) return
                            lastAccel = vals.clone()
                            val m = lastMag
                            if (m != null && SensorManager.getRotationMatrix(rotMatrix, null, vals, m)) {
                                emitFromMatrix()
                            }
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            val vals = event.values ?: return
                            if (vals.size < 3) return
                            lastMag = vals.clone()
                            val a = lastAccel
                            if (a != null && SensorManager.getRotationMatrix(rotMatrix, null, a, vals)) {
                                emitFromMatrix()
                            }
                        }
                    }
                } catch (_: Exception) {
                    // Ignore malformed hardware sensor frames to keep the UI crash-free
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        try {
            if (rotationSensor != null) {
                sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
            } else {
                sensorManager.registerListener(listener, accelSensor, SensorManager.SENSOR_DELAY_UI)
                sensorManager.registerListener(listener, magSensor, SensorManager.SENSOR_DELAY_UI)
            }
        } catch (_: Exception) {
            trySend(SkyCompassReading(isSensorLive = false))
        }

        awaitClose {
            try {
                sensorManager.unregisterListener(listener)
            } catch (_: Exception) {
            }
        }
    }
}
