package co.stellarskys.stella.features.msc

import co.stellarskys.stella.annotations.Module
import co.stellarskys.stella.api.astrum.Astrum
import co.stellarskys.stella.api.orbit.Orbit.toVec3
import co.stellarskys.stella.events.core.WorldRenderEvent
import co.stellarskys.stella.features.Feature
import co.stellarskys.stella.utils.config
import java.awt.Color

@Module
object BlockOverlay : Feature("overlayEnabled") {
    val outlineColor by config.property<Color>("blockHighlightColor")
    val outlineWidth by config.property<Int>("overlayLineWidth")
    val fillColor by config.property<Color>("blockFillColor")
    val fill by config.property<Boolean>("fillBlockOverlay")

    override fun initialize() {
        on<WorldRenderEvent.BlockOutline> { event ->
            val blockPos = event.blockPos.toVec3()
            val blockShape = event.voxelShape
            if (blockShape.isEmpty) return@on
            event.cancel()

            Astrum.queueVoxelOutline(blockShape, blockPos, outlineColor, true, outlineWidth.toFloat())
            if (fill) Astrum.queueVoxelFill(blockShape, blockPos,fillColor, true)
            Astrum.flush(event.matrices, event.collector)
        }
    }
}