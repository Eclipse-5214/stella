package co.stellarskys.stella.api.lumina.gui

import co.stellarskys.stella.api.lumina.primitives.Clip
import co.stellarskys.stella.mixins.accessors.AccessorBufferBuilder
import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.VertexConsumer
import com.mojang.blaze3d.vertex.VertexFormat
import org.lwjgl.system.MemoryUtil

@Suppress("JavaDefaultMethodsNotOverriddenByDelegation")
class ClipWriter(
    private val delegate: BufferBuilder,
    format: VertexFormat, clips: List<Clip>
): VertexConsumer by delegate {
    private val offset = format.getElement("ClipRect0")!!.offset
    private val data = FloatArray(16).also { data ->
        clips.take(2).forEachIndexed { slot, (x0, y0, x1, y1, tl, tr, br, bl) ->
            floatArrayOf(x0, y0, x1, y1, tl, tr, br, bl)
                .copyInto(data, slot * 8)
        }
    }

    override fun addVertex(x: Float, y: Float, z: Float): VertexConsumer {
        delegate.addVertex(x, y, z); write(); return this
    }

    private fun write() {
        val pointer = (delegate as AccessorBufferBuilder).vertexPointer + offset
        data.forEachIndexed { i, f -> MemoryUtil.memPutFloat(pointer + i * 4L, f) }
    }
}