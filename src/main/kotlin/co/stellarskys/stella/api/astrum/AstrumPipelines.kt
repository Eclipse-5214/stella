package co.stellarskys.stella.api.astrum

import co.stellarskys.stella.Stella
import com.mojang.blaze3d.vertex.DefaultVertexFormat
import com.mojang.blaze3d.pipeline.BlendFunction
import com.mojang.blaze3d.pipeline.ColorTargetState
import com.mojang.blaze3d.platform.CompareOp
import com.mojang.blaze3d.pipeline.DepthStencilState
import com.mojang.blaze3d.PrimitiveTopology
import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.renderer.BindGroupLayouts
import net.minecraft.resources.Identifier
import java.util.*

//? if >= 26.4 {
/*import net.minecraft.client.renderer.pipeline.RenderPipelines
*///?} else {
import net.minecraft.client.renderer.RenderPipelines
//?}

object AstrumPipelines {
    val TRANSLUCENT = ColorTargetState(BlendFunction.TRANSLUCENT)

    val BASE_SHAPE = RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
        .withCull(false)
        .buildSnippet()

    val BASE_SNIPPET = RenderPipeline.builder()
        .withBindGroupLayout(BindGroupLayouts.GLOBALS)
        .withBindGroupLayout(BindGroupLayouts.PROJECTION)
        .withColorTargetState(TRANSLUCENT)
        .buildSnippet()

    val LINES_SHAPE = RenderPipeline.builder(BASE_SHAPE)
        .withBindGroupLayout(BindGroupLayouts.FOG)
        .withVertexShader(Identifier.withDefaultNamespace("core/rendertype_lines"))
        .withFragmentShader(Identifier.withDefaultNamespace("core/rendertype_lines"))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
        .withPrimitiveTopology(PrimitiveTopology.LINES)
        .buildSnippet()

    val FILLED_SHAPE = RenderPipeline.builder(BASE_SHAPE)
        .withVertexShader(Identifier.withDefaultNamespace("core/position_color"))
        .withFragmentShader(Identifier.withDefaultNamespace("core/position_color"))
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.QUADS)
        .buildSnippet()

    val LINES_SNIPPET = RenderPipeline.builder(LINES_SHAPE, BASE_SNIPPET)
        .withDepthStencilState(DepthStencilState.DEFAULT)
        .buildSnippet()

    val FILLED_SNIPPET = RenderPipeline.builder(FILLED_SHAPE, BASE_SNIPPET)
        .withDepthStencilState(DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
        .buildSnippet()

    val LINES = pipeline("lines", true, LINES_SNIPPET).register()
    val FILLED = pipeline("filled", true, FILLED_SNIPPET).register()
    val LINES_THROUGH_WALLS = pipeline("lines_through_walls", false, LINES_SNIPPET).register()
    val FILLED_THROUGH_WALLS = pipeline("filled_through_walls", false, FILLED_SNIPPET).register()

    val OIT_LINES = oit("oit/lines", LINES_SHAPE)
    val OIT_FILLED = oit("oit/filled", FILLED_SHAPE)
    val OIT_LINES_THROUGH_WALLS = oit("oit/lines_through_walls", LINES_SHAPE, false)
    val OIT_FILLED_THROUGH_WALLS = oit("oit/filled_through_walls", FILLED_SHAPE, false)

    data class Oit(val depthBounds: RenderPipeline, val transmittance: RenderPipeline, val accumulate: RenderPipeline)

    private fun oit(location: String, snippet: RenderPipeline.Snippet, depthTest: Boolean = true): Oit? {
        //? if > 26.2 {
        /*val depthBounds = pipeline("$location/depth_bounds", depthTest, snippet, RenderPipelines.OIT_DEPTH_BOUNDS_SNIPPET).register()
        val transmittance = pipeline("$location/transmittance", depthTest, snippet, RenderPipelines.OIT_TRANSMITTANCE_SNIPPET).register()
        val accumulate = pipeline("$location/accumulate", depthTest, snippet, RenderPipelines.OIT_ACCUMULATE_SNIPPET).register()
        return Oit(depthBounds, transmittance, accumulate)
        *///?} else {
        return null
        //?}
    }

    private fun pipeline(location: String, depthTest: Boolean, vararg snippet: RenderPipeline.Snippet): RenderPipeline = RenderPipeline.builder(*snippet).apply {
        withLocation(id(location))
        if (!depthTest) withDepthStencilState(Optional.empty())
    }.build()

    private fun id(path: String) = Identifier.fromNamespaceAndPath(Stella.NAMESPACE, path)
    private fun RenderPipeline.register() = /*? if < 26.4 {*/ RenderPipelines.register(this) /*?} else {*//*this*//*?}*/
}