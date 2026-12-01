package com.example

import androidx.camera.video.Recorder
import com.example.camera.hasExplicitFrameDurationCapForFps
import com.example.camera.hasPositiveFrameDurationForFps
import com.example.camera.pickBestFpsPair
import com.example.camera.resolveVideoCapabilitiesSource
import com.example.camera.shouldAllowCodecVideoFallback
import com.example.media.ColorGradingUtils
import com.example.model.AspectRatioOption
import com.example.model.CameraCapabilities
import com.example.model.CameraMode
import com.example.model.ColorGradingConfig
import com.example.model.ColorTintMode
import com.example.model.PhotoFilter
import com.example.model.VideoResolutionOption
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
        assertEquals(15, ColorTintMode.entries.size)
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
    fun zoomWheelTicksAreWideNear1xAndCompressedToward10x() {
        val ticks = generateZoomWheelTicks(minZoom = 1f, maxZoom = 10f)
        val majorRatios = ticks.filter { it.isMajor }.map { it.ratio }
        assertEquals(listOf(1f, 2f, 3f, 4f, 5f, 10f), majorRatios)

        val delta1xTo1_1x = ln(1.1) - ln(1.0)
        val delta9_8xTo10x = ln(10.0) - ln(9.8)
        assertTrue(delta1xTo1_1x > delta9_8xTo10x * 3.0)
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
}
