package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.HazeState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

@Immutable
data class KasamaThemeState(
    val dark: Boolean,
    val accent: KasamaAccent,
    val textPrimary: Color,
    val textSecondary: Color,
    val backdropColor: Color,
    val panelTint: Color,
    val scrimColor: Color,
    val hazeState: HazeState
) {
    val accentColor: Color get() = accent.color
}

val LocalKasamaTheme = staticCompositionLocalOf<KasamaThemeState> {
    error("KasamaThemeState not provided")
}

private class G2CornerBasedShape(
    radius: Dp,
    private val power: Float
) : CornerBasedShape(
    topStart = CornerSize(radius),
    topEnd = CornerSize(radius),
    bottomEnd = CornerSize(radius),
    bottomStart = CornerSize(radius)
) {
    override fun createOutline(
        size: Size,
        topStart: Float,
        topEnd: Float,
        bottomEnd: Float,
        bottomStart: Float,
        layoutDirection: LayoutDirection
    ): Outline {
        val r = min(topStart, min(size.width, size.height) / 2f)
        val w = size.width
        val h = size.height
        val p = Path()
        if (r < 0.5f) {
            p.addRect(Rect(0f, 0f, w, h))
            return Outline.Generic(p)
        }
        val e = 2.0 / max(2.01f, power)
        fun corner(cx: Float, cy: Float, a0: Double, a1: Double) {
            for (i in 1..20) {
                val a = a0 + (a1 - a0) * i / 20
                val c = cos(a)
                val s = sin(a)
                p.lineTo(
                    (cx + r * sign(c) * abs(c).pow(e)).toFloat(),
                    (cy + r * sign(s) * abs(s).pow(e)).toFloat()
                )
            }
        }
        p.moveTo(r, 0f)
        p.lineTo(w - r, 0f)
        corner(w - r, r, -PI / 2, 0.0)
        p.lineTo(w, h - r)
        corner(w - r, h - r, 0.0, PI / 2)
        p.lineTo(r, h)
        corner(r, h - r, PI / 2, PI)
        p.lineTo(0f, r)
        corner(r, r, PI, PI * 1.5)
        p.close()
        return Outline.Generic(p)
    }

    override fun copy(
        topStart: CornerSize,
        topEnd: CornerSize,
        bottomEnd: CornerSize,
        bottomStart: CornerSize
    ): CornerBasedShape = this
}

private val KasamaM3Shapes = Shapes(
    extraSmall = G2CornerBasedShape(12.dp, 4f),
    small = G2CornerBasedShape(12.dp, 4f),
    medium = G2CornerBasedShape(16.dp, 2.6f),
    large = G2CornerBasedShape(16.dp, 2.6f),
    extraLarge = G2CornerBasedShape(26.dp, 4f)
)

@Composable
fun KasamaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accent: KasamaAccent = KasamaAccent.Blue,
    hazeState: HazeState = remember { HazeState() },
    content: @Composable () -> Unit
) {
    val themeState = remember(darkTheme, accent, hazeState) {
        KasamaThemeState(
            dark = darkTheme,
            accent = accent,
            textPrimary = if (darkTheme) KasamaColors.TextPrimaryDark else KasamaColors.TextPrimaryLight,
            textSecondary = if (darkTheme) KasamaColors.TextSecondaryDark else KasamaColors.TextSecondaryLight,
            backdropColor = if (darkTheme) KasamaColors.BackdropDark else KasamaColors.BackdropLight,
            panelTint = if (darkTheme) KasamaColors.PanelTintDark else KasamaColors.PanelTintLight,
            scrimColor = if (darkTheme) KasamaColors.ScrimDark else KasamaColors.ScrimLight,
            hazeState = hazeState
        )
    }

    val colorScheme = remember(darkTheme, accent) {
        if (darkTheme) {
            darkColorScheme(
                primary = accent.color,
                onPrimary = Color.White,
                background = KasamaColors.BackdropDark,
                onBackground = KasamaColors.TextPrimaryDark,
                surface = KasamaColors.BackdropDark,
                onSurface = KasamaColors.TextPrimaryDark,
                onSurfaceVariant = KasamaColors.TextSecondaryDark
            )
        } else {
            lightColorScheme(
                primary = accent.color,
                onPrimary = Color.White,
                background = KasamaColors.BackdropLight,
                onBackground = KasamaColors.TextPrimaryLight,
                surface = KasamaColors.BackdropLight,
                onSurface = KasamaColors.TextPrimaryLight,
                onSurfaceVariant = KasamaColors.TextSecondaryLight
            )
        }
    }

    CompositionLocalProvider(LocalKasamaTheme provides themeState) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = KasamaM3Shapes,
            typography = KasamaTypography,
            content = content
        )
    }
}
