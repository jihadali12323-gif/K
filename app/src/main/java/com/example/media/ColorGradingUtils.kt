package com.example.media

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import com.example.model.CameraMode
import com.example.model.ColorGradingConfig
import com.example.model.ColorTintMode
import com.example.model.PhotoFilter
import com.example.model.PortraitLighting
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

object ColorGradingUtils {

    private val identityMatrix =
        floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )

    private val hdrToneLut: IntArray by lazy { buildHdrToneCurveLut() }

    /**
     * Pure-Kotlin 5x4 color matrix generator for [ColorTintMode] at [tintIntensity] (0f..1f).
     * Shifts RGB gain and offset while preserving shadow anchor and highlight roll-off.
     */
    fun buildColorTintMatrixValues(
        tintMode: ColorTintMode,
        tintIntensity: Float,
    ): FloatArray? {
        val k = tintIntensity.coerceIn(0f, 1f)
        if (tintMode == ColorTintMode.NONE || k <= 0.01f) return null
        val rGain = (1f + tintMode.redBias * k * 0.72f).coerceIn(0.65f, 1.40f)
        val gGain = (1f + tintMode.greenBias * k * 0.72f).coerceIn(0.65f, 1.40f)
        val bGain = (1f + tintMode.blueBias * k * 0.72f).coerceIn(0.65f, 1.40f)
        val rShift = tintMode.redBias * k * 34f
        val gShift = tintMode.greenBias * k * 34f
        val bShift = tintMode.blueBias * k * 34f
        return floatArrayOf(
            rGain, 0f, 0f, 0f, rShift,
            0f, gGain, 0f, 0f, gShift,
            0f, 0f, bGain, 0f, bShift,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /**
     * Pure-Kotlin 256-entry HDR luminance LUT: lifts deep shadows without noise clipping
     * and smoothly compresses bright highlights for expanded dynamic range.
     */
    fun buildHdrToneCurveLut(): IntArray =
        IntArray(256) { i ->
            val x = i / 255f
            // Shadow lift (~+14% at darks) + highlight shoulder compression
            val shadowLift = x + 0.14f * x * (1f - x) * (1f - x) * 3.2f
            val highlightCompress =
                if (shadowLift > 0.68f) {
                    val over = (shadowLift - 0.68f) / 0.32f
                    0.68f + 0.32f * over.pow(0.76f)
                } else {
                    shadowLift
                }
            (highlightCompress.coerceIn(0f, 1f) * 255f).roundToInt()
        }

    /**
     * Applies fast in-place HDR shadow-recovery and highlight-compression tone mapping
     * plus slight local saturation recovery in row chunks to minimize peak memory on low-RAM phones.
     */
    fun applyHdrEnhancementInPlace(bitmap: Bitmap) {
        if (!bitmap.isMutable) return
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return

        val lut = hdrToneLut
        val chunkRows = 32
        val rowBuffer = IntArray(w * chunkRows)
        var y = 0
        while (y < h) {
            val rows = (h - y).coerceAtMost(chunkRows)
            bitmap.getPixels(rowBuffer, 0, w, 0, y, w, rows)
            val count = w * rows
            for (i in 0 until count) {
                val px = rowBuffer[i]
                val a = (px ushr 24) and 0xFF
                val r = (px ushr 16) and 0xFF
                val g = (px ushr 8) and 0xFF
                val b = px and 0xFF

                val luma = ((r * 77 + g * 150 + b * 29) shr 8).coerceIn(1, 255)
                val mappedLuma = lut[luma]
                val gain = mappedLuma.toFloat() / luma.toFloat()

                // Slight color saturation preservation during highlight compression
                val nr = (mappedLuma + (r * gain - mappedLuma) * 1.07f).roundToInt().coerceIn(0, 255)
                val ng = (mappedLuma + (g * gain - mappedLuma) * 1.07f).roundToInt().coerceIn(0, 255)
                val nb = (mappedLuma + (b * gain - mappedLuma) * 1.07f).roundToInt().coerceIn(0, 255)
                rowBuffer[i] = (a shl 24) or (nr shl 16) or (ng shl 8) or nb
            }
            bitmap.setPixels(rowBuffer, 0, w, 0, y, w, rows)
            y += rows
        }
    }

    fun buildCombinedColorMatrix(
        filter: PhotoFilter,
        grading: ColorGradingConfig,
        mode: CameraMode,
        portraitLighting: PortraitLighting,
        isFilterEnabled: Boolean = true,
    ): ColorMatrix? {
        val filterValues = if (isFilterEnabled) filter.colorMatrixValues else null
        val hasPreset = isFilterEnabled && filterValues != null && grading.intensity > 0.01f
        val tintValues =
            if (isFilterEnabled) {
                buildColorTintMatrixValues(grading.tintMode, grading.tintIntensity)
            } else {
                null
            }
        val hasGrading =
            isFilterEnabled &&
                (abs(grading.tone) >= 0.02f ||
                    abs(grading.warmth) >= 0.02f ||
                    abs(grading.saturation) >= 0.02f)
        val hasPortrait = mode == CameraMode.PORTRAIT && portraitLighting != PortraitLighting.NATURAL

        if (!hasPreset && tintValues == null && !hasGrading && !hasPortrait) {
            return null
        }

        val combined = ColorMatrix()

        // 1. Blend preset filter matrix by intensity (0f..1f)
        if (hasPreset && filterValues != null) {
            val t = grading.intensity.coerceIn(0f, 1f)
            val blended = FloatArray(20) { i ->
                identityMatrix[i] + (filterValues[i] - identityMatrix[i]) * t
            }
            combined.postConcat(ColorMatrix(blended))
        }

        // 2. Apply selectable Multi-Color Tint Mode
        if (tintValues != null) {
            combined.postConcat(ColorMatrix(tintValues))
        }

        // 3. Apply 2D Color Pad: Warmth (X) + Tone (Y) + Vibrance/Saturation
        if (isFilterEnabled && abs(grading.warmth) >= 0.02f) {
            val w = grading.warmth.coerceIn(-1f, 1f)
            val rScale = 1f + w * 0.14f
            val gScale = 1f + w * 0.03f
            val bScale = 1f - w * 0.16f
            val rShift = w * 14f
            val bShift = -w * 14f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        rScale, 0f, 0f, 0f, rShift,
                        0f, gScale, 0f, 0f, 0f,
                        0f, 0f, bScale, 0f, bShift,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        if (isFilterEnabled && abs(grading.tone) >= 0.02f) {
            val tone = grading.tone.coerceIn(-1f, 1f)
            val contrast = if (tone < 0f) 1f + (-tone * 0.24f) else 1f - (tone * 0.08f)
            val offset = tone * 24f + (1f - contrast) * 128f * 0.35f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, offset,
                        0f, contrast, 0f, 0f, offset,
                        0f, 0f, contrast, 0f, offset,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        if (isFilterEnabled && abs(grading.saturation) >= 0.02f) {
            val sat = (1f + grading.saturation.coerceIn(-1f, 1f) * 0.65f).coerceIn(0.15f, 1.85f)
            val satMatrix = ColorMatrix().apply { setSaturation(sat) }
            combined.postConcat(satMatrix)
        }

        // 4. Apply Portrait Lighting matrix if in Portrait mode
        if (mode == CameraMode.PORTRAIT) {
            when (portraitLighting) {
                PortraitLighting.NATURAL -> Unit
                PortraitLighting.STUDIO ->
                    combined.postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                1.08f, 0f, 0f, 0f, 10f,
                                0f, 1.06f, 0f, 0f, 8f,
                                0f, 0f, 1.04f, 0f, 6f,
                                0f, 0f, 0f, 1f, 0f,
                            )
                        )
                    )
                PortraitLighting.CONTOUR ->
                    combined.postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                1.18f, 0f, 0f, 0f, -12f,
                                0f, 1.16f, 0f, 0f, -12f,
                                0f, 0f, 1.14f, 0f, -10f,
                                0f, 0f, 0f, 1f, 0f,
                            )
                        )
                    )
                PortraitLighting.STAGE ->
                    combined.postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                1.12f, 0f, 0f, 0f, 4f,
                                0f, 1.10f, 0f, 0f, 2f,
                                0f, 0f, 1.08f, 0f, 0f,
                                0f, 0f, 0f, 1f, 0f,
                            )
                        )
                    )
                PortraitLighting.STAGE_MONO ->
                    combined.postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                0.36f, 0.54f, 0.14f, 0f, -16f,
                                0.36f, 0.54f, 0.14f, 0f, -16f,
                                0.36f, 0.54f, 0.14f, 0f, -16f,
                                0f, 0f, 0f, 1f, 0f,
                            )
                        )
                    )
                PortraitLighting.HIGH_KEY_MONO ->
                    combined.postConcat(
                        ColorMatrix(
                            floatArrayOf(
                                0.38f, 0.58f, 0.14f, 0f, 20f,
                                0.38f, 0.58f, 0.14f, 0f, 20f,
                                0.38f, 0.58f, 0.14f, 0f, 20f,
                                0f, 0f, 0f, 1f, 0f,
                            )
                        )
                    )
            }
        }

        return combined
    }

    fun buildColorFilter(
        filter: PhotoFilter,
        grading: ColorGradingConfig,
        mode: CameraMode,
        portraitLighting: PortraitLighting,
        isFilterEnabled: Boolean = true,
    ): ColorMatrixColorFilter? =
        buildCombinedColorMatrix(
            filter = filter,
            grading = grading,
            mode = mode,
            portraitLighting = portraitLighting,
            isFilterEnabled = isFilterEnabled,
        )?.let {
            ColorMatrixColorFilter(it)
        }
}
