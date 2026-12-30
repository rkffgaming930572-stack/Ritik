package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CameraSettings
import com.example.model.CapturePriority
import com.example.model.GridMode
import com.example.model.VideoResolution
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AlabasterMuted
import com.example.ui.theme.DarkroomBorder
import com.example.ui.theme.DarkroomSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.TungstenAmber

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CameraSettingsSheet(
    settings: CameraSettings,
    hasAudioPermission: Boolean,
    onDismiss: () -> Unit,
    onGridModeChange: (GridMode) -> Unit,
    onShowLevelChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onMirrorFrontChange: (Boolean) -> Unit,
    onRecordAudioChange: (Boolean) -> Unit,
    onRequestAudioPermission: () -> Unit,
    onCapturePriorityChange: (CapturePriority) -> Unit,
    onVideoResolutionChange: (VideoResolution) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = DarkroomSurface,
        contentColor = Alabaster,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Alabaster,
            )

            // Composition grid selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_grid),
                    style = MaterialTheme.typography.titleMedium,
                    color = Alabaster,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    GridMode.entries.forEach { mode ->
                        val selected = settings.gridMode == mode
                        FilterChip(
                            selected = selected,
                            onClick = { onGridModeChange(mode) },
                            label = {
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TungstenAmber.copy(alpha = 0.2f),
                                selectedLabelColor = TungstenAmber,
                                labelColor = AlabasterMuted,
                            ),
                            modifier = Modifier.testTag("grid_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkroomBorder)

            // Photo capture priority
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_quality),
                    style = MaterialTheme.typography.titleMedium,
                    color = Alabaster,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CapturePriority.entries.forEach { priority ->
                        val selected = settings.capturePriority == priority
                        FilterChip(
                            selected = selected,
                            onClick = { onCapturePriorityChange(priority) },
                            label = {
                                Text(
                                    text = when (priority) {
                                        CapturePriority.MAX_QUALITY -> stringResource(R.string.settings_quality_max)
                                        CapturePriority.FAST_SHUTTER -> stringResource(R.string.settings_quality_fast)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TungstenAmber.copy(alpha = 0.2f),
                                selectedLabelColor = TungstenAmber,
                                labelColor = AlabasterMuted,
                            ),
                        )
                    }
                }
            }

            // Video resolution
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_video_quality),
                    style = MaterialTheme.typography.titleMedium,
                    color = Alabaster,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VideoResolution.entries.forEach { res ->
                        val selected = settings.videoResolution == res
                        FilterChip(
                            selected = selected,
                            onClick = { onVideoResolutionChange(res) },
                            label = {
                                Text(
                                    text = res.label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TungstenAmber.copy(alpha = 0.2f),
                                selectedLabelColor = TungstenAmber,
                                labelColor = AlabasterMuted,
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(color = DarkroomBorder)

            SettingsToggleRow(
                title = stringResource(R.string.settings_level),
                subtitle = stringResource(R.string.settings_level_desc),
                checked = settings.showLevel,
                onCheckedChange = onShowLevelChange,
                testTag = "toggle_horizon_level",
            )
            SettingsToggleRow(
                title = stringResource(R.string.settings_haptics),
                subtitle = stringResource(R.string.settings_haptics_desc),
                checked = settings.hapticsEnabled,
                onCheckedChange = onHapticsChange,
                testTag = "toggle_haptics",
            )
            SettingsToggleRow(
                title = stringResource(R.string.settings_mirror),
                subtitle = stringResource(R.string.settings_mirror_desc),
                checked = settings.mirrorFrontCamera,
                onCheckedChange = onMirrorFrontChange,
                testTag = "toggle_mirror_front",
            )
            SettingsToggleRow(
                title = stringResource(R.string.settings_audio),
                subtitle = if (hasAudioPermission) {
                    stringResource(R.string.settings_audio_desc)
                } else {
                    stringResource(R.string.permission_audio_rationale)
                },
                checked = settings.recordAudio && hasAudioPermission,
                onCheckedChange = { wantEnabled ->
                    if (wantEnabled && !hasAudioPermission) {
                        onRequestAudioPermission()
                    } else {
                        onRecordAudioChange(wantEnabled)
                    }
                },
                testTag = "toggle_record_audio",
            )

            Spacer(modifier = Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Alabaster,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AlabasterMuted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = TungstenAmber,
            ),
            modifier = Modifier.testTag(testTag),
        )
    }
}
