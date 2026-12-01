package com.example.model

import android.hardware.camera2.CaptureRequest
import android.net.Uri
import androidx.annotation.StringRes
import com.example.R

enum class CameraMode(@StringRes val labelRes: Int) {
    CINEMATIC(R.string.mode_cinematic),
    VIDEO(R.string.mode_video),
    PHOTO(R.string.mode_photo),
    PRO(R.string.mode_pro);

    val isVideoMode: Boolean
        get() = this == VIDEO || this == CINEMATIC
}

enum class FlashMode(@StringRes val labelRes: Int) {
    OFF(R.string.flash_off),
    AUTO(R.string.flash_auto),
    ON(R.string.flash_on);

    fun next(): FlashMode =
        when (this) {
            OFF -> AUTO
            AUTO -> ON
            ON -> OFF
        }
}

enum class TimerDuration(val seconds: Int, @StringRes val labelRes: Int) {
    OFF(0, R.string.timer_off),
    THREE(3, R.string.timer_3s),
    TEN(10, R.string.timer_10s);

    fun next(): TimerDuration =
        when (this) {
            OFF -> THREE
            THREE -> TEN
            TEN -> OFF
        }
}

enum class AspectRatioOption(val label: String, val ratioPortrait: Float) {
    FOUR_THREE("4:3", 3f / 4f),
    SIXTEEN_NINE("16:9", 9f / 16f),
    SQUARE("1:1", 1f);

    fun next(): AspectRatioOption =
        when (this) {
            FOUR_THREE -> SIXTEEN_NINE
            SIXTEEN_NINE -> SQUARE
            SQUARE -> FOUR_THREE
        }
}

enum class GridStyle(val label: String) {
    OFF("Off"),
    RULE_OF_THIRDS("3×3 Thirds"),
    GOLDEN_RATIO("Golden Ratio"),
    SQUARE_4X4("4×4 Grid"),
    CROSSHAIR("Center Crosshair"),
}

enum class AppThemeOption(val label: String) {
    OBSIDIAN_GOLD("Obsidian Gold"),
    CINEMA_ORANGE("Cinema Orange"),
    CHARCOAL_SLATE("Charcoal Slate"),
}

enum class SaveLocationOption(
    val label: String,
    val imageRelativePath: String,
    val videoRelativePath: String,
) {
    ZOOMIFY_PRO("Pictures/ZoomifyPro", "Pictures/ZoomifyPro", "Movies/ZoomifyPro"),
    DCIM_ZOOMIFY("DCIM/ZoomifyPro", "DCIM/ZoomifyPro", "DCIM/ZoomifyPro"),
    APERTURE("Pictures/Aperture", "Pictures/Aperture", "Movies/Aperture"),
}

