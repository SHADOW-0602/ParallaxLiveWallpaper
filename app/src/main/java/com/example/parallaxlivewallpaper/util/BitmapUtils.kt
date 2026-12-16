package com.example.parallaxlivewallpaper.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.renderscript.Allocation
import android.renderscript.RenderScript
import android.renderscript.ScriptIntrinsicBlur
import androidx.core.content.ContextCompat

/**
 * Utility functions for bitmap creation and manipulation.
 * Optimized for live wallpaper performance.
 */
object BitmapUtils {

    /** Create a default gradient bitmap for the wallpaper */
    fun createDefaultGradient(context: Context): Bitmap {
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels
        
        // Create a reasonably sized bitmap (max 2048px for memory efficiency)
        val maxDimension = 2048
        val scale = kotlin.math.min(maxDimension.toFloat() / width, maxDimension.toFloat() / height, 1f)
        val bmpWidth = (width * scale).toInt()
        val bmpHeight = (height * scale).toInt()
        
        val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        
        // Create a subtle gradient
        val colors = intArrayOf(
            ContextCompat.getColor(context, com.example.parallaxlivewallpaper.R.color.purple_700),
            ContextCompat.getColor(context, com.example.parallaxlivewallpaper.R.color.teal_700),
            ContextCompat.getColor(context, com.example.parallaxlivewallpaper.R.color.background_dark)
        )
        
        val gradient = LinearGradient(
            0f, 0f,
            bmpWidth.toFloat(), bmpHeight.toFloat(),
            colors,
            null,
            Shader.TileMode.CLAMP
        )
        
        val paint = Paint().apply { shader = gradient }
        canvas.drawRect(0f, 0f, bmpWidth.toFloat(), bmpHeight.toFloat(), paint)
        
        return bitmap
    }

    /** Create a solid color bitmap */
    fun createSolidColorBitmap(context: Context): Bitmap {
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels
        
        val maxDimension = 2048
        val scale = kotlin.math.min(maxDimension.toFloat() / width, maxDimension.toFloat() / height, 1f)
        val bmpWidth = (width * scale).toInt()
        val bmpHeight = (height * scale).toInt()
        
        val bitmap = Bitmap.createBitmap(bmpWidth, bmpHeight, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(ContextCompat.getColor(context, com.example.parallaxlivewallpaper.R.color.background_dark))
        
        return bitmap
    }

    /** Downscale bitmap to max dimension for memory efficiency */
    fun downscaleIfNeeded(bitmap: Bitmap, maxDimension: Int = 2048): Bitmap {
        if (bitmap.width <= maxDimension && bitmap.height <= maxDimension) {
            return bitmap
        }
        
        val scale = kotlin.math.min(
            maxDimension.toFloat() / bitmap.width,
            maxDimension.toFloat() / bitmap.height
        )
        
        val newWidth = (bitmap.width * scale).toInt()
        val newHeight = (bitmap.height * scale).toInt()
        
        return Bitmap.createScaledBitmap(bitmap, newWidth, newHeight, true)
    }

    /** Apply subtle blur for background effect (optional) */
    fun applyBlur(context: Context, bitmap: Bitmap, radius: Float = 8f): Bitmap {
        val rs = RenderScript.create(context)
        val input = Allocation.createFromBitmap(rs, bitmap)
        val output = Allocation.createTyped(rs, input.type)
        val script = ScriptIntrinsicBlur.create(rs, android.renderscript.Element.U8_4(rs))
        script.setInput(input)
        script.setRadius(radius)
        script.forEach(output)
        output.copyTo(bitmap)
        rs.destroy()
        return bitmap
    }
}