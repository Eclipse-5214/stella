package co.stellarskys.stella.api.lumina.mesh

import org.joml.Vector2f
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object ShapeGeometry {
    private const val PI = Math.PI.toFloat()
    private const val HALF_PI = PI / 2f
    private const val SMALL = 0.001f
    private const val TINY = 1e-6f // insert falling cat

    private const val ARC_SEGMENTS = 8

    private data class Corner(val x: Float, val y: Float, val radius: Float, val outer: Float?, val startAngle: Float)
    data class Outline(val points: List<Vector2f>, val normals: List<Vector2f>)

    fun outer(x: Float, y: Float, w: Float, h: Float, tl: Float, tr: Float, br: Float, bl: Float): Outline {
        val clamps = clampRadii(tl, tr, br, bl, w, h)
        val points = getOutline(x, y, w, h, clamps)
        val normals = getNormals(points)
        return Outline(points, normals)
    }

    fun inner(x: Float, y: Float, w: Float, h: Float, tl: Float, tr: Float, br: Float, bl: Float, border: Float): Outline {
        val outerClamps = clampRadii(tl, tr, br, bl, w, h)
        val clamps = FloatArray(4) { i -> maxOf(0f, outerClamps[i] - border) }
        val points = getOutline(x + border, y + border, w - 2f * border, h - 2f * border, clamps, outerClamps)
        val normals = getNormals(points)
        return Outline(points, normals)
    }

    private fun clampRadii(tl: Float, tr: Float, br: Float, bl: Float, w: Float, h: Float): FloatArray {
        val cFactor = 1f
            .clampEdge(tl, tr, w).clampEdge(br, bl, w)
            .clampEdge(bl, tl, h).clampEdge(tr, br, h)
        return floatArrayOf(tl * cFactor, tr * cFactor, br * cFactor, bl * cFactor)
    }

    private fun getOutline(x: Float, y: Float, w: Float, h: Float, clampedRadii: FloatArray, outerClamps: FloatArray? = null): List<Vector2f> {
        val [radiusTl, radiusTr, radiusBr, radiusBl] = clampedRadii

        val corners = listOf(
            Corner(x + radiusTl, y + radiusTl, radiusTl, outerClamps?.getOrNull(0), PI, ), // 180
            Corner(x + w - radiusTr, y + radiusTr, radiusTr, outerClamps?.getOrNull(1), PI + HALF_PI), // 270
            Corner(x + w - radiusBr, y + h - radiusBr, radiusBr, outerClamps?.getOrNull(2), 0f), // 0 duh
            Corner(x + radiusBl, y + h - radiusBl, radiusBl, outerClamps?.getOrNull(3), HALF_PI), // 90
        )

        val points = mutableListOf<Vector2f>()
        for ((val x, val y, val radius, val outer, val startAngle) in corners) {
            if (radius < SMALL && (outer == null || outer < SMALL)) points.add(Vector2f(x, y))
            else for (i in 0..ARC_SEGMENTS) {
                val angle = startAngle + HALF_PI * i / ARC_SEGMENTS
                points.add(Vector2f(x + cos(angle) * radius, y + sin(angle) * radius))
            }
        }
        return points
    }

    private fun getNormals(points: List<Vector2f>): List<Vector2f> = List(points.size) { index ->
        val size = points.size
        val prev = points[(index - 1 + size) % size]
        val current = points[index]
        val next = points[(index + 1) % size]

        val prevNormal = perpendicular(current.x - prev.x, current.y - prev.y)
        val nextNormal = perpendicular(next.x - current.x, next.y - current.y)

        val average = Vector2f(prevNormal.x + nextNormal.x, prevNormal.y + nextNormal.y)
        val length = average.length()
        if (length > TINY) average.normalize() else average
    }

    private fun perpendicular(dx: Float, dy: Float): Vector2f {
        val length = sqrt(dx * dx + dy * dy) // shoutout distance formula
        if (length < TINY) return Vector2f(0f, 0f)
        return Vector2f(dy / length, -dx / length)
    }

    private fun Float.clampEdge(c1: Float, c2: Float, edge: Float): Float {
        val sum = c1 + c2
        if (sum <= 0) return this
        return minOf(this, edge / sum)
    }
}