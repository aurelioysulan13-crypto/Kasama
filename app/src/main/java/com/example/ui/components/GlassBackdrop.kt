package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.KasamaColors
import com.example.ui.theme.LocalKasamaTheme

@Composable
fun GlassBackdrop(
    modifier: Modifier = Modifier
) {
    val theme = LocalKasamaTheme.current
    val accent = theme.accentColor
    val dark = theme.dark

    val infiniteTransition = rememberInfiniteTransition(label = "backdropOrbs")

    val orb1Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb1"
    )
    val orb2Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 31_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb2"
    )
    val orb3Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 37_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb3"
    )
    val orb4Progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28_000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb4"
    )

    val orb1Color = accent.copy(alpha = if (dark) 0.28f else 0.30f)
    val orb2Color = shiftHueSoftly(accent, shift = 0.18f).copy(alpha = if (dark) 0.25f else 0.27f)
    val orb3Color = shiftHueSoftly(accent, shift = -0.15f).copy(alpha = if (dark) 0.26f else 0.28f)
    val orb4Color = accent.copy(alpha = if (dark) 0.25f else 0.32f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(theme.backdropColor)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .blur(KasamaColors.OrbBlurRadius)
        ) {
            val w = size.width
            val h = size.height

            // Orb 1: upper-left (260dp base)
            val r1 = (130.dp.toPx()) * (0.95f + 0.12f * orb1Progress)
            val c1 = Offset(
                x = w * (0.18f + 0.12f * orb1Progress),
                y = h * (0.16f + 0.08f * orb1Progress)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb1Color, orb1Color.copy(alpha = 0f)),
                    center = c1,
                    radius = r1
                ),
                radius = r1,
                center = c1
            )

            // Orb 2: upper-right (290dp base)
            val r2 = (145.dp.toPx()) * (1.06f - 0.10f * orb2Progress)
            val c2 = Offset(
                x = w * (0.84f - 0.14f * orb2Progress),
                y = h * (0.28f + 0.10f * orb2Progress)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb2Color, orb2Color.copy(alpha = 0f)),
                    center = c2,
                    radius = r2
                ),
                radius = r2,
                center = c2
            )

            // Orb 3: mid-left (240dp base)
            val r3 = (120.dp.toPx()) * (0.92f + 0.14f * orb3Progress)
            val c3 = Offset(
                x = w * (0.22f + 0.16f * orb3Progress),
                y = h * (0.64f - 0.09f * orb3Progress)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb3Color, orb3Color.copy(alpha = 0f)),
                    center = c3,
                    radius = r3
                ),
                radius = r3,
                center = c3
            )

            // Orb 4: lower-right (310dp base)
            val r4 = (155.dp.toPx()) * (0.96f + 0.10f * orb4Progress)
            val c4 = Offset(
                x = w * (0.78f - 0.12f * orb4Progress),
                y = h * (0.82f - 0.08f * orb4Progress)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(orb4Color, orb4Color.copy(alpha = 0f)),
                    center = c4,
                    radius = r4
                ),
                radius = r4,
                center = c4
            )
        }
    }
}

private fun shiftHueSoftly(color: Color, shift: Float): Color {
    val r = (color.red + shift * 0.25f).coerceIn(0f, 1f)
    val g = (color.green + shift * 0.15f).coerceIn(0f, 1f)
    val b = (color.blue - shift * 0.20f).coerceIn(0f, 1f)
    return Color(red = r, green = g, blue = b, alpha = color.alpha)
}
