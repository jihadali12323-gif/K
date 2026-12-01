package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashAuto
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOff
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.RawOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.model.AspectRatioOption
import com.example.model.CameraLensOption
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.DrawerSection
import com.example.model.FlashMode
import com.example.model.PhotoResolutionOption
import com.example.model.TimerDuration
import com.example.model.VideoBitrateOption
import com.example.model.VideoResolutionOption
import com.example.model.VideoStabilizationMode
import com.example.model.WhiteBalanceMode
import com.example.ui.formatShutterLabel
import com.example.ui.theme.CameraBlack
import com.example.ui.theme.CameraGlassBorder
import com.example.ui.theme.CameraTextMuted
import com.example.ui.theme.CameraTextPrimary
import com.example.ui.theme.CameraTextSecondary
import com.example.ui.theme.LocalAccentColor
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

private enum class MenuSubView {
    GRID,
    EIS,
    EXPOSURE,
    GLASS,
    TOOLS,
    ABOUT,
}

private enum class ProManualTab(val label: String) {
    ISO("ISO"),
    SHUTTER("Shutter"),
    FOCUS("Focus"),
    WB("WB"),
    EV("EV"),
}

@Composable
fun ProDrawerTray(
    uiState: CameraUiState,
    onFlashClick: () -> Unit,
    onStabilizationClick: () -> Unit,
    onAspectRatioClick: () -> Unit,
    onCycleQuality: () -> Unit,
    onToggleGrid: () -> Unit,
    onTimerClick: () -> Unit,
    onToggleLevel: () -> Unit,
    onOpenColorStyles: () -> Unit,
    onUpdateGlassStyle: (blurLevel: Float, liquidLevel: Float) -> Unit,
    onToggleCinematicMode: () -> Unit,
    onToggleHdr: () -> Unit,
    onToggleRawCapture: () -> Unit,
    onSelectLens: (CameraLensOption) -> Unit,
    onSelectPhotoResolution: (PhotoResolutionOption) -> Unit,
    onSelectVideoResolution: (VideoResolutionOption) -> Unit,
    onSelectVideoBitrate: (VideoBitrateOption) -> Unit,
    onSelectStabilization: (VideoStabilizationMode) -> Unit,
    onManualIsoChange: (Int) -> Unit,
    onResetIsoAuto: () -> Unit,
    onManualShutterChange: (Long) -> Unit,
    onResetShutterAuto: () -> Unit,
    onManualFocusChange: (Float) -> Unit,
    onResetAutoFocus: () -> Unit,
    onSelectWhiteBalance: (WhiteBalanceMode) -> Unit,
    onExposureChange: (Int) -> Unit,
    onResetAllManual: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = LocalAccentColor.current
    var subView by remember { mutableStateOf(MenuSubView.GRID) }

    val isVisible = uiState.drawerSection == DrawerSection.PRO_CONTROLS && !uiState.isRecording
    LaunchedEffect(isVisible) {
        if (!isVisible) {
            subView = MenuSubView.GRID
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        enter =
            fadeIn(tween(170)) +
                scaleIn(
                    initialScale = 0.92f,
                    animationSpec =
                        spring(
                            dampingRatio = 0.84f,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                ),
        exit = fadeOut(tween(130)) + scaleOut(targetScale = 0.94f, animationSpec = tween(130)),
        modifier = modifier,
    ) {
        CinematicGlassPanel(
            shape = RoundedCornerShape(30.dp),
            cornerRadius = 30.dp,
            blurRadius = 24.dp,
            tintColor = Color(0x8814171E),
            modifier =
                Modifier.padding(horizontal = 20.dp)
                    .widthIn(max = 368.dp)
                    .fillMaxWidth()
                    .testTag("pro_drawer_tray"),
        ) {
            Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                val closeCd = stringResource(R.string.cd_close_drawer)
                Box(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clickable(onClick = onClose)
                            .semantics { contentDescription = closeCd }
                            .padding(top = 10.dp, bottom = 2.dp)
                            .testTag("pro_drawer_close_handle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier =
                            Modifier.size(width = 38.dp, height = 4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0x5CFFFFFF))
                    )
                }

                AnimatedContent(
                    targetState = subView,
                    transitionSpec = {
                        (fadeIn(tween(170)) + scaleIn(initialScale = 0.96f)) togetherWith
                            fadeOut(tween(120))
                    },
                    label = "quickMenuSubView",
                ) { currentSubView ->
                when (currentSubView) {
                    MenuSubView.GRID -> {
                        QuickMenu3x4Grid(
                            uiState = uiState,
                            accent = accent,
                            onFlashClick = onFlashClick,
                            onOpenEisMenu = { subView = MenuSubView.EIS },
                            onAspectRatioClick = onAspectRatioClick,
                            onCycleQuality = onCycleQuality,
                            onOpenExposureMenu = { subView = MenuSubView.EXPOSURE },
                            onToggleGrid = onToggleGrid,
                            onTimerClick = onTimerClick,
                            onToggleLevel = onToggleLevel,
                            onOpenGlassMenu = { subView = MenuSubView.GLASS },
                            onOpenTools = { subView = MenuSubView.TOOLS },
                            onToggleCinematicMode = onToggleCinematicMode,
                            onOpenAbout = { subView = MenuSubView.ABOUT },
                        )
                    }

                    MenuSubView.EIS -> {
                        EisSubPanel(
                            uiState = uiState,
                            accent = accent,
                            onBack = { subView = MenuSubView.GRID },
                            onSelectStabilization = onSelectStabilization,
                        )
                    }

                    MenuSubView.EXPOSURE -> {
                        ExposureSubPanel(
                            uiState = uiState,
                            accent = accent,
                            onBack = { subView = MenuSubView.GRID },
                            onExposureChange = onExposureChange,
                        )
                    }

                    MenuSubView.GLASS -> {
                        GlassSubPanel(
                            uiState = uiState,
                            accent = accent,
                            onBack = { subView = MenuSubView.GRID },
                            onUpdateGlassStyle = onUpdateGlassStyle,
                            onOpenColorStyles = onOpenColorStyles,
                        )
                    }

                    MenuSubView.TOOLS -> {
                        ToolsSubPanel(
                            uiState = uiState,
                            accent = accent,
                            onBack = { subView = MenuSubView.GRID },
                            onToggleHdr = onToggleHdr,
                            onToggleRawCapture = onToggleRawCapture,
                            onSelectLens = onSelectLens,
                            onSelectPhotoResolution = onSelectPhotoResolution,
                            onSelectVideoResolution = onSelectVideoResolution,
                            onSelectVideoBitrate = onSelectVideoBitrate,
                            onSelectStabilization = onSelectStabilization,
                            onManualIsoChange = onManualIsoChange,
                            onResetIsoAuto = onResetIsoAuto,
                            onManualShutterChange = onManualShutterChange,
                            onResetShutterAuto = onResetShutterAuto,
                            onManualFocusChange = onManualFocusChange,
                            onResetAutoFocus = onResetAutoFocus,
                            onSelectWhiteBalance = onSelectWhiteBalance,
                            onExposureChange = onExposureChange,
                            onResetAllManual = onResetAllManual,
                            onOpenSettings = onOpenSettings,
                        )
                    }

                    MenuSubView.ABOUT -> {
                        AboutSubPanel(
                            uiState = uiState,
                            accent = accent,
                            onBack = { subView = MenuSubView.GRID },
                            onOpenSettings = onOpenSettings,
                            onClose = onClose,
                        )
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun QuickMenu3x4Grid(
    uiState: CameraUiState,
    accent: Color,
    onFlashClick: () -> Unit,
    onOpenEisMenu: () -> Unit,
    onAspectRatioClick: () -> Unit,
    onCycleQuality: () -> Unit,
    onOpenExposureMenu: () -> Unit,
    onToggleGrid: () -> Unit,
    onTimerClick: () -> Unit,
    onToggleLevel: () -> Unit,
    onOpenGlassMenu: () -> Unit,
    onOpenTools: () -> Unit,
    onToggleCinematicMode: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val qualityShortLabel =
        if (uiState.mode.isVideoMode) {
            when (uiState.videoResolution.resLabel) {
                "4K" -> "4K"
                "1080P" -> "1080"
                "720P" -> "720"
                else -> uiState.videoResolution.resLabel
            }
        } else {
            val photoRes = uiState.selectedPhotoResolution
            if (photoRes != null) {
                val mp = ((photoRes.width.toLong() * photoRes.height.toLong()) / 1_000_000L).toInt()
                if (mp >= 1) "${mp}MP" else "HQ"
            } else {
                "${uiState.appSettings.photoQualityPercent}"
            }
        }

    val flashActive = uiState.flashMode != FlashMode.OFF
    val eisActive = uiState.stabilizationMode != VideoStabilizationMode.OFF
    val eisOrbLabel =
        if (uiState.stabilizationMode == VideoStabilizationMode.OFF) {
            stringResource(R.string.menu_eis)
        } else {
            stringResource(uiState.stabilizationMode.labelRes)
        }
    val aspectActive = !uiState.mode.isVideoMode && uiState.effectiveAspectRatio != AspectRatioOption.FOUR_THREE
    val qualityActive =
        if (uiState.mode.isVideoMode) {
            uiState.videoResolution.resLabel == "4K" || uiState.videoResolution.targetFps >= 60
        } else {
            uiState.rawCaptureEnabled || uiState.hdrEnabled
        }
    val exposureActive = uiState.exposureIndex != 0
    val gridActive = uiState.showGrid
    val timerActive = uiState.timerDuration != TimerDuration.OFF
    val levelActive = uiState.showLevel
    val glassActive =
        kotlin.math.abs(uiState.appSettings.glassBlurLevel - 0.62f) > 0.02f ||
            kotlin.math.abs(uiState.appSettings.glassLiquidLevel - 0.68f) > 0.02f
    val toolsActive =
        uiState.manualControls.hasAnyManualOverride || uiState.rawCaptureEnabled || uiState.hdrEnabled
    val cinematicActive = uiState.mode == CameraMode.CINEMATIC

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Row 1: FLASH | EIS | ASPECT
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            QuickGridOrbButton(
                label = stringResource(R.string.menu_flash),
                isActive = flashActive,
                accent = accent,
                tag = "drawer_flash_chip",
                onClick = onFlashClick,
                modifier = Modifier.weight(1f),
            ) { tint ->
                Icon(
                    imageVector =
                        when (uiState.flashMode) {
                            FlashMode.OFF -> Icons.Rounded.FlashOff
                            FlashMode.AUTO -> Icons.Rounded.FlashAuto
                            FlashMode.ON -> Icons.Rounded.FlashOn
                        },
                    contentDescription = stringResource(R.string.cd_flash_toggle),
                    tint = tint,
                    modifier = Modifier.size(25.dp),
                )
            }

            QuickGridOrbButton(
                label = eisOrbLabel,
                isActive = eisActive,
                accent = accent,
                tag = "drawer_eis_chip",
                onClick = onOpenEisMenu,
                modifier = Modifier.weight(1f),
            ) { tint ->
                StabilizationModeGlyph(
                    mode = uiState.stabilizationMode,
                    color = tint,
                )
            }

            QuickGridOrbButton(
                label = stringResource(R.string.menu_aspect),
                isActive = aspectActive,
                accent = accent,
                tag = "drawer_ratio_chip",
                onClick = onAspectRatioClick,
                modifier = Modifier.weight(1f),
            ) { tint ->
                FramedCornerTextGlyph(
                    text = uiState.effectiveAspectRatio.label,
                    color = tint,
                )
            }
        }

        // Row 2: QUALITY | EXPOSURE | GRID
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            QuickGridOrbButton(
                label = stringResource(R.string.menu_quality),
                isActive = qualityActive,
                accent = accent,
                tag = "drawer_quality_chip",
                onClick = onCycleQuality,
                modifier = Modifier.weight(1f),
            ) { tint ->
                FramedCornerTextGlyph(
                    text = qualityShortLabel,
                    color = tint,
                )
            }

            QuickGridOrbButton(
                label = stringResource(R.string.menu_exposure),
                isActive = exposureActive,
                accent = accent,
                tag = "drawer_exposure_chip",
                onClick = onOpenExposureMenu,
                modifier = Modifier.weight(1f),
            ) { tint ->
                PlusMinusGlyph(color = tint)
            }

            QuickGridOrbButton(
                label = stringResource(R.string.menu_grid),
                isActive = gridActive,
                accent = accent,
                tag = "drawer_grid_chip",
                onClick = onToggleGrid,
                modifier = Modifier.weight(1f),
            ) { tint ->
                Icon(
                    imageVector = if (gridActive) Icons.Rounded.GridOn else Icons.Rounded.GridOff,
                    contentDescription = stringResource(R.string.cd_grid_toggle),
                    tint = tint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }

        // Row 3: TIMER | LEVEL | GLASS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            QuickGridOrbButton(
                label = stringResource(R.string.menu_timer),
                isActive = timerActive,
                accent = accent,
                tag = "drawer_timer_chip",
                onClick = onTimerClick,
                modifier = Modifier.weight(1f),
            ) { tint ->
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector =
                            if (timerActive) Icons.Rounded.Timer else Icons.Rounded.TimerOff,
                        contentDescription = stringResource(R.string.cd_timer_toggle),
                        tint = tint,
                        modifier = Modifier.size(24.dp),
                    )
                    if (timerActive) {
                        Text(
                            text = "${uiState.timerDuration.seconds}s",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = tint,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(top = 16.dp),
                        )
                    }
                }
            }

            QuickGridOrbButton(
                label = stringResource(R.string.menu_level),
                isActive = levelActive,
                accent = accent,
                tag = "drawer_level_chip",
                onClick = onToggleLevel,
                modifier = Modifier.weight(1f),
            ) { tint ->
                LevelHorizonGlyph(color = tint)
            }

            QuickGridOrbButton(
                label = stringResource(R.string.menu_glass),
                isActive = glassActive,
                accent = accent,
                tag = "drawer_glass_chip",
                onClick = onOpenGlassMenu,
                modifier = Modifier.weight(1f),
            ) { tint ->
                VennGlassGlyph(color = tint)
            }
        }

        // Row 4: TOOLS | CINEMATIC | ABOUT
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            QuickGridOrbButton(
                label = stringResource(R.string.menu_tools),
                isActive = toolsActive,
                accent = accent,
                tag = "drawer_tools_chip",
                onClick = onOpenTools,
                modifier = Modifier.weight(1f),
            ) { tint ->
                ToolsBezierGlyph(color = tint)
            }

            QuickGridOrbButton(
                label = stringResource(R.string.menu_cinematic),
                isActive = cinematicActive,
                accent = accent,
                tag = "drawer_cinematic_chip",
                onClick = onToggleCinematicMode,
                modifier = Modifier.weight(1f),
            ) { tint ->
                CinematicApertureGlyph(color = tint)
            }

            QuickGridOrbButton(
                label = stringResource(R.string.menu_about),
                isActive = false,
                accent = accent,
                tag = "drawer_about_chip",
                onClick = onOpenAbout,
                modifier = Modifier.weight(1f),
            ) { tint ->
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = stringResource(R.string.menu_about),
                    tint = tint,
                    modifier = Modifier.size(25.dp),
                )
            }
        }
    }
}

