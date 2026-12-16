package com.example.parallaxlivewallpaper.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.Matrix
import androidx.annotation.SensorDelay
import com.example.parallaxlivewallpaper.model.SensorType
import com.example.parallaxlivewallpaper.model.WallpaperSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.launch

/**
 * Efficient sensor manager for live wallpaper parallax effect.
 * Uses low-pass filtering and optimized sensor rates for battery efficiency.
 */
class MotionSensorManager(
    private val context: Context,
    private val settings: WallpaperSettings,
    private val onOrientationChange: (Float, Float) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var sensor: Sensor? = null
    private var isRegistered = false
    
    // Rotation matrix and orientation values
    private val rotationMatrix = FloatArray(16)
    private val orientation = FloatArray(3)
    private val filteredOrientation = FloatArray(3)
    
    // Low-pass filter state
    private var isFirstReading = true
    
    // Battery optimization: use coroutine channel for sensor events
    private val sensorChannel = Channel<SensorEvent>(capacity = 10)
    private var processingJob: kotlinx.coroutines.Job? = null
    
    // Sensor delay based on settings
    @SensorDelay
    private val currentDelay: Int
        get() = when {
            settings.batterySaverEnabled -> SensorManager.SENSOR_DELAY_UI  // ~16Hz, good balance
            else -> SensorManager.SENSOR_DELAY_GAME  // ~50Hz, smoother but more battery
        }

    init {
        initializeSensor()
        startProcessing()
    }

    private fun initializeSensor() {
        sensor = when (settings.sensorType) {
            SensorType.ROTATION_VECTOR -> sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            SensorType.GYROSCOPE -> sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)
            SensorType.GAME_ROTATION_VECTOR -> sensorManager.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR)
        }
        
        // Fallback chain if preferred sensor unavailable
        if (sensor == null && settings.sensorType != SensorType.ROTATION_VECTOR) {
            sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        }
        if (sensor == null) {
            sensor = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        }
    }

    private fun startProcessing() {
        processingJob = CoroutineScope(Dispatchers.Default).launch {
            for (event in sensorChannel) {
                processSensorEvent(event)
            }
        }
    }

    /** Register sensor listener - call when wallpaper becomes visible */
    fun register() {
        if (!isRegistered && sensor != null) {
            sensorManager.registerListener(this, sensor!!, currentDelay)
            isRegistered = true
        }
    }

    /** Unregister sensor listener - call when wallpaper becomes hidden */
    fun unregister() {
        if (isRegistered) {
            sensorManager.unregisterListener(this)
            isRegistered = false
        }
    }

    /** Update settings (call when settings change) */
    fun updateSettings(newSettings: WallpaperSettings) {
        val wasRegistered = isRegistered
        if (wasRegistered) unregister()
        // Note: sensor type change requires re-initialization
        // For simplicity, we just update delay; full sensor type change needs restart
        if (wasRegistered) register()
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let { sensorChannel.trySend(it) }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Handle accuracy changes if needed
    }

    private fun processSensorEvent(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR,
            Sensor.TYPE_GAME_ROTATION_VECTOR -> processRotationVector(event)
            Sensor.TYPE_GYROSCOPE -> processGyroscope(event)
            Sensor.TYPE_ACCELEROMETER -> processAccelerometer(event)
        }
    }

    private fun processRotationVector(event: SensorEvent) {
        // Convert rotation vector to rotation matrix
        SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
        remapAndExtractOrientation()
    }

    private fun processGyroscope(event: SensorEvent) {
        // Gyroscope gives angular velocity, need to integrate
        // For live wallpaper, rotation vector is preferred
        // This is a simplified integration - in practice, use Sensor Fusion
        val dt = (event.timestamp - lastGyroTimestamp) * 1e-9f
        if (dt > 0 && dt < 1.0f) {
            val angleX = event.values[0] * dt
            val angleY = event.values[1] * dt
            
            filteredOrientation[0] = lowPassFilter(filteredOrientation[0], angleX)
            filteredOrientation[1] = lowPassFilter(filteredOrientation[1], angleY)
            
            onOrientationChange(filteredOrientation[0], filteredOrientation[1])
        }
        lastGyroTimestamp = event.timestamp
    }

    private fun processAccelerometer(event: SensorEvent) {
        // Use accelerometer for tilt (gravity vector)
        // Less accurate for parallax but works as fallback
        val x = event.values[0]
        val y = event.values[1]
        val z = event.values[2]
        
        val magnitude = kotlin.math.sqrt(x * x + y * y + z * z)
        if (magnitude > 0) {
            val tiltX = kotlin.math.asin(-y / magnitude)
            val tiltY = kotlin.math.asin(x / magnitude)
            
            filteredOrientation[0] = lowPassFilter(filteredOrientation[0], tiltX)
            filteredOrientation[1] = lowPassFilter(filteredOrientation[1], tiltY)
            
            onOrientationChange(filteredOrientation[0], filteredOrientation[1])
        }
    }

    private fun remapAndExtractOrientation() {
        // Remap coordinate system to world coordinates (screen orientation)
        val remappedMatrix = FloatArray(16)
        SensorManager.remapCoordinateSystem(
            rotationMatrix,
            SensorManager.AXIS_X,
            SensorManager.AXIS_Z,
            remappedMatrix
        )
        
        // Extract orientation angles
        SensorManager.getOrientation(remappedMatrix, orientation)
        
        // orientation[0] = azimuth (Z-axis rotation)
        // orientation[1] = pitch (X-axis rotation)  
        // orientation[2] = roll (Y-axis rotation)
        
        // Apply low-pass filter for smooth motion
        if (isFirstReading) {
            filteredOrientation[0] = orientation[1]  // pitch -> horizontal parallax
            filteredOrientation[1] = -orientation[2] // roll -> vertical parallax
            isFirstReading = false
        } else {
            filteredOrientation[0] = lowPassFilter(filteredOrientation[0], orientation[1])
            filteredOrientation[1] = lowPassFilter(filteredOrientation[1], -orientation[2])
        }
        
        onOrientationChange(filteredOrientation[0], filteredOrientation[1])
    }

    private fun lowPassFilter(current: Float, input: Float): Float {
        return current + settings.smoothingFactor * (input - current)
    }

    private var lastGyroTimestamp: Long = 0

    /** Clean up resources */
    fun destroy() {
        unregister()
        processingJob?.cancel()
        sensorChannel.close()
    }
}