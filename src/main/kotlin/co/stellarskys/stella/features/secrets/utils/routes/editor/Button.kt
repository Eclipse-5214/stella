package co.stellarskys.stella.features.secrets.utils.routes.editor

import co.stellarskys.stella.api.config.ui.Palette
import co.stellarskys.stella.api.horizon.lumina.BaseElement
import co.stellarskys.stella.api.lumina.Lumina
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color

class Button(
    private val label: String,
    private val baseColor: Color,
    private val onClick: () -> Unit
) : BaseElement() {
    override fun render(context: GuiGraphicsExtractor, mouseX: Float, mouseY: Float, delta: Float) {
        val hovered = isAreaHovered(0f, 0f, width, height)
        lumina.push()
        lumina.translate(x, y)
        lumina.rect(0f, 0f, width, height, (if (hovered) baseColor.brighter() else baseColor).rgb, 8f)
        val tw = Lumina.textWidth(label, 14f)
        lumina.text(label, width / 2f - tw / 2f, height / 2f - 7f, 14f, Palette.Text.rgb)
        lumina.pop()
    }

    override fun mouseClicked(mouseX: Float, mouseY: Float, button: Int): Boolean {
        if (!isAreaHovered(0f, 0f, width, height)) return false
        onClick(); return true
    }
}
