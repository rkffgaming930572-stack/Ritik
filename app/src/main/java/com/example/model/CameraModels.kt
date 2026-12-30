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

enum class ColorAdjustParameter(val label: String) {
    BRIGHTNESS("Bright"),
    CONTRAST("Contrast"),
    SATURATION("Sat"),
    TEMPERATURE("Warmth"),
    TINT("Tint"),
}

data class ColorAdjustments(
    val brightness: Float = 0f,     // -1f .. +1f
    val contrast: Float = 1f,       // 0.5f .. 1.8f
    val saturation: Float = 1f,     // 0f .. 2f
    val temperature: Float = 0f,    // -1f (cool) .. +1f (warm)
    val tint: Float = 0f,           // -1f (green) .. +1f (magenta)
) {
    val isModified: Boolean
        get() = kotlin.math.abs(brightness) > 0.01f ||
            kotlin.math.abs(contrast - 1f) > 0.01f ||
            kotlin.math.abs(saturation - 1f) > 0.01f ||
            kotlin.math.abs(temperature) > 0.01f ||
            kotlin.math.abs(tint) > 0.01f

    fun valueFor(param: ColorAdjustParameter): Float = when (param) {
        ColorAdjustParameter.BRIGHTNESS -> brightness
        ColorAdjustParameter.CONTRAST -> contrast
        ColorAdjustParameter.SATURATION -> saturation
        ColorAdjustParameter.TEMPERATURE -> temperature
        ColorAdjustParameter.TINT -> tint
    }

    fun rangeFor(param: ColorAdjustParameter): ClosedFloatingPointRange<Float> = when (param) {
        ColorAdjustParameter.BRIGHTNESS -> -1f..1f
        ColorAdjustParameter.CONTRAST -> 0.5f..1.8f
        ColorAdjustParameter.SATURATION -> 0f..2f
        ColorAdjustParameter.TEMPERATURE -> -1f..1f
        ColorAdjustParameter.TINT -> -1f..1f
    }

    fun withValue(param: ColorAdjustParameter, value: Float): ColorAdjustments = when (param) {
        ColorAdjustParameter.BRIGHTNESS -> copy(brightness = value.coerceIn(-1f, 1f))
        ColorAdjustParameter.CONTRAST -> copy(contrast = value.coerceIn(0.5f, 1.8f))
        ColorAdjustParameter.SATURATION -> copy(saturation = value.coerceIn(0f, 2f))
        ColorAdjustParameter.TEMPERATURE -> copy(temperature = value.coerceIn(-1f, 1f))
        ColorAdjustParameter.TINT -> copy(tint = value.coerceIn(-1f, 1f))
    }

    fun formattedValue(param: ColorAdjustParameter): String = when (param) {
        ColorAdjustParameter.BRIGHTNESS -> {
            val v = kotlin.math.round(brightness * 100f).toInt()
            if (v > 0) "+$v" else v.toString()
        }
        ColorAdjustParameter.CONTRAST -> {
            val v = kotlin.math.round((contrast - 1f) * 100f).toInt()
            if (v > 0) "+$v" else v.toString()
        }
        ColorAdjustParameter.SATURATION -> {
            val v = kotlin.math.round((saturation - 1f) * 100f).toInt()
            if (v > 0) "+$v" else v.toString()
        }
        ColorAdjustParameter.TEMPERATURE -> {
            val v = kotlin.math.round(temperature * 100f).toInt()
            if (v > 0) "+$v" else v.toString()
        }
        ColorAdjustParameter.TINT -> {
            val v = kotlin.math.round(tint * 100f).toInt()
            if (v > 0) "+$v" else v.toString()
        }
    }

    fun isParameterModified(param: ColorAdjustParameter): Boolean = when (param) {
        ColorAdjustParameter.BRIGHTNESS -> kotlin.math.abs(brightness) > 0.01f
        ColorAdjustParameter.CONTRAST -> kotlin.math.abs(contrast - 1f) > 0.01f
        ColorAdjustParameter.SATURATION -> kotlin.math.abs(saturation - 1f) > 0.01f
        ColorAdjustParameter.TEMPERATURE -> kotlin.math.abs(temperature) > 0.01f
        ColorAdjustParameter.TINT -> kotlin.math.abs(tint) > 0.01f
    }

    companion object {
        val DEFAULT = ColorAdjustments()
    }
}

/**
 * Multiplies the selected [FilmLook] matrix with real-time [ColorAdjustments] into a single
 * 4x5 Android ColorMatrix array, or returns null if both are completely neutral.
 */
fun buildCombinedColorMatrix(
    filmLook: FilmLook,
    adjustments: ColorAdjustments,
): FloatArray? {
    val lookMatrix = filmLook.matrix
    if (lookMatrix == null && !adjustments.isModified) return null

    var result = android.graphics.ColorMatrix().apply {
        if (lookMatrix != null) set(lookMatrix)
    }

    if (kotlin.math.abs(adjustments.saturation - 1f) > 0.01f) {
        val sat = android.graphics.ColorMatrix().apply {
            setSaturation(adjustments.saturation)
        }
        result.postConcat(sat)
    }

    if (kotlin.math.abs(adjustments.contrast - 1f) > 0.01f ||
        kotlin.math.abs(adjustments.brightness) > 0.01f
    ) {
        val c = adjustments.contrast
        val offset = (-0.5f * c + 0.5f) * 255f + adjustments.brightness * 60f
        val cb = android.graphics.ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, offset,
                0f, c, 0f, 0f, offset,
                0f, 0f, c, 0f, offset,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        result.postConcat(cb)
    }

    if (kotlin.math.abs(adjustments.temperature) > 0.01f ||
        kotlin.math.abs(adjustments.tint) > 0.01f
    ) {
        val warm = adjustments.temperature
        val tint = adjustments.tint
        val rScale = (1f + warm * 0.22f + tint * 0.12f).coerceIn(0.6f, 1.5f)
        val gScale = (1f - tint * 0.16f).coerceIn(0.6f, 1.5f)
        val bScale = (1f - warm * 0.24f + tint * 0.12f).coerceIn(0.6f, 1.5f)
        val rBias = warm * 14f
        val bBias = -warm * 14f
        val wb = android.graphics.ColorMatrix(
            floatArrayOf(
                rScale, 0f, 0f, 0f, rBias,
                0f, gScale, 0f, 0f, 0f,
                0f, 0f, bScale, 0f, bBias,
                0f, 0f, 0f, 1f, 0f,
            )
        )
        result.postConcat(wb)
    }

    return result.array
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
    val colorAdjustments: ColorAdjustments = ColorAdjustments.DEFAULT,
    val selectedColorParam: ColorAdjustParameter = ColorAdjustParameter.SATURATION,
    val showFilterStrip: Boolean = false,
    val showColorPanel: Boolean = false,
    val previewOriginalColor: Boolean = false,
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
