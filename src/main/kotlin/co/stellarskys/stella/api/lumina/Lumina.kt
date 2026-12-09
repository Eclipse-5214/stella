package co.stellarskys.stella.api.lumina

import co.stellarskys.stella.api.lumina.types.LuminaFont
import co.stellarskys.stella.api.zenith.Zenith
import net.minecraft.client.gui.GuiGraphicsExtractor
import kotlin.math.roundToInt

object Lumina {
    private var active: LuminaCanvas? = null
    val current: LuminaCanvas get() = active ?: error("Lumina drawn outside of canvas!")
    val inter = LuminaFont.fromResource("font/montserrat.ttf")

    fun textWidth(text: String, size: Float, font: LuminaFont = inter): Float {
        if (text.isEmpty()) return 0f
        val scale = active?.rasterScale ?: Zenith.window.guiScale.toFloat()
        val px = (size * scale).roundToInt()
        if (px < 1) return 0f
        return font.textWidth(text, px) / scale
    }

    fun GuiGraphicsExtractor.drawLumina(block: LuminaCanvas.() -> Unit) {
        val previous = active
        val canvas = LuminaCanvas(this)
        active = canvas
        pose().pushMatrix()
        try {
            canvas.block()
        } finally {
            pose().popMatrix()
            active = previous
        }
    }
}