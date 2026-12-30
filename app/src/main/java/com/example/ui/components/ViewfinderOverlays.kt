package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.FocusIndicatorState
import com.example.model.GridMode
import com.example.model.HorizonState
import com.example.ui.theme.Alabaster
import com.example.ui.theme.OpticalMint
import com.example.ui.theme.TungstenAmber
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompositionGridOverlay(
    gridMode: GridMode,
    modifier: Modifier = Modifier,
) {
    if (gridMode == GridMode.OFF) return

    val lineColor = Color.White.copy(alpha = 0.28f)
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val stroke = 1.dp.toPx()

        when (gridMode) {
            GridMode.OFF -> Unit
            GridMode.RULE_OF_THIRDS -> {
                for (i in 1..2) {
                    val x = w * (i / 3f)
                    val y = h * (i / 3f)
                    drawLine(lineColor, Offset(x, 0f), Offset(x, h), strokeWidth = stroke)
                    drawLine(lineColor, Offset(0f, y), Offset(w, y), strokeWidth = stroke)
                }
            }
            GridMode.GOLDEN_RATIO -> {
                val phi1 = 0.382f
                val phi2 = 0.618f
                drawLine(lineColor, Offset(w * phi1, 0f), Offset(w * phi1, h), strokeWidth = stroke)
                drawLine(lineColor, Offset(w * phi2, 0f), Offset(w * phi2, h), strokeWidth = stroke)
                drawLine(lineColor, Offset(0f, h * phi1), Offset(w, h * phi1), strokeWidth = stroke)
                drawLine(lineColor, Offset(0f, h * phi2), Offset(w, h * phi2), strokeWidth = stroke)
            }
            GridMode.CROSSHAIR -> {
                val cx = w / 2f
                val cy = h / 2f
                val arm = 24.dp.toPx()
                drawLine(lineColor, Offset(cx - arm, cy), Offset(cx + arm, cy), strokeWidth = 1.5.dp.toPx())
                drawLine(lineColor, Offset(cx, cy - arm), Offset(cx, cy + arm), strokeWidth = 1.5.dp.toPx())
                drawCircle(
                    color = lineColor,
                    radius = 12.dp.toPx(),
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
}

@Composable
fun HorizonLevelOverlay(
    horizon: HorizonState,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible && abs(horizon.pitchDegrees) < 70f,
        enter = fadeIn(tween(200)),
        exit = fadeOut(tween(200)),
        modifier = modifier,
    ) {
        val color = if (horizon.isLevel) OpticalMint else Alabaster.copy(alpha = 0.72f)
        val angleRad = Math.toRadians((-horizon.rollDegrees).toDouble())

        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(width = 160.dp, height = 40.dp)) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val stroke = if (horizon.isLevel) 2.dp.toPx() else 1.25.dp.toPx()

                // Fixed horizontal reference ticks
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(cx - 64.dp.toPx(), cy),
                    end = Offset(cx - 48.dp.toPx(), cy),
                    strokeWidth = 1.25.dp.toPx(),
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(cx + 48.dp.toPx(), cy),
                    end = Offset(cx + 64.dp.toPx(), cy),
                    strokeWidth = 1.25.dp.toPx(),
                )

                // Rotating live horizon bar
                val halfLen = 38.dp.toPx()
                val dx = (cos(angleRad) * halfLen).toFloat()
                val dy = (sin(angleRad) * halfLen).toFloat()
                drawLine(
                    color = color,
                    start = Offset(cx - dx, cy - dy),
                    end = Offset(cx + dx, cy + dy),
                    strokeWidth = stroke,
                )
                drawCircle(color = color, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
            }

            if (abs(horizon.rollDegrees) > 0.6f || horizon.isLevel) {
                Surface(
                    color = Color.Black.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.offset(y = 22.dp),
                ) {
                    Text(
                        text = String.format(Locale.US, "%.1f°", abs(horizon.rollDegrees)),
                        style = MaterialTheme.typography.labelSmall,
                        color = color,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun FocusReticleOverlay(
    focus: FocusIndicatorState,
    exposureSupported: Boolean,
    exposureIndex: Int,
    exposureMin: Int,
    exposureMax: Int,
    exposureStep: Float,
    onExposureChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val reticleSizePx = with(density) { 68.dp.toPx() }
    val scale by animateFloatAsState(
        targetValue = if (focus.isLocked) 0.92f else 1.0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "focusScale",
    )
    val focusDesc = stringResource(R.string.cd_focus_reticle)

    AnimatedVisibility(
        visible = focus.isVisible,
        enter = fadeIn(tween(120)) + scaleIn(initialScale = 1.35f, animationSpec = spring(stiffness = Spring.StiffnessMedium)),
        exit = fadeOut(tween(220)),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val ringColor = if (focus.isLocked) OpticalMint else TungstenAmber
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (focus.x - reticleSizePx / 2f).roundToInt(),
                            y = (focus.y - reticleSizePx / 2f).roundToInt(),
                        )
                    }
                    .size(68.dp)
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                    }
                    .semantics { contentDescription = focusDesc },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val corner = 14.dp.toPx()
                    val stroke = 1.8.dp.toPx()
                    val w = size.width
                    val h = size.height

                    // Four optical viewfinder corner brackets
                    drawLine(ringColor, Offset(0f, 0f), Offset(corner, 0f), strokeWidth = stroke)
                    drawLine(ringColor, Offset(0f, 0f), Offset(0f, corner), strokeWidth = stroke)

                    drawLine(ringColor, Offset(w - corner, 0f), Offset(w, 0f), strokeWidth = stroke)
                    drawLine(ringColor, Offset(w, 0f), Offset(w, corner), strokeWidth = stroke)

                    drawLine(ringColor, Offset(0f, h - corner), Offset(0f, h), strokeWidth = stroke)
                    drawLine(ringColor, Offset(0f, h), Offset(corner, h), strokeWidth = stroke)

                    drawLine(ringColor, Offset(w - corner, h), Offset(w, h), strokeWidth = stroke)
                    drawLine(ringColor, Offset(w, h - corner), Offset(w, h), strokeWidth = stroke)

                    drawCircle(
                        color = ringColor,
                        radius = 2.dp.toPx(),
                        center = Offset(w / 2f, h / 2f),
                    )
                }
            }

            if (exposureSupported && exposureMax > exposureMin) {
                val evValue = exposureIndex * exposureStep
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (focus.x + reticleSizePx * 0.65f).roundToInt(),
                                y = (focus.y - with(density) { 80.dp.toPx() }).roundToInt(),
                            )
                        }
                        .background(Color.Black.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = TungstenAmber,
                        modifier = Modifier.size(16.dp),
                    )
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(width = 32.dp, height = 104.dp),
                    ) {
                        Slider(
                            value = exposureIndex.toFloat(),
                            onValueChange = { onExposureChange(it.roundToInt()) },
                            valueRange = exposureMin.toFloat()..exposureMax.toFloat(),
                            colors = SliderDefaults.colors(
                                thumbColor = TungstenAmber,
                                activeTrackColor = TungstenAmber,
                                inactiveTrackColor = Color.White.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier
                                .size(width = 96.dp, height = 32.dp)
                                .graphicsLayer {
                                    rotationZ = -90f
                                    transformOrigin = TransformOrigin.Center
                                },
                        )
                    }
                    Text(
                        text = String.format(Locale.US, "%+.1f", evValue),
                        style = MaterialTheme.typography.labelSmall,
                        color = TungstenAmber,
                    )
                }
            }
        }
    }
}

@Composable
fun CountdownOverlay(
    secondsRemaining: Int,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = secondsRemaining > 0,
        enter = fadeIn(tween(150)) + scaleIn(initialScale = 1.4f),
        exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.8f),
        modifier = modifier,
    ) {
        Text(
            text = secondsRemaining.toString(),
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 96.sp,
                fontWeight = FontWeight.Bold,
            ),
            color = TungstenAmber,
        )
    }
}

@Composable
fun ShutterFlashOverlay(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    val flashAlpha = remember { Animatable(0f) }

    LaunchedEffect(trigger) {
        if (trigger > 0) {
            flashAlpha.snapTo(0.85f)
            flashAlpha.animateTo(0f, animationSpec = tween(durationMillis = 220))
        }
    }

    if (flashAlpha.value > 0.01f) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.White.copy(alpha = flashAlpha.value)),
        )
    }
}
