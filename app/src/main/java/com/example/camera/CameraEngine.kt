package com.example.camera

import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.display.DisplayManager
import android.media.CamcorderProfile
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import android.view.Display
import android.view.Surface
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.DynamicRange
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.data.MediaRepository
import com.example.model.AspectRatioOption
import com.example.model.CameraCapabilities
import com.example.model.CameraMode
import com.example.model.CapturePriority
import com.example.model.FlashModeOption
import com.example.model.VideoResolution
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class CameraEngine(private val context: Context) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var activeRecording: Recording? = null
    private val captureExecutor: ExecutorService = Executors.newSingleThreadExecutor()

    private fun currentDisplayRotation(): Int {
        val dm = context.getSystemService(DisplayManager::class.java)
        return dm?.getDisplay(Display.DEFAULT_DISPLAY)?.rotation ?: Surface.ROTATION_0
    }

    fun bind(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        mode: CameraMode,
        isFrontCamera: Boolean,
        aspectRatio: AspectRatioOption,
        flashMode: FlashModeOption,
        capturePriority: CapturePriority,
        videoResolution: VideoResolution,
        onReady: (CameraCapabilities) -> Unit,
        onError: (String) -> Unit,
    ) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                cameraProvider = provider

                val hasBack = provider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)
                val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)

                if (!hasBack && !hasFront) {
                    onError("No camera sensor detected on this device.")
                    return@addListener
                }

                val useFront = when {
                    isFrontCamera && hasFront -> true
                    !isFrontCamera && hasBack -> false
                    hasBack -> false
                    else -> true
                }
                val selector = if (useFront) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val cameraAspect = when (aspectRatio) {
                    AspectRatioOption.RATIO_16_9 -> AspectRatio.RATIO_16_9
                    AspectRatioOption.RATIO_4_3, AspectRatioOption.RATIO_1_1 -> AspectRatio.RATIO_4_3
                }

                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(
                        AspectRatioStrategy(
                            cameraAspect,
                            AspectRatioStrategy.FALLBACK_RULE_AUTO,
                        )
                    )
                    .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                    .build()

                val rotation = currentDisplayRotation()
                val preview = Preview.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setTargetRotation(rotation)
                    .build()
                    .also { it.surfaceProvider = previewView.surfaceProvider }

                provider.unbindAll()
                imageCapture = null
                videoCapture = null

                val candidateCameraInfo = selector.filter(provider.availableCameraInfos).firstOrNull()
                val supportedVideoQualities = candidateCameraInfo
                    ?.let(::findSupportedVideoQualities)
                    .orEmpty()
                val isVideoSupported = supportedVideoQualities.isNotEmpty()

                val boundCamera = if (mode == CameraMode.PHOTO) {
                    val capMode = when (capturePriority) {
                        CapturePriority.MAX_QUALITY -> ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                        CapturePriority.FAST_SHUTTER -> ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                    }
                    val capture = ImageCapture.Builder()
                        .setCaptureMode(capMode)
                        .setResolutionSelector(resolutionSelector)
                        .setJpegQuality(98)
                        .setTargetRotation(rotation)
                        .setFlashMode(toImageCaptureFlashMode(flashMode))
                        .build()
                    imageCapture = capture
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, capture)
                } else if (isVideoSupported) {
                    val preferredQuality = when (videoResolution) {
                        VideoResolution.UHD_4K -> Quality.UHD
                        VideoResolution.FHD_1080 -> Quality.FHD
                        VideoResolution.HD_720 -> Quality.HD
                    }
                    val orderedQualities = buildList {
                        if (preferredQuality in supportedVideoQualities) add(preferredQuality)
                        supportedVideoQualities.forEach { if (it !in this) add(it) }
                    }
                    val qualitySelector = QualitySelector.fromOrderedList(
                        orderedQualities,
                        FallbackStrategy.lowerQualityOrHigherThan(orderedQualities.last()),
                    )
                    val recorder = Recorder.Builder()
                        .setQualitySelector(qualitySelector)
                        .setExecutor(captureExecutor)
                        .build()
                    val video = VideoCapture.Builder(recorder)
                        .setDynamicRange(DynamicRange.SDR)
                        .setTargetRotation(rotation)
                        .build()
                    videoCapture = video
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, video)
                } else {
                    // Camera HAL reports no supported EncoderProfiles; keep live Preview running without instantiating Recorder.
                    provider.bindToLifecycle(lifecycleOwner, selector, preview)
                }

                camera = boundCamera
                applyFlashAndTorch(flashMode)

                val zoomState = boundCamera.cameraInfo.zoomState.value
                val exposureState = boundCamera.cameraInfo.exposureState
                val capabilities = CameraCapabilities(
                    hasBackCamera = hasBack,
                    hasFrontCamera = hasFront,
                    hasFlash = boundCamera.cameraInfo.hasFlashUnit(),
                    minZoomRatio = zoomState?.minZoomRatio ?: 1f,
                    maxZoomRatio = zoomState?.maxZoomRatio ?: 1f,
                    exposureMinIndex = if (exposureState.isExposureCompensationSupported) {
                        exposureState.exposureCompensationRange.lower
                    } else {
                        0
                    },
                    exposureMaxIndex = if (exposureState.isExposureCompensationSupported) {
                        exposureState.exposureCompensationRange.upper
                    } else {
                        0
                    },
                    exposureStep = exposureState.exposureCompensationStep.toFloat(),
                    isVideoSupported = isVideoSupported,
                )
                onReady(capabilities)
            } catch (e: Exception) {
                onError(e.localizedMessage ?: "Unable to open camera preview.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun findSupportedVideoQualities(cameraInfo: CameraInfo): List<Quality> {
        val c2Info = runCatching { Camera2CameraInfo.from(cameraInfo) }.getOrNull()
            ?: return emptyList()
        val cameraId = c2Info.cameraId
        val numericId = cameraId.toIntOrNull() ?: return emptyList()

        // Ensure the camera sensor advertises at least one MediaRecorder output size.
        val recorderSizes: Set<Size> = runCatching {
            val map = c2Info.getCameraCharacteristic(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP)
            map?.getOutputSizes(MediaRecorder::class.java)?.toSet().orEmpty()
        }.getOrDefault(emptySet())
        if (recorderSizes.isEmpty()) return emptyList()

        val codecInfos = runCatching {
            MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos.filter { it.isEncoder }
        }.getOrDefault(emptyList())
        if (codecInfos.isEmpty()) return emptyList()

        val candidates = listOf(
            CamcorderProfile.QUALITY_2160P to Quality.UHD,
            CamcorderProfile.QUALITY_1080P to Quality.FHD,
            CamcorderProfile.QUALITY_720P to Quality.HD,
            CamcorderProfile.QUALITY_480P to Quality.SD,
        )

        return candidates.mapNotNull { (profileId, quality) ->
            val supported = runCatching {
                // Always check hasProfile first because getAll logs E/MediaProfiles when a profile is absent.
                if (!CamcorderProfile.hasProfile(numericId, profileId)) {
                    false
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val profiles = CamcorderProfile.getAll(cameraId, profileId) ?: return@runCatching false
                    profiles.videoProfiles.any { vp ->
                        val isSdr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            vp.bitDepth == 8
                        } else {
                            true
                        }
                        val validSize = vp.width > 0 && vp.height > 0 &&
                            Size(vp.width, vp.height) in recorderSizes
                        val validParams = vp.bitrate > 0 && vp.frameRate > 0 && isSdr
                        validSize && validParams && hasMatchingVideoEncoder(
                            codecInfos = codecInfos,
                            mimeType = vp.mediaType,
                            width = vp.width,
                            height = vp.height,
                            frameRate = vp.frameRate,
                        )
                    }
                } else {
                    @Suppress("DEPRECATION")
                    val legacy = CamcorderProfile.get(numericId, profileId) ?: return@runCatching false
                    val mimeType = legacyCodecToMime(legacy.videoCodec) ?: return@runCatching false
                    val validSize = legacy.videoFrameWidth > 0 && legacy.videoFrameHeight > 0 &&
                        Size(legacy.videoFrameWidth, legacy.videoFrameHeight) in recorderSizes
                    val validParams = legacy.videoBitRate > 0 && legacy.videoFrameRate > 0
                    validSize && validParams && hasMatchingVideoEncoder(
                        codecInfos = codecInfos,
                        mimeType = mimeType,
                        width = legacy.videoFrameWidth,
                        height = legacy.videoFrameHeight,
                        frameRate = legacy.videoFrameRate,
                    )
                }
            }.getOrDefault(false)
            if (supported) quality else null
        }
    }

    private fun hasMatchingVideoEncoder(
        codecInfos: List<android.media.MediaCodecInfo>,
        mimeType: String,
        width: Int,
        height: Int,
        frameRate: Int,
    ): Boolean {
        if (mimeType.isBlank()) return false
        return codecInfos.any { info ->
            val supportsMime = info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            if (!supportsMime) return@any false
            runCatching {
                val videoCaps = info.getCapabilitiesForType(mimeType).videoCapabilities ?: return@runCatching false
                videoCaps.areSizeAndRateSupported(width, height, frameRate.toDouble())
            }.getOrDefault(false)
        }
    }

    private fun legacyCodecToMime(codec: Int): String? = when (codec) {
        MediaRecorder.VideoEncoder.H264 -> MediaFormat.MIMETYPE_VIDEO_AVC
        MediaRecorder.VideoEncoder.HEVC -> MediaFormat.MIMETYPE_VIDEO_HEVC
        MediaRecorder.VideoEncoder.VP8 -> MediaFormat.MIMETYPE_VIDEO_VP8
        MediaRecorder.VideoEncoder.MPEG_4_SP -> MediaFormat.MIMETYPE_VIDEO_MPEG4
        MediaRecorder.VideoEncoder.H263 -> MediaFormat.MIMETYPE_VIDEO_H263
        else -> null
    }

    private fun toImageCaptureFlashMode(mode: FlashModeOption): Int = when (mode) {
        FlashModeOption.ON -> ImageCapture.FLASH_MODE_ON
        FlashModeOption.AUTO -> ImageCapture.FLASH_MODE_AUTO
        FlashModeOption.OFF, FlashModeOption.TORCH -> ImageCapture.FLASH_MODE_OFF
    }

    fun applyFlashAndTorch(mode: FlashModeOption) {
        imageCapture?.flashMode = toImageCaptureFlashMode(mode)
        val hasFlash = camera?.cameraInfo?.hasFlashUnit() == true
        if (hasFlash) {
            camera?.cameraControl?.enableTorch(mode == FlashModeOption.TORCH)
        }
    }

    fun setZoomRatio(ratio: Float) {
        val zoomState = camera?.cameraInfo?.zoomState?.value ?: return
        val clamped = ratio.coerceIn(zoomState.minZoomRatio, zoomState.maxZoomRatio)
        camera?.cameraControl?.setZoomRatio(clamped)
    }

    fun getCurrentZoomRatio(): Float = camera?.cameraInfo?.zoomState?.value?.zoomRatio ?: 1f

    fun setExposureIndex(index: Int) {
        val state = camera?.cameraInfo?.exposureState ?: return
        if (!state.isExposureCompensationSupported) return
        val clamped = index.coerceIn(
            state.exposureCompensationRange.lower,
            state.exposureCompensationRange.upper,
        )
        camera?.cameraControl?.setExposureCompensationIndex(clamped)
    }

    fun focusAt(previewView: PreviewView, x: Float, y: Float, onResult: (Boolean) -> Unit) {
        val cam = camera ?: return
        val point = previewView.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(
            point,
            FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE,
        )
            .setAutoCancelDuration(4, TimeUnit.SECONDS)
            .build()
        val future = cam.cameraControl.startFocusAndMetering(action)
        future.addListener({
            val success = runCatching { future.get().isFocusSuccessful }.getOrDefault(false)
            onResult(success)
        }, ContextCompat.getMainExecutor(context))
    }

    fun takePhoto(
        onCaptured: (bytes: ByteArray, rotationDegrees: Int) -> Unit,
        onError: (String) -> Unit,
    ) {
        val capture = imageCapture ?: run {
            onError("Camera not ready yet.")
            return
        }
        capture.targetRotation = currentDisplayRotation()
        capture.takePicture(
            captureExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    try {
                        val buffer = image.planes[0].buffer
                        val bytes = ByteArray(buffer.remaining())
                        buffer.get(bytes)
                        val rotation = image.imageInfo.rotationDegrees
                        onCaptured(bytes, rotation)
                    } catch (e: Exception) {
                        onError(e.localizedMessage ?: "Failed to read captured photo.")
                    } finally {
                        image.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    onError(exception.localizedMessage ?: "Capture failed.")
                }
            },
        )
    }

    @SuppressLint("MissingPermission")
    fun startVideoRecording(
        enableAudio: Boolean,
        onStarted: () -> Unit,
        onStatus: (durationMs: Long) -> Unit,
        onPaused: () -> Unit,
        onResumed: () -> Unit,
        onFinalized: (Uri?, String?) -> Unit,
    ) {
        val video = videoCapture ?: run {
            onFinalized(null, "Video recorder not ready.")
            return
        }
        video.targetRotation = currentDisplayRotation()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val filename = "VID_$timestamp.mp4"
        val contentValues = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
            put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, MediaRepository.RELATIVE_DIR)
            }
        }

        val outputOptions = MediaStoreOutputOptions.Builder(
            context.contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
        )
            .setContentValues(contentValues)
            .build()

        var pending = video.output.prepareRecording(context, outputOptions)
        if (enableAudio) {
            pending = pending.withAudioEnabled()
        }

        activeRecording = pending.start(ContextCompat.getMainExecutor(context)) { event ->
            when (event) {
                is VideoRecordEvent.Start -> onStarted()
                is VideoRecordEvent.Pause -> onPaused()
                is VideoRecordEvent.Resume -> onResumed()
                is VideoRecordEvent.Status -> {
                    val ms = event.recordingStats.recordedDurationNanos / 1_000_000L
                    onStatus(ms)
                }
                is VideoRecordEvent.Finalize -> {
                    activeRecording = null
                    if (event.hasError()) {
                        val msg = if (event.error == VideoRecordEvent.Finalize.ERROR_NO_VALID_DATA) {
                            "Recording too short."
                        } else {
                            event.cause?.localizedMessage ?: "Video recording failed."
                        }
                        onFinalized(null, msg)
                    } else {
                        onFinalized(event.outputResults.outputUri, null)
                    }
                }
            }
        }
    }

    fun togglePauseVideo() {
        val rec = activeRecording ?: return
        // Recording handles pause/resume via tracked state in ViewModel
        rec.pause()
    }

    fun resumeVideo() {
        activeRecording?.resume()
    }

    fun stopVideoRecording() {
        activeRecording?.stop()
    }

    fun shutdown() {
        runCatching { activeRecording?.stop() }
        activeRecording = null
        runCatching { cameraProvider?.unbindAll() }
        captureExecutor.shutdown()
    }
}
