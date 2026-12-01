package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cached
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.example.R
import com.example.camera.ZoomControllerState
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.DrawerSection
import kotlinx.coroutines.flow.StateFlow
import com.example.ui.components.CinematicGlassPanel
import com.example.ui.components.ColorStylesSheet
import com.example.ui.components.GalleryScreen
import com.example.ui.components.GlassBackdropState
import com.example.ui.components.IosShutterButton
import com.example.ui.components.LiquidGlassBackdropTint
import com.example.ui.components.LiquidGlassSpecularBorder
import com.example.ui.components.LiquidGlassSurfaceFill
import com.example.ui.components.LiquidGlassZoomDeck
import com.example.ui.components.LiquidTextShadow
import com.example.ui.components.LocalGlassBackdrop
import com.example.ui.components.ProDrawerTray
import com.example.ui.components.SettingsScreen
import com.example.ui.components.SixDotGridGlyph
import com.example.ui.components.TopControlBar
import com.example.ui.components.ViewfinderStage
import com.example.ui.components.formatZoomLabel
import com.example.ui.components.liquidGlassSurface
import com.example.ui.components.liquidPressClickable
import com.example.ui.theme.CameraBlack
import com.example.ui.theme.CameraGlassBorder
import com.example.ui.theme.CameraSurface
import com.example.ui.theme.CameraTextMuted
import com.example.ui.theme.CameraTextPrimary
import com.example.ui.theme.CameraTextSecondary
import com.example.ui.theme.LocalAccentColor
import java.util.Locale

@Composable
fun CameraScreen(
    viewModel: CameraViewModel = viewModel(),
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val accent = LocalAccentColor.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var audioPermissionPrompted by remember { mutableStateOf(false) }

    val cameraPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasCameraPermission = granted
        }

    val audioPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasAudioPermission = granted
            audioPermissionPrompted = true
            viewModel.onShutterPressed(hasAudioPermission = granted)
        }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    BackHandler(
        enabled =
            uiState.drawerSection != DrawerSection.NONE &&
                !uiState.isGalleryOpen &&
                !uiState.isSettingsOpen
    ) {
        viewModel.closeDrawer()
    }

    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }

    LaunchedEffect(
        hasCameraPermission,
        previewViewRef,
        uiState.isFrontCamera,
        uiState.selectedLensId,
        uiState.mode.isVideoMode,
        uiState.mode == CameraMode.CINEMATIC,
        uiState.videoResolution,
        uiState.videoBitrate,
        uiState.stabilizationMode,
        uiState.selectedPhotoResolution,
        uiState.rawCaptureEnabled,
        uiState.hdrEnabled,
    ) {
        val pv = previewViewRef ?: return@LaunchedEffect
        if (hasCameraPermission) {
            viewModel.bindCamera(lifecycleOwner, pv)
        }
    }

    val handleShutter: () -> Unit = {
        if (
            uiState.mode.isVideoMode &&
                !uiState.isRecording &&
                !hasAudioPermission &&
                !audioPermissionPrompted
        ) {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        } else {
            viewModel.onShutterPressed(hasAudioPermission = hasAudioPermission)
        }
    }

    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var glassBackdropBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    CompositionLocalProvider(
        LocalGlassBackdrop provides
            GlassBackdropState(
                blurredBitmap = glassBackdropBitmap,
                rootWidthPx = rootSize.width.toFloat(),
                rootHeightPx = rootSize.height.toFloat(),
                blurLevel = uiState.appSettings.glassBlurLevel,
                liquidLevel = uiState.appSettings.glassLiquidLevel,
            )
    ) {
        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .background(CameraBlack)
                    .onSizeChanged { rootSize = it }
        ) {
            if (!hasCameraPermission) {
                CameraPermissionPrompt(
                    accent = accent,
                    onRequestPermission = {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                )
            } else {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val isLandscape = maxWidth > maxHeight
                    if (isLandscape) {
                        LandscapeCameraLayout(
                            uiState = uiState,
                            viewModel = viewModel,
                            onPreviewViewReady = { previewViewRef = it },
                            onGlassBackdropUpdated = { glassBackdropBitmap = it },
                            onShutterClick = handleShutter,
                        )
                    } else {
                        PortraitCameraLayout(
                            uiState = uiState,
                            viewModel = viewModel,
                            onPreviewViewReady = { previewViewRef = it },
                            onGlassBackdropUpdated = { glassBackdropBitmap = it },
                            onShutterClick = handleShutter,
                        )
                    }
                }
            }

            // Full-Screen Integrated Gallery (Grid + Swipeable Viewer + EXIF + Save Copy)
            AnimatedVisibility(
                visible = uiState.isGalleryOpen,
                enter =
                    fadeIn(tween(200)) +
                        scaleIn(
                            initialScale = 0.97f,
                            animationSpec =
                                spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                        ) +
                        slideInVertically(
                            animationSpec =
                                spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                        ) { it / 10 },
                exit =
                    fadeOut(tween(150)) +
                        scaleOut(targetScale = 0.97f, animationSpec = tween(150)) +
                        slideOutVertically(animationSpec = tween(150)) { it / 10 },
            ) {
                GalleryScreen(
                    items = uiState.capturedItems,
                    selectedIndex = uiState.gallerySelectedIndex,
                    onSelectViewerIndex = viewModel::openGalleryViewer,
                    onOpenGrid = viewModel::openGalleryGrid,
                    onClose = viewModel::closeGallery,
                    onDelete = viewModel::deleteMedia,
                    onSaveCopy = viewModel::saveCopyToStorage,
                    onLoadExifDetails = viewModel::loadExifDetails,
                )
            }

            // Dedicated Persistent Settings Screen
            AnimatedVisibility(
                visible = uiState.isSettingsOpen,
                enter =
                    fadeIn(tween(200)) +
                        scaleIn(
                            initialScale = 0.97f,
                            animationSpec =
                                spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow,
                                ),
                        ) +
                        slideInVertically(
                            animationSpec =
                                spring(
                                    dampingRatio = 0.88f,
                                    stiffness = Spring.StiffnessMediumLow,
                                )
                        ) { it / 10 },
                exit =
                    fadeOut(tween(150)) +
                        scaleOut(targetScale = 0.97f, animationSpec = tween(150)) +
                        slideOutVertically(animationSpec = tween(150)) { it / 10 },
            ) {
                SettingsScreen(
                    uiState = uiState,
                    onClose = viewModel::closeSettings,
                    onPhotoQualitySelected = viewModel::updatePhotoQuality,
                    onVideoResolutionSelected = viewModel::updatePreferredVideoResolution,
                    onGridStyleSelected = viewModel::updateGridStyle,
                    onDefaultCameraSelected = viewModel::updateDefaultCameraFront,
                    onDefaultStabSelected = viewModel::updateDefaultStabilization,
                    onSaveLocationSelected = viewModel::updateSaveLocation,
                    onDefaultHdrChanged = viewModel::updateDefaultHdrEnabled,
                    onShutterSoundChanged = viewModel::updateShutterSound,
                    onTimerSoundChanged = viewModel::updateTimerSound,
                    onThemeSelected = viewModel::updateAppTheme,
                )
            }
        }
    }
}

