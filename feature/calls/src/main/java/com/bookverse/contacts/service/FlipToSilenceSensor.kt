package com.bookverse.contacts.service

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import com.bookverse.contacts.domain.call.FlipToSilenceDetector

internal class FlipToSilenceSensor(
    context: Context,
    private val onFaceDown: () -> Unit,
) : SensorEventListener {
    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val detector = FlipToSilenceDetector()

    fun start() {
        val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) ?: return
        sensorManager.registerListener(
            this,
            sensor,
            SensorManager.SENSOR_DELAY_UI,
            Handler(Looper.getMainLooper()),
        )
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        if (event.values.size < 3) return
        if (detector.onAcceleration(event.values[0], event.values[1], event.values[2], event.timestamp)) onFaceDown()
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
