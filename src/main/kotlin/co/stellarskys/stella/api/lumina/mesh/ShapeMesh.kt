package co.stellarskys.stella.api.lumina.mesh

import co.stellarskys.stella.api.lumina.primitives.Entry
import co.stellarskys.stella.api.lumina.primitives.ShapeEntry
import co.stellarskys.stella.api.lumina.types.GradientType
import com.mojang.blaze3d.vertex.VertexConsumer
import org.joml.Matrix3x2fc
import org.joml.Vector2f
import kotlin.math.roundToInt
import kotlin.math.sqrt

object ShapeMesh {
    private const val TINY = 1e-6f // insert falling cat
    private const val FRINGE_WIDTH = 1f

    fun drawShape(vertexConsumer: VertexConsumer, shape: ShapeEntry, guiScale: Float) = with(shape) {
        val outer = ShapeGeometry.outer(x, y, w, h, tl, tr, br, bl)
        if (shape.border > 0f) {
            val inner = ShapeGeometry.inner(x, y, w, h, tl, tr, br, bl, border)
            vertexConsumer.ring(shape, outer, inner, guiScale)
            vertexConsumer.fringe(shape, outer, guiScale)
            vertexConsumer.fringe(shape, inner, guiScale, -1f)
        } else {
            vertexConsumer.fan(shape, outer, guiScale)
            vertexConsumer.fringe(shape, outer, guiScale)
        }
    }

    private fun fringeWidth(entry: Entry, guiScale: Float): Float {
        val scale = sqrt(entry.transform.m00 * entry.transform.m00 + entry.transform.m01 * entry.transform.m01)
        return (FRINGE_WIDTH / guiScale) / if (scale > TINY) scale else 1f
    }

    private fun colorAt(point: Vector2f, shape: ShapeEntry): Int {
        val color1 = shape.gradient?.color1 ?: shape.color
        val color2 = shape.gradient?.color2 ?: shape.color
        return lerpColor(color1, color2, gradientFrac(point, shape))
    }

