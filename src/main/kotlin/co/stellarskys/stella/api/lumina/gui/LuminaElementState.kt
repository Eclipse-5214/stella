package co.stellarskys.stella.api.lumina.gui

import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.VertexConsumer
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.navigation.ScreenRectangle
import net.minecraft.client.gui.render.TextureSetup
import net.minecraft.client.renderer.state.gui.GuiElementRenderState

class LuminaElementState(
    private val pipeline: RenderPipeline,
    private val texture: TextureSetup,
    private val scissor: ScreenRectangle?,
    private val bounds: ScreenRectangle,
    private val build: (VertexConsumer) -> Unit
): GuiElementRenderState {
    override fun pipeline(): RenderPipeline = pipeline
    override fun textureSetup(): TextureSetup = texture
    override fun scissorArea(): ScreenRectangle? = scissor
    override fun bounds(): ScreenRectangle = bounds
    override fun buildVertices(vertexConsumer: VertexConsumer) = build(vertexConsumer)

    fun submit(context: GuiGraphicsExtractor) = context.guiRenderState.addGuiElement(this)
}