enum class PhotoFilter(
    @StringRes val labelRes: Int,
    val colorMatrixValues: FloatArray?,
    val swatchStartHex: Long,
    val swatchEndHex: Long,
) {
    ORIGINAL(R.string.filter_original, null, 0xFF5A6578, 0xFF93A5B8),
    CINEMATIC(
        R.string.filter_cinematic,
        floatArrayOf(
            1.14f, -0.02f, -0.04f, 0f, -6f,
            0.00f, 1.08f, 0.02f, 0f, -4f,
            -0.02f, 0.04f, 1.12f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF1D3557,
        0xFFE76F51,
    ),
    GOLDEN_HOUR(
        R.string.filter_golden_hour,
        floatArrayOf(
            1.24f, 0.06f, -0.04f, 0f, 14f,
            0.04f, 1.08f, -0.02f, 0f, 6f,
            -0.04f, 0f, 0.80f, 0f, -12f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFFFF595E,
        0xFFFFCA3A,
    ),
    TEAL_ORANGE(
        R.string.filter_teal_orange,
        floatArrayOf(
            1.22f, -0.04f, -0.06f, 0f, 8f,
            -0.02f, 1.06f, 0.04f, 0f, 2f,
            -0.04f, 0.08f, 1.16f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF00B4D8,
        0xFFFF7B00,
    ),
    COOL_MATTE(
        R.string.filter_cool_matte,
        floatArrayOf(
            0.88f, 0.02f, 0.04f, 0f, 8f,
            0.01f, 0.98f, 0.04f, 0f, 10f,
            0.04f, 0.06f, 1.10f, 0f, 16f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF457B9D,
        0xFFA8DADC,
    ),
    WARM_FILM(
        R.string.filter_warm_film,
        floatArrayOf(
            1.14f, 0.04f, 0.02f, 0f, 12f,
            0.02f, 1.03f, 0.02f, 0f, 6f,
            0.01f, 0.02f, 0.88f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFFD4A373,
        0xFFE9C46A,
    ),
    BLEACH_BYPASS(
        R.string.filter_bleach_bypass,
        floatArrayOf(
            0.78f, 0.34f, 0.08f, 0f, -14f,
            0.24f, 0.84f, 0.12f, 0f, -14f,
            0.18f, 0.30f, 0.72f, 0f, -12f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF495057,
        0xFFCED4DA,
    ),
    MONO_CLASSIC(
        R.string.filter_mono_classic,
        floatArrayOf(
            0.34f, 0.58f, 0.14f, 0f, -16f,
            0.34f, 0.58f, 0.14f, 0f, -16f,
            0.34f, 0.58f, 0.14f, 0f, -16f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF141414,
        0xFF8C8C8C,
    ),
    AMBER(
        R.string.filter_amber,
        floatArrayOf(
            1.16f, 0.05f, 0f, 0f, 12f,
            0.03f, 1.04f, 0f, 0f, 4f,
            0f, 0f, 0.84f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFFFF9F1C,
        0xFFE76F51,
    ),
    ROSE_GOLD(
        R.string.filter_rose_gold,
        floatArrayOf(
            1.16f, 0.02f, 0.04f, 0f, 10f,
            0.02f, 0.96f, 0.04f, 0f, 0f,
            0.04f, 0.02f, 1.06f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFFFF8FAB,
        0xFFFB6F92,
    ),
    EMERALD(
        R.string.filter_emerald,
        floatArrayOf(
            0.88f, 0.04f, 0f, 0f, -6f,
            0.03f, 1.16f, 0.03f, 0f, 6f,
            0.02f, 0.06f, 1.04f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF2EC4B6,
        0xFF1B7F6B,
    ),
    CYBER_BLUE(
        R.string.filter_cyber_blue,
        floatArrayOf(
            0.86f, 0.04f, 0.12f, 0f, -4f,
            0.02f, 1.08f, 0.08f, 0f, 4f,
            0.08f, 0.10f, 1.24f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF3A86FF,
        0xFF7209B7,
    ),
    VIVID(
        R.string.filter_vivid,
        floatArrayOf(
            1.22f, -0.08f, -0.04f, 0f, 4f,
            -0.05f, 1.20f, -0.05f, 0f, 4f,
            -0.04f, -0.08f, 1.24f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFFFF6B35,
        0xFF00B4D8,
    ),
    DRAMATIC(
        R.string.filter_dramatic,
        floatArrayOf(
            1.18f, -0.05f, -0.05f, 0f, -14f,
            -0.05f, 1.15f, -0.05f, 0f, -14f,
            -0.05f, -0.05f, 1.12f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF2B2D42,
        0xFF8D99AE,
    ),
    KODAK_PORTRA(
        R.string.filter_kodak_portra,
        floatArrayOf(
            1.08f, 0.04f, 0.01f, 0f, 10f,
            0.02f, 1.04f, 0.02f, 0f, 8f,
            0.01f, 0.03f, 0.96f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFFE6B89C,
        0xFFFAD2B8,
    ),
    FUJI_VELVIA(
        R.string.filter_fuji_velvia,
        floatArrayOf(
            1.28f, -0.08f, -0.04f, 0f, -4f,
            -0.06f, 1.24f, -0.06f, 0f, -2f,
            -0.04f, -0.06f, 1.30f, 0f, 2f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF00BBF9,
        0xFFF15BB5,
    ),
    NOIR_SILVER(
        R.string.filter_noir_silver,
        floatArrayOf(
            0.30f, 0.59f, 0.11f, 0f, -22f,
            0.30f, 0.59f, 0.11f, 0f, -22f,
            0.30f, 0.59f, 0.11f, 0f, -18f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFF0D0F14,
        0xFF6B7280,
    ),
    SUNSET_GLOW(
        R.string.filter_sunset_glow,
        floatArrayOf(
            1.22f, 0.08f, -0.04f, 0f, 14f,
            0.03f, 1.02f, -0.02f, 0f, 4f,
            -0.04f, 0.02f, 0.88f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        ),
        0xFFFF4D6D,
        0xFFFF9E00,
    ),
}

enum class ColorTintMode(
    @StringRes val labelRes: Int,
    val previewHex: Long,
    val redBias: Float,
    val greenBias: Float,
    val blueBias: Float,
) {
    NONE(R.string.tint_none, 0xFF707888, 0f, 0f, 0f),
    CRIMSON(R.string.tint_crimson, 0xFFE63946, 0.34f, -0.14f, -0.16f),
    WARM_CORAL(R.string.tint_warm_coral, 0xFFFF6F61, 0.30f, 0.02f, -0.14f),
    SUNSET(R.string.tint_sunset, 0xFFFF6B35, 0.32f, 0.08f, -0.24f),
    AMBER_GOLD(R.string.tint_gold, 0xFFFFB703, 0.28f, 0.16f, -0.26f),
    LIME(R.string.tint_lime, 0xFF9EF01A, 0.04f, 0.28f, -0.24f),
    MINT(R.string.tint_mint, 0xFF52E5A7, -0.16f, 0.28f, 0.08f),
    EMERALD(R.string.tint_emerald, 0xFF10B981, -0.20f, 0.28f, 0.04f),
    TEAL(R.string.tint_teal, 0xFF00B4D8, -0.24f, 0.14f, 0.24f),
    CYAN_ICE(R.string.tint_cyan_ice, 0xFF72EFDD, -0.22f, 0.16f, 0.28f),
    OCEAN(R.string.tint_ocean, 0xFF0077B6, -0.22f, 0.02f, 0.30f),
    COBALT(R.string.tint_cobalt, 0xFF3A86FF, -0.16f, -0.02f, 0.34f),
    INDIGO(R.string.tint_indigo, 0xFF5E60CE, -0.04f, -0.14f, 0.32f),
    LAVENDER(R.string.tint_lavender, 0xFFB892FF, 0.10f, -0.08f, 0.28f),
    VIOLET(R.string.tint_violet, 0xFF9D4EDD, 0.16f, -0.18f, 0.30f),
    MAGENTA(R.string.tint_magenta, 0xFFE040FB, 0.28f, -0.20f, 0.24f),
    ROSE(R.string.tint_rose, 0xFFFF5D8F, 0.30f, -0.10f, 0.12f),
    PEACH(R.string.tint_peach, 0xFFFF9E7D, 0.26f, 0.09f, -0.08f),
    SEPIA(R.string.tint_sepia, 0xFFC68B59, 0.22f, 0.08f, -0.26f),
    CYBER_NEON(R.string.tint_cyber_neon, 0xFF00F5D4, -0.18f, 0.24f, 0.22f),
}

data class ColorGradingConfig(
    val tone: Float = 0f,         // -1f (deep rich contrast) .. +1f (lifted airy)
    val warmth: Float = 0f,       // -1f (cool cyan) .. +1f (warm amber)
    val saturation: Float = 0f,   // -1f (muted) .. +1f (vibrant)
    val intensity: Float = 1f,    // 0f .. 1f master blend for preset
    val tintMode: ColorTintMode = ColorTintMode.NONE,
    val tintIntensity: Float = 0.48f,
    val brightness: Float = 0f,   // -1f .. +1f exposure offset
    val contrast: Float = 0f,     // -1f .. +1f contrast boost/soften
    val tintBalance: Float = 0f,  // -1f (green) .. +1f (magenta)
    val fade: Float = 0f,         // 0f .. 1f film matte black lift
    val redBalance: Float = 0f,   // -1f .. +1f red channel balance
    val greenBalance: Float = 0f, // -1f .. +1f green channel balance
    val blueBalance: Float = 0f,  // -1f .. +1f blue channel balance
) {
    val isNeutral: Boolean
        get() =
            kotlin.math.abs(tone) < 0.01f &&
                kotlin.math.abs(warmth) < 0.01f &&
                kotlin.math.abs(saturation) < 0.01f &&
                intensity >= 0.99f &&
                tintMode == ColorTintMode.NONE &&
                kotlin.math.abs(brightness) < 0.01f &&
                kotlin.math.abs(contrast) < 0.01f &&
                kotlin.math.abs(tintBalance) < 0.01f &&
                fade < 0.01f &&
                kotlin.math.abs(redBalance) < 0.01f &&
                kotlin.math.abs(greenBalance) < 0.01f &&
                kotlin.math.abs(blueBalance) < 0.01f
}

enum class PortraitLighting(@StringRes val labelRes: Int) {
    NATURAL(R.string.portrait_natural),
    STUDIO(R.string.portrait_studio),
    CONTOUR(R.string.portrait_contour),
    STAGE(R.string.portrait_stage),
    STAGE_MONO(R.string.portrait_stage_mono),
    HIGH_KEY_MONO(R.string.portrait_high_key),
}

enum class PortraitBlurStyle(@StringRes val labelRes: Int) {
    CREAMY(R.string.blur_creamy),
    SWIRL(R.string.blur_swirl),
    TILT_SHIFT(R.string.blur_tilt_shift),
    ANAMORPHIC(R.string.blur_anamorphic),
    RADIAL_ZOOM(R.string.blur_radial_zoom),
    DREAMY_GLOW(R.string.blur_dreamy_glow),
}

enum class FocusLockState {
    IDLE,
    FOCUSING,
    LOCKED,
}

enum class VideoResolutionOption(
    val resLabel: String,
    val fpsLabel: String,
    val targetFps: Int,
) {
    HD_24("720P", "24", 24),
    HD_30("720P", "30", 30),
    HD_60("720P", "60", 60),
    FHD_24("1080P", "24", 24),
    FHD_30("1080P", "30", 30),
    FHD_60("1080P", "60", 60),
    FHD_120("1080P", "120", 120),
    UHD_24("4K", "24", 24),
    UHD_30("4K", "30", 30),
    UHD_60("4K", "60", 60),
    UHD_120("4K", "120", 120);

    val displayText: String
        get() = "$resLabel · $fpsLabel FPS"
}

enum class VideoBitrateOption(
    val label: String,
    val bitrateBps: Int,
) {
    STANDARD("Std", 12_000_000),
    HIGH("High", 24_000_000),
    PRO_CINEMA("Cinema", 48_000_000),
}

enum class VideoStabilizationMode(@StringRes val labelRes: Int) {
    OFF(R.string.stab_off),
    OIS(R.string.stab_ois),
    STEADY(R.string.stab_eis),
    GYRO(R.string.stab_gyro);

    fun next(): VideoStabilizationMode =
        when (this) {
            OFF -> OIS
            OIS -> STEADY
            STEADY -> GYRO
            GYRO -> OFF
        }
}

enum class WhiteBalanceMode(
    val label: String,
    val camera2Mode: Int,
) {
    AUTO("Auto", CaptureRequest.CONTROL_AWB_MODE_AUTO),
    DAYLIGHT("Day", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT),
    CLOUDY("Cloudy", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
    TUNGSTEN("Tungsten", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT),
    FLUORESCENT("Fluor", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT),
    SHADE("Shade", CaptureRequest.CONTROL_AWB_MODE_SHADE),
}

data class CameraLensOption(
    val cameraId: String,
    val label: String,
    val focalLengthMm: Float,
    val isFront: Boolean,
)

data class PhotoResolutionOption(
    val width: Int,
    val height: Int,
    val label: String,
)

data class ManualControlsState(
    val isIsoAuto: Boolean = true,
    val isoValue: Int = 200,
    val isShutterAuto: Boolean = true,
    val shutterSpeedNs: Long = 8_333_333L, // 1/120s
    val isManualFocus: Boolean = false,
    val focusDistanceDiopters: Float = 0f,
    val whiteBalance: WhiteBalanceMode = WhiteBalanceMode.AUTO,
) {
    val isManualExposureActive: Boolean
        get() = !isIsoAuto || !isShutterAuto

    val hasAnyManualOverride: Boolean
        get() =
            isManualExposureActive ||
                isManualFocus ||
                whiteBalance != WhiteBalanceMode.AUTO
}

enum class DrawerSection {
    NONE,
    PRO_CONTROLS,
    FILTERS,
    COLOR_STYLES,
}

enum class GalleryFilterTab(@StringRes val labelRes: Int) {
    ALL(R.string.gallery_tab_all),
    PHOTOS(R.string.gallery_tab_photos),
    VIDEOS(R.string.gallery_tab_videos),
}

data class CapturedMedia(
    val uri: Uri,
    val isVideo: Boolean,
    val displayName: String,
    val timestampMs: Long,
    val width: Int = 0,
    val height: Int = 0,
    val modeLabel: String = "PHOTO",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L,
    val mimeType: String = "",
    val relativePath: String = "",
    val isoLabel: String? = null,
    val shutterLabel: String? = null,
    val focalLengthLabel: String? = null,
    val apertureLabel: String? = null,
    val livePhotoFramesDir: String? = null,
) {
    val isLivePhoto: Boolean
        get() = !livePhotoFramesDir.isNullOrBlank()
}

data class AppSettings(
    val photoQualityPercent: Int = 95,
    val preferredVideoResolution: VideoResolutionOption = VideoResolutionOption.FHD_30,
    val gridStyle: GridStyle = GridStyle.RULE_OF_THIRDS,
    val defaultCameraFront: Boolean = false,
    val defaultStabilization: VideoStabilizationMode = VideoStabilizationMode.OFF,
    val saveLocation: SaveLocationOption = SaveLocationOption.ZOOMIFY_PRO,
    val shutterSoundEnabled: Boolean = true,
    val timerSoundEnabled: Boolean = true,
    val appTheme: AppThemeOption = AppThemeOption.OBSIDIAN_GOLD,
    val defaultHdrEnabled: Boolean = false,
    val glassBlurLevel: Float = 0.62f,
    val glassLiquidLevel: Float = 0.68f,
)

data class CameraCapabilities(
    val activeCameraId: String = "",
    val hasBackCamera: Boolean = true,
    val hasFrontCamera: Boolean = true,
    val hasFlashUnit: Boolean = false,
    val minZoomRatio: Float = 1f,
    val maxZoomRatio: Float = 10f,
    val hardwareMinZoomRatio: Float = 1f,
    val hardwareMaxZoomRatio: Float = 10f,
    val ultraWideLensId: String? = null,
    val wideLensId: String? = null,
    val exposureMinIndex: Int = -12,
    val exposureMaxIndex: Int = 12,
    val exposureStepEv: Float = 0.25f,
    val supportsVideoRecording: Boolean = true,
    val supportsHighSpeedVideo: Boolean = false,
    val supports4k: Boolean = false,
    val maxSupportedFps: Int = 30,
    val supportsVideoStabilization: Boolean = false,
    val supportsOis: Boolean = false,
    val supportedVideoOptions: List<VideoResolutionOption> = listOf(VideoResolutionOption.FHD_30),
    val supportsManualSensor: Boolean = false,
    val isoMin: Int = 100,
    val isoMax: Int = 3200,
    val exposureTimeMinNs: Long = 100_000L,
    val exposureTimeMaxNs: Long = 250_000_000L,
    val minFocusDistanceDiopters: Float = 0f,
    val supportedWhiteBalances: List<WhiteBalanceMode> = listOf(WhiteBalanceMode.AUTO),
    val availableLenses: List<CameraLensOption> = emptyList(),
    val supportedPhotoResolutions: List<PhotoResolutionOption> = emptyList(),
    val supportsRawCapture: Boolean = false,
    val supportsHdrSceneMode: Boolean = false,
    val supportsHdrVideo10Bit: Boolean = false,
    val hardwareLevelLabel: String = "LIMITED",
) {
    val supports4k60: Boolean
        get() = VideoResolutionOption.UHD_60 in supportedVideoOptions

    val supports1080p120: Boolean
        get() = VideoResolutionOption.FHD_120 in supportedVideoOptions
}

data class FocusPointUi(
    val normalizedX: Float,
    val normalizedY: Float,
    val id: Long,
)

data class CameraUiState(
    val mode: CameraMode = CameraMode.PHOTO,
    val isFrontCamera: Boolean = false,
    val selectedLensId: String? = null,
    val flashMode: FlashMode = FlashMode.OFF,
    val timerDuration: TimerDuration = TimerDuration.OFF,
    val aspectRatio: AspectRatioOption = AspectRatioOption.FOUR_THREE,
    val videoResolution: VideoResolutionOption = VideoResolutionOption.FHD_30,
    val videoBitrate: VideoBitrateOption = VideoBitrateOption.HIGH,
    val stabilizationMode: VideoStabilizationMode = VideoStabilizationMode.OFF,
    val isFilterEnabled: Boolean = true,
    val activeFilter: PhotoFilter = PhotoFilter.ORIGINAL,
    val colorGrading: ColorGradingConfig = ColorGradingConfig(),
    val portraitLighting: PortraitLighting = PortraitLighting.NATURAL,
    val portraitBlurStyle: PortraitBlurStyle = PortraitBlurStyle.CREAMY,
    val portraitAperture: Float = 2.4f,
    val showPortraitDepthSlider: Boolean = false,
    val gridStyle: GridStyle = GridStyle.RULE_OF_THIRDS,
    val showLevel: Boolean = true,
    val drawerSection: DrawerSection = DrawerSection.NONE,
    val manualControls: ManualControlsState = ManualControlsState(),
    val selectedPhotoResolution: PhotoResolutionOption? = null,
    val rawCaptureEnabled: Boolean = false,
    val hdrEnabled: Boolean = false,
    val isLivePhotoEnabled: Boolean = false,
    val zoomRatio: Float = 1f,
    val zoomVelocity: Float = 0f,
    val isZoomDialExpanded: Boolean = false,
    val exposureIndex: Int = 0,
    val showExposureSlider: Boolean = false,
    val focusPoint: FocusPointUi? = null,
    val portraitFocalPoint: FocusPointUi = FocusPointUi(0.5f, 0.43f, 0L),
    val isFocusLocked: Boolean = false,
    val focusLockState: FocusLockState = FocusLockState.IDLE,
    val countdownRemaining: Int = 0,
    val isCapturing: Boolean = false,
    val isRecording: Boolean = false,
    val isRecordingPaused: Boolean = false,
    val recordingElapsedMs: Long = 0L,
    val shutterFlashTick: Long = 0L,
    val screenFlashActive: Boolean = false,
    val capabilities: CameraCapabilities = CameraCapabilities(),
    val capturedItems: List<CapturedMedia> = emptyList(),
    val isGalleryOpen: Boolean = false,
    val gallerySelectedIndex: Int? = null,
    val isSettingsOpen: Boolean = false,
    val appSettings: AppSettings = AppSettings(),
    val statusBanner: String? = null,
    val rollDegrees: Float = 0f,
    val continuousRollDegrees: Float = 0f,
    val hasAccelerometer: Boolean = false,
    val cameraAvailable: Boolean = true,
) {
    val showGrid: Boolean
        get() = gridStyle != GridStyle.OFF

    val hasCustomColorStyle: Boolean
        get() =
            isFilterEnabled &&
                (activeFilter != PhotoFilter.ORIGINAL ||
                    colorGrading.tintMode != ColorTintMode.NONE ||
                    kotlin.math.abs(colorGrading.tone) >= 0.02f ||
                    kotlin.math.abs(colorGrading.warmth) >= 0.02f ||
                    kotlin.math.abs(colorGrading.saturation) >= 0.02f ||
                    kotlin.math.abs(colorGrading.brightness) >= 0.02f ||
                    kotlin.math.abs(colorGrading.contrast) >= 0.02f ||
                    kotlin.math.abs(colorGrading.tintBalance) >= 0.02f ||
                    colorGrading.fade >= 0.02f ||
                    kotlin.math.abs(colorGrading.redBalance) >= 0.02f ||
                    kotlin.math.abs(colorGrading.greenBalance) >= 0.02f ||
                    kotlin.math.abs(colorGrading.blueBalance) >= 0.02f)

    val effectiveAspectRatio: AspectRatioOption
        get() =
            when (mode) {
                CameraMode.VIDEO, CameraMode.CINEMATIC -> AspectRatioOption.SIXTEEN_NINE
                CameraMode.PHOTO, CameraMode.PRO -> aspectRatio
            }

    val exposureEv: Float
        get() = exposureIndex * capabilities.exposureStepEv

    val zoomStops: List<Float>
        get() {
            val minZ = capabilities.minZoomRatio
            val maxZ = capabilities.maxZoomRatio
            val minStop =
                if (minZ <= 0.72f) {
                    if (minZ <= 0.56f) 0.5f else (minZ * 10f).toInt() / 10f
                } else {
                    1.0f
                }
            val maxStop =
                when {
                    maxZ >= 9.5f -> 10.0f
                    maxZ >= 1.8f -> (maxZ * 10f).toInt() / 10f
                    else -> minStop
                }
            return if (kotlin.math.abs(maxStop - minStop) < 0.1f) {
                listOf(minStop)
            } else {
                listOf(minStop, maxStop)
            }
        }
}
