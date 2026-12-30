package com.example.ui

import android.Manifest
import android.app.Application
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.camera.CameraEngine
import com.example.camera.HorizonLevelSensor
import com.example.data.CameraSettingsRepository
import com.example.data.MediaRepository
import com.example.model.AppScreen
import com.example.model.AspectRatioOption
import com.example.model.CameraCapabilities
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.CapturePriority
import com.example.model.CapturedMediaItem
import com.example.model.FilmLook
import com.example.model.FocusIndicatorState
import com.example.model.GridMode
import com.example.model.VideoResolution
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CameraViewModel(application: Application) : AndroidViewModel(application) {

    val cameraEngine = CameraEngine(application.applicationContext)
    private val settingsRepository = CameraSettingsRepository(application.applicationContext)
    private val mediaRepository = MediaRepository(application.applicationContext)
    private val horizonSensor = HorizonLevelSensor(application.applicationContext)

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var focusHideJob: Job? = null
    private var statusJob: Job? = null
    private var horizonJob: Job? = null

    init {
        viewModelScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                _uiState.update { it.copy(settings = settings) }
                if (settings.showLevel) {
                    startHorizonUpdates()
                } else {
                    stopHorizonUpdates()
                }
            }
        }
        refreshMedia()
    }

    private fun startHorizonUpdates() {
        if (horizonJob?.isActive == true) return
        horizonJob = viewModelScope.launch {
            horizonSensor.observeHorizon().collect { state ->
                _uiState.update { it.copy(horizon = state) }
            }
        }
    }

    private fun stopHorizonUpdates() {
        horizonJob?.cancel()
        horizonJob = null
    }

    fun onCameraBound(capabilities: CameraCapabilities) {
        _uiState.update { current ->
            val clampedFlash = if (!capabilities.hasFlash) {
                com.example.model.FlashModeOption.OFF
            } else {
                current.flashMode
            }
            val clampedZoom = current.zoomRatio.coerceIn(
                capabilities.minZoomRatio,
                capabilities.maxZoomRatio,
            )
            current.copy(
                capabilities = capabilities,
                flashMode = clampedFlash,
                zoomRatio = clampedZoom,
                exposureIndex = 0,
                cameraError = null,
                isCameraReady = true,
            )
        }
        if (_uiState.value.mode == CameraMode.VIDEO && !capabilities.isVideoSupported) {
            showStatusMessage(getApplication<Application>().getString(R.string.video_not_supported))
        }
    }

    fun onCameraError(message: String) {
        _uiState.update { it.copy(cameraError = message, isCameraReady = false) }
    }

    fun setMode(mode: CameraMode) {
        if (_uiState.value.isRecordingVideo) return
        cancelTimer()
        _uiState.update {
            it.copy(
                mode = mode,
                exposureIndex = 0,
                focusIndicator = it.focusIndicator.copy(isVisible = false),
            )
        }
    }

    fun flipCamera() {
        if (_uiState.value.isRecordingVideo) return
        val caps = _uiState.value.capabilities
        if (!caps.hasBackCamera || !caps.hasFrontCamera) return
        cancelTimer()
        _uiState.update {
            it.copy(
                isFrontCamera = !it.isFrontCamera,
                zoomRatio = 1f,
                exposureIndex = 0,
                focusIndicator = it.focusIndicator.copy(isVisible = false),
            )
        }
    }

    fun cycleFlashMode() {
        val current = _uiState.value
        val next = current.flashMode.next(current.capabilities.hasFlash)
        cameraEngine.applyFlashAndTorch(next)
        _uiState.update { it.copy(flashMode = next) }
    }

    fun cycleTimerOption() {
        cancelTimer()
        _uiState.update { it.copy(timerOption = it.timerOption.next()) }
    }

    fun cycleAspectRatio() {
        val values = AspectRatioOption.entries
        val current = _uiState.value.settings.aspectRatio
        val next = values[(current.ordinal + 1) % values.size]
        setAspectRatio(next)
    }

    fun toggleFilterStrip() {
        _uiState.update {
            val next = !it.showFilterStrip
            it.copy(
                showFilterStrip = next,
                showColorPanel = if (next) false else it.showColorPanel,
                previewOriginalColor = if (!next) false else it.previewOriginalColor,
            )
        }
    }

    fun toggleColorPanel() {
        _uiState.update {
            val next = !it.showColorPanel
            it.copy(
                showColorPanel = next,
                showFilterStrip = if (next) false else it.showFilterStrip,
                previewOriginalColor = if (!next) false else it.previewOriginalColor,
            )
        }
    }

    fun selectColorParameter(param: com.example.model.ColorAdjustParameter) {
        _uiState.update { it.copy(selectedColorParam = param, previewOriginalColor = false) }
    }

    fun updateColorAdjustment(param: com.example.model.ColorAdjustParameter, value: Float) {
        _uiState.update {
            it.copy(
                colorAdjustments = it.colorAdjustments.withValue(param, value),
                previewOriginalColor = false,
            )
        }
    }

    fun toggleCompareOriginalColor() {
        _uiState.update { it.copy(previewOriginalColor = !it.previewOriginalColor) }
    }

    fun resetColorAdjustments() {
        _uiState.update {
            it.copy(
                colorAdjustments = com.example.model.ColorAdjustments.DEFAULT,
                previewOriginalColor = false,
            )
        }
    }

    fun selectFilmLook(look: FilmLook) {
        _uiState.update { it.copy(filmLook = look, previewOriginalColor = false) }
    }

    fun setSettingsSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = visible) }
    }

    fun setGridMode(mode: GridMode) {
        viewModelScope.launch { settingsRepository.updateGridMode(mode) }
    }

    fun setShowLevel(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateShowLevel(enabled) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateHapticsEnabled(enabled) }
    }

    fun setMirrorFrontCamera(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateMirrorFront(enabled) }
    }

    fun setRecordAudio(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.updateRecordAudio(enabled) }
    }

    fun setCapturePriority(priority: CapturePriority) {
        viewModelScope.launch { settingsRepository.updateCapturePriority(priority) }
    }

    fun setVideoResolution(resolution: VideoResolution) {
        viewModelScope.launch { settingsRepository.updateVideoResolution(resolution) }
    }

    fun setAspectRatio(aspectRatio: AspectRatioOption) {
        viewModelScope.launch { settingsRepository.updateAspectRatio(aspectRatio) }
    }

    fun setZoomRatio(ratio: Float) {
        val caps = _uiState.value.capabilities
        val clamped = ratio.coerceIn(caps.minZoomRatio, caps.maxZoomRatio)
        cameraEngine.setZoomRatio(clamped)
        _uiState.update { it.copy(zoomRatio = clamped) }
    }

    fun setExposureIndex(index: Int) {
        val caps = _uiState.value.capabilities
        val clamped = index.coerceIn(caps.exposureMinIndex, caps.exposureMaxIndex)
        cameraEngine.setExposureIndex(clamped)
        _uiState.update { it.copy(exposureIndex = clamped) }
        scheduleHideFocus()
    }

    fun onFocusTapped(x: Float, y: Float) {
        val ts = System.currentTimeMillis()
        _uiState.update {
            it.copy(
                focusIndicator = FocusIndicatorState(
                    x = x,
                    y = y,
                    isVisible = true,
                    isLocked = false,
                    timestampMs = ts,
                )
            )
        }
        scheduleHideFocus()
    }

    fun onFocusResult(locked: Boolean) {
        _uiState.update {
            it.copy(
                focusIndicator = it.focusIndicator.copy(isLocked = locked)
            )
        }
    }

    private fun scheduleHideFocus() {
        focusHideJob?.cancel()
        focusHideJob = viewModelScope.launch {
            delay(3600L)
            _uiState.update {
                it.copy(focusIndicator = it.focusIndicator.copy(isVisible = false))
            }
        }
    }

    fun onShutterPressed() {
        val state = _uiState.value
        if (state.mode == CameraMode.VIDEO) {
            if (state.isRecordingVideo) {
                cameraEngine.stopVideoRecording()
            } else if (!state.capabilities.isVideoSupported) {
                showStatusMessage(getApplication<Application>().getString(R.string.video_not_supported))
            } else {
                startVideoRecording()
            }
            return
        }

        if (state.isCapturingPhoto) return
        if (state.countdownRemaining > 0) {
            cancelTimer()
            return
        }

        val delaySeconds = state.timerOption.seconds
        if (delaySeconds > 0) {
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                for (sec in delaySeconds downTo 1) {
                    _uiState.update { it.copy(countdownRemaining = sec) }
                    delay(1000L)
                }
                _uiState.update { it.copy(countdownRemaining = 0) }
                executePhotoCapture()
            }
        } else {
            executePhotoCapture()
        }
    }

    fun cancelTimer() {
        timerJob?.cancel()
        timerJob = null
        _uiState.update { it.copy(countdownRemaining = 0) }
    }

    private fun executePhotoCapture() {
        val snapshot = _uiState.value
        _uiState.update {
            it.copy(
                isCapturingPhoto = true,
                shutterFlashTrigger = it.shutterFlashTrigger + 1,
            )
        }

        cameraEngine.takePhoto(
            onCaptured = { bytes, rotationDegrees ->
                viewModelScope.launch {
                    val savedUri = mediaRepository.saveProcessedPhoto(
                        jpegBytes = bytes,
                        rotationDegrees = rotationDegrees,
                        mirrorHorizontal = snapshot.isFrontCamera && snapshot.settings.mirrorFrontCamera,
                        aspectRatio = snapshot.settings.aspectRatio,
                        filmLook = snapshot.filmLook,
                        colorAdjustments = snapshot.colorAdjustments,
                    )
                    _uiState.update { it.copy(isCapturingPhoto = false) }
                    if (savedUri != null) {
                        showStatusMessage(getApplication<Application>().getString(R.string.capture_saved_photo))
                        refreshMedia()
                    } else {
                        showStatusMessage(getApplication<Application>().getString(R.string.capture_failed))
                    }
                }
            },
            onError = { error ->
                _uiState.update { it.copy(isCapturingPhoto = false) }
                showStatusMessage(error)
            },
        )
    }

    private fun startVideoRecording() {
        val app = getApplication<Application>()
        val hasAudioPermission = ContextCompat.checkSelfPermission(
            app,
            Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED
        val enableAudio = _uiState.value.settings.recordAudio && hasAudioPermission

        cameraEngine.startVideoRecording(
            enableAudio = enableAudio,
            onStarted = {
                _uiState.update {
                    it.copy(
                        isRecordingVideo = true,
                        isVideoPaused = false,
                        recordingDurationMs = 0L,
                    )
                }
            },
            onStatus = { durationMs ->
                _uiState.update { it.copy(recordingDurationMs = durationMs) }
            },
            onPaused = {
                _uiState.update { it.copy(isVideoPaused = true) }
            },
            onResumed = {
                _uiState.update { it.copy(isVideoPaused = false) }
            },
            onFinalized = { uri, error ->
                _uiState.update {
                    it.copy(
                        isRecordingVideo = false,
                        isVideoPaused = false,
                        recordingDurationMs = 0L,
                    )
                }
                if (uri != null) {
                    showStatusMessage(app.getString(R.string.capture_saved_video))
                    refreshMedia()
                } else if (error != null) {
                    showStatusMessage(error)
                }
            },
        )
    }

    fun toggleVideoPause() {
        val state = _uiState.value
        if (!state.isRecordingVideo) return
        if (state.isVideoPaused) {
            cameraEngine.resumeVideo()
        } else {
            cameraEngine.togglePauseVideo()
        }
    }

    fun openGallery() {
        if (_uiState.value.isRecordingVideo) return
        cancelTimer()
        refreshMedia()
        _uiState.update { it.copy(screen = AppScreen.GALLERY) }
    }

    fun openCamera() {
        _uiState.update {
            it.copy(
                screen = AppScreen.CAMERA,
                selectedMedia = null,
                selectedMediaExif = null,
            )
        }
    }

    fun openMediaViewer(item: CapturedMediaItem) {
        _uiState.update {
            it.copy(
                screen = AppScreen.VIEWER,
                selectedMedia = item,
                selectedMediaExif = null,
            )
        }
        viewModelScope.launch {
            val exif = mediaRepository.loadExifDetails(item)
            _uiState.update { state ->
                if (state.selectedMedia?.uri == item.uri) {
                    state.copy(selectedMediaExif = exif)
                } else {
                    state
                }
            }
        }
    }

    fun openPickedMedia(uri: Uri) {
        viewModelScope.launch {
            val item = mediaRepository.buildPickedMediaItem(uri)
            openMediaViewer(item)
        }
    }

    fun navigateBackFromViewer() {
        _uiState.update {
            it.copy(
                screen = AppScreen.GALLERY,
                selectedMedia = null,
                selectedMediaExif = null,
            )
        }
    }

    fun deleteSelectedMedia() {
        val target = _uiState.value.selectedMedia ?: return
        viewModelScope.launch {
            val deleted = mediaRepository.deleteMedia(target.uri)
            if (deleted) {
                refreshMedia()
                _uiState.update {
                    it.copy(
                        screen = AppScreen.GALLERY,
                        selectedMedia = null,
                        selectedMediaExif = null,
                    )
                }
                showStatusMessage("Deleted")
            } else {
                showStatusMessage("Unable to delete this item")
            }
        }
    }

    fun refreshMedia() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMedia = true) }
            val items = mediaRepository.loadCapturedMedia()
            _uiState.update { it.copy(mediaItems = items, isLoadingMedia = false) }
        }
    }

    private fun showStatusMessage(message: String) {
        statusJob?.cancel()
        _uiState.update { it.copy(statusMessage = message) }
        statusJob = viewModelScope.launch {
            delay(2200L)
            _uiState.update { it.copy(statusMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        cameraEngine.shutdown()
    }
}
