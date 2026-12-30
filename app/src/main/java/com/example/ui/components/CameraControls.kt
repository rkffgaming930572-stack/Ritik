package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material.icons.outlined.FlashAuto
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.Highlight
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.CameraMode
import com.example.model.CapturedMediaItem
import com.example.model.FilmLook
import com.example.model.FlashModeOption
import com.example.model.TimerOption
import com.example.ui.theme.Alabaster
import com.example.ui.theme.CinemaRed
import com.example.ui.theme.DarkroomBorder
import com.example.ui.theme.DarkroomElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TungstenAmber
import java.util.Locale

@Composable
fun CameraTopBar(
    flashMode: FlashModeOption,
    hasFlash: Boolean,
    timerOption: TimerOption,
    aspectRatio: AspectRatioOption,
    showFilterStrip: Boolean,
    showColorPanel: Boolean,
    activeFilmLook: FilmLook,
    isColorModified: Boolean,
    isRecordingVideo: Boolean,
    isVideoPaused: Boolean,
    recordingDurationMs: Long,
    onFlashClick: () -> Unit,
    onTimerClick: () -> Unit,
    onAspectClick: () -> Unit,
    onFilterClick: () -> Unit,
    onColorAdjustClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = isRecordingVideo,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(180)) },
        modifier = modifier.fillMaxWidth(),
        label = "topBarMode",
    ) { recording ->
        if (recording) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .background(
                                    if (isVideoPaused) TungstenAmber else CinemaRed,
                                    CircleShape,
                                )
                        )
                        Text(
                            text = formatDuration(recordingDurationMs),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Alabaster,
                        )
                        if (isVideoPaused) {
                            Text(
                                text = "PAUSED",
                                style = MaterialTheme.typography.labelSmall,
                                color = TungstenAmber,
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                color = Color.Black.copy(alpha = 0.42f),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val flashIcon = when (flashMode) {
                        FlashModeOption.OFF -> Icons.Outlined.FlashOff
                        FlashModeOption.AUTO -> Icons.Outlined.FlashAuto
                        FlashModeOption.ON -> Icons.Outlined.FlashOn
                        FlashModeOption.TORCH -> Icons.Outlined.Highlight
                    }
                    val flashTint = if (flashMode != FlashModeOption.OFF && hasFlash) {
                        TungstenAmber
                    } else if (!hasFlash) {
                        Alabaster.copy(alpha = 0.35f)
                    } else {
                        Alabaster
                    }

                    IconButton(
                        onClick = onFlashClick,
                        enabled = hasFlash,
                        modifier = Modifier.testTag("flash_button"),
                    ) {
                        Icon(
                            imageVector = flashIcon,
                            contentDescription = stringResource(R.string.action_flash),
                            tint = flashTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = onTimerClick,
                        modifier = Modifier.testTag("timer_button"),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = stringResource(R.string.action_timer),
                                tint = if (timerOption != TimerOption.OFF) TungstenAmber else Alabaster,
                                modifier = Modifier.size(22.dp),
                            )
                            if (timerOption != TimerOption.OFF) {
                                Text(
                                    text = timerOption.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TungstenAmber,
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(top = 14.dp),
                                )
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onAspectClick)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("aspect_ratio_button"),
                    ) {
                        Text(
                            text = aspectRatio.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = Alabaster,
                        )
                    }

                    IconButton(
                        onClick = onFilterClick,
                        modifier = Modifier.testTag("filter_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (showFilterStrip || activeFilmLook != FilmLook.ORIGINAL) {
                                Icons.Rounded.AutoAwesome
                            } else {
                                Icons.Outlined.AutoAwesome
                            },
                            contentDescription = stringResource(R.string.action_filters),
                            tint = if (showFilterStrip || activeFilmLook != FilmLook.ORIGINAL) {
                                TungstenAmber
                            } else {
                                Alabaster
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = onColorAdjustClick,
                        modifier = Modifier.testTag("color_adjust_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (showColorPanel || isColorModified) {
                                Icons.Rounded.Tune
                            } else {
                                Icons.Outlined.Tune
                            },
                            contentDescription = stringResource(R.string.action_color_adjust),
                            tint = if (showColorPanel || isColorModified) {
                                TungstenAmber
                            } else {
                                Alabaster
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = onSettingsClick,
                        modifier = Modifier.testTag("settings_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(R.string.action_settings),
                            tint = Alabaster,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ZoomPillBar(
    currentZoom: Float,
    minZoom: Float,
    maxZoom: Float,
    onZoomSelected: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val presets = buildList {
        if (minZoom < 0.85f) add(0.5f.coerceAtLeast(minZoom))
        add(1f)
        if (maxZoom >= 2f) add(2f)
        if (maxZoom >= 4.5f) add(5f)
    }.distinct()

    if (presets.size <= 1 && maxZoom <= 1.05f) return

    Surface(
        color = Color.Black.copy(alpha = 0.5f),
        shape = RoundedCornerShape(24.dp),
        modifier = modifier,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            presets.forEach { preset ->
                val isSelected = kotlin.math.abs(currentZoom - preset) < 0.18f ||
                    (preset == presets.last() && currentZoom > preset - 0.18f && presets.last() == maxZoom)
                val label = if (isSelected) {
                    String.format(Locale.US, "%.1fx", currentZoom).replace(".0x", "x")
                } else {
                    String.format(Locale.US, "%.1f", preset).replace(".0", "")
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(width = 40.dp, height = 34.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) TungstenAmber.copy(alpha = 0.22f) else Color.Transparent)
                        .clickable { onZoomSelected(preset) }
                        .testTag("zoom_${preset}x"),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (isSelected) TungstenAmber else Alabaster.copy(alpha = 0.85f),
                    )
                }
            }
        }
    }
}

@Composable
fun FilmLookStrip(
    visible: Boolean,
    selectedLook: FilmLook,
    onSelectLook: (FilmLook) -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + expandVertically(spring(stiffness = Spring.StiffnessMedium)),
        exit = fadeOut(tween(150)) + shrinkVertically(),
        modifier = modifier,
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.58f)),
        ) {
            items(FilmLook.entries) { look ->
                val active = look == selectedLook
                val borderColor by animateColorAsState(
                    if (active) TungstenAmber else DarkroomBorder,
                    label = "filterBorder",
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectLook(look) }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("filter_${look.name.lowercase()}"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(look.swatchColor)
                            .border(
                                width = if (active) 2.5.dp else 1.dp,
                                color = borderColor,
                                shape = CircleShape,
                            )
                    )
                    Text(
                        text = look.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) TungstenAmber else Alabaster.copy(alpha = 0.8f),
                    )
                }
            }
        }
    }
}

