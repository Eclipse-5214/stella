package co.stellarskys.stella.api.lumina.primitives

import co.stellarskys.stella.api.lumina.types.LuminaImage
import org.joml.Matrix3x2f

class ImageEntry(
    val image: LuminaImage, val x: Float, val y: Float, val w: Float, val h: Float,
    val u0: Float, val v0: Float, val u1: Float, val v1: Float,
    val radius: Float, val color: Int,
    transform: Matrix3x2f, clips: List<Clip>
): Entry(transform, clips) {
    override val box: Rect = Rect(x, y, w, h)
}