package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.model.AspectRatioOption
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure-Kotlin fixed-capacity ring buffer with deterministic eviction callback.
 */
internal class BoundedRingBuffer<T>(
    private val maxSize: Int,
    private val onEvict: (T) -> Unit = {},
) {
    private val items = ArrayDeque<T>(maxSize.coerceAtLeast(1))

    val size: Int
        get() = items.size

    fun push(item: T) {
        if (maxSize <= 0) {
            onEvict(item)
            return
        }
        while (items.size >= maxSize) {
            val evicted = items.removeFirst()
            onEvict(evicted)
        }
        items.addLast(item)
    }

    fun snapshot(): List<T> = items.toList()

    fun clear() {
        while (items.isNotEmpty()) {
            onEvict(items.removeFirst())
        }
    }
}

/**
 * Lightweight, memory-bounded circular buffer for Live Photo motion capture.
 * Captures scaled preview frames before and right after shutter press without
 * binding an extra CameraX VideoCapture stream.
 */
class LivePhotoBuffer(
    private val maxFrames: Int = MAX_PRE_FRAMES,
    private val targetMaxWidthPx: Int = 480,
) {
    private val lock = Any()
    private val ring =
        BoundedRingBuffer<Bitmap>(maxFrames) { evicted ->
            if (!evicted.isRecycled) {
                evicted.recycle()
            }
        }

    fun pushFrame(sourceBitmap: Bitmap) {
        if (sourceBitmap.isRecycled || sourceBitmap.width <= 0 || sourceBitmap.height <= 0) return
        val scaled = scaleDownAndConsume(sourceBitmap, targetMaxWidthPx) ?: return
        synchronized(lock) {
            ring.push(scaled)
        }
    }

    fun snapshotFrames(): List<Bitmap> =
        synchronized(lock) {
            ring.snapshot().mapNotNull { bmp ->
                if (bmp.isRecycled) null
                else runCatching { bmp.copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()
            }
        }

    fun clear() {
        synchronized(lock) {
            ring.clear()
        }
    }

    private fun scaleDownAndConsume(source: Bitmap, maxWidth: Int): Bitmap? {
        if (source.width <= maxWidth) return source
        val ratio = maxWidth.toFloat() / source.width.toFloat()
        val targetH = (source.height * ratio).roundToInt().coerceAtLeast(1)
        val scaled = runCatching { Bitmap.createScaledBitmap(source, maxWidth, targetH, true) }.getOrNull()
        if (scaled != null && scaled !== source && !source.isRecycled) {
            source.recycle()
        }
        return scaled
    }

    companion object {
        const val MAX_PRE_FRAMES = 14
        const val POST_SHUTTER_FRAMES = 4
        const val FRAME_INTERVAL_MS = 90L
        private const val LIVE_PHOTOS_DIR = "live_photos"

        private fun folderKeyForDisplayName(displayName: String): String =
            displayName.substringBeforeLast('.').ifBlank { displayName }

        fun resolveLivePhotoDir(context: Context, displayName: String): String? {
            val dir = File(File(context.filesDir, LIVE_PHOTOS_DIR), folderKeyForDisplayName(displayName))
            if (!dir.isDirectory) return null
            val frames = dir.listFiles { f -> f.isFile && f.name.endsWith(".jpg", ignoreCase = true) }
            return if (frames != null && frames.size >= 2) dir.absolutePath else null
        }

        fun deleteLivePhotoDir(context: Context, displayName: String?, explicitDir: String?) {
            val target =
                when {
                    !explicitDir.isNullOrBlank() -> File(explicitDir)
                    !displayName.isNullOrBlank() ->
                        File(File(context.filesDir, LIVE_PHOTOS_DIR), folderKeyForDisplayName(displayName))
                    else -> null
                } ?: return
            if (target.exists()) {
                target.deleteRecursively()
            }
        }

        suspend fun loadLivePhotoFrames(dirPath: String): List<ImageBitmap> =
            withContext(Dispatchers.IO) {
                val dir = File(dirPath)
                if (!dir.isDirectory) return@withContext emptyList()
                val files =
                    dir.listFiles { f -> f.isFile && f.name.endsWith(".jpg", ignoreCase = true) }
                        ?.sortedBy { it.name }
                        .orEmpty()
                files.mapNotNull { file ->
                    runCatching {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    }.getOrNull()
                }
            }

        suspend fun saveMotionClip(
            context: Context,
            mediaDisplayName: String,
            preFrames: List<Bitmap>,
            postFrames: List<Bitmap>,
            colorMatrix: ColorMatrix? = null,
            digitalZoomScale: Float = 1f,
            aspectRatio: AspectRatioOption = AspectRatioOption.FOUR_THREE,
            recycleInputs: Boolean = true,
        ): String? =
            withContext(Dispatchers.IO) {
                val combined = (preFrames + postFrames).filter { !it.isRecycled }
                if (combined.size < 2) {
                    if (recycleInputs) {
                        combined.forEach { if (!it.isRecycled) it.recycle() }
                    }
                    return@withContext null
                }

                val rootDir = File(context.filesDir, LIVE_PHOTOS_DIR)
                val clipDir = File(rootDir, folderKeyForDisplayName(mediaDisplayName))
                if (clipDir.exists()) clipDir.deleteRecursively()
                if (!clipDir.mkdirs()) {
                    if (recycleInputs) {
                        combined.forEach { if (!it.isRecycled) it.recycle() }
                    }
                    return@withContext null
                }

                val paint =
                    Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                        if (colorMatrix != null) {
                            colorFilter = ColorMatrixColorFilter(colorMatrix)
                        }
                    }

                var savedCount = 0
                try {
                    combined.forEachIndexed { index, rawFrame ->
                        if (rawFrame.isRecycled) return@forEachIndexed
                        val processed =
                            processFrameForClip(
                                source = rawFrame,
                                digitalZoomScale = digitalZoomScale,
                                aspectRatio = aspectRatio,
                                paint = paint,
                                hasColorMatrix = colorMatrix != null,
                            )
                        val outFile = File(clipDir, String.format("frame_%02d.jpg", index))
                        val compressed =
                            runCatching {
                                FileOutputStream(outFile).use { fos ->
                                    processed.compress(Bitmap.CompressFormat.JPEG, 82, fos)
                                }
                            }.getOrDefault(false)
                        if (compressed) {
                            savedCount++
                        }
                        if (processed !== rawFrame && !processed.isRecycled) {
                            processed.recycle()
                        }
                    }
                } finally {
                    if (recycleInputs) {
                        combined.forEach { if (!it.isRecycled) it.recycle() }
                    }
                }

                if (savedCount >= 2) {
                    clipDir.absolutePath
                } else {
                    clipDir.deleteRecursively()
                    null
                }
            }

        private fun processFrameForClip(
            source: Bitmap,
            digitalZoomScale: Float,
            aspectRatio: AspectRatioOption,
            paint: Paint,
            hasColorMatrix: Boolean,
        ): Bitmap {
            val w = source.width
            val h = source.height
            if (w <= 1 || h <= 1) return source

            // 1. Center-crop if digital zoom extension > 1f
            val zoomedW =
                if (digitalZoomScale > 1.02f) (w / digitalZoomScale).roundToInt().coerceIn(32, w)
                else w
            val zoomedH =
                if (digitalZoomScale > 1.02f) (h / digitalZoomScale).roundToInt().coerceIn(32, h)
                else h

            // 2. Match target photo aspect ratio
            val isPortrait = zoomedH >= zoomedW
            val targetRatio =
                when (aspectRatio) {
                    AspectRatioOption.SQUARE -> 1f
                    AspectRatioOption.FOUR_THREE -> if (isPortrait) 3f / 4f else 4f / 3f
                    AspectRatioOption.SIXTEEN_NINE -> if (isPortrait) 9f / 16f else 16f / 9f
                }
            val currentRatio = zoomedW.toFloat() / zoomedH.toFloat()
            val cropW: Int
            val cropH: Int
            if (abs(currentRatio - targetRatio) < 0.03f) {
                cropW = zoomedW
                cropH = zoomedH
            } else if (currentRatio > targetRatio) {
                cropH = zoomedH
                cropW = (cropH * targetRatio).roundToInt().coerceIn(32, zoomedW)
            } else {
                cropW = zoomedW
                cropH = (cropW / targetRatio).roundToInt().coerceIn(32, zoomedH)
            }

            val needsCrop = cropW < w || cropH < h
            if (!needsCrop && !hasColorMatrix) return source

            val srcLeft = ((w - cropW) / 2).coerceAtLeast(0)
            val srcTop = ((h - cropH) / 2).coerceAtLeast(0)
            val out = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            canvas.drawBitmap(
                source,
                android.graphics.Rect(srcLeft, srcTop, srcLeft + cropW, srcTop + cropH),
                android.graphics.Rect(0, 0, cropW, cropH),
                paint,
            )
            return out
        }
    }
}
