package co.stellarskys.stella.api.astrum

import com.mojang.blaze3d.pipeline.RenderPipeline
import net.minecraft.client.renderer.rendertype.LayeringTransform
import net.minecraft.client.renderer.rendertype.RenderSetup
import net.minecraft.client.renderer.rendertype.RenderType

//? if 26.3
//import net.minecraft.client.renderer.oit.OitPipelineSet

//? if 26.4
//import net.minecraft.client.renderer.oit.OitStage

object AstrumLayers {
    private val FILLED: RenderType = layer(
        "filled",
        AstrumPipelines.FILLED,
        AstrumPipelines.OIT_FILLED
    ) {
        setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
        sortOnUpload()
    }

    private val LINES = layer(
        "lines",
        AstrumPipelines.LINES,
        AstrumPipelines.OIT_LINES
    ) {
        setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
    }

    private val FILLED_THROUGH_WALLS: RenderType = layer(
        "filled_through_walls",
        AstrumPipelines.FILLED_THROUGH_WALLS,
        AstrumPipelines.OIT_FILLED_THROUGH_WALLS
    ) {
        sortOnUpload()
    }

    private val LINES_THROUGH_WALLS = layer(
        "lines_through_walls",
        AstrumPipelines.LINES_THROUGH_WALLS,
        AstrumPipelines.OIT_LINES_THROUGH_WALLS
    )

    private fun layer(name: String, pipeline: RenderPipeline, oit: AstrumPipelines.Oit?, extra: RenderSetup.RenderSetupBuilder.() -> Unit = {}): RenderType {
        //? if > 26.2
        //if (oit == null) error("Must have OIT pipelines")

        //? if >= 26.4 {
        /*val builder = RenderSetup.builder { stage ->
            when (stage) {
                null -> pipeline
                OitStage.DEPTH_BOUNDS -> oit.depthBounds
                OitStage.TRANSMITTANCE -> oit.transmittance
                OitStage.ACCUMULATE -> oit.accumulate
            }
        }
        *///?} else {
        val builder = RenderSetup.builder(pipeline)
            /*?if 26.3 {*/ /*.setOitPipelines(OitPipelineSet(oit.depthBounds, oit.transmittance, oit.accumulate)) *//*?}*/
        //?}

        return RenderType.create(name, builder.apply(extra).createRenderSetup())
    }

    fun getLines(depth: Boolean): RenderType = if (depth) LINES else LINES_THROUGH_WALLS
    fun getFilled(depth: Boolean): RenderType = if (depth) FILLED else FILLED_THROUGH_WALLS
}
