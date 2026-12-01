package com.example

import androidx.camera.video.Recorder
import com.example.camera.hasExplicitFrameDurationCapForFps
import com.example.camera.hasPositiveFrameDurationForFps
import com.example.camera.mapUiZoomToHardwareZoom
import com.example.camera.pickBestFpsPair
import com.example.camera.resolveVideoCapabilitiesSource
import com.example.camera.shouldAllowCodecVideoFallback
import com.example.media.BoundedRingBuffer
import com.example.media.ColorGradingUtils
import com.example.model.AppSettings
import com.example.model.AspectRatioOption
import com.example.model.CameraCapabilities
import com.example.model.CameraMode
import com.example.model.CameraUiState
import com.example.model.ColorGradingConfig
import com.example.model.ColorTintMode
import com.example.model.PhotoFilter
import com.example.model.VideoResolutionOption
import com.example.model.VideoStabilizationMode
import com.example.ui.components.computeAspectFrameBounds
import com.example.ui.components.generateZoomWheelTicks
import com.example.ui.formatShutterLabel
import kotlin.math.ln
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun allEightPrimaryCinematicFiltersAreAvailable() {
        val primary = PhotoFilter.entries.take(8)
        assertEquals(
            listOf(
                PhotoFilter.ORIGINAL,
                PhotoFilter.CINEMATIC,
                PhotoFilter.GOLDEN_HOUR,
                PhotoFilter.TEAL_ORANGE,
                PhotoFilter.COOL_MATTE,
                PhotoFilter.WARM_FILM,
                PhotoFilter.BLEACH_BYPASS,
                PhotoFilter.MONO_CLASSIC,
            ),
            primary,
        )
    }

    @Test
    fun shutterFormattingFormatsFractionsAndSeconds() {
        assertEquals("1/1000s", formatShutterLabel(1_000_000L))
        assertEquals("1/60s", formatShutterLabel(16_666_667L))
        assertEquals("1.5s", formatShutterLabel(1_500_000_000L))
    }

    @Test
    fun modeAndAspectRatioConstraintsAreConsistent() {
        assertEquals(
            listOf(CameraMode.CINEMATIC, CameraMode.VIDEO, CameraMode.PHOTO, CameraMode.PRO),
            CameraMode.entries,
        )
        assertTrue(CameraMode.VIDEO.isVideoMode)
        assertTrue(CameraMode.CINEMATIC.isVideoMode)
        assertFalse(CameraMode.PHOTO.isVideoMode)
        assertFalse(CameraMode.PRO.isVideoMode)
        assertEquals(AspectRatioOption.SQUARE, AspectRatioOption.SIXTEEN_NINE.next())
        assertTrue(VideoResolutionOption.UHD_60.targetFps == 60)
        assertTrue(VideoResolutionOption.FHD_120.targetFps == 120)
        assertEquals(0.8f, ColorGradingConfig(intensity = 0.8f).intensity, 0.001f)
    }

    @Test
    fun fpsRangeMatcherPrefersExact120And60WithoutOvershooting() {
        val hsRanges = listOf(30 to 120, 120 to 120, 30 to 240, 240 to 240)
        assertEquals(120 to 120, pickBestFpsPair(hsRanges, 120, preferConstant = true))

        val aeRanges = listOf(15 to 30, 30 to 30, 30 to 60, 60 to 60)
        assertEquals(60 to 60, pickBestFpsPair(aeRanges, 60, preferConstant = true))
        assertEquals(30 to 60, pickBestFpsPair(listOf(15 to 30, 30 to 60), 60, preferConstant = true))
    }

    @Test
    fun frameDurationHelpersDetect60And120FpsCapabilities() {
        assertTrue(hasPositiveFrameDurationForFps(16_666_666L, 60))
        assertFalse(hasExplicitFrameDurationCapForFps(16_666_666L, 60))

        assertFalse(hasPositiveFrameDurationForFps(33_333_333L, 60))
        assertTrue(hasExplicitFrameDurationCapForFps(33_333_333L, 60))

        assertTrue(hasPositiveFrameDurationForFps(8_333_333L, 120))
        assertFalse(hasPositiveFrameDurationForFps(0L, 60))
        assertFalse(hasExplicitFrameDurationCapForFps(0L, 60))

        val caps =
            CameraCapabilities(
                supportedVideoOptions =
                    listOf(
                        VideoResolutionOption.UHD_60,
                        VideoResolutionOption.FHD_120,
                        VideoResolutionOption.FHD_30,
                    )
            )
        assertTrue(caps.supports4k60)
        assertTrue(caps.supports1080p120)
    }

    @Test
    fun colorTintMatrixSupportsMultiColorModesAndNoneBypass() {
        assertNull(ColorGradingUtils.buildColorTintMatrixValues(ColorTintMode.NONE, 0.8f))
        assertNull(ColorGradingUtils.buildColorTintMatrixValues(ColorTintMode.CRIMSON, 0.0f))

        val crimson = ColorGradingUtils.buildColorTintMatrixValues(ColorTintMode.CRIMSON, 0.65f)
        assertNotNull(crimson)
        assertTrue(crimson!![4] > crimson[14])

        val ocean = ColorGradingUtils.buildColorTintMatrixValues(ColorTintMode.OCEAN, 0.65f)
        assertNotNull(ocean)
        assertTrue(ocean!![14] > ocean[4])
        assertEquals(20, ColorTintMode.entries.size)
    }

    @Test
    fun expandedColorGradingSupportsBrightnessContrastTintFadeAndRgb() {
        val neutralState = CameraUiState()
        assertFalse(neutralState.hasCustomColorStyle)

        val rgbState =
            CameraUiState(
                colorGrading =
                    ColorGradingConfig(
                        brightness = 0.3f,
                        contrast = 0.2f,
                        tintBalance = -0.25f,
                        fade = 0.4f,
                        redBalance = 0.35f,
                        blueBalance = -0.2f,
                    )
            )
        assertTrue(rgbState.hasCustomColorStyle)
        assertFalse(rgbState.colorGrading.isNeutral)
    }

    @Test
    fun aspectFrameBoundsProducesDistinctPortraitFramingForAllOptions() {
        val w = 1080f
        val h = 2400f
        val square = computeAspectFrameBounds(w, h, AspectRatioOption.SQUARE)
        val fourThree = computeAspectFrameBounds(w, h, AspectRatioOption.FOUR_THREE)
        val sixteenNine = computeAspectFrameBounds(w, h, AspectRatioOption.SIXTEEN_NINE)

        assertEquals(1080f, square.width, 0.5f)
        assertEquals(1080f, square.height, 0.5f)
        assertEquals(1440f, fourThree.height, 0.5f)
        assertEquals(1920f, sixteenNine.height, 0.5f)
        assertTrue(square.height < fourThree.height && fourThree.height < sixteenNine.height)
    }

    @Test
    fun hdrToneCurveLutLiftsShadowsAndIsMonotonic() {
        val lut = ColorGradingUtils.buildHdrToneCurveLut()
        assertEquals(256, lut.size)
        assertEquals(0, lut[0])
        assertEquals(255, lut[255])
        assertTrue(lut[32] > 32)
        for (i in 0 until 255) {
            assertTrue("Monotonic at $i", lut[i] <= lut[i + 1])
        }
    }

    @Test
    fun zoomWheelTicksStartAtHalfXAndCoverTenX() {
        val ticks = generateZoomWheelTicks(minZoom = 0.5f, maxZoom = 10f)
        val majorRatios = ticks.filter { it.isMajor }.map { it.ratio }
        assertEquals(listOf(0.5f, 1f, 2f, 3f, 4f, 5f, 10f), majorRatios)

        val deltaHalfToOne = ln(1.0) - ln(0.5)
        val delta1xTo1_1x = ln(1.1) - ln(1.0)
        val delta9_8xTo10x = ln(10.0) - ln(9.8)
        assertTrue(deltaHalfToOne > delta1xTo1_1x * 3.0)
        assertTrue(delta1xTo1_1x > delta9_8xTo10x * 3.0)
    }

    @Test
    fun ultraWideZoomStopsAndHardwareMappingCoverHalfToTenX() {
        val uiState =
            CameraUiState(
                capabilities =
                    CameraCapabilities(
                        minZoomRatio = 0.5f,
                        maxZoomRatio = 10f,
                        hardwareMinZoomRatio = 0.5f,
                        hardwareMaxZoomRatio = 10f,
                    )
            )
        assertEquals(listOf(0.5f, 10f), uiState.zoomStops)

        assertEquals(
            0.5f,
            mapUiZoomToHardwareZoom(
                uiZoom = 0.5f,
                hwMin = 0.5f,
                hwMax = 10f,
                isSeparateUltraWideLens = false,
                hasTrueUltraWideCapability = true,
            ),
            0.001f,
        )
        assertEquals(
            1.0f,
            mapUiZoomToHardwareZoom(
                uiZoom = 0.5f,
                hwMin = 1.0f,
                hwMax = 4f,
                isSeparateUltraWideLens = true,
                hasTrueUltraWideCapability = true,
            ),
            0.001f,
        )
        val singleLensHalf =
            mapUiZoomToHardwareZoom(
                uiZoom = 0.5f,
                hwMin = 1.0f,
                hwMax = 8f,
                isSeparateUltraWideLens = false,
                hasTrueUltraWideCapability = false,
            )
        val singleLensOne =
            mapUiZoomToHardwareZoom(
                uiZoom = 1.0f,
                hwMin = 1.0f,
                hwMax = 8f,
                isSeparateUltraWideLens = false,
                hasTrueUltraWideCapability = false,
            )
        assertTrue(singleLensHalf < singleLensOne)
        assertEquals(1.0f, singleLensHalf, 0.001f)
    }

    @Test
    fun livePhotoRingBufferEvictsOldestFramesCleanly() {
        val evicted = mutableListOf<Int>()
        val ring = BoundedRingBuffer<Int>(maxSize = 3) { evicted.add(it) }
        ring.push(1)
        ring.push(2)
        ring.push(3)
        ring.push(4)
        assertEquals(listOf(2, 3, 4), ring.snapshot())
        assertEquals(listOf(1), evicted)
        ring.clear()
        assertEquals(0, ring.size)
        assertEquals(listOf(1, 2, 3, 4), evicted)
    }

    @Test
    fun recorderCapabilitiesSourceFallsBackToCodecCapabilitiesWhenEncoderProfilesMissing() {
        assertEquals(
            Recorder.VIDEO_CAPABILITIES_SOURCE_CAMCORDER_PROFILE,
            resolveVideoCapabilitiesSource(hasValidEncoderProfiles = true),
        )
        assertEquals(
            Recorder.VIDEO_CAPABILITIES_SOURCE_CODEC_CAPABILITIES,
            resolveVideoCapabilitiesSource(hasValidEncoderProfiles = false),
        )
        assertFalse(
            shouldAllowCodecVideoFallback(
                hasBaseCamcorderTemplate = false,
                hasHardwareEncoder = true,
            )
        )
        assertFalse(
            shouldAllowCodecVideoFallback(
                hasBaseCamcorderTemplate = true,
                hasHardwareEncoder = false,
            )
        )
        assertTrue(
            shouldAllowCodecVideoFallback(
                hasBaseCamcorderTemplate = true,
                hasHardwareEncoder = true,
            )
        )
    }

    @Test
    fun stabilizationModesIncludeOffOisEisAndGyro() {
        assertEquals(
            listOf(
                VideoStabilizationMode.OFF,
                VideoStabilizationMode.OIS,
                VideoStabilizationMode.STEADY,
                VideoStabilizationMode.GYRO,
            ),
            VideoStabilizationMode.entries,
        )
        assertEquals(VideoStabilizationMode.OIS, VideoStabilizationMode.OFF.next())
        assertEquals(VideoStabilizationMode.STEADY, VideoStabilizationMode.OIS.next())
        assertEquals(VideoStabilizationMode.GYRO, VideoStabilizationMode.STEADY.next())
        assertEquals(VideoStabilizationMode.OFF, VideoStabilizationMode.GYRO.next())
    }

    @Test
    fun appSettingsExposeBoundedLiquidGlassDefaults() {
        val defaults = AppSettings()
        assertTrue(defaults.glassBlurLevel in 0f..1f)
        assertTrue(defaults.glassLiquidLevel in 0f..1f)
        assertEquals(0.62f, defaults.glassBlurLevel, 0.001f)
        assertEquals(0.68f, defaults.glassLiquidLevel, 0.001f)
    }
}
