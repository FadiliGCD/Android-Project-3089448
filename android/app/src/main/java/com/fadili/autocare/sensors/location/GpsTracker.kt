package com.fadili.autocare.sensors.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper

class GpsTracker(private val context: Context) {

    private val manager = context.getSystemService(
        Context.LOCATION_SERVICE
    ) as LocationManager

    private var listener: LocationListener? = null

    //Checking location permission
    fun hasPermission(): Boolean {
        return context.checkSelfPermission(
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun startTracking(
        onLocation: (Location) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasPermission()) {
            onError("Precise location permission is required.")
            return
        }

        if (!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
            onError("GPS is disabled. Enable location services.")
            return
        }

        stopTracking()

        val gpsListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                onLocation(location)
            }
        }

        listener = gpsListener

        try {
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L,
                0f,
                gpsListener,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            listener = null
            onError("Location permission was revoked.")
        }
    }

    fun stopTracking() {
        listener?.let { manager.removeUpdates(it) }
        listener = null
    }
}
