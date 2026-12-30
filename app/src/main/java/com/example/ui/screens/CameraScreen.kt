package com.example.ui.screens

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NoPhotography
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.camera.CameraEngine
import com.example.model.AspectRatioOption
import com.example.model.CameraCapabilities
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.CapturePriority
import com.example.model.ColorAdjustParameter
import com.example.model.FilmLook
import com.example.model.GridMode
import com.example.model.VideoResolution
import com.example.model.buildCombinedColorMatrix
import com.example.ui.components.CameraSettingsSheet
import com.example.ui.components.CameraTopBar
import com.example.ui.components.CaptureBottomBar
import com.example.ui.components.ColorAdjustPanel
import com.example.ui.components.CompositionGridOverlay
import com.example.ui.components.CountdownOverlay
import com.example.ui.components.FilmLookStrip
import com.example.ui.components.FlipOrPauseButton
import com.example.ui.components.FocusReticleOverlay
import com.example.ui.components.GalleryThumbnailButton
import com.example.ui.components.HorizonLevelOverlay
import com.example.ui.components.ModeSwitcherRow
import com.example.ui.components.ShutterButton
import com.example.ui.components.ShutterFlashOverlay
import com.example.ui.components.ZoomPillBar
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AlabasterMuted
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TungstenAmber

