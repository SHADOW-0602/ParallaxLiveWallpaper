package com.example.parallaxlivewallpaper

import android.content.SharedPreferences
import android.service.wallpaper.WallpaperService
import com.example.parallaxlivewallpaper.model.WallpaperSettings
import com.example.parallaxlivewallpaper.wallpaper.ParallaxWallpaperEngine

/**
 * Main Live Wallpaper Service.
 * Creates engine instances and handles settings updates.
 */
class ParallaxWallpaperService : WallpaperService() {

    private var currentSettings: WallpaperSettings = WallpaperSettings()
    private var currentEngine: ParallaxWallpaperEngine? = null

    override fun onCreate() {
        super.onCreate()
        loadSettings()
    }

    override fun onCreateEngine(): Engine {
        currentEngine = ParallaxWallpaperEngine(this, currentSettings)
        return currentEngine!!
    }

    /** Load settings from SharedPreferences */
    private fun loadSettings() {
        currentSettings = WallpaperSettings.load(this)
    }

    /** Called when settings are changed from SettingsActivity */
    fun onSettingsChanged(newSettings: WallpaperSettings) {
        currentSettings = newSettings
        currentEngine?.updateSettings(newSettings)
    }

    /** Get current settings for SettingsActivity */
    fun getCurrentSettings(): WallpaperSettings = currentSettings

    companion object {
        /** SharedPreferences key for inter-process communication */
        const val PREFS_NAME = "parallax_wallpaper_prefs"
    }
}