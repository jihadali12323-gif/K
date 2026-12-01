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
    val blurLevel: Float = 0.62f,
    val liquidLevel: Float = 0.68f,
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
    val blurAmt = backdrop.blurLevel.coerceIn(0f, 1f)
    val liquidAmt = backdrop.liquidLevel.coerceIn(0f, 1f)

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
                bounds.height > 1f &&
                blurAmt > 0.03f
            ) {
                val scaleX = bmp.width.toFloat() / backdrop.rootWidthPx
                val scaleY = bmp.height.toFloat() / backdrop.rootHeightPx
                val rawW = bounds.width * scaleX
                val rawH = bounds.height * scaleY
                val centerX = (bounds.left + bounds.width * 0.5f) * scaleX
                val centerY = (bounds.top + bounds.height * 0.5f) * scaleY

                val refractScale = (0.98f - liquidAmt * 0.14f).coerceIn(0.82f, 0.99f)
                val refractedW = (rawW * refractScale).roundToInt().coerceIn(2, bmp.width)
                val refractedH = (rawH * refractScale).roundToInt().coerceIn(2, bmp.height)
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
                    alpha = (0.28f + blurAmt * 0.70f).coerceIn(0.25f, 0.98f),
                )
            } else {
                drawRect(color = Color(0xFF0C1018).copy(alpha = 0.24f + blurAmt * 0.42f))
            }
        }

        val resolvedTint = tintColor.copy(alpha = (tintColor.alpha * (0.45f + blurAmt * 0.85f)).coerceIn(0.08f, 0.85f))
        val specularScale = (0.25f + liquidAmt * 1.15f).coerceIn(0.2f, 1.4f)
        Box(
            modifier =
                Modifier.matchParentSize()
                    .background(resolvedTint)
                    .background(
                        Brush.linearGradient(
                            0.0f to Color.White.copy(alpha = (0.16f * specularScale).coerceIn(0.04f, 0.36f)),
                            0.34f to Color.White.copy(alpha = (0.07f * specularScale).coerceIn(0.02f, 0.18f)),
                            0.68f to Color.White.copy(alpha = 0.03f),
                            1.0f to Color(0xFF04060A).copy(alpha = 0.10f + blurAmt * 0.14f),
                        )
                    )
                    .drawWithContent {
                        drawContent()
                        val inset = borderWidth.toPx() * 1.4f
                        val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
                        drawRoundRect(
                            brush =
                                Brush.linearGradient(
                                    0.0f to Color(0xFFDCEEFF).copy(alpha = (0.22f * specularScale).coerceIn(0.05f, 0.48f)),
                                    0.38f to Color.White.copy(alpha = (0.09f * specularScale).coerceIn(0.02f, 0.22f)),
                                    0.72f to Color.Black.copy(alpha = 0.09f),
                                    1.0f to Color(0xFFFFF2D8).copy(alpha = (0.18f * specularScale).coerceIn(0.04f, 0.38f)),
                                ),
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
                                    0.0f to Color.White.copy(alpha = (0.15f * specularScale).coerceIn(0.03f, 0.32f)),
                                    0.24f to Color.Transparent,
                                    0.85f to Color.Transparent,
                                    1.0f to Color.Black.copy(alpha = 0.08f + blurAmt * 0.10f),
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
    val blurAmt = backdrop.blurLevel.coerceIn(0f, 1f)
    val liquidAmt = backdrop.liquidLevel.coerceIn(0f, 1f)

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
                bounds.height > 1f &&
                blurAmt > 0.03f
            ) {
                val scaleX = bmp.width.toFloat() / backdrop.rootWidthPx
                val scaleY = bmp.height.toFloat() / backdrop.rootHeightPx
                val rawW = bounds.width * scaleX
                val rawH = bounds.height * scaleY
                val centerX = (bounds.left + bounds.width * 0.5f) * scaleX
                val centerY = (bounds.top + bounds.height * 0.5f) * scaleY

                val refractScale = (0.98f - liquidAmt * 0.14f).coerceIn(0.82f, 0.99f)
                val refractedW = (rawW * refractScale).roundToInt().coerceIn(2, bmp.width)
                val refractedH = (rawH * refractScale).roundToInt().coerceIn(2, bmp.height)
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
                    alpha = (0.28f + blurAmt * 0.70f).coerceIn(0.25f, 0.98f),
                )
            } else {
                drawRect(color = Color(0xFF0D121B).copy(alpha = 0.22f + blurAmt * 0.36f))
            }

            val specularScale = (0.25f + liquidAmt * 1.15f).coerceIn(0.2f, 1.4f)
            drawRect(
                color =
                    tintColor.copy(
                        alpha = (tintColor.alpha * (0.45f + blurAmt * 0.85f)).coerceIn(0.08f, 0.85f)
                    )
            )
            drawRect(
                brush =
                    Brush.linearGradient(
                        0.0f to Color.White.copy(alpha = (0.16f * specularScale).coerceIn(0.04f, 0.36f)),
                        0.34f to Color.White.copy(alpha = (0.07f * specularScale).coerceIn(0.02f, 0.18f)),
                        0.68f to Color.White.copy(alpha = 0.03f),
                        1.0f to Color(0xFF04060A).copy(alpha = 0.10f + blurAmt * 0.14f),
                    )
            )

            drawContent()

            val inset = borderWidth.toPx() * 1.4f
            val r = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)

            drawRoundRect(
                brush =
                    Brush.linearGradient(
                        0.0f to Color(0xFFDCEEFF).copy(alpha = (0.22f * specularScale).coerceIn(0.05f, 0.48f)),
                        0.38f to Color.White.copy(alpha = (0.09f * specularScale).coerceIn(0.02f, 0.22f)),
                        0.72f to Color.Black.copy(alpha = 0.09f),
                        1.0f to Color(0xFFFFF2D8).copy(alpha = (0.18f * specularScale).coerceIn(0.04f, 0.38f)),
                    ),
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
                        0.0f to Color.White.copy(alpha = (0.15f * specularScale).coerceIn(0.03f, 0.32f)),
                        0.24f to Color.Transparent,
                        0.84f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.08f + blurAmt * 0.10f),
                    ),
                cornerRadius = CornerRadius(r),
            )
        }
        .border(
            width = borderWidth,
            brush =
                Brush.linearGradient(
                    0.0f to Color.White.copy(alpha = (0.22f + liquidAmt * 0.42f).coerceIn(0.18f, 0.72f)),
                    0.35f to Color.White.copy(alpha = (0.10f + liquidAmt * 0.18f).coerceIn(0.08f, 0.34f)),
                    0.7f to Color.White.copy(alpha = 0.10f),
                    1.0f to Color.White.copy(alpha = (0.16f + liquidAmt * 0.26f).coerceIn(0.12f, 0.50f)),
                ),
            shape = shape,
        )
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