@Composable
private fun PortraitCameraLayout(
    uiState: CameraUiState,
    viewModel: CameraViewModel,
    onPreviewViewReady: (PreviewView) -> Unit,
    onGlassBackdropUpdated: (ImageBitmap?) -> Unit,
    onShutterClick: () -> Unit,
) {
    val accent = LocalAccentColor.current
    Box(modifier = Modifier.fillMaxSize().background(CameraBlack)) {
        ViewfinderStage(
            uiState = uiState,
            zoomStateFlow = viewModel.zoomState,
            onPreviewViewReady = onPreviewViewReady,
            onGlassBackdropUpdated = onGlassBackdropUpdated,
            onTapFocus = viewModel::onViewfinderTap,
            onLongPressFocusLock = viewModel::onViewfinderLongPress,
            onUnlockFocus = viewModel::unlockFocus,
            onPinchZoom = viewModel::setZoomRatio,
            onPinchZoomStart = viewModel::onPinchZoomStart,
            onPinchZoomEnd = viewModel::onPinchZoomEnd,
            livePhotoBuffer = viewModel.livePhotoBuffer,
            modifier = Modifier.fillMaxSize(),
        )

        Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
            TopControlBar(
                uiState = uiState,
                onFlashClick = viewModel::cycleFlash,
                onToggleHdr = viewModel::toggleHdr,
                onLivePhotoToggle = viewModel::toggleLivePhoto,
                onFormatBadgeClick = viewModel::cycleTopFormatBadge,
                onStabilizationClick = viewModel::cycleStabilizationMode,
                onColorStylesToggle = { viewModel.toggleDrawer(DrawerSection.COLOR_STYLES) },
                onOpenSettings = viewModel::openSettings,
            )

            ColorStylesSheet(
                uiState = uiState,
                onSelectFilter = viewModel::setFilter,
                onSelectColorTint = viewModel::setColorTintMode,
                onToggleFilterEnabled = viewModel::setFilterEnabled,
                onUpdateConfig = viewModel::updateColorGradingConfig,
                onReset = viewModel::resetColorStyle,
                onClose = viewModel::closeDrawer,
            )

            AnimatedVisibility(
                visible = uiState.statusBanner != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp),
            ) {
                uiState.statusBanner?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium.copy(shadow = LiquidTextShadow),
                        color = accent,
                        fontWeight = FontWeight.SemiBold,
                        modifier =
                            Modifier.liquidGlassSurface(
                                    shape = RoundedCornerShape(18.dp),
                                    cornerRadius = 18.dp,
                                    tintColor = accent.copy(alpha = 0.16f),
                                )
                                .border(
                                    1.dp,
                                    accent.copy(alpha = 0.45f),
                                    RoundedCornerShape(18.dp),
                                )
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                                .testTag("status_banner"),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible =
                uiState.countdownRemaining == 0 &&
                    uiState.drawerSection != DrawerSection.PRO_CONTROLS,
            enter =
                fadeIn(tween(190)) +
                    slideInVertically(
                        animationSpec =
                            spring(
                                dampingRatio = 0.88f,
                                stiffness = Spring.StiffnessMediumLow,
                            )
                    ) { it / 2 },
            exit = fadeOut(tween(130)) + slideOutVertically(animationSpec = tween(130)) { it / 2 },
            modifier = Modifier.align(Alignment.BottomCenter),
        ) {
            LiquidGlassZoomDeck(
                uiState = uiState,
                zoomStateFlow = viewModel.zoomState,
                onZoomDragDelta = viewModel::dragZoomBy,
                onZoomFling = viewModel::flingZoomBy,
                onZoomPresetSelected = viewModel::animateZoomTo,
                onZoomDragStart = viewModel::onZoomDragStart,
                onZoomDragEnd = viewModel::onZoomDragEnd,
                onWheelTouch = viewModel::touchZoomWheel,
                onToggleDial = viewModel::setZoomDialExpanded,
                onSelectMode = viewModel::selectMode,
                onManualIsoChange = viewModel::setManualIso,
                onResetIsoAuto = viewModel::resetIsoAuto,
                onManualShutterChange = viewModel::setManualShutter,
                onResetShutterAuto = viewModel::resetShutterAuto,
                onManualFocusChange = viewModel::setManualFocus,
                onResetAutoFocus = viewModel::resetAutoFocus,
                onSelectWhiteBalance = viewModel::setWhiteBalance,
                onExposureChange = viewModel::setExposureIndex,
                onToggleRawCapture = viewModel::toggleRawCapture,
                onResetAllManual = viewModel::resetAllManualControls,
                onCinematicApertureChange = viewModel::setPortraitAperture,
                onQuickMenuToggle = { viewModel.toggleDrawer(DrawerSection.PRO_CONTROLS) },
                onShutterClick = onShutterClick,
                onFlipCamera = viewModel::flipCamera,
                onOpenGallery = {
                    viewModel.openGallery(if (uiState.capturedItems.isNotEmpty()) 0 else null)
                },
                onTogglePauseRecording = viewModel::togglePauseRecording,
                onCaptureVideoSnapshot = viewModel::captureVideoSnapshot,
            )
        }

        if (uiState.drawerSection == DrawerSection.PRO_CONTROLS && !uiState.isRecording) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = viewModel::closeDrawer,
                        )
                        .testTag("pro_drawer_dismiss_scrim")
            )
        }

        ProDrawerTray(
            uiState = uiState,
            onFlashClick = viewModel::cycleFlash,
            onStabilizationClick = viewModel::cycleStabilizationMode,
            onAspectRatioClick = viewModel::cycleAspectRatio,
            onCycleQuality = viewModel::cycleQuality,
            onToggleGrid = viewModel::toggleGrid,
            onTimerClick = viewModel::cycleTimer,
            onToggleLevel = viewModel::toggleLevel,
            onOpenColorStyles = { viewModel.toggleDrawer(DrawerSection.COLOR_STYLES) },
            onUpdateGlassStyle = viewModel::updateGlassStyle,
            onToggleCinematicMode = viewModel::toggleCinematicMode,
            onToggleHdr = viewModel::toggleHdr,
            onToggleRawCapture = viewModel::toggleRawCapture,
            onSelectLens = viewModel::selectLens,
            onSelectPhotoResolution = viewModel::selectPhotoResolution,
            onSelectVideoResolution = viewModel::setVideoResolution,
            onSelectVideoBitrate = viewModel::setVideoBitrate,
            onSelectStabilization = viewModel::setStabilizationMode,
            onManualIsoChange = viewModel::setManualIso,
            onResetIsoAuto = viewModel::resetIsoAuto,
            onManualShutterChange = viewModel::setManualShutter,
            onResetShutterAuto = viewModel::resetShutterAuto,
            onManualFocusChange = viewModel::setManualFocus,
            onResetAutoFocus = viewModel::resetAutoFocus,
            onSelectWhiteBalance = viewModel::setWhiteBalance,
            onExposureChange = viewModel::setExposureIndex,
            onResetAllManual = viewModel::resetAllManualControls,
            onOpenSettings = viewModel::openSettings,
            onClose = viewModel::closeDrawer,
            modifier =
                Modifier.align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 28.dp),
        )
    }
}

