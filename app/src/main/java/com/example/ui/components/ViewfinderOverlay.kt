package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.graphics.Paint
import android.view.View
import android.view.ViewGroup
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.camera.ZoomControllerState
import com.example.media.ColorGradingUtils
import com.example.media.LivePhotoBuffer
import com.example.media.PortraitBlurProcessor
import com.example.model.AspectRatioOption
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.DrawerSection
import com.example.model.FocusLockState
import com.example.model.GridStyle
import com.example.model.PortraitBlurStyle
import com.example.model.PortraitLighting
import com.example.model.VideoStabilizationMode
import com.example.model.WhiteBalanceMode
import com.example.ui.formatShutterLabel
import com.example.ui.theme.CameraBlack
import com.example.ui.theme.CameraTextPrimary
import com.example.ui.theme.GridLineColor
import com.example.ui.theme.LocalAccentColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

internal data class AspectFrameBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float
        get() = (right - left).coerceAtLeast(0f)

    val height: Float
        get() = (bottom - top).coerceAtLeast(0f)
}

internal fun computeAspectFrameBounds(
    containerWidth: Float,
    containerHeight: Float,
    aspectRatio: AspectRatioOption,
): AspectFrameBounds {
    if (containerWidth <= 0f || containerHeight <= 0f) {
        return AspectFrameBounds(0f, 0f, containerWidth.coerceAtLeast(0f), containerHeight.coerceAtLeast(0f))
    }
    val isPortrait = containerHeight >= containerWidth
    val targetWidthOverHeight =
        if (isPortrait) aspectRatio.ratioPortrait
        else 1f / aspectRatio.ratioPortrait
    val containerRatio = containerWidth / containerHeight

    val frameW: Float
    val frameH: Float
    if (containerRatio > targetWidthOverHeight) {
        frameH = containerHeight
        frameW = (frameH * targetWidthOverHeight).coerceAtMost(containerWidth)
    } else {
        frameW = containerWidth
        frameH = (frameW / targetWidthOverHeight).coerceAtMost(containerHeight)
    }

    val left = ((containerWidth - frameW) * 0.5f).coerceAtLeast(0f)
    val verticalBias =
        when {
            !isPortrait -> 0.5f
            aspectRatio == AspectRatioOption.SQUARE -> 0.36f
            aspectRatio == AspectRatioOption.FOUR_THREE -> 0.36f
            else -> 0.44f
        }
    val top = ((containerHeight - frameH) * verticalBias).coerceIn(0f, (containerHeight - frameH).coerceAtLeast(0f))
    return AspectFrameBounds(
        left = left,
        top = top,
        right = (left + frameW).coerceAtMost(containerWidth),
        bottom = (top + frameH).coerceAtMost(containerHeight),
    )
}