@Composable
private fun EisSubPanel(
    uiState: CameraUiState,
    accent: Color,
    onBack: () -> Unit,
    onSelectStabilization: (VideoStabilizationMode) -> Unit,
) {
    val stabOptions =
        listOf(
            VideoStabilizationMode.STEADY to R.string.stab_desc_eis,
            VideoStabilizationMode.GYRO to R.string.stab_desc_gyro,
            VideoStabilizationMode.OIS to R.string.stab_desc_ois,
            VideoStabilizationMode.OFF to R.string.stab_desc_off,
        )

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        SubMenuHeader(
            title = stringResource(R.string.menu_eis_title),
            backTag = "eis_back_button",
            onBack = onBack,
            trailingContent = {
                Text(
                    text = stringResource(uiState.stabilizationMode.labelRes),
                    style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    modifier =
                        Modifier.clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.18f))
                            .border(1.dp, accent.copy(alpha = 0.50f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                )
            },
        )

        stabOptions.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                rowItems.forEach { (mode, descRes) ->
                    val selected = uiState.stabilizationMode == mode
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        QuickGridOrbButton(
                            label = stringResource(mode.labelRes),
                            isActive = selected,
                            accent = accent,
                            tag = "eis_option_${mode.name.lowercase()}",
                            onClick = { onSelectStabilization(mode) },
                        ) { tint ->
                            StabilizationModeGlyph(mode = mode, color = tint)
                        }
                        Text(
                            text = stringResource(descRes),
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 9.sp,
                            color =
                                if (selected) accent.copy(alpha = 0.90f)
                                else CameraTextMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassSubPanel(
    uiState: CameraUiState,
    accent: Color,
    onBack: () -> Unit,
    onUpdateGlassStyle: (blurLevel: Float, liquidLevel: Float) -> Unit,
    onOpenColorStyles: () -> Unit,
) {
    val blurLevel = uiState.appSettings.glassBlurLevel.coerceIn(0f, 1f)
    val liquidLevel = uiState.appSettings.glassLiquidLevel.coerceIn(0f, 1f)
    val isDefault =
        kotlin.math.abs(blurLevel - 0.62f) < 0.02f &&
            kotlin.math.abs(liquidLevel - 0.68f) < 0.02f

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SubMenuHeader(
            title = stringResource(R.string.menu_glass_title),
            backTag = "glass_back_button",
            onBack = onBack,
            trailingContent = {
                ProPillChip(
                    text = stringResource(R.string.action_reset),
                    selected = !isDefault,
                    accent = accent,
                    tag = "glass_reset_button",
                    onClick = { onUpdateGlassStyle(0.62f, 0.68f) },
                )
            },
        )

        // Presets row
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val presets =
                listOf(
                    Triple("Clear", 0.22f, 0.36f),
                    Triple("Balanced", 0.62f, 0.68f),
                    Triple("Frosted", 0.88f, 0.56f),
                    Triple("Ultra Liquid", 0.80f, 0.96f),
                )
            presets.forEach { (name, b, l) ->
                val selected =
                    kotlin.math.abs(blurLevel - b) < 0.06f &&
                        kotlin.math.abs(liquidLevel - l) < 0.06f
                ProPillChip(
                    text = name,
                    selected = selected,
                    accent = accent,
                    tag = "glass_preset_${name.lowercase().replace(' ', '_')}",
                    onClick = { onUpdateGlassStyle(b, l) },
                )
            }
        }

        // Sliders card
        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x32000000))
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.glass_blur_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = CameraTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${(blurLevel * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Slider(
                    value = blurLevel,
                    onValueChange = { onUpdateGlassStyle(it, liquidLevel) },
                    valueRange = 0f..1f,
                    colors =
                        SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = CameraGlassBorder,
                        ),
                    modifier = Modifier.fillMaxWidth().height(28.dp).testTag("glass_blur_slider"),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.glass_liquid_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = CameraTextPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "${(liquidLevel * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Slider(
                    value = liquidLevel,
                    onValueChange = { onUpdateGlassStyle(blurLevel, it) },
                    valueRange = 0f..1f,
                    colors =
                        SliderDefaults.colors(
                            thumbColor = accent,
                            activeTrackColor = accent,
                            inactiveTrackColor = CameraGlassBorder,
                        ),
                    modifier = Modifier.fillMaxWidth().height(28.dp).testTag("glass_liquid_slider"),
                )
            }
        }

        // Convenience shortcut to Color Filters
        ProPillChip(
            text = "${stringResource(R.string.label_color_studio)} →",
            selected = uiState.hasCustomColorStyle,
            accent = accent,
            tag = "glass_open_filters_button",
            onClick = onOpenColorStyles,
        )
    }
}

