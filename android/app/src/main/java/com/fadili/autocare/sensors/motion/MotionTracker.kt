package com.fadili.autocare.sensors.motion

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlin.math.sqrt

class MotionTracker(context: Context) {

    private val manager = context.getSystemService(
        Context.SENSOR_SERVICE
    ) as SensorManager

    private val accelerometer = manager.getDefaultSensor(
        Sensor.TYPE_ACCELEROMETER
    )

    private var listener: SensorEventListener? = null
    private val gravity = FloatArray(3)
    private var initialized = false
    private var lastEventTime = 0L

    fun startTracking(onMotion: (Double, Long) -> Unit): Boolean {
        stopTracking()
        val sensor = accelerometer ?: return false

        val motionListener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val alpha = 0.8f
                if (!initialized) {
                    for (i in 0..2) gravity[i] = event.values[i]
                    initialized = true
                    return
                }

                // Estimate gravity and subtract it.
                var sum = 0.0
                for (i in 0..2) {
                    gravity[i] = alpha * gravity[i] +
                        (1 - alpha) * event.values[i]
                    val linear = event.values[i] - gravity[i]
                    sum += linear * linear
                }

                val acceleration = sqrt(sum)
                val now = System.currentTimeMillis()

                // Threshold: 5 m/s², with 2 seconds between events.
                if (acceleration >= 5.0 && now - lastEventTime >= 2000L) {
                    lastEventTime = now
                    onMotion(acceleration, now)
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        val registered = manager.registerListener(
            motionListener, sensor, SensorManager.SENSOR_DELAY_GAME
        )
        if (registered) listener = motionListener
        return registered
    }

    fun stopTracking() {
        listener?.let { manager.unregisterListener(it) }
        listener = null
        initialized = false
        lastEventTime = 0L
        gravity.fill(0f)
    }
}