@Composable
fun ViewfinderStage(
    uiState: CameraUiState,
    zoomStateFlow: StateFlow<ZoomControllerState>,
    onPreviewViewReady: (PreviewView) -> Unit,
    onGlassBackdropUpdated: (ImageBitmap?) -> Unit,
    onTapFocus: (x: Float, y: Float, width: Float, height: Float) -> Unit,
    onLongPressFocusLock: (x: Float, y: Float, width: Float, height: Float) -> Unit,
    onUnlockFocus: () -> Unit,
    onPinchZoom: (Float) -> Unit,
    onPinchZoomStart: () -> Unit = {},
    onPinchZoomEnd: () -> Unit = {},
    livePhotoBuffer: LivePhotoBuffer? = null,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val currentOnPinchZoom by rememberUpdatedState(onPinchZoom)
    val currentOnPinchZoomStart by rememberUpdatedState(onPinchZoomStart)
    val currentOnPinchZoomEnd by rememberUpdatedState(onPinchZoomEnd)
    val context = LocalContext.current
    val isLowRamDevice =
        remember(context) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            (am?.isLowRamDevice == true) ||
                Runtime.getRuntime().maxMemory() <= 256L * 1024L * 1024L
        }
    var previewViewLocal by remember { mutableStateOf<PreviewView?>(null) }

    val needsGlassBackdrop =
        !isLowRamDevice &&
            !uiState.isRecording &&
            !uiState.isCapturing &&
            !uiState.isZoomDialExpanded &&
            uiState.drawerSection != DrawerSection.NONE

    LaunchedEffect(
        previewViewLocal,
        needsGlassBackdrop,
        uiState.appSettings.glassBlurLevel,
        uiState.appSettings.glassLiquidLevel,
    ) {
        if (!needsGlassBackdrop) {
            return@LaunchedEffect
        }
        val pv = previewViewLocal ?: return@LaunchedEffect
        while (isActive) {
            val frame = runCatching { pv.bitmap }.getOrNull()
            if (frame != null) {
                val glassBlur =
                    withContext(Dispatchers.Default) {
                        try {
                            PortraitBlurProcessor.createGlassBackdropBlur(
                                source = frame,
                                blurLevel = uiState.appSettings.glassBlurLevel,
                                liquidLevel = uiState.appSettings.glassLiquidLevel,
                            )
                        } finally {
                            frame.recycle()
                        }
                    }
                if (glassBlur != null) {
                    onGlassBackdropUpdated(glassBlur)
                }
            }
            delay(380L)
        }
    }

    val shouldFeedLivePhotoBuffer =
        livePhotoBuffer != null &&
            uiState.isLivePhotoEnabled &&
            uiState.mode == CameraMode.PHOTO &&
            !uiState.rawCaptureEnabled &&
            !uiState.isCapturing &&
            !uiState.isRecording &&
            !uiState.isGalleryOpen &&
            !uiState.isSettingsOpen &&
            uiState.drawerSection == DrawerSection.NONE

    LaunchedEffect(previewViewLocal, livePhotoBuffer, shouldFeedLivePhotoBuffer) {
        if (!shouldFeedLivePhotoBuffer) return@LaunchedEffect
        val pv = previewViewLocal ?: return@LaunchedEffect
        val buffer = livePhotoBuffer ?: return@LaunchedEffect
        while (isActive) {
            val frame = runCatching { pv.bitmap }.getOrNull()
            if (frame != null) {
                withContext(Dispatchers.Default) {
                    buffer.pushFrame(frame)
                }
            }
            delay(LivePhotoBuffer.FRAME_INTERVAL_MS)
        }
    }

    val shutterBlinkAlpha = remember { Animatable(0f) }
    LaunchedEffect(uiState.shutterFlashTick) {
        if (uiState.shutterFlashTick > 0L) {
            shutterBlinkAlpha.snapTo(0.85f)
            shutterBlinkAlpha.animateTo(0f, animationSpec = tween(durationMillis = 150))
        }
    }

    Box(
        modifier =
            modifier
                .fillMaxSize()
                .background(CameraBlack)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            onTapFocus(
                                offset.x,
                                offset.y,
                                size.width.toFloat(),
                                size.height.toFloat(),
                            )
                        },
                        onLongPress = { offset ->
                            onLongPressFocusLock(
                                offset.x,
                                offset.y,
                                size.width.toFloat(),
                                size.height.toFloat(),
                            )
                        },
                    )
                }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        var pinchActive = false
                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressedCount = event.changes.count { it.pressed }
                                if (pressedCount >= 2) {
                                    if (!pinchActive) {
                                        pinchActive = true
                                        currentOnPinchZoomStart()
                                    }
                                    val zoomFactor = event.calculateZoom()
                                    if (abs(zoomFactor - 1f) > 0.002f) {
                                        val zs = zoomStateFlow.value
                                        val minZ = zs.minZoomRatio.coerceAtLeast(0.5f)
                                        val maxZ = zs.maxZoomRatio.coerceAtLeast(minZ)
                                        val next = (zs.zoomRatio * zoomFactor).coerceIn(minZ, maxZ)
                                        currentOnPinchZoom(next)
                                        event.changes.forEach { it.consume() }
                                    }
                                }
                                if (event.changes.all { !it.pressed }) break
                            }
                        } finally {
                            if (pinchActive) {
                                currentOnPinchZoomEnd()
                            }
                        }
                    }
                }
                .testTag("camera_viewfinder")
    ) {
        val combinedColorFilter =
            remember(
                uiState.activeFilter,
                uiState.colorGrading,
                uiState.isFilterEnabled,
                uiState.mode,
                uiState.portraitLighting,
            ) {
                ColorGradingUtils.buildColorFilter(
                    filter = uiState.activeFilter,
                    grading = uiState.colorGrading,
                    mode = uiState.mode,
                    portraitLighting = uiState.portraitLighting,
                    isFilterEnabled = uiState.isFilterEnabled,
                )
            }

        val isGyroActive =
            uiState.mode.isVideoMode &&
                uiState.stabilizationMode == VideoStabilizationMode.GYRO
        val isSteadyActive =
            uiState.mode.isVideoMode &&
                uiState.stabilizationMode == VideoStabilizationMode.STEADY

        val targetCounterRoll =
            if (isGyroActive && uiState.hasAccelerometer) -uiState.continuousRollDegrees
            else 0f
        val animatedCounterRoll by
            animateFloatAsState(
                targetValue = targetCounterRoll,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "horizonLockRoll",
            )
        val lockCropScale by
            animateFloatAsState(
                targetValue =
                    when {
                        isGyroActive -> 1.34f
                        isSteadyActive -> 1.08f
                        else -> 1.0f
                    },
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "horizonLockScale",
            )

        val hardwareFilterPaint =
            remember(combinedColorFilter) {
                combinedColorFilter?.let { filter ->
                    Paint().apply { colorFilter = filter }
                }
            }

        ViewfinderPreviewStage(
            zoomStateFlow = zoomStateFlow,
            isFrontCamera = uiState.isFrontCamera,
            lockCropScale = lockCropScale,
            animatedCounterRoll = animatedCounterRoll,
            hardwareFilterPaint = hardwareFilterPaint,
            onPreviewViewReady = { pv ->
                previewViewLocal = pv
                onPreviewViewReady(pv)
            },
        )

        // Cinematic Mode shallow-DOF optical vignette + subtle 2.39:1 scope framing hairlines
        if (uiState.mode == CameraMode.CINEMATIC) {
            val focusX = uiState.focusPoint?.normalizedX ?: 0.5f
            val focusY = uiState.focusPoint?.normalizedY ?: 0.45f
            val depthStrength =
                ((8.0f - uiState.portraitAperture.coerceIn(1.4f, 8.0f)) / 6.6f).coerceIn(0.12f, 1f)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width * focusX, size.height * focusY)
                val radius = size.maxDimension * (0.62f - depthStrength * 0.14f)
                drawRect(
                    brush =
                        Brush.radialGradient(
                            0.0f to Color.Transparent,
                            0.55f to Color.Black.copy(alpha = 0.05f * depthStrength),
                            1.0f to Color.Black.copy(alpha = 0.34f * depthStrength),
                            center = center,
                            radius = radius.coerceAtLeast(1f),
                        )
                )

                val scopeHeight = size.width / 2.39f
                val topGuideY = ((size.height - scopeHeight) * 0.42f).coerceAtLeast(0f)
                val bottomGuideY = (topGuideY + scopeHeight).coerceAtMost(size.height)
                val guideStroke = 0.85.dp.toPx()
                val guideColor = Color.White.copy(alpha = 0.24f)
                drawLine(
                    color = guideColor,
                    start = Offset(16.dp.toPx(), topGuideY),
                    end = Offset(size.width - 16.dp.toPx(), topGuideY),
                    strokeWidth = guideStroke,
                )
                drawLine(
                    color = guideColor,
                    start = Offset(16.dp.toPx(), bottomGuideY),
                    end = Offset(size.width - 16.dp.toPx(), bottomGuideY),
                    strokeWidth = guideStroke,
                )
            }
        }

        // Smooth Animated Aspect Framing Matte (4:3, 16:9, 1:1) so switching aspect is always live & visible
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val targetBounds =
                remember(containerW, containerH, uiState.effectiveAspectRatio) {
                    computeAspectFrameBounds(
                        containerWidth = containerW,
                        containerHeight = containerH,
                        aspectRatio = uiState.effectiveAspectRatio,
                    )
                }
            val animSpec = spring<Float>(dampingRatio = 0.86f, stiffness = Spring.StiffnessMediumLow)
            val animLeft by animateFloatAsState(targetBounds.left, animSpec, label = "aspectLeft")
            val animTop by animateFloatAsState(targetBounds.top, animSpec, label = "aspectTop")
            val animRight by animateFloatAsState(targetBounds.right, animSpec, label = "aspectRight")
            val animBottom by animateFloatAsState(targetBounds.bottom, animSpec, label = "aspectBottom")

            Canvas(modifier = Modifier.fillMaxSize()) {
                val matteColor = Color.Black.copy(alpha = 0.70f)
                if (animTop > 1f) {
                    drawRect(
                        color = matteColor,
                        topLeft = Offset.Zero,
                        size = androidx.compose.ui.geometry.Size(size.width, animTop),
                    )
                }
                if (animBottom < size.height - 1f) {
                    drawRect(
                        color = matteColor,
                        topLeft = Offset(0f, animBottom),
                        size = androidx.compose.ui.geometry.Size(size.width, size.height - animBottom),
                    )
                }
                if (animLeft > 1f) {
                    drawRect(
                        color = matteColor,
                        topLeft = Offset(0f, animTop),
                        size = androidx.compose.ui.geometry.Size(animLeft, (animBottom - animTop).coerceAtLeast(0f)),
                    )
                }
                if (animRight < size.width - 1f) {
                    drawRect(
                        color = matteColor,
                        topLeft = Offset(animRight, animTop),
                        size = androidx.compose.ui.geometry.Size(
                            size.width - animRight,
                            (animBottom - animTop).coerceAtLeast(0f),
                        ),
                    )
                }

                val hasMatte =
                    animTop > 2f || animBottom < size.height - 2f || animLeft > 2f || animRight < size.width - 2f
                if (hasMatte) {
                    drawRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(animLeft, animTop),
                        size =
                            androidx.compose.ui.geometry.Size(
                                (animRight - animLeft).coerceAtLeast(0f),
                                (animBottom - animTop).coerceAtLeast(0f),
                            ),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx()),
                    )
                }
            }
        }

        // Selectable Composition Grid Overlays
        when (uiState.gridStyle) {
            GridStyle.OFF -> Unit
            GridStyle.RULE_OF_THIRDS -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 0.8.dp.toPx()
                    val thirdW = size.width / 3f
                    val thirdH = size.height / 3f
                    drawLine(GridLineColor, Offset(thirdW, 0f), Offset(thirdW, size.height), stroke)
                    drawLine(GridLineColor, Offset(thirdW * 2f, 0f), Offset(thirdW * 2f, size.height), stroke)
                    drawLine(GridLineColor, Offset(0f, thirdH), Offset(size.width, thirdH), stroke)
                    drawLine(GridLineColor, Offset(0f, thirdH * 2f), Offset(size.width, thirdH * 2f), stroke)
                }
            }
            GridStyle.GOLDEN_RATIO -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 0.8.dp.toPx()
                    val phiA = 0.382f
                    val phiB = 0.618f
                    drawLine(GridLineColor, Offset(size.width * phiA, 0f), Offset(size.width * phiA, size.height), stroke)
                    drawLine(GridLineColor, Offset(size.width * phiB, 0f), Offset(size.width * phiB, size.height), stroke)
                    drawLine(GridLineColor, Offset(0f, size.height * phiA), Offset(size.width, size.height * phiA), stroke)
                    drawLine(GridLineColor, Offset(0f, size.height * phiB), Offset(size.width, size.height * phiB), stroke)
                }
            }
            GridStyle.SQUARE_4X4 -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 0.75.dp.toPx()
                    for (i in 1..3) {
                        val x = size.width * (i / 4f)
                        val y = size.height * (i / 4f)
                        drawLine(GridLineColor, Offset(x, 0f), Offset(x, size.height), stroke)
                        drawLine(GridLineColor, Offset(0f, y), Offset(size.width, y), stroke)
                    }
                }
            }
            GridStyle.CROSSHAIR -> {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 0.9.dp.toPx()
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    drawLine(GridLineColor, Offset(cx, 0f), Offset(cx, size.height), stroke)
                    drawLine(GridLineColor, Offset(0f, cy), Offset(size.width, cy), stroke)
                }
            }
        }

        // Center Crosshair Level (+)
        if (uiState.showLevel) {
            val roll = if (uiState.hasAccelerometer) uiState.rollDegrees else 0f
            val isLevel = abs(roll) < 1.5f
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.45f
                val span = 22.dp.toPx()
                val innerGap = 5.dp.toPx()
                val baseStroke = 1.25.dp.toPx()
                val activeStroke = 1.8.dp.toPx()

                drawLine(
                    color = CameraTextPrimary.copy(alpha = 0.55f),
                    start = Offset(cx - span, cy),
                    end = Offset(cx + span, cy),
                    strokeWidth = baseStroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = CameraTextPrimary.copy(alpha = 0.55f),
                    start = Offset(cx, cy - span),
                    end = Offset(cx, cy + span),
                    strokeWidth = baseStroke,
                    cap = StrokeCap.Round,
                )

                rotate(degrees = -roll, pivot = Offset(cx, cy)) {
                    val accentColor =
                        if (isLevel) accent else accent.copy(alpha = 0.82f)
                    drawLine(
                        color = accentColor,
                        start = Offset(cx - span * 0.85f, cy),
                        end = Offset(cx - innerGap, cy),
                        strokeWidth = activeStroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(cx + innerGap, cy),
                        end = Offset(cx + span * 0.85f, cy),
                        strokeWidth = activeStroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(cx, cy - span * 0.85f),
                        end = Offset(cx, cy - innerGap),
                        strokeWidth = activeStroke,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = accentColor,
                        start = Offset(cx, cy + innerGap),
                        end = Offset(cx, cy + span * 0.85f),
                        strokeWidth = activeStroke,
                        cap = StrokeCap.Round,
                    )
                }
            }
        }

        // Gyro Stabilization Horizon HUD Badge
        if (uiState.mode.isVideoMode &&
            uiState.stabilizationMode == VideoStabilizationMode.GYRO
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.45f
                val halfBar = 58.dp.toPx()
                drawLine(
                    color = accent.copy(alpha = 0.85f),
                    start = Offset(cx - halfBar, cy),
                    end = Offset(cx - 14.dp.toPx(), cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = accent.copy(alpha = 0.85f),
                    start = Offset(cx + 14.dp.toPx(), cy),
                    end = Offset(cx + halfBar, cy),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            Row(
                modifier =
                    Modifier.align(Alignment.TopCenter)
                        .padding(top = 92.dp)
                        .liquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            cornerRadius = 16.dp,
                            tintColor = accent.copy(alpha = 0.20f),
                        )
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("horizon_lock_hud"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text =
                        String.format(
                            Locale.US,
                            "GYRO STAB · %+.0f°",
                            uiState.continuousRollDegrees,
                        ),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
        }

        // Compact Cinematic Depth HUD Pill
        if (uiState.mode == CameraMode.CINEMATIC &&
            uiState.drawerSection == DrawerSection.NONE &&
            !uiState.isRecording
        ) {
            val topPadding =
                if (uiState.stabilizationMode == VideoStabilizationMode.GYRO) 124.dp
                else 66.dp
            Text(
                text =
                    String.format(
                        Locale.US,
                        "CINEMATIC · f/%.1f · %s",
                        uiState.portraitAperture.coerceIn(1.4f, 8.0f),
                        uiState.videoResolution.fpsLabel,
                    ),
                style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                modifier =
                    Modifier.align(Alignment.TopCenter)
                        .padding(top = topPadding)
                        .liquidGlassSurface(shape = RoundedCornerShape(12.dp), cornerRadius = 12.dp)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .testTag("cinematic_hud_badge"),
            )
        }

        // Compact Pro Manual Override Telemetry Pill (visible only in PRO mode when drawer closed)
        val manual = uiState.manualControls
        if (uiState.mode == CameraMode.PRO &&
            manual.hasAnyManualOverride &&
            uiState.drawerSection == DrawerSection.NONE &&
            !uiState.isRecording
        ) {
            val parts =
                buildList {
                    if (!manual.isIsoAuto) add("ISO ${manual.isoValue}")
                    if (!manual.isShutterAuto) add(formatShutterLabel(manual.shutterSpeedNs))
                    if (manual.isManualFocus) add("MF")
                    if (manual.whiteBalance != WhiteBalanceMode.AUTO) add(manual.whiteBalance.label)
                }
            Text(
                text = parts.joinToString(" · "),
                style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                color = accent,
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                modifier =
                    Modifier.align(Alignment.TopCenter)
                        .padding(top = 66.dp)
                        .liquidGlassSurface(shape = RoundedCornerShape(12.dp), cornerRadius = 12.dp)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .testTag("pro_telemetry_hud"),
            )
        }

        // Persistent AE/AF Focus Lock Badge
        AnimatedVisibility(
            visible = uiState.isFocusLocked && !uiState.isRecording && !manual.isManualFocus,
            enter = fadeIn() + scaleIn(initialScale = 0.9f),
            exit = fadeOut(),
            modifier =
                Modifier.align(Alignment.TopCenter)
                    .padding(
                        top =
                            if (uiState.mode.isVideoMode &&
                                uiState.stabilizationMode == VideoStabilizationMode.GYRO
                            ) {
                                126.dp
                            } else {
                                92.dp
                            }
                    ),
        ) {
            val lockLabel =
                if (uiState.focusLockState == FocusLockState.FOCUSING) "FOCUSING..."
                else stringResource(R.string.label_af_ae_lock)

            Row(
                modifier =
                    Modifier.liquidGlassSurface(
                            shape = RoundedCornerShape(16.dp),
                            cornerRadius = 16.dp,
                            tintColor = accent.copy(alpha = 0.22f),
                        )
                        .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                        .clickable(onClick = onUnlockFocus)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .testTag("af_ae_lock_badge"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = stringResource(R.string.cd_focus_lock),
                    tint = accent,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = lockLabel,
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
        }

        // Focus Reticle
        if (!(uiState.mode == CameraMode.PRO && manual.isManualFocus)) {
            val activeFocus = uiState.focusPoint
            if (activeFocus != null) {
                FocusReticleOverlay(
                    normalizedX = activeFocus.normalizedX,
                    normalizedY = activeFocus.normalizedY,
                    focusId = activeFocus.id,
                    isLocked = uiState.isFocusLocked,
                    accent = accent,
                    isSubtleAuto = false,
                )
            } else if (!uiState.isRecording) {
                FocusReticleOverlay(
                    normalizedX = 0.5f,
                    normalizedY = 0.45f,
                    focusId = 0L,
                    isLocked = false,
                    accent = accent,
                    isSubtleAuto = true,
                )
            }
        }

        // Countdown Timer Numeral Overlay
        AnimatedVisibility(
            visible = uiState.countdownRemaining > 0,
            enter = scaleIn(initialScale = 0.7f) + fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.Center).padding(bottom = 80.dp),
        ) {
            Text(
                text = uiState.countdownRemaining.toString(),
                style = MaterialTheme.typography.displayLarge,
                fontSize = 84.sp,
                color = CameraTextPrimary.copy(alpha = 0.92f),
                modifier = Modifier.testTag("countdown_overlay_text"),
            )
        }

        // Shutter Capture Blink Overlay
        if (shutterBlinkAlpha.value > 0.01f) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(Color.Black.copy(alpha = shutterBlinkAlpha.value))
            )
        }

        // Front Camera Screen Flash Overlay
        if (uiState.screenFlashActive) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFFFF8E8)))
        }
    }
}

