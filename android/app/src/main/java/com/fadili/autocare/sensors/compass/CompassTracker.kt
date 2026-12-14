package com.fadili.autocare.sensors.compass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
//import kotlin.math.toDegrees

class CompassTracker(context: Context) : SensorEventListener {

    private val manager = context.getSystemService(
        Context.SENSOR_SERVICE
    ) as SensorManager

    private val accelerometer = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val gravity = FloatArray(3)
    private val magnetic = FloatArray(3)
    private var hasGravity = false
    private var hasMagnetic = false
    private var onHeading: ((Float) -> Unit)? = null

    fun startTracking(callback: (Float) -> Unit): Boolean {
        stopTracking()

        if (accelerometer == null || magnetometer == null) return false
        onHeading = callback

        val a = manager.registerListener(
            this, accelerometer, SensorManager.SENSOR_DELAY_UI
        )
        val m = manager.registerListener(
            this, magnetometer, SensorManager.SENSOR_DELAY_UI
        )

        if (!a || !m) {
            stopTracking()
            return false
        }
        return true
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ACCELEROMETER -> {
                event.values.copyInto(gravity, endIndex = 3)
                hasGravity = true
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                event.values.copyInto(magnetic, endIndex = 3)
                hasMagnetic = true
            }
        }

        if (!hasGravity || !hasMagnetic) return

        val rotation = FloatArray(9)
        val orientation = FloatArray(3)

        if (SensorManager.getRotationMatrix(rotation, null, gravity, magnetic)) {
            SensorManager.getOrientation(rotation, orientation)

            // Azimuth: phone heading relative to magnetic north.
            val degrees = Math.toDegrees(orientation[0].toDouble()).toFloat()
            val heading = (degrees + 360f) % 360f
            onHeading?.invoke(heading)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    fun stopTracking() {
        manager.unregisterListener(this)
        onHeading = null
        hasGravity = false
        hasMagnetic = false
    }
}