@Composable
fun CameraScreen(
    uiState: CameraUiState,
    cameraEngine: CameraEngine,
    hasAudioPermission: Boolean,
    onCameraBound: (CameraCapabilities) -> Unit,
    onCameraError: (String) -> Unit,
    onSelectMode: (CameraMode) -> Unit,
    onFlipCamera: () -> Unit,
    onFlashClick: () -> Unit,
    onTimerClick: () -> Unit,
    onAspectClick: () -> Unit,
    onToggleFilterStrip: () -> Unit,
    onToggleColorPanel: () -> Unit,
    onSelectColorParam: (ColorAdjustParameter) -> Unit,
    onColorValueChange: (ColorAdjustParameter, Float) -> Unit,
    onToggleCompareOriginal: () -> Unit,
    onResetColorAdjustments: () -> Unit,
    onSelectFilmLook: (FilmLook) -> Unit,
    onSetSettingsVisible: (Boolean) -> Unit,
    onZoomChange: (Float) -> Unit,
    onExposureChange: (Int) -> Unit,
    onFocusTapped: (Float, Float) -> Unit,
    onFocusResult: (Boolean) -> Unit,
    onShutterPressed: () -> Unit,
    onTogglePauseVideo: () -> Unit,
    onOpenGallery: () -> Unit,
    onGridModeChange: (GridMode) -> Unit,
    onShowLevelChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onMirrorFrontChange: (Boolean) -> Unit,
    onRecordAudioChange: (Boolean) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onCapturePriorityChange: (CapturePriority) -> Unit,
    onVideoResolutionChange: (VideoResolution) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var flipCount by remember { mutableIntStateOf(0) }

    val performHaptic = remember(uiState.settings.hapticsEnabled, view) {
        { heavy: Boolean ->
            if (uiState.settings.hapticsEnabled) {
                val feedback = if (heavy) {
                    HapticFeedbackConstants.LONG_PRESS
                } else {
                    HapticFeedbackConstants.CLOCK_TICK
                }
                view.performHapticFeedback(feedback)
            }
        }
    }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }

    // Bind CameraX whenever camera configuration changes
    LaunchedEffect(
        lifecycleOwner,
        uiState.mode,
        uiState.isFrontCamera,
        uiState.settings.aspectRatio,
        uiState.settings.capturePriority,
        uiState.settings.videoResolution,
    ) {
        cameraEngine.bind(
            lifecycleOwner = lifecycleOwner,
            previewView = previewView,
            mode = uiState.mode,
            isFrontCamera = uiState.isFrontCamera,
            aspectRatio = uiState.settings.aspectRatio,
            flashMode = uiState.flashMode,
            capturePriority = uiState.settings.capturePriority,
            videoResolution = uiState.settings.videoResolution,
            onReady = onCameraBound,
            onError = onCameraError,
        )
    }

    // Apply combined real-time film look + manual color adjustments on API 31+
    LaunchedEffect(
        uiState.filmLook,
        uiState.colorAdjustments,
        uiState.previewOriginalColor,
        previewView,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val matrix = if (uiState.previewOriginalColor) {
                null
            } else {
                buildCombinedColorMatrix(uiState.filmLook, uiState.colorAdjustments)
            }
            previewView.setRenderEffect(
                if (matrix != null) {
                    RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(ColorMatrix(matrix)))
                } else {
                    null
                }
            )
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        val isWideLayout = maxWidth > maxHeight && maxWidth >= 600.dp

        if (isWideLayout) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .windowInsetsPadding(WindowInsets.navigationBars),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
                ) {
                    ViewfinderFrame(
                        previewView = previewView,
                        uiState = uiState,
                        cameraEngine = cameraEngine,
                        onZoomChange = onZoomChange,
                        onFocusTapped = onFocusTapped,
                        onFocusResult = onFocusResult,
                        onExposureChange = onExposureChange,
                        modifier = Modifier.fillMaxSize(),
                    )
                    CameraTopBar(
                        flashMode = uiState.flashMode,
                        hasFlash = uiState.capabilities.hasFlash,
                        timerOption = uiState.timerOption,
                        aspectRatio = uiState.settings.aspectRatio,
                        showFilterStrip = uiState.showFilterStrip,
                        showColorPanel = uiState.showColorPanel,
                        activeFilmLook = uiState.filmLook,
                        isColorModified = uiState.colorAdjustments.isModified,
                        isRecordingVideo = uiState.isRecordingVideo,
                        isVideoPaused = uiState.isVideoPaused,
                        recordingDurationMs = uiState.recordingDurationMs,
                        onFlashClick = {
                            performHaptic(false)
                            onFlashClick()
                        },
                        onTimerClick = {
                            performHaptic(false)
                            onTimerClick()
                        },
                        onAspectClick = {
                            performHaptic(false)
                            onAspectClick()
                        },
                        onFilterClick = {
                            performHaptic(false)
                            onToggleFilterStrip()
                        },
                        onColorAdjustClick = {
                            performHaptic(false)
                            onToggleColorPanel()
                        },
                        onSettingsClick = {
                            performHaptic(false)
                            onSetSettingsVisible(true)
                        },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp),
                    ) {
                        FilmLookStrip(
                            visible = uiState.showFilterStrip,
                            selectedLook = uiState.filmLook,
                            onSelectLook = {
                                performHaptic(false)
                                onSelectFilmLook(it)
                            },
                        )
                        ColorAdjustPanel(
                            visible = uiState.showColorPanel,
                            adjustments = uiState.colorAdjustments,
                            selectedParam = uiState.selectedColorParam,
                            previewOriginal = uiState.previewOriginalColor,
                            onSelectParam = {
                                performHaptic(false)
                                onSelectColorParam(it)
                            },
                            onValueChange = onColorValueChange,
                            onToggleCompare = {
                                performHaptic(false)
                                onToggleCompareOriginal()
                            },
                            onResetAll = {
                                performHaptic(false)
                                onResetColorAdjustments()
                            },
                        )
                        StatusToastPill(message = uiState.statusMessage)
                        Spacer(modifier = Modifier.height(6.dp))
                        ZoomPillBar(
                            currentZoom = uiState.zoomRatio,
                            minZoom = uiState.capabilities.minZoomRatio,
                            maxZoom = uiState.capabilities.maxZoomRatio,
                            onZoomSelected = {
                                performHaptic(false)
                                onZoomChange(it)
                            },
                        )
                    }
                }

                // Side shutter rail for landscape / tablets
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .width(124.dp)
                        .fillMaxHeight()
                        .background(ObsidianBlack)
                        .padding(vertical = 20.dp, horizontal = 8.dp),
                ) {
                    FlipOrPauseButton(
                        isRecordingVideo = uiState.isRecordingVideo,
                        isVideoPaused = uiState.isVideoPaused,
                        flipCount = flipCount,
                        canFlip = uiState.capabilities.hasBackCamera && uiState.capabilities.hasFrontCamera,
                        onFlip = {
                            performHaptic(false)
                            flipCount++
                            onFlipCamera()
                        },
                        onTogglePause = {
                            performHaptic(false)
                            onTogglePauseVideo()
                        },
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ShutterButton(
                            mode = uiState.mode,
                            isRecordingVideo = uiState.isRecordingVideo,
                            isCapturingPhoto = uiState.isCapturingPhoto,
                            countdownActive = uiState.countdownRemaining > 0,
                            isVideoSupported = uiState.capabilities.isVideoSupported,
                            onClick = {
                                performHaptic(true)
                                onShutterPressed()
                            },
                        )
                        ModeSwitcherRow(
                            selectedMode = uiState.mode,
                            enabled = !uiState.isRecordingVideo && uiState.countdownRemaining == 0,
                            onSelectMode = {
                                performHaptic(false)
                                onSelectMode(it)
                            },
                        )
                    }
                    GalleryThumbnailButton(
                        latestItem = uiState.mediaItems.firstOrNull(),
                        enabled = !uiState.isRecordingVideo,
                        onClick = {
                            performHaptic(false)
                            onOpenGallery()
                        },
                    )
                }
            }
        } else {
            // Portrait compact handheld layout
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ObsidianBlack),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    ViewfinderFrame(
                        previewView = previewView,
                        uiState = uiState,
                        cameraEngine = cameraEngine,
                        onZoomChange = onZoomChange,
                        onFocusTapped = onFocusTapped,
                        onFocusResult = onFocusResult,
                        onExposureChange = onExposureChange,
                        modifier = Modifier.fillMaxSize(),
                    )

                    CameraTopBar(
                        flashMode = uiState.flashMode,
                        hasFlash = uiState.capabilities.hasFlash,
                        timerOption = uiState.timerOption,
                        aspectRatio = uiState.settings.aspectRatio,
                        showFilterStrip = uiState.showFilterStrip,
                        showColorPanel = uiState.showColorPanel,
                        activeFilmLook = uiState.filmLook,
                        isColorModified = uiState.colorAdjustments.isModified,
                        isRecordingVideo = uiState.isRecordingVideo,
                        isVideoPaused = uiState.isVideoPaused,
                        recordingDurationMs = uiState.recordingDurationMs,
                        onFlashClick = {
                            performHaptic(false)
                            onFlashClick()
                        },
                        onTimerClick = {
                            performHaptic(false)
                            onTimerClick()
                        },
                        onAspectClick = {
                            performHaptic(false)
                            onAspectClick()
                        },
                        onFilterClick = {
                            performHaptic(false)
                            onToggleFilterStrip()
                        },
                        onColorAdjustClick = {
                            performHaptic(false)
                            onToggleColorPanel()
                        },
                        onSettingsClick = {
                            performHaptic(false)
                            onSetSettingsVisible(true)
                        },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.statusBars),
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                    ) {
                        StatusToastPill(message = uiState.statusMessage)
                        Spacer(modifier = Modifier.height(6.dp))
                        ZoomPillBar(
                            currentZoom = uiState.zoomRatio,
                            minZoom = uiState.capabilities.minZoomRatio,
                            maxZoom = uiState.capabilities.maxZoomRatio,
                            onZoomSelected = {
                                performHaptic(false)
                                onZoomChange(it)
                            },
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        FilmLookStrip(
                            visible = uiState.showFilterStrip,
                            selectedLook = uiState.filmLook,
                            onSelectLook = {
                                performHaptic(false)
                                onSelectFilmLook(it)
                            },
                        )
                        ColorAdjustPanel(
                            visible = uiState.showColorPanel,
                            adjustments = uiState.colorAdjustments,
                            selectedParam = uiState.selectedColorParam,
                            previewOriginal = uiState.previewOriginalColor,
                            onSelectParam = {
                                performHaptic(false)
                                onSelectColorParam(it)
                            },
                            onValueChange = onColorValueChange,
                            onToggleCompare = {
                                performHaptic(false)
                                onToggleCompareOriginal()
                            },
                            onResetAll = {
                                performHaptic(false)
                                onResetColorAdjustments()
                            },
                        )
                    }
                }

                CaptureBottomBar(
                    mode = uiState.mode,
                    isRecordingVideo = uiState.isRecordingVideo,
                    isVideoPaused = uiState.isVideoPaused,
                    isCapturingPhoto = uiState.isCapturingPhoto,
                    countdownActive = uiState.countdownRemaining > 0,
                    isVideoSupported = uiState.capabilities.isVideoSupported,
                    latestMedia = uiState.mediaItems.firstOrNull(),
                    flipCount = flipCount,
                    canFlip = uiState.capabilities.hasBackCamera && uiState.capabilities.hasFrontCamera,
                    onSelectMode = {
                        performHaptic(false)
                        onSelectMode(it)
                    },
                    onOpenGallery = {
                        performHaptic(false)
                        onOpenGallery()
                    },
                    onShutterClick = {
                        performHaptic(true)
                        onShutterPressed()
                    },
                    onFlipCamera = {
                        performHaptic(false)
                        flipCount++
                        onFlipCamera()
                    },
                    onTogglePauseVideo = {
                        performHaptic(false)
                        onTogglePauseVideo()
                    },
                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                )
            }
        }
    }

    if (uiState.showSettingsSheet) {
        CameraSettingsSheet(
            settings = uiState.settings,
            hasAudioPermission = hasAudioPermission,
            onDismiss = { onSetSettingsVisible(false) },
            onGridModeChange = onGridModeChange,
            onShowLevelChange = onShowLevelChange,
            onHapticsChange = onHapticsChange,
            onMirrorFrontChange = onMirrorFrontChange,
            onRecordAudioChange = onRecordAudioChange,
            onRequestAudioPermission = onRequestAudioPermission,
            onCapturePriorityChange = onCapturePriorityChange,
            onVideoResolutionChange = onVideoResolutionChange,
        )
    }
}