@Composable
private fun ExposureSubPanel(
    uiState: CameraUiState,
    accent: Color,
    onBack: () -> Unit,
    onExposureChange: (Int) -> Unit,
) {
    val caps = uiState.capabilities
    val minIdx = caps.exposureMinIndex
    val maxIdx = caps.exposureMaxIndex

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SubMenuHeader(
            title = stringResource(R.string.menu_exposure_title),
            backTag = "exposure_back_button",
            onBack = onBack,
            trailingContent = {
                AutoToggleBadge(
                    label = "0.0",
                    isAuto = uiState.exposureIndex == 0,
                    accent = accent,
                    tag = "ev_zero_toggle",
                    onClick = { onExposureChange(0) },
                )
            },
        )

        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x38000000))
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(18.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (maxIdx > minIdx) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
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
                        modifier = Modifier.weight(1f).height(28.dp).testTag("drawer_exposure_slider"),
                    )
                    Text(
                        text = String.format(Locale.US, "%+.1f EV", uiState.exposureEv),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.exposureIndex == 0) CameraTextSecondary else accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            } else {
                ManualUnsupportedNotice()
            }
        }
    }
}

@Composable
private fun SubMenuHeader(
    title: String,
    backTag: String,
    onBack: () -> Unit,
    trailingContent: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier =
                    Modifier.minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x28FFFFFF))
                        .liquidPressClickable(onClick = onBack)
                        .testTag(backTag),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.menu_back),
                    tint = CameraTextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = CameraTextPrimary,
                fontWeight = FontWeight.Bold,
            )
        }
        trailingContent()
    }
}

