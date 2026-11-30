package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.PortraitBlurStyle
import com.example.model.PortraitLighting
import com.example.ui.theme.CameraBlack
import com.example.ui.theme.CameraGlassBorder
import com.example.ui.theme.CameraRed
import com.example.ui.theme.CameraTextPrimary
import com.example.ui.theme.LocalAccentColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt

private const val DEGREES_PER_OCTAVE = 22f
private val ZOOM_WHEEL_SAGITTA = 48.dp

data class ZoomWheelTick(
    val ratio: Float,
    val isMajor: Boolean,
)

internal fun generateZoomWheelTicks(minZoom: Float, maxZoom: Float): List<ZoomWheelTick> {
    val safeMin = minZoom.coerceAtLeast(0.5f)
    val safeMax = maxZoom.coerceAtLeast(safeMin + 0.5f)
    val minTenths = (safeMin * 10f).roundToInt()
    val maxTenths = (safeMax * 10f).roundToInt()

    return buildList {
        for (t in minTenths..maxTenths) {
            val include =
                when {
                    t <= 50 -> true
                    t <= 100 -> t % 2 == 0 || t == maxTenths
                    else -> t % 5 == 0 || t == maxTenths
                }
            if (!include) continue
            val isMajor =
                t == 5 ||
                    t == 10 ||
                    t == 20 ||
                    t == 30 ||
                    t == 40 ||
                    t == 50 ||
                    t == 100 ||
                    t == 150 ||
                    t == 200 ||
                    t == maxTenths
            add(ZoomWheelTick(ratio = t / 10f, isMajor = isMajor))
        }
    }
}

private class LiquidGlassDomeShape(private val sagitta: Dp) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val w = size.width
        val h = size.height
        val s = with(density) { sagitta.toPx() }.coerceIn(8f, h * 0.45f)
        val halfW = w / 2f
        val radius = (halfW * halfW + s * s) / (2f * s)
        val cy = radius
        val startAngle = Math.toDegrees(atan2((s - cy).toDouble(), (0f - halfW).toDouble())).toFloat()
        val endAngle = Math.toDegrees(atan2((s - cy).toDouble(), (w - halfW).toDouble())).toFloat()
        val sweep = endAngle - startAngle

        val path =
            Path().apply {
                moveTo(0f, s)
                arcTo(
                    rect = Rect(halfW - radius, 0f, halfW + radius, 2f * radius),
                    startAngleDegrees = startAngle,
                    sweepAngleDegrees = sweep,
                    forceMoveTo = false,
                )
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
        return Outline.Generic(path)
    }
}