@Composable
private fun ViewfinderFrame(
    previewView: PreviewView,
    uiState: CameraUiState,
    cameraEngine: CameraEngine,
    onZoomChange: (Float) -> Unit,
    onFocusTapped: (Float, Float) -> Unit,
    onFocusResult: (Boolean) -> Unit,
    onExposureChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBlack),
    ) {
        val ratioModifier = when (uiState.settings.aspectRatio) {
            AspectRatioOption.RATIO_1_1 -> Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
            AspectRatioOption.RATIO_4_3 -> Modifier
                .fillMaxWidth()
                .aspectRatio(3f / 4f)
            AspectRatioOption.RATIO_16_9 -> Modifier.fillMaxSize()
        }

        val frameModifier = ratioModifier.clip(RoundedCornerShape(if (uiState.settings.aspectRatio == AspectRatioOption.RATIO_16_9) 0.dp else 18.dp))

        Box(
            contentAlignment = Alignment.Center,
            modifier = frameModifier,
        ) {
            if (uiState.cameraError != null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NoPhotography,
                        contentDescription = null,
                        tint = AlabasterMuted,
                        modifier = Modifier.size(48.dp),
                    )
                    Text(
                        text = uiState.cameraError,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Alabaster,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                AndroidView(
                    factory = {
                        val scaleDetector = ScaleGestureDetector(
                            context,
                            object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
                                override fun onScale(detector: ScaleGestureDetector): Boolean {
                                    val current = cameraEngine.getCurrentZoomRatio()
                                    onZoomChange(current * detector.scaleFactor)
                                    return true
                                }
                            },
                        )

                        previewView.setOnTouchListener { view, event ->
                            scaleDetector.onTouchEvent(event)
                            if (event.action == MotionEvent.ACTION_UP && !scaleDetector.isInProgress) {
                                view.performClick()
                                onFocusTapped(event.x, event.y)
                                cameraEngine.focusAt(previewView, event.x, event.y, onFocusResult)
                            }
                            true
                        }
                        previewView
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                // Graceful tint + brightness fallback on Android 7-11 where View RenderEffect isn't available
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && !uiState.previewOriginalColor) {
                    if (uiState.filmLook.tintOverlay != Color.Transparent) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(uiState.filmLook.tintOverlay),
                        )
                    }
                    val adj = uiState.colorAdjustments
                    if (kotlin.math.abs(adj.temperature) > 0.05f) {
                        val color = if (adj.temperature > 0f) Color(0xFFFFB84D) else Color(0xFF4BA3E3)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color.copy(alpha = kotlin.math.abs(adj.temperature) * 0.2f)),
                        )
                    }
                    if (kotlin.math.abs(adj.tint) > 0.05f) {
                        val color = if (adj.tint > 0f) Color(0xFFE879F9) else Color(0xFF34D399)
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color.copy(alpha = kotlin.math.abs(adj.tint) * 0.16f)),
                        )
                    }
                    if (kotlin.math.abs(adj.brightness) > 0.05f) {
                        val color = if (adj.brightness > 0f) Color.White else Color.Black
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(color.copy(alpha = kotlin.math.abs(adj.brightness) * 0.35f)),
                        )
                    }
                }

                CompositionGridOverlay(gridMode = uiState.settings.gridMode)

                HorizonLevelOverlay(
                    horizon = uiState.horizon,
                    visible = uiState.settings.showLevel && !uiState.isRecordingVideo,
                    modifier = Modifier.align(Alignment.Center),
                )

                FocusReticleOverlay(
                    focus = uiState.focusIndicator,
                    exposureSupported = uiState.capabilities.exposureMaxIndex > uiState.capabilities.exposureMinIndex,
                    exposureIndex = uiState.exposureIndex,
                    exposureMin = uiState.capabilities.exposureMinIndex,
                    exposureMax = uiState.capabilities.exposureMaxIndex,
                    exposureStep = uiState.capabilities.exposureStep,
                    onExposureChange = onExposureChange,
                )

                CountdownOverlay(
                    secondsRemaining = uiState.countdownRemaining,
                    modifier = Modifier.align(Alignment.Center),
                )

                ShutterFlashOverlay(trigger = uiState.shutterFlashTrigger)
            }
        }

        // Subtle active look/color badge when drawers are collapsed
        val hasCustomGrade = uiState.filmLook != FilmLook.ORIGINAL || uiState.colorAdjustments.isModified
        AnimatedVisibility(
            visible = !uiState.showFilterStrip && !uiState.showColorPanel && hasCustomGrade && !uiState.isRecordingVideo,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(top = 68.dp, end = 16.dp),
        ) {
            val badgeText = buildList {
                if (uiState.filmLook != FilmLook.ORIGINAL) add(uiState.filmLook.displayName.uppercase())
                if (uiState.colorAdjustments.isModified) add("TUNED")
            }.joinToString(" • ")

            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = TungstenAmber,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun StatusToastPill(message: String?) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
    ) {
        if (message != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.72f),
                shape = RoundedCornerShape(20.dp),
            ) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = Alabaster,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }
    }
}