@Composable
private fun QuickGridOrbButton(
    label: String,
    isActive: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (Color) -> Unit,
) {
    val tintColor by
        animateColorAsState(
            targetValue = if (isActive) accent else CameraTextPrimary,
            label = "orbTint_$tag",
        )
    val labelColor by
        animateColorAsState(
            targetValue = if (isActive) accent else CameraTextPrimary.copy(alpha = 0.88f),
            label = "orbLabel_$tag",
        )

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier =
                Modifier.minimumInteractiveComponentSize()
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            0.0f to
                                if (isActive) accent.copy(alpha = 0.14f)
                                else Color(0x6E242934),
                            0.65f to Color(0xB80E1117),
                            1.0f to Color(0xDC06080C),
                        )
                    )
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0x24FFFFFF),
                            0.35f to Color.Transparent,
                            1.0f to Color(0x1E000000),
                        )
                    )
                    .border(
                        width = if (isActive) 1.55.dp else 1.05.dp,
                        brush =
                            if (isActive) {
                                Brush.linearGradient(
                                    0.0f to accent.copy(alpha = 0.95f),
                                    0.5f to accent.copy(alpha = 0.52f),
                                    1.0f to accent.copy(alpha = 0.88f),
                                )
                            } else {
                                Brush.linearGradient(
                                    0.0f to Color(0x78FFFFFF),
                                    0.45f to Color(0x28FFFFFF),
                                    1.0f to Color(0x46FFFFFF),
                                )
                            },
                        shape = CircleShape,
                    )
                    .liquidPressClickable(onClickLabel = label, onClick = onClick)
                    .semantics { contentDescription = label }
                    .testTag(tag),
            contentAlignment = Alignment.Center,
        ) {
            iconContent(tintColor)
        }

        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(shadow = LiquidTextShadow),
            color = labelColor,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StabilizationModeGlyph(
    mode: VideoStabilizationMode,
    color: Color,
) {
    when (mode) {
        VideoStabilizationMode.STEADY -> EisBracketGlyph(color = color)
        VideoStabilizationMode.GYRO -> GyroHorizonGlyph(color = color)
        VideoStabilizationMode.OIS -> OisOpticalGlyph(color = color)
        VideoStabilizationMode.OFF -> StabOffGlyph(color = color)
    }
}

