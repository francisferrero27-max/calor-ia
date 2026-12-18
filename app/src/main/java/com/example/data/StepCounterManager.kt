package com.example.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class StepCounterManager(context: Context) {
    private val sensorManager =
        context.applicationContext.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepSensor: Sensor? =
        sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    val hasHardwareStepSensor: Boolean
        get() = stepSensor != null

    /**
     * Emits cumulative steps detected since session start from the hardware TYPE_STEP_COUNTER sensor.
     */
    fun observeHardwareSteps(): Flow<Int> = callbackFlow {
        val manager = sensorManager
        val sensor = stepSensor
        if (manager == null || sensor == null) {
            trySend(0)
            close()
            return@callbackFlow
        }

        var baseline: Float? = null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                val totalSinceBoot = event?.values?.firstOrNull() ?: return
                val base = baseline ?: totalSinceBoot.also { baseline = it }
                val delta = (totalSinceBoot - base).toInt().coerceAtLeast(0)
                trySend(delta)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        val registered = manager.registerListener(
            listener,
            sensor,
            SensorManager.SENSOR_DELAY_UI
        )
        if (!registered) {
            trySend(0)
        }
        awaitClose {
            manager.unregisterListener(listener)
        }
    }
}
