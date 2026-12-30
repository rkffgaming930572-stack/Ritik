package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Compare
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.ColorAdjustParameter
import com.example.model.ColorAdjustments
import com.example.ui.theme.Alabaster
import com.example.ui.theme.AlabasterMuted
import com.example.ui.theme.DarkroomBorder
import com.example.ui.theme.TungstenAmber

@Composable
fun ColorAdjustPanel(
    visible: Boolean,
    adjustments: ColorAdjustments,
    selectedParam: ColorAdjustParameter,
    previewOriginal: Boolean,
    onSelectParam: (ColorAdjustParameter) -> Unit,
    onValueChange: (ColorAdjustParameter, Float) -> Unit,
    onToggleCompare: () -> Unit,
    onResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)) + expandVertically(spring(stiffness = Spring.StiffnessMedium)),
        exit = fadeOut(tween(140)) + shrinkVertically(),
        modifier = modifier,
    ) {
        Surface(
            color = Color.Black.copy(alpha = 0.72f),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .border(1.dp, DarkroomBorder.copy(alpha = 0.8f), RoundedCornerShape(20.dp)),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Parameter selector chips + compare / reset actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LazyRow(
                        contentPadding = PaddingValues(start = 12.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        items(ColorAdjustParameter.entries) { param ->
                            val isSelected = param == selectedParam
                            val isModified = adjustments.isParameterModified(param)
                            val bgColor by animateColorAsState(
                                targetValue = if (isSelected) {
                                    TungstenAmber.copy(alpha = 0.22f)
                                } else {
                                    Color.White.copy(alpha = 0.06f)
                                },
                                label = "colorChipBg",
                            )
                            val textColor by animateColorAsState(
                                targetValue = when {
                                    isSelected -> TungstenAmber
                                    isModified -> Alabaster
                                    else -> AlabasterMuted
                                },
                                label = "colorChipText",
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(bgColor)
                                    .clickable { onSelectParam(param) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                                    .testTag("color_param_${param.name.lowercase()}"),
                            ) {
                                Text(
                                    text = param.label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = textColor,
                                )
                                if (isModified) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(TungstenAmber),
                                    )
                                }
                            }
                        }
                    }

                    IconButton(
                        onClick = onToggleCompare,
                        modifier = Modifier.testTag("color_compare_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Compare,
                            contentDescription = stringResource(R.string.action_compare_original),
                            tint = if (previewOriginal) TungstenAmber else AlabasterMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    IconButton(
                        onClick = onResetAll,
                        enabled = adjustments.isModified,
                        modifier = Modifier.testTag("color_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.action_reset_color),
                            tint = if (adjustments.isModified) TungstenAmber else AlabasterMuted.copy(alpha = 0.35f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                // Active parameter slider with spectrum track & live numeric readout
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Text(
                        text = if (previewOriginal) "RAW" else adjustments.formattedValue(selectedParam),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (previewOriginal || adjustments.isParameterModified(selectedParam)) {
                            TungstenAmber
                        } else {
                            AlabasterMuted
                        },
                        modifier = Modifier.size(width = 40.dp, height = 18.dp),
                    )

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.weight(1f),
                    ) {
                        val gradientBrush = trackBrushFor(selectedParam)
                        if (gradientBrush != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(gradientBrush),
                            )
                        }
                        Slider(
                            value = adjustments.valueFor(selectedParam),
                            onValueChange = { value -> onValueChange(selectedParam, value) },
                            valueRange = adjustments.rangeFor(selectedParam),
                            colors = SliderDefaults.colors(
                                thumbColor = TungstenAmber,
                                activeTrackColor = if (gradientBrush != null) {
                                    Color.Transparent
                                } else {
                                    TungstenAmber
                                },
                                inactiveTrackColor = if (gradientBrush != null) {
                                    Color.Transparent
                                } else {
                                    Color.White.copy(alpha = 0.25f)
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("color_slider_${selectedParam.name.lowercase()}"),
                        )
                    }
                }
            }
        }
    }
}

private fun trackBrushFor(param: ColorAdjustParameter): Brush? = when (param) {
    ColorAdjustParameter.TEMPERATURE -> Brush.horizontalGradient(
        colors = listOf(Color(0xFF4BA3E3), Color(0xFFE5E7EB), Color(0xFFFFB84D)),
    )
    ColorAdjustParameter.TINT -> Brush.horizontalGradient(
        colors = listOf(Color(0xFF34D399), Color(0xFFE5E7EB), Color(0xFFE879F9)),
    )
    ColorAdjustParameter.SATURATION -> Brush.horizontalGradient(
        colors = listOf(Color(0xFF7B808A), Color(0xFFFFB84D), Color(0xFFFF5E5B)),
    )
    ColorAdjustParameter.BRIGHTNESS, ColorAdjustParameter.CONTRAST -> null
}
