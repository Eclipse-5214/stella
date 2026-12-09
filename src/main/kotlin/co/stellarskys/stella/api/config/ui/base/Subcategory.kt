package co.stellarskys.stella.api.config.ui.base

import co.stellarskys.stella.api.config.core.ConfigSubcategory
import co.stellarskys.stella.api.config.ui.ConfigUI
import co.stellarskys.stella.api.config.ui.Palette
import co.stellarskys.stella.api.horizon.lumina.ParentElement
import co.stellarskys.stella.api.zenith.Zenith
import co.stellarskys.stella.utils.Utils
import net.minecraft.client.gui.GuiGraphicsExtractor
import java.awt.Color

class Subcategory(initX: Float, initY: Float, val subcategory: ConfigSubcategory): ParentElement() {
    var open = false
    val value get() = subcategory.value as Boolean
    var buttonColor by Utils.animate<Color>(0.15)
    var textColor by Utils.animate<Color>(0.15)
    var dropdownRot by Utils.animate<Double>(0.15)
    val offsetDeleagte = Utils.animate<Float>(0.15, error = 0.1)
    val visibilityAnim = Utils.animate<Float>(0.15)
    var elementOffset by offsetDeleagte
    var vOffset by visibilityAnim

    init {
        x = initX
        y = initY
        buttonColor = if (value) Palette.Purple else Palette.Mantle
        textColor = if (value) Palette.Mantle else Palette.Text
        vOffset = if (visible) 0f else HEIGHT
        dropdownRot = if (open) 0.0 else -90.0
    }

    override fun update() {
        val baseHeight = HEIGHT - vOffset
        val dropdownHeight = if (open || !offsetDeleagte.done()) elementOffset + getEH() else 0f
        height = (baseHeight + dropdownHeight).coerceAtLeast(0f)
    }

    override val canReceiveInput: Boolean
        get() = super.canReceiveInput && open

    override fun render(
        context: GuiGraphicsExtractor,
        mouseX: Float,
        mouseY: Float,
        delta: Float
    ) {
        if (!visible && !isAnimating) return

        if (isAnimating) {
            update()
            updateElements(HEIGHT - vOffset)
            if (offsetDeleagte.done() && visibilityAnim.done()) {
                isAnimating = false
            }
        }

        lumina.push()
        lumina.translate(x, y)
        lumina.pushScissor(0f, 0f, width, height)

        if (isTextHovered(subcategory.subName,12f, 17f)) ConfigUI.tooltip.show(subcategory)
        else ConfigUI.tooltip.hide(subcategory)

        lumina.rect(0f, 0f, width, HEIGHT, Palette.Crust.rgb)
        lumina.rect(4f, 4f, width - 8f, HEIGHT - 8, buttonColor.rgb, 10f)
        lumina.text(subcategory.subName, 12f, 17f, 16f, textColor.rgb)

        if (!visibleElements.isEmpty()) {
            lumina.push()
            lumina.translate(width - 20f, 25f)
            lumina.rotate(Math.toRadians(dropdownRot).toFloat())
            lumina.image(ConfigUI.caretImage, -10f, -10f, 20f, 20f, textColor.rgb)
            lumina.pop()
        }

        if (open || !offsetDeleagte.done()) {
            lumina.pushScissor(0f, HEIGHT, width, getEH() + elementOffset)
            elements.forEach {
                it.render(context, mouseX, mouseY, delta)
            }
            lumina.popScissor()
        }

        lumina.popScissor()
        lumina.pop()
    }

    override fun setVisibility(value: Boolean) {
        if (visible == value) return
        super.setVisibility(value)

        if (value) {
            vOffset = 0f
        } else {
            vOffset = HEIGHT
        }
        isAnimating = true
    }

    companion object {
        const val HEIGHT = 50f
    }

    override fun mouseClicked(mouseX: Float, mouseY: Float, button: Int): Boolean {
        if (!visible) return false
        if (isAreaHovered(4f, 4f, width - 8f, HEIGHT - 8)) {
            if (button == Zenith.Mouse.LEFT && !subcategory.configName.isEmpty()) {
                subcategory.value = !value
                if (value) {
                    buttonColor = Palette.Purple
                    textColor = Palette.Mantle
                } else {
                    buttonColor = Palette.Mantle
                    textColor = Palette.Text
                }
            } else {
                if(open) {
                    open = false
                    dropdownRot = -90.0
                    elementOffset = 0f
                    offsetDeleagte.snap()
                    elementOffset = -getEH()
                } else {
                    open = true
                    dropdownRot = 0.0
                    elementOffset = -getEH()
                    offsetDeleagte.snap()
                    elementOffset = 0f
                }

                isAnimating = true
            }
        }

        return super.mouseClicked(mouseX, mouseY, button)
    }
}