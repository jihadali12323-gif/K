package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

@Immutable
data class GlassBackdropState(
    val blurredBitmap: ImageBitmap? = null,
    val rootWidthPx: Float = 0f,
    val rootHeightPx: Float = 0f,
)

val LocalGlassBackdrop = compositionLocalOf { GlassBackdropState() }

private class GlassBoundsRef {
    var rect: Rect? = null
}

// Premium Cinematic Liquid Glass Design Tokens:
// Frosted refractive glass base + directional sheen + crisp specular hairline borders.
val LiquidGlassSpecularBorder: Brush =
    Brush.linearGradient(
        0.0f to Color(0x78FFFFFF),
        0.28f to Color(0x32FFFFFF),
        0.62f to Color(0x18FFFFFF),
        1.0f to Color(0x4EFFFFFF),
    )

val LiquidGlassInnerChromaticRim: Brush =
    Brush.linearGradient(
        0.0f to Color(0x3CDCEEFF),
        0.38f to Color(0x18FFFFFF),
        0.72f to Color(0x18000000),
        1.0f to Color(0x2EFFF2D8),
    )

val LiquidGlassSurfaceFill: Brush =
    Brush.linearGradient(
        0.0f to Color(0x2EFFFFFF),
        0.34f to Color(0x12FFFFFF),
        0.68f to Color(0x08FFFFFF),
        1.0f to Color(0x2004060A),
    )

val LiquidGlassBackdropTint: Color = Color(0x52090C12)

val LiquidTextShadow: Shadow =
    Shadow(
        color = Color(0xC8000000),
        offset = Offset(0f, 1.5f),
        blurRadius = 8f,
    )

/**
 * Reusable Cinematic Glass-Morphism container backed by sampled live camera backdrop
 * when active and crisp translucent smoked-glass fallback otherwise, without causing
 * layout-triggered recompositions on 60-120Hz animations.
 */
@Composable
fun CinematicGlassPanel(
    shape: Shape,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    blurRadius: Dp = 20.dp,
    borderWidth: Dp = 1.dp,
    tintColor: Color = LiquidGlassBackdropTint,
    borderBrush: Brush = LiquidGlassSpecularBorder,
    content: @Composable BoxScope.() -> Unit,
) {
    val backdrop = LocalGlassBackdrop.current
    val boundsRef = remember { GlassBoundsRef() }

    Box(
        modifier =
            modifier
                .onGloballyPositioned { coords ->
                    boundsRef.rect = coords.boundsInRoot()
                }
                .clip(shape)
                .border(width = borderWidth, brush = borderBrush, shape = shape)
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val bmp = backdrop.blurredBitmap
            val bounds = boundsRef.rect
            if (bmp != null &&
                bounds != null &&
                backdrop.rootWidthPx > 1f &&
                backdrop.rootHeightPx > 1f &&
                bounds.width > 1f &&
                bounds.height > 1f
            ) {
                val scaleX = bmp.width.toFloat() / backdrop.rootWidthPx
                val scaleY = bmp.height.toFloat() / backdrop.rootHeightPx
                val rawW = bounds.width * scaleX
                val rawH = bounds.height * scaleY
                val centerX = (bounds.left + bounds.width * 0.5f) * scaleX
                val centerY = (bounds.top + bounds.height * 0.5f) * scaleY

                val refractedW = (rawW * 0.90f).roundToInt().coerceIn(2, bmp.width)
                val refractedH = (rawH * 0.90f).roundToInt().coerceIn(2, bmp.height)
                val srcX =
                    (centerX - refractedW * 0.5f)
                        .roundToInt()
                        .coerceIn(0, (bmp.width - refractedW).coerceAtLeast(0))
                val srcY =
                    (centerY - refractedH * 0.5f)
                        .roundToInt()
                        .coerceIn(0, (bmp.height - refractedH).coerceAtLeast(0))

                drawImage(
                    image = bmp,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(refractedW, refractedH),
                    dstOffset = IntOffset.Zero,
                    dstSize =
                        IntSize(
                            size.width.roundToInt().coerceAtLeast(1),
                            size.height.roundToInt().coerceAtLeast(1),
                        ),
                    alpha = 0.94f,
                )
            } else {
                drawRect(color = Color(0x740C1018))
            }
        }

        Box(
            modifier =
                Modifier.matchParentSize()
                    .background(tintColor)
                    .background(LiquidGlassSurfaceFill)
                    .drawWithContent {
                        drawContent()
                        val inset = borderWidth.toPx() * 1.4f
                        val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
                        drawRoundRect(
                            brush = LiquidGlassInnerChromaticRim,
                            topLeft = Offset(inset, inset),
                            size =
                                Size(
                                    (size.width - inset * 2f).coerceAtLeast(0f),
                                    (size.height - inset * 2f).coerceAtLeast(0f),
                                ),
                            cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                            style = Stroke(width = 0.85.dp.toPx()),
                        )
                        drawRoundRect(
                            brush =
                                Brush.verticalGradient(
                                    0.0f to Color(0x28FFFFFF),
                                    0.24f to Color.Transparent,
                                    0.85f to Color.Transparent,
                                    1.0f to Color(0x16000000),
                                ),
                            cornerRadius = CornerRadius(r),
                        )
                    }
        )

        content()
    }
}

