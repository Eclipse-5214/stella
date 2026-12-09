package co.stellarskys.stella.api.lumina.mesh

import co.stellarskys.stella.api.lumina.primitives.ImageEntry
import co.stellarskys.stella.api.lumina.primitives.TextEntry
import co.stellarskys.stella.api.lumina.types.GlyphAtlas
import com.mojang.blaze3d.vertex.VertexConsumer
import org.joml.Matrix3x2fc
import org.joml.Vector2f

object QuadMesh {
    fun drawImage(vertexConsumer: VertexConsumer, image: ImageEntry) = with(image) {
        val tl = corner(transform, x, y)
        val tr = corner(transform, x + w, y)
        val bl = corner(transform, x, y + h)
        val br = corner(transform, x + w, y + h)

        vertexConsumer.quad(tl, tr, bl, br, u0, v0, u1, v1, color)
    }

    fun drawText(vertexConsumer: VertexConsumer, text: TextEntry, page: GlyphAtlas.Page, guiScale: Float) = with(text) {
        layout.glyphs[page]?.forEach { glyph ->
            val x0 = x + glyph.x0 / scale; val x1 = x + glyph.x1 / scale
            val y0 = y + glyph.y0 / scale; val y1 = y + glyph.y1 / scale

            val tl = snap(transform, x0, y0, guiScale)
            val tr = snap(transform, x1, y0, guiScale)
            val bl = snap(transform, x0, y1, guiScale)
            val br = snap(transform, x1, y1, guiScale)

            vertexConsumer.quad(tl, tr, bl, br, glyph.u0, glyph.v0, glyph.u1, glyph.v1, color)
        }
    }

    private fun corner(t: Matrix3x2fc, x: Float, y: Float): Vector2f = t.transformPosition(Vector2f(x, y))
    private fun snap(t: Matrix3x2fc, x: Float, y: Float, guiScale: Float): Vector2f = corner(t, x, y).mul(guiScale).round().div(guiScale)

    private fun VertexConsumer.quad(tl: Vector2f, tr: Vector2f, bl: Vector2f, br: Vector2f, u0: Float, v0: Float, u1: Float, v1: Float, color: Int) {
        addVertex(tl.x, tl.y, 0f).setUv(u0, v0).setColor(color)
        addVertex(tr.x, tr.y, 0f).setUv(u1, v0).setColor(color)
        addVertex(bl.x, bl.y, 0f).setUv(u0, v1).setColor(color)

        addVertex(br.x, br.y, 0f).setUv(u1, v1).setColor(color)
        addVertex(bl.x, bl.y, 0f).setUv(u0, v1).setColor(color)
        addVertex(tr.x, tr.y, 0f).setUv(u1, v0).setColor(color)
    }
}
