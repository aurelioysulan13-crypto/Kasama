package com.example.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

object KasamaMotion {
    val OpenEase = CubicBezierEasing(0.3f, 0f, 0.1f, 1f)
    val CloseEase = CubicBezierEasing(0.55f, 0f, 0.2f, 1f)
    val PressDecelerateEase = CubicBezierEasing(0f, 0f, 0.2f, 1f)

    // Matches Android OvershootInterpolator(tension = 3.2f)
    val ReleaseOvershootEase = Easing { fraction ->
        val t = fraction - 1f
        t * t * ((3.2f + 1f) * t + 3.2f) + 1f
    }

    const val OPEN_DURATION_MS = 300
    const val CLOSE_DURATION_MS = 260
    const val PRESS_SCALE_DURATION_MS = 70
    const val RELEASE_SCALE_DURATION_MS = 380
    const val GLOW_IN_DURATION_MS = 90
    const val GLOW_OUT_DURATION_MS = 420

    fun <T> openTween(): TweenSpec<T> = tween(
        durationMillis = OPEN_DURATION_MS,
        easing = OpenEase
    )

    fun <T> closeTween(): TweenSpec<T> = tween(
        durationMillis = CLOSE_DURATION_MS,
        easing = CloseEase
    )

    fun <T> liquidSpring(): SpringSpec<T> = spring(
        dampingRatio = 0.76f,
        stiffness = 420f
    )
}