@Composable
private fun EisBracketGlyph(color: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = 2.0.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val innerR = size.minDimension * 0.18f
        val midR = size.minDimension * 0.29f
        val outerR = size.minDimension * 0.42f

        // Center lens ring
        drawCircle(
            color = color,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        // Middle curved brackets (left & right)
        drawArc(
            color = color,
            startAngle = 128f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = Offset(cx - midR, cy - midR),
            size = Size(midR * 2f, midR * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -52f,
            sweepAngle = 104f,
            useCenter = false,
            topLeft = Offset(cx - midR, cy - midR),
            size = Size(midR * 2f, midR * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        // Outer stabilization wave brackets (left & right)
        drawArc(
            color = color,
            startAngle = 136f,
            sweepAngle = 88f,
            useCenter = false,
            topLeft = Offset(cx - outerR, cy - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = -44f,
            sweepAngle = 88f,
            useCenter = false,
            topLeft = Offset(cx - outerR, cy - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
private fun GyroHorizonGlyph(color: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = 1.9.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.41f
        val innerR = size.minDimension * 0.16f

        // Dual gyro orbit arcs + horizon lock axis
        drawArc(
            color = color,
            startAngle = 205f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(cx - outerR, cy - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawArc(
            color = color,
            startAngle = 25f,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(cx - outerR, cy - outerR),
            size = Size(outerR * 2f, outerR * 2f),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
        drawLine(
            color = color,
            start = Offset(cx - outerR * 0.92f, cy),
            end = Offset(cx - innerR * 1.35f, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(cx + innerR * 1.35f, cy),
            end = Offset(cx + outerR * 0.92f, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = color,
            radius = innerR,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
    }
}

@Composable
private fun OisOpticalGlyph(color: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = 2.0.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val outerR = size.minDimension * 0.36f

        // Optical barrel ring with floating OIS gimbal crosshairs
        drawCircle(
            color = color,
            radius = outerR,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        drawCircle(
            color = color,
            radius = size.minDimension * 0.12f,
            center = Offset(cx, cy),
        )
        val tickOuter = size.minDimension * 0.47f
        val tickInner = size.minDimension * 0.39f
        drawLine(color, Offset(cx, cy - tickOuter), Offset(cx, cy - tickInner), stroke, StrokeCap.Round)
        drawLine(color, Offset(cx, cy + tickInner), Offset(cx, cy + tickOuter), stroke, StrokeCap.Round)
        drawLine(color, Offset(cx - tickOuter, cy), Offset(cx - tickInner, cy), stroke, StrokeCap.Round)
        drawLine(color, Offset(cx + tickInner, cy), Offset(cx + tickOuter, cy), stroke, StrokeCap.Round)
    }
}

@Composable
private fun StabOffGlyph(color: Color) {
    Canvas(modifier = Modifier.size(26.dp)) {
        val stroke = 2.0.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val r = size.minDimension * 0.32f

        drawCircle(
            color = color.copy(alpha = 0.72f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        drawLine(
            color = color,
            start = Offset(size.width * 0.20f, size.height * 0.80f),
            end = Offset(size.width * 0.80f, size.height * 0.20f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun FramedCornerTextGlyph(
    text: String,
    color: Color,
) {
    Box(
        modifier = Modifier.size(28.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = 2.0.dp.toPx()
            val len = size.width * 0.28f
            val r = 3.dp.toPx()
            val w = size.width
            val h = size.height

            // Top-left bracket
            val tl =
                Path().apply {
                    moveTo(s, s + len)
                    lineTo(s, s + r)
                    arcTo(Rect(s, s, s + 2 * r, s + 2 * r), 180f, 90f, false)
                    lineTo(s + len, s)
                }
            drawPath(tl, color, style = Stroke(width = s, cap = StrokeCap.Round))

            // Top-right bracket
            val tr =
                Path().apply {
                    moveTo(w - s - len, s)
                    lineTo(w - s - r, s)
                    arcTo(Rect(w - s - 2 * r, s, w - s, s + 2 * r), 270f, 90f, false)
                    lineTo(w - s, s + len)
                }
            drawPath(tr, color, style = Stroke(width = s, cap = StrokeCap.Round))

            // Bottom-left bracket
            val bl =
                Path().apply {
                    moveTo(s, h - s - len)
                    lineTo(s, h - s - r)
                    arcTo(Rect(s, h - s - 2 * r, s + 2 * r, h - s), 180f, -90f, false)
                    lineTo(s + len, h - s)
                }
            drawPath(bl, color, style = Stroke(width = s, cap = StrokeCap.Round))

            // Bottom-right bracket
            val br =
                Path().apply {
                    moveTo(w - s - len, h - s)
                    lineTo(w - s - r, h - s)
                    arcTo(Rect(w - s - 2 * r, h - s - 2 * r, w - s, h - s), 90f, -90f, false)
                    lineTo(w - s, h - s - len)
                }
            drawPath(br, color, style = Stroke(width = s, cap = StrokeCap.Round))
        }

        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.ExtraBold,
            fontSize = if (text.length >= 4) 7.5.sp else 9.sp,
            maxLines = 1,
        )
    }
}

@Composable
private fun PlusMinusGlyph(color: Color) {
    Canvas(modifier = Modifier.size(22.dp)) {
        val stroke = 2.1.dp.toPx()
        val cx = size.width / 2f
        val plusY = size.height * 0.34f
        val halfArm = size.width * 0.26f
        val minusY = size.height * 0.72f

        // Plus horizontal & vertical
        drawLine(
            color = color,
            start = Offset(cx - halfArm, plusY),
            end = Offset(cx + halfArm, plusY),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(cx, plusY - halfArm),
            end = Offset(cx, plusY + halfArm),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        // Minus horizontal
        drawLine(
            color = color,
            start = Offset(cx - halfArm, minusY),
            end = Offset(cx + halfArm, minusY),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun LevelHorizonGlyph(color: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val cy = size.height / 2f
        val stroke = 2.0.dp.toPx()
        val leftStart = size.width * 0.10f
        val leftEnd = size.width * 0.34f
        val rightStart = size.width * 0.66f
        val rightEnd = size.width * 0.90f

        drawLine(
            color = color,
            start = Offset(leftStart, cy),
            end = Offset(leftEnd, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = color,
            radius = 2.0.dp.toPx(),
            center = Offset(size.width / 2f, cy),
        )
        drawLine(
            color = color,
            start = Offset(rightStart, cy),
            end = Offset(rightEnd, cy),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun VennGlassGlyph(color: Color) {
    Canvas(modifier = Modifier.size(25.dp)) {
        val stroke = 1.8.dp.toPx()
        val r = size.minDimension * 0.24f
        val cx = size.width / 2f
        val topCenter = Offset(cx, size.height * 0.34f)
        val leftCenter = Offset(cx - r * 0.62f, size.height * 0.62f)
        val rightCenter = Offset(cx + r * 0.62f, size.height * 0.62f)

        drawCircle(color = color, radius = r, center = topCenter, style = Stroke(width = stroke))
        drawCircle(color = color, radius = r, center = leftCenter, style = Stroke(width = stroke))
        drawCircle(color = color, radius = r, center = rightCenter, style = Stroke(width = stroke))
    }
}

@Composable
private fun ToolsBezierGlyph(color: Color) {
    Canvas(modifier = Modifier.size(24.dp)) {
        val stroke = 2.0.dp.toPx()
        val nodeR = 2.5.dp.toPx()
        val p1 = Offset(size.width * 0.24f, size.height * 0.72f)
        val p2 = Offset(size.width * 0.76f, size.height * 0.28f)
        val path =
            Path().apply {
                moveTo(p1.x, p1.y)
                cubicTo(
                    size.width * 0.62f,
                    size.height * 0.74f,
                    size.width * 0.38f,
                    size.height * 0.26f,
                    p2.x,
                    p2.y,
                )
            }
        drawPath(path, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawCircle(color = color, radius = nodeR, center = p1)
        drawCircle(color = color, radius = nodeR, center = p2)
    }
}

@Composable
private fun CinematicApertureGlyph(color: Color) {
    Canvas(modifier = Modifier.size(25.dp)) {
        val stroke = 1.9.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        drawCircle(
            color = color,
            radius = size.minDimension * 0.44f,
            center = Offset(cx, cy),
            style = Stroke(width = stroke),
        )
        // Stylized italic 'f'
        val fStem =
            Path().apply {
                moveTo(cx + size.width * 0.12f, cy - size.height * 0.22f)
                quadraticTo(
                    cx + size.width * 0.02f,
                    cy - size.height * 0.26f,
                    cx,
                    cy - size.height * 0.06f,
                )
                lineTo(cx - size.width * 0.04f, cy + size.height * 0.20f)
                quadraticTo(
                    cx - size.width * 0.07f,
                    cy + size.height * 0.27f,
                    cx - size.width * 0.14f,
                    cy + size.height * 0.24f,
                )
            }
        drawPath(fStem, color = color, style = Stroke(width = stroke, cap = StrokeCap.Round))
        drawLine(
            color = color,
            start = Offset(cx - size.width * 0.12f, cy - size.height * 0.02f),
            end = Offset(cx + size.width * 0.11f, cy - size.height * 0.02f),
            strokeWidth = stroke,
            cap = StrokeCap.Round,
        )
    }
}

@Composable
private fun ToolsSubPanel(
    uiState: CameraUiState,
    accent: Color,
    onBack: () -> Unit,
    onToggleHdr: () -> Unit,
    onToggleRawCapture: () -> Unit,
    onSelectLens: (CameraLensOption) -> Unit,
    onSelectPhotoResolution: (PhotoResolutionOption) -> Unit,
    onSelectVideoResolution: (VideoResolutionOption) -> Unit,
    onSelectVideoBitrate: (VideoBitrateOption) -> Unit,
    onSelectStabilization: (VideoStabilizationMode) -> Unit,
    onManualIsoChange: (Int) -> Unit,
    onResetIsoAuto: () -> Unit,
    onManualShutterChange: (Long) -> Unit,
    onResetShutterAuto: () -> Unit,
    onManualFocusChange: (Float) -> Unit,
    onResetAutoFocus: () -> Unit,
    onSelectWhiteBalance: (WhiteBalanceMode) -> Unit,
    onExposureChange: (Int) -> Unit,
    onResetAllManual: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val caps = uiState.capabilities
    val manual = uiState.manualControls
    var activeTab by remember { mutableStateOf(ProManualTab.ISO) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Header with Back, Title, HDR/RAW toggles & Full Settings button
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier.minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x28FFFFFF))
                            .liquidPressClickable(onClick = onBack)
                            .testTag("tools_back_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.menu_back),
                        tint = CameraTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.menu_tools_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = CameraTextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!uiState.mode.isVideoMode) {
                    ProPillChip(
                        text = stringResource(R.string.label_hdr),
                        selected = uiState.hdrEnabled,
                        accent = accent,
                        tag = "drawer_hdr_chip",
                        onClick = onToggleHdr,
                    )
                    if (uiState.mode == CameraMode.PRO && caps.supportsRawCapture) {
                        ProPillChip(
                            text = "RAW",
                            selected = uiState.rawCaptureEnabled,
                            accent = accent,
                            tag = "drawer_raw_chip",
                            onClick = onToggleRawCapture,
                        )
                    }
                }
                Box(
                    modifier =
                        Modifier.minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x28FFFFFF))
                            .liquidPressClickable(onClick = onOpenSettings)
                            .testTag("drawer_settings_chip"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = CameraTextPrimary,
                        modifier = Modifier.size(17.dp),
                    )
                }
            }
        }

        // Hardware Lens Selector
        if (caps.availableLenses.size > 1) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pro_lens),
                    style = MaterialTheme.typography.labelSmall,
                    color = CameraTextSecondary,
                )
                caps.availableLenses.forEach { lens ->
                    val selected = caps.activeCameraId == lens.cameraId
                    ProPillChip(
                        text = "${lens.label} ${String.format(Locale.US, "%.1fmm", lens.focalLengthMm)}",
                        selected = selected,
                        accent = accent,
                        tag = "lens_chip_${lens.cameraId}",
                        onClick = { onSelectLens(lens) },
                    )
                }
            }
        }

        // Photo Resolution Selector
        if (!uiState.mode.isVideoMode && caps.supportedPhotoResolutions.size > 1) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pro_res),
                    style = MaterialTheme.typography.labelSmall,
                    color = CameraTextSecondary,
                )
                caps.supportedPhotoResolutions.forEach { res ->
                    ProPillChip(
                        text = res.label,
                        selected = uiState.selectedPhotoResolution == res,
                        accent = accent,
                        tag = "photo_res_${res.width}x${res.height}",
                        onClick = { onSelectPhotoResolution(res) },
                    )
                }
            }
        }

        // Video Resolution, Bitrate & Stabilization
        if (uiState.mode.isVideoMode) {
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                caps.supportedVideoOptions.forEach { option ->
                    ProPillChip(
                        text = option.displayText,
                        selected = uiState.videoResolution == option,
                        accent = accent,
                        tag = "video_preset_${option.name.lowercase()}",
                        onClick = { onSelectVideoResolution(option) },
                    )
                }
            }

            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.pro_bitrate),
                    style = MaterialTheme.typography.labelSmall,
                    color = CameraTextSecondary,
                )
                VideoBitrateOption.entries.forEach { br ->
                    ProPillChip(
                        text = br.label,
                        selected = uiState.videoBitrate == br,
                        accent = accent,
                        tag = "bitrate_${br.name.lowercase()}",
                        onClick = { onSelectVideoBitrate(br) },
                    )
                }
            }

            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                VideoStabilizationMode.entries.forEach { stab ->
                    ProPillChip(
                        text = stringResource(stab.labelRes),
                        selected = uiState.stabilizationMode == stab,
                        accent = accent,
                        tag = "stab_mode_${stab.name.lowercase()}",
                        onClick = { onSelectStabilization(stab) },
                    )
                }
            }
        }

        if (uiState.mode == CameraMode.PRO) {
            // Camera2 Manual Controls Tab Selector: ISO | Shutter | Focus | WB | EV
            Row(
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x28000000))
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProManualTab.entries.forEach { tab ->
                        val isSelected = activeTab == tab
                        val valueBadge =
                            when (tab) {
                                ProManualTab.ISO ->
                                    if (manual.isIsoAuto) "A" else "${manual.isoValue}"
                                ProManualTab.SHUTTER ->
                                    if (manual.isShutterAuto) "A"
                                    else formatShutterLabel(manual.shutterSpeedNs)
                                ProManualTab.FOCUS -> if (manual.isManualFocus) "MF" else "AF"
                                ProManualTab.WB -> manual.whiteBalance.label
                                ProManualTab.EV ->
                                    String.format(Locale.US, "%+.1f", uiState.exposureEv)
                            }
                        val hasOverride =
                            when (tab) {
                                ProManualTab.ISO -> !manual.isIsoAuto
                                ProManualTab.SHUTTER -> !manual.isShutterAuto
                                ProManualTab.FOCUS -> manual.isManualFocus
                                ProManualTab.WB -> manual.whiteBalance != WhiteBalanceMode.AUTO
                                ProManualTab.EV -> uiState.exposureIndex != 0
                            }

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier =
                                Modifier.clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (isSelected) accent.copy(alpha = 0.22f)
                                        else Color.Transparent
                                    )
                                    .clickable { activeTab = tab }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                    .testTag("pro_tab_${tab.name.lowercase()}"),
                        ) {
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color =
                                    if (isSelected || hasOverride) accent
                                    else CameraTextSecondary,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = valueBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 9.sp,
                                color =
                                    if (hasOverride) accent
                                    else CameraTextPrimary.copy(alpha = 0.85f),
                            )
                        }
                    }
                }

                if (manual.hasAnyManualOverride || uiState.exposureIndex != 0) {
                    Box(
                        modifier =
                            Modifier.clip(RoundedCornerShape(12.dp))
                                .background(Color(0x24FFFFFF))
                                .clickable(onClick = onResetAllManual)
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                .testTag("pro_reset_all"),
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

            // Active Manual Control Detail Slider
            Box(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
            ) {
                when (activeTab) {
                ProManualTab.ISO -> {
                    if (!caps.supportsManualSensor) {
                        ManualUnsupportedNotice()
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AutoToggleBadge(
                                label = stringResource(R.string.pro_auto),
                                isAuto = manual.isIsoAuto,
                                accent = accent,
                                tag = "iso_auto_toggle",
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
                                modifier = Modifier.weight(1f).testTag("pro_iso_slider"),
                            )
                            Text(
                                text =
                                    if (manual.isIsoAuto) "AUTO" else "ISO ${manual.isoValue}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (manual.isIsoAuto) CameraTextSecondary else accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                ProManualTab.SHUTTER -> {
                    if (!caps.supportsManualSensor) {
                        ManualUnsupportedNotice()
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AutoToggleBadge(
                                label = stringResource(R.string.pro_auto),
                                isAuto = manual.isShutterAuto,
                                accent = accent,
                                tag = "shutter_auto_toggle",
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
                                modifier = Modifier.weight(1f).testTag("pro_shutter_slider"),
                            )
                            Text(
                                text =
                                    if (manual.isShutterAuto) "AUTO"
                                    else formatShutterLabel(manual.shutterSpeedNs),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (manual.isShutterAuto) CameraTextSecondary else accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                ProManualTab.FOCUS -> {
                    if (caps.minFocusDistanceDiopters <= 0f) {
                        ManualUnsupportedNotice()
                    } else {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AutoToggleBadge(
                                label = stringResource(R.string.pro_af),
                                isAuto = !manual.isManualFocus,
                                accent = accent,
                                tag = "focus_af_toggle",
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
                                modifier = Modifier.weight(1f).testTag("pro_focus_slider"),
                            )
                            Text(
                                text =
                                    if (!manual.isManualFocus) "AF"
                                    else if (manual.focusDistanceDiopters < 0.25f) "∞"
                                    else String.format(
                                        Locale.US,
                                        "%.1fD",
                                        manual.focusDistanceDiopters,
                                    ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (!manual.isManualFocus) CameraTextSecondary else accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                ProManualTab.WB -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        caps.supportedWhiteBalances.forEach { wb ->
                            ProPillChip(
                                text = wb.label,
                                selected = manual.whiteBalance == wb,
                                accent = accent,
                                tag = "wb_${wb.name.lowercase()}",
                                onClick = { onSelectWhiteBalance(wb) },
                            )
                        }
                    }
                }

                ProManualTab.EV -> {
                    val minIdx = caps.exposureMinIndex
                    val maxIdx = caps.exposureMaxIndex
                    if (maxIdx > minIdx) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            AutoToggleBadge(
                                label = "0.0",
                                isAuto = uiState.exposureIndex == 0,
                                accent = accent,
                                tag = "ev_zero_toggle",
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
                                modifier = Modifier.weight(1f).testTag("drawer_exposure_slider"),
                            )
                            Text(
                                text = String.format(Locale.US, "%+.1f EV", uiState.exposureEv),
                                style = MaterialTheme.typography.labelSmall,
                                color =
                                    if (uiState.exposureIndex == 0) CameraTextSecondary
                                    else accent,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else {
                        ManualUnsupportedNotice()
                    }
                }
            }
            }
        } else {
            val minIdx = caps.exposureMinIndex
            val maxIdx = caps.exposureMaxIndex
            if (maxIdx > minIdx) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AutoToggleBadge(
                        label = "0.0",
                        isAuto = uiState.exposureIndex == 0,
                        accent = accent,
                        tag = "ev_zero_toggle",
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
                        modifier = Modifier.weight(1f).testTag("drawer_exposure_slider"),
                    )
                    Text(
                        text = String.format(Locale.US, "%+.1f EV", uiState.exposureEv),
                        style = MaterialTheme.typography.labelSmall,
                        color =
                            if (uiState.exposureIndex == 0) CameraTextSecondary
                            else accent,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSubPanel(
    uiState: CameraUiState,
    accent: Color,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onClose: () -> Unit,
) {
    val caps = uiState.capabilities
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier =
                        Modifier.minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0x28FFFFFF))
                            .liquidPressClickable(onClick = onBack)
                            .testTag("about_back_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.menu_back),
                        tint = CameraTextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Text(
                    text = stringResource(R.string.menu_about_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = CameraTextPrimary,
                    fontWeight = FontWeight.Bold,
                )
            }
            Box(
                modifier =
                    Modifier.minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0x22FFFFFF))
                        .liquidPressClickable(onClick = onClose)
                        .testTag("about_close_button"),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_cancel),
                    tint = CameraTextPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Column(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0x32000000))
                    .border(1.dp, Color(0x28FFFFFF), RoundedCornerShape(18.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            AboutSpecRow("App Version", "Zoomify Pro ${BuildConfig.VERSION_NAME}", accent)
            AboutSpecRow("Hardware Level", caps.hardwareLevelLabel, CameraTextPrimary)
            AboutSpecRow(
                "Zoom Range",
                "${String.format(Locale.US, "%.1f", caps.minZoomRatio)}x – ${String.format(Locale.US, "%.1f", caps.maxZoomRatio)}x",
                CameraTextPrimary,
            )
            AboutSpecRow(
                "Video Capability",
                if (caps.supports4k) "4K UHD · ${caps.maxSupportedFps} FPS" else "1080P · ${caps.maxSupportedFps} FPS",
                CameraTextPrimary,
            )
            AboutSpecRow(
                "Pro Sensor",
                buildList {
                    if (caps.supportsManualSensor) add("ISO/Shutter")
                    if (caps.supportsRawCapture) add("RAW DNG")
                    if (caps.supportsVideoStabilization) add("EIS")
                }.ifEmpty { listOf("Standard Auto") }.joinToString(" · "),
                CameraTextPrimary,
            )
        }

        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.22f))
                    .border(1.dp, accent.copy(alpha = 0.60f), RoundedCornerShape(16.dp))
                    .liquidPressClickable(onClick = onOpenSettings)
                    .padding(vertical = 10.dp)
                    .testTag("about_open_settings_button"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(R.string.menu_open_settings),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun AboutSpecRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = CameraTextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            color = valueColor,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun ManualUnsupportedNotice() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.pro_manual_unsupported),
            style = MaterialTheme.typography.labelSmall,
            color = CameraTextMuted,
        )
    }
}

@Composable
private fun AutoToggleBadge(
    label: String,
    isAuto: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .background(if (isAuto) accent else Color(0x26FFFFFF))
                .border(
                    1.dp,
                    if (isAuto) accent else Color(0x55FFFFFF),
                    RoundedCornerShape(12.dp),
                )
                .clickable(onClick = onClick)
                .padding(horizontal = 10.dp, vertical = 6.dp)
                .testTag(tag),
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
private fun ProPillChip(
    text: String,
    selected: Boolean,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier =
            Modifier.minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) accent.copy(alpha = 0.24f) else Color(0x22FFFFFF))
                .border(
                    width = 1.dp,
                    color = if (selected) accent else Color(0x55FFFFFF),
                    shape = RoundedCornerShape(14.dp),
                )
                .liquidPressClickable(onClick = onClick)
                .padding(horizontal = 11.dp, vertical = 6.dp)
                .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) accent else CameraTextPrimary,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        )
    }
}
