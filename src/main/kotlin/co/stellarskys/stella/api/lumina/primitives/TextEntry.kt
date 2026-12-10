package co.stellarskys.stella.api.lumina.primitives

import co.stellarskys.stella.api.lumina.types.LuminaFont
import org.joml.Matrix3x2f

class TextEntry(
    val x: Float, val y: Float, val size: Float, val color: Int,
    val layout: LuminaFont.TextLayout, val scale: Float,
    transform: Matrix3x2f, clips: List<Clip>
): Entry(transform, clips) {
    override val box: Rect = Rect(x, y, layout.width / scale, size)
}