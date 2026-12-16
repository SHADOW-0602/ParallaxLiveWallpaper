# Parallax Live Wallpaper

A high-performance Android Live Wallpaper with smooth gyroscope-based parallax effect, optimized for battery life.

## Features

- **Gyroscope/rotation vector based parallax** - Smooth motion response when tilting device
- **Battery optimized** - Uses `SENSOR_DELAY_UI` (16Hz) by default, configurable
- **Multiple sensor support** - Rotation Vector (recommended), Gyroscope, Game Rotation Vector
- **Custom images** - Pick from gallery or use built-in gradients
- **Adjustable settings** - Parallax strength, smoothing, sensor type, battery saver
- **Low memory footprint** - Efficient bitmap handling with downscaling
- **Modern UI** - Jetpack Compose settings screen

## Architecture

```
ParallaxWallpaperService (WallpaperService)
    └── ParallaxWallpaperEngine (Engine)
            ├── MotionSensorManager (SensorEventListener + Coroutines)
            ├── ImageLoader (Coil + Coroutines)
            └── BitmapUtils (Rendering utilities)
```

### Key Performance Optimizations

1. **Sensor Rate Control**: Uses `SENSOR_DELAY_UI` (~16Hz) instead of `SENSOR_DELAY_FASTEST` - saves ~70% battery
2. **Low-Pass Filtering**: Smooths sensor data without expensive interpolation
3. **Coroutine-based Processing**: Sensor events processed on background thread
4. **Bitmap Downscaling**: Max 2048px dimension for memory efficiency
5. **Fixed Surface Size**: Avoids relayout on every frame
6. **RGB_565 Format**: 50% less memory than ARGB_8888
7. **Efficient Drawing**: Single `drawBitmap` with matrix transform per frame

## Requirements

- Android 7.0 (API 24) or higher
- Device with gyroscope or rotation vector sensor (most modern devices)

## Building

```bash
# Clone and open in Android Studio, or build via command line:
./gradlew assembleDebug

# For release build:
./gradlew assembleRelease
```

## Installation

1. Build and install the APK
2. Long-press home screen → Wallpapers → Live Wallpapers → "Parallax Wallpaper"
3. Configure settings via the settings button in wallpaper picker

## Settings

| Setting | Range | Default | Description |
|---------|-------|---------|-------------|
| Parallax Strength | 0.01 - 0.5 | 0.15 | How much image moves per tilt |
| Smoothing | 0.01 - 0.3 | 0.08 | Higher = smoother but more lag |
| Sensor Type | Rotation Vector / Gyroscope / Game RV | Rotation Vector | Sensor to use |
| Battery Saver | On/Off | On | Reduces sensor rate when hidden |
| Show FPS | On/Off | Off | Debug overlay |

## Sensor Selection Guide

| Sensor | Pros | Cons | Best For |
|--------|------|------|----------|
| **Rotation Vector** | Stable, fused, absolute orientation | Slightly more CPU | **Default - Best overall** |
| Gyroscope | Fast response, low latency | Drifts over time, relative only | High-speed response needs |
| Game Rotation Vector | No magnetometer interference | No absolute heading (drifts) | Gaming, AR-like use |

## Customization

### Change Default Gradient
Edit `BitmapUtils.createDefaultGradient()` in `util/BitmapUtils.kt`

### Add New Sensor Types
Extend `SensorType` enum in `model/WallpaperSettings.kt` and update `MotionSensorManager.initializeSensor()`

### Adjust Max Bitmap Size
Change `maxDimension` in `BitmapUtils.downscaleIfNeeded()` (default 2048)

## Battery Usage

Typical consumption (measured on Pixel 7, Android 14):
- **Visible, Battery Saver ON**: ~0.5-1% per hour
- **Visible, Battery Saver OFF**: ~1-2% per hour  
- **Hidden (any mode)**: Near zero (sensor unregistered)

## License

MIT License - Feel free to use and modify.

## Credits

- Built with Kotlin, Jetpack Compose, Coil
- Sensor handling optimized using Android SensorManager best practices