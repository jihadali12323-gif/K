package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.DrawerSection
import com.example.model.FlashMode
import com.example.model.TimerDuration
import com.example.model.VideoStabilizationMode
import com.example.ui.theme.CameraBlack
import com.example.ui.theme.CameraGlass
import com.example.ui.theme.CameraRed
import com.example.ui.theme.CameraTextPrimary
import com.example.ui.theme.CameraTextSecondary
import com.example.ui.theme.LocalAccentColor
import java.util.Locale

@Composable
fun TopControlBar(
    uiState: CameraUiState,
    onFlashClick: () -> Unit,
    onToggleHdr: () -> Unit,
    onLivePhotoToggle: () -> Unit,
    onFormatBadgeClick: () -> Unit,
    onStabilizationClick: () -> Unit,
    onColorStylesToggle: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x66000000),
                        0.72f to Color(0x22000000),
                        1.0f to Color.Transparent,
                    )
                )
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .height(54.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedContent(targetState = uiState.isRecording, label = "topRecordingState") {
            recording ->
            if (recording) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        modifier =
                            Modifier.liquidGlassSurface(
                                shape = RoundedCornerShape(20.dp),
                                cornerRadius = 20.dp,
                            )
                    ) {
                        FlashIconButton(flashMode = uiState.flashMode, onClick = onFlashClick)
                    }

                    val secondsTotal = (uiState.recordingElapsedMs / 1000L).toInt()
                    val mins = secondsTotal / 60
                    val secs = secondsTotal % 60
                    val formattedTime = String.format(Locale.US, "%02d:%02d", mins, secs)

                    Box(
                        modifier =
                            Modifier.liquidGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    cornerRadius = 18.dp,
                                    tintColor =
                                        if (uiState.isRecordingPaused) LiquidGlassBackdropTint
                                        else CameraRed.copy(alpha = 0.45f),
                                )
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                                .testTag("recording_timer_pill")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier =
                                    Modifier.size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (uiState.isRecordingPaused) accent
                                            else CameraTextPrimary
                                        )
                            )
                            Text(
                                text = formattedTime,
                                style = MaterialTheme.typography.labelLarge,
                                color = CameraTextPrimary,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(44.dp))
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                ) {
                    // Settings Screen button
                    Box(
                        modifier =
                            Modifier.minimumInteractiveComponentSize()
                                .size(40.dp)
                                .liquidGlassSurface(shape = CircleShape, cornerRadius = 20.dp)
                                .liquidPressClickable(onClick = onOpenSettings)
                                .testTag("open_settings_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = stringResource(R.string.cd_open_settings),
                            tint = CameraTextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    FormatResolutionPill(
                        uiState = uiState,
                        onClick = onFormatBadgeClick,
                    )

                    if (uiState.mode == CameraMode.PHOTO) {
                        LivePhotoToggleButton(
                            enabled = uiState.isLivePhotoEnabled && !uiState.rawCaptureEnabled,
                            onClick = onLivePhotoToggle,
                        )
                    }

                    if (!uiState.mode.isVideoMode) {
                        HdrPillButton(
                            enabled = uiState.hdrEnabled,
                            onClick = onToggleHdr,
                        )
                    }

                    if (uiState.mode.isVideoMode) {
                        StabilizationPillButton(
                            mode = uiState.stabilizationMode,
                            onClick = onStabilizationClick,
                        )
                    }

                    val colorActive =
                        uiState.drawerSection == DrawerSection.COLOR_STYLES ||
                            uiState.hasCustomColorStyle
                    Box(
                        modifier =
                            Modifier.minimumInteractiveComponentSize()
                                .size(40.dp)
                                .liquidGlassSurface(
                                    shape = CircleShape,
                                    cornerRadius = 20.dp,
                                    tintColor =
                                        if (uiState.drawerSection == DrawerSection.COLOR_STYLES)
                                            accent.copy(alpha = 0.22f)
                                        else LiquidGlassBackdropTint,
                                )
                                .liquidPressClickable(onClick = onColorStylesToggle)
                                .testTag("color_styles_toggle_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = stringResource(R.string.cd_filter_toggle),
                            tint = if (colorActive) accent else CameraTextPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePhotoToggleButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val liveCd = stringResource(R.string.cd_live_photo_toggle)
    val iconColor by
        animateColorAsState(
            targetValue = if (enabled) accent else CameraTextPrimary.copy(alpha = 0.85f),
            label = "livePhotoColor",
        )

    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .size(40.dp)
                .liquidGlassSurface(
                    shape = CircleShape,
                    cornerRadius = 20.dp,
                    tintColor =
                        if (enabled) accent.copy(alpha = 0.24f) else LiquidGlassBackdropTint,
                )
                .then(
                    if (enabled) {
                        Modifier.border(
                            width = 1.dp,
                            color = accent.copy(alpha = 0.72f),
                            shape = CircleShape,
                        )
                    } else {
                        Modifier
                    }
                )
                .liquidPressClickable(onClick = onClick)
                .semantics { contentDescription = liveCd }
                .testTag("live_photo_toggle_button"),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(21.dp)) {
            val c = center
            val outerR = size.minDimension * 0.44f
            val midR = size.minDimension * 0.27f
            val innerR = size.minDimension * 0.11f

            // Outer dashed halo ring
            val dashEffect =
                androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                    floatArrayOf(2.4.dp.toPx(), 2.2.dp.toPx()),
                    0f,
                )
            drawCircle(
                color = iconColor,
                radius = outerR,
                center = c,
                style =
                    androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 1.35.dp.toPx(),
                        pathEffect = dashEffect,
                    ),
            )
            // Middle solid ring
            drawCircle(
                color = iconColor,
                radius = midR,
                center = c,
                style =
                    androidx.compose.ui.graphics.drawscope.Stroke(
                        width = 1.3.dp.toPx(),
                    ),
            )
            // Inner focal dot
            drawCircle(
                color = iconColor,
                radius = innerR,
                center = c,
            )
            // Diagonal slash when OFF
            if (!enabled) {
                drawLine(
                    color = iconColor.copy(alpha = 0.88f),
                    start = Offset(size.width * 0.14f, size.height * 0.86f),
                    end = Offset(size.width * 0.86f, size.height * 0.14f),
                    strokeWidth = 1.4.dp.toPx(),
                    cap = androidx.compose.ui.graphics.StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
private fun HdrPillButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val hdrCd = stringResource(R.string.cd_hdr_toggle)
    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .height(40.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    cornerRadius = 20.dp,
                    tintColor =
                        if (enabled) accent.copy(alpha = 0.24f) else LiquidGlassBackdropTint,
                )
                .then(
                    if (enabled) {
                        Modifier.border(
                            width = 1.dp,
                            color = accent.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(20.dp),
                        )
                    } else {
                        Modifier
                    }
                )
                .liquidPressClickable(onClick = onClick)
                .padding(horizontal = 11.dp)
                .semantics { contentDescription = hdrCd }
                .testTag("hdr_toggle_button"),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.label_hdr),
            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            color = if (enabled) accent else CameraTextPrimary.copy(alpha = 0.78f),
        )
    }
}

@Composable
private fun StabilizationPillButton(
    mode: VideoStabilizationMode,
    onClick: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val active = mode != VideoStabilizationMode.OFF
    val tint = if (active) accent else CameraTextPrimary
    val label =
        when (mode) {
            VideoStabilizationMode.OFF -> null
            VideoStabilizationMode.OIS -> "OIS"
            VideoStabilizationMode.STEADY -> "EIS"
            VideoStabilizationMode.GYRO -> "GYRO"
        }
    Row(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .height(40.dp)
                .liquidGlassSurface(
                    shape = RoundedCornerShape(20.dp),
                    cornerRadius = 20.dp,
                    tintColor =
                        if (mode == VideoStabilizationMode.GYRO) accent.copy(alpha = 0.22f)
                        else LiquidGlassBackdropTint,
                )
                .then(
                    if (active) {
                        Modifier.border(
                            width = 1.dp,
                            color = accent.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(20.dp),
                        )
                    } else {
                        Modifier
                    }
                )
                .liquidPressClickable(onClick = onClick)
                .padding(horizontal = if (label != null) 11.dp else 10.dp)
                .testTag("stabilization_toggle_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector =
                if (mode == VideoStabilizationMode.GYRO) Icons.Rounded.Lock
                else Icons.Rounded.ScreenRotation,
            contentDescription = stringResource(R.string.cd_stabilization_toggle),
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
        }
    }
}

@Composable
private fun FlashIconButton(
    flashMode: FlashMode,
    onClick: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val flashColor by
        animateColorAsState(
            targetValue =
                when (flashMode) {
                    FlashMode.ON -> accent
                    FlashMode.AUTO -> CameraTextPrimary
                    FlashMode.OFF -> CameraTextPrimary.copy(alpha = 0.85f)
                },
            label = "flashTint",
        )
    val flashIcon =
        when (flashMode) {
            FlashMode.OFF -> Icons.Rounded.FlashOff
            FlashMode.AUTO -> Icons.Rounded.FlashAuto
            FlashMode.ON -> Icons.Rounded.FlashOn
        }

    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .size(36.dp)
                .clip(CircleShape)
                .liquidPressClickable(onClick = onClick)
                .testTag("flash_toggle_button"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = flashIcon,
            contentDescription = stringResource(R.string.cd_flash_toggle),
            tint = flashColor,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun FormatResolutionPill(
    uiState: CameraUiState,
    onClick: () -> Unit,
) {
    val accent = LocalAccentColor.current
    val formatCd = stringResource(R.string.cd_format_toggle)
    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .height(40.dp)
                .liquidGlassSurface(shape = RoundedCornerShape(20.dp), cornerRadius = 20.dp)
                .liquidPressClickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 4.dp)
                .semantics { contentDescription = formatCd }
                .testTag("format_badge_button"),
        contentAlignment = Alignment.Center,
    ) {
        if (uiState.mode.isVideoMode) {
            val res = uiState.videoResolution
            val fps = res.fpsLabel
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = res.resLabel,
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = CameraTextPrimary,
                )
                Box(
                    modifier =
                        Modifier.clip(RoundedCornerShape(4.dp))
                            .background(CameraTextPrimary)
                            .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = fps,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CameraBlack,
                    )
                }
            }
        } else {
            val badgeText =
                if (uiState.rawCaptureEnabled && uiState.capabilities.supportsRawCapture) {
                    "RAW"
                } else {
                    uiState.effectiveAspectRatio.label
                }
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color =
                    if (uiState.rawCaptureEnabled && uiState.capabilities.supportsRawCapture) accent
                    else CameraTextPrimary,
            )
        }
    }
}

@Composable
internal fun SixDotGridGlyph(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(21.dp)) {
        val colStep = size.width / 3.1f
        val rowStep = size.height / 3.1f
        val startX = (size.width - colStep * 2f) / 2f
        val startY = (size.height - rowStep) / 2f
        val dotRadius = 2.1.dp.toPx()
        for (row in 0..1) {
            for (col in 0..2) {
                drawCircle(
                    color = color,
                    radius = dotRadius,
                    center =
                        Offset(
                            x = startX + col * colStep,
                            y = startY + row * rowStep,
                        ),
                )
            }
        }
    }
}
