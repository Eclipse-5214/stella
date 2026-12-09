package co.stellarskys.stella.api.config.ui.base

import co.stellarskys.stella.api.config.core.ConfigElement
import co.stellarskys.stella.api.config.ui.ConfigUI
import co.stellarskys.stella.api.config.ui.Palette
import co.stellarskys.stella.api.horizon.lumina.BaseElement
import co.stellarskys.stella.api.lumina.Lumina
import co.stellarskys.stella.api.lumina.types.GradientType
import net.minecraft.client.gui.GuiGraphicsExtractor

class Tooltip: BaseElement() {
    init {
        x = (rez.windowWidth / ConfigUI.UI_SCALE) / 2
        y = (rez.windowHeight / ConfigUI.UI_SCALE) - 150f
    }

    var text = ""
        set(value) {
            field = value
            visible = value.isNotEmpty()
        }

    private var padding = 10f

    fun show(element: ConfigElement) {
        text = element.description
    }

    fun hide(element: ConfigElement) {
        if (text != element.description) return
        text = ""
    }

    override fun render(
        context: GuiGraphicsExtractor,
        mouseX: Float,
        mouseY: Float,
        delta: Float
    ) {
        if (text.isEmpty() || !visible) return
        val textWidth = Lumina.textWidth(text, 16f)
        lumina.push()
        lumina.translate(x - textWidth / 2f, y)
        lumina.rect(-padding / 2f, -padding / 2f , textWidth + padding, 16f + padding, Palette.Crust.rgb, 8f)
        lumina.text(text, 0f, 0f, 16f, Palette.Text.rgb, Lumina.inter)
        lumina.hollowGradientRect(-padding / 2f, -padding / 2f , textWidth + padding, 16f + padding, 2f, Palette.Purple.rgb, Palette.Mauve.rgb, GradientType.TopLeftToBottomRight, 8f)
        lumina.pop()
    }
}