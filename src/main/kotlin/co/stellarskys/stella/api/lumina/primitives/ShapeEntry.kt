package co.stellarskys.stella.api.lumina.primitives

import co.stellarskys.stella.api.lumina.types.Gradient
import org.joml.Matrix3x2f

class ShapeEntry(
    val x: Float, val y: Float, val w: Float, val h: Float,
    val tl: Float, val tr: Float, val br: Float, val bl: Float, // Radii
    val border: Float, val color: Int,
    transform: Matrix3x2f, clips: List<Clip>,
    val gradient: Gradient? = null
): Entry(transform, clips) {
    override val box: Rect = Rect(x, y, w, h)
}