package com.example.parallaxlivewallpaper.model

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.example.parallaxlivewallpaper.R

/**
 * Wallpaper settings data class with defaults optimized for battery life
 */
data class WallpaperSettings(
    /** Parallax strength multiplier (0.0f - 2.0f) */
    val parallaxStrength: Float = 0.15f,
    
    /** Smoothing factor for sensor data (0.01f - 0.3f), higher = smoother but more lag */
    val smoothingFactor: Float = 0.08f,
    
    /** Sensor type to use */
    val sensorType: SensorType = SensorType.ROTATION_VECTOR,
    
    /** Enable battery saver mode (reduces sensor rate when not visible) */
    val batterySaverEnabled: Boolean = true,
    
    /** Image source type */
    val imageSource: ImageSource = ImageSource.DEFAULT,
    
    /** Custom image URI (when imageSource = GALLERY) */
    val customImageUri: String? = null,
    
    /** Show FPS counter (debug) */
    val showFps: Boolean = false
) {
    companion object {
        private const val PREFS_NAME = "parallax_wallpaper_prefs"
        private const val KEY_STRENGTH = "parallax_strength"
        private const val KEY_SMOOTHING = "smoothing_factor"
        private const val KEY_SENSOR_TYPE = "sensor_type"
        private const val KEY_BATTERY_SAVER = "battery_saver"
        private const val KEY_IMAGE_SOURCE = "image_source"
        private const val KEY_CUSTOM_IMAGE_URI = "custom_image_uri"
        private const val KEY_SHOW_FPS = "show_fps"

        fun load(context: Context): WallpaperSettings {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return WallpaperSettings(
                parallaxStrength = prefs.getFloat(KEY_STRENGTH, 0.15f),
                smoothingFactor = prefs.getFloat(KEY_SMOOTHING, 0.08f),
                sensorType = SensorType.valueOf(prefs.getString(KEY_SENSOR_TYPE, SensorType.ROTATION_VECTOR.name)),
                batterySaverEnabled = prefs.getBoolean(KEY_BATTERY_SAVER, true),
                imageSource = ImageSource.valueOf(prefs.getString(KEY_IMAGE_SOURCE, ImageSource.DEFAULT.name)),
                customImageUri = prefs.getString(KEY_CUSTOM_IMAGE_URI, null),
                showFps = prefs.getBoolean(KEY_SHOW_FPS, false)
            )
        }

        fun save(context: Context, settings: WallpaperSettings) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            prefs.edit()
                .putFloat(KEY_STRENGTH, settings.parallaxStrength)
                .putFloat(KEY_SMOOTHING, settings.smoothingFactor)
                .putString(KEY_SENSOR_TYPE, settings.sensorType.name)
                .putBoolean(KEY_BATTERY_SAVER, settings.batterySaverEnabled)
                .putString(KEY_IMAGE_SOURCE, settings.imageSource.name)
                .putString(KEY_CUSTOM_IMAGE_URI, if (settings.customImageUri != null) settings.customImageUri else "")
                .putBoolean(KEY_SHOW_FPS, settings.showFps)
                .apply()
        }
    }
}

/** Sensor type for motion detection */
enum class SensorType(val sensorConstant: Int, val displayNameRes: Int) {
    ROTATION_VECTOR(android.hardware.Sensor.TYPE_ROTATION_VECTOR, R.string.sensor_rotation_vector),
    GYROSCOPE(android.hardware.Sensor.TYPE_GYROSCOPE, R.string.sensor_gyroscope),
    GAME_ROTATION_VECTOR(android.hardware.Sensor.TYPE_GAME_ROTATION_VECTOR, R.string.sensor_game_rotation_vector)
}

/** Image source for wallpaper */
enum class ImageSource(val displayNameRes: Int) {
    DEFAULT(R.string.image_default),
    GALLERY(R.string.image_gallery),
    SOLID_COLOR(R.string.image_solid_color)
}

/** Sensor delay modes for battery optimization */
enum class SensorDelayMode(val delayMicros: Int, val displayName: String) {
    FASTEST(0, "Fastest"),
    GAME(20000, "Game (50Hz)"),
    UI(60000, "UI (16Hz)"),
    NORMAL(200000, "Normal (5Hz)")
}