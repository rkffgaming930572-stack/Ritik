package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppScreen
import com.example.ui.CameraViewModel
import com.example.ui.screens.CameraScreen
import com.example.ui.screens.GalleryScreen
import com.example.ui.screens.MediaViewerScreen
import com.example.ui.screens.PermissionScreen
import com.example.ui.theme.ApertureTheme

class MainActivity : ComponentActivity() {

    private val viewModel: CameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            ApertureTheme {
                val context = LocalContext.current
                val lifecycleOwner = LocalLifecycleOwner.current
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                var hasCameraPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA,
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }
                var hasAudioPermission by remember {
                    mutableStateOf(
                        ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO,
                        ) == PackageManager.PERMISSION_GRANTED
                    )
                }
                var askedCameraOnce by remember { mutableStateOf(false) }

                // Re-check permissions when returning from Settings
                DisposableEffect(lifecycleOwner) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            hasCameraPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA,
                            ) == PackageManager.PERMISSION_GRANTED
                            hasAudioPermission = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO,
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCameraPermission) {
                                viewModel.refreshMedia()
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                val cameraPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    askedCameraOnce = true
                    hasCameraPermission = granted
                }

                val audioPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                ) { granted ->
                    hasAudioPermission = granted
                    viewModel.setRecordAudio(granted)
                }

                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    if (uri != null) {
                        viewModel.openPickedMedia(uri)
                    }
                }

                val permanentlyDenied = askedCameraOnce &&
                    !hasCameraPermission &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(
                        this@MainActivity,
                        Manifest.permission.CAMERA,
                    )

                AnimatedContent(
                    targetState = uiState.screen,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(160)) },
                    label = "screenTransition",
                ) { screen ->
                    when (screen) {
                        AppScreen.CAMERA -> {
                            if (!hasCameraPermission) {
                                PermissionScreen(
                                    permanentlyDenied = permanentlyDenied,
                                    onRequestPermission = {
                                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                    },
                                    onOpenSettings = {
                                        val intent = Intent(
                                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                            Uri.fromParts("package", packageName, null),
                                        )
                                        startActivity(intent)
                                    },
                                    onOpenGallery = { viewModel.openGallery() },
                                )
                            } else {
                                CameraScreen(
                                    uiState = uiState,
                                    cameraEngine = viewModel.cameraEngine,
                                    hasAudioPermission = hasAudioPermission,
                                    onCameraBound = viewModel::onCameraBound,
                                    onCameraError = viewModel::onCameraError,
                                    onSelectMode = { mode ->
                                        viewModel.setMode(mode)
                                        if (mode == com.example.model.CameraMode.VIDEO &&
                                            uiState.settings.recordAudio &&
                                            !hasAudioPermission
                                        ) {
                                            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    },
                                    onFlipCamera = viewModel::flipCamera,
                                    onFlashClick = viewModel::cycleFlashMode,
                                    onTimerClick = viewModel::cycleTimerOption,
                                    onAspectClick = viewModel::cycleAspectRatio,
                                    onToggleFilterStrip = viewModel::toggleFilterStrip,
                                    onToggleColorPanel = viewModel::toggleColorPanel,
                                    onSelectColorParam = viewModel::selectColorParameter,
                                    onColorValueChange = viewModel::updateColorAdjustment,
                                    onToggleCompareOriginal = viewModel::toggleCompareOriginalColor,
                                    onResetColorAdjustments = viewModel::resetColorAdjustments,
                                    onSelectFilmLook = viewModel::selectFilmLook,
                                    onSetSettingsVisible = viewModel::setSettingsSheetVisible,
                                    onZoomChange = viewModel::setZoomRatio,
                                    onExposureChange = viewModel::setExposureIndex,
                                    onFocusTapped = viewModel::onFocusTapped,
                                    onFocusResult = viewModel::onFocusResult,
                                    onShutterPressed = viewModel::onShutterPressed,
                                    onTogglePauseVideo = viewModel::toggleVideoPause,
                                    onOpenGallery = viewModel::openGallery,
                                    onGridModeChange = viewModel::setGridMode,
                                    onShowLevelChange = viewModel::setShowLevel,
                                    onHapticsChange = viewModel::setHapticsEnabled,
                                    onMirrorFrontChange = viewModel::setMirrorFrontCamera,
                                    onRecordAudioChange = viewModel::setRecordAudio,
                                    onRequestAudioPermission = {
                                        audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    },
                                    onCapturePriorityChange = viewModel::setCapturePriority,
                                    onVideoResolutionChange = viewModel::setVideoResolution,
                                )
                            }
                        }

                        AppScreen.GALLERY -> {
                            GalleryScreen(
                                items = uiState.mediaItems,
                                isLoading = uiState.isLoadingMedia,
                                onBack = viewModel::openCamera,
                                onOpenItem = viewModel::openMediaViewer,
                                onBrowseDevicePhotos = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                    )
                                },
                            )
                        }

                        AppScreen.VIEWER -> {
                            val selected = uiState.selectedMedia
                            if (selected != null) {
                                MediaViewerScreen(
                                    item = selected,
                                    exif = uiState.selectedMediaExif,
                                    onBack = viewModel::navigateBackFromViewer,
                                    onDelete = viewModel::deleteSelectedMedia,
                                )
                            } else {
                                GalleryScreen(
                                    items = uiState.mediaItems,
                                    isLoading = uiState.isLoadingMedia,
                                    onBack = viewModel::openCamera,
                                    onOpenItem = viewModel::openMediaViewer,
                                    onBrowseDevicePhotos = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
