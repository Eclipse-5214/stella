package co.stellarskys.stella.api.config.ui.base

import co.stellarskys.stella.api.config.ui.Palette
import co.stellarskys.stella.api.horizon.animation.AnimType
import co.stellarskys.stella.api.horizon.lumina.ParentElement
import co.stellarskys.stella.api.lumina.Lumina
import co.stellarskys.stella.api.lumina.types.GradientType
import co.stellarskys.stella.utils.Utils
import net.minecraft.client.gui.GuiGraphicsExtractor

class Panel(initX: Float, initY: Float, val title: String = ""): ParentElement() {
    private var scrollOffset by Utils.animate<Float>(0.25, AnimType.EASE_OUT)

    init {
        x = initX
        y = initY
        height = 50f
        scrollOffset = 0f
    }

    override val absoluteY: Float get() = super.absoluteY + scrollOffset

    override fun render(
        context: GuiGraphicsExtractor,
        mouseX: Float,
        mouseY: Float,
        delta: Float
    ) {
        if (isAnimating) update()

        lumina.push()

        lumina.translate(x, y)
        lumina.rect(0f, 0f, width, 40f, Palette.Crust.rgb, 10f, true)

        val tw = Lumina.textWidth(title, 20f)
        val tx = width / 2 - tw / 2

        lumina.text(title, tx, 10f, 20f, Palette.Text.rgb)
        lumina.pushScissor(0f, 40f, width, height - 40f)
        lumina.translate(0f, scrollOffset)

        elements.forEach {
            it.render(context, mouseX, mouseY, delta)
        }

        val bodyHeight = getEH()

        lumina.push()

        lumina.translate(0f, bodyHeight + 40f)
        lumina.rect(0f, 0f, width, 10f, Palette.Crust.rgb, 10f, false)

        lumina.pop()

        lumina.popScissor()

        lumina.hollowGradientRect(0f, 0f, width, bodyHeight + 50 + scrollOffset, 2f, Palette.Purple.rgb, Palette.Mauve.rgb, GradientType.TopLeftToBottomRight, 10f)

        lumina.pop()
    }

    override fun mouseScrolled(mouseX: Float, mouseY: Float, amount: Float, horizontalAmount: Float): Boolean {
        // Only scroll if mouse is inside panel
        if (!isAreaHovered(0f, 0f, width, height)) return false

        val maxScroll = getEH().coerceAtLeast(0f)
        scrollOffset = (scrollOffset + amount * 30f).coerceIn(-maxScroll, 0f)

        return true
    }

    override fun update() {
        height = getEH() + 50f
        updateElements(40f)
    }
}