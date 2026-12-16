package com.example.parallaxlivewallpaper.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import com.example.parallaxlivewallpaper.util.BitmapUtils.downscaleIfNeeded
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream

/**
 * Image loading utility for live wallpaper.
 * Uses coroutines for background loading and efficient bitmap decoding.
 */
object ImageLoader {

    @OptIn(UnstableApi::class)
    suspend fun loadFromUri(context: Context, uriString: String): Bitmap = withContext(Dispatchers.IO) {
        val uri = Uri.parse(uriString)
        val contentResolver = context.contentResolver
        
        // Try to open as MediaStore image first
        val bitmap = try {
            val inputStream: InputStream = contentResolver.openInputStream(uri)!!
            decodeStreamSafely(inputStream)
        } catch (e: Exception) {
            // Fallback to file path
            BitmapFactory.decodeFile(uri.path ?: "")
        }
        
        // Downscale for memory efficiency
        bitmap?.let { downscaleIfNeeded(it) } ?: BitmapUtils.createDefaultGradient(context)
    }

    private fun decodeStreamSafely(inputStream: InputStream): Bitmap? {
        val options = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeStream(inputStream, null, options)
        
        // Calculate optimal sample size
        val maxDimension = 2048
        options.inSampleSize = calculateInSampleSize(options, maxDimension, maxDimension)
        options.inJustDecodeBounds = false
        options.inPreferredConfig = Bitmap.Config.ARGB_8888
        options.inMutable = true
        
        // Reset stream
        inputStream.reset()
        
        return try {
            BitmapFactory.decodeStream(inputStream, null, options)
        } catch (e: OutOfMemoryError) {
            // Try with larger sample size
            options.inSampleSize *= 2
            BitmapFactory.decodeStream(inputStream, null, options)
        }
    }

    private fun calculateInSampleSize(
        options: BitmapFactory.Options,
        reqWidth: Int,
        reqHeight: Int
    ): Int {
        var inSampleSize = 1
        if (options.outHeight > reqHeight || options.outWidth > reqWidth) {
            val halfHeight = options.outHeight / 2
            val halfWidth = options.outWidth / 2
            while ((halfHeight / inSampleSize) >= reqHeight &&
                   (halfWidth / inSampleSize) >= reqWidth) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }
}