package co.stellarskys.stella.api.lumina.gui

import co.stellarskys.stella.Stella
import com.mojang.blaze3d.GpuFormat
import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.pipeline.RenderPipeline
import com.mojang.blaze3d.vertex.VertexFormat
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

    private val SHAPE_FORMAT = VertexFormat.builder(0)
        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA8_UNORM)
        .withClips().build()

    private val TEX_FORMAT = VertexFormat.builder(0)
        .addAttribute("Position", GpuFormat.RGB32_FLOAT)
        .addAttribute("UV0", GpuFormat.RG32_FLOAT)
        .addAttribute("Color", GpuFormat.RGBA8_UNORM)
        .withClips().build()

    val SHAPE = RenderPipeline.builder(LUMINA_SNIPPET)
        .withVertexBinding(0, SHAPE_FORMAT)
        .withVertexShader(id("core/lumina_shape"))
        .withFragmentShader(id("core/lumina_shape"))
        .withLocation(id("lumina/shape"))
        .build().register()


    val TEXTURE = RenderPipeline.builder(LUMINA_SNIPPET)
        .withVertexBinding(0, TEX_FORMAT)
        .withBindGroupLayout(BindGroupLayouts.SAMPLER0)
        .withVertexShader(id("core/lumina_tex"))
        .withFragmentShader(id("core/lumina_tex"))
        .withLocation(id("lumina/tex"))
        .build().register()


    private fun id(location: String): Identifier = Identifier.fromNamespaceAndPath(Stella.NAMESPACE, location)
    
    private fun RenderPipeline.register() = /*? if < 26.4 {*/ RenderPipelines.register(this) /*?} else {*/ /*GuiPipeline.of { this } *//*?}*/
    private fun VertexFormat.Builder.withClips() = this
        .addAttribute("ClipRect0", GpuFormat.RGBA32_FLOAT).addAttribute("ClipRadii0", GpuFormat.RGBA32_FLOAT)
        .addAttribute("ClipRect1", GpuFormat.RGBA32_FLOAT).addAttribute("ClipRadii1", GpuFormat.RGBA32_FLOAT)
}