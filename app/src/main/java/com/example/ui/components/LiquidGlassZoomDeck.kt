package com.example.ui.components

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.R
import com.example.camera.ZoomControllerState
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.DrawerSection
import com.example.model.TimerDuration
import com.example.model.WhiteBalanceMode
import com.example.ui.formatShutterLabel
import com.example.ui.theme.CameraBlack
import com.example.ui.theme.CameraGlassBorder
import com.example.ui.theme.CameraTextMuted
import com.example.ui.theme.CameraTextPrimary
import com.example.ui.theme.CameraTextSecondary
import com.example.ui.theme.LocalAccentColor
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

private const val DEGREES_PER_OCTAVE = 22.0f
private val ZOOM_WHEEL_SAGITTA = 56.dp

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
                    (t == maxTenths && (maxTenths - 50) >= 5 && (maxTenths - 100) !in -4..4)
            add(ZoomWheelTick(ratio = t / 10f, isMajor = isMajor))
        }
    }
}

private enum class QuickProTab(val label: String) {
    ISO("ISO"),
    SHUTTER("Shutter"),
    FOCUS("Focus"),
    WB("WB"),
    EV("EV"),
}

@Composable
fun LiquidGlassZoomDeck(
    uiState: CameraUiState,
    zoomStateFlow: StateFlow<ZoomControllerState>,
    onZoomDragDelta: (Float, Float) -> Float,
    onZoomFling: (Float, Float) -> Unit,
    onZoomPresetSelected: (Float) -> Unit,
    onZoomDragStart: () -> Unit,
    onZoomDragEnd: () -> Unit,
    onWheelTouch: () -> Unit,
    onToggleDial: (Boolean) -> Unit,
    onSelectMode: (CameraMode) -> Unit,
    onManualIsoChange: (Int) -> Unit,
    onResetIsoAuto: () -> Unit,
    onManualShutterChange: (Long) -> Unit,
    onResetShutterAuto: () -> Unit,
    onManualFocusChange: (Float) -> Unit,
    onResetAutoFocus: () -> Unit,
    onSelectWhiteBalance: (WhiteBalanceMode) -> Unit,
    onExposureChange: (Int) -> Unit,
    onToggleRawCapture: () -> Unit,
    onResetAllManual: () -> Unit,
    onCinematicApertureChange: (Float) -> Unit,
    onQuickMenuToggle: () -> Unit,
    onShutterClick: () -> Unit,
    onFlipCamera: () -> Unit,
    onOpenGallery: () -> Unit,
    onTogglePauseRecording: () -> Unit,
    onCaptureVideoSnapshot: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val minZ = uiState.capabilities.minZoomRatio.coerceAtLeast(0.5f)
    val maxZ = uiState.capabilities.maxZoomRatio.coerceAtLeast(minZ + 0.5f)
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

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Dedicated Cinematic Mode Depth & Rack Focus Strip above the Zoom Deck
        AnimatedVisibility(
            visible =
                uiState.mode == CameraMode.CINEMATIC &&
                    !uiState.isRecording &&
                    uiState.drawerSection == DrawerSection.NONE,
            enter =
                expandVertically(
                    animationSpec =
                        spring(
                            dampingRatio = 0.88f,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                ) + fadeIn(tween(180)),
            exit =
                shrinkVertically(
                    animationSpec =
                        spring(
                            dampingRatio = 0.90f,
                            stiffness = Spring.StiffnessMedium,
                        )
                ) + fadeOut(tween(140)),
        ) {
            CinematicDepthControlsBar(
                aperture = uiState.portraitAperture,
                fpsLabel = uiState.videoResolution.fpsLabel,
                isFocusLocked = uiState.isFocusLocked,
                onApertureChange = onCinematicApertureChange,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        // Dedicated Pro Mode Quick Controls Strip positioned cleanly above the Zoom Deck
        AnimatedVisibility(
            visible =
                uiState.mode == CameraMode.PRO &&
                    !uiState.isRecording &&
                    uiState.drawerSection == DrawerSection.NONE,
            enter =
                expandVertically(
                    animationSpec =
                        spring(
                            dampingRatio = 0.88f,
                            stiffness = Spring.StiffnessMediumLow,
                        )
                ) + fadeIn(tween(180)),
            exit =
                shrinkVertically(
                    animationSpec =
                        spring(
                            dampingRatio = 0.90f,
                            stiffness = Spring.StiffnessMedium,
                        )
                ) + fadeOut(tween(140)),
        ) {
            ProQuickControlsBar(
                uiState = uiState,
                onManualIsoChange = onManualIsoChange,
                onResetIsoAuto = onResetIsoAuto,
                onManualShutterChange = onManualShutterChange,
                onResetShutterAuto = onResetShutterAuto,
                onManualFocusChange = onManualFocusChange,
                onResetAutoFocus = onResetAutoFocus,
                onSelectWhiteBalance = onSelectWhiteBalance,
                onExposureChange = onExposureChange,
                onToggleRawCapture = onToggleRawCapture,
                onResetAllManual = onResetAllManual,
                modifier = Modifier.padding(bottom = 10.dp),
            )
        }

        // Bottom Capture & Zoom Deck anchored cleanly to the bottom of the screen.
        // Dome backdrop spans full edge-to-edge width in drawBehind so sides never cut off vertically.
        Box(
            modifier =
                Modifier.fillMaxWidth().drawBehind {
                    val alpha = domeAlpha
                    if (alpha <= 0.01f) return@drawBehind

                    val domeW = size.width.coerceAtLeast(1f)
                    val topY = (headerHeightPx + 4.dp.toPx()).coerceAtMost(size.height * 0.45f)
                    val domeH = (size.height - topY).coerceAtLeast(1f)
                    val s = sagittaDp.toPx().coerceIn(8f, domeH * 0.48f)
                    val halfW = domeW / 2f
                    val radius = (halfW * halfW + s * s) / (2f * s)
                    val cx = halfW
                    val cy = topY + radius
                    val startAngle =
                        Math.toDegrees(atan2((s - radius).toDouble(), (-halfW).toDouble())).toFloat()
                    val endAngle =
                        Math.toDegrees(atan2((s - radius).toDouble(), (halfW).toDouble())).toFloat()
                    val sweep = endAngle - startAngle

                    val domePath =
                        Path().apply {
                            moveTo(0f, topY + s)
                            arcTo(
                                rect = Rect(cx - radius, topY, cx + radius, topY + 2f * radius),
                                startAngleDegrees = startAngle,
                                sweepAngleDegrees = sweep,
                                forceMoveTo = false,
                            )
                            lineTo(domeW, size.height)
                            lineTo(0f, size.height)
                            close()
                        }

                    clipPath(domePath) {
                        drawRect(
                            brush =
                                Brush.verticalGradient(
                                    0.0f to Color(0xB80E1218).copy(alpha = 0.72f * alpha),
                                    0.45f to Color(0xAA0C1016).copy(alpha = 0.66f * alpha),
                                    1.0f to Color(0xCC06080C).copy(alpha = 0.78f * alpha),
                                    startY = topY,
                                    endY = size.height,
                                ),
                            topLeft = Offset(0f, topY),
                            size = androidx.compose.ui.geometry.Size(domeW, domeH),
                        )
                        drawRect(
                            brush =
                                Brush.verticalGradient(
                                    0.0f to Color(0x2EFFFFFF).copy(alpha = 0.18f * alpha),
                                    0.22f to Color(0x0CFFFFFF).copy(alpha = 0.06f * alpha),
                                    0.78f to Color.Transparent,
                                    1.0f to Color(0x28020408).copy(alpha = 0.18f * alpha),
                                    startY = topY,
                                    endY = size.height,
                                ),
                            topLeft = Offset(0f, topY),
                            size = androidx.compose.ui.geometry.Size(domeW, domeH),
                        )
                    }

                    val rimPath =
                        Path().apply {
                            arcTo(
                                rect = Rect(cx - radius, topY, cx + radius, topY + 2f * radius),
                                startAngleDegrees = startAngle,
                                sweepAngleDegrees = sweep,
                                forceMoveTo = true,
                            )
                        }
                    drawPath(
                        path = rimPath,
                        brush =
                            Brush.horizontalGradient(
                                0.0f to Color(0x14FFFFFF).copy(alpha = 0.08f * alpha),
                                0.25f to Color(0x52FFFFFF).copy(alpha = 0.36f * alpha),
                                0.50f to Color(0x88FFFFFF).copy(alpha = 0.58f * alpha),
                                0.75f to Color(0x52FFFFFF).copy(alpha = 0.36f * alpha),
                                1.0f to Color(0x14FFFFFF).copy(alpha = 0.08f * alpha),
                                startX = 0f,
                                endX = domeW,
                            ),
                        style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ZoomControlDeckSection(
                    zoomStateFlow = zoomStateFlow,
                    zoomStops = uiState.zoomStops,
                    isExpanded = isExpanded,
                    minZ = minZ,
                    maxZ = maxZ,
                    onHeaderHeightChanged = { headerHeightPx = it },
                    onZoomDragDelta = onZoomDragDelta,
                    onZoomFling = onZoomFling,
                    onZoomPresetSelected = onZoomPresetSelected,
                    onZoomDragStart = onZoomDragStart,
                    onZoomDragEnd = onZoomDragEnd,
                    onWheelTouch = onWheelTouch,
                    onToggleDial = onToggleDial,
                )

                // Centered Liquid Glass Shutter Button (above Mode Row)
                Column(
                    modifier =
                        Modifier.fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(bottom = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 28.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (uiState.isRecording) {
                            Box(modifier = Modifier.align(Alignment.CenterStart)) {
                                LiquidGlassCircleButton(
                                    sizeDp = 42.dp,
                                    onClick = onTogglePauseRecording,
                                    testTag = "pause_recording_button",
                                ) {
                                    Icon(
                                        imageVector =
                                            if (uiState.isRecordingPaused) Icons.Rounded.PlayArrow
                                            else Icons.Rounded.Pause,
                                        contentDescription = stringResource(R.string.cd_video_pause),
                                        tint = CameraTextPrimary,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }

                        IosShutterButton(
                            isVideoMode = uiState.mode.isVideoMode,
                            isRecording = uiState.isRecording,
                            isCountdownActive = uiState.countdownRemaining > 0,
                            enabled = uiState.cameraAvailable && !uiState.isCapturing,
                            onClick = onShutterClick,
                        )

                        if (uiState.isRecording) {
                            Box(
                                modifier =
                                    Modifier.align(Alignment.CenterEnd)
                                        .size(48.dp)
                                        .liquidPressClickable(onClick = onCaptureVideoSnapshot)
                                        .testTag("video_snapshot_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier =
                                        Modifier.size(42.dp)
                                            .liquidGlassSurface(
                                                shape = CircleShape,
                                                cornerRadius = 21.dp,
                                                borderWidth = 1.4.dp,
                                                tintColor = Color(0x34FFFFFF),
                                            ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier.size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.radialGradient(
                                                        0.0f to Color(0xF5FFFFFF),
                                                        0.7f to Color(0xD8EEF3FA),
                                                        1.0f to Color(0xB8DCE4F0),
                                                    )
                                                )
                                    )
                                }
                            }
                        } else {
                            val menuOpen = uiState.drawerSection == DrawerSection.PRO_CONTROLS
                            val menuHasActive =
                                uiState.manualControls.hasAnyManualOverride ||
                                    uiState.rawCaptureEnabled ||
                                    uiState.timerDuration != TimerDuration.OFF ||
                                    uiState.exposureIndex != 0
                            val menuCd = stringResource(R.string.cd_settings_toggle)
                            Box(
                                modifier =
                                    Modifier.align(Alignment.CenterEnd)
                                        .size(48.dp)
                                        .liquidPressClickable(
                                            onClickLabel = menuCd,
                                            onClick = onQuickMenuToggle,
                                        )
                                        .semantics { contentDescription = menuCd }
                                        .testTag("pro_drawer_toggle"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier =
                                        Modifier.size(44.dp)
                                            .liquidGlassSurface(
                                                shape = CircleShape,
                                                cornerRadius = 22.dp,
                                                borderWidth = 1.15.dp,
                                                tintColor =
                                                    if (menuOpen) accent.copy(alpha = 0.24f)
                                                    else Color(0x34FFFFFF),
                                            )
                                            .then(
                                                if (menuOpen) {
                                                    Modifier.border(
                                                        1.2.dp,
                                                        accent.copy(alpha = 0.78f),
                                                        CircleShape,
                                                    )
                                                } else {
                                                    Modifier
                                                }
                                            ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    SixDotGridGlyph(
                                        color =
                                            if (menuOpen) accent
                                            else if (menuHasActive) accent.copy(alpha = 0.90f)
                                            else CameraTextPrimary
                                    )
                                }
                            }
                        }
                    }

                    if (!uiState.isRecording) {
                        Spacer(modifier = Modifier.height(10.dp))

                        // Bottom Row: [ Gallery ]  [ Compact Sliding Single-Mode Pill ]  [ Flip Camera ]
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            val latest = uiState.capturedItems.firstOrNull()
                            Box(
                                modifier =
                                    Modifier.size(48.dp)
                                        .liquidPressClickable(onClick = onOpenGallery)
                                        .testTag("gallery_thumbnail_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier =
                                        Modifier.size(42.dp)
                                            .liquidGlassSurface(
                                                shape = CircleShape,
                                                cornerRadius = 21.dp,
                                            ),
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
                                                        .size(15.dp)
                                                        .clip(CircleShape)
                                                        .background(CameraBlack.copy(alpha = 0.65f)),
                                                contentAlignment = Alignment.Center,
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Videocam,
                                                    contentDescription = null,
                                                    tint = CameraTextPrimary,
                                                    modifier = Modifier.size(9.dp),
                                                )
                                            }
                                        }
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.PhotoLibrary,
                                            contentDescription =
                                                stringResource(R.string.cd_gallery_preview),
                                            tint = CameraTextPrimary,
                                            modifier = Modifier.size(19.dp),
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                LiquidModeCarousel(
                                    selectedMode = uiState.mode,
                                    onSelectMode = onSelectMode,
                                    modifier = Modifier.width(128.dp),
                                )
                            }

                            val canFlip =
                                uiState.capabilities.hasFrontCamera &&
                                    uiState.capabilities.hasBackCamera
                            LiquidGlassCircleButton(
                                enabled = canFlip,
                                sizeDp = 42.dp,
                                onClick = {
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
                                    modifier = Modifier.size(21.dp).rotate(flipIconRotation),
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
private fun CinematicDepthControlsBar(
    aperture: Float,
    fpsLabel: String,
    isFocusLocked: Boolean,
    onApertureChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val clampedAperture = aperture.coerceIn(1.4f, 8.0f)

    Column(
        modifier =
            modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    cornerRadius = 22.dp,
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("cinematic_depth_bar"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = stringResource(R.string.label_cinematic_depth),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                )
                Text(
                    text = fpsLabel,
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = CameraTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 10.sp,
                    modifier =
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(Color(0x22FFFFFF))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text =
                        if (isFocusLocked) stringResource(R.string.label_portrait_focus_locked)
                        else stringResource(R.string.label_cinematic_rack),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = if (isFocusLocked) accent else CameraTextSecondary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                )
                Text(
                    text = String.format(Locale.US, "f/%.1f", clampedAperture),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    modifier =
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .background(accent.copy(alpha = 0.20f))
                            .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "f/1.4",
                style = MaterialTheme.typography.labelSmall,
                color = CameraTextMuted,
                fontSize = 9.sp,
            )
            Slider(
                value = clampedAperture,
                onValueChange = onApertureChange,
                valueRange = 1.4f..8.0f,
                colors =
                    SliderDefaults.colors(
                        thumbColor = accent,
                        activeTrackColor = accent,
                        inactiveTrackColor = CameraGlassBorder,
                    ),
                modifier =
                    Modifier.weight(1f)
                        .height(28.dp)
                        .semantics { contentDescription = "Cinematic aperture depth" }
                        .testTag("cinematic_aperture_slider"),
            )
            Text(
                text = "f/8.0",
                style = MaterialTheme.typography.labelSmall,
                color = CameraTextMuted,
                fontSize = 9.sp,
            )
        }
    }
}

@Composable
private fun ProQuickControlsBar(
    uiState: CameraUiState,
    onManualIsoChange: (Int) -> Unit,
    onResetIsoAuto: () -> Unit,
    onManualShutterChange: (Long) -> Unit,
    onResetShutterAuto: () -> Unit,
    onManualFocusChange: (Float) -> Unit,
    onResetAutoFocus: () -> Unit,
    onSelectWhiteBalance: (WhiteBalanceMode) -> Unit,
    onExposureChange: (Int) -> Unit,
    onToggleRawCapture: () -> Unit,
    onResetAllManual: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    val caps = uiState.capabilities
    val manual = uiState.manualControls
    var activeTab by remember { mutableStateOf(QuickProTab.ISO) }

    Column(
        modifier =
            modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .padding(horizontal = 14.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    cornerRadius = 22.dp,
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .testTag("pro_quick_controls_bar"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                QuickProTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val valueBadge =
                        when (tab) {
                            QuickProTab.ISO -> if (manual.isIsoAuto) "A" else "${manual.isoValue}"
                            QuickProTab.SHUTTER ->
                                if (manual.isShutterAuto) "A"
                                else formatShutterLabel(manual.shutterSpeedNs)
                            QuickProTab.FOCUS -> if (manual.isManualFocus) "MF" else "AF"
                            QuickProTab.WB -> manual.whiteBalance.label
                            QuickProTab.EV -> String.format(Locale.US, "%+.1f", uiState.exposureEv)
                        }
                    val hasOverride =
                        when (tab) {
                            QuickProTab.ISO -> !manual.isIsoAuto
                            QuickProTab.SHUTTER -> !manual.isShutterAuto
                            QuickProTab.FOCUS -> manual.isManualFocus
                            QuickProTab.WB -> manual.whiteBalance != WhiteBalanceMode.AUTO
                            QuickProTab.EV -> uiState.exposureIndex != 0
                        }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) accent.copy(alpha = 0.24f)
                                    else Color.Transparent
                                )
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            1.dp,
                                            accent.copy(alpha = 0.55f),
                                            RoundedCornerShape(12.dp),
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .liquidPressClickable { activeTab = tab }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                                .testTag("quick_pro_tab_${tab.name.lowercase()}"),
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                            fontSize = 10.sp,
                            color = if (selected || hasOverride) accent else CameraTextSecondary,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = valueBadge,
                            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                            fontSize = 9.sp,
                            color =
                                if (hasOverride) accent else CameraTextPrimary.copy(alpha = 0.88f),
                        )
                    }
                }

                if (caps.supportsRawCapture) {
                    Box(
                        modifier =
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (uiState.rawCaptureEnabled) accent.copy(alpha = 0.24f)
                                    else Color(0x1EFFFFFF)
                                )
                                .border(
                                    1.dp,
                                    if (uiState.rawCaptureEnabled) accent else Color(0x44FFFFFF),
                                    RoundedCornerShape(12.dp),
                                )
                                .liquidPressClickable(onClick = onToggleRawCapture)
                                .padding(horizontal = 9.dp, vertical = 6.dp)
                                .testTag("quick_pro_raw_toggle"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "RAW",
                            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.rawCaptureEnabled) accent else CameraTextPrimary,
                        )
                    }
                }
            }

            if (manual.hasAnyManualOverride || uiState.exposureIndex != 0) {
                Box(
                    modifier =
                        Modifier.clip(RoundedCornerShape(12.dp))
                            .background(Color(0x24FFFFFF))
                            .liquidPressClickable(onClick = onResetAllManual)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("quick_pro_reset"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_reset),
                        tint = CameraTextPrimary,
                        modifier = Modifier.size(14.dp),
                    )
                }
            }
        }

        when (activeTab) {
            QuickProTab.ISO -> {
                if (!caps.supportsManualSensor) {
                    Text(
                        text = stringResource(R.string.pro_manual_unsupported),
                        style = MaterialTheme.typography.labelSmall,
                        color = CameraTextMuted,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAutoBadge(
                            label = stringResource(R.string.pro_auto),
                            isAuto = manual.isIsoAuto,
                            accent = accent,
                            onClick = onResetIsoAuto,
                        )
                        Slider(
                            value =
                                manual.isoValue
                                    .toFloat()
                                    .coerceIn(caps.isoMin.toFloat(), caps.isoMax.toFloat()),
                            onValueChange = { onManualIsoChange(it.roundToInt()) },
                            valueRange =
                                caps.isoMin.toFloat()..caps.isoMax.toFloat()
                                    .coerceAtLeast(caps.isoMin + 100f),
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = CameraGlassBorder,
                                ),
                            modifier = Modifier.weight(1f).height(28.dp).testTag("quick_pro_iso_slider"),
                        )
                        Text(
                            text = if (manual.isIsoAuto) "AUTO" else "${manual.isoValue}",
                            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                            color = if (manual.isIsoAuto) CameraTextSecondary else accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            QuickProTab.SHUTTER -> {
                if (!caps.supportsManualSensor) {
                    Text(
                        text = stringResource(R.string.pro_manual_unsupported),
                        style = MaterialTheme.typography.labelSmall,
                        color = CameraTextMuted,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    val minLog = ln(caps.exposureTimeMinNs.toDouble().coerceAtLeast(1.0)).toFloat()
                    val maxLog =
                        ln(
                                caps.exposureTimeMaxNs
                                    .coerceAtMost(500_000_000L)
                                    .toDouble()
                                    .coerceAtLeast(caps.exposureTimeMinNs + 10_000.0)
                            )
                            .toFloat()
                    val curLog =
                        ln(manual.shutterSpeedNs.toDouble().coerceAtLeast(1.0))
                            .toFloat()
                            .coerceIn(minLog, maxLog)

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAutoBadge(
                            label = stringResource(R.string.pro_auto),
                            isAuto = manual.isShutterAuto,
                            accent = accent,
                            onClick = onResetShutterAuto,
                        )
                        Slider(
                            value = curLog,
                            onValueChange = { v -> onManualShutterChange(exp(v.toDouble()).toLong()) },
                            valueRange = minLog..maxLog,
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = CameraGlassBorder,
                                ),
                            modifier = Modifier.weight(1f).height(28.dp).testTag("quick_pro_shutter_slider"),
                        )
                        Text(
                            text =
                                if (manual.isShutterAuto) "AUTO"
                                else formatShutterLabel(manual.shutterSpeedNs),
                            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                            color = if (manual.isShutterAuto) CameraTextSecondary else accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            QuickProTab.FOCUS -> {
                if (caps.minFocusDistanceDiopters <= 0f) {
                    Text(
                        text = stringResource(R.string.pro_manual_unsupported),
                        style = MaterialTheme.typography.labelSmall,
                        color = CameraTextMuted,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAutoBadge(
                            label = stringResource(R.string.pro_af),
                            isAuto = !manual.isManualFocus,
                            accent = accent,
                            onClick = onResetAutoFocus,
                        )
                        Slider(
                            value =
                                manual.focusDistanceDiopters.coerceIn(
                                    0f,
                                    caps.minFocusDistanceDiopters,
                                ),
                            onValueChange = onManualFocusChange,
                            valueRange = 0f..caps.minFocusDistanceDiopters,
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = CameraGlassBorder,
                                ),
                            modifier = Modifier.weight(1f).height(28.dp).testTag("quick_pro_focus_slider"),
                        )
                        Text(
                            text =
                                if (!manual.isManualFocus) "AF"
                                else if (manual.focusDistanceDiopters < 0.25f) "∞"
                                else String.format(Locale.US, "%.1fD", manual.focusDistanceDiopters),
                            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                            color = if (!manual.isManualFocus) CameraTextSecondary else accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            QuickProTab.WB -> {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    caps.supportedWhiteBalances.forEach { wb ->
                        val active = manual.whiteBalance == wb
                        Box(
                            modifier =
                                Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (active) accent.copy(alpha = 0.24f) else Color(0x20FFFFFF)
                                    )
                                    .border(
                                        1.dp,
                                        if (active) accent else Color(0x44FFFFFF),
                                        RoundedCornerShape(12.dp),
                                    )
                                    .liquidPressClickable { onSelectWhiteBalance(wb) }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = wb.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) accent else CameraTextPrimary,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            )
                        }
                    }
                }
            }

            QuickProTab.EV -> {
                val minIdx = caps.exposureMinIndex
                val maxIdx = caps.exposureMaxIndex
                if (maxIdx > minIdx) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAutoBadge(
                            label = "0.0",
                            isAuto = uiState.exposureIndex == 0,
                            accent = accent,
                            onClick = { onExposureChange(0) },
                        )
                        Slider(
                            value = uiState.exposureIndex.toFloat(),
                            onValueChange = { onExposureChange(it.toInt()) },
                            valueRange = minIdx.toFloat()..maxIdx.toFloat(),
                            colors =
                                SliderDefaults.colors(
                                    thumbColor = accent,
                                    activeTrackColor = accent,
                                    inactiveTrackColor = CameraGlassBorder,
                                ),
                            modifier = Modifier.weight(1f).height(28.dp).testTag("quick_pro_ev_slider"),
                        )
                        Text(
                            text = String.format(Locale.US, "%+.1f EV", uiState.exposureEv),
                            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                            color = if (uiState.exposureIndex == 0) CameraTextSecondary else accent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAutoBadge(
    label: String,
    isAuto: Boolean,
    accent: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier.clip(RoundedCornerShape(10.dp))
                .background(if (isAuto) accent else Color(0x26FFFFFF))
                .border(
                    1.dp,
                    if (isAuto) accent else Color(0x55FFFFFF),
                    RoundedCornerShape(10.dp),
                )
                .liquidPressClickable(onClick = onClick)
                .padding(horizontal = 9.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (isAuto) CameraBlack else CameraTextPrimary,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun LiquidGlassCircleButton(
    onClick: () -> Unit,
    testTag: String,
    enabled: Boolean = true,
    sizeDp: Dp = 42.dp,
    content: @Composable () -> Unit,
) {
    val touchSize = if (sizeDp < 48.dp) 48.dp else sizeDp
    Box(
        modifier =
            Modifier.size(touchSize)
                .liquidPressClickable(enabled = enabled, onClick = onClick)
                .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier.size(sizeDp)
                    .liquidGlassSurface(shape = CircleShape, cornerRadius = sizeDp / 2),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun ZoomControlDeckSection(
    zoomStateFlow: StateFlow<ZoomControllerState>,
    zoomStops: List<Float>,
    isExpanded: Boolean,
    minZ: Float,
    maxZ: Float,
    onHeaderHeightChanged: (Int) -> Unit,
    onZoomDragDelta: (Float, Float) -> Float,
    onZoomFling: (Float, Float) -> Unit,
    onZoomPresetSelected: (Float) -> Unit,
    onZoomDragStart: () -> Unit,
    onZoomDragEnd: () -> Unit,
    onWheelTouch: () -> Unit,
    onToggleDial: (Boolean) -> Unit,
) {
    val accent = LocalAccentColor.current
    val density = LocalDensity.current
    var wheelWidthPx by remember { mutableIntStateOf(0) }
    val zoomStateHolder = zoomStateFlow.collectAsStateWithLifecycle()

    val pixelsPerOctave =
        remember(density, wheelWidthPx) {
            val effectiveW =
                if (wheelWidthPx > 0) wheelWidthPx.toFloat()
                else with(density) { 400.dp.toPx() }
            val halfW = effectiveW / 2f
            val s = with(density) { ZOOM_WHEEL_SAGITTA.toPx() }
            val radius = (halfW * halfW + s * s) / (2f * s)
            val minPx = with(density) { 88.dp.toPx() }
            val maxPx = with(density) { 142.dp.toPx() }
            (radius * Math.toRadians(DEGREES_PER_OCTAVE.toDouble())).toFloat().coerceIn(minPx, maxPx)
        }

    val currentPixelsPerOctave by rememberUpdatedState(pixelsPerOctave)
    val currentOnZoomDragStart by rememberUpdatedState(onZoomDragStart)
    val currentOnZoomDragDelta by rememberUpdatedState(onZoomDragDelta)
    val currentOnZoomDragEnd by rememberUpdatedState(onZoomDragEnd)
    val currentOnZoomFling by rememberUpdatedState(onZoomFling)

    // Unified low-slop horizontal drag + momentum fling surface across compact pill and curved arc wheel.
    // Keyed on Unit so mid-drag size expansion or 120Hz zoom updates never cancel the active gesture.
    Column(
        modifier =
            Modifier.fillMaxWidth().pointerInput(Unit) {
                val velocityTracker = VelocityTracker()
                val dragThresholdPx = 4.5.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    velocityTracker.resetTracking()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                    var dragStarted = false
                    var totalDx = 0f
                    var totalDy = 0f
                    var activePointerId = down.id

                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change =
                                event.changes.firstOrNull { it.id == activePointerId }
                                    ?: event.changes.firstOrNull { it.pressed }
                                    ?: break
                            activePointerId = change.id
                            if (!change.pressed) {
                                break
                            }
                            val delta = change.positionChange()
                            if (!dragStarted) {
                                totalDx += delta.x
                                totalDy += delta.y
                                if (abs(totalDx) >= dragThresholdPx &&
                                    abs(totalDx) >= abs(totalDy) * 0.85f
                                ) {
                                    dragStarted = true
                                    velocityTracker.resetTracking()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    currentOnZoomDragStart()
                                    change.consume()
                                    currentOnZoomDragDelta(totalDx, currentPixelsPerOctave)
                                }
                            } else if (abs(delta.x) > 0.01f) {
                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                change.consume()
                                currentOnZoomDragDelta(delta.x, currentPixelsPerOctave)
                            }
                        }
                    } finally {
                        if (dragStarted) {
                            val vx = velocityTracker.calculateVelocity().x
                            currentOnZoomDragEnd()
                            if (abs(vx) >= 95f) {
                                currentOnZoomFling(vx, currentPixelsPerOctave)
                            }
                        }
                    }
                }
            },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.onSizeChanged { onHeaderHeightChanged(it.height) },
            contentAlignment = Alignment.Center,
        ) {
            AnimatedContent(targetState = isExpanded, label = "zoomHeaderSwitch") { expanded ->
                if (expanded) {
                    ZoomApexReadout(
                        zoomStateHolder = zoomStateHolder,
                        accent = accent,
                        onCollapse = { onToggleDial(false) },
                    )
                } else {
                    CompactLiquidZoomPill(
                        zoomStateHolder = zoomStateHolder,
                        stops = zoomStops,
                        onZoomPresetSelected = onZoomPresetSelected,
                        onExpandFromActive = { onToggleDial(true) },
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(if (isExpanded) 4.dp else 10.dp))

        AnimatedVisibility(
            visible = isExpanded,
            enter =
                expandVertically(
                    expandFrom = Alignment.Top,
                    animationSpec =
                        spring(
                            dampingRatio = 0.88f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                ) + fadeIn(tween(150)),
            exit =
                shrinkVertically(
                    shrinkTowards = Alignment.Top,
                    animationSpec =
                        spring(
                            dampingRatio = 0.90f,
                            stiffness = Spring.StiffnessMedium,
                        ),
                ) + fadeOut(tween(120)),
        ) {
            CurvedZoomArcSlider(
                zoomStateHolder = zoomStateHolder,
                minZoom = minZ,
                maxZoom = maxZ,
                onTapZoomRatio = { targetRatio ->
                    onWheelTouch()
                    onZoomPresetSelected(targetRatio)
                },
                modifier =
                    Modifier.fillMaxWidth()
                        .height(88.dp)
                        .onSizeChanged { wheelWidthPx = it.width },
            )
        }
    }
}

@Composable
private fun ZoomApexReadout(
    zoomStateHolder: State<ZoomControllerState>,
    accent: Color,
    onCollapse: () -> Unit,
) {
    Box(
        modifier =
            Modifier.clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onCollapse)
                .padding(horizontal = 14.dp, vertical = 2.dp)
                .testTag("zoom_apex_readout"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${formatZoomLabel(zoomStateHolder.value.zoomRatio)}x",
            style = MaterialTheme.typography.titleMedium.copy(shadow = LiquidTextShadow),
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
    }
}

@Composable
private fun CompactLiquidZoomPill(
    zoomStateHolder: State<ZoomControllerState>,
    stops: List<Float>,
    onZoomPresetSelected: (Float) -> Unit,
    onExpandFromActive: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val zoomRatio = zoomStateHolder.value.zoomRatio

    Row(
        modifier =
            Modifier.liquidGlassSurface(
                    shape = RoundedCornerShape(22.dp),
                    cornerRadius = 22.dp,
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onExpandFromActive,
                )
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("zoom_lens_bar"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        stops.forEachIndexed { idx, stop ->
            val isSelected =
                stops.size == 1 ||
                    if (stop < 1f) {
                        zoomRatio <= 0.72f
                    } else {
                        abs(zoomRatio - stop) <= (stop * 0.14f).coerceAtLeast(0.25f)
                    }
            val pillScale by
                animateFloatAsState(
                    targetValue = if (isSelected) 1.05f else 0.96f,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessLow),
                    label = "compactZoomScale",
                )
            val label =
                if (isSelected) "${formatZoomLabel(zoomRatio)}x"
                else "${formatZoomLabel(stop)}x"

            Box(
                modifier =
                    Modifier.graphicsLayer {
                            scaleX = pillScale
                            scaleY = pillScale
                        }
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
                        .liquidPressClickable {
                            if (isSelected) onExpandFromActive() else onZoomPresetSelected(stop)
                        }
                        .padding(horizontal = if (isSelected) 12.dp else 10.dp)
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
    zoomStateHolder: State<ZoomControllerState>,
    minZoom: Float,
    maxZoom: Float,
    onTapZoomRatio: (Float) -> Unit,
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
                color = android.graphics.Color.argb(180, 225, 228, 232)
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
                if (minZoom <= 0.72f) {
                    add(ZoomArcLabel(0.5f, "0.5", "13 mm"))
                }
                add(ZoomArcLabel(1f, "1", "26 mm"))
                if (maxZoom >= 2f) {
                    add(ZoomArcLabel(2f, "2", "52 mm"))
                }
                if (maxZoom >= 5f) {
                    add(ZoomArcLabel(5f, "5", "120 mm"))
                }
                when {
                    maxZoom >= 10f -> {
                        add(ZoomArcLabel(10f, "10", null))
                        if (maxZoom >= 15f) add(ZoomArcLabel(15f, "15", null))
                        if (maxZoom >= 20f) add(ZoomArcLabel(20f, "20", null))
                    }
                    maxZoom > 2.3f && maxZoom < 4.9f -> {
                        add(ZoomArcLabel(maxZoom, formatZoomLabel(maxZoom), null))
                    }
                }
            }
        }

    val currentMinZoom by rememberUpdatedState(minZoom)
    val currentMaxZoom by rememberUpdatedState(maxZoom)
    val currentArcLabels by rememberUpdatedState(arcLabels)
    val currentOnTapZoomRatio by rememberUpdatedState(onTapZoomRatio)

    Box(
        modifier =
            modifier
                .semantics { contentDescription = wheelCd }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val sagitta = ZOOM_WHEEL_SAGITTA.toPx()
                        val halfW = w / 2f
                        val radius = (halfW * halfW + sagitta * sagitta) / (2f * sagitta)
                        val cx = halfW
                        val cy = radius
                        val tapAngleDeg =
                            Math.toDegrees(
                                atan2((offset.x - cx).toDouble(), (cy - offset.y).toDouble())
                            ).toFloat()
                        val liveZoom = zoomStateHolder.value.zoomRatio
                        val minZ = currentMinZoom
                        val maxZ = currentMaxZoom
                        val labels = currentArcLabels
                        val curOctave = ln(liveZoom.coerceAtLeast(0.1f)) / ln(2f)
                        val tappedOctave = curOctave + (tapAngleDeg / DEGREES_PER_OCTAVE)
                        val tappedRatio = exp(tappedOctave * ln(2f)).coerceIn(minZ, maxZ)

                        val nearestLabel =
                            labels.minByOrNull { label ->
                                val labelOct = ln(label.ratio) / ln(2f)
                                val labelAngle = (labelOct - curOctave) * DEGREES_PER_OCTAVE
                                abs(labelAngle - tapAngleDeg)
                            }
                        val target =
                            if (nearestLabel != null) {
                                val labelOct = ln(nearestLabel.ratio) / ln(2f)
                                val labelAngle = (labelOct - curOctave) * DEGREES_PER_OCTAVE
                                if (abs(labelAngle - tapAngleDeg) <= 7.5f) nearestLabel.ratio
                                else tappedRatio
                            } else {
                                tappedRatio
                            }
                        currentOnTapZoomRatio(target)
                    }
                }
                .testTag("zoom_curved_wheel")
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val sagitta = ZOOM_WHEEL_SAGITTA.toPx()
            val halfW = w / 2f
            val radius = (halfW * halfW + sagitta * sagitta) / (2f * sagitta)
            val cx = halfW
            val cy = radius
            val maxVisibleAngle =
                (Math.toDegrees(atan2(halfW.toDouble(), (radius - sagitta).toDouble())).toFloat() -
                    1.5f)
                    .coerceAtLeast(18f)

            val currentOctave = ln(zoomStateHolder.value.zoomRatio.coerceAtLeast(0.1f)) / ln(2f)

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
                            mmPaint.alpha = (195 * edgeAlpha).toInt()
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

            drawLine(
                color = accent,
                start = Offset(cx, 1.5.dp.toPx()),
                end = Offset(cx, 15.5.dp.toPx()),
                strokeWidth = 2.5.dp.toPx(),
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
    val scope = rememberCoroutineScope()
    val modes = CameraMode.entries
    val selectedIdx = selectedMode.ordinal.coerceIn(0, modes.lastIndex)

    // Compact single-slot pill: shows 1 active mode centered (PHOTO default);
    // sliding horizontally scrolls smoothly & auto-selects the arrived mode,
    // and tapping left/right chevrons steps to adjacent modes.
    BoxWithConstraints(
        modifier =
            modifier
                .height(36.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(18.dp),
                    cornerRadius = 18.dp,
                )
                .padding(horizontal = 3.dp, vertical = 3.dp)
                .testTag("camera_mode_carousel"),
        contentAlignment = Alignment.Center,
    ) {
        val slotWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val maxScrollPx = modes.lastIndex.toFloat() * slotWidthPx

        val scrollAnim = remember { Animatable(selectedIdx * slotWidthPx) }
        var lastSlotWidthPx by remember { mutableFloatStateOf(0f) }
        var isDragging by remember { mutableStateOf(false) }

        val currentSlotWidthPx by rememberUpdatedState(slotWidthPx)
        val currentSelectedIdx by rememberUpdatedState(selectedIdx)
        val currentSelectedMode by rememberUpdatedState(selectedMode)
        val currentOnSelectMode by rememberUpdatedState(onSelectMode)

        LaunchedEffect(selectedIdx, slotWidthPx, isDragging) {
            if (isDragging) return@LaunchedEffect
            val targetPx = (selectedIdx * slotWidthPx).coerceIn(0f, maxScrollPx)
            if (lastSlotWidthPx <= 0f || abs(lastSlotWidthPx - slotWidthPx) > 1f) {
                lastSlotWidthPx = slotWidthPx
                scrollAnim.snapTo(targetPx)
            } else {
                scrollAnim.animateTo(
                    targetValue = targetPx,
                    animationSpec =
                        spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                )
            }
        }

        val settleAndAutoSelect: (Float) -> Unit = { netDrag ->
            val sw = currentSlotWidthPx.coerceAtLeast(1f)
            val limit = modes.lastIndex.toFloat() * sw
            val rawIndex = scrollAnim.value / sw
            val snapIdx =
                when {
                    netDrag < -sw * 0.14f ->
                        floor(rawIndex + 0.86f).toInt().coerceIn(0, modes.lastIndex)
                    netDrag > sw * 0.14f ->
                        ceil(rawIndex - 0.86f).toInt().coerceIn(0, modes.lastIndex)
                    else -> rawIndex.roundToInt().coerceIn(0, modes.lastIndex)
                }
            val nextMode = modes[snapIdx]
            if (nextMode != currentSelectedMode) {
                currentOnSelectMode(nextMode)
            }
            scope.launch {
                scrollAnim.animateTo(
                    targetValue = (snapIdx * sw).coerceIn(0f, limit),
                    animationSpec =
                        spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                )
                isDragging = false
            }
        }

        val liveCenterIdx =
            if (isDragging) {
                (scrollAnim.value / slotWidthPx.coerceAtLeast(1f))
                    .roundToInt()
                    .coerceIn(0, modes.lastIndex)
            } else {
                selectedIdx
            }

        Box(
            modifier =
                Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(15.dp))
                    .pointerInput(Unit) {
                        var netDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = {
                                isDragging = true
                                netDrag = 0f
                            },
                            onHorizontalDrag = { _, dragAmount ->
                                netDrag += dragAmount
                                val limit = modes.lastIndex.toFloat() * currentSlotWidthPx
                                val next = (scrollAnim.value - dragAmount).coerceIn(0f, limit)
                                scope.launch { scrollAnim.snapTo(next) }
                            },
                            onDragCancel = { settleAndAutoSelect(0f) },
                            onDragEnd = { settleAndAutoSelect(netDrag) },
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val width = size.width.toFloat().coerceAtLeast(1f)
                            val targetIdx =
                                when {
                                    offset.x < width * 0.36f && currentSelectedIdx > 0 ->
                                        currentSelectedIdx - 1
                                    offset.x > width * 0.64f && currentSelectedIdx < modes.lastIndex ->
                                        currentSelectedIdx + 1
                                    else -> currentSelectedIdx
                                }
                            if (targetIdx != currentSelectedIdx) {
                                currentOnSelectMode(modes[targetIdx])
                            }
                        }
                    },
            contentAlignment = Alignment.Center,
        ) {
            // Active liquid glass inner ring around the centered slot
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(15.dp))
                        .background(
                            Brush.verticalGradient(
                                0.0f to accent.copy(alpha = 0.28f),
                                0.55f to accent.copy(alpha = 0.16f),
                                1.0f to accent.copy(alpha = 0.22f),
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush =
                                Brush.linearGradient(
                                    0.0f to accent.copy(alpha = 0.85f),
                                    0.5f to accent.copy(alpha = 0.42f),
                                    1.0f to Color.White.copy(alpha = 0.55f),
                                ),
                            shape = RoundedCornerShape(15.dp),
                        )
            )

            // Each mode label translates smoothly across the centered viewport without requiredWidth centering offset bugs
            modes.forEachIndexed { idx, mode ->
                val active = idx == liveCenterIdx
                val textColor by
                    animateColorAsState(
                        targetValue = if (active) accent else CameraTextPrimary,
                        animationSpec = tween(140),
                        label = "modeTextColor",
                    )
                val labelText = stringResource(mode.labelRes)
                Box(
                    modifier =
                        Modifier.fillMaxSize()
                            .graphicsLayer {
                                val tx = idx * slotWidthPx - scrollAnim.value
                                translationX = tx
                                val dist = abs(tx / slotWidthPx.coerceAtLeast(1f))
                                alpha = (1f - dist * 0.92f).coerceIn(0f, 1f)
                            }
                            .testTag("mode_tab_${mode.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelText,
                        style =
                            MaterialTheme.typography.labelMedium.copy(
                                shadow = LiquidTextShadow
                            ),
                        fontSize = 11.5.sp,
                        letterSpacing = 0.4.sp,
                        maxLines = 1,
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            // Subtle left/right slide indicators
            if (liveCenterIdx > 0) {
                Text(
                    text = "‹",
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    fontSize = 12.sp,
                    color = CameraTextPrimary.copy(alpha = 0.58f),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterStart).padding(start = 7.dp),
                )
            }
            if (liveCenterIdx < modes.lastIndex) {
                Text(
                    text = "›",
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    fontSize = 12.sp,
                    color = CameraTextPrimary.copy(alpha = 0.58f),
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 7.dp),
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
            targetValue = if (isPressed && enabled) 0.91f else 1f,
            animationSpec = spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium),
            label = "shutterOuterScale",
        )

    val coreSize by
        animateDpAsState(
            targetValue =
                when {
                    isRecording -> 26.dp
                    isPressed && enabled -> 45.dp
                    else -> 52.dp
                },
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "shutterCoreSize",
        )

    val coreCorner by
        animateDpAsState(
            targetValue = if (isRecording) 8.dp else 28.dp,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
            label = "shutterCoreCorner",
        )

    val pressGlowAlpha by
        animateFloatAsState(
            targetValue = if (isPressed && enabled) 0.58f else 0.24f,
            animationSpec = tween(140),
            label = "shutterGlowAlpha",
        )

    val coreBrush =
        when {
            !enabled ->
                Brush.radialGradient(
                    0.0f to Color(0x889BA3B0),
                    1.0f to Color(0x555E6470),
                )
            isCountdownActive ->
                Brush.radialGradient(
                    0.0f to Color(0xFFFFF5D4),
                    0.45f to accent,
                    1.0f to accent.copy(alpha = 0.88f),
                )
            isVideoMode ->
                Brush.radialGradient(
                    0.0f to Color(0xFFFF726A),
                    0.56f to Color(0xFFEA2828),
                    1.0f to Color(0xFFB41212),
                )
            else ->
                Brush.radialGradient(
                    0.0f to Color(0xF8FFFFFF),
                    0.62f to Color(0xDCF0F5FD),
                    1.0f to Color(0xB4D3DFEF),
                )
        }

    val coreBorderBrush =
        when {
            isVideoMode ->
                Brush.linearGradient(
                    0.0f to Color(0xEEFFC4BE),
                    0.5f to Color(0x66FF4E45),
                    1.0f to Color(0xBBFF9A92),
                )
            isCountdownActive ->
                Brush.linearGradient(
                    0.0f to Color(0xEEFFFFFF),
                    0.5f to accent.copy(alpha = 0.55f),
                    1.0f to Color(0xBBFFF3D0),
                )
            else ->
                Brush.linearGradient(
                    0.0f to Color(0xF5FFFFFF),
                    0.35f to Color(0x88DCEEFF),
                    0.7f to Color(0x36FFFFFF),
                    1.0f to Color(0xBBFFF4DC),
                )
        }

    val outerRimBrush =
        Brush.linearGradient(
            0.0f to Color(0xE8FFFFFF),
            0.28f to Color(0x64DCEEFF),
            0.62f to Color(0x32FFFFFF),
            1.0f to Color(0xBAFFF2D8),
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
                .graphicsLayer {
                    scaleX = outerScale
                    scaleY = outerScale
                }
                .size(70.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        0.0f to Color(0x28FFFFFF),
                        0.68f to Color(0x16DCEEFF),
                        1.0f to Color(0x400A0D14),
                    )
                )
                .border(width = 2.dp, brush = outerRimBrush, shape = CircleShape)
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
        // Specular refractive optical glass bezel & inner ring highlights
        Canvas(modifier = Modifier.fillMaxSize()) {
            val insetPx = 5.dp.toPx()
            drawCircle(
                brush =
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = pressGlowAlpha),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.22f),
                    ),
                radius = (size.minDimension / 2f) - insetPx,
                style = Stroke(width = 1.6.dp.toPx()),
            )
        }

        // Inner Liquid Glass Dome / Recording Stop Core
        val coreShape = RoundedCornerShape(coreCorner)
        Box(
            modifier =
                Modifier.size(coreSize)
                    .clip(coreShape)
                    .background(brush = coreBrush)
                    .border(width = 1.3.dp, brush = coreBorderBrush, shape = coreShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                0.0f to Color(0x6EFFFFFF),
                                0.36f to Color(0x1AFFFFFF),
                                0.72f to Color.Transparent,
                                1.0f to Color(0x22000000),
                            )
                        )
            )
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