@Composable
private fun FocusReticleOverlay(
    normalizedX: Float,
    normalizedY: Float,
    focusId: Long,
    isLocked: Boolean,
    accent: Color,
    isSubtleAuto: Boolean = false,
) {
    val reticleScale = remember(focusId) { Animatable(if (isSubtleAuto) 1f else 1.22f) }
    LaunchedEffect(focusId) {
        if (!isSubtleAuto) {
            reticleScale.animateTo(
                targetValue = 1f,
                animationSpec =
                    spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
            )
        }
    }

    val density = LocalDensity.current
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val boxDp = 98.dp
        val boxPx = with(density) { boxDp.toPx() }
        val centerX = normalizedX * constraints.maxWidth
        val centerY = normalizedY * constraints.maxHeight

        Canvas(
            modifier =
                Modifier.offset {
                        IntOffset(
                            x = (centerX - boxPx / 2f).roundToInt(),
                            y = (centerY - boxPx / 2f).roundToInt(),
                        )
                    }
                    .size(boxDp)
        ) {
            val s = reticleScale.value
            val len = size.width * s
            val o = (size.width - len) / 2f
            val corner = 18.dp.toPx()
            val stroke = if (isSubtleAuto) 1.4.dp.toPx() else 2.2.dp.toPx()
            val bracketColor =
                when {
                    isLocked -> accent.copy(alpha = 0.96f)
                    isSubtleAuto -> Color.White.copy(alpha = 0.24f)
                    else -> Color.White.copy(alpha = 0.94f)
                }

            drawLine(bracketColor, Offset(o, o), Offset(o + corner, o), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(o, o), Offset(o, o + corner), stroke, StrokeCap.Round)

            drawLine(bracketColor, Offset(o + len - corner, o), Offset(o + len, o), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(o + len, o), Offset(o + len, o + corner), stroke, StrokeCap.Round)

            drawLine(bracketColor, Offset(o, o + len - corner), Offset(o, o + len), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(o, o + len), Offset(o + corner, o + len), stroke, StrokeCap.Round)

            drawLine(bracketColor, Offset(o + len - corner, o + len), Offset(o + len, o + len), stroke, StrokeCap.Round)
            drawLine(bracketColor, Offset(o + len, o + len - corner), Offset(o + len, o + len), stroke, StrokeCap.Round)
        }
    }
}