@Composable
private fun LandscapeCameraLayout(
    uiState: CameraUiState,
    viewModel: CameraViewModel,
    onPreviewViewReady: (PreviewView) -> Unit,
    onGlassBackdropUpdated: (ImageBitmap?) -> Unit,
    onShutterClick: () -> Unit,
) {
    val accent = LocalAccentColor.current
    Box(modifier = Modifier.fillMaxSize().background(CameraBlack)) {
        ViewfinderStage(
            uiState = uiState,
            zoomStateFlow = viewModel.zoomState,
            onPreviewViewReady = onPreviewViewReady,
            onGlassBackdropUpdated = onGlassBackdropUpdated,
            onTapFocus = viewModel::onViewfinderTap,
            onLongPressFocusLock = viewModel::onViewfinderLongPress,
            onUnlockFocus = viewModel::unlockFocus,
            onPinchZoom = viewModel::setZoomRatio,
            onPinchZoomStart = viewModel::onPinchZoomStart,
            onPinchZoomEnd = viewModel::onPinchZoomEnd,
            livePhotoBuffer = viewModel.livePhotoBuffer,
            modifier = Modifier.fillMaxSize(),
        )

        Box(modifier = Modifier.fillMaxSize().padding(end = 152.dp)) {
            Column(modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
                TopControlBar(
                    uiState = uiState,
                    onFlashClick = viewModel::cycleFlash,
                    onToggleHdr = viewModel::toggleHdr,
                    onLivePhotoToggle = viewModel::toggleLivePhoto,
                    onFormatBadgeClick = viewModel::cycleTopFormatBadge,
                    onStabilizationClick = viewModel::cycleStabilizationMode,
                    onColorStylesToggle = { viewModel.toggleDrawer(DrawerSection.COLOR_STYLES) },
                    onOpenSettings = viewModel::openSettings,
                )
                ProDrawerTray(
                    uiState = uiState,
                    onFlashClick = viewModel::cycleFlash,
                    onStabilizationClick = viewModel::cycleStabilizationMode,
                    onAspectRatioClick = viewModel::cycleAspectRatio,
                    onCycleQuality = viewModel::cycleQuality,
                    onToggleGrid = viewModel::toggleGrid,
                    onTimerClick = viewModel::cycleTimer,
                    onToggleLevel = viewModel::toggleLevel,
                    onOpenColorStyles = { viewModel.toggleDrawer(DrawerSection.COLOR_STYLES) },
                    onUpdateGlassStyle = viewModel::updateGlassStyle,
                    onToggleCinematicMode = viewModel::toggleCinematicMode,
                    onToggleHdr = viewModel::toggleHdr,
                    onToggleRawCapture = viewModel::toggleRawCapture,
                    onSelectLens = viewModel::selectLens,
                    onSelectPhotoResolution = viewModel::selectPhotoResolution,
                    onSelectVideoResolution = viewModel::setVideoResolution,
                    onSelectVideoBitrate = viewModel::setVideoBitrate,
                    onSelectStabilization = viewModel::setStabilizationMode,
                    onManualIsoChange = viewModel::setManualIso,
                    onResetIsoAuto = viewModel::resetIsoAuto,
                    onManualShutterChange = viewModel::setManualShutter,
                    onResetShutterAuto = viewModel::resetShutterAuto,
                    onManualFocusChange = viewModel::setManualFocus,
                    onResetAutoFocus = viewModel::resetAutoFocus,
                    onSelectWhiteBalance = viewModel::setWhiteBalance,
                    onExposureChange = viewModel::setExposureIndex,
                    onResetAllManual = viewModel::resetAllManualControls,
                    onOpenSettings = viewModel::openSettings,
                    onClose = viewModel::closeDrawer,
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp),
                )
                ColorStylesSheet(
                    uiState = uiState,
                    onSelectFilter = viewModel::setFilter,
                    onSelectColorTint = viewModel::setColorTintMode,
                    onToggleFilterEnabled = viewModel::setFilterEnabled,
                    onUpdateConfig = viewModel::updateColorGradingConfig,
                    onReset = viewModel::resetColorStyle,
                    onClose = viewModel::closeDrawer,
                )

                AnimatedVisibility(
                    visible = uiState.statusBanner != null,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                    modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp),
                ) {
                    uiState.statusBanner?.let { msg ->
                        Text(
                            text = msg,
                            style =
                                MaterialTheme.typography.labelMedium.copy(
                                    shadow = LiquidTextShadow
                                ),
                            color = accent,
                            fontWeight = FontWeight.SemiBold,
                            modifier =
                                Modifier.liquidGlassSurface(
                                        shape = RoundedCornerShape(18.dp),
                                        cornerRadius = 18.dp,
                                        tintColor = accent.copy(alpha = 0.16f),
                                    )
                                    .border(
                                        1.dp,
                                        accent.copy(alpha = 0.45f),
                                        RoundedCornerShape(18.dp),
                                    )
                                    .padding(horizontal = 14.dp, vertical = 6.dp)
                                    .testTag("status_banner"),
                        )
                    }
                }
            }

            if (uiState.countdownRemaining == 0) {
                LandscapeZoomBar(
                    zoomStateFlow = viewModel.zoomState,
                    zoomStops = uiState.zoomStops,
                    accent = accent,
                    onAnimateZoomTo = viewModel::animateZoomTo,
                    onSetZoomRatio = viewModel::setZoomRatio,
                    onZoomInteractionEnd = viewModel::onPinchZoomEnd,
                    modifier =
                        Modifier.align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = 14.dp)
                            .widthIn(max = 420.dp),
                )
            }
        }

        CinematicGlassPanel(
            shape = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp),
            cornerRadius = 28.dp,
            blurRadius = 22.dp,
            modifier =
                Modifier.align(Alignment.CenterEnd)
                    .width(148.dp)
                    .fillMaxHeight(),
        ) {
            Column(
                modifier =
                    Modifier.fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(vertical = 16.dp, horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    CameraMode.entries.forEach { mode ->
                        val selected = mode == uiState.mode
                        val raw = stringResource(mode.labelRes)
                        val title =
                            raw.lowercase(Locale.getDefault()).replaceFirstChar {
                                it.titlecase(Locale.getDefault())
                            }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) accent else CameraTextSecondary,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            modifier =
                                Modifier.clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !uiState.isRecording) {
                                        viewModel.selectMode(mode)
                                    }
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    IosShutterButton(
                        isVideoMode = uiState.mode.isVideoMode,
                        isRecording = uiState.isRecording,
                        isCountdownActive = uiState.countdownRemaining > 0,
                        enabled = uiState.cameraAvailable && !uiState.isCapturing,
                        onClick = onShutterClick,
                    )

                    if (!uiState.isRecording) {
                        val menuOpen = uiState.drawerSection == DrawerSection.PRO_CONTROLS
                        Box(
                            modifier =
                                Modifier.minimumInteractiveComponentSize()
                                    .size(40.dp)
                                    .liquidGlassSurface(
                                        shape = CircleShape,
                                        cornerRadius = 20.dp,
                                        tintColor =
                                            if (menuOpen) accent.copy(alpha = 0.24f)
                                            else Color(0x34FFFFFF),
                                    )
                                    .liquidPressClickable {
                                        viewModel.toggleDrawer(DrawerSection.PRO_CONTROLS)
                                    }
                                    .testTag("landscape_pro_drawer_toggle"),
                            contentAlignment = Alignment.Center,
                        ) {
                            SixDotGridGlyph(
                                color = if (menuOpen) accent else CameraTextPrimary
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val latest = uiState.capturedItems.firstOrNull()
                    Box(
                        modifier =
                            Modifier.minimumInteractiveComponentSize()
                                .size(44.dp)
                                .liquidGlassSurface(
                                    shape = RoundedCornerShape(12.dp),
                                    cornerRadius = 12.dp,
                                )
                                .clickable(enabled = !uiState.isRecording) {
                                    viewModel.openGallery(
                                        if (uiState.capturedItems.isNotEmpty()) 0 else null
                                    )
                                }
                                .testTag("landscape_gallery_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (latest != null) {
                            AsyncImage(
                                model = latest.uri,
                                contentDescription = stringResource(R.string.cd_gallery_preview),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = stringResource(R.string.cd_gallery_preview),
                                tint = CameraTextMuted,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Box(
                        modifier =
                            Modifier.minimumInteractiveComponentSize()
                                .size(44.dp)
                                .liquidGlassSurface(
                                    shape = CircleShape,
                                    cornerRadius = 22.dp,
                                )
                                .clickable(enabled = !uiState.isRecording) { viewModel.flipCamera() }
                                .testTag("landscape_flip_button"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Cached,
                            contentDescription = stringResource(R.string.cd_flip_camera),
                            tint = CameraTextPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraPermissionPrompt(
    accent: Color,
    onRequestPermission: () -> Unit,
) {
    Box(
        modifier =
            Modifier.fillMaxSize()
                .background(CameraBlack)
                .padding(24.dp)
                .statusBarsPadding()
                .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier =
                Modifier.widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(CameraSurface)
                    .border(1.dp, CameraGlassBorder, RoundedCornerShape(28.dp))
                    .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier =
                    Modifier.size(72.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.5.dp, accent.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.PhotoCamera,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(34.dp),
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = stringResource(R.string.permission_title),
                style = MaterialTheme.typography.titleLarge,
                color = CameraTextPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.permission_description),
                style = MaterialTheme.typography.bodyLarge,
                color = CameraTextSecondary,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.audio_permission_note),
                style = MaterialTheme.typography.bodyMedium,
                color = CameraTextMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onRequestPermission,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = CameraBlack,
                    ),
                shape = RoundedCornerShape(24.dp),
                modifier =
                    Modifier.fillMaxWidth()
                        .height(50.dp)
                        .testTag("grant_camera_permission_button"),
            ) {
                Text(
                    text = stringResource(R.string.permission_grant_button),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun LandscapeZoomBar(
    zoomStateFlow: StateFlow<ZoomControllerState>,
    zoomStops: List<Float>,
    accent: Color,
    onAnimateZoomTo: (Float) -> Unit,
    onSetZoomRatio: (Float) -> Unit,
    onZoomInteractionEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val zoomState by zoomStateFlow.collectAsStateWithLifecycle()
    val minZ = zoomState.minZoomRatio.coerceAtLeast(0.5f)
    val maxZ = zoomState.maxZoomRatio.coerceAtLeast(minZ + 0.5f)

    Row(
        modifier =
            modifier
                .liquidGlassSurface(
                    shape = RoundedCornerShape(24.dp),
                    cornerRadius = 24.dp,
                )
                .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        zoomStops.forEach { stop ->
            val active =
                zoomStops.size == 1 ||
                    if (stop < 1f) {
                        zoomState.zoomRatio <= 0.72f
                    } else {
                        kotlin.math.abs(zoomState.zoomRatio - stop) <= (stop * 0.14f).coerceAtLeast(0.25f)
                    }
            Text(
                text = "${formatZoomLabel(stop)}x",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (active) accent else CameraTextPrimary,
                modifier =
                    Modifier.clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) accent.copy(alpha = 0.22f)
                            else Color.Transparent
                        )
                        .liquidPressClickable { onAnimateZoomTo(stop) }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Slider(
            value = zoomState.zoomRatio.coerceIn(minZ, maxZ),
            onValueChange = onSetZoomRatio,
            onValueChangeFinished = onZoomInteractionEnd,
            valueRange = minZ..maxZ,
            colors =
                SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent,
                    inactiveTrackColor = CameraGlassBorder,
                ),
            modifier = Modifier.weight(1f).testTag("landscape_zoom_slider"),
        )
        Text(
            text = "${formatZoomLabel(zoomState.zoomRatio)}x",
            style = MaterialTheme.typography.labelLarge,
            color = accent,
        )
    }
}
