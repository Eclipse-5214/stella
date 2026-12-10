package co.stellarskys.stella.api.lumina.primitives

import org.joml.Matrix3x2f
import org.joml.Matrix3x2fc
import org.joml.Vector2f

abstract class Entry(val transform: Matrix3x2f, val clips: List<Clip>) { abstract val box: Rect }
data class Rect(val x: Float, val y: Float, val w: Float, val h: Float) {
    fun bounds(pose: Matrix3x2fc): List<Float> {
        val corners = listOf(Vector2f(x, y), Vector2f(x + w, y), Vector2f(x + w, y + h), Vector2f(x, y + h)).map { pose.transformPosition(it) }
        return listOf(corners.minOf { it.x }, corners.minOf { it.y }, corners.maxOf { it.x }, corners.maxOf { it.y })
    }
}

data class Clip(
    val x0: Float, val y0: Float, val x1: Float, val y1: Float,
    val tl: Float, val tr: Float, val br: Float, val bl: Float
) {
    val rounded = listOf(tl, tr, br, bl).any { it > 0f }
}