@Composable
private fun ViewfinderPreviewStage(
    zoomStateFlow: StateFlow<ZoomControllerState>,
    isFrontCamera: Boolean,
    lockCropScale: Float,
    animatedCounterRoll: Float,
    hardwareFilterPaint: Paint?,
    onPreviewViewReady: (PreviewView) -> Unit,
) {
    val zoomStateHolder = zoomStateFlow.collectAsStateWithLifecycle()
    val animatedLeadBridge = remember { Animatable(1f) }

    LaunchedEffect(zoomStateFlow) {
        zoomStateFlow.collectLatest { zs ->
            val hwGap =
                if (zs.isInteracting || zs.isAnimating) {
                    val confirmed = zs.confirmedHardwareZoomRatio.coerceAtLeast(0.4f)
                    val target = zs.targetHardwareZoomRatio.coerceAtLeast(0.4f)
                    (target / confirmed).coerceIn(1f, 1.07f)
                } else {
                    1f
                }
            val speedLead = 1f + (zs.zoomVelocity * 0.009f).coerceIn(-0.018f, 0.018f)
            val desired = (hwGap * speedLead).coerceIn(0.985f, 1.075f)
            animatedLeadBridge.animateTo(
                targetValue = desired,
                animationSpec = spring(dampingRatio = 0.88f, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    AndroidView(
        factory = { ctx ->
            PreviewView(ctx).apply {
                layoutParams =
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                onPreviewViewReady(this)
            }
        },
        update = { pv ->
            if (hardwareFilterPaint != null) {
                pv.setLayerType(View.LAYER_TYPE_HARDWARE, hardwareFilterPaint)
            } else {
                pv.setLayerType(View.LAYER_TYPE_NONE, null)
            }
        },
        modifier =
            Modifier.fillMaxSize().graphicsLayer {
                val zs = zoomStateHolder.value
                val digitalExtensionScale =
                    if (!isFrontCamera && zs.zoomRatio > zs.hardwareMaxZoomRatio) {
                        (zs.zoomRatio / zs.hardwareMaxZoomRatio).coerceIn(1f, 6f)
                    } else {
                        1f
                    }
                val totalScale = lockCropScale * digitalExtensionScale * animatedLeadBridge.value
                rotationZ = animatedCounterRoll
                scaleX = totalScale
                scaleY = totalScale
            },
    )

    // Draw-phase only GPU Fluid Motion Zoom edge vignette during fast zoom sweeps
    Canvas(modifier = Modifier.fillMaxSize()) {
        val zs = zoomStateHolder.value
        val zoomSpeedNorm = (abs(zs.zoomVelocity) / 4.2f).coerceIn(0f, 1f)
        val motionVignetteAlpha = (zoomSpeedNorm * 0.22f).coerceIn(0f, 0.22f)
        if (motionVignetteAlpha > 0.01f) {
            drawRect(
                brush =
                    Brush.radialGradient(
                        0.0f to Color.Transparent,
                        0.62f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = motionVignetteAlpha),
                        center = center,
                        radius = size.maxDimension * 0.68f,
                    )
            )
        }
    }
}
