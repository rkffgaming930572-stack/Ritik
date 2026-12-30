package com.example.model

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class AppScreen {
    CAMERA,
    GALLERY,
    VIEWER,
}

enum class CameraMode(@StringRes val labelRes: Int) {
    PHOTO(R.string.mode_photo),
    VIDEO(R.string.mode_video),
}

enum class FlashModeOption(val label: String) {
    OFF("Off"),
    AUTO("Auto"),
    ON("On"),
    TORCH("Torch");

    fun next(hasFlash: Boolean): FlashModeOption {
        if (!hasFlash) return OFF
        val values = entries
        return values[(ordinal + 1) % values.size]
    }
}

enum class AspectRatioOption(val label: String, val widthRatio: Float, val heightRatio: Float) {
    RATIO_4_3("4:3", 3f, 4f),
    RATIO_16_9("16:9", 9f, 16f),
    RATIO_1_1("1:1", 1f, 1f),
}

enum class GridMode(val label: String) {
    OFF("Off"),
    RULE_OF_THIRDS("3x3"),
    GOLDEN_RATIO("Phi"),
    CROSSHAIR("Cross"),
}

enum class TimerOption(val seconds: Int, val label: String) {
    OFF(0, "Off"),
    THREE_SEC(3, "3s"),
    TEN_SEC(10, "10s");

    fun next(): TimerOption = entries[(ordinal + 1) % entries.size]
}

enum class CapturePriority(val label: String) {
    MAX_QUALITY("Quality"),
    FAST_SHUTTER("Speed"),
}

enum class VideoResolution(val label: String, val badge: String) {
    FHD_1080("1080p", "FHD"),
    HD_720("720p", "HD"),
    UHD_4K("4K", "UHD"),
}

enum class FilmLook(
    val displayName: String,
    val swatchColor: Color,
    val matrix: FloatArray?,
    val tintOverlay: Color,
) {
    ORIGINAL(
        displayName = "Natural",
        swatchColor = Color(0xFF9EA4B0),
        matrix = null,
        tintOverlay = Color.Transparent,
    ),
    NOIR(
        displayName = "Noir",
        swatchColor = Color(0xFFD8DBE2),
        matrix = floatArrayOf(
            0.34f, 0.59f, 0.14f, 0f, -8f,
            0.34f, 0.59f, 0.14f, 0f, -8f,
            0.34f, 0.59f, 0.14f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        ),
        tintOverlay = Color(0x55121316),
    ),
    AMBER(
        displayName = "Tungsten",
        swatchColor = Color(0xFFFFB84D),
        matrix = floatArrayOf(
            1.14f, 0.04f, 0f, 0f, 10f,
            0.02f, 1.02f, 0f, 0f, 4f,
            0f, 0f, 0.84f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
        ),
        tintOverlay = Color(0x1FFFB84D),
    ),
    MATTE(
        displayName = "Cool Matte",
        swatchColor = Color(0xFF6BA3BE),
        matrix = floatArrayOf(
            0.90f, 0f, 0f, 0f, 10f,
            0f, 0.94f, 0.04f, 0f, 12f,
            0.04f, 0.04f, 1.04f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f,
        ),
        tintOverlay = Color(0x1F5BA2C8),
    ),
    VIVID(
        displayName = "Vivid",
        swatchColor = Color(0xFF34D399),
        matrix = floatArrayOf(
            1.22f, -0.10f, -0.05f, 0f, 0f,
            -0.08f, 1.22f, -0.08f, 0f, 0f,
            -0.05f, -0.10f, 1.24f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
        tintOverlay = Color(0x0D34D399),
    ),
    SEPIA(
        displayName = "Sepia",
        swatchColor = Color(0xFFC29B61),
        matrix = floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
        tintOverlay = Color(0x28C29B61),
    ),
}

data class CapturedMediaItem(
    val id: Long,
    val uri: Uri,
    val displayName: String,
    val mimeType: String,
    val isVideo: Boolean,
    val dateAddedSec: Long,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMs: Long = 0L,
)

data class MediaExifDetails(
    val cameraModel: String? = null,
    val aperture: String? = null,
    val exposureTime: String? = null,
    val iso: String? = null,
    val focalLength: String? = null,
    val orientation: String? = null,
)

data class FocusIndicatorState(
    val x: Float = 0f,
    val y: Float = 0f,
    val isVisible: Boolean = false,
    val isLocked: Boolean = false,
    val timestampMs: Long = 0L,
)

data class HorizonState(
    val rollDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val isLevel: Boolean = false,
)

data class CameraSettings(
    val gridMode: GridMode = GridMode.RULE_OF_THIRDS,
    val showLevel: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val mirrorFrontCamera: Boolean = true,
    val recordAudio: Boolean = true,
    val capturePriority: CapturePriority = CapturePriority.MAX_QUALITY,
    val videoResolution: VideoResolution = VideoResolution.FHD_1080,
    val aspectRatio: AspectRatioOption = AspectRatioOption.RATIO_4_3,
)

data class CameraCapabilities(
    val hasBackCamera: Boolean = true,
    val hasFrontCamera: Boolean = true,
    val hasFlash: Boolean = false,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 1f,
    val exposureMinIndex: Int = 0,
    val exposureMaxIndex: Int = 0,
    val exposureStep: Float = 0.33f,
    val isVideoSupported: Boolean = true,
)

data class CameraUiState(
    val screen: AppScreen = AppScreen.CAMERA,
    val mode: CameraMode = CameraMode.PHOTO,
    val isFrontCamera: Boolean = false,
    val flashMode: FlashModeOption = FlashModeOption.OFF,
    val timerOption: TimerOption = TimerOption.OFF,
    val filmLook: FilmLook = FilmLook.ORIGINAL,
    val showFilterStrip: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val settings: CameraSettings = CameraSettings(),
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val zoomRatio: Float = 1f,
    val exposureIndex: Int = 0,
    val focusIndicator: FocusIndicatorState = FocusIndicatorState(),
    val horizon: HorizonState = HorizonState(),
    val isCapturingPhoto: Boolean = false,
    val isRecordingVideo: Boolean = false,
    val isVideoPaused: Boolean = false,
    val recordingDurationMs: Long = 0L,
    val countdownRemaining: Int = 0,
    val shutterFlashTrigger: Int = 0,
    val mediaItems: List<CapturedMediaItem> = emptyList(),
    val isLoadingMedia: Boolean = false,
    val selectedMedia: CapturedMediaItem? = null,
    val selectedMediaExif: MediaExifDetails? = null,
    val cameraError: String? = null,
    val statusMessage: String? = null,
    val isCameraReady: Boolean = false,
)
