package com.jlsw.calorietracker.data.sensor

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.jlsw.calorietracker.data.local.HealthRepository
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

class StepCounterManager(
    private val context: Context,
    private val repository: HealthRepository
) {
    private val sensorManager: SensorManager? =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val stepSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)

    fun isHardwareSensorAvailable(): Boolean = stepSensor != null

    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    /**
     * Reads one hardware step-counter sample with a short timeout (1.5s) to avoid battery drain.
     */
    suspend fun syncTodayStepsOnce(): Boolean {
        val manager = sensorManager ?: return false
        val sensor = stepSensor ?: return false
        if (!hasPermission()) return false

        val reading = withTimeoutOrNull(1_500L) {
            suspendCancellableCoroutine<Long?> { cont ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val value = event?.values?.firstOrNull()?.toLong()
                        manager.unregisterListener(this)
                        if (cont.isActive) cont.resume(value)
                    }

                    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
                }
                val registered = manager.registerListener(
                    listener,
                    sensor,
                    SensorManager.SENSOR_DELAY_NORMAL
                )
                if (!registered) {
                    if (cont.isActive) cont.resume(null)
                } else {
                    cont.invokeOnCancellation { manager.unregisterListener(listener) }
                }
            }
        } ?: return false

        repository.applyHardwareStepSensorReading(reading)
        return true
    }
}
