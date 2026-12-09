package co.stellarskys.stella.api.lumina.gui

import co.stellarskys.stella.Stella
import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.client.renderer.RenderPipelines
import net.minecraft.resources.Identifier

object LuminaPipelines {
    private val LUMINA_SNIPPET = RenderPipeline.builder()
        //? if < 26.3 {
        .withBindGroupLayout(BindGroupLayouts.MATRICES_PROJECTION)
        //?} else {
        /*.withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        *///?}
        .withColorTargetState(ColorTargetState(BlendFunction.TRANSLUCENT))
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withCull(false)
        .buildSnippet()

    val SHAPE: RenderPipeline = RenderPipelines.register(
        RenderPipeline.builder(LUMINA_SNIPPET)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withVertexShader(id("lumina_shape"))
            .withFragmentShader(id("lumina_shape"))
            .withLocation(id("lumina/shape"))
            .build()
    )

    val TEXTURE: RenderPipeline = RenderPipelines.register(
        RenderPipeline.builder(LUMINA_SNIPPET)
            .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
            .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
            .withVertexShader(id("lumina_tex"))
            .withFragmentShader(id("lumina_tex"))
            .withLocation(id("lumina/tex"))
            .build()
    )

    private fun id(location: String): Identifier = Identifier.fromNamespaceAndPath(Stella.NAMESPACE, location)
}