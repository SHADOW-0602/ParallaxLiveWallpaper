# Parallax Live Wallpaper ProGuard Rules

# Keep WallpaperService and Engine
-keep class com.example.parallaxlivewallpaper.ParallaxWallpaperService { *; }
-keep class com.example.parallaxlivewallpaper.wallpaper.ParallaxWallpaperEngine { *; }

# Keep sensor manager
-keep class com.example.parallaxlivewallpaper.sensor.MotionSensorManager { *; }

# Keep settings model
-keep class com.example.parallaxlivewallpaper.model.** { *; }

# Keep utility classes
-keep class com.example.parallaxlivewallpaper.util.** { *; }

# Keep Compose generated classes
-keep class androidx.compose.** { *; }

# Keep Coil image loading
-keep class coil3.** { *; }
-keep class io.coil.** { *; }

# Keep Kotlin coroutines
-keep class kotlinx.coroutines.** { *; }

# Prevent obfuscation of sensor constants
-keep class android.hardware.Sensor { *; }
-keep class android.hardware.SensorManager { *; }
-keep class android.hardware.SensorEvent { *; }
-keep class android.hardware.SensorEventListener { *; }

# Keep WallpaperManager constants
-keep class android.service.wallpaper.** { *; }
-keep class android.app.WallpaperManager { *; }

# Keep RenderScript for blur (if used)
-keep class android.renderscript.** { *; }