@Composable
fun ModeSwitcherRow(
    selectedMode: CameraMode,
    enabled: Boolean,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier,
    ) {
        CameraMode.entries.forEach { mode ->
            val selected = mode == selectedMode
            val bgColor by animateColorAsState(
                if (selected) DarkroomElevated else Color.Transparent,
                label = "modeBg",
            )
            val textColor by animateColorAsState(
                if (selected) TungstenAmber else Alabaster.copy(alpha = 0.65f),
                label = "modeText",
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(20.dp))
                    .background(bgColor)
                    .clickable(enabled = enabled) { onSelectMode(mode) }
                    .padding(horizontal = 18.dp, vertical = 8.dp)
                    .testTag("mode_${mode.name.lowercase()}"),
            ) {
                Text(
                    text = stringResource(mode.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = textColor,
                )
            }
        }
    }
}

@Composable
fun ShutterButton(
    mode: CameraMode,
    isRecordingVideo: Boolean,
    isCapturingPhoto: Boolean,
    countdownActive: Boolean,
    isVideoSupported: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val videoUnavailable = mode == CameraMode.VIDEO && !isRecordingVideo && !isVideoSupported
    val innerSize by animateDpAsState(
        targetValue = when {
            countdownActive -> 32.dp
            isRecordingVideo -> 28.dp
            isCapturingPhoto -> 48.dp
            else -> 58.dp
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "shutterInnerSize",
    )
    val innerCorner by animateDpAsState(
        targetValue = if (isRecordingVideo) 8.dp else 32.dp,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "shutterInnerCorner",
    )
    val innerColor by animateColorAsState(
        targetValue = when {
            countdownActive -> TungstenAmber
            videoUnavailable -> CinemaRed.copy(alpha = 0.35f)
            mode == CameraMode.VIDEO || isRecordingVideo -> CinemaRed
            else -> Alabaster
        },
        label = "shutterInnerColor",
    )
    val outerBorderColor by animateColorAsState(
        targetValue = when {
            isRecordingVideo -> CinemaRed
            countdownActive -> TungstenAmber
            videoUnavailable -> Alabaster.copy(alpha = 0.35f)
            else -> Alabaster.copy(alpha = 0.9f)
        },
        label = "shutterOuterColor",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(76.dp)
            .clip(CircleShape)
            .border(width = 3.5.dp, color = outerBorderColor, shape = CircleShape)
            .clickable(onClick = onClick)
            .testTag("shutter_button"),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(innerSize)
                .clip(RoundedCornerShape(innerCorner))
                .background(innerColor),
        ) {
            if (countdownActive) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_cancel_timer),
                    tint = ObsidianBlack,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
fun GalleryThumbnailButton(
    latestItem: CapturedMediaItem?,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(54.dp)
            .clip(CircleShape)
            .background(DarkroomElevated)
            .border(1.5.dp, Alabaster.copy(alpha = 0.45f), CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("gallery_button"),
    ) {
        if (latestItem != null && !latestItem.isVideo) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(latestItem.uri)
                    .crossfade(true)
                    .build(),
                contentDescription = stringResource(R.string.cd_thumbnail_preview),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (latestItem != null && latestItem.isVideo) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = stringResource(R.string.action_open_gallery),
                tint = TungstenAmber,
                modifier = Modifier.size(24.dp),
            )
        } else {
            Icon(
                imageVector = Icons.Outlined.Collections,
                contentDescription = stringResource(R.string.action_open_gallery),
                tint = Alabaster.copy(alpha = if (enabled) 0.9f else 0.35f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun FlipOrPauseButton(
    isRecordingVideo: Boolean,
    isVideoPaused: Boolean,
    flipCount: Int,
    canFlip: Boolean,
    onFlip: () -> Unit,
    onTogglePause: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(
        targetValue = flipCount * 180f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "flipRotation",
    )

    if (isRecordingVideo) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(DarkroomElevated)
                .border(1.5.dp, TungstenAmber.copy(alpha = 0.7f), CircleShape)
                .clickable(onClick = onTogglePause)
                .testTag("pause_resume_video_button"),
        ) {
            Icon(
                imageVector = if (isVideoPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                contentDescription = stringResource(
                    if (isVideoPaused) R.string.action_resume_video else R.string.action_pause_video
                ),
                tint = Alabaster,
                modifier = Modifier.size(26.dp),
            )
        }
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(DarkroomElevated)
                .border(1.5.dp, Alabaster.copy(alpha = 0.25f), CircleShape)
                .clickable(enabled = canFlip, onClick = onFlip)
                .testTag("flip_camera_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Cameraswitch,
                contentDescription = stringResource(R.string.action_flip_camera),
                tint = Alabaster.copy(alpha = if (canFlip) 0.95f else 0.35f),
                modifier = Modifier
                    .size(24.dp)
                    .rotate(rotation),
            )
        }
    }
}

@Composable
fun CaptureBottomBar(
    mode: CameraMode,
    isRecordingVideo: Boolean,
    isVideoPaused: Boolean,
    isCapturingPhoto: Boolean,
    countdownActive: Boolean,
    isVideoSupported: Boolean,
    latestMedia: CapturedMediaItem?,
    flipCount: Int,
    canFlip: Boolean,
    onSelectMode: (CameraMode) -> Unit,
    onOpenGallery: () -> Unit,
    onShutterClick: () -> Unit,
    onFlipCamera: () -> Unit,
    onTogglePauseVideo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxWidth()
            .background(ObsidianBlack.copy(alpha = 0.92f))
            .padding(top = 8.dp, bottom = 14.dp),
    ) {
        ModeSwitcherRow(
            selectedMode = mode,
            enabled = !isRecordingVideo && !countdownActive,
            onSelectMode = onSelectMode,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 36.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GalleryThumbnailButton(
                latestItem = latestMedia,
                enabled = !isRecordingVideo,
                onClick = onOpenGallery,
            )
            ShutterButton(
                mode = mode,
                isRecordingVideo = isRecordingVideo,
                isCapturingPhoto = isCapturingPhoto,
                countdownActive = countdownActive,
                isVideoSupported = isVideoSupported,
                onClick = onShutterClick,
            )
            FlipOrPauseButton(
                isRecordingVideo = isRecordingVideo,
                isVideoPaused = isVideoPaused,
                flipCount = flipCount,
                canFlip = canFlip,
                onFlip = onFlipCamera,
                onTogglePause = onTogglePauseVideo,
            )
        }
    }
}

fun formatDuration(durationMs: Long): String {
    val totalSeconds = (durationMs / 1000L).coerceAtLeast(0L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d", minutes, seconds)
}
