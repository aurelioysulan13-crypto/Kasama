package com.example.ui.theme

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

class G2Shape(private val radius: Dp, private val power: Float = 4f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = min(with(density) { radius.toPx() }, min(size.width, size.height) / 2f)
        val w = size.width
        val h = size.height
        val p = Path()
        if (r < 0.5f) { p.addRect(Rect(0f, 0f, w, h)); return Outline.Generic(p) }
        val e = 2.0 / max(2.01f, power)
        fun corner(cx: Float, cy: Float, a0: Double, a1: Double) {
            for (i in 1..20) {
                val a = a0 + (a1 - a0) * i / 20
                val c = cos(a)
                val s = sin(a)
                p.lineTo((cx + r * sign(c) * abs(c).pow(e)).toFloat(), (cy + r * sign(s) * abs(s).pow(e)).toFloat())
            }
        }
        p.moveTo(r, 0f); p.lineTo(w - r, 0f)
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
}

class G2TopShape(private val radius: Dp = 26.dp, private val power: Float = 4f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = min(with(density) { radius.toPx() }, min(size.width / 2f, size.height))
        val w = size.width
        val h = size.height
        val p = Path()
        if (r < 0.5f) { p.addRect(Rect(0f, 0f, w, h)); return Outline.Generic(p) }
        val e = 2.0 / max(2.01f, power)
        fun corner(cx: Float, cy: Float, a0: Double, a1: Double) {
            for (i in 1..20) {
                val a = a0 + (a1 - a0) * i / 20
                val c = cos(a)
                val s = sin(a)
                p.lineTo((cx + r * sign(c) * abs(c).pow(e)).toFloat(), (cy + r * sign(s) * abs(s).pow(e)).toFloat())
            }
        }
        p.moveTo(r, 0f)
        p.lineTo(w - r, 0f)
        corner(w - r, r, -PI / 2, 0.0)
        p.lineTo(w, h)
        p.lineTo(0f, h)
        p.lineTo(0f, r)
        corner(r, r, PI, PI * 1.5)
        p.close()
        return Outline.Generic(p)
    }
}

class G2PillShape(private val power: Float = 2.01f) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = min(size.width, size.height) / 2f
        val w = size.width
        val h = size.height
        val p = Path()
        if (r < 0.5f) { p.addRect(Rect(0f, 0f, w, h)); return Outline.Generic(p) }
        val e = 2.0 / max(2.01f, power)
        fun corner(cx: Float, cy: Float, a0: Double, a1: Double) {
            for (i in 1..20) {
                val a = a0 + (a1 - a0) * i / 20
                val c = cos(a)
                val s = sin(a)
                p.lineTo((cx + r * sign(c) * abs(c).pow(e)).toFloat(), (cy + r * sign(s) * abs(s).pow(e)).toFloat())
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
}

object GlassShapes {
    val TileSmall: Shape = G2Shape(radius = 12.dp, power = 4f)
    val Card: Shape = G2Shape(radius = 16.dp, power = 2.6f)
    val SheetTop: Shape = G2TopShape(radius = 26.dp, power = 4f)
    val Pill: Shape = G2PillShape(power = 2.01f)
    val NavBar: Shape = G2Shape(radius = 32.dp, power = 2.01f)
    val Disc: Shape = G2PillShape(power = 2.01f)
}
