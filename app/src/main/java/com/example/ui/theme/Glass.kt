package com.example.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max

fun glassTop(dark: Boolean, pressed: Boolean) = when {
    pressed && dark -> Color(0x66FFFFFF)
    pressed -> Color(0xE6C9CED8)
    dark -> Color(0x2EFFFFFF)
    else -> Color(0x8CFFFFFF)
}

fun glassBottom(dark: Boolean, pressed: Boolean) = when {
    pressed && dark -> Color(0x52FFFFFF)
    pressed -> Color(0xD6BEC3CC)
    dark -> Color(0x1FFFFFFF)
    else -> Color(0x61FFFFFF)
}

fun glassRim(dark: Boolean) = if (dark) Color(0x26FFFFFF) else Color(0x99FFFFFF)

fun accentGlassTop(dark: Boolean, accent: Color, pressed: Boolean): Color = when {
    pressed && dark -> Color(0x66FFFFFF)
    dark -> Color(0x4DFFFFFF)
    pressed -> accent.copy(alpha = 0.44f)
    else -> accent.copy(alpha = 0.30f)
}

fun accentGlassBottom(dark: Boolean, accent: Color, pressed: Boolean): Color = when {
    pressed && dark -> Color(0x52FFFFFF)
    dark -> Color(0x40FFFFFF)
    pressed -> accent.copy(alpha = 0.34f)
    else -> accent.copy(alpha = 0.24f)
}

fun iconDiscTop(dark: Boolean, pressed: Boolean = false): Color = when {
    pressed && dark -> Color(0x73FFFFFF)
    pressed -> Color(0xD9FFFFFF)
    dark -> Color(0x59FFFFFF)
    else -> Color(0xB3FFFFFF)
}

fun iconDiscBottom(dark: Boolean, pressed: Boolean = false): Color = when {
    pressed && dark -> Color(0x52FFFFFF)
    pressed -> Color(0xA6FFFFFF)
    dark -> Color(0x3DFFFFFF)
    else -> Color(0x80FFFFFF)
}

fun iconDiscRim(dark: Boolean): Color = if (dark) Color(0x40FFFFFF) else Color(0xB3FFFFFF)

fun Modifier.glassTile(
    dark: Boolean,
    pressed: Boolean = false,
    radius: Dp = 12.dp,
    power: Float = 4f
): Modifier {
    val shape = G2Shape(radius, power)
    return this
        .background(
            Brush.verticalGradient(listOf(glassTop(dark, pressed), glassBottom(dark, pressed))),
            shape
        )
        .border(0.75.dp, glassRim(dark), shape)
        .clip(shape)
}

fun Modifier.glassTile(
    dark: Boolean,
    pressed: Boolean = false,
    shape: Shape
): Modifier {
    return this
        .background(
            Brush.verticalGradient(listOf(glassTop(dark, pressed), glassBottom(dark, pressed))),
            shape
        )
        .border(0.75.dp, glassRim(dark), shape)
        .clip(shape)
}

fun Modifier.accentGlassTile(
    dark: Boolean,
    accent: Color,
    pressed: Boolean = false,
    shape: Shape = GlassShapes.TileSmall
): Modifier {
    return this
        .background(
            Brush.verticalGradient(
                listOf(
                    accentGlassTop(dark, accent, pressed),
                    accentGlassBottom(dark, accent, pressed)
                )
            ),
            shape
        )
        .border(0.75.dp, glassRim(dark), shape)
        .clip(shape)
}

fun Modifier.glassDisc(
    dark: Boolean,
    pressed: Boolean = false,
    accentTint: Color? = null,
    shape: Shape = GlassShapes.Disc
): Modifier {
    val top = if (accentTint != null && !dark) {
        accentGlassTop(dark = false, accent = accentTint, pressed = pressed)
    } else {
        iconDiscTop(dark, pressed)
    }
    val bottom = if (accentTint != null && !dark) {
        accentGlassBottom(dark = false, accent = accentTint, pressed = pressed)
    } else {
        iconDiscBottom(dark, pressed)
    }
    return this
        .background(Brush.verticalGradient(listOf(top, bottom)), shape)
        .border(0.75.dp, iconDiscRim(dark), shape)
        .clip(shape)
}

fun Modifier.glassPress(
    interactionSource: MutableInteractionSource,
    shape: Shape,
    accentColor: Color,
    enabled: Boolean = true,
    role: Role? = null,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = if (isPressed && enabled) {
            tween(
                durationMillis = KasamaMotion.PRESS_SCALE_DURATION_MS,
                easing = KasamaMotion.PressDecelerateEase
            )
        } else {
            tween(
                durationMillis = KasamaMotion.RELEASE_SCALE_DURATION_MS,
                easing = KasamaMotion.ReleaseOvershootEase
            )
        },
        label = "glassPressScale"
    )

    val glowAlpha by animateFloatAsState(
        targetValue = if (isPressed && enabled) 1f else 0f,
        animationSpec = if (isPressed && enabled) {
            tween(
                durationMillis = KasamaMotion.GLOW_IN_DURATION_MS,
                easing = KasamaMotion.PressDecelerateEase
            )
        } else {
            tween(
                durationMillis = KasamaMotion.GLOW_OUT_DURATION_MS,
                easing = KasamaMotion.CloseEase
            )
        },
        label = "glassPressGlow"
    )

    val clickModifier = if (onClick != null) {
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
    } else {
        Modifier
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .drawBehind {
            if (glowAlpha > 0.005f) {
                val outlinePath = outlineToPath(shape.createOutline(size, layoutDirection, this))
                clipPath(outlinePath, ClipOp.Difference) {
                    for (k in 1..4) {
                        val strokePx = (1.4.dp * k).toPx()
                        val alpha = (0.22f / k) * glowAlpha
                        drawPath(
                            path = outlinePath,
                            color = accentColor.copy(alpha = alpha),
                            style = Stroke(width = strokePx * 2f)
                        )
                    }
                }
            }
        }
        .drawWithContent {
            drawContent()
            if (glowAlpha > 0.005f) {
                val outlinePath = outlineToPath(shape.createOutline(size, layoutDirection, this))
                val radius = max(size.width, size.height) * 0.70f
                if (radius > 0f) {
                    clipPath(outlinePath) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colorStops = arrayOf(
                                    0f to accentColor.copy(alpha = 0.30f * glowAlpha),
                                    1f to accentColor.copy(alpha = 0.05f * glowAlpha)
                                ),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = radius
                            )
                        )
                    }
                }
            }
        }
        .then(clickModifier)
}

private fun outlineToPath(outline: Outline): Path = when (outline) {
    is Outline.Generic -> outline.path
    is Outline.Rectangle -> Path().apply { addRect(outline.rect) }
    is Outline.Rounded -> Path().apply { addOutline(outline) }
}
