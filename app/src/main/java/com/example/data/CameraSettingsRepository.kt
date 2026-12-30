package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AspectRatioOption
import com.example.model.CameraSettings
import com.example.model.CapturePriority
import com.example.model.GridMode
import com.example.model.VideoResolution
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.cameraSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "aperture_camera_settings"
)

class CameraSettingsRepository(private val context: Context) {

    private object Keys {
        val GRID_MODE = stringPreferencesKey("grid_mode")
        val SHOW_LEVEL = booleanPreferencesKey("show_level")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MIRROR_FRONT = booleanPreferencesKey("mirror_front")
        val RECORD_AUDIO = booleanPreferencesKey("record_audio")
        val CAPTURE_PRIORITY = stringPreferencesKey("capture_priority")
        val VIDEO_RESOLUTION = stringPreferencesKey("video_resolution")
        val ASPECT_RATIO = stringPreferencesKey("aspect_ratio")
    }

    val settingsFlow: Flow<CameraSettings> = context.cameraSettingsDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            CameraSettings(
                gridMode = prefs[Keys.GRID_MODE]
                    ?.let { name -> GridMode.entries.firstOrNull { it.name == name } }
                    ?: GridMode.RULE_OF_THIRDS,
                showLevel = prefs[Keys.SHOW_LEVEL] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                mirrorFrontCamera = prefs[Keys.MIRROR_FRONT] ?: true,
                recordAudio = prefs[Keys.RECORD_AUDIO] ?: true,
                capturePriority = prefs[Keys.CAPTURE_PRIORITY]
                    ?.let { name -> CapturePriority.entries.firstOrNull { it.name == name } }
                    ?: CapturePriority.MAX_QUALITY,
                videoResolution = prefs[Keys.VIDEO_RESOLUTION]
                    ?.let { name -> VideoResolution.entries.firstOrNull { it.name == name } }
                    ?: VideoResolution.FHD_1080,
                aspectRatio = prefs[Keys.ASPECT_RATIO]
                    ?.let { name -> AspectRatioOption.entries.firstOrNull { it.name == name } }
                    ?: AspectRatioOption.RATIO_4_3,
            )
        }

    suspend fun updateGridMode(mode: GridMode) {
        context.cameraSettingsDataStore.edit { it[Keys.GRID_MODE] = mode.name }
    }

    suspend fun updateShowLevel(enabled: Boolean) {
        context.cameraSettingsDataStore.edit { it[Keys.SHOW_LEVEL] = enabled }
    }

    suspend fun updateHapticsEnabled(enabled: Boolean) {
        context.cameraSettingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun updateMirrorFront(enabled: Boolean) {
        context.cameraSettingsDataStore.edit { it[Keys.MIRROR_FRONT] = enabled }
    }

    suspend fun updateRecordAudio(enabled: Boolean) {
        context.cameraSettingsDataStore.edit { it[Keys.RECORD_AUDIO] = enabled }
    }

    suspend fun updateCapturePriority(priority: CapturePriority) {
        context.cameraSettingsDataStore.edit { it[Keys.CAPTURE_PRIORITY] = priority.name }
    }

    suspend fun updateVideoResolution(resolution: VideoResolution) {
        context.cameraSettingsDataStore.edit { it[Keys.VIDEO_RESOLUTION] = resolution.name }
    }

    suspend fun updateAspectRatio(aspectRatio: AspectRatioOption) {
        context.cameraSettingsDataStore.edit { it[Keys.ASPECT_RATIO] = aspectRatio.name }
    }
}
