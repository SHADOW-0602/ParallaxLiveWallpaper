package com.example.parallaxlivewallpaper.wallpaper

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import androidx.annotation.VisibleForTesting
import com.example.parallaxlivewallpaper.model.ImageSource
import com.example.parallaxlivewallpaper.model.WallpaperSettings
import com.example.parallaxlivewallpaper.sensor.MotionSensorManager
import com.example.parallaxlivewallpaper.util.BitmapUtils
import com.example.parallaxlivewallpaper.util.ImageLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Wallpaper Engine that renders the parallax effect.
 * Handles bitmap loading, sensor integration, and efficient drawing.
 */
class ParallaxWallpaperEngine(
    service: WallpaperService,
    private val settings: WallpaperSettings
) : WallpaperService.Engine() {

    private val context = service.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    
    // Rendering
    private var bitmap: Bitmap? = null
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val destRect = RectF()
    private val srcRect = RectF()
    private val matrix = Matrix()
    
    // Parallax state
    private var currentOffsetX: Float = 0f
    private var currentOffsetY: Float = 0f
    private var targetOffsetX: Float = 0f
    private var targetOffsetY: Float = 0f
    
    // Sensor manager
    private var sensorManager: MotionSensorManager? = null
    
    // FPS tracking
    private var frameCount = 0
    private var lastFpsTime = System.currentTimeMillis()
    private var currentFps = 0
    
    // Lifecycle
    private var isVisible = false
    private var isSurfaceCreated = false
    private var isDestroyed = false
    
    // Image loader
    private val imageLoader = ImageLoader(context)
    private val loadJob = CoroutineScope(Dispatchers.IO)

    init {
        initializeSensor()
        loadWallpaperImage()
    }

    private fun initializeSensor() {
        sensorManager = MotionSensorManager(context, settings) { pitch, roll ->
            // Convert radians to pixel offset
            // pitch (orientation[1]) -> horizontal movement
            // roll (orientation[2]) -> vertical movement
            val strength = settings.parallaxStrength
            val maxOffset = calculateMaxOffset()
            
            targetOffsetX = (pitch * maxOffset * strength).coerceIn(-maxOffset, maxOffset)
            targetOffsetY = (roll * maxOffset * strength).coerceIn(-maxOffset, maxOffset)
        }
    }

    private fun calculateMaxOffset(): Float {
        val bitmap = this.bitmap
        val holder = surfaceHolder
        if (bitmap == null || holder.surface.isValid.not()) return 0f
        
        val surfaceWidth = holder.surfaceWidth
        val surfaceHeight = holder.surfaceHeight
        val bitmapWidth = bitmap.width.toFloat()
        val bitmapHeight = bitmap.height.toFloat()
        
        // Calculate how much extra bitmap we have beyond screen bounds
        val scaleX = surfaceWidth / bitmapWidth
        val scaleY = surfaceHeight / bitmapHeight
        val scale = kotlin.math.max(scaleX, scaleY)
        
        val scaledWidth = bitmapWidth * scale
        val scaledHeight = bitmapHeight * scale
        
        return kotlin.math.max((scaledWidth - surfaceWidth) / 2, (scaledHeight - surfaceHeight) / 2)
    }

    private fun loadWallpaperImage() {
        loadJob.launch {
            val loadedBitmap = when (settings.imageSource) {
                ImageSource.DEFAULT -> BitmapUtils.createDefaultGradient(context)
                ImageSource.GALLERY -> settings.customImageUri?.let { 
                    ImageLoader.loadFromUri(context, it) 
                } ?: BitmapUtils.createDefaultGradient(context)
                ImageSource.SOLID_COLOR -> BitmapUtils.createSolidColorBitmap(context)
            }
            
            handler.post {
                if (!isDestroyed) {
                    bitmap = loadedBitmap
                    if (isSurfaceCreated && isVisible) {
                        drawFrame()
                    }
                }
            }
        }
    }

    override fun onCreate(surfaceHolder: SurfaceHolder) {
        super.onCreate(surfaceHolder)
        isSurfaceCreated = true
        // Set fixed size for better performance
        surfaceHolder.setFixedSize(
            resources.displayMetrics.widthPixels,
            resources.displayMetrics.heightPixels
        )
        surfaceHolder.setFormat(android.graphics.PixelFormat.RGB_565)
    }

    override fun onVisibilityChanged(visible: Boolean) {
        super.onVisibilityChanged(visible)
        isVisible = visible
        
        if (visible) {
            sensorManager?.register()
            drawFrame()
        } else {
            sensorManager?.unregister()
        }
    }

    override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        super.onSurfaceChanged(holder, format, width, height)
        if (isVisible) {
            drawFrame()
        }
    }

    override fun onSurfaceDestroyed(holder: SurfaceHolder) {
        super.onSurfaceDestroyed(holder)
        isSurfaceCreated = false
        sensorManager?.unregister()
    }

    override fun onDestroy() {
        super.onDestroy()
        isDestroyed = true
        sensorManager?.destroy()
        loadJob.coroutineContext.cancel()
        handler.removeCallbacksAndMessages(null)
        bitmap?.recycle()
        bitmap = null
    }

    override fun onOffsetsChanged(
        xOffset: Float, yOffset: Float,
        xOffsetStep: Float, yOffsetStep: Float,
        xPixelOffset: Int, yPixelOffset: Int
    ) {
        // Handle home screen page scrolling parallax (optional enhancement)
        super.onOffsetsChanged(xOffset, yOffset, xOffsetStep, yOffsetStep, xPixelOffset, yPixelOffset)
    }

    override fun onTouchEvent(event: android.view.MotionEvent) {
        // Handle touch if needed (e.g., double-tap to center)
        super.onTouchEvent(event)
    }

    private fun drawFrame() {
        if (isDestroyed || !isSurfaceCreated || !isVisible) return
        
        val holder = surfaceHolder
        if (!holder.surface.isValid) return
        
        val canvas = holder.lockCanvas()
        if (canvas == null) return
        
        try {
            drawParallax(canvas)
            
            // Draw FPS if enabled
            if (settings.showFps) {
                drawFps(canvas)
            }
        } finally {
            holder.unlockCanvasAndPost(canvas)
        }
        
        // Schedule next frame (target 60fps)
        handler.postDelayed(::drawFrame, 16)
    }

    private fun drawParallax(canvas: Canvas) {
        val bitmap = this.bitmap ?: return
        val width = canvas.width.toFloat()
        val height = canvas.height.toFloat()
        val bmpWidth = bitmap.width.toFloat()
        val bmpHeight = bitmap.height.toFloat()
        
        // Smooth interpolation toward target offset
        val lerpFactor = 1f - settings.smoothingFactor
        currentOffsetX += (targetOffsetX - currentOffsetX) * lerpFactor
        currentOffsetY += (targetOffsetY - currentOffsetY) * lerpFactor
        
        // Calculate scale to cover screen
        val scaleX = width / bmpWidth
        val scaleY = height / bmpHeight
        val scale = kotlin.math.max(scaleX, scaleY)
        
        val scaledWidth = bmpWidth * scale
        val scaledHeight = bmpHeight * scale
        
        // Center the bitmap, then apply parallax offset
        val centerX = (width - scaledWidth) / 2 + currentOffsetX
        val centerY = (height - scaledHeight) / 2 + currentOffsetY
        
        // Clamp to prevent showing edges
        val maxOffsetX = (scaledWidth - width) / 2
        val maxOffsetY = (scaledHeight - height) / 2
        
        val clampedCenterX = centerX.coerceIn(-maxOffsetX, maxOffsetX)
        val clampedCenterY = centerY.coerceIn(-maxOffsetY, maxOffsetY)
        
        // Set up matrix for drawing
        matrix.reset()
        matrix.postScale(scale, scale)
        matrix.postTranslate(clampedCenterX, clampedCenterY)
        
        canvas.drawBitmap(bitmap, matrix, paint)
    }

    private fun drawFps(canvas: Canvas) {
        frameCount++
        val now = System.currentTimeMillis()
        if (now - lastFpsTime >= 1000) {
            currentFps = frameCount
            frameCount = 0
            lastFpsTime = now
        }
        
        val fpsPaint = Paint().apply {
            color = context.getColor(com.example.parallaxlivewallpaper.R.color.fps_text)
            textSize = 36f
            isAntiAlias = true
            typeface = android.graphics.Typeface.MONOSPACE
        }
        
        canvas.drawText("FPS: $currentFps", 20f, 60f, fpsPaint)
    }

    /** Update settings at runtime */
    fun updateSettings(newSettings: WallpaperSettings) {
        sensorManager?.updateSettings(newSettings)
        
        // Reload image if source changed
        if (newSettings.imageSource != settings.imageSource ||
            newSettings.customImageUri != settings.customImageUri) {
            loadWallpaperImage()
        }
    }

    @VisibleForTesting
    internal fun getBitmap(): Bitmap? = bitmap

    @VisibleForTesting
    internal fun getCurrentOffsets(): Pair<Float, Float> = currentOffsetX to currentOffsetY
}