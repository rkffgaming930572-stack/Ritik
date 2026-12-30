package com.example.camera

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.hardware.display.DisplayManager
import android.view.Display
import android.view.Surface
import com.example.model.HorizonState
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs
import kotlin.math.atan2

class HorizonLevelSensor(private val context: Context) {

    fun observeHorizon(): Flow<HorizonState> = callbackFlow {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val displayManager = context.getSystemService(DisplayManager::class.java)
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

        if (sensorManager == null || accelerometer == null) {
            trySend(HorizonState())
            close()
            return@callbackFlow
        }

        var smoothedRoll = 0f
        var smoothedPitch = 0f
        val alpha = 0.14f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val rawX = event.values[0]
                val rawY = event.values[1]
                val rawZ = event.values[2]

                val rotation = displayManager?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation
                    ?: Surface.ROTATION_0

                val (gx, gy) = when (rotation) {
                    Surface.ROTATION_90 -> -rawY to rawX
                    Surface.ROTATION_180 -> -rawX to -rawY
                    Surface.ROTATION_270 -> rawY to -rawX
                    else -> rawX to rawY
                }

                // Compute tilt relative to horizontal upright camera orientation
                val roll = Math.toDegrees(atan2(gx.toDouble(), gy.toDouble())).toFloat()
                val pitch = Math.toDegrees(
                    atan2(rawZ.toDouble(), kotlin.math.sqrt((gx * gx + gy * gy).toDouble()))
                ).toFloat()

                // Keep roll bounded around [-90, 90] when device is tilted upside down
                val normalizedRoll = when {
                    roll > 90f -> roll - 180f
                    roll < -90f -> roll + 180f
                    else -> roll
                }

                smoothedRoll += alpha * (normalizedRoll - smoothedRoll)
                smoothedPitch += alpha * (pitch - smoothedPitch)

                val isLevel = abs(smoothedRoll) < 1.2f && abs(smoothedPitch) < 65f
                trySend(
                    HorizonState(
                        rollDegrees = smoothedRoll,
                        pitchDegrees = smoothedPitch,
                        isLevel = isLevel,
                    )
                )
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_UI)
        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }
}
