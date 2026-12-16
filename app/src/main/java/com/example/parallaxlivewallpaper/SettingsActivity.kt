package com.example.parallaxlivewallpaper

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.parallaxlivewallpaper.model.ImageSource
import com.example.parallaxlivewallpaper.model.SensorType
import com.example.parallaxlivewallpaper.model.WallpaperSettings
import com.example.parallaxlivewallpaper.ui.theme.Theme.ParallaxLiveWallpaper
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment.CenterVertically
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.em
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.RemoveRedEye
import kotlinx.coroutines.launch

/**
 * Settings Activity for the Parallax Live Wallpaper.
 * Uses Jetpack Compose for modern UI.
 */
class SettingsActivity : ComponentActivity() {

    private val wallpaperService: ParallaxWallpaperService by lazy {
        // Get the service instance - in practice, we'd use a shared ViewModel or SharedPreferences
        ParallaxWallpaperService()
    }

    private val pickImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                val newSettings = currentSettings.copy(
                    imageSource = ImageSource.GALLERY,
                    customImageUri = uri.toString()
                )
                saveAndApplySettings(newSettings)
            }
        }
    }

    private var currentSettings by mutableStateOf(WallpaperSettings.load(this))
        private set

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        currentSettings = WallpaperSettings.load(this)
        enableEdgeToEdge()
        setContent {
            ParallaxLiveWallpaper {
                SettingsScreen(
                    settings = currentSettings,
                    onSettingsChange = { newSettings ->
                        currentSettings = newSettings
                        saveAndApplySettings(newSettings)
                    },
                    onPickImage = { pickImageLauncher.launch(Intent(Intent.ACTION_PICK, MediaStore.Images.Media.EXTERNAL_CONTENT_URI)) }
                )
            }
        }
    }

    private fun saveAndApplySettings(newSettings: WallpaperSettings) {
        WallpaperSettings.save(this, newSettings)
        // Apply to running wallpaper service if available
        // In a real app, you'd use a shared ViewModel or broadcast
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: WallpaperSettings,
    onSettingsChange: (WallpaperSettings) -> Unit,
    onPickImage: () -> Unit
) {
    val context = LocalContext.current
    
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Top App Bar
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title)) },
            colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
                containerColor = androidx.compose.material3.MaterialTheme.colorScheme.surfaceContainer
            )
        )
        
        // Settings List
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Image Source Section
            SettingsCard(title = stringResource(R.string.setting_image_source)) {
                ImageSourceSelector(
                    currentSource = settings.imageSource,
                    onSourceChange = { source ->
                        onSettingsChange(settings.copy(imageSource = source))
                    },
                    onPickImage = onPickImage,
                    customUri = settings.customImageUri
                )
            }
            
            // Parallax Strength
            SettingsCard(title = stringResource(R.string.setting_parallax_strength)) {
                SliderRow(
                    value = settings.parallaxStrength,
                    range = 0.01f..0.5f,
                    onValueChange = { value ->
                        onSettingsChange(settings.copy(parallaxStrength = value))
                    },
                    label = "%.2f".format(settings.parallaxStrength)
                )
            }
            
            // Smoothing
            SettingsCard(title = stringResource(R.string.setting_smoothing)) {
                SliderRow(
                    value = settings.smoothingFactor,
                    range = 0.01f..0.3f,
                    onValueChange = { value ->
                        onSettingsChange(settings.copy(smoothingFactor = value))
                    },
                    label = "%.2f".format(settings.smoothingFactor)
                )
            }
            
            // Sensor Type
            SettingsCard(title = stringResource(R.string.setting_sensor_type)) {
                SensorTypeSelector(
                    currentType = settings.sensorType,
                    onTypeChange = { type ->
                        onSettingsChange(settings.copy(sensorType = type))
                    }
                )
            }
            
            // Battery Saver
            SettingsCard(title = stringResource(R.string.setting_battery_saver)) {
                SwitchRow(
                    checked = settings.batterySaverEnabled,
                    onCheckedChange = { checked ->
                        onSettingsChange(settings.copy(batterySaverEnabled = checked))
                    }
                )
            }
            
            // Show FPS
            SettingsCard(title = stringResource(R.string.setting_show_fps)) {
                SwitchRow(
                    checked = settings.showFps,
                    onCheckedChange = { checked ->
                        onSettingsChange(settings.copy(showFps = checked))
                    }
                )
            }
        }
    }
}

@Composable
fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.Medium,
                fontSize = 16.sp
            )
            content()
        }
    }
}

@Composable
fun SliderRow(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    label: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant)
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .width(0.dp)
                .weight(1f)
        ) {
            Slider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                steps = ((range.endInclusive - range.start) / 0.01f).toInt(),
                enabled = true
            )
        }
    }
}

@Composable
fun SwitchRow(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun ImageSourceSelector(
    currentSource: ImageSource,
    onSourceChange: (ImageSource) -> Unit,
    onPickImage: () -> Unit,
    customUri: String?
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // Radio-button style selection
        ImageSourceOption(
            source = ImageSource.DEFAULT,
            isSelected = currentSource == ImageSource.DEFAULT,
            onClick = { onSourceChange(ImageSource.DEFAULT) }
        )
        
        ImageSourceOption(
            source = ImageSource.SOLID_COLOR,
            isSelected = currentSource == ImageSource.SOLID_COLOR,
            onClick = { onSourceChange(ImageSource.SOLID_COLOR) }
        )
        
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ImageSourceOption(
                source = ImageSource.GALLERY,
                isSelected = currentSource == ImageSource.GALLERY,
                onClick = { onSourceChange(ImageSource.GALLERY) }
            )
            if (currentSource == ImageSource.GALLERY) {
                OutlinedButton(onClick = onPickImage) {
                    Text("Change Image")
                }
            }
        }
        
        if (currentSource == ImageSource.GALLERY && customUri != null) {
            Text(
                text = "Selected: ${Uri.parse(customUri).lastPathSegment ?: "Custom Image"}",
                fontSize = 12.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ImageSourceOption(source: ImageSource, isSelected: Boolean, onClick: () -> Unit) {
    val (icon, label) = when (source) {
        ImageSource.DEFAULT -> Icons.Filled.Palette to stringResource(R.string.image_default)
        ImageSource.SOLID_COLOR -> Icons.Filled.Speed to stringResource(R.string.image_solid_color)
        ImageSource.GALLERY -> Icons.Filled.Image to stringResource(R.string.image_gallery)
    }
    
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight()
            .padding(vertical = 8.dp)
            .then(if (isSelected) Modifier.background(androidx.compose.material3.MaterialTheme.colorScheme.primaryContainer) else Modifier),
        verticalAlignment = CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = androidx.compose.material3.MaterialTheme.colorScheme.primary)
        Text(text = label, fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal)
    }.let { row ->
        androidx.compose.foundation.clickable(row, onClick)
    }
}

@Composable
fun SensorTypeSelector(currentType: SensorType, onTypeChange: (SensorType) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        androidx.compose.material3.TextField(
            value = context.getString(currentType.displayNameRes),
            onValueChange = {},
            label = { Text(stringResource(R.string.setting_sensor_type)) },
            readOnly = true,
            trailingIcon = {
                Icon(
                    imageVector = Icons.Filled.ArrowDropDown,
                    contentDescription = null
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor()
        )
        
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            SensorType.values().forEach { type ->
                DropdownMenuItem(
                    text = { Text(context.getString(type.displayNameRes)) },
                    onClick = {
                        onTypeChange(type)
                        expanded = false
                    }
                )
            }
        }
    }
}