@Composable
fun LiquidGlassZoomDeck(
    uiState: CameraUiState,
    onZoomDragDelta: (Float, Float) -> Float,
    onZoomPresetSelected: (Float) -> Unit,
    onZoomDragStart: () -> Unit,
    onZoomDragEnd: () -> Unit,
    onToggleDial: (Boolean) -> Unit,
    onSelectMode: (CameraMode) -> Unit,
    onSelectPortraitLighting: (PortraitLighting) -> Unit,
    onSelectPortraitBlurStyle: (PortraitBlurStyle) -> Unit,
    onPortraitApertureChange: (Float) -> Unit,
    onTogglePortraitDepth: () -> Unit,
    onShutterClick: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    onTogglePauseRecording: () -> Unit,
    onCaptureVideoSnapshot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val minZ = uiState.capabilities.minZoomRatio.coerceAtLeast(0.5f)
    val maxZ = uiState.capabilities.maxZoomRatio.coerceAtLeast(minZ + 0.5f)
    var lastHapticBucket by remember { mutableIntStateOf(-1) }
    var headerHeightPx by remember { mutableIntStateOf(0) }

    var flipRotationTarget by remember { mutableFloatStateOf(0f) }
    val flipIconRotation by
        animateFloatAsState(
            targetValue = flipRotationTarget,
            animationSpec = spring(dampingRatio = 0.65f),
            label = "flipRotation",
        )

    val isExpanded = uiState.isZoomDialExpanded
    val sagittaDp by
        animateDpAsState(
            targetValue = if (isExpanded) ZOOM_WHEEL_SAGITTA else 0.dp,
            animationSpec = spring(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow),
            label = "domeSagitta",
        )
    val domeAlpha by
        animateFloatAsState(
            targetValue = if (isExpanded) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMediumLow),
            label = "domeAlpha",
        )

    val domeShape = remember(sagittaDp) { LiquidGlassDomeShape(sagittaDp.coerceAtLeast(8.dp)) }
    val domeTopOffsetDp =
        with(density) { headerHeightPx.toDp() } + if (isExpanded) 4.dp else 10.dp
    val pixelsPerOctave = remember(density) { with(density) { 112.dp.toPx() } }

    val handleZoomDragDelta: (Float) -> Unit = { dragAmount ->
        val nextOctave = onZoomDragDelta(dragAmount, pixelsPerOctave)
        val bucket = (nextOctave * 8f).toInt()
        if (bucket != lastHapticBucket) {
            lastHapticBucket = bucket
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Portrait Blur Depth & 6 Lighting Modes: positioned cleanly ABOVE the Zoom Pill / Dome
        // inside the Column flow so Portrait options and Zoom options NEVER overlap.
        AnimatedVisibility(
            visible = uiState.mode == CameraMode.PORTRAIT && !uiState.isRecording,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            PortraitControlsBar(
                lighting = uiState.portraitLighting,
                blurStyle = uiState.portraitBlurStyle,
                aperture = uiState.portraitAperture,
                showDepthSlider = uiState.showPortraitDepthSlider,
                onSelectLighting = onSelectPortraitLighting,
                onSelectBlurStyle = onSelectPortraitBlurStyle,
                onApertureChange = onPortraitApertureChange,
                onToggleDepth = onTogglePortraitDepth,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        // Bottom Capture & Zoom Deck (Zoom Pill -> Shutter Button -> [Gallery | Mode Pill | Flip])
        Box(
            modifier =
                Modifier.fillMaxWidth().pointerInput(isExpanded) {
                    detectVerticalDragGestures { _, dragAmount ->
                        if (dragAmount > 24f && isExpanded) {
                            onToggleDial(false)
                        } else if (dragAmount < -24f && !isExpanded) {
                            onToggleDial(true)
                        }
                    }
                }
        ) {
            // Compact dark smoky translucent dome matching the curved zoom wheel (zero live blur for 60-120Hz fluidity)
            if (domeAlpha > 0.01f) {
                Box(
                    modifier =
                        Modifier.align(Alignment.TopCenter)
                            .matchParentSize()
                            .padding(top = domeTopOffsetDp)
                            .widthIn(max = 338.dp)
                            .graphicsLayer { alpha = domeAlpha }
                            .clip(domeShape)
                ) {
                    Box(
                        modifier =
                            Modifier.fillMaxSize()
                                .background(Color(0xC216181D))
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color(0x1EFFFFFF),
                                        0.28f to Color(0x06FFFFFF),
                                        0.80f to Color.Transparent,
                                        1.0f to Color(0x2804060A),
                                    )
                                )
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val s = sagittaDp.toPx().coerceIn(8f, size.height * 0.45f)
                        val halfW = w / 2f
                        val radius = (halfW * halfW + s * s) / (2f * s)
                        val cy = radius
                        val startAngle =
                            Math.toDegrees(atan2((s - cy).toDouble(), (0f - halfW).toDouble()))
                                .toFloat()
                        val endAngle =
                            Math.toDegrees(atan2((s - cy).toDouble(), (w - halfW).toDouble()))
                                .toFloat()
                        val sweep = endAngle - startAngle

                        val rimPath =
                            Path().apply {
                                arcTo(
                                    rect = Rect(halfW - radius, 0f, halfW + radius, 2f * radius),
                                    startAngleDegrees = startAngle,
                                    sweepAngleDegrees = sweep,
                                    forceMoveTo = true,
                                )
                            }
                        drawPath(
                            path = rimPath,
                            brush =
                                Brush.horizontalGradient(
                                    0.0f to Color(0x14FFFFFF),
                                    0.30f to Color(0x42FFFFFF),
                                    0.50f to Color(0x64FFFFFF),
                                    0.70f to Color(0x42FFFFFF),
                                    1.0f to Color(0x14FFFFFF),
                                ),
                            style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Unified persistent horizontal drag surface across pill + curved arc wheel
                Column(
                    modifier =
                        Modifier.fillMaxWidth().pointerInput(minZ, maxZ, pixelsPerOctave) {
                            detectHorizontalDragGestures(
                                onDragStart = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onZoomDragStart()
                                },
                                onDragEnd = { onZoomDragEnd() },
                                onDragCancel = { onZoomDragEnd() },
                                onHorizontalDrag = { _, dragAmount ->
                                    handleZoomDragDelta(dragAmount)
                                },
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.onSizeChanged { headerHeightPx = it.height },
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(targetState = isExpanded, label = "zoomHeaderSwitch") {
                            expanded ->
                            if (expanded) {
                                Box(
                                    modifier =
                                        Modifier.clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptic.performHapticFeedback(
                                                    HapticFeedbackType.TextHandleMove
                                                )
                                                onToggleDial(false)
                                            }
                                            .padding(horizontal = 14.dp, vertical = 2.dp)
                                            .testTag("zoom_apex_readout"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${formatZoomLabel(uiState.zoomRatio)}x",
                                        style =
                                            MaterialTheme.typography.titleMedium.copy(
                                                shadow = LiquidTextShadow
                                            ),
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = accent,
                                    )
                                }
                            } else {
                                CompactLiquidZoomPill(
                                    uiState = uiState,
                                    onZoomPresetSelected = { ratio ->
                                        haptic.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove
                                        )
                                        onZoomPresetSelected(ratio)
                                    },
                                    onExpandFromActive = {
                                        haptic.performHapticFeedback(
                                            HapticFeedbackType.TextHandleMove
                                        )
                                        onZoomDragStart()
                                        onZoomDragEnd()
                                    },
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(if (isExpanded) 4.dp else 10.dp))

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
                        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut(),
                    ) {
                        CurvedZoomArcSlider(
                            zoomRatio = uiState.zoomRatio,
                            minZoom = minZ,
                            maxZoom = maxZ,
                            modifier =
                                Modifier.widthIn(max = 338.dp)
                                    .fillMaxWidth()
                                    .height(86.dp),
                        )
                    }
                }

                // Centered Shutter Button (above Mode Row, matching Screenshot layout)
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isRecording) {
                            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                                LiquidGlassCircleButton(
                                    onClick = onTogglePauseRecording,
                                    testTag = "pause_recording_button",
                                ) {
                                    Icon(
                                        imageVector =
                                            if (uiState.isRecordingPaused) Icons.Rounded.PlayArrow
                                            else Icons.Rounded.Pause,
                                        contentDescription = stringResource(R.string.cd_video_pause),
                                        tint = CameraTextPrimary,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                        }

                        IosShutterButton(
                            isVideoMode = uiState.mode.isVideoMode,
                            isRecording = uiState.isRecording,
                            isCountdownActive = uiState.countdownRemaining > 0,
                            enabled = uiState.cameraAvailable && !uiState.isCapturing,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onShutterClick()
                            },
                        )

                        if (uiState.isRecording) {
                            Box(
                                modifier =
                                    Modifier.align(Alignment.CenterEnd)
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(LiquidGlassBackdropTint)
                                        .background(LiquidGlassSurfaceFill)
                                        .border(2.dp, CameraTextPrimary, CircleShape)
                                        .clickable(onClick = onCaptureVideoSnapshot)
                                        .testTag("video_snapshot_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier =
                                        Modifier.size(34.dp)
                                            .clip(CircleShape)
                                            .background(CameraTextPrimary)
                                )
                            }
                        }
                    }

                    if (!uiState.isRecording) {
                        Spacer(modifier = Modifier.height(14.dp))

                        // Bottom Row: [ Gallery ]  [ Mode Switcher Pill ]  [ Flip Camera ]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            val latest = uiState.capturedItems.firstOrNull()
                            Box(
                                modifier =
                                    Modifier.minimumInteractiveComponentSize()
                                        .size(46.dp)
                                        .liquidGlassSurface(
                                            shape = CircleShape,
                                            cornerRadius = 23.dp,
                                        )
                                        .clickable(onClick = onOpenGallery)
                                        .testTag("gallery_thumbnail_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (latest != null) {
                                    AsyncImage(
                                        model = latest.uri,
                                        contentDescription =
                                            stringResource(R.string.cd_gallery_preview),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                                    )
                                    if (latest.isVideo) {
                                        Box(
                                            modifier =
                                                Modifier.align(Alignment.BottomEnd)
                                                    .padding(3.dp)
                                                    .size(16.dp)
                                                    .clip(CircleShape)
                                                    .background(CameraBlack.copy(alpha = 0.65f)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Videocam,
                                                contentDescription = null,
                                                tint = CameraTextPrimary,
                                                modifier = Modifier.size(10.dp),
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoLibrary,
                                        contentDescription =
                                            stringResource(R.string.cd_gallery_preview),
                                        tint = CameraTextPrimary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }

                            LiquidModeCarousel(
                                selectedMode = uiState.mode,
                                onSelectMode = { mode ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectMode(mode)
                                },
                                modifier = Modifier.weight(1f),
                            )

                            val canFlip =
                                uiState.capabilities.hasFrontCamera &&
                                    uiState.capabilities.hasBackCamera
                            LiquidGlassCircleButton(
                                enabled = canFlip,
                                sizeDp = 46.dp,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    flipRotationTarget += 180f
                                    onFlipCamera()
                                },
                                testTag = "flip_camera_button",
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Cached,
                                    contentDescription = stringResource(R.string.cd_flip_camera),
                                    tint =
                                        if (canFlip) CameraTextPrimary
                                        else CameraTextPrimary.copy(alpha = 0.4f),
                                    modifier = Modifier.size(23.dp).rotate(flipIconRotation),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PortraitControlsBar(
    lighting: PortraitLighting,
    blurStyle: PortraitBlurStyle,
    aperture: Float,
    showDepthSlider: Boolean,
    onSelectLighting: (PortraitLighting) -> Unit,
    onSelectBlurStyle: (PortraitBlurStyle) -> Unit,
    onApertureChange: (Float) -> Unit,
    onToggleDepth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        AnimatedVisibility(
            visible = showDepthSlider,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Row(
                modifier =
                    Modifier.widthIn(max = 360.dp)
                        .fillMaxWidth()
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(22.dp),
                            cornerRadius = 22.dp,
                        )
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = String.format(Locale.US, "ƒ/%.1f", aperture),
                    style = MaterialTheme.typography.labelLarge.copy(shadow = LiquidTextShadow),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
                Slider(
                    value = aperture,
                    onValueChange = onApertureChange,
                    valueRange = 1.4f..16.0f,
                    colors =
                        SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = CameraGlassBorder,
                        ),
                    modifier = Modifier.weight(1f).testTag("portrait_depth_slider"),
                )
            }
        }

        // Row 1: Multiple Portrait Blur Styles (Creamy, Swirl, Tilt-Shift, Anamorphic, Zoom Blur, Dreamy)
        Row(
            modifier =
                Modifier.liquidGlassSurface(
                        shape = RoundedCornerShape(20.dp),
                        cornerRadius = 20.dp,
                    )
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 3.dp)
                    .testTag("portrait_blur_style_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            PortraitBlurStyle.entries.forEach { style ->
                val active = blurStyle == style
                Text(
                    text = stringResource(style.labelRes),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    fontSize = 11.sp,
                    color = if (active) accent else CameraTextPrimary,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                    modifier =
                        Modifier.clip(RoundedCornerShape(14.dp))
                            .background(if (active) Color(0x28FFFFFF) else Color.Transparent)
                            .then(
                                if (active) {
                                    Modifier.border(
                                        1.dp,
                                        LiquidGlassSpecularBorder,
                                        RoundedCornerShape(14.dp),
                                    )
                                } else {
                                    Modifier
                                }
                            )
                            .clickable { onSelectBlurStyle(style) }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                            .testTag("portrait_blur_${style.name.lowercase()}"),
                )
            }
        }

        // Row 2: Aperture Depth Pill + 6 iPhone Portrait Lighting Modes
        Row(
            modifier =
                Modifier.liquidGlassSurface(
                        shape = RoundedCornerShape(22.dp),
                        cornerRadius = 22.dp,
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Aperture depth pill (ƒ/2.8)
            Box(
                modifier =
                    Modifier.clip(RoundedCornerShape(16.dp))
                        .background(
                            if (showDepthSlider) accent.copy(alpha = 0.25f)
                            else Color(0x24FFFFFF)
                        )
                        .border(
                            1.dp,
                            if (showDepthSlider) accent else Color(0x55FFFFFF),
                            RoundedCornerShape(16.dp),
                        )
                        .clickable(onClick = onToggleDepth)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                        .testTag("portrait_depth_toggle"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = String.format(Locale.US, "ƒ%.1f", aperture),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.width(2.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PortraitLighting.entries.forEach { option ->
                    val active = lighting == option
                    Text(
                        text = stringResource(option.labelRes),
                        style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                        color = if (active) accent else CameraTextPrimary,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        modifier =
                            Modifier.clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (active) Color(0x28FFFFFF) else Color.Transparent
                                )
                                .then(
                                    if (active) {
                                        Modifier.border(
                                            1.dp,
                                            LiquidGlassSpecularBorder,
                                            RoundedCornerShape(16.dp),
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectLighting(option) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("portrait_lighting_${option.name.lowercase()}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    sizeDp: Dp = 48.dp,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .size(sizeDp)
                .liquidGlassSurface(shape = CircleShape, cornerRadius = sizeDp / 2)
                .clickable(enabled = enabled, onClick = onClick)
                .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun CompactLiquidZoomPill(
    uiState: CameraUiState,
    onZoomPresetSelected: (Float) -> Unit,
    onExpandFromActive: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val stops = uiState.zoomStops
    val closestStop = stops.minByOrNull { abs(it - uiState.zoomRatio) } ?: 1f

    Row(
        modifier =
            Modifier.liquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    cornerRadius = 22.dp,
                )
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("zoom_lens_bar"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stops.forEachIndexed { idx, stop ->
            val isSelected = abs(stop - closestStop) < 0.01f
            val pillScale by
                animateFloatAsState(
                    targetValue = if (isSelected) 1.05f else 0.94f,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
                    label = "compactZoomScale",
                )
            val label =
                if (isSelected) "${formatZoomLabel(uiState.zoomRatio)}x"
                else formatZoomLabel(stop)

            Box(
                modifier =
                    Modifier.scale(pillScale)
                        .height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .then(
                            if (isSelected) {
                                Modifier.background(Color(0x28FFFFFF))
                                    .border(
                                        width = 1.2.dp,
                                        brush = LiquidGlassSpecularBorder,
                                        shape = RoundedCornerShape(15.dp),
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable {
                            if (isSelected) onExpandFromActive() else onZoomPresetSelected(stop)
                        }
                        .padding(horizontal = if (isSelected) 11.dp else 9.dp)
                        .testTag("zoom_stop_${formatZoomLabel(stop)}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) accent else CameraTextPrimary,
                )
            }

            if (idx < stops.lastIndex) {
                Text(
                    text = "•",
                    fontSize = 9.sp,
                    color = Color(0x88FFFFFF),
                )
            }
        }
    }
}

private data class ZoomArcLabel(
    val ratio: Float,
    val label: String,
    val focalMm: String?,
)

@Composable
private fun CurvedZoomArcSlider(
    zoomRatio: Float,
    minZoom: Float,
    maxZoom: Float,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val density = LocalDensity.current
    val wheelCd = stringResource(R.string.cd_zoom_wheel)

    val numberPaint =
        remember(density) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textAlign = Paint.Align.CENTER
                textSize = with(density) { 12.sp.toPx() }
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                setShadowLayer(3f, 0f, 1f, android.graphics.Color.argb(145, 0, 0, 0))
            }
        }
    val mmPaint =
        remember(density) {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(175, 225, 228, 232)
                textAlign = Paint.Align.CENTER
                textSize = with(density) { 9.5.sp.toPx() }
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                setShadowLayer(3f, 0f, 1f, android.graphics.Color.argb(145, 0, 0, 0))
            }
        }

    val ticks = remember(minZoom, maxZoom) { generateZoomWheelTicks(minZoom, maxZoom) }
    val arcLabels =
        remember(minZoom, maxZoom) {
            buildList {
                if (minZoom <= 0.7f) {
                    add(ZoomArcLabel(0.5f, "0.5", "13 mm"))
                }
                add(ZoomArcLabel(1f, "1", "26 mm"))
                if (maxZoom >= 2f) {
                    add(ZoomArcLabel(2f, "2", "52 mm"))
                }
                when {
                    maxZoom >= 10f -> {
                        add(ZoomArcLabel(10f, "10", null))
                        if (maxZoom >= 15f) add(ZoomArcLabel(15f, "15", null))
                        if (maxZoom >= 20f) add(ZoomArcLabel(20f, "20", null))
                    }
                    maxZoom > 2.3f -> {
                        add(ZoomArcLabel(maxZoom, formatZoomLabel(maxZoom), null))
                    }
                }
            }
        }

    Box(
        modifier =
            modifier
                .semantics { contentDescription = wheelCd }
                .testTag("zoom_curved_wheel")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val sagitta = ZOOM_WHEEL_SAGITTA.toPx()
            val halfW = w / 2f
            val radius = (halfW * halfW + sagitta * sagitta) / (2f * sagitta)
            val cx = halfW
            val cy = radius

            val currentOctave = ln(zoomRatio.coerceAtLeast(0.1f)) / ln(2f)
            val maxVisibleAngle = 41f

            // Linear ratio ticks projected onto logarithmic arc angles -> wide 1x–2x, compact 5x–10x
            ticks.forEach { tick ->
                val tickOctave = ln(tick.ratio) / ln(2f)
                val deltaAngle = (tickOctave - currentOctave) * DEGREES_PER_OCTAVE
                if (abs(deltaAngle) <= maxVisibleAngle) {
                    val edgeAlpha =
                        (1f - (abs(deltaAngle) / maxVisibleAngle).pow(2)).coerceIn(0f, 1f)
                    val tickOuter = radius - 3.dp.toPx()
                    val tickInner = radius - (if (tick.isMajor) 13.5.dp.toPx() else 9.dp.toPx())

                    rotate(degrees = deltaAngle, pivot = Offset(cx, cy)) {
                        drawLine(
                            color =
                                Color.White.copy(
                                    alpha = (if (tick.isMajor) 0.96f else 0.48f) * edgeAlpha
                                ),
                            start = Offset(cx, cy - tickOuter),
                            end = Offset(cx, cy - tickInner),
                            strokeWidth = if (tick.isMajor) 1.6.dp.toPx() else 0.95.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }

            arcLabels.forEach { stop ->
                val stopOctave = ln(stop.ratio) / ln(2f)
                val deltaAngle = (stopOctave - currentOctave) * DEGREES_PER_OCTAVE
                if (abs(deltaAngle) <= maxVisibleAngle) {
                    val edgeAlpha =
                        (1f - (abs(deltaAngle) / maxVisibleAngle).pow(2)).coerceIn(0f, 1f)

                    rotate(degrees = deltaAngle, pivot = Offset(cx, cy)) {
                        numberPaint.alpha = (255 * edgeAlpha).toInt()
                        drawContext.canvas.nativeCanvas.drawText(
                            stop.label,
                            cx,
                            cy - (radius - 26.dp.toPx()),
                            numberPaint,
                        )
                        stop.focalMm?.let { mmText ->
                            mmPaint.alpha = (190 * edgeAlpha).toInt()
                            drawContext.canvas.nativeCanvas.drawText(
                                mmText,
                                cx,
                                cy - (radius - 39.dp.toPx()),
                                mmPaint,
                            )
                        }
                    }
                }
            }

            // Fixed gold needle at the top-center apex overlapping the apex ticks
            drawLine(
                color = accent,
                start = Offset(cx, 1.5.dp.toPx()),
                end = Offset(cx, 15.5.dp.toPx()),
                strokeWidth = 2.4.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun LiquidModeCarousel(
    selectedMode: CameraMode,
    onSelectMode: (CameraMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val modes = CameraMode.entries
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = selectedMode.ordinal)

    LaunchedEffect(selectedMode) {
        listState.animateScrollToItem(index = (selectedMode.ordinal - 1).coerceAtLeast(0))
    }

    LazyRow(
        state = listState,
        modifier =
            modifier
                .height(38.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    cornerRadius = 20.dp,
                )
                .testTag("camera_mode_carousel"),
        contentPadding = PaddingValues(horizontal = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        itemsIndexed(modes) { _, mode ->
            val selected = mode == selectedMode
            val textColor by
                animateColorAsState(
                    targetValue = if (selected) accent else CameraTextPrimary,
                    label = "modeTextColor",
                )
            val labelText = stringResource(mode.labelRes)
            Box(
                modifier =
                    Modifier.height(30.dp)
                        .clip(RoundedCornerShape(15.dp))
                        .then(
                            if (selected) {
                                Modifier.background(accent.copy(alpha = 0.21f))
                                    .border(
                                        width = 1.dp,
                                        color = accent.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(15.dp),
                                    )
                            } else {
                                Modifier
                            }
                        )
                        .clickable { onSelectMode(mode) }
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("mode_tab_${mode.name.lowercase()}"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labelText,
                    style = MaterialTheme.typography.labelMedium.copy(shadow = LiquidTextShadow),
                    fontSize = 12.sp,
                    color = textColor,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
fun IosShutterButton(
    isVideoMode: Boolean,
    isRecording: Boolean,
    isCountdownActive: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val outerScale by
        animateFloatAsState(
            targetValue = if (isPressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.6f),
            label = "shutterOuterScale",
        )

    val coreSize by
        animateDpAsState(
            targetValue =
                when {
                    isRecording -> 28.dp
                    isPressed -> 52.dp
                    else -> 60.dp
                },
            animationSpec = spring(dampingRatio = 0.7f),
            label = "shutterCoreSize",
        )

    val coreCorner by
        animateDpAsState(
            targetValue = if (isRecording) 8.dp else 32.dp,
            animationSpec = spring(dampingRatio = 0.7f),
            label = "shutterCoreCorner",
        )

    val coreColor by
        animateColorAsState(
            targetValue =
                when {
                    isCountdownActive -> accent
                    isVideoMode -> CameraRed
                    else -> CameraTextPrimary
                },
            label = "shutterCoreColor",
        )

    val cdText =
        when {
            isCountdownActive -> stringResource(R.string.cd_shutter_cancel_timer)
            isVideoMode -> stringResource(R.string.cd_shutter_record)
            else -> stringResource(R.string.cd_shutter_capture)
        }

    Box(
        modifier =
            modifier
                .scale(outerScale)
                .size(74.dp)
                .clip(CircleShape)
                .border(width = 3.5.dp, color = CameraTextPrimary, shape = CircleShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = enabled,
                    onClickLabel = cdText,
                    onClick = onClick,
                )
                .testTag("shutter_button"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.size(coreSize)
                    .clip(RoundedCornerShape(coreCorner))
                    .background(if (enabled) coreColor else Color.Gray),
            contentAlignment = Alignment.Center,
        ) {
            if (isCountdownActive) {
                Icon(
                    imageVector = Icons.Rounded.Stop,
                    contentDescription = cdText,
                    tint = CameraBlack,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
    }
}

fun formatZoomLabel(ratio: Float): String {
    val rounded = (ratio * 10f).toInt() / 10f
    return if (abs(rounded - rounded.toInt()) < 0.05f && rounded >= 1f) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
}