/**
 * Zero-recomposition Liquid Glass surface modifier for pills, toggles, HUD capsules, and controls.
 */
fun Modifier.liquidGlassSurface(
    shape: Shape,
    cornerRadius: Dp = 22.dp,
    borderWidth: Dp = 0.95.dp,
    tintColor: Color = LiquidGlassBackdropTint,
): Modifier = composed {
    val backdrop = LocalGlassBackdrop.current
    val boundsRef = remember { GlassBoundsRef() }

    this.onGloballyPositioned { coords ->
            boundsRef.rect = coords.boundsInRoot()
        }
        .clip(shape)
        .drawWithContent {
            val bmp = backdrop.blurredBitmap
            val bounds = boundsRef.rect
            if (bmp != null &&
                bounds != null &&
                backdrop.rootWidthPx > 1f &&
                backdrop.rootHeightPx > 1f &&
                bounds.width > 1f &&
                bounds.height > 1f
            ) {
                val scaleX = bmp.width.toFloat() / backdrop.rootWidthPx
                val scaleY = bmp.height.toFloat() / backdrop.rootHeightPx
                val rawW = bounds.width * scaleX
                val rawH = bounds.height * scaleY
                val centerX = (bounds.left + bounds.width * 0.5f) * scaleX
                val centerY = (bounds.top + bounds.height * 0.5f) * scaleY

                val refractedW = (rawW * 0.90f).roundToInt().coerceIn(2, bmp.width)
                val refractedH = (rawH * 0.90f).roundToInt().coerceIn(2, bmp.height)
                val srcX =
                    (centerX - refractedW * 0.5f)
                        .roundToInt()
                        .coerceIn(0, (bmp.width - refractedW).coerceAtLeast(0))
                val srcY =
                    (centerY - refractedH * 0.5f)
                        .roundToInt()
                        .coerceIn(0, (bmp.height - refractedH).coerceAtLeast(0))

                drawImage(
                    image = bmp,
                    srcOffset = IntOffset(srcX, srcY),
                    srcSize = IntSize(refractedW, refractedH),
                    dstOffset = IntOffset.Zero,
                    dstSize =
                        IntSize(
                            size.width.roundToInt().coerceAtLeast(1),
                            size.height.roundToInt().coerceAtLeast(1),
                        ),
                    alpha = 0.94f,
                )
            } else {
                drawRect(color = Color(0x640D121B))
            }

            drawRect(color = tintColor)
            drawRect(brush = LiquidGlassSurfaceFill)

            drawContent()

            val inset = borderWidth.toPx() * 1.4f
            val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)

            drawRoundRect(
                brush = LiquidGlassInnerChromaticRim,
                topLeft = Offset(inset, inset),
                size =
                    Size(
                        (size.width - inset * 2f).coerceAtLeast(0f),
                        (size.height - inset * 2f).coerceAtLeast(0f),
                    ),
                cornerRadius = CornerRadius((r - inset).coerceAtLeast(0f)),
                style = Stroke(width = 0.8.dp.toPx()),
            )

            drawRoundRect(
                brush =
                    Brush.verticalGradient(
                        0.0f to Color(0x28FFFFFF),
                        0.24f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to Color(0x16000000),
                    ),
                cornerRadius = CornerRadius(r),
            )
        }
        .border(width = borderWidth, brush = LiquidGlassSpecularBorder, shape = shape)
}

/**
 * Hardware-accelerated 60-120 FPS spring press feedback combining standard ripple with subtle scale.
 */
fun Modifier.liquidPressClickable(
    enabled: Boolean = true,
    pressedScale: Float = 0.93f,
    onClickLabel: String? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by
        animateFloatAsState(
            targetValue = if (isPressed && enabled) pressedScale else 1f,
            animationSpec = spring(dampingRatio = 0.70f, stiffness = Spring.StiffnessMedium),
            label = "liquidPressScale",
        )
    this.graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            enabled = enabled,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
}
