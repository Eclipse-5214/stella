package co.stellarskys.stella.api.lumina.gui

import co.stellarskys.stella.api.lumina.primitives.Clip

import com.mojang.blaze3d.vertex.BufferBuilder
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.state.gui.GuiElementRenderState

//? if < 26.4 {
 import com.mojang.blaze3d.pipeline.RenderPipeline
//?} else {
/*import net.minecraft.client.renderer.RenderPipelines
*///?}

class LuminaElementState(
    //~ if >= 26.4 'RenderPipeline' -> 'GuiPipeline'
    private val pipeline: RenderPipeline,
    private val texture: TextureSetup,
    private val scissor: ScreenRectangle?,
    private val bounds: ScreenRectangle,
    private val clips: List<Clip>,
    private val build: (VertexConsumer) -> Unit
): GuiElementRenderState {
    override fun pipeline() = pipeline
    override fun textureSetup(): TextureSetup = texture
    override fun scissorArea(): ScreenRectangle? = scissor
    override fun bounds(): ScreenRectangle = bounds

    override fun buildVertices(vertexConsumer: VertexConsumer) {
        //~ if >= 26.4 'pipeline.get' -> 'pipeline.pipeline().get'
        val vertexFormat = pipeline.getVertexFormatBinding(0) ?: error("VertexFormatBinding is null")
        build(ClipWriter(vertexConsumer as BufferBuilder, vertexFormat, clips))
    }

    fun submit(context: GuiGraphicsExtractor) = context.guiRenderState.addGuiElement(this)
}