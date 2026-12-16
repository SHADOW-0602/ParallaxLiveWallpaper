package com.example.parallaxlivewallpaper.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/**
 * Entry point for the Parallax Live Wallpaper theme.
 */
@Composable
fun ParallaxLiveWallpaper(
    darkTheme: Boolean = MaterialTheme.colorScheme.isDark,
    content: @Composable () -> Unit
) {
    Theme(darkTheme, content)
}