    private fun lerpColor(color1: Int, color2: Int, fraction: Float): Int {
        val newFrac = fraction.coerceIn(0f, 1f)
        val a = color1.a.lerp(color2.a, newFrac).roundToInt()
        val r = color1.r.lerp(color2.r, newFrac).roundToInt()
        val g = color1.g.lerp(color2.g, newFrac).roundToInt()
        val b = color1.b.lerp(color2.b, newFrac).roundToInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun gradientFrac(point: Vector2f, shape: ShapeEntry): Float {
        val type = shape.gradient?.type ?: return 0f
        val u = ((point.x - shape.x) / shape.w).coerceIn(0f, 1f)
        val v = ((point.y - shape.y) / shape.h).coerceIn(0f, 1f)
        return when (type) {
            GradientType.LeftToRight -> u
            GradientType.TopToBottom -> v
            GradientType.TopLeftToBottomRight -> (u + v) / 2f
            GradientType.BottomRightToTopLeft -> 1f - (u + v) / 2f
        }
    }

    private fun VertexConsumer.fan(entry: ShapeEntry, outer: ShapeGeometry.Outline, guiScale: Float) = with(outer) {
        val halfFW = fringeWidth(entry, guiScale) / 2f
        val center = Vector2f(entry.x + entry.w / 2f, entry.y + entry.h / 2f)
        val centerColor = colorAt(center, entry)
        val size = points.size

        for(index in 0 until size) {
            val nextIndex = (index + 1) % size
            val local1 = points[index]
            val local2 = points[nextIndex]
            val point1 = local1.inset(normals[index], halfFW)
            val point2 = local2.inset(normals[nextIndex], halfFW)

            addVertexWith2DPose(entry.transform, center.x, center.y).setColor(centerColor)
            addVertexWith2DPose(entry.transform, point1.x, point1.y).setColor(colorAt(local1, entry))
            addVertexWith2DPose(entry.transform, point2.x, point2.y).setColor(colorAt(local2, entry))
        }
    }

    private fun VertexConsumer.ring(entry: ShapeEntry, outer: ShapeGeometry.Outline, inner: ShapeGeometry.Outline, guiScale: Float) {
        val halfFW = minOf(fringeWidth(entry, guiScale), entry.border) / 2f
        val size = outer.points.size

        for(index in 0 until size) {
            val nextIndex = (index + 1) % size
            val colorNow = colorAt(outer.points[index], entry)
            val colorNext = colorAt(outer.points[nextIndex], entry)

            val outerNow = outer.points[index].inset(outer.normals[index], halfFW)
            val innerNow = inner.points[index].inset(inner.normals[index], -halfFW)
            val outerNext = outer.points[nextIndex].inset(outer.normals[nextIndex], halfFW)
            val innerNext = inner.points[nextIndex].inset(inner.normals[nextIndex], -halfFW)

            addVertexWith2DPose(entry.transform, outerNow.x, outerNow.y).setColor(colorNow)
            addVertexWith2DPose(entry.transform, innerNow.x, innerNow.y).setColor(colorNow)
            addVertexWith2DPose(entry.transform, innerNext.x, innerNext.y).setColor(colorNext)

            addVertexWith2DPose(entry.transform, innerNext.x, innerNext.y).setColor(colorNext)
            addVertexWith2DPose(entry.transform, outerNext.x, outerNext.y).setColor(colorNext)
            addVertexWith2DPose(entry.transform, outerNow.x, outerNow.y).setColor(colorNow)
        }
    }

    private fun VertexConsumer.fringe(entry: ShapeEntry, outline: ShapeGeometry.Outline, guiScale: Float, direction: Float = 1f) {
        val halfFW = fringeWidth(entry, guiScale) / 2f
        val unclampedFW = fringeWidth(entry, guiScale) / 2f * direction
        val clampedFw = if (entry.border > 0) minOf(halfFW, entry.border) * direction else unclampedFW

        with(outline) {
            val size = points.size

            for (index in 0 until size) {
                val nextIndex = (index + 1) % size
                val colorNow = colorAt(points[index], entry)
                val colorNext = colorAt(points[nextIndex], entry)
                val transparentNow = colorNow.alpha0
                val transparentNext = colorNext.alpha0

                val innerNow = points[index].inset(normals[index], clampedFw)
                val outerNow = points[index].inset(normals[index], -unclampedFW)
                val innerNext = points[nextIndex].inset(normals[nextIndex], clampedFw)
                val outerNext = points[nextIndex].inset(normals[nextIndex], -unclampedFW)

                addVertexWith2DPose(entry.transform, innerNow.x, innerNow.y).setColor(colorNow)
                addVertexWith2DPose(entry.transform, outerNow.x, outerNow.y).setColor(transparentNow)
                addVertexWith2DPose(entry.transform, innerNext.x, innerNext.y).setColor(colorNext)

                addVertexWith2DPose(entry.transform, innerNext.x, innerNext.y).setColor(colorNext)
                addVertexWith2DPose(entry.transform, outerNow.x, outerNow.y).setColor(transparentNow)
                addVertexWith2DPose(entry.transform, outerNext.x, outerNext.y).setColor(transparentNext)
            }
        }
    }

    private inline val Int.a get() = (this ushr 24) and 0xFF
    private inline val Int.r get() = (this ushr 16) and 0xFF
    private inline val Int.g get() = (this ushr 8) and 0xFF
    private inline val Int.b get() = this and 0xFF
    private inline val Int.alpha0 get() = this and 0x00FFFFFF // Color(255, 255, 255, 0)

    private fun Int.lerp(int2: Int, frac: Float): Float = this + (int2 - this) * frac
    private fun Vector2f.inset(normal: Vector2f, amount: Float): Vector2f = Vector2f(x - normal.x * amount, y - normal.y * amount)
}